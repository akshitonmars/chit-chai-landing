package com.chitchai.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.ChatResult
import com.chitchai.app.data.ChatUserSummary
import com.chitchai.app.data.DirectChatClient
import com.chitchai.app.data.JoinedStallItem
import com.chitchai.app.data.LocalChatCache
import com.chitchai.app.data.LocalProfilePreferencesStore
import com.chitchai.app.data.ProfileMediaManager
import com.chitchai.app.data.ProfileMediaSlot
import com.chitchai.app.data.ProfileVisibilityResolver
import com.chitchai.app.data.StallAudienceMatrix
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.data.rememberProfileSlotBitmap
import com.chitchai.app.ui.components.ChitChaiLogoMark
import com.chitchai.app.ui.components.ProfileHeroBannerAndAvatar
import com.chitchai.app.ui.components.ProfileInterestsInlineRow
import com.chitchai.app.ui.components.ProfileOpenFlatRow
import com.chitchai.app.ui.components.ProfileStatsRow
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitGlassCanvas
import com.chitchai.app.ui.theme.ChitGlassIconButton
import com.chitchai.app.ui.theme.ChitGlassMenuAction
import com.chitchai.app.ui.theme.ChitLiquidProfileActionPill
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.LocalChitPalette
import com.chitchai.app.ui.theme.chitFrostedGlass
import com.chitchai.app.ui.theme.chitLiquidGlass
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.launch

private enum class PublicProfileTab(val label: String) {
    OVERVIEW("Overview"),
    STALLS("Stalls"),
    FRIENDS("Friends"),
}

