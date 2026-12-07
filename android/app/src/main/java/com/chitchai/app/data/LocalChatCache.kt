package com.chitchai.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight per-user local cache so existing conversations and recent messages
 * appear instantaneously when opening the Chat tab before network sync finishes.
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
                val peer = ChatUserSummary(
                    id = peerObj.optString("id", ""),
                    username = peerObj.optString("username", ""),
                    fullName = peerObj.optString("fullName", ""),
                    avatarColor = peerObj.optString("avatarColor", "#FFCC00").ifBlank { "#FFCC00" },
                    bio = peerObj.optString("bio", ""),
                    city = peerObj.optString("city", ""),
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
                .put("bio", conv.peer.bio)
                .put("city", conv.peer.city)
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

    fun loadMessages(userId: String, conversationId: String): List<DirectMessage> {
        val raw = prefs.getString("msgs_${userId}_$conversationId", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "")
                val body = obj.optString("body", "")
                if (id.isBlank() || body.isBlank()) continue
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
                    )
                )
            }
        }
    }

    fun saveMessages(userId: String, conversationId: String, messages: List<DirectMessage>) {
        val arr = JSONArray()
        messages.takeLast(100).forEach { msg ->
            arr.put(
                JSONObject()
                    .put("id", msg.id)
                    .put("conversationId", msg.conversationId)
                    .put("senderId", msg.senderId)
                    .put("recipientId", msg.recipientId)
                    .put("body", msg.body)
                    .put("clientMsgId", msg.clientMsgId)
                    .put("createdAt", msg.createdAt)
                    .put("readAt", msg.readAt ?: "")
                    .put("status", msg.deliveryStatus.name)
            )
        }
        prefs.edit().putString("msgs_${userId}_$conversationId", arr.toString()).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
