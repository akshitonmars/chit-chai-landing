package com.chitchai.app.data

import com.chitchai.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object DirectChatClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /** Shared HTTP client with connection pooling so chat sends & searches avoid repeated TLS handshakes. */
    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .build()
    }

    suspend fun searchUsers(
        session: UserSession,
        query: String,
        limit: Int = 25,
    ): ChatResult<List<ChatUserSummary>> {
        val payload = JSONObject()
            .put("search_query", query.trim())
            .put("max_results", limit)
            .toString()

        return when (val res = executeRequest(session, "/rest/v1/rpc/search_chat_users", "POST", payload)) {
            is ChatResult.Success -> {
                val arr = runCatching { JSONArray(res.data) }.getOrNull()
                    ?: return ChatResult.Error("Unexpected user search response.")
                val users = buildList {
                    for (i in 0 until arr.length()) {
                        parseUserSummary(arr.optJSONObject(i))?.let(::add)
                    }
                }
                ChatResult.Success(users)
            }
            is ChatResult.SchemaNotReady -> res
            is ChatResult.Unauthorized -> res
            is ChatResult.Error -> res
        }
    }

    suspend fun listConversations(session: UserSession): ChatResult<List<DirectConversation>> {
        return when (val res = executeRequest(session, "/rest/v1/rpc/list_direct_conversations", "POST", "{}")) {
            is ChatResult.Success -> {
                val arr = runCatching { JSONArray(res.data) }.getOrNull()
                    ?: return ChatResult.Error("Unexpected conversations response.")
                val conversations = buildList {
                    for (i in 0 until arr.length()) {
                        parseConversationRow(arr.optJSONObject(i))?.let(::add)
                    }
                }
                ChatResult.Success(conversations)
            }
            is ChatResult.SchemaNotReady -> res
            is ChatResult.Unauthorized -> res
            is ChatResult.Error -> res
        }
    }

    suspend fun getOrCreateConversation(
        session: UserSession,
        peerUserId: String,
    ): ChatResult<DirectConversation> {
        val payload = JSONObject()
            .put("peer_user_id", peerUserId)
            .toString()

        return when (val res = executeRequest(session, "/rest/v1/rpc/get_or_create_direct_conversation", "POST", payload)) {
            is ChatResult.Success -> {
                val trimmed = res.data.trim()
                val obj = when {
                    trimmed.startsWith("[") -> runCatching { JSONArray(trimmed).optJSONObject(0) }.getOrNull()
                    trimmed.startsWith("{") -> runCatching { JSONObject(trimmed) }.getOrNull()
                    else -> null
                }
                val parsed = parseConversationRow(obj)
                    ?: return ChatResult.Error("Could not open conversation right now.")
                ChatResult.Success(parsed)
            }
            is ChatResult.SchemaNotReady -> res
            is ChatResult.Unauthorized -> res
            is ChatResult.Error -> res
        }
    }

    suspend fun fetchMessages(
        session: UserSession,
        conversationId: String,
        limit: Int = 100,
    ): ChatResult<List<DirectMessage>> {
        val encodedConvId = encodeQueryValue(conversationId)
        val path = "/rest/v1/direct_messages?conversation_id=eq.$encodedConvId&order=created_at.desc&limit=$limit"
        return when (val res = executeRequest(session, path, "GET", null)) {
            is ChatResult.Success -> {
                val arr = runCatching { JSONArray(res.data) }.getOrNull()
                    ?: return ChatResult.Error("Unexpected message list response.")
                val parsed = buildList {
                    for (i in 0 until arr.length()) {
                        parseDirectMessage(arr.optJSONObject(i))?.let(::add)
                    }
                }.reversed()
                ChatResult.Success(parsed)
            }
            is ChatResult.SchemaNotReady -> res
            is ChatResult.Unauthorized -> res
            is ChatResult.Error -> res
        }
    }

    suspend fun sendMessage(
        session: UserSession,
        conversationId: String,
        recipientId: String,
        body: String,
        clientMsgId: String,
    ): ChatResult<DirectMessage> {
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) {
            return ChatResult.Error("Message cannot be empty.")
        }

        val payload = JSONObject()
            .put("conversation_id", conversationId)
            .put("sender_id", session.userId)
            .put("recipient_id", recipientId)
            .put("body", cleanBody)
            .put("client_msg_id", clientMsgId)
            .toString()

        val result = executeRequest(
            session = session,
            path = "/rest/v1/direct_messages",
            method = "POST",
            body = payload,
            extraHeaders = mapOf("Prefer" to "return=representation"),
        )

        return when (result) {
            is ChatResult.Success -> {
                val trimmed = result.data.trim()
                val obj = when {
                    trimmed.startsWith("[") -> runCatching { JSONArray(trimmed).optJSONObject(0) }.getOrNull()
                    trimmed.startsWith("{") -> runCatching { JSONObject(trimmed) }.getOrNull()
                    else -> null
                }
                val parsed = parseDirectMessage(obj)
                    ?: return ChatResult.Error("Unexpected response after sending message.")
                ChatResult.Success(parsed)
            }
            is ChatResult.Error -> {
                if (result.message.contains("23505") || result.message.contains("duplicate", ignoreCase = true)) {
                    fetchMessageByClientId(session, clientMsgId) ?: result
                } else {
                    result
                }
            }
            is ChatResult.SchemaNotReady -> result
            is ChatResult.Unauthorized -> result
        }
    }

    suspend fun markConversationRead(
        session: UserSession,
        conversationId: String,
        readAtIso: String = ChatTimeFormatter.nowIsoUtc(),
    ): ChatResult<Unit> {
        val encodedConvId = encodeQueryValue(conversationId)
        val encodedUserId = encodeQueryValue(session.userId)
        val path = "/rest/v1/direct_messages?conversation_id=eq.$encodedConvId&recipient_id=eq.$encodedUserId&read_at=is.null"
        val payload = JSONObject().put("read_at", readAtIso).toString()

        return when (val res = executeRequest(
            session = session,
            path = path,
            method = "PATCH",
            body = payload,
            extraHeaders = mapOf("Prefer" to "return=minimal"),
        )) {
            is ChatResult.Success -> ChatResult.Success(Unit)
            is ChatResult.SchemaNotReady -> res
            is ChatResult.Unauthorized -> res
            is ChatResult.Error -> res
        }
    }

    private suspend fun fetchMessageByClientId(
        session: UserSession,
        clientMsgId: String,
    ): ChatResult<DirectMessage>? {
        val encodedUser = encodeQueryValue(session.userId)
        val encodedClient = encodeQueryValue(clientMsgId)
        val path = "/rest/v1/direct_messages?sender_id=eq.$encodedUser&client_msg_id=eq.$encodedClient&limit=1"
        val res = executeRequest(session, path, "GET", null)
        if (res is ChatResult.Success) {
            val obj = runCatching { JSONArray(res.data).optJSONObject(0) }.getOrNull()
            parseDirectMessage(obj)?.let { return ChatResult.Success(it) }
        }
        return null
    }

    suspend fun fetchUserFullProfile(
        session: UserSession,
        targetUserId: String,
        fallbackSummary: ChatUserSummary? = null,
    ): ChatResult<ChatUserSummary> {
        val cleanId = targetUserId.trim()
        if (cleanId.isEmpty()) {
            return fallbackSummary?.let { ChatResult.Success(it) }
                ?: ChatResult.Error("Missing user profile id.")
        }

        val payload = JSONObject().put("target_user_id", cleanId).toString()
        when (val rpcRes = executeRequest(session, "/rest/v1/rpc/get_user_full_profile", "POST", payload)) {
            is ChatResult.Success -> {
                val trimmed = rpcRes.data.trim()
                val obj = when {
                    trimmed.startsWith("[") -> runCatching { JSONArray(trimmed).optJSONObject(0) }.getOrNull()
                    trimmed.startsWith("{") -> runCatching { JSONObject(trimmed) }.getOrNull()
                    else -> null
                }
                parseUserSummary(obj)?.let { parsed ->
                    return ChatResult.Success(mergeProfileWithFallback(parsed, fallbackSummary))
                }
            }
            is ChatResult.Unauthorized -> return rpcRes
            else -> Unit
        }

        // Fallback if the 20261208 migration RPC has not been applied yet:
        // try direct table read (permitted columns) or search_chat_users, merged with fallback.
        val encodedId = encodeQueryValue(cleanId)
        val tableRes = executeRequest(
            session = session,
            path = "/rest/v1/profiles?id=eq.$encodedId&select=id,username,full_name,avatar_color,bio,city,interests&limit=1",
            method = "GET",
            body = null,
        )
        if (tableRes is ChatResult.Success) {
            val obj = runCatching { JSONArray(tableRes.data).optJSONObject(0) }.getOrNull()
            parseUserSummary(obj)?.let { parsed ->
                return ChatResult.Success(mergeProfileWithFallback(parsed, fallbackSummary))
            }
        }

        val queryHint = fallbackSummary?.username.orEmpty()
        when (val searchRes = searchUsers(session, queryHint, limit = 25)) {
            is ChatResult.Success -> {
                searchRes.data.firstOrNull { it.id == cleanId }?.let { matched ->
                    return ChatResult.Success(mergeProfileWithFallback(matched, fallbackSummary))
                }
            }
            else -> Unit
        }

        return fallbackSummary?.let { ChatResult.Success(it) }
            ?: ChatResult.Error("Could not load full profile right now.")
    }

    private fun mergeProfileWithFallback(
        primary: ChatUserSummary,
        fallback: ChatUserSummary?,
    ): ChatUserSummary {
        if (fallback == null) return primary
        return primary.copy(
            username = primary.username.ifBlank { fallback.username },
            fullName = primary.fullName.ifBlank { fallback.fullName },
            avatarColor = primary.avatarColor.ifBlank { fallback.avatarColor },
            avatarUrl = primary.avatarUrl.ifBlank { fallback.avatarUrl },
            bannerUrl = primary.bannerUrl.ifBlank { fallback.bannerUrl },
            bio = primary.bio.ifBlank { fallback.bio },
            city = primary.city.ifBlank { fallback.city },
            interests = primary.interests.ifEmpty { fallback.interests },
            joinedStallIds = primary.joinedStallIds.ifEmpty { fallback.joinedStallIds },
            friendsCount = maxOf(primary.friendsCount, fallback.friendsCount),
            joinedStallsCount = maxOf(primary.joinedStallsCount, fallback.joinedStallsCount),
            isDirectFriend = primary.isDirectFriend || fallback.isDirectFriend,
        )
    }

    private fun parseStringList(arr: JSONArray?): List<String> = buildList {
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    fun parseUserSummary(obj: JSONObject?): ChatUserSummary? {
        if (obj == null) return null
        val id = obj.optString("id", "").trim()
        if (id.isEmpty()) return null
        val joinedStallIds = parseStringList(obj.optJSONArray("joined_stall_ids"))
        val joinedCount = obj.optInt("joined_stalls_count", joinedStallIds.size)
        return ChatUserSummary(
            id = id,
            username = if (obj.isNull("username")) "" else obj.optString("username", ""),
            fullName = if (obj.isNull("full_name")) "" else obj.optString("full_name", ""),
            avatarColor = obj.optString("avatar_color", "#FFCC00").ifBlank { "#FFCC00" },
            avatarUrl = if (obj.isNull("avatar_url")) "" else obj.optString("avatar_url", ""),
            bannerUrl = if (obj.isNull("banner_url")) "" else obj.optString("banner_url", ""),
            bio = if (obj.isNull("bio")) "" else obj.optString("bio", ""),
            city = if (obj.isNull("city")) "" else obj.optString("city", ""),
            interests = parseStringList(obj.optJSONArray("interests")),
            joinedStallIds = joinedStallIds,
            friendsCount = obj.optInt("friends_count", 0),
            joinedStallsCount = if (joinedCount > 0) joinedCount else joinedStallIds.size,
            isDirectFriend = obj.optBoolean("is_direct_friend", false),
        )
    }

    fun parseConversationRow(obj: JSONObject?): DirectConversation? {
        if (obj == null) return null
        val id = obj.optString("conversation_id", "").ifBlank { obj.optString("id", "") }.trim()
        val peerId = obj.optString("peer_id", "").trim()
        if (id.isEmpty() || peerId.isEmpty()) return null
        val peer = ChatUserSummary(
            id = peerId,
            username = if (obj.isNull("peer_username")) "" else obj.optString("peer_username", ""),
            fullName = if (obj.isNull("peer_full_name")) "" else obj.optString("peer_full_name", ""),
            avatarColor = obj.optString("peer_avatar_color", "#FFCC00").ifBlank { "#FFCC00" },
            avatarUrl = if (obj.isNull("peer_avatar_url")) "" else obj.optString("peer_avatar_url", ""),
            bannerUrl = if (obj.isNull("peer_banner_url")) "" else obj.optString("peer_banner_url", ""),
            bio = if (obj.isNull("peer_bio")) "" else obj.optString("peer_bio", ""),
            city = if (obj.isNull("peer_city")) "" else obj.optString("peer_city", ""),
        )
        return DirectConversation(
            id = id,
            peer = peer,
            lastMessageText = if (obj.isNull("last_message_text")) "" else obj.optString("last_message_text", ""),
            lastMessageSenderId = if (obj.isNull("last_message_sender_id")) "" else obj.optString("last_message_sender_id", ""),
            lastMessageAt = if (obj.isNull("last_message_at")) "" else obj.optString("last_message_at", ""),
            unreadCount = obj.optInt("unread_count", 0),
        )
    }

    fun parseDirectMessage(obj: JSONObject?): DirectMessage? {
        if (obj == null) return null
        val id = obj.optString("id", "").trim()
        val conversationId = obj.optString("conversation_id", "").trim()
        val senderId = obj.optString("sender_id", "").trim()
        val recipientId = obj.optString("recipient_id", "").trim()
        val body = obj.optString("body", "")
        val createdAt = obj.optString("created_at", "")
        if (conversationId.isEmpty() || senderId.isEmpty() || body.isEmpty()) return null
        val readAt = if (obj.isNull("read_at")) null else obj.optString("read_at", "").takeIf { it.isNotBlank() }
        val clientMsgId = if (obj.isNull("client_msg_id")) "" else obj.optString("client_msg_id", "")
        return DirectMessage(
            id = id.ifBlank { clientMsgId },
            conversationId = conversationId,
            senderId = senderId,
            recipientId = recipientId,
            body = body,
            clientMsgId = clientMsgId,
            createdAt = createdAt,
            readAt = readAt,
            deliveryStatus = if (readAt != null) MessageDeliveryStatus.READ else MessageDeliveryStatus.SENT,
        )
    }

    private suspend fun executeRequest(
        session: UserSession,
        path: String,
        method: String,
        body: String?,
        extraHeaders: Map<String, String> = emptyMap(),
    ): ChatResult<String> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return ChatResult.Error("Supabase credentials are not bundled in this build.")
        }

        return withContext(Dispatchers.IO) {
            try {
                val reqBuilder = Request.Builder()
                    .url("$baseUrl$path")
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer ${session.accessToken}")
                    .header("Content-Type", "application/json")
                extraHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }

                val requestBody = body?.toRequestBody(jsonMediaType)
                when (method.uppercase()) {
                    "GET" -> reqBuilder.get()
                    "POST" -> reqBuilder.post(requestBody ?: "{}".toRequestBody(jsonMediaType))
                    "PATCH" -> reqBuilder.patch(requestBody ?: "{}".toRequestBody(jsonMediaType))
                    "DELETE" -> reqBuilder.delete(requestBody)
                    else -> reqBuilder.method(method, requestBody)
                }

                httpClient.newCall(reqBuilder.build()).execute().use { response ->
                    val responseBody = response.body?.string().orEmpty()
                    val code = response.code
                    when {
                        code in 200..299 -> ChatResult.Success(responseBody)
                        code == 401 -> ChatResult.Unauthorized(
                            extractErrorMessage(responseBody, "Session expired. Refreshing authentication...")
                        )
                        isSchemaMissing(code, responseBody) -> ChatResult.SchemaNotReady(
                            "Chat database setup is pending. Run supabase/migrations/20261207_direct_chat.sql in Supabase SQL Editor."
                        )
                        else -> ChatResult.Error(
                            extractErrorMessage(responseBody, "Request failed (HTTP $code).")
                        )
                    }
                }
            } catch (e: Exception) {
                ChatResult.Error(e.localizedMessage ?: "Network error while contacting Chit Chai.")
            }
        }
    }

    private fun isSchemaMissing(httpCode: Int, body: String): Boolean {
        if (httpCode == 404) return true
        val upper = body.uppercase()
        return upper.contains("PGRST202") ||
            upper.contains("PGRST205") ||
            upper.contains("42P01") ||
            upper.contains("42883") ||
            upper.contains("COULD NOT FIND THE FUNCTION") ||
            upper.contains("COULD NOT FIND THE TABLE")
    }

    private fun extractErrorMessage(body: String, fallback: String): String {
        val obj = runCatching { JSONObject(body) }.getOrNull() ?: return fallback
        return obj.optString("message")
            .ifBlank { obj.optString("msg") }
            .ifBlank { obj.optString("hint") }
            .ifBlank { obj.optString("error_description") }
            .ifBlank { fallback }
    }

    private fun encodeQueryValue(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())
}
