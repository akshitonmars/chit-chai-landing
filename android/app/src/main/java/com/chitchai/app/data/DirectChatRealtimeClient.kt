package com.chitchai.app.data

import com.chitchai.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

enum class RealtimeConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
}

sealed interface ChatRealtimeEvent {
    data class MessageReceived(val message: DirectMessage) : ChatRealtimeEvent
    data class ConversationRead(val conversationId: String, val readerId: String, val readAt: String) : ChatRealtimeEvent
    data class TypingReceived(val conversationId: String, val senderId: String) : ChatRealtimeEvent
    data object InboxSyncRequested : ChatRealtimeEvent
    data class ThreadSyncRequested(val conversationId: String) : ChatRealtimeEvent
}

/**
 * Persistent Supabase Realtime Phoenix v1 WebSocket + REST Broadcast client for instant
 * 1-on-1 direct messaging, live typing indicators, read receipts, and automatic Postgres sync.
 */
class DirectChatRealtimeClient {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refCounter = AtomicInteger(1)
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val joinedTopics = ConcurrentHashMap.newKeySet<String>()

    private val _connectionState = MutableStateFlow(RealtimeConnectionState.DISCONNECTED)
    val connectionState: StateFlow<RealtimeConnectionState> = _connectionState.asStateFlow()

    private val _events = MutableSharedFlow<ChatRealtimeEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<ChatRealtimeEvent> = _events.asSharedFlow()

    @Volatile
    var onRefreshSession: (suspend (Boolean) -> UserSession?)? = null

    @Volatile
    private var currentSession: UserSession? = null

    @Volatile
    private var activeConversationId: String? = null

    @Volatile
    private var socket: WebSocket? = null

    @Volatile
    private var shouldStayConnected = false

    @Volatile
    private var pendingHeartbeatRef: String? = null

    @Volatile
    private var inboxJoinRef: String? = null

    @Volatile
    private var dmJoinRef: String? = null

    private var heartbeatJob: Job? = null
    private var heartbeatTimeoutJob: Job? = null
    private var reconnectJob: Job? = null
    private var connectJob: Job? = null
    private var reconnectAttempt = 0

    fun connect(session: UserSession) {
        val previousUser = currentSession?.userId
        val previousToken = currentSession?.accessToken
        currentSession = session
        shouldStayConnected = true

        if (socket != null && previousUser == session.userId &&
            (_connectionState.value == RealtimeConnectionState.CONNECTED ||
                _connectionState.value == RealtimeConnectionState.CONNECTING)
        ) {
            if (previousToken != session.accessToken && _connectionState.value == RealtimeConnectionState.CONNECTED) {
                pushAccessTokenUpdate(session.accessToken)
            }
            return
        }

        if (previousUser != session.userId) {
            tearDownSocket()
        }
        launchOpenWebSocket()
    }

    fun ensureConnected(session: UserSession) {
        currentSession = session
        shouldStayConnected = true
        if (socket == null || _connectionState.value == RealtimeConnectionState.DISCONNECTED) {
            reconnectAttempt = 0
            reconnectJob?.cancel()
            launchOpenWebSocket()
        } else {
            _events.tryEmit(ChatRealtimeEvent.InboxSyncRequested)
            activeConversationId?.let { convId ->
                _events.tryEmit(ChatRealtimeEvent.ThreadSyncRequested(convId))
            }
        }
    }

    fun updateSessionToken(session: UserSession) {
        currentSession = session
        if (_connectionState.value == RealtimeConnectionState.CONNECTED) {
            pushAccessTokenUpdate(session.accessToken)
        }
    }

    fun setActiveConversation(conversationId: String?) {
        val previous = activeConversationId
        if (previous == conversationId) return
        if (previous != null) {
            val prevTopic = "realtime:dm:$previous"
            joinedTopics.remove(prevTopic)
            sendLeave(prevTopic)
        }
        activeConversationId = conversationId
        if (conversationId != null && socket != null &&
            (_connectionState.value == RealtimeConnectionState.CONNECTED ||
                _connectionState.value == RealtimeConnectionState.CONNECTING)
        ) {
            joinConversationChannel(conversationId)
        }
    }

