package com.chitchai.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.AuthSessionStore
import com.chitchai.app.data.ChatRealtimeEvent
import com.chitchai.app.data.ChatResult
import com.chitchai.app.data.ChatUserSummary
import com.chitchai.app.data.DirectChatClient
import com.chitchai.app.data.DirectChatRealtimeClient
import com.chitchai.app.data.DirectConversation
import com.chitchai.app.data.E2eeCryptoManager
import com.chitchai.app.data.E2eeMediaCoordinator
import com.chitchai.app.data.LocalChatCache
import com.chitchai.app.data.LocalProfilePreferencesStore
import com.chitchai.app.data.ProfileMediaManager
import com.chitchai.app.data.SecureMediaVault
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.components.AppTab
import com.chitchai.app.ui.components.ChitChaiBottomBar
import com.chitchai.app.ui.screens.ChatScreen
import com.chitchai.app.ui.screens.DiscoverScreen
import com.chitchai.app.ui.screens.OnboardingScreen
import com.chitchai.app.ui.screens.PeerProfileScreen
import com.chitchai.app.ui.screens.ProfileScreen
import com.chitchai.app.ui.screens.StallsScreen
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitAmbientBackdrop
import com.chitchai.app.ui.theme.ChitChaiTheme
import com.chitchai.app.ui.theme.ChitGlassPanel
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.net.URLDecoder

class MainActivity : FragmentActivity() {
    private var incomingAuthUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        incomingAuthUri = intent?.data
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            ChitChaiTheme {
                ChitChaiApp(
                    pendingAuthUri = incomingAuthUri,
                    onConsumedAuthUri = { incomingAuthUri = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data != null) {
            incomingAuthUri = intent.data
        }
    }
}

private fun parseCallbackParams(uri: Uri): Map<String, String> {
    val result = mutableMapOf<String, String>()
    uri.queryParameterNames.forEach { key ->
        uri.getQueryParameter(key)?.let { value -> result[key] = value }
    }
    val fragment = uri.fragment.orEmpty()
    if (fragment.isNotBlank()) {
        fragment.split("&").forEach { pair ->
            val parts = pair.split("=", limit = 2)
            if (parts.size == 2) {
                val k = runCatching { URLDecoder.decode(parts[0], "UTF-8") }.getOrElse { parts[0] }
                val v = runCatching { URLDecoder.decode(parts[1], "UTF-8") }.getOrElse { parts[1] }
                result[k] = v
            }
        }
    }
    return result
}

@Composable
private fun ChitChaiApp(
    pendingAuthUri: Uri?,
    onConsumedAuthUri: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val sessionStore = remember(context) { AuthSessionStore(context) }
    val chatCache = remember(context) { LocalChatCache(context) }
    val profilePrefsStore = remember(context) { LocalProfilePreferencesStore(context) }
    val realtimeClient = remember { DirectChatRealtimeClient() }
    val e2eeCoordinator = remember(context, realtimeClient, chatCache) {
        E2eeMediaCoordinator(context.applicationContext, realtimeClient, chatCache)
    }
    val refreshMutex = remember { Mutex() }

    var activeSession by remember { mutableStateOf(sessionStore.loadSession()) }
    var activeProfile by remember { mutableStateOf<UserProfile?>(null) }
    var isCheckingSession by remember { mutableStateOf(activeSession != null) }
    var sessionError by remember { mutableStateOf("") }
    var sessionRetry by rememberSaveable { mutableIntStateOf(0) }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.CHAT) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var activeConversation by remember { mutableStateOf<DirectConversation?>(null) }
    var inspectedPeerProfile by remember { mutableStateOf<ChatUserSummary?>(null) }
    var openingPeerChatBusy by remember { mutableStateOf(false) }
    var unreadChatCount by rememberSaveable { mutableIntStateOf(0) }
    var friendsList by remember { mutableStateOf<List<ChatUserSummary>>(emptyList()) }

    DisposableEffect(Unit) {
        onDispose {
            e2eeCoordinator.stop()
            realtimeClient.disconnect()
        }
    }

    // Handle chitchai://auth-callback deep link from email confirmation links
    LaunchedEffect(pendingAuthUri) {
        val uri = pendingAuthUri ?: return@LaunchedEffect
        if (uri.scheme == "chitchai" && uri.host == "auth-callback") {
            val params = parseCallbackParams(uri)
            val accessToken = params["access_token"].orEmpty()
            val refreshToken = params["refresh_token"].orEmpty()
            onConsumedAuthUri()
            if (accessToken.isNotBlank()) {
                when (val res = AuthProfileClient.hydrateSessionFromTokens(accessToken, refreshToken)) {
                    is AuthResult.Success -> {
                        val sess = res.data
                        sessionStore.saveSession(sess)
                        activeSession = sess
                        val fetched = (AuthProfileClient.fetchProfile(sess) as? AuthResult.Success)?.data
                            ?: UserProfile(id = sess.userId, email = sess.email)
                        activeProfile = profilePrefsStore.mergeLocalIdentityCache(fetched)
                    }
                    is AuthResult.Error -> sessionError = res.message
                    else -> Unit
                }
            }
        }
    }

