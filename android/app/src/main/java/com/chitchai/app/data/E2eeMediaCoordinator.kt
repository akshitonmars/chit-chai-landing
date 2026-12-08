package com.chitchai.app.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates zero-backend-storage, ephemeral End-to-End Encrypted (ECDH + AES-256-GCM)
 * media transfer over Supabase Realtime Broadcast:
 * - Automatic ECDH public key exchange with peers
 * - Binary envelope packing (no double-base64 overhead) + 24 KB chunking
 * - Automatic retry queue when a peer is offline until the peer reconnects & ACKs
 */
class E2eeMediaCoordinator(
    private val context: Context,
    private val realtimeClient: DirectChatRealtimeClient,
    private val chatCache: LocalChatCache,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val chunkAssemblies = ConcurrentHashMap<String, ChunkAssembler>()
    private val lastSendAttemptMs = ConcurrentHashMap<String, Long>()
    private val lastKeyAnnounceMs = ConcurrentHashMap<String, Long>()
    private val completedIncomingIds = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var currentUserId: String = ""

    private var eventCollectorJob: Job? = null
    private var retryLoopJob: Job? = null

    private data class ChunkAssembler(
        val msgId: String,
        val conversationId: String,
        val senderId: String,
        val recipientId: String,
        val createdAt: String,
        val totalChunks: Int,
        val createdLocalMs: Long = System.currentTimeMillis(),
        var ephemeralPubB64: String = "",
        var ivB64: String = "",
        var contextInfo: String = "",
        val chunks: Array<String?> = arrayOfNulls(totalChunks),
    )

    fun start(userId: String) {
        if (currentUserId == userId && eventCollectorJob?.isActive == true) return
        stop()
        currentUserId = userId

        // Pre-warm our ECDH identity keypair off the main thread
        scope.launch {
            runCatching { E2eeCryptoManager.getOrCreateIdentityKeyPair(context, userId) }
        }

        eventCollectorJob = scope.launch {
            realtimeClient.events.collect { event ->
                when (event) {
                    is ChatRealtimeEvent.E2eePubKeyReceived -> handlePubKeyReceived(event)
                    is ChatRealtimeEvent.E2eeMediaChunkReceived -> handleChunkReceived(event)
                    is ChatRealtimeEvent.E2eeMediaAckReceived -> handleAckReceived(event)
                    is ChatRealtimeEvent.InboxSyncRequested -> {
                        announceKeysToKnownPeers()
                        flushPendingQueue(force = false)
                    }
                    is ChatRealtimeEvent.ThreadSyncRequested -> {
                        val conv = chatCache.loadConversations(userId).firstOrNull { it.id == event.conversationId }
                        if (conv != null) {
                            announceKeyToPeer(conv.id, conv.peer.id, requestPeerKey = true)
                        }
                        flushPendingQueueForConversation(event.conversationId)
                    }
                    is ChatRealtimeEvent.TypingReceived -> {
                        flushPendingQueueForConversation(event.conversationId)
                    }
                    is ChatRealtimeEvent.ConversationRead -> {
                        flushPendingQueueForConversation(event.conversationId)
                    }
                    else -> Unit
                }
            }
        }

        retryLoopJob = scope.launch {
            while (isActive) {
                delay(6_000L)
                pruneStaleAssemblies()
                if (realtimeClient.connectionState.value == RealtimeConnectionState.CONNECTED) {
                    flushPendingQueue(force = false)
                }
            }
        }
    }

    fun stop() {
        eventCollectorJob?.cancel()
        eventCollectorJob = null
        retryLoopJob?.cancel()
        retryLoopJob = null
        chunkAssemblies.clear()
        lastSendAttemptMs.clear()
        lastKeyAnnounceMs.clear()
        currentUserId = ""
    }

    fun announceKeyToPeer(
        conversationId: String,
        peerUserId: String,
        requestPeerKey: Boolean = true,
    ) {
        val uid = currentUserId
        if (uid.isBlank() || peerUserId.isBlank()) return
        val now = System.currentTimeMillis()
        val last = lastKeyAnnounceMs[peerUserId] ?: 0L
        if (!requestPeerKey && now - last < 10_000L) return
        if (requestPeerKey && now - last < 4_000L) return
        lastKeyAnnounceMs[peerUserId] = now

        scope.launch {
            val pair = runCatching { E2eeCryptoManager.getOrCreateIdentityKeyPair(context, uid) }.getOrNull()
                ?: return@launch
            val pubB64 = E2eeCryptoManager.encodePublicKey(pair.public)
            realtimeClient.broadcastE2eePubKey(
                conversationId = conversationId,
                senderId = uid,
                recipientId = peerUserId,
                pubKeyB64 = pubB64,
                isRequest = requestPeerKey,
            )
        }
    }

    fun enqueueAndSendMedia(item: PendingE2eeMediaItem) {
        val uid = currentUserId
        if (uid.isBlank()) return
        chatCache.enqueuePendingE2eeMedia(uid, item)
        scope.launch {
            transmitPendingItem(item)
        }
    }

    private fun announceKeysToKnownPeers() {
        val uid = currentUserId
        if (uid.isBlank()) return
        scope.launch {
            val pair = runCatching { E2eeCryptoManager.getOrCreateIdentityKeyPair(context, uid) }.getOrNull()
                ?: return@launch
            val pubB64 = E2eeCryptoManager.encodePublicKey(pair.public)
            val convs = chatCache.loadConversations(uid).take(10)
            convs.forEach { conv ->
                val last = lastKeyAnnounceMs[conv.peer.id] ?: 0L
                val now = System.currentTimeMillis()
                if (now - last >= 15_000L) {
                    lastKeyAnnounceMs[conv.peer.id] = now
                    realtimeClient.broadcastE2eePubKey(
                        conversationId = conv.id,
                        senderId = uid,
                        recipientId = conv.peer.id,
                        pubKeyB64 = pubB64,
                        isRequest = true,
                    )
                }
            }
        }
    }

    private fun handlePubKeyReceived(event: ChatRealtimeEvent.E2eePubKeyReceived) {
        val uid = currentUserId
        if (uid.isBlank()) return
        E2eeCryptoManager.savePeerPublicKey(context, uid, event.senderId, event.pubKeyB64)
        if (event.isRequest) {
            announceKeyToPeer(event.conversationId, event.senderId, requestPeerKey = false)
        }
        scope.launch {
            val pendingForPeer = chatCache.loadPendingE2eeMedia(uid).filter { it.recipientId == event.senderId }
            pendingForPeer.forEach { item ->
                transmitPendingItem(item, force = true)
            }
        }
    }

    private suspend fun flushPendingQueue(force: Boolean) {
        val uid = currentUserId
        if (uid.isBlank()) return
        val items = chatCache.loadPendingE2eeMedia(uid)
        items.forEach { item ->
            transmitPendingItem(item, force = force)
        }
    }

    private fun flushPendingQueueForConversation(conversationId: String) {
        val uid = currentUserId
        if (uid.isBlank()) return
        scope.launch {
            val items = chatCache.loadPendingE2eeMedia(uid).filter { it.conversationId == conversationId }
            items.forEach { item ->
                transmitPendingItem(item, force = false)
            }
        }
    }

    private suspend fun transmitPendingItem(item: PendingE2eeMediaItem, force: Boolean = false) {
        val uid = currentUserId
        if (uid.isBlank()) return
        val now = System.currentTimeMillis()
        val last = lastSendAttemptMs[item.msgId] ?: 0L
        if (!force && now - last < 6_000L) return
        lastSendAttemptMs[item.msgId] = now

        val peerPubB64 = E2eeCryptoManager.getPeerPublicKey(context, uid, item.recipientId)
        if (peerPubB64 == null) {
            // Ask peer for their ECDH key; retry will fire immediately once they reply
            announceKeyToPeer(item.conversationId, item.recipientId, requestPeerKey = true)
            return
        }

        val wireBytes = SecureMediaVault.prepareWireMediaBytes(context, item.attachment)
        if (wireBytes == null) {
            // Too large for ephemeral relay; mark local-only sent so it stops retrying
            chatCache.removePendingE2eeMedia(uid, item.msgId)
            chatCache.markOutgoingMediaSent(uid, item.conversationId, item.msgId)
            realtimeClient.emitLocalEvent(ChatRealtimeEvent.E2eeMediaUpdated(item.conversationId))
            return
        }

        val envelope = packMediaEnvelope(
            kind = item.attachment.kind,
            mimeType = item.attachment.mimeType,
            label = item.attachment.label,
            caption = item.caption,
            attachmentId = item.attachment.id,
            mediaBytes = wireBytes,
        )
        val contextInfo = "${item.conversationId}|${item.msgId}"
        val encrypted = runCatching {
            E2eeCryptoManager.encryptForPeer(
                peerPublicKeyB64 = peerPubB64,
                plaintext = envelope,
                contextInfo = contextInfo,
            )
        }.getOrNull() ?: return

        val chunks = splitIntoChunks(encrypted.ciphertextB64, CHUNK_SIZE_CHARS)
        realtimeClient.broadcastE2eeMediaChunks(
            msgId = item.msgId,
            conversationId = item.conversationId,
            senderId = item.senderId,
            recipientId = item.recipientId,
            createdAt = item.createdAt,
            ephemeralPubB64 = encrypted.ephemeralPubKeyB64,
            ivB64 = encrypted.ivB64,
            contextInfo = contextInfo,
            chunks = chunks,
        )
    }

    private suspend fun handleChunkReceived(event: ChatRealtimeEvent.E2eeMediaChunkReceived) {
        val uid = currentUserId
        if (uid.isBlank()) return
        if (completedIncomingIds.contains(event.msgId)) {
            realtimeClient.broadcastE2eeMediaAck(
                msgId = event.msgId,
                conversationId = event.conversationId,
                senderId = uid,
                recipientId = event.senderId,
            )
            return
        }
        if (event.totalChunks <= 0 || event.totalChunks > MAX_CHUNKS || event.chunkIndex !in 0 until event.totalChunks) {
            return
        }

        val assembler = chunkAssemblies.computeIfAbsent(event.msgId) {
            ChunkAssembler(
                msgId = event.msgId,
                conversationId = event.conversationId,
                senderId = event.senderId,
                recipientId = event.recipientId,
                createdAt = event.createdAt,
                totalChunks = event.totalChunks,
            )
        }

        var fullCiphertext: String? = null
        var ephPub = ""
        var iv = ""
        var ctx = ""
        synchronized(assembler) {
            if (assembler.totalChunks != event.totalChunks) return
            if (event.ephemeralPubB64.isNotBlank()) assembler.ephemeralPubB64 = event.ephemeralPubB64
            if (event.ivB64.isNotBlank()) assembler.ivB64 = event.ivB64
            if (event.contextInfo.isNotBlank()) assembler.contextInfo = event.contextInfo
            assembler.chunks[event.chunkIndex] = event.dataChunk

            if (assembler.chunks.all { it != null } &&
                assembler.ephemeralPubB64.isNotBlank() &&
                assembler.ivB64.isNotBlank()
            ) {
                fullCiphertext = buildString {
                    assembler.chunks.forEach { append(it) }
                }
                ephPub = assembler.ephemeralPubB64
                iv = assembler.ivB64
                ctx = assembler.contextInfo.ifBlank { "${event.conversationId}|${event.msgId}" }
            }
        }

        val ciphertext = fullCiphertext ?: return
        chunkAssemblies.remove(event.msgId)

        val myPair = runCatching { E2eeCryptoManager.getOrCreateIdentityKeyPair(context, uid) }.getOrNull() ?: return
        val plaintext = runCatching {
            E2eeCryptoManager.decryptFromPeer(
                myPrivateKey = myPair.private,
                ephemeralPubKeyB64 = ephPub,
                ivB64 = iv,
                ciphertextB64 = ciphertext,
                contextInfo = ctx,
            )
        }.getOrNull() ?: return

        val unpacked = unpackMediaEnvelope(plaintext) ?: return
        val storedAtt = SecureMediaVault.importDecryptedBytes(
            context = context,
            bytes = unpacked.mediaBytes,
            kind = unpacked.kind,
            mimeType = unpacked.mimeType,
            label = unpacked.label,
            attachmentId = unpacked.attachmentId.ifBlank { event.msgId },
        ) ?: return

        completedIncomingIds.add(event.msgId)

        val incomingMsg = DirectMessage(
            id = event.msgId,
            conversationId = event.conversationId,
            senderId = event.senderId,
            recipientId = uid,
            body = unpacked.caption,
            clientMsgId = event.msgId,
            createdAt = event.createdAt,
            readAt = null,
            deliveryStatus = MessageDeliveryStatus.SENT,
            localAttachment = storedAtt,
        )
        chatCache.upsertMessage(uid, event.conversationId, incomingMsg)

        // Update local conversation preview for inbox without writing media to backend
        val previewFallback = when (unpacked.kind) {
            LocalMediaKind.IMAGE -> "Photo"
            LocalMediaKind.VIDEO -> "Video"
            LocalMediaKind.DOCUMENT -> unpacked.label
        }
        val convs = chatCache.loadConversations(uid)
        val idx = convs.indexOfFirst { it.id == event.conversationId }
        if (idx >= 0) {
            val existing = convs[idx]
            val updatedConv = existing.copy(
                lastMessageText = unpacked.caption.ifBlank { previewFallback },
                lastMessageSenderId = event.senderId,
                lastMessageAt = event.createdAt,
                unreadCount = existing.unreadCount + 1,
            )
            val reordered = buildList {
                add(updatedConv)
                convs.forEachIndexed { i, c -> if (i != idx) add(c) }
            }
            chatCache.saveConversations(uid, reordered)
        }

        realtimeClient.emitLocalEvent(ChatRealtimeEvent.MessageReceived(incomingMsg))
        realtimeClient.emitLocalEvent(ChatRealtimeEvent.E2eeMediaUpdated(event.conversationId))
        realtimeClient.broadcastE2eeMediaAck(
            msgId = event.msgId,
            conversationId = event.conversationId,
            senderId = uid,
            recipientId = event.senderId,
        )
    }

    private fun handleAckReceived(event: ChatRealtimeEvent.E2eeMediaAckReceived) {
        val uid = currentUserId
        if (uid.isBlank()) return
        chatCache.removePendingE2eeMedia(uid, event.msgId)
        chatCache.markOutgoingMediaSent(uid, event.conversationId, event.msgId)
        lastSendAttemptMs.remove(event.msgId)
        realtimeClient.emitLocalEvent(ChatRealtimeEvent.E2eeMediaUpdated(event.conversationId))
    }

    private fun pruneStaleAssemblies() {
        val cutoff = System.currentTimeMillis() - 120_000L
        chunkAssemblies.entries.removeIf { it.value.createdLocalMs < cutoff }
    }

    companion object {
        private const val CHUNK_SIZE_CHARS = 24_000
        private const val MAX_CHUNKS = 64

        internal data class UnpackedEnvelope(
            val kind: LocalMediaKind,
            val mimeType: String,
            val label: String,
            val caption: String,
            val attachmentId: String,
            val mediaBytes: ByteArray,
        )

        internal fun packMediaEnvelope(
            kind: LocalMediaKind,
            mimeType: String,
            label: String,
            caption: String,
            attachmentId: String,
            mediaBytes: ByteArray,
        ): ByteArray {
            val mimeB = mimeType.toByteArray(Charsets.UTF_8)
            val labelB = label.toByteArray(Charsets.UTF_8)
            val captionB = caption.toByteArray(Charsets.UTF_8)
            val attIdB = attachmentId.toByteArray(Charsets.UTF_8)

            val totalSize = 3 + 16 + mimeB.size + labelB.size + captionB.size + attIdB.size + mediaBytes.size
            val buf = ByteBuffer.allocate(totalSize)
            buf.put(0xCC.toByte())
            buf.put(0x01.toByte())
            buf.put(kind.ordinal.toByte())
            putSizedBytes(buf, mimeB)
            putSizedBytes(buf, labelB)
            putSizedBytes(buf, captionB)
            putSizedBytes(buf, attIdB)
            buf.put(mediaBytes)
            return buf.array()
        }

        internal fun unpackMediaEnvelope(bytes: ByteArray): UnpackedEnvelope? {
            if (bytes.size < 19) return null
            val buf = ByteBuffer.wrap(bytes)
            if (buf.get() != 0xCC.toByte() || buf.get() != 0x01.toByte()) return null
            val kindOrdinal = buf.get().toInt() and 0xFF
            val kind = LocalMediaKind.entries.getOrNull(kindOrdinal) ?: LocalMediaKind.IMAGE

            val mimeType = readSizedString(buf) ?: return null
            val label = readSizedString(buf) ?: return null
            val caption = readSizedString(buf) ?: return null
            val attachmentId = readSizedString(buf) ?: return null

            val mediaBytes = ByteArray(buf.remaining())
            buf.get(mediaBytes)

            return UnpackedEnvelope(
                kind = kind,
                mimeType = mimeType.ifBlank { "image/jpeg" },
                label = label.ifBlank { "Private photo" },
                caption = caption,
                attachmentId = attachmentId,
                mediaBytes = mediaBytes,
            )
        }

        private fun putSizedBytes(buf: ByteBuffer, data: ByteArray) {
            buf.putInt(data.size)
            buf.put(data)
        }

        private fun readSizedString(buf: ByteBuffer): String? {
            if (buf.remaining() < 4) return null
            val len = buf.int
            if (len < 0 || len > 65_536 || len > buf.remaining()) return null
            val arr = ByteArray(len)
            buf.get(arr)
            return String(arr, Charsets.UTF_8)
        }

        internal fun splitIntoChunks(text: String, chunkSize: Int): List<String> {
            if (text.isEmpty()) return emptyList()
            val result = ArrayList<String>((text.length + chunkSize - 1) / chunkSize)
            var idx = 0
            while (idx < text.length) {
                val end = (idx + chunkSize).coerceAtMost(text.length)
                result.add(text.substring(idx, end))
                idx = end
            }
            return result
        }
    }
}
