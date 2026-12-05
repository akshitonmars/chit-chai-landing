package com.chitchai.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.chitchai.app.ui.components.ChitChaiTopBar
import com.chitchai.app.ui.components.openChitChaiWebsite
import com.chitchai.app.ui.components.shareChitChai
import com.chitchai.app.ui.screens.AccessScreen
import com.chitchai.app.ui.screens.ConceptScreen
import com.chitchai.app.ui.screens.DiscoverScreen
import com.chitchai.app.ui.screens.HomeScreen
import com.chitchai.app.ui.screens.OnboardingScreen
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitChaiTheme
import com.chitchai.app.ui.theme.ChitSurface
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary

private enum class AppTab(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Stalls", Icons.Rounded.Home),
    CONCEPT("Concept", Icons.Rounded.AccountTree),
    DISCOVER("Discover", Icons.Rounded.Explore),
    ACCESS("Access", Icons.Rounded.AutoAwesome),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            ChitChaiTheme {
                ChitChaiApp()
            }
        }
    }
}

@Composable
private fun ChitChaiApp() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showOnboarding by rememberSaveable { mutableStateOf(true) }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }

    Crossfade(targetState = showOnboarding, label = "onboardingGate") { inOnboarding ->
        if (inOnboarding) {
            OnboardingScreen(
                onFinishOnboarding = { showOnboarding = false },
                onOpenEmailWaitlist = {
                    currentTab = AppTab.ACCESS
                    showOnboarding = false
                },
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = ChitBackground,
                contentColor = ChitTextPrimary,
                topBar = {
                    ChitChaiTopBar(
                        onOpenOnboarding = { showOnboarding = true },
                        onOpenWeb = { openChitChaiWebsite(context) },
                        onShareApp = { shareChitChai(context) },
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = ChitSurface,
                        contentColor = ChitTextPrimary,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentTab = tab
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ChitAccentText,
                                    selectedTextColor = ChitAccentText,
                                    indicatorColor = ChitAccentMuted,
                                    unselectedIconColor = ChitTextSecondary,
                                    unselectedTextColor = ChitTextSecondary,
                                ),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Crossfade(targetState = currentTab, label = "tabCrossfade") { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            contentPadding = innerPadding,
                            onNavigateToConcept = { currentTab = AppTab.CONCEPT },
                            onNavigateToEarlyAccess = { currentTab = AppTab.ACCESS },
                        )
                        AppTab.CONCEPT -> ConceptScreen(contentPadding = innerPadding)
                        AppTab.DISCOVER -> DiscoverScreen(contentPadding = innerPadding)
                        AppTab.ACCESS -> AccessScreen(contentPadding = innerPadding)
                    }
                }
            }
        }
    }
}
