package com.chitchai.app.data

import android.content.Context
import com.chitchai.app.ui.screens.upsertSingleMessage
import org.json.JSONArray
import org.json.JSONObject

data class PendingE2eeMediaItem(
    val msgId: String,
    val conversationId: String,
    val senderId: String,
    val recipientId: String,
    val createdAt: String,
    val caption: String,
    val attachment: LocalMediaAttachment,
)

/**
 * Lightweight per-user local cache so existing conversations, recent messages,
 * encrypted on-device media attachments, and pending E2EE deliveries appear instantaneously.
 */
class LocalChatCache(context: Context) {
    private val prefs = context.getSharedPreferences("chitchai_chat_cache_v1", Context.MODE_PRIVATE)

    fun loadConversations(userId: String): List<DirectConversation> {
        val raw = prefs.getString("convs_$userId", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "")
                val peerObj = obj.optJSONObject("peer") ?: continue
                val interestsArr = peerObj.optJSONArray("interests")
                val interests = buildList {
                    if (interestsArr != null) {
                        for (j in 0 until interestsArr.length()) {
                            interestsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
                val joinedArr = peerObj.optJSONArray("joinedStallIds")
                val joinedIds = buildList {
                    if (joinedArr != null) {
                        for (j in 0 until joinedArr.length()) {
                            joinedArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
                val peer = ChatUserSummary(
                    id = peerObj.optString("id", ""),
                    username = peerObj.optString("username", ""),
                    fullName = peerObj.optString("fullName", ""),
                    avatarColor = peerObj.optString("avatarColor", "#FFCC00").ifBlank { "#FFCC00" },
                    avatarUrl = peerObj.optString("avatarUrl", ""),
                    bannerUrl = peerObj.optString("bannerUrl", ""),
                    bio = peerObj.optString("bio", ""),
                    city = peerObj.optString("city", ""),
                    interests = interests,
                    joinedStallIds = joinedIds,
                    friendsCount = peerObj.optInt("friendsCount", 0),
                    joinedStallsCount = peerObj.optInt("joinedStallsCount", joinedIds.size),
                    isDirectFriend = peerObj.optBoolean("isDirectFriend", true),
                )
                if (id.isNotBlank() && peer.id.isNotBlank()) {
                    add(
                        DirectConversation(
                            id = id,
                            peer = peer,
                            lastMessageText = obj.optString("lastMessageText", ""),
                            lastMessageSenderId = obj.optString("lastMessageSenderId", ""),
                            lastMessageAt = obj.optString("lastMessageAt", ""),
                            unreadCount = obj.optInt("unreadCount", 0),
                        )
                    )
                }
            }
        }
    }

    fun saveConversations(userId: String, conversations: List<DirectConversation>) {
        val arr = JSONArray()
        conversations.take(50).forEach { conv ->
            val peerObj = JSONObject()
                .put("id", conv.peer.id)
                .put("username", conv.peer.username)
                .put("fullName", conv.peer.fullName)
                .put("avatarColor", conv.peer.avatarColor)
                .put("avatarUrl", conv.peer.avatarUrl)
                .put("bannerUrl", conv.peer.bannerUrl)
                .put("bio", conv.peer.bio)
                .put("city", conv.peer.city)
                .put("interests", JSONArray().apply { conv.peer.interests.forEach { put(it) } })
                .put("joinedStallIds", JSONArray().apply { conv.peer.joinedStallIds.forEach { put(it) } })
                .put("friendsCount", conv.peer.friendsCount)
                .put("joinedStallsCount", conv.peer.joinedStallsCount)
                .put("isDirectFriend", conv.peer.isDirectFriend)
            arr.put(
                JSONObject()
                    .put("id", conv.id)
                    .put("peer", peerObj)
                    .put("lastMessageText", conv.lastMessageText)
                    .put("lastMessageSenderId", conv.lastMessageSenderId)
                    .put("lastMessageAt", conv.lastMessageAt)
                    .put("unreadCount", conv.unreadCount)
            )
        }
        prefs.edit().putString("convs_$userId", arr.toString()).apply()
    }

    @Synchronized
    fun loadMessages(userId: String, conversationId: String): List<DirectMessage> {
        val raw = prefs.getString("msgs_${userId}_$conversationId", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "")
                val body = obj.optString("body", "")
                val attObj = obj.optJSONObject("attachment")
                val attachment = attObj?.let { parseAttachment(it) }
                if (id.isBlank() || (body.isBlank() && attachment == null)) continue
                val readAt = obj.optString("readAt", "").takeIf { it.isNotBlank() }
                val statusName = obj.optString("status", MessageDeliveryStatus.SENT.name)
                val status = runCatching { MessageDeliveryStatus.valueOf(statusName) }
                    .getOrDefault(if (readAt != null) MessageDeliveryStatus.READ else MessageDeliveryStatus.SENT)
                add(
                    DirectMessage(
                        id = id,
                        conversationId = obj.optString("conversationId", conversationId),
                        senderId = obj.optString("senderId", ""),
                        recipientId = obj.optString("recipientId", ""),
                        body = body,
                        clientMsgId = obj.optString("clientMsgId", ""),
                        createdAt = obj.optString("createdAt", ""),
                        readAt = readAt,
                        deliveryStatus = status,
                        localAttachment = attachment,
                    )
                )
            }
        }
    }

    @Synchronized
    fun saveMessages(userId: String, conversationId: String, messages: List<DirectMessage>) {
        val arr = JSONArray()
        messages.takeLast(120).forEach { msg ->
            val obj = JSONObject()
                .put("id", msg.id)
                .put("conversationId", msg.conversationId)
                .put("senderId", msg.senderId)
                .put("recipientId", msg.recipientId)
                .put("body", msg.body)
                .put("clientMsgId", msg.clientMsgId)
                .put("createdAt", msg.createdAt)
                .put("readAt", msg.readAt ?: "")
                .put("status", msg.deliveryStatus.name)
            msg.localAttachment?.let { att ->
                obj.put("attachment", serializeAttachment(att))
            }
            arr.put(obj)
        }
        prefs.edit().putString("msgs_${userId}_$conversationId", arr.toString()).apply()
    }

    @Synchronized
    fun upsertMessage(userId: String, conversationId: String, message: DirectMessage) {
        val current = loadMessages(userId, conversationId)
        val updated = upsertSingleMessage(current, message)
        saveMessages(userId, conversationId, updated)
    }

    @Synchronized
    fun markOutgoingMediaSent(userId: String, conversationId: String, msgId: String) {
        val current = loadMessages(userId, conversationId)
        val updated = current.map { msg ->
            if ((msg.id == msgId || msg.clientMsgId == msgId) && msg.deliveryStatus == MessageDeliveryStatus.SENDING) {
                msg.copy(deliveryStatus = MessageDeliveryStatus.SENT)
            } else {
                msg
            }
        }
        if (updated != current) {
            saveMessages(userId, conversationId, updated)
        }
    }

    @Synchronized
    fun loadPendingE2eeMedia(userId: String): List<PendingE2eeMediaItem> {
        val raw = prefs.getString("pending_e2ee_$userId", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val msgId = obj.optString("msgId", "")
                val convId = obj.optString("conversationId", "")
                val senderId = obj.optString("senderId", "")
                val recipientId = obj.optString("recipientId", "")
                val createdAt = obj.optString("createdAt", "")
                val caption = obj.optString("caption", "")
                val att = obj.optJSONObject("attachment")?.let { parseAttachment(it) }
                if (msgId.isNotBlank() && convId.isNotBlank() && recipientId.isNotBlank() && att != null) {
                    add(
                        PendingE2eeMediaItem(
                            msgId = msgId,
                            conversationId = convId,
                            senderId = senderId,
                            recipientId = recipientId,
                            createdAt = createdAt,
                            caption = caption,
                            attachment = att,
                        ),
                    )
                }
            }
        }
    }

    @Synchronized
    fun enqueuePendingE2eeMedia(userId: String, item: PendingE2eeMediaItem) {
        val current = loadPendingE2eeMedia(userId).filterNot { it.msgId == item.msgId }
        savePendingE2eeMedia(userId, current + item)
    }

    @Synchronized
    fun removePendingE2eeMedia(userId: String, msgId: String) {
        val current = loadPendingE2eeMedia(userId)
        val next = current.filterNot { it.msgId == msgId }
        if (next.size != current.size) {
            savePendingE2eeMedia(userId, next)
        }
    }

    private fun savePendingE2eeMedia(userId: String, items: List<PendingE2eeMediaItem>) {
        val arr = JSONArray()
        items.takeLast(25).forEach { item ->
            arr.put(
                JSONObject()
                    .put("msgId", item.msgId)
                    .put("conversationId", item.conversationId)
                    .put("senderId", item.senderId)
                    .put("recipientId", item.recipientId)
                    .put("createdAt", item.createdAt)
                    .put("caption", item.caption)
                    .put("attachment", serializeAttachment(item.attachment)),
            )
        }
        prefs.edit().putString("pending_e2ee_$userId", arr.toString()).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun serializeAttachment(att: LocalMediaAttachment): JSONObject =
        JSONObject()
            .put("id", att.id)
            .put("kind", att.kind.name)
            .put("mimeType", att.mimeType)
            .put("sizeBytes", att.sizeBytes)
            .put("label", att.label)
            .put("encryptedFileName", att.encryptedFileName)

    private fun parseAttachment(obj: JSONObject): LocalMediaAttachment? {
        val id = obj.optString("id", "")
        val encName = obj.optString("encryptedFileName", "")
        if (id.isBlank() || encName.isBlank()) return null
        val kind = runCatching {
            LocalMediaKind.valueOf(obj.optString("kind", LocalMediaKind.IMAGE.name))
        }.getOrDefault(LocalMediaKind.IMAGE)
        return LocalMediaAttachment(
            id = id,
            kind = kind,
            mimeType = obj.optString("mimeType", "application/octet-stream"),
            sizeBytes = obj.optLong("sizeBytes", 0L),
            label = obj.optString("label", "Private media"),
            encryptedFileName = encName,
        )
    }
}
