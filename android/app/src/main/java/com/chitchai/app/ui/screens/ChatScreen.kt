package com.chitchai.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.chitchai.app.data.ChatGreetingFormatter
import com.chitchai.app.data.ChatRealtimeEvent
import com.chitchai.app.data.ChatResult
import com.chitchai.app.data.ChatTimeFormatter
import com.chitchai.app.data.ChatUserSummary
import com.chitchai.app.data.DirectChatClient
import com.chitchai.app.data.DirectChatRealtimeClient
import com.chitchai.app.data.DirectConversation
import com.chitchai.app.data.E2eeMediaCoordinator
import com.chitchai.app.data.LocalChatCache
import com.chitchai.app.data.LocalMediaKind
import com.chitchai.app.data.RealtimeConnectionState
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.components.ChitChaiLogoMark
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitAmbientBackdrop
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitGlassAccentBottom
import com.chitchai.app.ui.theme.ChitGlassAccentTop
import com.chitchai.app.ui.theme.ChitGlassIconButton
import com.chitchai.app.ui.theme.ChitGlassMenuAction
import com.chitchai.app.ui.theme.ChitLiquidExpandingActionPill
import com.chitchai.app.ui.theme.ChitOnAccent
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.LocalChitPalette
import com.chitchai.app.ui.theme.chitFrostedGlass
import com.chitchai.app.ui.theme.chitLiquidGlass
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

private enum class ChatCategoryFilter(val label: String) {
    ALL("All"),
    RECENT("Recent"),
    UNREAD("Unread"),
    READ("Read"),
}