@Composable
fun ProfileScreen(
    contentPadding: PaddingValues,
    session: UserSession,
    profile: UserProfile,
    liquidState: LiquidState? = null,
    friends: List<ChatUserSummary> = emptyList(),
    onOpenFriendProfile: (ChatUserSummary) -> Unit = {},
    onOpenFriendChat: (ChatUserSummary) -> Unit = {},
    onOpenDiscoverStalls: () -> Unit = {},
    onProfileUpdated: (UserProfile) -> Unit,
    onSignOut: () -> Unit,
    onPreviewSplash: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { LocalProfilePreferencesStore(context) }
    val chatCache = remember(context) { LocalChatCache(context) }

    var hydratedProfile by remember(profile) { mutableStateOf(prefsStore.mergeLocalIdentityCache(profile)) }
    var resolvedFriends by remember(session.userId, friends) {
        val initial = if (friends.isNotEmpty()) {
            friends.distinctBy { it.id }
        } else {
            chatCache.loadConversations(session.userId).map { it.peer }.distinctBy { it.id }
        }
        mutableStateOf(initial)
    }

    var showingAnonymous by rememberSaveable(profile.id) { mutableStateOf(false) }
    var showSettingsPage by rememberSaveable(profile.id) { mutableStateOf(false) }
    var showMenuDropdown by remember { mutableStateOf(false) }
    var selectedPublicTab by rememberSaveable(profile.id) { mutableStateOf(PublicProfileTab.OVERVIEW) }
    var editingProfileModal by rememberSaveable { mutableStateOf(false) }
    var editingAnonModal by rememberSaveable { mutableStateOf(false) }
    var mediaSheetSlot by remember { mutableStateOf<ProfileMediaSlot?>(null) }
    var uploadingSlot by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    // Refresh live 1-on-1 Friends list whenever Profile opens
    LaunchedEffect(session.userId, session.accessToken) {
        when (val res = DirectChatClient.listConversations(session)) {
            is ChatResult.Success -> {
                chatCache.saveConversations(session.userId, res.data)
                resolvedFriends = res.data.map { it.peer }.distinctBy { it.id }
            }
            else -> Unit
        }
    }

    fun applyProfileMutation(transform: (UserProfile) -> UserProfile) {
        val next = transform(hydratedProfile)
        hydratedProfile = next
        prefsStore.saveIdentityCache(next)
        onProfileUpdated(next)
        scope.launch {
            when (val res = AuthProfileClient.saveProfile(session, next)) {
                is AuthResult.Success -> {
                    val synced = prefsStore.mergeLocalIdentityCache(res.data)
                    hydratedProfile = synced
                    prefsStore.saveIdentityCache(synced)
                    onProfileUpdated(synced)
                }
                else -> Unit
            }
        }
    }

    var pendingPickSlot by remember { mutableStateOf<ProfileMediaSlot?>(null) }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val slot = pendingPickSlot
        pendingPickSlot = null
        if (uri != null && slot != null) {
            uploadingSlot = true
            scope.launch {
                val processed = ProfileMediaManager.importMediaFromUri(context, session.userId, slot, uri)
                if (processed != null) {
                    val storageUrl = AuthProfileClient.uploadProfileMediaBytes(
                        session = session,
                        objectPath = "${session.userId}/${slot.remoteName}",
                        jpegBytes = processed.uploadJpegBytes,
                    )
                    val remoteOrFallback = storageUrl ?: processed.compactDataUrl
                    applyProfileMutation { curr ->
                        when (slot) {
                            ProfileMediaSlot.PUBLIC_AVATAR -> curr.copy(avatarUrl = remoteOrFallback)
                            ProfileMediaSlot.PUBLIC_BANNER -> curr.copy(bannerUrl = remoteOrFallback)
                            ProfileMediaSlot.ANON_AVATAR -> curr.copy(anonAvatarUrl = remoteOrFallback)
                            ProfileMediaSlot.ANON_BANNER -> curr.copy(anonBannerUrl = remoteOrFallback)
                        }
                    }
                }
                uploadingSlot = false
                mediaSheetSlot = null
            }
        }
    }

    AnimatedContent(
        targetState = showSettingsPage,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(220))) togetherWith
                    fadeOut(tween(180))
            } else {
                fadeIn(tween(220)) togetherWith
                    (slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(180)))
            }
        },
        label = "profileSettingsTransition",
    ) { inSettings ->
        if (inSettings) {
            ProfileSettingsView(
                contentPadding = contentPadding,
                session = session,
                profile = hydratedProfile,
                onUpdateProfileSetting = { transform -> applyProfileMutation(transform) },
                onEditAnonUsername = { editingAnonModal = true },
                onProfileUpdated = { updated ->
                    hydratedProfile = updated
                    prefsStore.saveIdentityCache(updated)
                    onProfileUpdated(updated)
                },
                onRequestSignOut = { showSignOutDialog = true },
                onBack = { showSettingsPage = false },
                onPreviewSplash = onPreviewSplash,
            )
        } else {
            val profileLiquidState = rememberLiquidState()
            val statusTopPadding = (contentPadding.calculateTopPadding() - 8.dp).coerceAtLeast(10.dp)
            val bannerTotalHeight = statusTopPadding + 168.dp

            val publicAvatarBitmap = rememberProfileSlotBitmap(
                userId = session.userId,
                slot = ProfileMediaSlot.PUBLIC_AVATAR,
                remoteUrl = hydratedProfile.avatarUrl,
            )
            val publicBannerBitmap = rememberProfileSlotBitmap(
                userId = session.userId,
                slot = ProfileMediaSlot.PUBLIC_BANNER,
                remoteUrl = hydratedProfile.bannerUrl,
            )

            val joinedStalls = remember(hydratedProfile.joinedStallIds) {
                ProfileVisibilityResolver.resolveJoinedStalls(
                    hydratedProfile.joinedStallIds.ifEmpty {
                        prefsStore.loadJoinedStallIds(session.userId)
                    },
                )
            }
            val matrix = remember(hydratedProfile) {
                ProfileVisibilityResolver.audienceMatrix(hydratedProfile)
            }

            BackHandler(enabled = showMenuDropdown || showingAnonymous) {
                if (showMenuDropdown) {
                    showMenuDropdown = false
                } else if (showingAnonymous) {
                    showingAnonymous = false
                }
            }

            val palette = LocalChitPalette.current
            val canvasColor by animateColorAsState(
                targetValue = if (showingAnonymous) {
                    if (palette.isDark) Color(0xFF090908) else Color(0xFFF4F1E8)
                } else {
                    ChitGlassCanvas
                },
                animationSpec = tween(260),
                label = "profileSurfaceTone",
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(canvasColor),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .liquefiable(profileLiquidState),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(canvasColor)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = contentPadding.calculateBottomPadding() + 20.dp),
                    ) {
                        AnimatedContent(
                            targetState = showingAnonymous,
                            transitionSpec = {
                                val slideDir = if (targetState) 1 else -1
                                (slideInHorizontally(tween(240)) { it / 6 * slideDir } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200)) { -it / 6 * slideDir } + fadeOut(tween(170)))
                            },
                            label = "publicVsAnonProfile",
                        ) { isAnon ->
                            val bannerBitmap = if (isAnon) null else publicBannerBitmap
                            val avatarBitmap = if (isAnon) null else publicAvatarBitmap
                            val avatarColorHex = if (isAnon) "#0D0D0D" else hydratedProfile.avatarColor

                            val activeDisplayName = if (isAnon) {
                                hydratedProfile.anonAlias.trim().ifBlank {
                                    ProfileVisibilityResolver.generateDefaultAnonAlias(hydratedProfile.id)
                                }
                            } else {
                                hydratedProfile.fullName.trim().ifBlank {
                                    if (hydratedProfile.username.isNotBlank()) "@${hydratedProfile.username}" else "Chit Chai Member"
                                }
                            }
                            val activeHandle = if (isAnon) {
                                ProfileVisibilityResolver.sanitizedAnonHandle(activeDisplayName, hydratedProfile.id)
                            } else {
                                if (hydratedProfile.username.isNotBlank()) "@${hydratedProfile.username}" else ""
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                // 1) Full-bleed Reddit-style Banner + Overlapping Avatar Header
                                ProfileHeroBannerAndAvatar(
                                    bannerHeight = bannerTotalHeight,
                                    surfaceColor = canvasColor,
                                    bannerBitmap = bannerBitmap,
                                    avatarBitmap = avatarBitmap,
                                    avatarColorHex = avatarColorHex,
                                    displayName = activeDisplayName,
                                    isAnonymousMode = isAnon,
                                    allowMediaEdit = !isAnon,
                                    onBannerClick = if (!isAnon) {
                                        { mediaSheetSlot = ProfileMediaSlot.PUBLIC_BANNER }
                                    } else null,
                                    onAvatarClick = if (!isAnon) {
                                        { mediaSheetSlot = ProfileMediaSlot.PUBLIC_AVATAR }
                                    } else null,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .chitFrostedGlass(
                                                shape = CircleShape,
                                                highlighted = true,
                                                elevation = 4.dp,
                                            )
                                            .clip(CircleShape)
                                            .clickable {
                                                if (isAnon) editingAnonModal = true else editingProfileModal = true
                                            }
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = null,
                                                tint = ChitTextPrimary,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = if (isAnon) "Edit username" else "Edit profile",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = ChitTextPrimary,
                                            )
                                        }
                                    }

                                    ChitGlassIconButton(
                                        onClick = { showSettingsPage = true },
                                        liquidState = null,
                                        size = 38.dp,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "Settings & Security",
                                            tint = ChitTextPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                // 2) Clean Open Identity Block (Zero boxes or cards!)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = activeDisplayName,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontSize = 26.sp,
                                                lineHeight = 31.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.5).sp,
                                            ),
                                            color = ChitTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (!isAnon) {
                                            Icon(
                                                imageVector = Icons.Rounded.Verified,
                                                contentDescription = "Verified member",
                                                tint = ChitSuccess,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (hydratedProfile.anonymousEnabled) palette.scrimDark else palette.borderSubtle,
                                                    )
                                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    text = if (hydratedProfile.anonymousEnabled) "Active" else "Off",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp,
                                                    ),
                                                    color = if (hydratedProfile.anonymousEnabled) ChitAccent else ChitTextSecondary,
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (activeHandle.isNotBlank()) {
                                            Text(
                                                text = activeHandle,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = ChitAccentText,
                                            )
                                        }
                                        if (!isAnon && hydratedProfile.city.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationCity,
                                                    contentDescription = null,
                                                    tint = ChitTextSecondary,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = hydratedProfile.city,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = ChitTextSecondary,
                                                )
                                            }
                                        } else if (isAnon) {
                                            Text(
                                                text = "Location hidden in Stalls",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ChitTextSecondary,
                                            )
                                        }
                                    }

                                    // Audience / visibility status strip
                                    val statusText = when {
                                        !hydratedProfile.anonymousEnabled ->
                                            "Public everywhere · 1-on-1 Chats & Stalls"
                                        isAnon && hydratedProfile.revealPublicToFriendsInStalls ->
                                            "1-on-1 Friends see Public · Strangers in Stalls see Anon"
                                        isAnon ->
                                            "Stealth in Stalls · Even 1-on-1 Friends see Anon"
                                        hydratedProfile.revealPublicToFriendsInStalls ->
                                            "Visible in 1-on-1s & to Friends in Stalls"
                                        else ->
                                            "Visible in 1-on-1 Chats only · Stealth in Stalls"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .chitFrostedGlass(
                                                shape = CircleShape,
                                                highlighted = isAnon && hydratedProfile.anonymousEnabled,
                                                elevation = 2.dp,
                                            )
                                            .clip(CircleShape)
                                            .clickable { showingAnonymous = !isAnon }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (hydratedProfile.anonymousEnabled) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Public
                                                },
                                                contentDescription = null,
                                                tint = ChitAccentText,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = statusText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = ChitTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    if (!isAnon) {
                                        // 3) Stats strip: Friends Count + Joined Stalls Count
                                        Spacer(modifier = Modifier.height(2.dp))
                                        ProfileStatsRow(
                                            friendsCount = resolvedFriends.size,
                                            joinedStallsCount = joinedStalls.size,
                                            onFriendsClick = { selectedPublicTab = PublicProfileTab.FRIENDS },
                                            onStallsClick = { selectedPublicTab = PublicProfileTab.STALLS },
                                        )

                                        // Bio & Interests open on canvas
                                        val bioText = hydratedProfile.bio.trim()
                                        Text(
                                            text = bioText.ifEmpty { "Add a short bio so friends know what you're into." },
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = 14.5.sp,
                                                lineHeight = 21.sp,
                                            ),
                                            color = if (bioText.isEmpty()) ChitTextSecondary else ChitTextPrimary,
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .clickable(enabled = bioText.isEmpty()) { editingProfileModal = true },
                                        )

                                        if (hydratedProfile.interests.isNotEmpty()) {
                                            ProfileInterestsInlineRow(hydratedProfile.interests)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // 4) Body: Public Editorial Tabs | Clean Anonymous Preview
                                if (!isAnon) {
                                    PublicProfileTabSection(
                                        selectedTab = selectedPublicTab,
                                        onSelectTab = { selectedPublicTab = it },
                                        profile = hydratedProfile,
                                        matrix = matrix,
                                        joinedStalls = joinedStalls,
                                        friends = resolvedFriends,
                                        onOpenAnonConfig = { showSettingsPage = true },
                                        onToggleLeaveStall = { stallId ->
                                            val updated = hydratedProfile.joinedStallIds.filterNot { it == stallId }
                                            applyProfileMutation { it.copy(joinedStallIds = updated) }
                                        },
                                        onOpenDiscoverStalls = onOpenDiscoverStalls,
                                        onOpenFriendProfile = onOpenFriendProfile,
                                        onOpenFriendChat = onOpenFriendChat,
                                    )
                                } else {
                                    AnonymousPreviewOnlySection(
                                        anonymousEnabled = hydratedProfile.anonymousEnabled,
                                        anonHandle = activeHandle,
                                        onEditUsername = { editingAnonModal = true },
                                        onOpenSettings = { showSettingsPage = true },
                                    )
                                }
                            }
                        }
                    }
                }

                // Dismiss backdrop when dropdown menu is open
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

                // Floating Top Navigation Header matching Chats & Stalls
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
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .chitLiquidGlass(
                                liquidState = profileLiquidState,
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
                        ChitChaiLogoMark(size = 28.dp)
                        Text(
                            text = "Profile",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ChitTextPrimary,
                        )
                    }

                    val profileMenuActions = buildList {
                        add(
                            ChitGlassMenuAction(
                                label = "Settings & Security",
                                icon = Icons.Rounded.Tune,
                                onClick = {
                                    showMenuDropdown = false
                                    showSettingsPage = true
                                },
                            ),
                        )
                        add(
                            ChitGlassMenuAction(
                                label = if (showingAnonymous) "Edit anonymous username" else "Edit profile details",
                                icon = Icons.Rounded.Edit,
                                onClick = {
                                    showMenuDropdown = false
                                    if (showingAnonymous) editingAnonModal = true else editingProfileModal = true
                                },
                            ),
                        )
                        if (!showingAnonymous) {
                            add(
                                ChitGlassMenuAction(
                                    label = "Update photo & banner",
                                    icon = Icons.Rounded.AddAPhoto,
                                    onClick = {
                                        showMenuDropdown = false
                                        mediaSheetSlot = ProfileMediaSlot.PUBLIC_AVATAR
                                    },
                                ),
                            )
                        }
                        add(
                            ChitGlassMenuAction(
                                label = if (showingAnonymous) "View Public profile" else "View Anonymous profile",
                                icon = if (showingAnonymous) Icons.Rounded.Public else Icons.Rounded.VisibilityOff,
                                onClick = {
                                    showMenuDropdown = false
                                    showingAnonymous = !showingAnonymous
                                },
                            ),
                        )
                        add(
                            ChitGlassMenuAction(
                                label = "Sign out",
                                icon = Icons.AutoMirrored.Rounded.Logout,
                                destructive = true,
                                onClick = {
                                    showMenuDropdown = false
                                    showSignOutDialog = true
                                },
                            ),
                        )
                    }

                    ChitLiquidProfileActionPill(
                        liquidState = profileLiquidState,
                        expanded = showMenuDropdown,
                        showAnonymousProfile = showingAnonymous,
                        anonymousActive = hydratedProfile.anonymousEnabled,
                        menuContentDescription = "Profile options menu",
                        actions = profileMenuActions,
                        onSelectMode = { anonSelected ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showingAnonymous = anonSelected
                        },
                        onToggleMenu = { showMenuDropdown = !showMenuDropdown },
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
            }
        }
    }

    // Photo / Banner Media Picker Sheet
    mediaSheetSlot?.let { slot ->
        val hasImage = when (slot) {
            ProfileMediaSlot.PUBLIC_AVATAR -> hydratedProfile.avatarUrl.isNotBlank() ||
                ProfileMediaManager.slotFile(context, session.userId, slot).exists()
            ProfileMediaSlot.PUBLIC_BANNER -> hydratedProfile.bannerUrl.isNotBlank() ||
                ProfileMediaManager.slotFile(context, session.userId, slot).exists()
            ProfileMediaSlot.ANON_AVATAR -> hydratedProfile.anonAvatarUrl.isNotBlank() ||
                ProfileMediaManager.slotFile(context, session.userId, slot).exists()
            ProfileMediaSlot.ANON_BANNER -> hydratedProfile.anonBannerUrl.isNotBlank() ||
                ProfileMediaManager.slotFile(context, session.userId, slot).exists()
        }
        val swatchColor = if (slot == ProfileMediaSlot.ANON_AVATAR) {
            hydratedProfile.anonAvatarColor
        } else {
            hydratedProfile.avatarColor
        }

        ProfileMediaPickerSheet(
            slot = slot,
            hasExistingImage = hasImage,
            selectedColorHex = swatchColor,
            isUploading = uploadingSlot,
            onDismiss = { if (!uploadingSlot) mediaSheetSlot = null },
            onChooseFromGallery = {
                pendingPickSlot = slot
                imagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onRemoveMedia = {
                ProfileMediaManager.removeSlotMedia(context, session.userId, slot)
                scope.launch {
                    AuthProfileClient.removeProfileMediaObject(session, "${session.userId}/${slot.remoteName}")
                }
                applyProfileMutation { curr ->
                    when (slot) {
                        ProfileMediaSlot.PUBLIC_AVATAR -> curr.copy(avatarUrl = "")
                        ProfileMediaSlot.PUBLIC_BANNER -> curr.copy(bannerUrl = "")
                        ProfileMediaSlot.ANON_AVATAR -> curr.copy(anonAvatarUrl = "")
                        ProfileMediaSlot.ANON_BANNER -> curr.copy(anonBannerUrl = "")
                    }
                }
                mediaSheetSlot = null
            },
            onSelectSwatchColor = { hex ->
                applyProfileMutation { curr ->
                    if (slot == ProfileMediaSlot.ANON_AVATAR) {
                        curr.copy(anonAvatarColor = hex)
                    } else {
                        curr.copy(avatarColor = hex)
                    }
                }
            },
        )
    }

    // Edit Public or Anonymous Profile Modal
    if (editingProfileModal || editingAnonModal) {
        ProfileEditModalSheet(
            editingAnonymous = editingAnonModal,
            session = session,
            initialProfile = hydratedProfile,
            onDismiss = {
                editingProfileModal = false
                editingAnonModal = false
            },
            onSaved = { saved ->
                hydratedProfile = prefsStore.mergeLocalIdentityCache(saved)
                prefsStore.saveIdentityCache(hydratedProfile)
                onProfileUpdated(hydratedProfile)
                editingProfileModal = false
                editingAnonModal = false
            },
        )
    }

    if (showSignOutDialog) {
        ConfirmSignOutDialog(
            username = hydratedProfile.username,
            onDismiss = { showSignOutDialog = false },
            onConfirmSignOut = {
                showSignOutDialog = false
                onSignOut()
            },
        )
    }
}

