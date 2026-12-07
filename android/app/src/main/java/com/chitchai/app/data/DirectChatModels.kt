package com.chitchai.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ChatUserSummary(
    val id: String,
    val username: String,
    val fullName: String,
    val avatarColor: String = "#FFCC00",
    val bio: String = "",
    val city: String = "",
) {
    val displayTitle: String
        get() = fullName.trim().ifBlank {
            if (username.isNotBlank()) "@$username" else "Chit Chai Member"
        }

    val handleLabel: String
        get() = if (username.isNotBlank()) "@$username" else ""

    val initials: String
        get() {
            val parts = displayTitle.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
                parts.size == 1 -> parts[0].removePrefix("@").take(2).uppercase(Locale.US).ifBlank { "CC" }
                username.isNotBlank() -> username.take(2).uppercase(Locale.US)
                else -> "CC"
            }
        }
}

data class DirectConversation(
    val id: String,
    val peer: ChatUserSummary,
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageAt: String = "",
    val unreadCount: Int = 0,
)

enum class MessageDeliveryStatus {
    SENDING,
    SENT,
    READ,
    FAILED,
}

data class DirectMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val recipientId: String,
    val body: String,
    val clientMsgId: String = "",
    val createdAt: String,
    val readAt: String? = null,
    val deliveryStatus: MessageDeliveryStatus = if (readAt != null) {
        MessageDeliveryStatus.READ
    } else {
        MessageDeliveryStatus.SENT
    },
)

sealed interface ChatResult<out T> {
    data class Success<T>(val data: T) : ChatResult<T>
    data class SchemaNotReady(val message: String) : ChatResult<Nothing>
    data class Unauthorized(val message: String) : ChatResult<Nothing>
    data class Error(val message: String) : ChatResult<Nothing>
}

object ChatTimeFormatter {
    private val timeOnlyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val monthDayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val fullDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

    fun parseInstant(isoTimestamp: String?): Instant? {
        val raw = isoTimestamp?.trim().orEmpty()
        if (raw.isEmpty()) return null
        return runCatching { OffsetDateTime.parse(raw).toInstant() }
            .recoverCatching { Instant.parse(raw) }
            .getOrNull()
    }

    fun nowIsoUtc(): String = Instant.now().toString()

    fun formatConversationTime(isoTimestamp: String?): String {
        val instant = parseInstant(isoTimestamp) ?: return ""
        val zone = ZoneId.systemDefault()
        val zoned = instant.atZone(zone)
        val today = LocalDate.now(zone)
        val date = zoned.toLocalDate()
        return when {
            date == today -> timeOnlyFormatter.format(zoned)
            date == today.minusDays(1) -> "Yesterday"
            date.year == today.year -> monthDayFormatter.format(zoned)
            else -> fullDateFormatter.format(zoned)
        }
    }

    fun formatMessageTime(isoTimestamp: String?): String {
        val instant = parseInstant(isoTimestamp) ?: return ""
        return timeOnlyFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun formatDayHeader(isoTimestamp: String?): String {
        val instant = parseInstant(isoTimestamp) ?: return ""
        val zone = ZoneId.systemDefault()
        val date = instant.atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)
        return when {
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            date.year == today.year -> monthDayFormatter.format(date)
            else -> fullDateFormatter.format(date)
        }
    }

    fun dayKey(isoTimestamp: String?): String {
        val instant = parseInstant(isoTimestamp) ?: return ""
        return instant.atZone(ZoneId.systemDefault()).toLocalDate().toString()
    }
}