@Composable
fun ChatScreen(
    contentPadding: PaddingValues,
    session: UserSession,
    profile: UserProfile,
    realtimeClient: DirectChatRealtimeClient,
    e2eeCoordinator: E2eeMediaCoordinator? = null,
    activeConversation: DirectConversation?,
    onSelectConversation: (DirectConversation?) -> Unit,
    onEnsureValidSession: suspend (Boolean) -> UserSession?,
    onUnreadTotalChanged: (Int) -> Unit = {},
    onFriendsChanged: (List<ChatUserSummary>) -> Unit = {},
    onOpenPeerProfile: (ChatUserSummary) -> Unit = {},
    onOpenProfile: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val chatCache = remember(context) { LocalChatCache(context) }
    val syncMutex = remember { Mutex() }

    val connectionState by realtimeClient.connectionState.collectAsState()
    val latestSession by rememberUpdatedState(session)
    val latestOpenConversationId by rememberUpdatedState(activeConversation?.id)
    val latestEnsureValidSession by rememberUpdatedState(onEnsureValidSession)
    val latestConnectionState by rememberUpdatedState(connectionState)
    val latestOnUnreadTotalChanged by rememberUpdatedState(onUnreadTotalChanged)
    val latestOnFriendsChanged by rememberUpdatedState(onFriendsChanged)

    var conversations by remember(session.userId) {
        mutableStateOf(chatCache.loadConversations(session.userId))
    }
    var isLoadingInbox by remember(session.userId) {
        mutableStateOf(conversations.isEmpty())
    }
    var inboxError by remember(session.userId) { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(ChatCategoryFilter.ALL) }
    var showSearchPage by rememberSaveable { mutableStateOf(false) }
    var showMenuDropdown by remember { mutableStateOf(false) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchResults by remember(session.userId) { mutableStateOf<List<ChatUserSummary>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }
    var openingUserId by remember { mutableStateOf<String?>(null) }

    // Periodic tick so relative timestamps ("5min") and greetings update live.
    var nowTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(30_000L)
            nowTickMs = System.currentTimeMillis()
        }
    }

    suspend fun fetchInboxUnlocked(silent: Boolean) {
        val currentSess = latestSession
        val activeSess = latestEnsureValidSession(false) ?: currentSess
        var res = DirectChatClient.listConversations(activeSess)
        if (res is ChatResult.Unauthorized) {
            latestEnsureValidSession(true)?.let { refreshed ->
                res = DirectChatClient.listConversations(refreshed)
            }
        }
        when (res) {
            is ChatResult.Success -> {
                val openId = latestOpenConversationId
                val cachedById = conversations.associateBy { it.id }
                val synced = res.data.map { conv ->
                    val localConv = cachedById[conv.id]
                    val serverInstant = ChatTimeFormatter.parseInstant(conv.lastMessageAt)
                    val localInstant = ChatTimeFormatter.parseInstant(localConv?.lastMessageAt)
                    val base = if (localConv != null && localInstant != null &&
                        (serverInstant == null || localInstant.isAfter(serverInstant)) &&
                        localConv.lastMessageText.isNotBlank()
                    ) {
                        conv.copy(
                            lastMessageText = localConv.lastMessageText,
                            lastMessageSenderId = localConv.lastMessageSenderId,
                            lastMessageAt = localConv.lastMessageAt,
                            unreadCount = maxOf(conv.unreadCount, localConv.unreadCount),
                        )
                    } else {
                        conv
                    }
                    if (base.id == openId) base.copy(unreadCount = 0) else base
                }.sortedByDescending {
                    ChatTimeFormatter.parseInstant(it.lastMessageAt)?.toEpochMilli() ?: 0L
                }
                if (synced != conversations) {
                    conversations = synced
                    chatCache.saveConversations(activeSess.userId, synced)
                }
                inboxError = ""
            }
            is ChatResult.SchemaNotReady -> {
                if (!silent || conversations.isEmpty()) inboxError = res.message
            }
            is ChatResult.Unauthorized -> {
                if (!silent || conversations.isEmpty()) inboxError = res.message
            }
            is ChatResult.Error -> {
                if (!silent || conversations.isEmpty()) inboxError = res.message
            }
        }
        isLoadingInbox = false
    }

    suspend fun refreshInbox(silent: Boolean = true) {
        syncMutex.withLock {
            fetchInboxUnlocked(silent = silent)
        }
    }

    suspend fun trySilentInboxSync() {
        if (syncMutex.tryLock()) {
            try {
                fetchInboxUnlocked(silent = true)
            } finally {
                syncMutex.unlock()
            }
        }
    }

    LaunchedEffect(conversations, session.userId) {
        val unreadTotal = conversations.sumOf { conv ->
            if (conv.lastMessageSenderId != session.userId) conv.unreadCount else 0
        }
        latestOnUnreadTotalChanged(unreadTotal)
        latestOnFriendsChanged(conversations.map { it.peer }.distinctBy { it.id })
    }

    LaunchedEffect(session.userId) {
        refreshInbox(silent = conversations.isNotEmpty())
    }

    LaunchedEffect(connectionState, session.userId) {
        if (connectionState == RealtimeConnectionState.CONNECTED) {
            refreshInbox(silent = true)
        }
    }

    DisposableEffect(lifecycleOwner, activeConversation?.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && latestOpenConversationId == null) {
                nowTickMs = System.currentTimeMillis()
                scope.launch { refreshInbox(silent = true) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(session.userId, activeConversation == null, lifecycleOwner) {
        if (activeConversation != null) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                val intervalMs = if (latestConnectionState == RealtimeConnectionState.CONNECTED) {
                    4_000L
                } else {
                    2_000L
                }
                delay(intervalMs)
                trySilentInboxSync()
            }
        }
    }

    LaunchedEffect(session.userId) {
        realtimeClient.events.collect { event ->
            when (event) {
                is ChatRealtimeEvent.MessageReceived -> {
                    val msg = event.message
                    val previewText = msg.body.ifBlank {
                        when (msg.localAttachment?.kind) {
                            LocalMediaKind.IMAGE -> "📷 Photo"
                            LocalMediaKind.VIDEO -> "🎬 Video"
                            LocalMediaKind.DOCUMENT -> "📎 ${msg.localAttachment.label}"
                            null -> ""
                        }
                    }
                    val existingIdx = conversations.indexOfFirst { it.id == msg.conversationId }
                    if (existingIdx >= 0) {
                        val existing = conversations[existingIdx]
                        val isViewingThis = latestOpenConversationId == msg.conversationId
                        val shouldIncrementUnread = !isViewingThis && msg.senderId != session.userId
                        val updatedConv = existing.copy(
                            lastMessageText = previewText,
                            lastMessageSenderId = msg.senderId,
                            lastMessageAt = msg.createdAt,
                            unreadCount = if (isViewingThis) {
                                0
                            } else if (shouldIncrementUnread) {
                                existing.unreadCount + 1
                            } else {
                                existing.unreadCount
                            },
                        )
                        val reordered = buildList {
                            add(updatedConv)
                            conversations.forEachIndexed { idx, item ->
                                if (idx != existingIdx) add(item)
                            }
                        }
                        conversations = reordered
                        chatCache.saveConversations(session.userId, reordered)
                    } else {
                        refreshInbox(silent = true)
                    }
                }
                is ChatRealtimeEvent.InboxSyncRequested -> refreshInbox(silent = true)
                is ChatRealtimeEvent.ThreadSyncRequested -> {
                    if (latestOpenConversationId == null) {
                        refreshInbox(silent = true)
                    }
                }
                is ChatRealtimeEvent.E2eeMediaUpdated -> {
                    val cached = chatCache.loadConversations(session.userId)
                    if (cached.isNotEmpty()) {
                        conversations = cached
                    }
                }
                is ChatRealtimeEvent.ConversationRead,
                is ChatRealtimeEvent.TypingReceived,
                is ChatRealtimeEvent.E2eePubKeyReceived,
                is ChatRealtimeEvent.E2eeMediaChunkReceived,
                is ChatRealtimeEvent.E2eeMediaAckReceived -> Unit
            }
        }
    }

    // Live search only runs when dedicated search page is open.
    LaunchedEffect(searchQuery, showSearchPage, session.userId) {
        if (!showSearchPage) {
            searchResults = emptyList()
            isSearching = false
            searchError = ""
            return@LaunchedEffect
        }
        isSearching = true
        searchError = ""
        if (searchQuery.isNotBlank()) {
            delay(200L)
        }
        val activeSess = latestEnsureValidSession(false) ?: session
        var res = DirectChatClient.searchUsers(activeSess, searchQuery)
        if (res is ChatResult.Unauthorized) {
            latestEnsureValidSession(true)?.let { refreshed ->
                res = DirectChatClient.searchUsers(refreshed, searchQuery)
            }
        }
        when (res) {
            is ChatResult.Success -> {
                searchResults = res.data
                searchError = ""
            }
            is ChatResult.SchemaNotReady -> {
                searchResults = emptyList()
                searchError = res.message
            }
            is ChatResult.Unauthorized -> {
                searchResults = emptyList()
                searchError = res.message
            }
            is ChatResult.Error -> {
                searchResults = emptyList()
                searchError = res.message
            }
        }
        isSearching = false
    }

    fun updateConversationInInbox(updated: DirectConversation) {
        val currentIdx = conversations.indexOfFirst { it.id == updated.id }
        val nextList = if (currentIdx >= 0) {
            buildList {
                if (updated.lastMessageText.isNotBlank()) {
                    add(updated)
                }
                conversations.forEachIndexed { idx, conv ->
                    if (idx != currentIdx) add(conv)
                }
            }
        } else if (updated.lastMessageText.isNotBlank()) {
            listOf(updated) + conversations
        } else {
            conversations
        }
        conversations = nextList
        chatCache.saveConversations(session.userId, nextList)
    }

    fun startOrOpenChat(user: ChatUserSummary) {
        if (openingUserId != null) return
        val existing = conversations.firstOrNull { it.peer.id == user.id }
        if (existing != null) {
            searchQuery = ""
            showSearchPage = false
            focusManager.clearFocus()
            onSelectConversation(existing.copy(unreadCount = 0))
            return
        }

        openingUserId = user.id
        searchError = ""
        scope.launch {
            val activeSess = latestEnsureValidSession(false) ?: session
            var res = DirectChatClient.getOrCreateConversation(activeSess, user.id)
            if (res is ChatResult.Unauthorized) {
                latestEnsureValidSession(true)?.let { refreshed ->
                    res = DirectChatClient.getOrCreateConversation(refreshed, user.id)
                }
            }
            openingUserId = null
            when (res) {
                is ChatResult.Success -> {
                    searchQuery = ""
                    showSearchPage = false
                    focusManager.clearFocus()
                    onSelectConversation(res.data)
                }
                is ChatResult.SchemaNotReady -> searchError = res.message
                is ChatResult.Unauthorized -> searchError = res.message
                is ChatResult.Error -> searchError = res.message
            }
        }
    }

    fun markAllUnreadAsRead() {
        val unreadList = conversations.filter { it.unreadCount > 0 && it.lastMessageSenderId != session.userId }
        if (unreadList.isEmpty()) return
        val nowIso = ChatTimeFormatter.nowIsoUtc()
        conversations = conversations.map { it.copy(unreadCount = 0) }
        chatCache.saveConversations(session.userId, conversations)
        scope.launch {
            val activeSess = latestEnsureValidSession(false) ?: session
            unreadList.forEach { conv ->
                realtimeClient.broadcastRead(conv.id, activeSess.userId, nowIso)
                DirectChatClient.markConversationRead(activeSess, conv.id, nowIso)
            }
            refreshInbox(silent = true)
        }
    }

    // Smooth animated transition between Chats inbox / Search page and the active ChatThreadScreen.
    AnimatedContent(
        targetState = activeConversation,
        contentKey = { it?.id ?: "__inbox_or_search__" },
        transitionSpec = {
            if (targetState != null && initialState == null) {
                (slideInHorizontally(tween(300)) { fullWidth -> fullWidth / 3 } +
                    fadeIn(tween(260)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(300))) togetherWith
                    (slideOutHorizontally(tween(260)) { fullWidth -> -fullWidth / 5 } +
                        fadeOut(tween(220)))
            } else if (targetState == null && initialState != null) {
                (slideInHorizontally(tween(280)) { fullWidth -> -fullWidth / 5 } +
                    fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(280)) { fullWidth -> fullWidth / 2 } +
                        fadeOut(tween(220)) +
                        scaleOut(targetScale = 0.96f, animationSpec = tween(260)))
            } else {
                fadeIn(tween(200)) togetherWith fadeOut(tween(200))
            }
        },
        label = "chatToThreadTransition",
    ) { conv ->
        if (conv != null) {
            ChatThreadScreen(
                conversation = conv,
                session = session,
                realtimeClient = realtimeClient,
                e2eeCoordinator = e2eeCoordinator,
                chatCache = chatCache,
                onEnsureValidSession = onEnsureValidSession,
                onConversationActivity = { updated ->
                    updateConversationInInbox(updated)
                    if (activeConversation?.id == updated.id) {
                        onSelectConversation(updated)
                    }
                },
                onOpenPeerProfile = onOpenPeerProfile,
                onBack = {
                    onSelectConversation(null)
                    scope.launch { refreshInbox(silent = true) }
                },
            )
        } else {
            AnimatedContent(
                targetState = showSearchPage,
                transitionSpec = {
                    if (targetState) {
                        (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(220))) togetherWith
                            fadeOut(tween(180))
                    } else {
                        fadeIn(tween(220)) togetherWith
                            (slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(180)))
                    }
                },
                label = "chatSearchPageTransition",
            ) { isSearchScreen ->
                if (isSearchScreen) {
                    ChatSearchPage(
                        contentPadding = contentPadding,
                        conversations = conversations,
                        currentUserId = session.userId,
                        searchQuery = searchQuery,
                        searchResults = searchResults,
                        isSearching = isSearching,
                        searchError = searchError,
                        openingUserId = openingUserId,
                        nowTickMs = nowTickMs,
                        onQueryChange = { searchQuery = it },
                        onOpenConversation = { existing ->
                            searchQuery = ""
                            showSearchPage = false
                            focusManager.clearFocus()
                            onSelectConversation(existing.copy(unreadCount = 0))
                        },
                        onStartOrOpenUser = { user -> startOrOpenChat(user) },
                        onOpenUserProfile = { user -> onOpenPeerProfile(user) },
                        onRetrySearch = {
                            scope.launch {
                                val activeSess = latestEnsureValidSession(false) ?: session
                                when (val r = DirectChatClient.searchUsers(activeSess, searchQuery)) {
                                    is ChatResult.Success -> {
                                        searchResults = r.data
                                        searchError = ""
                                    }
                                    is ChatResult.Error -> searchError = r.message
                                    is ChatResult.SchemaNotReady -> searchError = r.message
                                    is ChatResult.Unauthorized -> searchError = r.message
                                }
                            }
                        },
                        onBack = {
                            searchQuery = ""
                            showSearchPage = false
                            focusManager.clearFocus()
                        },
                    )
                } else {
                    val inboxLiquidState = rememberLiquidState()
                    var brandPillHeightPx by remember { mutableIntStateOf(0) }
                    val brandPillHeightDp = with(density) { brandPillHeightPx.toDp() }
                    val statusTopPadding = (contentPadding.calculateTopPadding() - 8.dp).coerceAtLeast(10.dp)
                    val bottomDockClearance = contentPadding.calculateBottomPadding()
                    val listTopPadding = if (brandPillHeightDp > 0.dp) {
                        statusTopPadding + brandPillHeightDp + 16.dp
                    } else {
                        statusTopPadding + 68.dp
                    }

                    BackHandler(enabled = showMenuDropdown) {
                        showMenuDropdown = false
                    }

                    val nowInstant = Instant.ofEpochMilli(nowTickMs)
                    val zone = ZoneId.systemDefault()
                    val currentHour = ZonedDateTime.ofInstant(nowInstant, zone).hour
                    val firstName = profile.fullName.trim().substringBefore(" ").ifBlank { profile.username }
                    val (greetingLine, statusQuote) = remember(firstName, conversations, session.userId, currentHour) {
                        ChatGreetingFormatter.buildChatStatusBanner(
                            firstName = firstName,
                            conversations = conversations,
                            currentUserId = session.userId,
                            hourOfDay = currentHour,
                        )
                    }

                    val filteredConversations = remember(conversations, selectedCategory, session.userId, nowTickMs) {
                        val cutoff24h = nowInstant.minusSeconds(24L * 3600L)
                        when (selectedCategory) {
                            ChatCategoryFilter.ALL -> conversations
                            ChatCategoryFilter.UNREAD -> conversations.filter {
                                it.unreadCount > 0 && it.lastMessageSenderId != session.userId
                            }
                            ChatCategoryFilter.RECENT -> conversations.filter {
                                val instant = ChatTimeFormatter.parseInstant(it.lastMessageAt)
                                instant != null && !instant.isBefore(cutoff24h)
                            }
                            ChatCategoryFilter.READ -> conversations.filter {
                                it.unreadCount == 0 || it.lastMessageSenderId == session.userId
                            }
                        }
                    }

                    val unreadConversations = remember(filteredConversations, session.userId) {
                        filteredConversations.filter {
                            it.unreadCount > 0 && it.lastMessageSenderId != session.userId
                        }
                    }
                    val readConversations = remember(filteredConversations, session.userId) {
                        filteredConversations.filter {
                            it.unreadCount == 0 || it.lastMessageSenderId == session.userId
                        }
                    }
                    val totalUnreadCount = remember(conversations, session.userId) {
                        conversations.sumOf {
                            if (it.lastMessageSenderId != session.userId) it.unreadCount else 0
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        // Sampling plane: ambient backdrop + full-bleed scrolling inbox
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .liquefiable(inboxLiquidState),
                        ) {
                            ChitAmbientBackdrop()

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    top = listTopPadding,
                                    bottom = bottomDockClearance,
                                ),
                            ) {
                                // Dynamic greeting & unread quote
                                item(key = "dynamic_greeting_quote") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp)
                                            .padding(top = 6.dp, bottom = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = greetingLine,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 17.sp,
                                                lineHeight = 22.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = ChitTextSecondary,
                                        )
                                        Text(
                                            text = statusQuote,
                                            style = MaterialTheme.typography.headlineLarge.copy(
                                                fontSize = 30.sp,
                                                lineHeight = 36.sp,
                                                letterSpacing = (-0.7).sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = ChitTextPrimary,
                                        )
                                    }
                                }

                                // Floating Category Pills
                                item(key = "category_pills") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 18.dp)
                                            .padding(bottom = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    ) {
                                        ChatCategoryFilter.entries.forEach { category ->
                                            val selected = selectedCategory == category
                                            val label = if (category == ChatCategoryFilter.UNREAD && totalUnreadCount > 0) {
                                                "${category.label} · $totalUnreadCount"
                                            } else {
                                                category.label
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .chitFrostedGlass(
                                                        shape = CircleShape,
                                                        accentFill = selected,
                                                        highlighted = !selected,
                                                        elevation = if (selected) 8.dp else 4.dp,
                                                    )
                                                    .clip(CircleShape)
                                                    .clickable { selectedCategory = category }
                                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    ),
                                                    color = if (selected) ChitTextPrimary else ChitTextSecondary,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (inboxError.isNotBlank()) {
                                    item(key = "inbox_error_banner") {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .padding(bottom = 12.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            color = LocalChitPalette.current.errorBannerBg,
                                            border = BorderStroke(1.dp, ChitDanger.copy(alpha = 0.28f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = inboxError,
                                                    modifier = Modifier.weight(1f),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = ChitDanger,
                                                )
                                                TextButton(
                                                    onClick = { scope.launch { refreshInbox(silent = false) } },
                                                ) {
                                                    Text("Retry", color = ChitAccentText)
                                                }
                                            }
                                        }
                                    }
                                }

                                when {
                                    isLoadingInbox -> {
                                        item(key = "loading_inbox") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 64.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                CircularProgressIndicator(color = ChitAccentText)
                                            }
                                        }
                                    }

                                    filteredConversations.isEmpty() -> {
                                        item(key = "empty_filtered_chats") {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 18.dp, vertical = 18.dp)
                                                    .chitFrostedGlass(
                                                        shape = RoundedCornerShape(28.dp),
                                                        highlighted = true,
                                                        elevation = 8.dp,
                                                    )
                                                    .padding(26.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(56.dp)
                                                        .chitFrostedGlass(
                                                            shape = CircleShape,
                                                            accentFill = true,
                                                            elevation = 6.dp,
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                                        contentDescription = null,
                                                        tint = ChitTextPrimary,
                                                        modifier = Modifier.size(25.dp),
                                                    )
                                                }
                                                Text(
                                                    text = when (selectedCategory) {
                                                        ChatCategoryFilter.ALL -> "No conversations yet"
                                                        ChatCategoryFilter.UNREAD -> "All caught up!"
                                                        ChatCategoryFilter.RECENT -> "No chats in the last 24h"
                                                        ChatCategoryFilter.READ -> "No read chats yet"
                                                    },
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = ChitTextPrimary,
                                                )
                                                Text(
                                                    text = if (selectedCategory == ChatCategoryFilter.ALL) {
                                                        "Tap the search button above to find someone and start chatting."
                                                    } else {
                                                        "Switch categories above or search for someone new."
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = ChitTextSecondary,
                                                )
                                                if (selectedCategory == ChatCategoryFilter.ALL) {
                                                    Box(
                                                        modifier = Modifier
                                                            .chitFrostedGlass(
                                                                shape = CircleShape,
                                                                accentFill = true,
                                                                elevation = 7.dp,
                                                            )
                                                            .clip(CircleShape)
                                                            .clickable { showSearchPage = true }
                                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Search,
                                                                contentDescription = null,
                                                                tint = ChitTextPrimary,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                            Text(
                                                                text = "Find someone to chat",
                                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                                color = ChitTextPrimary,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    else -> {
                                        // 1) Floating Unread Chats
                                        if (unreadConversations.isNotEmpty()) {
                                            items(
                                                items = unreadConversations,
                                                key = { "unread_${it.id}" },
                                            ) { conv ->
                                                FloatingUnreadConversationCard(
                                                    conversation = conv,
                                                    currentUserId = session.userId,
                                                    nowInstant = nowInstant,
                                                    modifier = Modifier
                                                        .animateItem()
                                                        .padding(horizontal = 16.dp)
                                                        .padding(bottom = 10.dp),
                                                    onAvatarClick = { onOpenPeerProfile(conv.peer) },
                                                    onClick = { onSelectConversation(conv.copy(unreadCount = 0)) },
                                                )
                                            }
                                            if (readConversations.isNotEmpty()) {
                                                item(key = "spacer_unread_to_read") {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                }
                                            }
                                        }

                                        // 2) Fixed Full-Width Read Chats (edge-to-edge)
                                        if (readConversations.isNotEmpty()) {
                                            itemsIndexed(
                                                items = readConversations,
                                                key = { _, it -> "read_${it.id}" },
                                            ) { index, conv ->
                                                FixedFullWidthReadConversationRow(
                                                    conversation = conv,
                                                    currentUserId = session.userId,
                                                    nowInstant = nowInstant,
                                                    showTopBorder = index == 0,
                                                    showBottomDivider = index < readConversations.lastIndex,
                                                    modifier = Modifier.animateItem(),
                                                    onAvatarClick = { onOpenPeerProfile(conv.peer) },
                                                    onClick = { onSelectConversation(conv.copy(unreadCount = 0)) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showMenuDropdown) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) { showMenuDropdown = false },
                            )
                        }

                        // Floating Top Header: Left (Logo + Chats) | Right (Expanding Liquid Glass Pill)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(
                                    top = statusTopPadding,
                                    start = 16.dp,
                                    end = 16.dp,
                                ),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .onSizeChanged { brandPillHeightPx = it.height }
                                    .chitLiquidGlass(
                                        liquidState = inboxLiquidState,
                                        shape = CircleShape,
                                        frost = 8.dp,
                                        refraction = 0.34f,
                                        curve = 0.22f,
                                        edge = 0.036f,
                                        dispersion = 0.042f,
                                        elevation = 10.dp,
                                    )
                                    .padding(start = 10.dp, end = 16.dp, top = 7.dp, bottom = 7.dp),
                            ) {
                                ChitChaiLogoMark(size = 30.dp)
                                Text(
                                    text = "Chats",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = ChitTextPrimary,
                                )
                            }

                            val menuActions = buildList {
                                add(
                                    ChitGlassMenuAction(
                                        label = "New chat · Find people",
                                        icon = Icons.Rounded.PersonSearch,
                                        onClick = {
                                            showMenuDropdown = false
                                            showSearchPage = true
                                        },
                                    ),
                                )
                                if (totalUnreadCount > 0) {
                                    add(
                                        ChitGlassMenuAction(
                                            label = "Mark all as read",
                                            icon = Icons.Rounded.DoneAll,
                                            onClick = {
                                                showMenuDropdown = false
                                                markAllUnreadAsRead()
                                            },
                                        ),
                                    )
                                }
                                add(
                                    ChitGlassMenuAction(
                                        label = if (selectedCategory == ChatCategoryFilter.UNREAD) {
                                            "Show all chats"
                                        } else {
                                            "Filter unread chats"
                                        },
                                        icon = Icons.Rounded.ChatBubbleOutline,
                                        onClick = {
                                            showMenuDropdown = false
                                            selectedCategory = if (selectedCategory == ChatCategoryFilter.UNREAD) {
                                                ChatCategoryFilter.ALL
                                            } else {
                                                ChatCategoryFilter.UNREAD
                                            }
                                        },
                                    ),
                                )
                                add(
                                    ChitGlassMenuAction(
                                        label = "Profile & passkey",
                                        icon = Icons.Rounded.Person,
                                        onClick = {
                                            showMenuDropdown = false
                                            onOpenProfile()
                                        },
                                    ),
                                )
                            }

                            ChitLiquidExpandingActionPill(
                                liquidState = inboxLiquidState,
                                expanded = showMenuDropdown,
                                searchContentDescription = "Search chats and people",
                                menuContentDescription = "Chat options menu",
                                actions = menuActions,
                                onSearchClick = {
                                    showMenuDropdown = false
                                    showSearchPage = true
                                },
                                onToggleMenu = { showMenuDropdown = !showMenuDropdown },
                                modifier = Modifier.align(Alignment.TopEnd),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatSearchPage(
    contentPadding: PaddingValues,
    conversations: List<DirectConversation>,
    currentUserId: String,
    searchQuery: String,
    searchResults: List<ChatUserSummary>,
    isSearching: Boolean,
    searchError: String,
    openingUserId: String?,
    nowTickMs: Long,
    onQueryChange: (String) -> Unit,
    onOpenConversation: (DirectConversation) -> Unit,
    onStartOrOpenUser: (ChatUserSummary) -> Unit,
    onOpenUserProfile: (ChatUserSummary) -> Unit,
    onRetrySearch: () -> Unit,
    onBack: () -> Unit,
) {
    val searchFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val searchLiquidState = rememberLiquidState()
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val topBarHeightDp = with(density) { topBarHeightPx.toDp() }
    val listTopPadding = if (topBarHeightDp > 0.dp) topBarHeightDp + 10.dp else 100.dp
    val bottomClearance = contentPadding.calculateBottomPadding()
    val nowInstant = Instant.ofEpochMilli(nowTickMs)

    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        delay(120L)
        runCatching { searchFocusRequester.requestFocus() }
    }

    val matchingExisting = remember(conversations, searchQuery) {
        val clean = searchQuery.trim().removePrefix("@").lowercase()
        if (clean.isEmpty()) emptyList()
        else conversations.filter {
            it.peer.username.lowercase().contains(clean) ||
                it.peer.fullName.lowercase().contains(clean)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(searchLiquidState),
        ) {
            ChitAmbientBackdrop()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = listTopPadding,
                    bottom = bottomClearance,
                ),
            ) {
                if (searchError.isNotBlank()) {
                    item(key = "search_error") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = LocalChitPalette.current.errorBannerBg,
                            border = BorderStroke(1.dp, ChitDanger.copy(alpha = 0.28f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = searchError,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChitDanger,
                                )
                                TextButton(onClick = onRetrySearch) {
                                    Text("Retry", color = ChitAccentText)
                                }
                            }
                        }
                    }
                }

                if (matchingExisting.isNotEmpty()) {
                    item(key = "header_matching_chats") {
                        Text(
                            text = "EXISTING CHATS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = ChitTextSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                    items(
                        items = matchingExisting,
                        key = { "existing_${it.id}" },
                    ) { conv ->
                        FloatingUnreadConversationCard(
                            conversation = conv,
                            currentUserId = currentUserId,
                            nowInstant = nowInstant,
                            modifier = Modifier.animateItem(),
                            onAvatarClick = { onOpenUserProfile(conv.peer) },
                            onClick = { onOpenConversation(conv) },
                        )
                    }
                }

                item(key = "header_people") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 4.dp,
                                end = 4.dp,
                                top = if (matchingExisting.isNotEmpty()) 6.dp else 0.dp,
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "PEOPLE ON CHIT CHAI" else "SEARCH RESULTS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = ChitTextSecondary,
                        )
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ChitAccentText,
                            )
                        }
                    }
                }

                if (!isSearching && searchResults.isEmpty() && searchError.isBlank()) {
                    item(key = "empty_search") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .chitFrostedGlass(
                                    shape = RoundedCornerShape(24.dp),
                                    highlighted = true,
                                    elevation = 6.dp,
                                )
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonSearch,
                                contentDescription = null,
                                tint = ChitAccentText,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "No other members available yet"
                                } else {
                                    "No user found for \"${searchQuery.trim()}\""
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = ChitTextPrimary,
                            )
                            Text(
                                text = "Try searching by exact @username or display name.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChitTextSecondary,
                            )
                        }
                    }
                } else {
                    items(
                        items = searchResults,
                        key = { "user_${it.id}" },
                    ) { user ->
                        UserSearchResultRow(
                            user = user,
                            isOpening = openingUserId == user.id,
                            hasExistingChat = conversations.any { it.peer.id == user.id },
                            modifier = Modifier.animateItem(),
                            onAvatarClick = { onOpenUserProfile(user) },
                            onClick = { onStartOrOpenUser(user) },
                        )
                    }
                }
            }
        }

        // Dedicated floating Liquid Glass Search Top Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { topBarHeightPx = it.height }
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ChitGlassIconButton(
                onClick = onBack,
                liquidState = searchLiquidState,
                size = 48.dp,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Chats",
                    tint = ChitTextPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .chitLiquidGlass(
                        liquidState = searchLiquidState,
                        shape = CircleShape,
                        frost = 8.dp,
                        refraction = 0.34f,
                        curve = 0.22f,
                        edge = 0.036f,
                        dispersion = 0.044f,
                        elevation = 12.dp,
                    ),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { onQueryChange(it.take(40)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester),
                    placeholder = {
                        Text(
                            text = "Search @username or name…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = ChitTextSecondary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = ChitAccentText,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = ChitTextSecondary,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    shape = CircleShape,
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
        }
    }
}

@Composable
private fun UserSearchResultRow(
    user: ChatUserSummary,
    isOpening: Boolean,
    hasExistingChat: Boolean,
    modifier: Modifier = Modifier,
    onAvatarClick: () -> Unit = {},
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .chitFrostedGlass(
                shape = RoundedCornerShape(22.dp),
                elevation = 5.dp,
            )
            .clickable(enabled = !isOpening, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = !isOpening, onClick = onAvatarClick),
            ) {
                UserAvatarBadge(user = user, sizeDp = 46)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = user.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChitTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = buildString {
                    if (user.handleLabel.isNotBlank()) append(user.handleLabel)
                    if (user.city.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(user.city)
                    }
                }
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = ChitAccentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (user.bio.isNotBlank()) {
                    Text(
                        text = user.bio,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (isOpening) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = ChitAccentText,
                )
            } else {
                Box(
                    modifier = Modifier
                        .chitFrostedGlass(
                            shape = CircleShape,
                            accentFill = !hasExistingChat,
                            highlighted = hasExistingChat,
                            elevation = 3.dp,
                        )
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = if (hasExistingChat) "Open" else "Chat",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (hasExistingChat) ChitAccentText else ChitOnAccent,
                    )
                }
            }
        }
    }
}

