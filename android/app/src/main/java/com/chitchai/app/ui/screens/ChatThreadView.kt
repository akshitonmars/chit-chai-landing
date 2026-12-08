package com.chitchai.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.chitchai.app.data.ChatRealtimeEvent
import com.chitchai.app.data.ChatResult
import com.chitchai.app.data.ChatTimeFormatter
import com.chitchai.app.data.ChatUserSummary
import com.chitchai.app.data.DirectChatClient
import com.chitchai.app.data.DirectChatRealtimeClient
import com.chitchai.app.data.DirectConversation
import com.chitchai.app.data.DirectMessage
import com.chitchai.app.data.LocalChatCache
import com.chitchai.app.data.MessageDeliveryStatus
import com.chitchai.app.data.RealtimeConnectionState
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitAmbientBackdrop
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitGlassIconButton
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.chitFrostedGlass
import com.chitchai.app.ui.theme.chitLiquidGlass
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
internal fun ChatThreadScreen(
    conversation: DirectConversation,
    session: UserSession,
    realtimeClient: DirectChatRealtimeClient,
    chatCache: LocalChatCache,
    onEnsureValidSession: suspend (Boolean) -> UserSession?,
    onConversationActivity: (DirectConversation) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val syncMutex = remember { Mutex() }

    val connectionState by realtimeClient.connectionState.collectAsState()
    val latestConversation by rememberUpdatedState(conversation)
    val latestSession by rememberUpdatedState(session)
    val latestEnsureValidSession by rememberUpdatedState(onEnsureValidSession)
    val latestOnConversationActivity by rememberUpdatedState(onConversationActivity)
    val latestConnectionState by rememberUpdatedState(connectionState)

    var messages by remember(conversation.id) {
        mutableStateOf(chatCache.loadMessages(session.userId, conversation.id))
    }
    var isLoadingInitial by remember(conversation.id) {
        mutableStateOf(messages.isEmpty())
    }
    var syncError by remember(conversation.id) { mutableStateOf("") }
    var draft by rememberSaveable(conversation.id) { mutableStateOf("") }
    var peerIsTyping by remember(conversation.id) { mutableStateOf(false) }
    var lastTypingEventAtMs by remember(conversation.id) { mutableLongStateOf(0L) }
    var lastTypingBroadcastAtMs by remember(conversation.id) { mutableLongStateOf(0L) }

    BackHandler { onBack() }

    DisposableEffect(conversation.id) {
        realtimeClient.setActiveConversation(conversation.id)
        onDispose {
            realtimeClient.setActiveConversation(null)
        }
    }

    suspend fun markAsReadNow(activeSess: UserSession) {
        val conv = latestConversation
        val nowIso = ChatTimeFormatter.nowIsoUtc()
        val hasUnread = messages.any { it.recipientId == activeSess.userId && it.readAt == null }
        if (hasUnread || conv.unreadCount > 0) {
            realtimeClient.broadcastRead(conv.id, activeSess.userId, nowIso)
            DirectChatClient.markConversationRead(activeSess, conv.id, nowIso)
            val updated = messages.map { msg ->
                if (msg.recipientId == activeSess.userId && msg.readAt == null) {
                    msg.copy(readAt = nowIso, deliveryStatus = MessageDeliveryStatus.READ)
                } else {
                    msg
                }
            }
            if (updated != messages) {
                messages = updated
                chatCache.saveMessages(activeSess.userId, conv.id, updated)
            }
            latestOnConversationActivity(conv.copy(unreadCount = 0))
        }
    }

    suspend fun syncHistoryUnlocked(silent: Boolean) {
        val conv = latestConversation
        val activeSess = latestEnsureValidSession(false) ?: latestSession
        var res = DirectChatClient.fetchMessages(activeSess, conv.id)
        if (res is ChatResult.Unauthorized) {
            latestEnsureValidSession(true)?.let { refreshed ->
                res = DirectChatClient.fetchMessages(refreshed, conv.id)
            }
        }
        when (res) {
            is ChatResult.Success -> {
                val merged = mergeServerMessages(messages, res.data)
                val latestIncomingAdded = merged.size > messages.size &&
                    merged.lastOrNull()?.senderId == conv.peer.id
                if (merged != messages) {
                    messages = merged
                    chatCache.saveMessages(activeSess.userId, conv.id, merged)
                    if (latestIncomingAdded && listState.firstVisibleItemIndex <= 2) {
                        scope.launch { listState.animateScrollToItem(0) }
                    }
                }
                syncError = ""
                markAsReadNow(activeSess)
                val latest = merged.lastOrNull()
                if (latest != null &&
                    (latest.body != conv.lastMessageText ||
                        latest.createdAt != conv.lastMessageAt ||
                        conv.unreadCount != 0)
                ) {
                    latestOnConversationActivity(
                        conv.copy(
                            lastMessageText = latest.body,
                            lastMessageSenderId = latest.senderId,
                            lastMessageAt = latest.createdAt,
                            unreadCount = 0,
                        )
                    )
                }
            }
            is ChatResult.SchemaNotReady -> {
                if (!silent || messages.isEmpty()) syncError = res.message
            }
            is ChatResult.Unauthorized -> {
                if (!silent || messages.isEmpty()) syncError = res.message
            }
            is ChatResult.Error -> {
                if (!silent || messages.isEmpty()) syncError = res.message
            }
        }
        isLoadingInitial = false
    }

    suspend fun syncHistory(silent: Boolean = true) {
        syncMutex.withLock {
            syncHistoryUnlocked(silent = silent)
        }
    }

    suspend fun trySilentThreadSync() {
        if (syncMutex.tryLock()) {
            try {
                syncHistoryUnlocked(silent = true)
            } finally {
                syncMutex.unlock()
            }
        }
    }

    LaunchedEffect(conversation.id) {
        syncHistory(silent = messages.isNotEmpty())
    }

    // Automatically re-sync whenever Realtime connects or reconnects.
    LaunchedEffect(connectionState, conversation.id) {
        if (connectionState == RealtimeConnectionState.CONNECTED) {
            syncHistory(silent = true)
        }
    }

    // Automatically re-sync when app resumes to foreground.
    DisposableEffect(lifecycleOwner, conversation.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { syncHistory(silent = true) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Foreground safety-net auto-sync loop so incoming messages always appear automatically.
    LaunchedEffect(conversation.id, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                val intervalMs = if (latestConnectionState == RealtimeConnectionState.CONNECTED) {
                    3_500L
                } else {
                    2_000L
                }
                delay(intervalMs)
                trySilentThreadSync()
            }
        }
    }

    // Auto-clear typing indicator after 3.2 seconds of inactivity
    LaunchedEffect(peerIsTyping, lastTypingEventAtMs) {
        if (peerIsTyping) {
            delay(3_200L)
            if (System.currentTimeMillis() - lastTypingEventAtMs >= 3_000L) {
                peerIsTyping = false
            }
        }
    }

    // Listen for live Broadcast + Postgres Changes events for this thread
    LaunchedEffect(conversation.id) {
        realtimeClient.events.collect { event ->
            val conv = latestConversation
            val currSess = latestSession
            when (event) {
                is ChatRealtimeEvent.MessageReceived -> {
                    val incoming = event.message
                    if (incoming.conversationId == conv.id &&
                        (incoming.senderId == conv.peer.id || incoming.senderId == currSess.userId)
                    ) {
                        if (incoming.senderId == conv.peer.id) {
                            peerIsTyping = false
                        }
                        val updated = upsertSingleMessage(messages, incoming)
                        messages = updated
                        chatCache.saveMessages(currSess.userId, conv.id, updated)
                        if (listState.firstVisibleItemIndex <= 2) {
                            scope.launch { listState.animateScrollToItem(0) }
                        }
                        if (incoming.recipientId == currSess.userId) {
                            val activeSess = latestEnsureValidSession(false) ?: currSess
                            markAsReadNow(activeSess)
                        }
                        latestOnConversationActivity(
                            conv.copy(
                                lastMessageText = incoming.body,
                                lastMessageSenderId = incoming.senderId,
                                lastMessageAt = incoming.createdAt,
                                unreadCount = 0,
                            )
                        )
                    }
                }

                is ChatRealtimeEvent.TypingReceived -> {
                    if (event.conversationId == conv.id && event.senderId == conv.peer.id) {
                        lastTypingEventAtMs = System.currentTimeMillis()
                        peerIsTyping = true
                    }
                }

                is ChatRealtimeEvent.ConversationRead -> {
                    if (event.conversationId == conv.id && event.readerId == conv.peer.id) {
                        val updated = messages.map { msg ->
                            if (msg.senderId == currSess.userId && msg.readAt == null && msg.deliveryStatus != MessageDeliveryStatus.FAILED) {
                                msg.copy(readAt = event.readAt, deliveryStatus = MessageDeliveryStatus.READ)
                            } else {
                                msg
                            }
                        }
                        if (updated != messages) {
                            messages = updated
                            chatCache.saveMessages(currSess.userId, conv.id, updated)
                        }
                    }
                }

                is ChatRealtimeEvent.ThreadSyncRequested -> {
                    if (event.conversationId == conv.id) {
                        syncHistory(silent = true)
                    }
                }

                is ChatRealtimeEvent.InboxSyncRequested -> Unit
            }
        }
    }

    fun transmitMessage(existingFailed: DirectMessage? = null) {
        val text = existingFailed?.body ?: draft.trim()
        if (text.isEmpty()) return

        val conv = latestConversation
        val currSess = latestSession
        val clientMsgId = existingFailed?.clientMsgId?.ifBlank { UUID.randomUUID().toString() }
            ?: UUID.randomUUID().toString()
        val nowIso = ChatTimeFormatter.nowIsoUtc()

        val optimistic = DirectMessage(
            id = existingFailed?.id ?: clientMsgId,
            conversationId = conv.id,
            senderId = currSess.userId,
            recipientId = conv.peer.id,
            body = text,
            clientMsgId = clientMsgId,
            createdAt = existingFailed?.createdAt ?: nowIso,
            readAt = null,
            deliveryStatus = MessageDeliveryStatus.SENDING,
        )

        if (existingFailed == null) {
            draft = ""
        }
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        messages = upsertSingleMessage(messages, optimistic)
        chatCache.saveMessages(currSess.userId, conv.id, messages)
        latestOnConversationActivity(
            conv.copy(
                lastMessageText = text,
                lastMessageSenderId = currSess.userId,
                lastMessageAt = nowIso,
                unreadCount = 0,
            )
        )
        scope.launch { listState.animateScrollToItem(0) }

        // Push immediately over Realtime WebSocket + REST broadcast for zero-delay peer delivery.
        realtimeClient.broadcastMessage(optimistic)

        // Persist durably in Supabase Postgres even if user navigates back immediately after Send.
        scope.launch {
            withContext(NonCancellable) {
                val activeSess = latestEnsureValidSession(false) ?: currSess
                var res = DirectChatClient.sendMessage(
                    session = activeSess,
                    conversationId = conv.id,
                    recipientId = conv.peer.id,
                    body = text,
                    clientMsgId = clientMsgId,
                )
                if (res is ChatResult.Unauthorized) {
                    latestEnsureValidSession(true)?.let { refreshed ->
                        res = DirectChatClient.sendMessage(
                            session = refreshed,
                            conversationId = conv.id,
                            recipientId = conv.peer.id,
                            body = text,
                            clientMsgId = clientMsgId,
                        )
                    }
                }
                when (res) {
                    is ChatResult.Success -> {
                        val committed = res.data
                        val nextMessages = upsertSingleMessage(messages, committed)
                        messages = nextMessages
                        chatCache.saveMessages(activeSess.userId, conv.id, nextMessages)
                        syncError = ""
                        latestOnConversationActivity(
                            conv.copy(
                                lastMessageText = committed.body,
                                lastMessageSenderId = committed.senderId,
                                lastMessageAt = committed.createdAt,
                                unreadCount = 0,
                            )
                        )
                    }
                    is ChatResult.Error, is ChatResult.SchemaNotReady, is ChatResult.Unauthorized -> {
                        val nextMessages = messages.map { msg ->
                            if (msg.clientMsgId == clientMsgId) {
                                msg.copy(deliveryStatus = MessageDeliveryStatus.FAILED)
                            } else {
                                msg
                            }
                        }
                        messages = nextMessages
                        chatCache.saveMessages(currSess.userId, conv.id, nextMessages)
                        syncError = when (res) {
                            is ChatResult.Error -> res.message
                            is ChatResult.SchemaNotReady -> res.message
                            is ChatResult.Unauthorized -> res.message
                            else -> ""
                        }
                    }
                }
            }
        }
    }

    val threadLiquidState = rememberLiquidState()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var composerRowHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }
    val composerRowHeightDp = with(density) { composerRowHeightPx.toDp() }
    val imeBottomDp = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val listTopPadding = if (headerHeightDp > 0.dp) headerHeightDp + 10.dp else 96.dp
    val listBottomPadding = maxOf(imeBottomDp, navBottomDp) +
        (if (composerRowHeightDp > 0.dp) composerRowHeightDp else 74.dp) + 10.dp

    Box(modifier = Modifier.fillMaxSize()) {
        // Sampling plane: ambient gradient backdrop + scrolling messages flowing behind
        // both the floating Liquid Glass Header and floating Liquid Glass Composer.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(threadLiquidState),
        ) {
            ChitAmbientBackdrop()

            when {
                isLoadingInitial -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = listTopPadding, bottom = listBottomPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ChitAccentText)
                    }
                }

                messages.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                top = listTopPadding,
                                bottom = listBottomPadding,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .chitFrostedGlass(
                                    shape = RoundedCornerShape(28.dp),
                                    highlighted = true,
                                    elevation = 8.dp,
                                )
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UserAvatarBadge(user = conversation.peer, sizeDp = 64)
                            Text(
                                text = conversation.peer.displayTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = ChitTextPrimary,
                            )
                            if (conversation.peer.handleLabel.isNotBlank()) {
                                Text(
                                    text = conversation.peer.handleLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChitAccentText,
                                )
                            }
                            if (conversation.peer.bio.isNotBlank()) {
                                Text(
                                    text = conversation.peer.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChitTextSecondary,
                                )
                            }
                            Text(
                                text = "Say hello to start chatting with ${conversation.peer.displayTitle}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChitTextSecondary,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }

                else -> {
                    val reversed = remember(messages) { messages.asReversed() }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        reverseLayout = true,
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = listTopPadding,
                            bottom = listBottomPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (peerIsTyping) {
                            item(key = "peer_typing_bubble") {
                                TypingGlassBubble()
                            }
                        }

                        itemsIndexed(
                            items = reversed,
                            key = { _, msg -> msg.clientMsgId.ifBlank { msg.id } },
                        ) { index, msg ->
                            val showDayHeader = index == reversed.lastIndex ||
                                ChatTimeFormatter.dayKey(msg.createdAt) != ChatTimeFormatter.dayKey(reversed[index + 1].createdAt)
                            val dayLabel = if (showDayHeader) ChatTimeFormatter.formatDayHeader(msg.createdAt) else ""

                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (dayLabel.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .chitFrostedGlass(
                                                    shape = CircleShape,
                                                    elevation = 3.dp,
                                                )
                                                .padding(horizontal = 13.dp, vertical = 5.dp),
                                        ) {
                                            Text(
                                                text = dayLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = ChitTextSecondary,
                                            )
                                        }
                                    }
                                }

                                MessageBubble(
                                    message = msg,
                                    isMine = msg.senderId == session.userId,
                                    onRetry = { transmitMessage(existingFailed = msg) },
                                    onCopy = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Chit Chai message", msg.body))
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        Toast.makeText(context, "Message copied", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Liquid Glass Conversation Header (sibling above threadLiquidState)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ChitGlassIconButton(
                    onClick = onBack,
                    liquidState = threadLiquidState,
                    size = 46.dp,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Chats",
                        tint = ChitTextPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .chitLiquidGlass(
                            liquidState = threadLiquidState,
                            shape = CircleShape,
                            frost = 16.dp,
                            refraction = 0.24f,
                            curve = 0.16f,
                            edge = 0.028f,
                            dispersion = 0.024f,
                            elevation = 10.dp,
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    UserAvatarBadge(user = conversation.peer, sizeDp = 38)
                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation.peer.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = ChitTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle = when {
                            peerIsTyping -> "typing…"
                            conversation.peer.handleLabel.isNotBlank() && conversation.peer.city.isNotBlank() ->
                                "${conversation.peer.handleLabel} · ${conversation.peer.city}"
                            conversation.peer.handleLabel.isNotBlank() -> conversation.peer.handleLabel
                            else -> "Direct conversation"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (peerIsTyping) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (peerIsTyping) ChitSuccess else ChitTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        ConnectionDot(connectionState = connectionState, pulse = true)
                        Text(
                            text = when (connectionState) {
                                RealtimeConnectionState.CONNECTED -> "Live"
                                RealtimeConnectionState.CONNECTING -> "Sync"
                                RealtimeConnectionState.DISCONNECTED -> "Auto"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ChitTextSecondary,
                        )
                    }
                }
            }

            if (syncError.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xECFFF5F5),
                    border = BorderStroke(1.dp, ChitDanger.copy(alpha = 0.28f)),
                ) {
                    Text(
                        text = syncError,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitDanger,
                    )
                }
            }
        }

        // Floating Scroll-to-Latest Liquid Glass Orb
        AnimatedVisibility(
            visible = messages.isNotEmpty() && listState.firstVisibleItemIndex > 2,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = listBottomPadding + 2.dp),
        ) {
            ChitGlassIconButton(
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                liquidState = threadLiquidState,
                size = 42.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Jump to latest",
                    tint = ChitTextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Bottom Floating Liquid Glass Message Composer
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .onSizeChanged { composerRowHeightPx = it.height }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .chitLiquidGlass(
                        liquidState = threadLiquidState,
                        shape = RoundedCornerShape(28.dp),
                        frost = 16.dp,
                        refraction = 0.22f,
                        curve = 0.15f,
                        edge = 0.028f,
                        dispersion = 0.022f,
                        elevation = 12.dp,
                    ),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { next ->
                        draft = next.take(4000)
                        val now = System.currentTimeMillis()
                        if (next.isNotBlank() && now - lastTypingBroadcastAtMs >= 1_500L) {
                            lastTypingBroadcastAtMs = now
                            realtimeClient.broadcastTyping(conversation.id, session.userId)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Message ${conversation.peer.handleLabel.ifBlank { conversation.peer.displayTitle }}…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = ChitTextSecondary,
                        )
                    },
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = ChitTextPrimary,
                        unfocusedTextColor = ChitTextPrimary,
                        cursorColor = ChitTextPrimary,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                    ),
                )
            }

            val canSend = draft.trim().isNotEmpty()
            ChitGlassIconButton(
                onClick = { if (canSend) transmitMessage() },
                liquidState = threadLiquidState,
                size = 52.dp,
                enabled = canSend,
                accentTint = canSend,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send message",
                    tint = if (canSend) ChitTextPrimary else ChitTextSecondary.copy(alpha = 0.48f),
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun TypingGlassBubble() {
    val transition = rememberInfiniteTransition(label = "typingDots")
    val dot1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "typingDot1",
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, delayMillis = 160),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "typingDot2",
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, delayMillis = 320),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "typingDot3",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
    ) {
        Row(
            modifier = Modifier
                .chitFrostedGlass(
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
                    elevation = 4.dp,
                )
                .padding(horizontal = 15.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(dot1, dot2, dot3).forEach { alphaVal ->
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .graphicsLayer {
                            alpha = alphaVal
                            scaleX = 0.85f + alphaVal * 0.2f
                            scaleY = 0.85f + alphaVal * 0.2f
                        }
                        .clip(CircleShape)
                        .background(ChitAccentText),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: DirectMessage,
    isMine: Boolean,
    onRetry: () -> Unit,
    onCopy: () -> Unit,
) {
    val isFailed = isMine && message.deliveryStatus == MessageDeliveryStatus.FAILED
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
    }

    val bubbleModifier = if (isFailed) {
        Modifier
            .widthIn(max = 296.dp)
            .clip(bubbleShape)
            .background(ChitDanger.copy(alpha = 0.14f), bubbleShape)
            .border(1.dp, ChitDanger.copy(alpha = 0.45f), bubbleShape)
    } else {
        Modifier
            .widthIn(max = 296.dp)
            .chitFrostedGlass(
                shape = bubbleShape,
                accentFill = isMine,
                elevation = if (isMine) 5.dp else 4.dp,
            )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Box(
            modifier = bubbleModifier.combinedClickable(
                onClick = { if (isFailed) onRetry() },
                onLongClick = onCopy,
            ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp, lineHeight = 20.sp),
                    color = ChitTextPrimary,
                )

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val timeLabel = ChatTimeFormatter.formatMessageTime(message.createdAt)
                    if (timeLabel.isNotBlank()) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = ChitTextPrimary.copy(alpha = if (isMine) 0.68f else 0.56f),
                        )
                    }
                    if (isMine) {
                        when (message.deliveryStatus) {
                            MessageDeliveryStatus.SENDING -> {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Sending",
                                    tint = ChitTextPrimary.copy(alpha = 0.55f),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            MessageDeliveryStatus.SENT -> {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Sent",
                                    tint = ChitTextPrimary.copy(alpha = 0.72f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            MessageDeliveryStatus.READ -> {
                                Icon(
                                    imageVector = Icons.Rounded.DoneAll,
                                    contentDescription = "Read",
                                    tint = ChitSuccess,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            MessageDeliveryStatus.FAILED -> {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "Failed",
                                    tint = ChitDanger,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Tap to retry",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = ChitDanger,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun UserAvatarBadge(
    user: ChatUserSummary,
    sizeDp: Int = 46,
) {
    val bgColor = remember(user.avatarColor) { parseAvatarHexColor(user.avatarColor) }
    val fgColor = remember(bgColor) { contrastingAvatarForeground(bgColor) }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .shadow(
                elevation = 4.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = bgColor.copy(alpha = 0.25f),
                spotColor = bgColor.copy(alpha = 0.35f),
            )
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = user.initials,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = (sizeDp * 0.36f).sp,
                fontWeight = FontWeight.Bold,
            ),
            color = fgColor,
        )
    }
}

@Composable
internal fun ConnectionDot(
    connectionState: RealtimeConnectionState,
    pulse: Boolean = false,
) {
    val dotColor = when (connectionState) {
        RealtimeConnectionState.CONNECTED -> ChitSuccess
        RealtimeConnectionState.CONNECTING -> ChitAccent
        RealtimeConnectionState.DISCONNECTED -> ChitTextSecondary.copy(alpha = 0.45f)
    }
    val dotAlpha = if (pulse && connectionState == RealtimeConnectionState.CONNECTED) {
        val transition = rememberInfiniteTransition(label = "liveDotPulse")
        val animated by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "liveDotAlpha",
        )
        animated
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .size(8.dp)
            .alpha(dotAlpha)
            .clip(CircleShape)
            .background(dotColor),
    )
}

internal fun parseAvatarHexColor(rawHex: String): Color {
    val clean = rawHex.trim()
    return runCatching { Color(android.graphics.Color.parseColor(clean)) }
        .getOrDefault(ChitAccent)
}

internal fun contrastingAvatarForeground(bg: Color): Color {
    val luminance = 0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue
    return if (luminance > 0.62f) ChitTextPrimary else Color.White
}

internal fun mergeServerMessages(
    localMessages: List<DirectMessage>,
    serverMessages: List<DirectMessage>,
): List<DirectMessage> {
    val byKey = LinkedHashMap<String, DirectMessage>()
    serverMessages.forEach { msg ->
        val key = msg.clientMsgId.ifBlank { msg.id }
        byKey[key] = msg
    }
    // Preserve optimistic SENDING or FAILED messages not yet reflected on server
    localMessages.forEach { local ->
        val key = local.clientMsgId.ifBlank { local.id }
        val existsById = serverMessages.any { it.id == local.id }
        val existsByClient = local.clientMsgId.isNotBlank() && serverMessages.any { it.clientMsgId == local.clientMsgId }
        if (!existsById && !existsByClient &&
            (local.deliveryStatus == MessageDeliveryStatus.SENDING || local.deliveryStatus == MessageDeliveryStatus.FAILED)
        ) {
            byKey[key] = local
        }
    }
    return byKey.values.sortedWith(
        compareBy<DirectMessage> { ChatTimeFormatter.parseInstant(it.createdAt)?.toEpochMilli() ?: Long.MAX_VALUE }
            .thenBy { it.id }
    )
}

internal fun upsertSingleMessage(
    current: List<DirectMessage>,
    incoming: DirectMessage,
): List<DirectMessage> {
    val idx = current.indexOfFirst { existing ->
        existing.id == incoming.id ||
            (incoming.clientMsgId.isNotBlank() && existing.clientMsgId == incoming.clientMsgId)
    }
    val mutable = current.toMutableList()
    if (idx >= 0) {
        val old = mutable[idx]
        val preservedReadAt = incoming.readAt ?: old.readAt
        val status = when {
            preservedReadAt != null -> MessageDeliveryStatus.READ
            incoming.deliveryStatus == MessageDeliveryStatus.SENT -> MessageDeliveryStatus.SENT
            else -> incoming.deliveryStatus
        }
        mutable[idx] = incoming.copy(readAt = preservedReadAt, deliveryStatus = status)
    } else {
        mutable.add(incoming)
    }
    return mutable.sortedWith(
        compareBy<DirectMessage> { ChatTimeFormatter.parseInstant(it.createdAt)?.toEpochMilli() ?: Long.MAX_VALUE }
            .thenBy { it.id }
    )
}