    fun broadcastMessage(message: DirectMessage) {
        val payloadObj = JSONObject()
            .put("id", message.id)
            .put("conversation_id", message.conversationId)
            .put("sender_id", message.senderId)
            .put("recipient_id", message.recipientId)
            .put("body", message.body)
            .put("client_msg_id", message.clientMsgId)
            .put("created_at", message.createdAt)

        val dmTopic = "realtime:dm:${message.conversationId}"
        val dmJoinedOverWs = socket != null &&
            _connectionState.value == RealtimeConnectionState.CONNECTED &&
            joinedTopics.contains(dmTopic)

        if (dmJoinedOverWs) {
            sendBroadcast(
                topic = dmTopic,
                eventName = "dm_message",
                data = payloadObj,
            )
        }

        // Recipient's inbox topic is not joined by the sender, so deliver via Supabase
        // Realtime REST broadcast (and include dm subtopic if WS join is still settling).
        val restMessages = mutableListOf<Triple<String, String, JSONObject>>(
            Triple("inbox:${message.recipientId}", "inbox_message", payloadObj)
        )
        if (!dmJoinedOverWs) {
            restMessages.add(Triple("dm:${message.conversationId}", "dm_message", payloadObj))
        }
        sendBroadcastBatchOverRest(restMessages)
    }

    fun broadcastTyping(conversationId: String, senderId: String) {
        val dmTopic = "realtime:dm:$conversationId"
        if (_connectionState.value != RealtimeConnectionState.CONNECTED || !joinedTopics.contains(dmTopic)) return
        sendBroadcast(
            topic = dmTopic,
            eventName = "typing",
            data = JSONObject()
                .put("conversation_id", conversationId)
                .put("sender_id", senderId),
        )
    }

    fun broadcastRead(conversationId: String, readerId: String, readAtIso: String) {
        val dmTopic = "realtime:dm:$conversationId"
        if (_connectionState.value != RealtimeConnectionState.CONNECTED || !joinedTopics.contains(dmTopic)) return
        sendBroadcast(
            topic = dmTopic,
            eventName = "read_receipt",
            data = JSONObject()
                .put("conversation_id", conversationId)
                .put("reader_id", readerId)
                .put("read_at", readAtIso),
        )
    }

    fun disconnect() {
        shouldStayConnected = false
        activeConversationId = null
        currentSession = null
        connectJob?.cancel()
        connectJob = null
        reconnectJob?.cancel()
        reconnectJob = null
        tearDownSocket()
        _connectionState.value = RealtimeConnectionState.DISCONNECTED
    }

    private fun launchOpenWebSocket(forceRefreshToken: Boolean = false) {
        connectJob?.cancel()
        connectJob = scope.launch {
            val baseSess = currentSession ?: return@launch
            val nowSec = System.currentTimeMillis() / 1000L
            val tokenExpiringSoon = baseSess.expiresAtEpochSec > 0L && nowSec > baseSess.expiresAtEpochSec - 90L
            val freshSess = if (forceRefreshToken || tokenExpiringSoon) {
                onRefreshSession?.invoke(forceRefreshToken)?.also { currentSession = it } ?: baseSess
            } else {
                baseSess
            }
            if (!shouldStayConnected) return@launch
            openWebSocketWithSession(freshSess)
        }
    }

    private fun openWebSocketWithSession(session: UserSession) {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) return

        val wsBase = when {
            baseUrl.startsWith("https://") -> "wss://" + baseUrl.removePrefix("https://")
            baseUrl.startsWith("http://") -> "ws://" + baseUrl.removePrefix("http://")
            else -> return
        }
        val encodedKey = URLEncoder.encode(anonKey, Charsets.UTF_8.name())
        val wsUrl = "$wsBase/realtime/v1/websocket?apikey=$encodedKey&vsn=1.0.0"