    LaunchedEffect(activeSession?.userId, sessionRetry) {
        val current = activeSession
        if (current == null) {
            isCheckingSession = false
            activeProfile = null
            sessionError = ""
            return@LaunchedEffect
        }

        isCheckingSession = true
        sessionError = ""
        val nowSec = System.currentTimeMillis() / 1000L
        val validSession = if (current.expiresAtEpochSec > 0L && nowSec > current.expiresAtEpochSec - 60L) {
            when (val refreshed = AuthProfileClient.refreshSession(current.refreshToken)) {
                is AuthResult.Success -> refreshed.data
                is AuthResult.Error -> {
                    sessionError = refreshed.message
                    null
                }
                else -> null
            }
        } else current

        if (validSession != null) {
            when (val result = AuthProfileClient.fetchProfile(validSession)) {
                is AuthResult.Success -> {
                    activeSession = validSession
                    activeProfile = profilePrefsStore.mergeLocalIdentityCache(result.data)
                    sessionStore.saveSession(validSession)
                }
                is AuthResult.Error -> sessionError = result.message
                else -> sessionError = "Unable to load your profile."
            }
        }
        isCheckingSession = false
    }

    fun completeAuthentication(session: UserSession, profile: UserProfile) {
        sessionStore.saveSession(session)
        activeSession = session
        activeProfile = profilePrefsStore.mergeLocalIdentityCache(profile)
        sessionError = ""
        currentTab = AppTab.CHAT
        showProfile = false
    }

    fun signOut() {
        val token = activeSession?.accessToken.orEmpty()
        val signingOutUserId = activeSession?.userId.orEmpty()
        e2eeCoordinator.stop()
        realtimeClient.disconnect()
        chatCache.clearAll()
        if (signingOutUserId.isNotBlank()) {
            ProfileMediaManager.clearUserMedia(context, signingOutUserId)
        }
        ProfileMediaManager.clearAllMemoryCache()
        profilePrefsStore.clearAll()
        SecureMediaVault.clearAll(context)
        E2eeCryptoManager.clear(context)
        sessionStore.clearSession()
        activeSession = null
        activeProfile = null
        activeConversation = null
        inspectedPeerProfile = null
        openingPeerChatBusy = false
        friendsList = emptyList()
        unreadChatCount = 0
        currentTab = AppTab.CHAT
        showProfile = false
        sessionError = ""
        scope.launch { AuthProfileClient.signOut(token) }
    }

    suspend fun ensureValidSession(forceRefresh: Boolean = false): UserSession? {
        return refreshMutex.withLock {
            val current = activeSession ?: return@withLock null
            val nowSec = System.currentTimeMillis() / 1000L
            val needsRefresh = forceRefresh ||
                (current.expiresAtEpochSec > 0L && nowSec > current.expiresAtEpochSec - 90L)
            if (!needsRefresh) return@withLock current
            if (current.refreshToken.isBlank()) return@withLock current
            when (val refreshed = AuthProfileClient.refreshSession(current.refreshToken)) {
                is AuthResult.Success -> {
                    sessionStore.saveSession(refreshed.data)
                    activeSession = refreshed.data
                    realtimeClient.updateSessionToken(refreshed.data)
                    refreshed.data
                }
                else -> current
            }
        }
    }

    fun toggleJoinedStall(stallId: String) {
        val sess = activeSession ?: return
        val prof = activeProfile ?: return
        val currentIds = prof.joinedStallIds
        val nextIds = if (stallId in currentIds) currentIds - stallId else currentIds + stallId
        val updated = prof.copy(joinedStallIds = nextIds)
        activeProfile = updated
        profilePrefsStore.saveIdentityCache(updated)
        scope.launch {
            val valid = ensureValidSession(false) ?: sess
            AuthProfileClient.saveProfile(valid, updated)
        }
    }

    val isReadyForApp = activeSession != null &&
        activeProfile?.passkeyConfigured == true &&
        activeProfile?.profileCompleted == true

    LaunchedEffect(isReadyForApp, activeSession?.userId) {
        val sess = activeSession
        if (isReadyForApp && sess != null) {
            realtimeClient.onRefreshSession = { force -> ensureValidSession(force) }
            realtimeClient.connect(sess)
            e2eeCoordinator.start(sess.userId)
            val cachedConvs = chatCache.loadConversations(sess.userId)
            unreadChatCount = cachedConvs.sumOf { conv ->
                if (conv.lastMessageSenderId != sess.userId) conv.unreadCount else 0
            }
            friendsList = cachedConvs.map { it.peer }.distinctBy { it.id }
        } else {
            e2eeCoordinator.stop()
            realtimeClient.onRefreshSession = null
            realtimeClient.disconnect()
        }
    }