/**
 * Floating Liquid Glass card used for unread conversations (no username shown).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FloatingUnreadConversationCard(
    conversation: DirectConversation,
    currentUserId: String,
    nowInstant: Instant,
    modifier: Modifier = Modifier,
    onAvatarClick: () -> Unit = {},
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hasUnread = conversation.unreadCount > 0 && conversation.lastMessageSenderId != currentUserId
    Box(
        modifier = modifier
            .fillMaxWidth()
            .chitFrostedGlass(
                shape = RoundedCornerShape(24.dp),
                highlighted = hasUnread,
                elevation = if (hasUnread) 10.dp else 5.dp,
                borderWidth = if (hasUnread) 1.3.dp else 1.dp,
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAvatarClick()
                },
            )
            .padding(horizontal = 15.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAvatarClick),
            ) {
                UserAvatarBadge(user = conversation.peer, sizeDp = 48)
            }
            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = conversation.peer.displayTitle,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ChitTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val timeLabel = ChatTimeFormatter.formatConversationTime(
                        isoTimestamp = conversation.lastMessageAt,
                        nowInstant = nowInstant,
                    )
                    if (timeLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ChitAccentText,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val previewText = when {
                        conversation.lastMessageText.isBlank() -> "Say hello to start chatting"
                        conversation.lastMessageSenderId == currentUserId -> "You: ${conversation.lastMessageText}"
                        else -> conversation.lastMessageText
                    }
                    Text(
                        text = previewText,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = ChitTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (hasUnread) {
                        Spacer(modifier = Modifier.width(8.dp))
                        val badgePalette = LocalChitPalette.current
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ChitGlassAccentTop, ChitGlassAccentBottom),
                                    ),
                                )
                                .border(1.dp, badgePalette.glassBorderNeutral, CircleShape)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ChitOnAccent,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fixed, full-width edge-to-edge row used for already-read conversations (no username shown).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FixedFullWidthReadConversationRow(
    conversation: DirectConversation,
    currentUserId: String,
    nowInstant: Instant,
    showTopBorder: Boolean,
    showBottomDivider: Boolean,
    modifier: Modifier = Modifier,
    onAvatarClick: () -> Unit = {},
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val palette = LocalChitPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.rowFillTop,
                        palette.rowFillBottom,
                    ),
                ),
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAvatarClick()
                },
            ),
    ) {
        if (showTopBorder) {
            HorizontalDivider(color = ChitBorderSubtle, thickness = 1.dp)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAvatarClick),
            ) {
                UserAvatarBadge(user = conversation.peer, sizeDp = 46)
            }
            Spacer(modifier = Modifier.width(13.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = conversation.peer.displayTitle,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ChitTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val timeLabel = ChatTimeFormatter.formatConversationTime(
                        isoTimestamp = conversation.lastMessageAt,
                        nowInstant = nowInstant,
                    )
                    if (timeLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChitTextSecondary,
                        )
                    }
                }

                val previewText = when {
                    conversation.lastMessageText.isBlank() -> "Say hello to start chatting"
                    conversation.lastMessageSenderId == currentUserId -> "You: ${conversation.lastMessageText}"
                    else -> conversation.lastMessageText
                }
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChitTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showBottomDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 79.dp, end = 20.dp),
                color = ChitBorderSubtle,
                thickness = 0.8.dp,
            )
        } else {
            HorizontalDivider(color = ChitBorderSubtle, thickness = 1.dp)
        }
    }
}
