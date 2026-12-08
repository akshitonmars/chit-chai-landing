package com.chitchai.app.data

import com.chitchai.app.ui.screens.mergeServerMessages
import com.chitchai.app.ui.screens.upsertSingleMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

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
    fun timeFormatterParsesPostgresOffsetAndUtcTimestamps() {
        assertNotNull(ChatTimeFormatter.parseInstant("2026-12-07T18:24:24.123456+00:00"))
        assertNotNull(ChatTimeFormatter.parseInstant("2026-12-07T18:24:24Z"))
        assertNull(ChatTimeFormatter.parseInstant("   "))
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
    fun mergeServerMessagesKeepsUnsentFailedLocalMessages() {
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

        val merged = mergeServerMessages(listOf(failedLocal), listOf(serverMsg))
        assertEquals(2, merged.size)
        assertEquals("server-1", merged[0].id)
        assertEquals("client-fail", merged[1].id)
        assertEquals(MessageDeliveryStatus.FAILED, merged[1].deliveryStatus)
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
}