        tearDownSocket()
        _connectionState.value = RealtimeConnectionState.CONNECTING

        val request = Request.Builder().url(wsUrl).build()
        socket = DirectChatClient.httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (socket !== webSocket) return
                reconnectAttempt = 0
                joinedTopics.clear()
                startHeartbeat()
                val latestSession = currentSession ?: session
                joinInboxChannel(latestSession)
                activeConversationId?.let(::joinConversationChannel)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (socket !== webSocket) return
                handleIncomingFrame(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (socket !== webSocket) return
                handleDisconnected()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (socket !== webSocket) return
                handleDisconnected()
            }
        })
    }

    private fun handleDisconnected() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        heartbeatTimeoutJob?.cancel()
        heartbeatTimeoutJob = null
        pendingHeartbeatRef = null
        inboxJoinRef = null
        dmJoinRef = null
        joinedTopics.clear()
        socket = null
        _connectionState.value = RealtimeConnectionState.DISCONNECTED
        if (shouldStayConnected && currentSession != null) {
            scheduleReconnect()
        }
    }

    private fun scheduleReconnect(forceRefreshToken: Boolean = false) {
        if (reconnectJob?.isActive == true) return
        val delaysMs = longArrayOf(1_000L, 2_000L, 4_000L, 8_000L, 15_000L)
        val waitMs = delaysMs[reconnectAttempt.coerceAtMost(delaysMs.lastIndex)]
        reconnectAttempt++
        reconnectJob = scope.launch {
            delay(waitMs)
            if (shouldStayConnected && currentSession != null && socket == null) {
                launchOpenWebSocket(forceRefreshToken = forceRefreshToken)
            }
        }
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatTimeoutJob?.cancel()
        pendingHeartbeatRef = null
        heartbeatJob = scope.launch {
            while (shouldStayConnected && socket != null) {
                delay(25_000L)
                if (!shouldStayConnected || socket == null) break
                val hbRef = sendFrame(
                    topic = "phoenix",
                    event = "heartbeat",
                    payload = JSONObject(),
                )
                pendingHeartbeatRef = hbRef
                heartbeatTimeoutJob?.cancel()
                heartbeatTimeoutJob = scope.launch {
                    delay(10_000L)
                    if (pendingHeartbeatRef == hbRef && shouldStayConnected) {
                        tearDownSocket()
                        _connectionState.value = RealtimeConnectionState.DISCONNECTED
                        scheduleReconnect()
                    }
                }
            }
        }
    }

    private fun joinInboxChannel(session: UserSession) {
        val pgFilters = JSONArray()
            .put(
                JSONObject()
                    .put("event", "INSERT")
                    .put("schema", "public")
                    .put("table", "direct_messages")
                    .put("filter", "recipient_id=eq.${session.userId}")
            )
            .put(
                JSONObject()
                    .put("event", "INSERT")
                    .put("schema", "public")
                    .put("table", "direct_messages")
                    .put("filter", "sender_id=eq.${session.userId}")
            )
            .put(
                JSONObject()
                    .put("event", "UPDATE")
                    .put("schema", "public")
                    .put("table", "direct_messages")
                    .put("filter", "sender_id=eq.${session.userId}")
            )
            .put(
                JSONObject()
                    .put("event", "UPDATE")
                    .put("schema", "public")
                    .put("table", "direct_messages")
                    .put("filter", "recipient_id=eq.${session.userId}")
            )

        val config = JSONObject()
            .put("broadcast", JSONObject().put("ack", false).put("self", false))
            .put("presence", JSONObject().put("key", "").put("enabled", false))
            .put("private", false)
            .put("postgres_changes", pgFilters)

        inboxJoinRef = sendFrame(
            topic = "realtime:inbox:${session.userId}",
            event = "phx_join",
            payload = JSONObject()
                .put("config", config)
                .put("access_token", session.accessToken),
        )
    }

    private fun joinConversationChannel(conversationId: String) {
        val session = currentSession ?: return
        val config = JSONObject()
            .put("broadcast", JSONObject().put("ack", false).put("self", false))
            .put("presence", JSONObject().put("key", "").put("enabled", false))
            .put("private", false)

        dmJoinRef = sendFrame(
            topic = "realtime:dm:$conversationId",
            event = "phx_join",
            payload = JSONObject()
                .put("config", config)
                .put("access_token", session.accessToken),
        )
    }

    private fun pushAccessTokenUpdate(token: String) {
        val session = currentSession ?: return
        val payload = JSONObject().put("access_token", token)
        sendFrame("realtime:inbox:${session.userId}", "access_token", payload)
        activeConversationId?.let { convId ->
            sendFrame("realtime:dm:$convId", "access_token", payload)
        }
    }

    private fun sendBroadcast(topic: String, eventName: String, data: JSONObject) {
        val payload = JSONObject()
            .put("type", "broadcast")
            .put("event", eventName)
            .put("payload", data)
        sendFrame(topic = topic, event = "broadcast", payload = payload)
    }

    private fun sendBroadcastBatchOverRest(items: List<Triple<String, String, JSONObject>>) {
        val session = currentSession ?: return
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty() || items.isEmpty()) return

        scope.launch {
            runCatching {
                val activeSess = onRefreshSession?.invoke(false)?.also { currentSession = it } ?: session
                val messagesArr = JSONArray()
                items.forEach { (subTopic, eventName, data) ->
                    messagesArr.put(
                        JSONObject()
                            .put("topic", subTopic)
                            .put("event", eventName)
                            .put("payload", data)
                            .put("private", false)
                    )
                }
                val body = JSONObject().put("messages", messagesArr).toString()
                val req = Request.Builder()
                    .url("$baseUrl/realtime/v1/api/broadcast")
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer ${activeSess.accessToken}")
                    .header("Content-Type", "application/json")
                    .post(body.toRequestBody(jsonMediaType))
                    .build()
                DirectChatClient.httpClient.newCall(req).execute().close()
            }
        }
    }

    private fun sendLeave(topic: String) {
        sendFrame(topic = topic, event = "phx_leave", payload = JSONObject())
    }

    private fun sendFrame(topic: String, event: String, payload: JSONObject): String {
        val ref = refCounter.getAndIncrement().toString()
        val frame = JSONObject()
            .put("topic", topic)
            .put("event", event)
            .put("payload", payload)
            .put("ref", ref)
            .toString()
        socket?.send(frame)
        return ref
    }

    private fun handleIncomingFrame(rawText: String) {
        val frame = runCatching { JSONObject(rawText) }.getOrNull() ?: return
        val topic = frame.optString("topic", "")
        val event = frame.optString("event", "")
        val ref = frame.optString("ref", "")
        val payload = frame.optJSONObject("payload") ?: return

        when (event) {
            "phx_reply" -> {
                val status = payload.optString("status", "")
                if (topic == "phoenix" && ref == pendingHeartbeatRef) {
                    pendingHeartbeatRef = null
                    heartbeatTimeoutJob?.cancel()
                    return
                }
                if (status == "ok") {
                    if (topic.startsWith("realtime:inbox:") && (ref == inboxJoinRef || inboxJoinRef == null)) {
                        joinedTopics.add(topic)
                        _connectionState.value = RealtimeConnectionState.CONNECTED
                        _events.tryEmit(ChatRealtimeEvent.InboxSyncRequested)
                        activeConversationId?.let { convId ->
                            _events.tryEmit(ChatRealtimeEvent.ThreadSyncRequested(convId))
                        }
                    } else if (topic.startsWith("realtime:dm:")) {
                        joinedTopics.add(topic)
                        val convId = topic.removePrefix("realtime:dm:")
                        if (convId.isNotBlank()) {
                            _events.tryEmit(ChatRealtimeEvent.ThreadSyncRequested(convId))
                        }
                    }
                } else if (status == "error") {
                    joinedTopics.remove(topic)
                    val responseStr = payload.optJSONObject("response")?.toString().orEmpty()
                    val isAuthError = responseStr.contains("jwt", ignoreCase = true) ||
                        responseStr.contains("token", ignoreCase = true) ||
                        responseStr.contains("expired", ignoreCase = true) ||
                        responseStr.contains("unauthorized", ignoreCase = true)
                    if (topic.startsWith("realtime:inbox:")) {
                        tearDownSocket()
                        _connectionState.value = RealtimeConnectionState.DISCONNECTED
                        if (shouldStayConnected) {
                            scheduleReconnect(forceRefreshToken = isAuthError)
                        }
                    }
                }
            }

            "phx_error", "phx_close" -> {
                joinedTopics.remove(topic)
                if (topic.startsWith("realtime:inbox:")) {
                    tearDownSocket()
                    _connectionState.value = RealtimeConnectionState.DISCONNECTED
                    if (shouldStayConnected) {
                        scheduleReconnect(forceRefreshToken = true)
                    }
                } else if (topic.startsWith("realtime:dm:")) {
                    val convId = topic.removePrefix("realtime:dm:")
                    if (convId == activeConversationId && _connectionState.value == RealtimeConnectionState.CONNECTED) {
                        joinConversationChannel(convId)
                    }
                }
            }

            "broadcast" -> {
                val broadcastEvent = payload.optString("event", "")
                val inner = payload.optJSONObject("payload") ?: return
                when (broadcastEvent) {
                    "dm_message", "inbox_message" -> {
                        val msg = DirectChatClient.parseDirectMessage(inner)
                        if (msg != null) {
                            _events.tryEmit(ChatRealtimeEvent.MessageReceived(msg))
                        }
                        if (broadcastEvent == "inbox_message") {
                            _events.tryEmit(ChatRealtimeEvent.InboxSyncRequested)
                        }
                    }
                    "typing" -> {
                        val convId = inner.optString("conversation_id", "")
                        val senderId = inner.optString("sender_id", "")
                        if (convId.isNotBlank() && senderId.isNotBlank() && senderId != currentSession?.userId) {
                            _events.tryEmit(ChatRealtimeEvent.TypingReceived(convId, senderId))
                        }
                    }
                    "read_receipt" -> {
                        val convId = inner.optString("conversation_id", "")
                        val readerId = inner.optString("reader_id", "")
                        val readAt = inner.optString("read_at", ChatTimeFormatter.nowIsoUtc())
                        if (convId.isNotBlank() && readerId.isNotBlank() && readerId != currentSession?.userId) {
                            _events.tryEmit(ChatRealtimeEvent.ConversationRead(convId, readerId, readAt))
                        }
                    }
                }
            }

            "postgres_changes" -> {
                val data = payload.optJSONObject("data") ?: return
                val changeType = data.optString("type", "").uppercase()
                val record = data.optJSONObject("record") ?: return
                val msg = DirectChatClient.parseDirectMessage(record) ?: return
                if (changeType == "INSERT") {
                    _events.tryEmit(ChatRealtimeEvent.MessageReceived(msg))
                    _events.tryEmit(ChatRealtimeEvent.InboxSyncRequested)
                } else if (changeType == "UPDATE" && msg.readAt != null) {
                    _events.tryEmit(
                        ChatRealtimeEvent.ConversationRead(
                            conversationId = msg.conversationId,
                            readerId = msg.recipientId,
                            readAt = msg.readAt,
                        )
                    )
                }
            }
        }
    }

    private fun tearDownSocket() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        heartbeatTimeoutJob?.cancel()
        heartbeatTimeoutJob = null
        pendingHeartbeatRef = null
        inboxJoinRef = null
        dmJoinRef = null
        joinedTopics.clear()
        val oldSocket = socket
        socket = null
        oldSocket?.close(1000, "Reset")
    }
}
