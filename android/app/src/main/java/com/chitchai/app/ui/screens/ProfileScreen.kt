package com.chitchai.app.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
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
    onOpenFriendChat: (ChatUserSummary) -> Unit = {},
    onOpenDiscoverStalls: () -> Unit = {},
    onProfileUpdated: (UserProfile) -> Unit,
    onSignOut: () -> Unit,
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
                onProfileUpdated = { updated ->
                    hydratedProfile = updated
                    prefsStore.saveIdentityCache(updated)
                    onProfileUpdated(updated)
                },
                onRequestSignOut = { showSignOutDialog = true },
                onBack = { showSettingsPage = false },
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
            val anonAvatarBitmap = rememberProfileSlotBitmap(
                userId = session.userId,
                slot = ProfileMediaSlot.ANON_AVATAR,
                remoteUrl = hydratedProfile.anonAvatarUrl,
            )
            val anonBannerBitmap = rememberProfileSlotBitmap(
                userId = session.userId,
                slot = ProfileMediaSlot.ANON_BANNER,
                remoteUrl = hydratedProfile.anonBannerUrl,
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

            val canvasColor by animateColorAsState(
                targetValue = if (showingAnonymous) Color(0xFFF4F1E8) else ChitGlassCanvas,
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
                            val bannerSlot = if (isAnon) ProfileMediaSlot.ANON_BANNER else ProfileMediaSlot.PUBLIC_BANNER
                            val avatarSlot = if (isAnon) ProfileMediaSlot.ANON_AVATAR else ProfileMediaSlot.PUBLIC_AVATAR
                            val bannerBitmap = if (isAnon) anonBannerBitmap else publicBannerBitmap
                            val avatarBitmap = if (isAnon) anonAvatarBitmap else publicAvatarBitmap
                            val avatarColorHex = if (isAnon) hydratedProfile.anonAvatarColor else hydratedProfile.avatarColor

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
                                RedditHeroBannerAndAvatar(
                                    bannerHeight = bannerTotalHeight,
                                    surfaceColor = canvasColor,
                                    bannerBitmap = bannerBitmap,
                                    avatarBitmap = avatarBitmap,
                                    avatarColorHex = avatarColorHex,
                                    displayName = activeDisplayName,
                                    isAnonymousMode = isAnon,
                                    onEditBannerClick = { mediaSheetSlot = bannerSlot },
                                    onEditAvatarClick = { mediaSheetSlot = avatarSlot },
                                    onEditProfileClick = {
                                        if (isAnon) editingAnonModal = true else editingProfileModal = true
                                    },
                                    onOpenSettingsClick = { showSettingsPage = true },
                                )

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
                                                        if (hydratedProfile.anonymousEnabled) Color(0xFF141311) else Color(0x220D0D0D),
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
                                    } else {
                                        val anonBio = hydratedProfile.anonBio.trim()
                                        Text(
                                            text = anonBio.ifEmpty { "Tap Edit alias to add a brief anonymous intro for Stalls." },
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = 14.5.sp,
                                                lineHeight = 21.sp,
                                            ),
                                            color = if (anonBio.isEmpty()) ChitTextSecondary else ChitTextPrimary,
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .clickable { editingAnonModal = true },
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // 4) Body: Clean Open Editorial Flows (No stacked cards!)
                                if (!isAnon) {
                                    PublicProfileTabSection(
                                        selectedTab = selectedPublicTab,
                                        onSelectTab = { selectedPublicTab = it },
                                        profile = hydratedProfile,
                                        matrix = matrix,
                                        joinedStalls = joinedStalls,
                                        friends = resolvedFriends,
                                        onOpenAnonConfig = { showingAnonymous = true },
                                        onToggleLeaveStall = { stallId ->
                                            val updated = hydratedProfile.joinedStallIds.filterNot { it == stallId }
                                            applyProfileMutation { it.copy(joinedStallIds = updated) }
                                        },
                                        onOpenDiscoverStalls = onOpenDiscoverStalls,
                                        onOpenFriendChat = onOpenFriendChat,
                                    )
                                } else {
                                    AnonymousStudioSection(
                                        profile = hydratedProfile,
                                        matrix = matrix,
                                        onToggleAnonymous = { enabled ->
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            applyProfileMutation { curr ->
                                                val ensuredAlias = curr.anonAlias.ifBlank {
                                                    ProfileVisibilityResolver.generateDefaultAnonAlias(curr.id)
                                                }
                                                curr.copy(anonymousEnabled = enabled, anonAlias = ensuredAlias)
                                            }
                                        },
                                        onSelectFriendVisibility = { revealToFriends ->
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            applyProfileMutation { it.copy(revealPublicToFriendsInStalls = revealToFriends) }
                                        },
                                        onShuffleAlias = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            applyProfileMutation {
                                                it.copy(anonAlias = ProfileVisibilityResolver.generateRandomAnonAlias())
                                            }
                                        },
                                        onSelectSwatchColor = { hex ->
                                            applyProfileMutation { it.copy(anonAvatarColor = hex) }
                                        },
                                        onEditAnon = { editingAnonModal = true },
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

                    ChitLiquidProfileActionPill(
                        liquidState = profileLiquidState,
                        expanded = showMenuDropdown,
                        showAnonymousProfile = showingAnonymous,
                        anonymousActive = hydratedProfile.anonymousEnabled,
                        menuContentDescription = "Profile options menu",
                        actions = listOf(
                            ChitGlassMenuAction(
                                label = "Settings & Security",
                                icon = Icons.Rounded.Tune,
                                onClick = {
                                    showMenuDropdown = false
                                    showSettingsPage = true
                                },
                            ),
                            ChitGlassMenuAction(
                                label = if (showingAnonymous) "Edit anonymous alias" else "Edit profile details",
                                icon = Icons.Rounded.Edit,
                                onClick = {
                                    showMenuDropdown = false
                                    if (showingAnonymous) editingAnonModal = true else editingProfileModal = true
                                },
                            ),
                            ChitGlassMenuAction(
                                label = if (showingAnonymous) "Edit anonymous photo" else "Update photo & banner",
                                icon = Icons.Rounded.AddAPhoto,
                                onClick = {
                                    showMenuDropdown = false
                                    mediaSheetSlot = if (showingAnonymous) ProfileMediaSlot.ANON_AVATAR else ProfileMediaSlot.PUBLIC_AVATAR
                                },
                            ),
                            ChitGlassMenuAction(
                                label = if (showingAnonymous) "View Public profile" else "View Anonymous profile",
                                icon = if (showingAnonymous) Icons.Rounded.Public else Icons.Rounded.VisibilityOff,
                                onClick = {
                                    showMenuDropdown = false
                                    showingAnonymous = !showingAnonymous
                                },
                            ),
                            ChitGlassMenuAction(
                                label = "Sign out",
                                icon = Icons.AutoMirrored.Rounded.Logout,
                                destructive = true,
                                onClick = {
                                    showMenuDropdown = false
                                    showSignOutDialog = true
                                },
                            ),
                        ),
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
private fun RedditHeroBannerAndAvatar(
    bannerHeight: androidx.compose.ui.unit.Dp,
    surfaceColor: Color,
    bannerBitmap: Bitmap?,
    avatarBitmap: Bitmap?,
    avatarColorHex: String,
    displayName: String,
    isAnonymousMode: Boolean,
    onEditBannerClick: () -> Unit,
    onEditAvatarClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
) {
    val avatarSize = 94.dp
    val avatarBelowBanner = 48.dp
    val avatarColor = remember(avatarColorHex) { parseAvatarHexColor(avatarColorHex) }
    val avatarFg = remember(avatarColor) { contrastingAvatarForeground(avatarColor) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(bannerHeight + avatarBelowBanner),
    ) {
        // Edge-to-edge Reddit-style Banner occupying the upper portion
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(bannerHeight)
                .clickable(onClick = onEditBannerClick),
        ) {
            if (bannerBitmap != null) {
                val img = remember(bannerBitmap) { bannerBitmap.asImageBitmap() }
                Image(
                    bitmap = img,
                    contentDescription = "Profile banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CuratedArchitecturalBanner(isAnonymous = isAnonymousMode)
            }

            // Gentle top legibility veil behind status bar & floating glass header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = if (bannerBitmap != null) 0.28f else 0.08f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )

            // Seamless bottom parchment transition veil
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                surfaceColor.copy(alpha = 0.84f),
                                surfaceColor,
                            ),
                        ),
                    ),
            )

            // Floating Liquid Glass Banner Edit Pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp)
                    .chitFrostedGlass(
                        shape = CircleShape,
                        highlighted = false,
                        elevation = 4.dp,
                    )
                    .clip(CircleShape)
                    .clickable(onClick = onEditBannerClick)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = "Change banner",
                        tint = ChitTextPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (bannerBitmap != null) "Banner" else "Add banner",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = ChitTextPrimary,
                    )
                }
            }
        }

        // Overlapping Circular Avatar anchored cleanly at bottom-left of hero
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp)
                .size(avatarSize),
        ) {
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.22f),
                    )
                    .border(4.dp, surfaceColor, CircleShape)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(avatarColor)
                    .clickable(onClick = onEditAvatarClick),
                contentAlignment = Alignment.Center,
            ) {
                if (avatarBitmap != null) {
                    val img = remember(avatarBitmap) { avatarBitmap.asImageBitmap() }
                    Image(
                        bitmap = img,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (isAnonymousMode) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = "Anonymous Avatar",
                        tint = avatarFg,
                        modifier = Modifier.size(34.dp),
                    )
                } else {
                    val initials = displayName.trim()
                        .removePrefix("@")
                        .split(Regex("\\s+"))
                        .filter { it.isNotEmpty() }
                        .let { parts ->
                            when {
                                parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
                                parts.size == 1 -> parts[0].take(2).uppercase()
                                else -> "CC"
                            }
                        }
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                        color = avatarFg,
                    )
                }
            }

            // Floating camera edit badge on avatar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(28.dp)
                    .chitFrostedGlass(
                        shape = CircleShape,
                        accentFill = true,
                        elevation = 4.dp,
                    )
                    .border(2.dp, surfaceColor, CircleShape)
                    .clip(CircleShape)
                    .clickable(onClick = onEditAvatarClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddAPhoto,
                    contentDescription = "Edit photo",
                    tint = ChitTextPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        // Action pills opposite avatar
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .chitFrostedGlass(
                        shape = CircleShape,
                        highlighted = true,
                        elevation = 4.dp,
                    )
                    .clip(CircleShape)
                    .clickable(onClick = onEditProfileClick)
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
                        text = if (isAnonymousMode) "Edit alias" else "Edit profile",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = ChitTextPrimary,
                    )
                }
            }

            ChitGlassIconButton(
                onClick = onOpenSettingsClick,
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
    }
    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
