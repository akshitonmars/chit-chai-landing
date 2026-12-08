package com.chitchai.app.data

import com.chitchai.app.ui.screens.mergeServerMessages
import com.chitchai.app.ui.screens.upsertSingleMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class DirectChatModelsTest {

    @Test
    fun userSummaryInitialsAndFallbackTitleWork() {
        val full = ChatUserSummary(id = "1", username = "kabir_m", fullName = "Kabir Mehta")
        assertEquals("Kabir Mehta", full.displayTitle)
        assertEquals("@kabir_m", full.handleLabel)
        assertEquals("KM", full.initials)

        val handleOnly = ChatUserSummary(id = "2", username = "rohanv", fullName = "")
        assertEquals("@rohanv", handleOnly.displayTitle)
        assertEquals("RO", handleOnly.initials)
    }

    @Test
    fun timeFormatterFormatsRelativeMinutesTodayAndClockTimeOnPastDates() {
        assertNotNull(ChatTimeFormatter.parseInstant("2026-12-07T18:24:24.123456+00:00"))
        assertNotNull(ChatTimeFormatter.parseInstant("2026-12-07T18:24:24Z"))
        assertNull(ChatTimeFormatter.parseInstant("   "))

        val now = Instant.parse("2026-12-08T09:30:00Z")
        val fiveMinAgo = "2026-12-08T09:25:00Z"
        val yesterday = "2026-12-07T07:28:00Z"

        assertEquals("5min", ChatTimeFormatter.formatMessageTime(fiveMinAgo, now, ZoneOffset.UTC))
        assertEquals("5min", ChatTimeFormatter.formatConversationTime(fiveMinAgo, now, ZoneOffset.UTC))
        assertEquals("07:28", ChatTimeFormatter.formatMessageTime(yesterday, now, ZoneOffset.UTC))
        assertEquals("Yesterday · 07:28", ChatTimeFormatter.formatConversationTime(yesterday, now, ZoneOffset.UTC))
    }

    @Test
    fun greetingBannerReflectsTimeAndUnreadSendersDynamically() {
        val empty = ChatGreetingFormatter.buildChatStatusBanner(
            firstName = "Akshit",
            conversations = emptyList(),
            currentUserId = "me",
            hourOfDay = 9,
        )
        assertEquals("Good Morning Akshit", empty.first)
        assertEquals("You got no unread chats yet", empty.second)

        val unreadFromDhruv = DirectConversation(
            id = "c1",
            peer = ChatUserSummary(id = "u2", username = "dhruv", fullName = "Dhruv Sharma"),
            lastMessageText = "Hey!",
            lastMessageSenderId = "u2",
            lastMessageAt = "2026-12-08T09:25:00Z",
            unreadCount = 10,
        )
        val singleUnread = ChatGreetingFormatter.buildChatStatusBanner(
            firstName = "Akshit",
            conversations = listOf(unreadFromDhruv),
            currentUserId = "me",
            hourOfDay = 9,
        )
        assertEquals("Hey there,", singleUnread.first)
        assertEquals("Hurry up! You got 10 unread from Dhruv.", singleUnread.second)
    }

    @Test
    fun upsertReconcilesOptimisticMessageByClientMsgIdWithoutDuplicates() {
        val optimistic = DirectMessage(
            id = "client-123",
            conversationId = "conv-1",
            senderId = "user-a",
            recipientId = "user-b",
            body = "Hello there",
            clientMsgId = "client-123",
            createdAt = "2026-12-07T18:24:24Z",
            deliveryStatus = MessageDeliveryStatus.SENDING,
        )
        val committed = DirectMessage(
            id = "server-uuid-999",
            conversationId = "conv-1",
            senderId = "user-a",
            recipientId = "user-b",
            body = "Hello there",
            clientMsgId = "client-123",
            createdAt = "2026-12-07T18:24:25+00:00",
            deliveryStatus = MessageDeliveryStatus.SENT,
        )

        val afterOptimistic = upsertSingleMessage(emptyList(), optimistic)
        assertEquals(1, afterOptimistic.size)

        val afterCommit = upsertSingleMessage(afterOptimistic, committed)
        assertEquals(1, afterCommit.size)
        assertEquals("server-uuid-999", afterCommit.first().id)
        assertEquals(MessageDeliveryStatus.SENT, afterCommit.first().deliveryStatus)
    }

    @Test
    fun mergeServerMessagesKeepsUnsentFailedAndLocalOnlyMediaMessages() {
        val failedLocal = DirectMessage(
            id = "client-fail",
            conversationId = "conv-1",
            senderId = "user-a",
            recipientId = "user-b",
            body = "Retry me",
            clientMsgId = "client-fail",
            createdAt = "2026-12-07T18:25:00Z",
            deliveryStatus = MessageDeliveryStatus.FAILED,
        )
        val localOnlyMedia = DirectMessage(
            id = "local_media_1",
            conversationId = "conv-1",
            senderId = "user-a",
            recipientId = "user-b",
            body = "",
            clientMsgId = "local_media_1",
            createdAt = "2026-12-07T18:26:00Z",
            deliveryStatus = MessageDeliveryStatus.SENT,
            localAttachment = LocalMediaAttachment(
                id = "att-1",
                kind = LocalMediaKind.IMAGE,
                mimeType = "image/jpeg",
                sizeBytes = 2048L,
                label = "Private photo",
                encryptedFileName = "att-1.enc",
            ),
        )
        val serverMsg = DirectMessage(
            id = "server-1",
            conversationId = "conv-1",
            senderId = "user-b",
            recipientId = "user-a",
            body = "Hey!",
            clientMsgId = "c-1",
            createdAt = "2026-12-07T18:24:00Z",
            deliveryStatus = MessageDeliveryStatus.SENT,
        )

        val merged = mergeServerMessages(listOf(failedLocal, localOnlyMedia), listOf(serverMsg))
        assertEquals(3, merged.size)
        assertEquals("server-1", merged[0].id)
        assertEquals("client-fail", merged[1].id)
        assertEquals("local_media_1", merged[2].id)
        assertNotNull(merged[2].localAttachment)
    }

    @Test
    fun upsertPreservesReadReceiptWhenBroadcastOrCommitLacksReadAt() {
        val readMsg = DirectMessage(
            id = "server-42",
            conversationId = "conv-1",
            senderId = "user-a",
            recipientId = "user-b",
            body = "Seen already",
            clientMsgId = "c-42",
            createdAt = "2026-12-07T18:24:00Z",
            readAt = "2026-12-07T18:24:10Z",
            deliveryStatus = MessageDeliveryStatus.READ,
        )
        val staleUpdate = readMsg.copy(
            readAt = null,
            deliveryStatus = MessageDeliveryStatus.SENT,
        )

        val merged = upsertSingleMessage(listOf(readMsg), staleUpdate)
        assertEquals(1, merged.size)
        assertEquals(MessageDeliveryStatus.READ, merged.first().deliveryStatus)
        assertEquals("2026-12-07T18:24:10Z", merged.first().readAt)
    }

    @Test
    fun e2eeMediaEncryptionAndDecryptionRoundTripsAndVerifiesAad() {
        val bobPair = E2eeCryptoManager.generateEcKeyPair()
        val bobPubB64 = E2eeCryptoManager.encodePublicKey(bobPair.public)
        val secretMedia = ByteArray(1024) { (it * 31).toByte() }
        val contextInfo = "conv-99|msg-77"

        val encrypted = E2eeCryptoManager.encryptForPeer(
            peerPublicKeyB64 = bobPubB64,
            plaintext = secretMedia,
            contextInfo = contextInfo,
        )

        val decrypted = E2eeCryptoManager.decryptFromPeer(
            myPrivateKey = bobPair.private,
            ephemeralPubKeyB64 = encrypted.ephemeralPubKeyB64,
            ivB64 = encrypted.ivB64,
            ciphertextB64 = encrypted.ciphertextB64,
            contextInfo = contextInfo,
        )
        assertEquals(secretMedia.toList(), decrypted.toList())

        val tamperedFailed = runCatching {
            E2eeCryptoManager.decryptFromPeer(
                myPrivateKey = bobPair.private,
                ephemeralPubKeyB64 = encrypted.ephemeralPubKeyB64,
                ivB64 = encrypted.ivB64,
                ciphertextB64 = encrypted.ciphertextB64,
                contextInfo = "conv-99|wrong-msg",
            )
        }.isFailure
        assertEquals(true, tamperedFailed)
    }

    @Test
    fun mediaEnvelopePacksUnpacksAndChunksCleanly() {
        val raw = ByteArray(5000) { (it % 251).toByte() }
        val packed = E2eeMediaCoordinator.packMediaEnvelope(
            kind = LocalMediaKind.IMAGE,
            mimeType = "image/jpeg",
            label = "Private photo",
            caption = "Chai time!",
            attachmentId = "att-77",
            mediaBytes = raw,
        )
        val unpacked = E2eeMediaCoordinator.unpackMediaEnvelope(packed)
        assertNotNull(unpacked)
        assertEquals(LocalMediaKind.IMAGE, unpacked!!.kind)
        assertEquals("image/jpeg", unpacked.mimeType)
        assertEquals("Private photo", unpacked.label)
        assertEquals("Chai time!", unpacked.caption)
        assertEquals("att-77", unpacked.attachmentId)
        assertEquals(raw.toList(), unpacked.mediaBytes.toList())

        val chunks = E2eeMediaCoordinator.splitIntoChunks("abcdefghij", 4)
        assertEquals(listOf("abcd", "efgh", "ij"), chunks)
    }
}
