package com.chitchai.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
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
import com.chitchai.app.data.rememberRemoteAvatarBitmap
import com.chitchai.app.data.DirectChatRealtimeClient
import com.chitchai.app.data.DirectConversation
import com.chitchai.app.data.DirectMessage
import com.chitchai.app.data.E2eeMediaCoordinator
import com.chitchai.app.data.LocalChatCache
import com.chitchai.app.data.LocalMediaAttachment
import com.chitchai.app.data.LocalMediaKind
import com.chitchai.app.data.MessageDeliveryStatus
import com.chitchai.app.data.PendingE2eeMediaItem
import com.chitchai.app.data.RealtimeConnectionState
import com.chitchai.app.data.SecureMediaVault
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitConversationWallpaper
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitGlassIconButton
import com.chitchai.app.ui.theme.ChitGlassPanel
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
import java.time.Instant
import java.util.UUID

@Composable
internal fun ChatThreadScreen(
    conversation: DirectConversation,
    session: UserSession,
    realtimeClient: DirectChatRealtimeClient,
    e2eeCoordinator: E2eeMediaCoordinator? = null,
    chatCache: LocalChatCache,
    onEnsureValidSession: suspend (Boolean) -> UserSession?,
    onConversationActivity: (DirectConversation) -> Unit,
    onOpenPeerProfile: (ChatUserSummary) -> Unit = {},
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

    var showAttachMenu by remember(conversation.id) { mutableStateOf(false) }
    var isImportingMedia by remember(conversation.id) { mutableStateOf(false) }
    var pendingAttachment by remember(conversation.id) { mutableStateOf<LocalMediaAttachment?>(null) }
    var lightboxAttachment by remember { mutableStateOf<LocalMediaAttachment?>(null) }

    // Periodic tick so relative timestamps ("5min") stay fresh automatically.
    var nowTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(30_000L)
            nowTickMs = System.currentTimeMillis()
        }
    }

    BackHandler {
        when {
            lightboxAttachment != null -> lightboxAttachment = null
            showAttachMenu -> showAttachMenu = false
            else -> onBack()
        }
    }

    val photoVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImportingMedia = true
        scope.launch {
            val imported = SecureMediaVault.importFromUri(context, uri)
            isImportingMedia = false
            if (imported != null) {
                pendingAttachment?.let { SecureMediaVault.deleteAttachment(context, it) }
                pendingAttachment = imported
            } else {
                Toast.makeText(context, "Could not encrypt selected media (15 MB max).", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bitmap ->
        if (bitmap == null) return@rememberLauncherForActivityResult
        isImportingMedia = true
        scope.launch {
            val imported = SecureMediaVault.importBitmapSnapshot(context, bitmap)
            isImportingMedia = false
            if (imported != null) {
                pendingAttachment?.let { SecureMediaVault.deleteAttachment(context, it) }
                pendingAttachment = imported
            } else {
                Toast.makeText(context, "Could not secure camera snapshot.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImportingMedia = true
        scope.launch {
            val imported = SecureMediaVault.importFromUri(context, uri, preferredKind = LocalMediaKind.DOCUMENT)
            isImportingMedia = false
            if (imported != null) {
                pendingAttachment?.let { SecureMediaVault.deleteAttachment(context, it) }
                pendingAttachment = imported
            } else {
                Toast.makeText(context, "Could not encrypt file (15 MB max).", Toast.LENGTH_SHORT).show()
            }
        }
    }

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
                    latest.body.isNotBlank() &&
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
        e2eeCoordinator?.announceKeyToPeer(conversation.id, conversation.peer.id, requestPeerKey = true)
        syncHistory(silent = messages.isNotEmpty())
    }

    LaunchedEffect(connectionState, conversation.id) {
        if (connectionState == RealtimeConnectionState.CONNECTED) {
            e2eeCoordinator?.announceKeyToPeer(conversation.id, conversation.peer.id, requestPeerKey = true)
            syncHistory(silent = true)
        }
    }

    DisposableEffect(lifecycleOwner, conversation.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                nowTickMs = System.currentTimeMillis()
                scope.launch { syncHistory(silent = true) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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

                is ChatRealtimeEvent.E2eeMediaUpdated -> {
                    if (event.conversationId == conv.id) {
                        val reloaded = chatCache.loadMessages(currSess.userId, conv.id)
                        if (reloaded != messages) {
                            messages = reloaded
                        }
                    }
                }

                is ChatRealtimeEvent.InboxSyncRequested,
                is ChatRealtimeEvent.E2eePubKeyReceived,
                is ChatRealtimeEvent.E2eeMediaChunkReceived,
                is ChatRealtimeEvent.E2eeMediaAckReceived -> Unit
            }
        }
    }

    fun transmitMessage(existingFailed: DirectMessage? = null) {
        val text = existingFailed?.body ?: draft.trim()
        val attachment = existingFailed?.localAttachment ?: pendingAttachment
        if (text.isEmpty() && attachment == null) return

        val conv = latestConversation
        val currSess = latestSession
        val nowIso = ChatTimeFormatter.nowIsoUtc()

        // Ephemeral E2EE media-only message (zero backend DB/Storage upload; encrypted ECDH + AES-GCM over Realtime)
        if (text.isEmpty() && attachment != null) {
            val e2eeMsgId = existingFailed?.id ?: "e2ee_${UUID.randomUUID()}"
            val previewLabel = when (attachment.kind) {
                LocalMediaKind.IMAGE -> "📷 Photo"
                LocalMediaKind.VIDEO -> "🎬 Video"
                LocalMediaKind.DOCUMENT -> "📎 ${attachment.label}"
            }
            val e2eeMsg = DirectMessage(
                id = e2eeMsgId,
                conversationId = conv.id,
                senderId = currSess.userId,
                recipientId = conv.peer.id,
                body = "",
                clientMsgId = e2eeMsgId,
                createdAt = existingFailed?.createdAt ?: nowIso,
                readAt = null,
                deliveryStatus = MessageDeliveryStatus.SENDING,
                localAttachment = attachment,
            )
            if (existingFailed == null) {
                pendingAttachment = null
                showAttachMenu = false
            }
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            messages = upsertSingleMessage(messages, e2eeMsg)
            chatCache.saveMessages(currSess.userId, conv.id, messages)
            latestOnConversationActivity(
                conv.copy(
                    lastMessageText = previewLabel,
                    lastMessageSenderId = currSess.userId,
                    lastMessageAt = nowIso,
                    unreadCount = 0,
                ),
            )
            scope.launch { listState.animateScrollToItem(0) }
            e2eeCoordinator?.enqueueAndSendMedia(
                PendingE2eeMediaItem(
                    msgId = e2eeMsgId,
                    conversationId = conv.id,
                    senderId = currSess.userId,
                    recipientId = conv.peer.id,
                    createdAt = e2eeMsg.createdAt,
                    caption = "",
                    attachment = attachment,
                ),
            )
            return
        }

        val clientMsgId = existingFailed?.clientMsgId?.ifBlank { UUID.randomUUID().toString() }
            ?: UUID.randomUUID().toString()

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
            localAttachment = attachment,
        )

        if (existingFailed == null) {
            draft = ""
            pendingAttachment = null
            showAttachMenu = false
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

        if (attachment != null) {
            e2eeCoordinator?.enqueueAndSendMedia(
                PendingE2eeMediaItem(
                    msgId = clientMsgId,
                    conversationId = conv.id,
                    senderId = currSess.userId,
                    recipientId = conv.peer.id,
                    createdAt = optimistic.createdAt,
                    caption = text,
                    attachment = attachment,
                ),
            )
        }

        // Only plain text (never any media bytes/filenames/URIs) is persisted to Supabase Postgres.
        val networkOnlyMessage = optimistic.copy(localAttachment = null)
        realtimeClient.broadcastMessage(networkOnlyMessage)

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
                        val committed = res.data.copy(localAttachment = attachment)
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
    var bottomPanelHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }
    val bottomPanelHeightDp = with(density) { bottomPanelHeightPx.toDp() }
    val imeBottomDp = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val listTopPadding = if (headerHeightDp > 0.dp) headerHeightDp + 10.dp else 96.dp
    val listBottomPadding = maxOf(imeBottomDp, navBottomDp) +
        (if (bottomPanelHeightDp > 0.dp) bottomPanelHeightDp else 78.dp) + 10.dp
    val nowInstant = Instant.ofEpochMilli(nowTickMs)

    Box(modifier = Modifier.fillMaxSize()) {
        // Sampling plane: light conversation wallpaper + scrolling messages flowing behind
        // both the floating Liquid Glass header and floating Liquid Glass composer.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(threadLiquidState),
        ) {
            ChitConversationWallpaper()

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
                                .clip(RoundedCornerShape(28.dp))
                                .clickable { onOpenPeerProfile(conversation.peer) }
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
                            val dayLabel = if (showDayHeader) {
                                ChatTimeFormatter.formatDayHeader(msg.createdAt, nowInstant = nowInstant)
                            } else {
                                ""
                            }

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
                                    nowInstant = nowInstant,
                                    onRetry = { transmitMessage(existingFailed = msg) },
                                    onCopy = {
                                        if (msg.body.isNotBlank()) {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(ClipData.newPlainText("Chit Chai message", msg.body))
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            Toast.makeText(context, "Message copied", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onOpenAttachment = { att ->
                                        if (att.kind == LocalMediaKind.IMAGE) {
                                            lightboxAttachment = att
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "${att.label} (${SecureMediaVault.formatSize(att.sizeBytes)}) · Encrypted in local vault",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Liquid Glass Conversation Header (NO live text, NO status dot)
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
                            frost = 8.dp,
                            refraction = 0.34f,
                            curve = 0.22f,
                            edge = 0.036f,
                            dispersion = 0.044f,
                            elevation = 12.dp,
                        )
                        .clip(CircleShape)
                        .clickable { onOpenPeerProfile(conversation.peer) }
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
                            else -> "Tap to view full profile"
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

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "View profile",
                        tint = ChitTextSecondary.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp),
                    )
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
            visible = messages.isNotEmpty() && listState.firstVisibleItemIndex > 2 && !showAttachMenu,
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

        // Bottom Floating Liquid Glass Attachment Panel + Staged Preview + Composer
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .onSizeChanged { bottomPanelHeightPx = it.height }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Secure Media Picker Sheet
            AnimatedVisibility(
                visible = showAttachMenu,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut(),
            ) {
                ChitGlassPanel(
                    liquidState = threadLiquidState,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    frost = 9.dp,
                    elevation = 14.dp,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = ChitSuccess,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "End-to-end encrypted · Zero server storage",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChitTextPrimary,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close attach menu",
                                tint = ChitTextSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { showAttachMenu = false },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SecureAttachOptionTile(
                                icon = Icons.Rounded.PhotoLibrary,
                                label = "Photo / Video",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showAttachMenu = false
                                    photoVideoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                    )
                                },
                            )
                            SecureAttachOptionTile(
                                icon = Icons.Rounded.CameraAlt,
                                label = "Camera",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showAttachMenu = false
                                    cameraLauncher.launch(null)
                                },
                            )
                            SecureAttachOptionTile(
                                icon = Icons.Rounded.Description,
                                label = "File",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showAttachMenu = false
                                    documentPicker.launch(arrayOf("*/*"))
                                },
                            )
                        }
                    }
                }
            }

            // Staged attachment preview chip
            val staged = pendingAttachment
            if (staged != null || isImportingMedia) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .chitLiquidGlass(
                            liquidState = threadLiquidState,
                            shape = RoundedCornerShape(20.dp),
                            frost = 8.dp,
                            elevation = 10.dp,
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isImportingMedia) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = ChitAccentText,
                        )
                        Text(
                            text = "Stripping metadata & encrypting…",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChitTextPrimary,
                        )
                    } else if (staged != null) {
                        SecureAttachmentThumbnail(attachment = staged, sizeDp = 42)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = staged.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ChitTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val statusText = if (staged.kind != LocalMediaKind.IMAGE && staged.sizeBytes > 512L * 1024L) {
                                "${SecureMediaVault.formatSize(staged.sizeBytes)} · Local vault only (>512 KB)"
                            } else {
                                "${SecureMediaVault.formatSize(staged.sizeBytes)} · E2EE ready · Zero backend storage"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChitSuccess,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove attachment",
                            tint = ChitTextSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    SecureMediaVault.deleteAttachment(context, staged)
                                    pendingAttachment = null
                                },
                        )
                    }
                }
            }

            // Floating Composer Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChitGlassIconButton(
                    onClick = { showAttachMenu = !showAttachMenu },
                    liquidState = threadLiquidState,
                    size = 48.dp,
                    accentTint = showAttachMenu || pendingAttachment != null,
                ) {
                    Icon(
                        imageVector = if (showAttachMenu) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = "Attach secure media",
                        tint = ChitTextPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .chitLiquidGlass(
                            liquidState = threadLiquidState,
                            shape = RoundedCornerShape(28.dp),
                            frost = 8.dp,
                            refraction = 0.34f,
                            curve = 0.22f,
                            edge = 0.036f,
                            dispersion = 0.044f,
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
                                text = if (pendingAttachment != null) {
                                    "Add a caption (optional)…"
                                } else {
                                    "Message ${conversation.peer.displayTitle}…"
                                },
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

                val canSend = (draft.trim().isNotEmpty() || pendingAttachment != null) && !isImportingMedia
                ChitGlassIconButton(
                    onClick = { if (canSend) transmitMessage() },
                    liquidState = threadLiquidState,
                    size = 50.dp,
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

        // Fullscreen Decrypted Media Lightbox
        val openLightbox = lightboxAttachment
        if (openLightbox != null) {
            SecureMediaLightbox(
                attachment = openLightbox,
                onDismiss = { lightboxAttachment = null },
                onDeleteLocal = { att ->
                    SecureMediaVault.deleteAttachment(context, att)
                    val updated = messages.mapNotNull { msg ->
                        if (msg.localAttachment?.id == att.id) {
                            if (msg.body.isBlank()) null else msg.copy(localAttachment = null)
                        } else {
                            msg
                        }
                    }
                    messages = updated
                    chatCache.saveMessages(session.userId, conversation.id, updated)
                    lightboxAttachment = null
                },
            )
        }
    }
}

@Composable
private fun SecureAttachOptionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .chitFrostedGlass(
                shape = RoundedCornerShape(16.dp),
                highlighted = true,
                elevation = 3.dp,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = ChitAccentText,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = ChitTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SecureAttachmentThumbnail(
    attachment: LocalMediaAttachment,
    sizeDp: Int,
) {
    val context = LocalContext.current
    var bitmap by remember(attachment.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(attachment.id) {
        if (attachment.kind == LocalMediaKind.IMAGE) {
            bitmap = SecureMediaVault.decodeBitmap(context, attachment, maxDimensionPx = 256)
        }
    }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.7f))
            .border(1.dp, Color.White, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = attachment.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = when (attachment.kind) {
                    LocalMediaKind.IMAGE -> Icons.Rounded.PhotoLibrary
                    LocalMediaKind.VIDEO -> Icons.Rounded.Videocam
                    LocalMediaKind.DOCUMENT -> Icons.Rounded.Description
                },
                contentDescription = attachment.label,
                tint = ChitAccentText,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SecureMediaLightbox(
    attachment: LocalMediaAttachment,
    onDismiss: () -> Unit,
    onDeleteLocal: (LocalMediaAttachment) -> Unit,
) {
    val context = LocalContext.current
    var bitmap by remember(attachment.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(attachment.id) {
        bitmap = SecureMediaVault.decodeBitmap(context, attachment, maxDimensionPx = 1440)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE60D0E12))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = attachment.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(20.dp)),
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = ChitAccent,
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = ChitAccent, modifier = Modifier.size(14.dp))
                Text(
                    text = "Local vault only",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                        .clickable { onDeleteLocal(attachment) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete local copy", tint = Color.White)
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = Color.White)
                }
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
    nowInstant: Instant,
    onRetry: () -> Unit,
    onCopy: () -> Unit,
    onOpenAttachment: (LocalMediaAttachment) -> Unit,
) {
    val context = LocalContext.current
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

    val attachment = message.localAttachment
    var decryptedThumb by remember(attachment?.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(attachment?.id) {
        if (attachment != null && attachment.kind == LocalMediaKind.IMAGE) {
            decryptedThumb = SecureMediaVault.decodeBitmap(context, attachment, maxDimensionPx = 720)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Box(
            modifier = bubbleModifier.combinedClickable(
                onClick = {
                    if (isFailed) {
                        onRetry()
                    } else if (attachment != null && message.body.isBlank()) {
                        onOpenAttachment(attachment)
                    }
                },
                onLongClick = onCopy,
            ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (attachment != null) {
                    val thumb = decryptedThumb
                    if (attachment.kind == LocalMediaKind.IMAGE && thumb != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 210.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                                .clickable { onOpenAttachment(attachment) },
                        ) {
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = attachment.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xAA0D0D0D))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = ChitAccent,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = "E2EE · Zero server storage",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = Color.White,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color.White.copy(alpha = 0.56f))
                                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(13.dp))
                                .clickable { onOpenAttachment(attachment) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = when (attachment.kind) {
                                    LocalMediaKind.IMAGE -> Icons.Rounded.PhotoLibrary
                                    LocalMediaKind.VIDEO -> Icons.Rounded.Videocam
                                    LocalMediaKind.DOCUMENT -> Icons.Rounded.Description
                                },
                                contentDescription = null,
                                tint = ChitAccentText,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attachment.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChitTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${SecureMediaVault.formatSize(attachment.sizeBytes)} · Encrypted on device",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = ChitTextSecondary,
                                )
                            }
                        }
                    }
                }

                if (message.body.isNotBlank()) {
                    Text(
                        text = message.body,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp, lineHeight = 20.sp),
                        color = ChitTextPrimary,
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val timeLabel = ChatTimeFormatter.formatMessageTime(
                        isoTimestamp = message.createdAt,
                        nowInstant = nowInstant,
                    )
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
    val remoteBitmap = rememberRemoteAvatarBitmap(user.avatarUrl)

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
        if (remoteBitmap != null) {
            val imageBitmap = remember(remoteBitmap) { remoteBitmap.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = user.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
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
    val localByClientId = HashMap<String, DirectMessage>()
    localMessages.forEach { local ->
        if (local.clientMsgId.isNotBlank()) {
            localByClientId[local.clientMsgId] = local
        }
    }

    val byKey = LinkedHashMap<String, DirectMessage>()
    serverMessages.forEach { msg ->
        val key = msg.clientMsgId.ifBlank { msg.id }
        val localAtt = if (msg.clientMsgId.isNotBlank()) localByClientId[msg.clientMsgId]?.localAttachment else null
        byKey[key] = if (localAtt != null) msg.copy(localAttachment = localAtt) else msg
    }

    // Preserve optimistic SENDING / FAILED messages and E2EE / local media entries
    localMessages.forEach { local ->
        val key = local.clientMsgId.ifBlank { local.id }
        val existsById = serverMessages.any { it.id == local.id }
        val existsByClient = local.clientMsgId.isNotBlank() && serverMessages.any { it.clientMsgId == local.clientMsgId }
        val isLocalMedia = local.id.startsWith("local_media_") ||
            local.id.startsWith("e2ee_") ||
            local.localAttachment != null
        if (!existsById && !existsByClient &&
            (isLocalMedia ||
                local.deliveryStatus == MessageDeliveryStatus.SENDING ||
                local.deliveryStatus == MessageDeliveryStatus.FAILED)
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
        val preservedAttachment = incoming.localAttachment ?: old.localAttachment
        val status = when {
            preservedReadAt != null -> MessageDeliveryStatus.READ
            incoming.deliveryStatus == MessageDeliveryStatus.SENT -> MessageDeliveryStatus.SENT
            else -> incoming.deliveryStatus
        }
        mutable[idx] = incoming.copy(
            readAt = preservedReadAt,
            deliveryStatus = status,
            localAttachment = preservedAttachment,
        )
    } else {
        mutable.add(incoming)
    }
    return mutable.sortedWith(
        compareBy<DirectMessage> { ChatTimeFormatter.parseInstant(it.createdAt)?.toEpochMilli() ?: Long.MAX_VALUE }
            .thenBy { it.id }
    )
}
