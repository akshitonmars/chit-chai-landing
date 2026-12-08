package com.chitchai.app.data

import java.time.Duration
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
    val avatarUrl: String = "",
    val bannerUrl: String = "",
    val bio: String = "",
    val city: String = "",
    val interests: List<String> = emptyList(),
    val joinedStallIds: List<String> = emptyList(),
    val friendsCount: Int = 0,
    val joinedStallsCount: Int = 0,
    val isDirectFriend: Boolean = false,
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

enum class LocalMediaKind {
    IMAGE,
    VIDEO,
    DOCUMENT,
}

data class LocalMediaAttachment(
    val id: String,
    val kind: LocalMediaKind,
    val mimeType: String,
    val sizeBytes: Long,
    val label: String,
    val encryptedFileName: String,
)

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
    val localAttachment: LocalMediaAttachment? = null,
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

    fun formatRelativeMinutesOrHours(
        instant: Instant,
        nowInstant: Instant = Instant.now(),
    ): String {
        val minutes = Duration.between(instant, nowInstant).toMinutes().coerceAtLeast(0L)
        return when {
            minutes < 1L -> "now"
            minutes < 60L -> "${minutes}min"
            else -> "${minutes / 60L}h"
        }
    }

    fun formatConversationTime(
        isoTimestamp: String?,
        nowInstant: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val instant = parseInstant(isoTimestamp) ?: return ""
        val zoned = instant.atZone(zone)
        val today = nowInstant.atZone(zone).toLocalDate()
        val date = zoned.toLocalDate()
        val clock = timeOnlyFormatter.format(zoned)
        return when {
            date == today -> formatRelativeMinutesOrHours(instant, nowInstant)
            date == today.minusDays(1) -> "Yesterday · $clock"
            date.year == today.year -> "${monthDayFormatter.format(zoned)} · $clock"
            else -> "${fullDateFormatter.format(zoned)} · $clock"
        }
    }

    fun formatMessageTime(
        isoTimestamp: String?,
        nowInstant: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val instant = parseInstant(isoTimestamp) ?: return ""
        val zoned = instant.atZone(zone)
        val today = nowInstant.atZone(zone).toLocalDate()
        val date = zoned.toLocalDate()
        return if (date == today) {
            formatRelativeMinutesOrHours(instant, nowInstant)
        } else {
            timeOnlyFormatter.format(zoned)
        }
    }

    fun formatDayHeader(
        isoTimestamp: String?,
        nowInstant: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val instant = parseInstant(isoTimestamp) ?: return ""
        val date = instant.atZone(zone).toLocalDate()
        val today = nowInstant.atZone(zone).toLocalDate()
        return when {
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            date.year == today.year -> monthDayFormatter.format(date)
            else -> fullDateFormatter.format(date)
        }
    }

    fun dayKey(
        isoTimestamp: String?,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val instant = parseInstant(isoTimestamp) ?: return ""
        return instant.atZone(zone).toLocalDate().toString()
    }
}

object ChatGreetingFormatter {
    fun timeGreeting(hourOfDay: Int): String = when (hourOfDay) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..20 -> "Good Evening"
        else -> "Good Night"
    }

    fun buildChatStatusBanner(
        firstName: String,
        conversations: List<DirectConversation>,
        currentUserId: String,
        hourOfDay: Int,
    ): Pair<String, String> {
        val cleanName = firstName.trim()
        val unreadConvs = conversations.filter {
            it.unreadCount > 0 && it.lastMessageSenderId != currentUserId
        }
        val totalUnread = unreadConvs.sumOf { it.unreadCount }

        if (totalUnread == 0) {
            val line1 = if (cleanName.isNotEmpty()) "${timeGreeting(hourOfDay)} $cleanName" else timeGreeting(hourOfDay)
            val line2 = if (conversations.isEmpty()) {
                "You got no unread chats yet"
            } else {
                "You got no unread chats"
            }
            return line1 to line2
        }

        if (unreadConvs.size == 1) {
            val conv = unreadConvs.first()
            val senderFirst = conv.peer.displayTitle.trim()
                .substringBefore(" ")
                .ifBlank { conv.peer.displayTitle }
            return "Hey there," to "Hurry up! You got $totalUnread unread from $senderFirst."
        }

        val topConv = unreadConvs.first()
        val topSenderFirst = topConv.peer.displayTitle.trim()
            .substringBefore(" ")
            .ifBlank { topConv.peer.displayTitle }
        val others = unreadConvs.size - 1
        val line1 = if (cleanName.isNotEmpty()) "Hey $cleanName," else "Hey there,"
        val line2 = "Hurry up! You got $totalUnread unread from $topSenderFirst & $others other${if (others > 1) "s" else ""}."
        return line1 to line2
    }
}