private fun CuratedArchitecturalBanner(isAnonymous: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val gradient = if (isAnonymous) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1A1713),
                    Color(0xFF2B2418),
                    Color(0xFF42341D),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFD84F),
                    Color(0xFFF6E299),
                    Color(0xFFF3ECE0),
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            )
        }
        drawRect(brush = gradient)

        val arcColor = if (isAnonymous) {
            ChitAccent.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.48f)
        }
        drawCircle(
            color = arcColor,
            radius = size.width * 0.42f,
            center = Offset(size.width * 0.84f, size.height * 0.28f),
            style = Stroke(width = 1.6.dp.toPx()),
        )
        drawCircle(
            color = arcColor.copy(alpha = arcColor.alpha * 0.6f),
            radius = size.width * 0.62f,
            center = Offset(size.width * 0.84f, size.height * 0.28f),
            style = Stroke(width = 1.2.dp.toPx()),
        )
        drawCircle(
            color = if (isAnonymous) ChitAccent.copy(alpha = 0.10f) else Color(0x30FFCC00),
            radius = size.width * 0.30f,
            center = Offset(size.width * 0.14f, size.height * 0.78f),
        )
    }
}

@Composable
private fun ProfileStatsRow(
    friendsCount: Int,
    joinedStallsCount: Int,
    onFriendsClick: () -> Unit,
    onStallsClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onFriendsClick)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = friendsCount.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = ChitTextPrimary,
            )
            Text(
                text = if (friendsCount == 1) "Friend" else "Friends",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(16.dp)
                .background(ChitBorderSubtle),
        )

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onStallsClick)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = joinedStallsCount.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = ChitTextPrimary,
            )
            Text(
                text = if (joinedStallsCount == 1) "Joined Stall" else "Joined Stalls",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileInterestsInlineRow(interests: List<String>) {
    FlowRow(
        modifier = Modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        interests.forEach { tag ->
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.68f))
                    .border(0.8.dp, ChitBorderSubtle, CircleShape)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = ChitTextSecondary,
                )
            }
        }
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
                OpenFlatRow(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = "1-on-1 Direct Chats",
                    subtitle = "Always shows ${matrix.directChatsLabel}",
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                OpenFlatRow(
                    icon = Icons.Rounded.Group,
                    title = "1-on-1 Friends in Stalls",
                    subtitle = "See ${matrix.friendsInStallsLabel}",
                    onClick = onOpenAnonConfig,
                    showChevron = true,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                OpenFlatRow(
                    icon = if (profile.anonymousEnabled) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                    title = "Everyone Else in Stalls & Sub-Stalls",
                    subtitle = "See ${matrix.strangersInStallsLabel}",
                    onClick = onOpenAnonConfig,
                    showChevron = true,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                OpenFlatRow(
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
                                    imageVector = if (stall.isBranch) Icons.Rounded.AccountTree else Icons.Rounded.Home,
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
                                    .background(Color.White.copy(alpha = 0.72f))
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
                                .clickable { onOpenFriendChat(friend) }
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
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open chat",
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
                        text = "All active 1-on-1 chat connections count as Friends today. Dedicated friend requests are coming soon.",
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
private fun AnonymousStudioSection(
    profile: UserProfile,
    matrix: StallAudienceMatrix,
    onToggleAnonymous: (Boolean) -> Unit,
    onSelectFriendVisibility: (Boolean) -> Unit,
    onShuffleAlias: () -> Unit,
    onSelectSwatchColor: (String) -> Unit,
    onEditAnon: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

        // Master Switch: Enable Anonymous Profile in Stalls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (profile.anonymousEnabled) Color(0xFF141311) else Color(0x160D0D0D)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = if (profile.anonymousEnabled) ChitAccent else ChitTextSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Use Anonymous Profile in Stalls",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ChitTextPrimary,
                )
                Text(
                    text = if (profile.anonymousEnabled) {
                        "Public profile remains visible in all 1-on-1 Chats; Stalls & Sub-Stalls use your rules below."
                    } else {
                        "Turn on to participate anonymously across Stalls & Sub-Stalls."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ChitTextSecondary,
                )
            }
            Switch(
                checked = profile.anonymousEnabled,
                onCheckedChange = onToggleAnonymous,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ChitTextPrimary,
                    checkedTrackColor = ChitAccent,
                ),
            )
        }

        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

        // 1-on-1 Friends Stall Visibility Rule (Key User Requirement)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "WHO SEES YOUR PUBLIC PROFILE IN STALLS?",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                ),
                color = ChitAccentText,
            )

            VisibilityRuleChoiceRow(
                selected = profile.revealPublicToFriendsInStalls,
                enabled = profile.anonymousEnabled,
                title = "Show Public Profile to 1-on-1 Friends",
                description = "People you chat 1-on-1 with also see your Public profile inside Stalls & Sub-Stalls. Everyone else sees your Anonymous persona.",
                icon = Icons.Rounded.Group,
                onClick = { onSelectFriendVisibility(true) },
            )

            VisibilityRuleChoiceRow(
                selected = !profile.revealPublicToFriendsInStalls,
                enabled = profile.anonymousEnabled,
                title = "Anonymous Even to 1-on-1 Friends",
                description = "Full Stealth: even your 1-on-1 friends see this Anonymous profile in Stalls and won't know it's you. (1-on-1 Chats remain Public.)",
                icon = Icons.Rounded.Lock,
                onClick = { onSelectFriendVisibility(false) },
            )
        }

        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

        // Alias & Swatch customization row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ANONYMOUS PERSONA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                    ),
                    color = ChitAccentText,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .chitFrostedGlass(shape = CircleShape, elevation = 2.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onShuffleAlias)
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = null,
                                tint = ChitAccentText,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "New alias",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ChitTextPrimary,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .chitFrostedGlass(shape = CircleShape, accentFill = true, elevation = 3.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEditAnon)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "Customize",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChitTextPrimary,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AuthProfileClient.avatarSwatchHexes.forEach { hex ->
                    val swatchColor = parseAvatarHexColor(hex)
                    val active = profile.anonAvatarColor.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (active) 2.5.dp else 1.dp,
                                color = if (active) ChitTextPrimary else Color.White,
                                shape = CircleShape,
                            )
                            .clickable { onSelectSwatchColor(hex) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (active) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = contrastingAvatarForeground(swatchColor),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

        // Live Audience Matrix Verifier
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "WHO SEES WHAT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                ),
                color = ChitAccentText,
            )
            AudienceBreakdownLine("1-on-1 Direct Chats", matrix.directChatsLabel)
            AudienceBreakdownLine("Friends (from 1-on-1s) in Stalls", matrix.friendsInStallsLabel)
            AudienceBreakdownLine("Everyone else in Stalls / Sub-Stalls", matrix.strangersInStallsLabel)
        }
    }
}

@Composable
private fun VisibilityRuleChoiceRow(
    selected: Boolean,
    enabled: Boolean,
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val rowBg = if (selected && enabled) {
        Color.White.copy(alpha = 0.84f)
    } else {
        Color.White.copy(alpha = 0.44f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .border(
                width = if (selected) 1.3.dp else 0.8.dp,
                color = if (selected && enabled) ChitAccent else ChitBorderSubtle,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (selected && enabled) ChitAccent.copy(alpha = 0.28f) else Color(0x140D0D0D)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ChitTextPrimary else ChitTextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (enabled) ChitTextPrimary else ChitTextSecondary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = ChitTextSecondary,
            )
        }
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(
                    width = 1.6.dp,
                    color = if (selected) ChitAccentText else ChitBorderSubtle,
                    shape = CircleShape,
                )
                .background(if (selected) ChitAccent else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = ChitTextPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun AudienceBreakdownLine(
    viewerGroup: String,
    seenProfile: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = viewerGroup,
            style = MaterialTheme.typography.bodyMedium,
            color = ChitTextSecondary,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = seenProfile,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = ChitTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OpenFlatRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ChitAccentText,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                color = ChitTextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ChitTextSecondary,
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ChitTextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
