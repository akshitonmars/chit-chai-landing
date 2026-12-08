package com.chitchai.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.chitchai.app.data.LocalChatCache
import com.chitchai.app.data.RealtimeConnectionState
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitAmbientBackdrop
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitGlassAccentBottom
import com.chitchai.app.ui.theme.ChitGlassAccentTop
import com.chitchai.app.ui.theme.ChitGlassPill
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.chitFrostedGlass
import com.chitchai.app.ui.theme.chitLiquidGlass
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Composable
fun ChatScreen(
    contentPadding: PaddingValues,
    session: UserSession,
    realtimeClient: DirectChatRealtimeClient,
    activeConversation: DirectConversation?,
    onSelectConversation: (DirectConversation?) -> Unit,
    onEnsureValidSession: suspend (Boolean) -> UserSession?,
    onUnreadTotalChanged: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val searchFocusRequester = remember { FocusRequester() }
    val chatCache = remember(context) { LocalChatCache(context) }
    val syncMutex = remember { Mutex() }

    val connectionState by realtimeClient.connectionState.collectAsState()
    val latestSession by rememberUpdatedState(session)
    val latestOpenConversationId by rememberUpdatedState(activeConversation?.id)
    val latestEnsureValidSession by rememberUpdatedState(onEnsureValidSession)
    val latestConnectionState by rememberUpdatedState(connectionState)
    val latestOnUnreadTotalChanged by rememberUpdatedState(onUnreadTotalChanged)

    var conversations by remember(session.userId) {
        mutableStateOf(chatCache.loadConversations(session.userId))
    }
    var isLoadingInbox by remember(session.userId) {
        mutableStateOf(conversations.isEmpty())
    }
    var inboxError by remember(session.userId) { mutableStateOf("") }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var searchResults by remember(session.userId) { mutableStateOf<List<ChatUserSummary>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }
    var openingUserId by remember { mutableStateOf<String?>(null) }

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
                val synced = res.data.map { conv ->
                    if (conv.id == openId) conv.copy(unreadCount = 0) else conv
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
    }

    LaunchedEffect(session.userId) {
        refreshInbox(silent = conversations.isNotEmpty())
    }

    // Re-sync automatically whenever Realtime connects or reconnects.
    LaunchedEffect(connectionState, session.userId) {
        if (connectionState == RealtimeConnectionState.CONNECTED) {
            refreshInbox(silent = true)
        }
    }

    // Re-sync automatically when returning to the app from background.
    DisposableEffect(lifecycleOwner, activeConversation?.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && latestOpenConversationId == null) {
                scope.launch { refreshInbox(silent = true) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Foreground automatic safety-net sync so chats always stay live without a refresh button.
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

    // Live inbox updates whenever a Realtime broadcast or Postgres change arrives.
    LaunchedEffect(session.userId) {
        realtimeClient.events.collect { event ->
            when (event) {
                is ChatRealtimeEvent.MessageReceived -> {
                    val msg = event.message
                    val existingIdx = conversations.indexOfFirst { it.id == msg.conversationId }
                    if (existingIdx >= 0) {
                        val existing = conversations[existingIdx]
                        val isViewingThis = latestOpenConversationId == msg.conversationId
                        val shouldIncrementUnread = !isViewingThis && msg.senderId != session.userId
                        val updatedConv = existing.copy(
                            lastMessageText = msg.body,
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
                is ChatRealtimeEvent.ConversationRead, is ChatRealtimeEvent.TypingReceived -> Unit
            }
        }
    }

    // Debounced live user search whenever search bar has input or focus.
    LaunchedEffect(searchQuery, isSearchFocused, session.userId) {
        if (!isSearchFocused && searchQuery.isBlank()) {
            searchResults = emptyList()
            isSearching = false
            searchError = ""
            return@LaunchedEffect
        }
        isSearching = true
        searchError = ""
        if (searchQuery.isNotBlank()) {
            delay(220L)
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
            isSearchFocused = false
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
                    isSearchFocused = false
                    focusManager.clearFocus()
                    onSelectConversation(res.data)
                }
                is ChatResult.SchemaNotReady -> searchError = res.message
                is ChatResult.Unauthorized -> searchError = res.message
                is ChatResult.Error -> searchError = res.message
            }
        }
    }

    // Active 1-on-1 conversation screen
    if (activeConversation != null) {
        ChatThreadScreen(
            conversation = activeConversation,
            session = session,
            realtimeClient = realtimeClient,
            chatCache = chatCache,
            onEnsureValidSession = onEnsureValidSession,
            onConversationActivity = { updated ->
                updateConversationInInbox(updated)
                if (activeConversation.id == updated.id) {
                    onSelectConversation(updated)
                }
            },
            onBack = {
                onSelectConversation(null)
                scope.launch { refreshInbox(silent = true) }
            },
        )
        return
    }

    val showingSearchMode = isSearchFocused || searchQuery.isNotBlank()
    BackHandler(enabled = showingSearchMode) {
        searchQuery = ""
        isSearchFocused = false
        focusManager.clearFocus()
    }

    val matchingExisting = remember(conversations, searchQuery) {
        val clean = searchQuery.trim().removePrefix("@").lowercase()
        if (clean.isEmpty()) emptyList()
        else conversations.filter {
            it.peer.username.lowercase().contains(clean) ||
                it.peer.fullName.lowercase().contains(clean)
        }
    }

    val inboxLiquidState = rememberLiquidState()
    var floatingHeaderHeightPx by remember { mutableIntStateOf(0) }
    val floatingHeaderHeightDp = with(density) { floatingHeaderHeightPx.toDp() }
    val statusTopPadding = (contentPadding.calculateTopPadding() - 8.dp).coerceAtLeast(10.dp)
    val bottomDockClearance = contentPadding.calculateBottomPadding()
    val listTopPadding = if (floatingHeaderHeightDp > 0.dp) {
        floatingHeaderHeightDp + 8.dp
    } else {
        statusTopPadding + 148.dp
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Sampling plane: ambient backdrop + edge-to-edge scrolling list that glides behind
        // both the top floating Liquid Glass header/search bar and the bottom Liquid Glass dock.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(inboxLiquidState),
        ) {
            ChitAmbientBackdrop()

            if (showingSearchMode) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = listTopPadding,
                        bottom = bottomDockClearance,
                    ),
                ) {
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
                            ConversationRowCard(
                                conversation = conv,
                                currentUserId = session.userId,
                                modifier = Modifier.animateItem(),
                                onClick = {
                                    searchQuery = ""
                                    isSearchFocused = false
                                    focusManager.clearFocus()
                                    onSelectConversation(conv.copy(unreadCount = 0))
                                },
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
                                onClick = { startOrOpenChat(user) },
                            )
                        }
                    }
                }
            } else {
                when {
                    isLoadingInbox -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = listTopPadding, bottom = bottomDockClearance),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = ChitAccentText)
                        }
                    }

                    conversations.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = listTopPadding,
                                    bottom = bottomDockClearance,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .chitFrostedGlass(
                                        shape = RoundedCornerShape(28.dp),
                                        highlighted = true,
                                        elevation = 9.dp,
                                    )
                                    .padding(26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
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
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Text(
                                    text = "No conversations yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ChitTextPrimary,
                                )
                                Text(
                                    text = "Search any @username or name above to start an instant, auto-updating 1-on-1 chat.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChitTextSecondary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .chitFrostedGlass(
                                            shape = CircleShape,
                                            accentFill = true,
                                            elevation = 7.dp,
                                        )
                                        .clip(CircleShape)
                                        .clickable { searchFocusRequester.requestFocus() }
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

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(
                                start = 18.dp,
                                end = 18.dp,
                                top = listTopPadding,
                                bottom = bottomDockClearance,
                            ),
                        ) {
                            items(
                                items = conversations,
                                key = { it.id },
                            ) { conv ->
                                ConversationRowCard(
                                    conversation = conv,
                                    currentUserId = session.userId,
                                    modifier = Modifier.animateItem(),
                                    onClick = { onSelectConversation(conv.copy(unreadCount = 0)) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass Header & Search Bar (sibling layer sampling inboxLiquidState)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { floatingHeaderHeightPx = it.height }
                .padding(
                    top = statusTopPadding,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 4.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Chats",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ChitTextPrimary,
                )

                ChitGlassPill(
                    liquidState = inboxLiquidState,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ConnectionDot(connectionState = connectionState, pulse = true)
                        Text(
                            text = when (connectionState) {
                                RealtimeConnectionState.CONNECTED -> "Live"
                                RealtimeConnectionState.CONNECTING -> "Syncing…"
                                RealtimeConnectionState.DISCONNECTED -> "Auto-sync"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ChitTextPrimary,
                        )
                    }
                }
            }

            // Floating Liquid Glass Search Capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .chitLiquidGlass(
                        liquidState = inboxLiquidState,
                        shape = CircleShape,
                        frost = 16.dp,
                        refraction = 0.24f,
                        curve = 0.16f,
                        edge = 0.028f,
                        dispersion = 0.024f,
                        elevation = 10.dp,
                    ),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(40) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                        .onFocusChanged { isSearchFocused = it.isFocused },
                    placeholder = {
                        Text(
                            text = "Search @username or name to chat…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = ChitTextSecondary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = if (showingSearchMode) ChitAccentText else ChitTextSecondary,
                        )
                    },
                    trailingIcon = {
                        if (showingSearchMode) {
                            IconButton(
                                onClick = {
                                    if (searchQuery.isNotEmpty()) {
                                        searchQuery = ""
                                    } else {
                                        isSearchFocused = false
                                        focusManager.clearFocus()
                                    }
                                },
                            ) {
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

            val activeBannerError = if (showingSearchMode) searchError else inboxError
            if (activeBannerError.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xECFFF5F5),
                    border = BorderStroke(1.dp, ChitDanger.copy(alpha = 0.30f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = activeBannerError,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChitDanger,
                        )
                        TextButton(
                            onClick = {
                                scope.launch {
                                    if (showingSearchMode) {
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
                                    } else {
                                        refreshInbox(silent = false)
                                    }
                                }
                            },
                        ) {
                            Text("Retry", color = ChitAccentText)
                        }
                    }
                }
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
            UserAvatarBadge(user = user, sizeDp = 46)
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
                        color = if (hasExistingChat) ChitAccentText else ChitTextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationRowCard(
    conversation: DirectConversation,
    currentUserId: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val hasUnread = conversation.unreadCount > 0 && conversation.lastMessageSenderId != currentUserId

    Box(
        modifier = modifier
            .fillMaxWidth()
            .chitFrostedGlass(
                shape = RoundedCornerShape(24.dp),
                highlighted = hasUnread,
                elevation = if (hasUnread) 8.dp else 4.dp,
                borderWidth = if (hasUnread) 1.3.dp else 1.dp,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatarBadge(user = conversation.peer, sizeDp = 48)
            Spacer(modifier = Modifier.width(12.dp))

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
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = ChitTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val timeLabel = ChatTimeFormatter.formatConversationTime(conversation.lastMessageAt)
                    if (timeLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (hasUnread) ChitAccentText else ChitTextSecondary,
                        )
                    }
                }

                if (conversation.peer.handleLabel.isNotBlank()) {
                    Text(
                        text = conversation.peer.handleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitAccentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                            fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (hasUnread) ChitTextPrimary else ChitTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (hasUnread) {
                        Spacer(modifier = Modifier.width(8.dp))
                        val infiniteTransition = rememberInfiniteTransition(label = "unreadGlow")
                        val pulseAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.85f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1400),
                                repeatMode = RepeatMode.Reverse,
                            ),
                            label = "unreadBadgeAlpha",
                        )
                        Box(
                            modifier = Modifier
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ChitGlassAccentTop, ChitGlassAccentBottom),
                                    ),
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ChitTextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}