    val latestReady by rememberUpdatedState(isReadyForApp)
    val latestSession by rememberUpdatedState(activeSession)
    val latestTab by rememberUpdatedState(currentTab)
    val latestShowProfile by rememberUpdatedState(showProfile)

    // Re-connect Realtime and trigger sync whenever the user returns to the app.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && latestReady) {
                scope.launch {
                    val valid = ensureValidSession(false) ?: latestSession ?: return@launch
                    realtimeClient.ensureConnected(valid)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Keep unread chat badge updated even while browsing Stalls / Discover / Profile.
    LaunchedEffect(isReadyForApp, activeSession?.userId) {
        val sess = activeSession ?: return@LaunchedEffect
        if (!isReadyForApp) return@LaunchedEffect
        realtimeClient.events.collect { event ->
            val chatTabActive = !latestShowProfile && latestTab == AppTab.CHAT
            if (!chatTabActive && event is ChatRealtimeEvent.MessageReceived && event.message.senderId != sess.userId) {
                unreadChatCount += 1
            }
        }
    }

    when {
        isCheckingSession -> SessionGateScreen("Loading your Chit Chai profile…")
        sessionError.isNotBlank() && activeSession != null -> SessionErrorScreen(
            message = sessionError,
            onRetry = { sessionRetry++ },
            onSignOut = { signOut() },
        )
        activeSession == null || activeProfile?.passkeyConfigured != true || activeProfile?.profileCompleted != true -> {
            OnboardingScreen(
                activeSession = activeSession,
                activeProfile = activeProfile,
                onSessionUpdated = { session, profile ->
                    sessionStore.saveSession(session)
                    activeSession = session
                    activeProfile = profile
                },
                onComplete = { session, profile -> completeAuthentication(session, profile) },
            )
        }
        else -> {
            val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val contentPadding = PaddingValues(
                top = statusInset + 16.dp,
                bottom = navigationInset + 104.dp,
            )
            val bgLiquidState = rememberLiquidState()
            val dockLiquidState = rememberLiquidState()
            val swipeThresholdPx = with(LocalDensity.current) { 64.dp.toPx() }
            val isInsideChatThread = !showProfile && currentTab == AppTab.CHAT && activeConversation != null
            val hideBottomNav = isInsideChatThread || inspectedPeerProfile != null

            fun openChatWithUser(peer: ChatUserSummary) {
                val sess = activeSession ?: return
                val cachedConv = chatCache.loadConversations(sess.userId)
                    .firstOrNull { it.peer.id == peer.id }
                if (cachedConv != null) {
                    inspectedPeerProfile = null
                    activeConversation = cachedConv.copy(unreadCount = 0)
                    showProfile = false
                    currentTab = AppTab.CHAT
                } else {
                    openingPeerChatBusy = true
                    scope.launch {
                        val valid = ensureValidSession(false) ?: sess
                        when (val res = DirectChatClient.getOrCreateConversation(valid, peer.id)) {
                            is ChatResult.Success -> {
                                inspectedPeerProfile = null
                                activeConversation = res.data.copy(unreadCount = 0)
                                showProfile = false
                                currentTab = AppTab.CHAT
                            }
                            else -> Unit
                        }
                        openingPeerChatBusy = false
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                // Sampling plane for the floating bottom Liquid Glass navigation bar.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (!hideBottomNav) Modifier.liquefiable(dockLiquidState) else Modifier)
                        .pointerInput(currentTab, showProfile, hideBottomNav) {
                            if (!showProfile && !hideBottomNav) {
                                var horizontalDistance = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { horizontalDistance = 0f },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        horizontalDistance += dragAmount
                                    },
                                    onDragEnd = {
                                        if (kotlin.math.abs(horizontalDistance) >= swipeThresholdPx) {
                                            val direction = if (horizontalDistance < 0f) 1 else -1
                                            val nextIndex = (currentTab.ordinal + direction)
                                                .coerceIn(0, AppTab.entries.lastIndex)
                                            currentTab = AppTab.entries[nextIndex]
                                        }
                                    },
                                    onDragCancel = { horizontalDistance = 0f },
                                )
                            }
                        },
                ) {
                    // Ambient sampling plane for Discover hero glass cards (Profile & Stalls own their surfaces).
                    if (!showProfile && currentTab == AppTab.DISCOVER) {
                        ChitAmbientBackdrop(
                            modifier = Modifier
                                .fillMaxSize()
                                .liquefiable(bgLiquidState),
                        )
                    }

                    Crossfade(targetState = showProfile to currentTab, label = "mainDestination") { destination ->
                        if (destination.first) {
                            ProfileScreen(
                                contentPadding = contentPadding,
                                session = activeSession!!,
                                profile = activeProfile!!,
                                liquidState = bgLiquidState,
                                friends = friendsList,
                                onOpenFriendProfile = { friend -> inspectedPeerProfile = friend },
                                onOpenFriendChat = { friend -> openChatWithUser(friend) },
                                onOpenDiscoverStalls = {
                                    showProfile = false
                                    currentTab = AppTab.STALLS
                                },
                                onProfileUpdated = { updated ->
                                    activeProfile = updated
                                    profilePrefsStore.saveIdentityCache(updated)
                                },
                                onSignOut = { signOut() },
                            )
                        } else {
                            when (destination.second) {
                                AppTab.CHAT -> ChatScreen(
                                    contentPadding = contentPadding,
                                    session = activeSession!!,
                                    profile = activeProfile!!,
                                    realtimeClient = realtimeClient,
                                    e2eeCoordinator = e2eeCoordinator,
                                    activeConversation = activeConversation,
                                    onSelectConversation = { activeConversation = it },
                                    onEnsureValidSession = { force -> ensureValidSession(force) },
                                    onUnreadTotalChanged = { unreadChatCount = it },
                                    onFriendsChanged = { friendsList = it },
                                    onOpenPeerProfile = { peer -> inspectedPeerProfile = peer },
                                    onOpenProfile = { showProfile = true },
                                )
                                AppTab.STALLS -> StallsScreen(
                                    contentPadding = contentPadding,
                                    profile = activeProfile,
                                    liquidState = bgLiquidState,
                                    joinedStallIds = activeProfile?.joinedStallIds?.toSet()
                                        ?: profilePrefsStore.loadJoinedStallIds(activeSession!!.userId).toSet(),
                                    onToggleJoinStall = { stallId -> toggleJoinedStall(stallId) },
                                    onOpenProfile = { showProfile = true },
                                )
                                AppTab.DISCOVER -> DiscoverScreen(
                                    contentPadding = contentPadding,
                                    liquidState = bgLiquidState,
                                    joinedStallIds = activeProfile?.joinedStallIds?.toSet()
                                        ?: profilePrefsStore.loadJoinedStallIds(activeSession!!.userId).toSet(),
                                    onToggleJoinStall = { stallId -> toggleJoinedStall(stallId) },
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = inspectedPeerProfile != null,
                    enter = slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220)),
                    exit = slideOutHorizontally(tween(240)) { it / 3 } + fadeOut(tween(180)),
                ) {
                    val peer = inspectedPeerProfile
                    val sess = activeSession
                    if (peer != null && sess != null) {
                        val hasExistingConv = friendsList.any { it.id == peer.id } ||
                            chatCache.loadConversations(sess.userId).any { it.peer.id == peer.id }
                        PeerProfileScreen(
                            session = sess,
                            initialUser = peer,
                            hasExistingConversation = hasExistingConv,
                            messageActionBusy = openingPeerChatBusy,
                            onMessageClick = { targetPeer -> openChatWithUser(targetPeer) },
                            onBack = { inspectedPeerProfile = null },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !hideBottomNav,
                    enter = slideInVertically(tween(240)) { it } + fadeIn(tween(220)),
                    exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 18.dp)
                        .padding(bottom = navigationInset + 12.dp),
                ) {
                    ChitChaiBottomBar(
                        currentTab = currentTab,
                        profileIsOpen = showProfile,
                        liquidState = dockLiquidState,
                        unreadChatCount = unreadChatCount,
                        profile = activeProfile,
                        onSelectTab = { tab ->
                            currentTab = tab
                            showProfile = false
                        },
                        onOpenProfile = { showProfile = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionGateScreen(message: String) {
    val liquidState = rememberLiquidState()
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        ChitAmbientBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(liquidState),
        )
        ChitGlassPanel(
            liquidState = liquidState,
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 24.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = ChitAccentText)
                Text(
                    text = message,
                    modifier = Modifier.padding(top = 16.dp),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun SessionErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
) {
    val liquidState = rememberLiquidState()
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        ChitAmbientBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(liquidState),
        )
        ChitGlassPanel(
            liquidState = liquidState,
            modifier = Modifier.padding(horizontal = 24.dp),
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(26.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Couldn't load your profile", style = MaterialTheme.typography.titleLarge)
                Text(
                    message,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                )
                TextButton(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) { Text("Try again") }
                TextButton(onClick = onSignOut) { Text("Use another account") }
            }
        }
    }
}