@Composable
private fun PublicProfileTabSection(
    selectedTab: PublicProfileTab,
    onSelectTab: (PublicProfileTab) -> Unit,
    profile: UserProfile,
    matrix: StallAudienceMatrix,
    joinedStalls: List<JoinedStallItem>,
    friends: List<ChatUserSummary>,
    onOpenAnonConfig: () -> Unit,
    onToggleLeaveStall: (String) -> Unit,
    onOpenDiscoverStalls: () -> Unit,
    onOpenFriendProfile: (ChatUserSummary) -> Unit,
    onOpenFriendChat: (ChatUserSummary) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Editorial Underline Tab Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            PublicProfileTab.entries.forEach { tab ->
                val active = tab == selectedTab
                val title = when (tab) {
                    PublicProfileTab.OVERVIEW -> "Overview"
                    PublicProfileTab.STALLS -> "Stalls (${joinedStalls.size})"
                    PublicProfileTab.FRIENDS -> "Friends (${friends.size})"
                }
                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelectTab(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 14.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (active) ChitTextPrimary else ChitTextSecondary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(if (active) 32.dp else 0.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(ChitAccent),
                    )
                }
            }
        }
        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

        when (selectedTab) {
            PublicProfileTab.OVERVIEW -> {
                ProfileOpenFlatRow(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = "1-on-1 Direct Chats",
                    subtitle = "Always shows ${matrix.directChatsLabel}",
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                ProfileOpenFlatRow(
                    icon = Icons.Rounded.Group,
                    title = "1-on-1 Friends in Stalls",
                    subtitle = "See ${matrix.friendsInStallsLabel}",
                    onClick = onOpenAnonConfig,
                    showChevron = true,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                ProfileOpenFlatRow(
                    icon = if (profile.anonymousEnabled) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                    title = "Everyone Else in Stalls & Sub-Stalls",
                    subtitle = "See ${matrix.strangersInStallsLabel}",
                    onClick = onOpenAnonConfig,
                    showChevron = true,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                ProfileOpenFlatRow(
                    icon = Icons.Rounded.LocationCity,
                    title = "Broad Zone Discovery",
                    subtitle = if (profile.city.isNotBlank()) "${profile.city} · Exact spot never shared" else "Set your city for nearby Stalls",
                )
                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
            }

            PublicProfileTab.STALLS -> {
                if (joinedStalls.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "No Joined Stalls yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChitTextPrimary,
                        )
                        Text(
                            text = "Join topic-based Social Stalls & Sub-Stalls from Stalls or Discover.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChitTextSecondary,
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .chitFrostedGlass(shape = CircleShape, accentFill = true, elevation = 4.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenDiscoverStalls)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Text("Explore Stalls", style = MaterialTheme.typography.labelLarge, color = ChitTextPrimary)
                        }
                    }
                } else {
                    joinedStalls.forEachIndexed { index, stall ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ChitAccent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (stall.isBranch) Icons.Rounded.AccountTree else Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = ChitAccentText,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stall.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChitTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${stall.categoryOrPath} · ${stall.activeNowLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                                Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(0.9.dp, ChitBorderSubtle, CircleShape)
                                    .background(LocalChitPalette.current.pillNeutralFill)
                                    .clickable { onToggleLeaveStall(stall.id) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "Joined",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChitTextSecondary,
                                )
                            }
                        }
                        if (index < joinedStalls.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                        }
                    }
                    HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
                }
            }

            PublicProfileTab.FRIENDS -> {
                if (friends.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "No 1-on-1 friends yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChitTextPrimary,
                        )
                        Text(
                            text = "Everyone you start a 1-on-1 chat with automatically counts as a friend. Friend requests arrive soon.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChitTextSecondary,
                        )
                    }
                } else {
                    friends.forEachIndexed { index, friend ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenFriendProfile(friend) }
                                .padding(horizontal = 20.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            UserAvatarBadge(user = friend, sizeDp = 42)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = friend.displayTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChitTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        if (friend.handleLabel.isNotBlank()) append(friend.handleLabel)
                                        if (friend.city.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(friend.city)
                                        }
                                    }.ifBlank { "1-on-1 Friend" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .chitFrostedGlass(shape = CircleShape, accentFill = true, elevation = 2.dp)
                                    .clip(CircleShape)
                                    .clickable { onOpenFriendChat(friend) }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "Chat",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChitTextPrimary,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "View profile",
                                tint = ChitTextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (index < friends.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                        }
                    }
                    HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
                    Text(
                        text = "Tap any friend to view their full profile, or tap Chat to message.",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitTextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnonymousPreviewOnlySection(
    anonymousEnabled: Boolean,
    anonHandle: String,
    onEditUsername: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
        ProfileOpenFlatRow(
            icon = Icons.Rounded.AlternateEmail,
            title = "Username only",
            subtitle = "In Anonymous mode you can change only your username ($anonHandle). Photos, colors, and banners stay fixed.",
            onClick = onEditUsername,
            showChevron = true,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
        ProfileOpenFlatRow(
            icon = Icons.Rounded.Tune,
            title = if (anonymousEnabled) "Anonymous settings & Stall visibility" else "Turn on & configure in Settings",
            subtitle = "Toggle Anonymous mode and choose whether 1-on-1 friends see your Public or Anonymous profile in Stalls.",
            onClick = onOpenSettings,
            showChevron = true,
        )
        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
    }
}
