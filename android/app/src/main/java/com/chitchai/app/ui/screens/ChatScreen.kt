package com.chitchai.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitSurface
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    contentPadding: PaddingValues,
    session: UserSession,
    realtimeClient: DirectChatRealtimeClient,
    activeConversation: DirectConversation?,
    onSelectConversation: (DirectConversation?) -> Unit,
    onEnsureValidSession: suspend (Boolean) -> UserSession?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    val chatCache = remember(context) { LocalChatCache(context) }

    val connectionState by realtimeClient.connectionState.collectAsState()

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

    suspend fun refreshInbox() {
        val activeSess = onEnsureValidSession(false) ?: session
        var res = DirectChatClient.listConversations(activeSess)
        if (res is ChatResult.Unauthorized) {
            onEnsureValidSession(true)?.let { refreshed ->
                res = DirectChatClient.listConversations(refreshed)
            }
        }
        when (res) {
            is ChatResult.Success -> {
                val openId = activeConversation?.id
                val synced = res.data.map { conv ->
                    if (conv.id == openId) conv.copy(unreadCount = 0) else conv
                }
                conversations = synced
                chatCache.saveConversations(activeSess.userId, synced)
                inboxError = ""
            }
            is ChatResult.SchemaNotReady -> inboxError = res.message
            is ChatResult.Unauthorized -> inboxError = res.message
            is ChatResult.Error -> inboxError = res.message
        }
        isLoadingInbox = false
    }

    LaunchedEffect(session.userId) {
        refreshInbox()
    }

    val currentOpenConversationId by rememberUpdatedState(activeConversation?.id)

    // Live inbox updates whenever a Realtime message or Postgres change arrives.
    LaunchedEffect(session.userId) {
        realtimeClient.events.collect { event ->
            when (event) {
                is ChatRealtimeEvent.MessageReceived -> {
                    val msg = event.message
                    val existingIdx = conversations.indexOfFirst { it.id == msg.conversationId }
                    if (existingIdx >= 0) {
                        val existing = conversations[existingIdx]
                        val isViewingThis = currentOpenConversationId == msg.conversationId
                        val shouldIncrementUnread = !isViewingThis && msg.senderId != session.userId
                        val updatedConv = existing.copy(
                            lastMessageText = msg.body,
                            lastMessageSenderId = msg.senderId,
                            lastMessageAt = msg.createdAt,
                            unreadCount = if (isViewingThis) 0 else if (shouldIncrementUnread) existing.unreadCount + 1 else existing.unreadCount,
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
                        refreshInbox()
                    }
                }
                is ChatRealtimeEvent.InboxSyncRequested -> refreshInbox()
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
        val activeSess = onEnsureValidSession(false) ?: session
        var res = DirectChatClient.searchUsers(activeSess, searchQuery)
        if (res is ChatResult.Unauthorized) {
            onEnsureValidSession(true)?.let { refreshed ->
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
            val activeSess = onEnsureValidSession(false) ?: session
            var res = DirectChatClient.getOrCreateConversation(activeSess, user.id)
            if (res is ChatResult.Unauthorized) {
                onEnsureValidSession(true)?.let { refreshed ->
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
                scope.launch { refreshInbox() }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Chats",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ChitTextPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ConnectionDot(connectionState = connectionState)
                    Text(
                        text = when (connectionState) {
                            RealtimeConnectionState.CONNECTED -> "Live · Direct messages"
                            RealtimeConnectionState.CONNECTING -> "Connecting…"
                            RealtimeConnectionState.DISCONNECTED -> "Direct messages"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = ChitTextSecondary,
                    )
                }
            }

            IconButton(
                onClick = {
                    isLoadingInbox = conversations.isEmpty()
                    scope.launch { refreshInbox() }
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh chats",
                    tint = ChitTextSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // User Search Bar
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
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ChitTextPrimary,
                unfocusedBorderColor = ChitBorderSubtle,
                focusedTextColor = ChitTextPrimary,
                unfocusedTextColor = ChitTextPrimary,
                cursorColor = ChitTextPrimary,
                focusedContainerColor = ChitSurface,
                unfocusedContainerColor = ChitSurface,
            ),
        )

        Spacer(modifier = Modifier.height(14.dp))

        val activeBannerError = if (showingSearchMode) searchError else inboxError
        if (activeBannerError.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                shape = RoundedCornerShape(14.dp),
                color = ChitDanger.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, ChitDanger.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                                    val activeSess = onEnsureValidSession(false) ?: session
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
                                    refreshInbox()
                                }
                            }
                        },
                    ) {
                        Text("Retry", color = ChitAccentText)
                    }
                }
            }
        }

        if (showingSearchMode) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
            ) {
                if (matchingExisting.isNotEmpty()) {
                    item(key = "header_matching_chats") {
                        Text(
                            text = "EXISTING CHATS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChitTextSecondary,
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                    items(
                        items = matchingExisting,
                        key = { "existing_${it.id}" },
                    ) { conv ->
                        ConversationRowCard(
                            conversation = conv,
                            currentUserId = session.userId,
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
                        modifier = Modifier.fillMaxWidth().padding(top = if (matchingExisting.isNotEmpty()) 6.dp else 0.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "PEOPLE ON CHIT CHAI" else "SEARCH RESULTS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = ChitSurface,
                            border = BorderStroke(1.dp, ChitBorderSubtle),
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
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
                            onClick = { startOrOpenChat(user) },
                        )
                    }
                }
            }
        } else {
            when {
                isLoadingInbox -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ChitAccentText)
                    }
                }

                conversations.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = ChitSurface,
                            border = BorderStroke(1.dp, ChitBorderSubtle),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(ChitAccentMuted),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = ChitAccentText,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Text(
                                    text = "No conversations yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ChitTextPrimary,
                                )
                                Text(
                                    text = "Search any @username or name above to start a fast 1-on-1 chat.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChitTextSecondary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Button(
                                    onClick = { searchFocusRequester.requestFocus() },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChitAccent,
                                        contentColor = ChitTextPrimary,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Find someone to chat", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 18.dp),
                    ) {
                        items(
                            items = conversations,
                            key = { it.id },
                        ) { conv ->
                            ConversationRowCard(
                                conversation = conv,
                                currentUserId = session.userId,
                                onClick = { onSelectConversation(conv.copy(unreadCount = 0)) },
                            )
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
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = !isOpening, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = ChitBackground,
        border = BorderStroke(1.dp, ChitBorderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                Surface(
                    shape = CircleShape,
                    color = ChitAccentMuted,
                    border = BorderStroke(1.dp, ChitAccent.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = if (hasExistingChat) "Open" else "Chat",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ChitAccentText,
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
    onClick: () -> Unit,
) {
    val hasUnread = conversation.unreadCount > 0 && conversation.lastMessageSenderId != currentUserId
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (hasUnread) ChitSurface else ChitBackground,
        border = BorderStroke(
            width = if (hasUnread) 1.3.dp else 1.dp,
            color = if (hasUnread) ChitAccent.copy(alpha = 0.7f) else ChitBorderSubtle,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ChitAccent)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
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
