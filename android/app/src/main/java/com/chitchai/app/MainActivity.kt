package com.chitchai.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.AuthSessionStore
import com.chitchai.app.data.UserProfile
import com.chitchai.app.ui.components.ChitChaiTopBar
import com.chitchai.app.ui.components.openChitChaiWebsite
import com.chitchai.app.ui.components.shareChitChai
import com.chitchai.app.ui.screens.AccessScreen
import com.chitchai.app.ui.screens.ConceptScreen
import com.chitchai.app.ui.screens.DiscoverScreen
import com.chitchai.app.ui.screens.HomeScreen
import com.chitchai.app.ui.screens.OnboardingScreen
import com.chitchai.app.ui.screens.ProfileScreen
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitChaiTheme
import com.chitchai.app.ui.theme.ChitGlassEdge
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.chitGlassChrome
import com.chitchai.app.ui.theme.chitGlassSource
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch

private enum class AppTab(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Stalls", Icons.Rounded.Home),
    CONCEPT("Concept", Icons.Rounded.AccountTree),
    DISCOVER("Discover", Icons.Rounded.Explore),
    ACCESS("Access", Icons.Rounded.AutoAwesome),
    PROFILE("Profile", Icons.Rounded.Person),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            ChitChaiTheme { ChitChaiApp() }
        }
    }
}

@Composable
private fun ChitChaiApp() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sessionStore = remember(context) { AuthSessionStore(context) }

    var activeSession by remember { mutableStateOf(sessionStore.loadSession()) }
    var activeProfile by remember { mutableStateOf<UserProfile?>(null) }
    var showOnboarding by rememberSaveable { mutableStateOf(activeSession == null) }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }

    LaunchedEffect(activeSession?.userId) {
        val current = activeSession ?: return@LaunchedEffect
        val nowSec = System.currentTimeMillis() / 1000L
        val validSession = if (current.expiresAtEpochSec > 0L && nowSec > current.expiresAtEpochSec - 60L) {
            when (val refreshed = AuthProfileClient.refreshSession(current.refreshToken)) {
                is AuthResult.Success -> {
                    sessionStore.saveSession(refreshed.data)
                    activeSession = refreshed.data
                    refreshed.data
                }
                else -> current
            }
        } else current

        when (val res = AuthProfileClient.fetchProfile(validSession)) {
            is AuthResult.Success -> {
                activeProfile = res.data
                if (!res.data.profileCompleted) showOnboarding = true
            }
            else -> Unit
        }
    }

    Crossfade(targetState = showOnboarding, label = "onboardingGate") { inOnboarding ->
        if (inOnboarding) {
            OnboardingScreen(
                activeSession = activeSession,
                activeProfile = activeProfile,
                onAuthCompleted = { session, profile ->
                    sessionStore.saveSession(session)
                    activeSession = session
                    activeProfile = profile
                },
                onFinishOnboarding = { showOnboarding = false },
                onOpenEmailWaitlist = {
                    currentTab = AppTab.ACCESS
                    showOnboarding = false
                },
            )
        } else {
            val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val screenPadding = PaddingValues(
                top = statusInset + 72.dp,
                bottom = navigationInset + 104.dp,
            )
            val backdrop = rememberLayerBackdrop()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ChitBackground),
            ) {
                // Capture the scrolling screen once; the glass bars are
                // siblings above this layer, never children of the capture.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .chitGlassSource(backdrop),
                ) {
                    Crossfade(targetState = currentTab, label = "tabCrossfade") { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                contentPadding = screenPadding,
                                onNavigateToConcept = { currentTab = AppTab.CONCEPT },
                                onNavigateToEarlyAccess = { currentTab = AppTab.ACCESS },
                            )
                            AppTab.CONCEPT -> ConceptScreen(contentPadding = screenPadding)
                            AppTab.DISCOVER -> DiscoverScreen(contentPadding = screenPadding)
                            AppTab.ACCESS -> AccessScreen(contentPadding = screenPadding)
                            AppTab.PROFILE -> ProfileScreen(
                                contentPadding = screenPadding,
                                session = activeSession,
                                profile = activeProfile,
                                onStartAuthOnboarding = { showOnboarding = true },
                                onProfileUpdated = { updated -> activeProfile = updated },
                                onSignOut = {
                                    val token = activeSession?.accessToken.orEmpty()
                                    sessionStore.clearSession()
                                    activeSession = null
                                    activeProfile = null
                                    showOnboarding = true
                                    scope.launch { AuthProfileClient.signOut(token) }
                                },
                            )
                        }
                    }
                }

                ChitChaiTopBar(
                    signedInHandle = activeProfile?.username?.takeIf { it.isNotBlank() },
                    onOpenOnboarding = { showOnboarding = true },
                    onOpenProfile = { currentTab = AppTab.PROFILE },
                    onOpenWeb = { openChitChaiWebsite(context) },
                    onShareApp = { shareChitChai(context) },
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                ChitChaiBottomBar(
                    currentTab = currentTab,
                    backdrop = backdrop,
                    onSelectTab = { tab ->
                        if (tab != currentTab) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentTab = tab
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp)
                        .padding(bottom = navigationInset + 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ChitChaiBottomBar(
    currentTab: AppTab,
    backdrop: Backdrop?,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .chitGlassChrome(backdrop, shape, ChitGlassEdge.Top),
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.035f else 1f,
                    label = "navItemScale",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onSelectTab(tab) }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .padding(vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) ChitAccentMuted else Color.Transparent)
                            .padding(horizontal = 13.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) ChitAccentText else ChitTextSecondary,
                            modifier = Modifier.width(21.dp).height(21.dp),
                        )
                    }
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp,
                        ),
                        color = if (selected) ChitAccentText else ChitTextSecondary,
                    )
                }
            }
        }
    }
}
