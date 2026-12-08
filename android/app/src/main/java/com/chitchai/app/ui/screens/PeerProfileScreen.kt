package com.chitchai.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.ChatResult
import com.chitchai.app.data.ChatUserSummary
import com.chitchai.app.data.DirectChatClient
import com.chitchai.app.data.ProfileVisibilityResolver
import com.chitchai.app.data.UserSession
import com.chitchai.app.data.rememberRemoteProfileBitmap
import com.chitchai.app.ui.components.FullProfileImageDialog
import com.chitchai.app.ui.components.ProfileHeroBannerAndAvatar
import com.chitchai.app.ui.components.ProfileInterestsInlineRow
import com.chitchai.app.ui.components.ProfileOpenFlatRow
import com.chitchai.app.ui.components.ProfileStatsRow
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitGlassCanvas
import com.chitchai.app.ui.theme.ChitGlassIconButton
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.chitFrostedGlass
import com.chitchai.app.ui.theme.chitLiquidGlass
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState

private enum class PeerProfileTab {
    OVERVIEW,
    STALLS,
}

private enum class PreviewImageKind {
    AVATAR,
    BANNER,
}

/**
 * Full-screen Reddit-style Public Profile Page for viewing another Chit Chai user:
 * banner, circular profile photo, verified identity, Friends & Joined Stalls counts,
 * bio, interests, joined Stalls list, and instant Message trigger.
 */
@Composable
fun PeerProfileScreen(
    session: UserSession,
    initialUser: ChatUserSummary,
    hasExistingConversation: Boolean,
    messageActionBusy: Boolean = false,
    onMessageClick: (ChatUserSummary) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val peerLiquidState = rememberLiquidState()
    val clipboard = LocalClipboardManager.current
    val statusTopPadding = (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp)
        .coerceAtLeast(16.dp)
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bannerTotalHeight = statusTopPadding + 168.dp

    var user by remember(initialUser.id) { mutableStateOf(initialUser) }
    var isRefreshingProfile by remember(initialUser.id) { mutableStateOf(true) }
    var selectedTab by rememberSaveable(initialUser.id) { mutableStateOf(PeerProfileTab.OVERVIEW) }
    var copiedHandle by remember { mutableStateOf(false) }
    var previewImage by remember { mutableStateOf<PreviewImageKind?>(null) }

    LaunchedEffect(initialUser.id, session.accessToken) {
        isRefreshingProfile = true
        when (val res = DirectChatClient.fetchUserFullProfile(session, initialUser.id, initialUser)) {
            is ChatResult.Success -> user = res.data
            else -> Unit
        }
        isRefreshingProfile = false
    }

    val bannerBitmap = rememberRemoteProfileBitmap(user.bannerUrl, maxDimensionPx = 1280)
    val avatarBitmap = rememberRemoteProfileBitmap(user.avatarUrl, maxDimensionPx = 360)
    val joinedStalls = remember(user.joinedStallIds) {
        ProfileVisibilityResolver.resolveJoinedStalls(user.joinedStallIds)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChitGlassCanvas),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(peerLiquidState),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ChitGlassCanvas)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = navBottomPadding + 28.dp),
            ) {
                // 1) Full-bleed Reddit-style Banner + Overlapping Avatar
                ProfileHeroBannerAndAvatar(
                    bannerHeight = bannerTotalHeight,
                    surfaceColor = ChitGlassCanvas,
                    bannerBitmap = bannerBitmap,
                    avatarBitmap = avatarBitmap,
                    avatarColorHex = user.avatarColor,
                    displayName = user.displayTitle,
                    isAnonymousMode = false,
                    allowMediaEdit = false,
                    onBannerClick = bannerBitmap?.let { { previewImage = PreviewImageKind.BANNER } },
                    onAvatarClick = avatarBitmap?.let { { previewImage = PreviewImageKind.AVATAR } },
                ) {
                    Box(
                        modifier = Modifier
                            .chitFrostedGlass(
                                shape = CircleShape,
                                accentFill = true,
                                elevation = 5.dp,
                            )
                            .clip(CircleShape)
                            .clickable(enabled = !messageActionBusy) { onMessageClick(user) }
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            if (messageActionBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    color = ChitTextPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = ChitTextPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = if (hasExistingConversation) "Open Chat" else "Message",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ChitTextPrimary,
                            )
                        }
                    }

                    if (user.handleLabel.isNotBlank()) {
                        ChitGlassIconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(user.handleLabel))
                                copiedHandle = true
                            },
                            liquidState = null,
                            size = 38.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy username",
                                tint = ChitTextPrimary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }

                // 2) Open Identity Block (Zero boxes/cards)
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
                            text = user.displayTitle,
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
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified member",
                            tint = ChitSuccess,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (user.handleLabel.isNotBlank()) {
                            Text(
                                text = if (copiedHandle) "${user.handleLabel} (copied)" else user.handleLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = ChitAccentText,
                            )
                        }
                        if (user.city.isNotBlank()) {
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
                                    text = user.city,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChitTextSecondary,
                                )
                            }
                        }
                    }

                    // Friend & Identity status badge
                    val isFriend = hasExistingConversation || user.isDirectFriend
                    Box(
                        modifier = Modifier
                            .chitFrostedGlass(
                                shape = CircleShape,
                                highlighted = isFriend,
                                elevation = 2.dp,
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (isFriend) Icons.Rounded.Group else Icons.Rounded.Public,
                                contentDescription = null,
                                tint = ChitAccentText,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (isFriend) "1-on-1 Friend · Public Profile" else "Chit Chai Member · Public Profile",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = ChitTextPrimary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    ProfileStatsRow(
                        friendsCount = maxOf(user.friendsCount, if (hasExistingConversation) 1 else 0),
                        joinedStallsCount = maxOf(user.joinedStallsCount, joinedStalls.size),
                        onStallsClick = { selectedTab = PeerProfileTab.STALLS },
                    )

                    if (user.bio.isNotBlank()) {
                        Text(
                            text = user.bio,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                            ),
                            color = ChitTextPrimary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    } else if (!isRefreshingProfile) {
                        Text(
                            text = "No bio added yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChitTextSecondary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }

                    if (user.interests.isNotEmpty()) {
                        ProfileInterestsInlineRow(user.interests)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3) Editorial Underline Tabs: Overview | Stalls
                val stallsDisplayCount = maxOf(joinedStalls.size, user.joinedStallsCount)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    PeerProfileTab.entries.forEach { tab ->
                        val active = tab == selectedTab
                        val label = when (tab) {
                            PeerProfileTab.OVERVIEW -> "Overview"
                            PeerProfileTab.STALLS -> "Stalls ($stallsDisplayCount)"
                        }
                        Column(
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { selectedTab = tab }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = label,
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
                    PeerProfileTab.OVERVIEW -> {
                        ProfileOpenFlatRow(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            title = if (hasExistingConversation) "Direct 1-on-1 Chat" else "Start a 1-on-1 Chat",
                            subtitle = if (hasExistingConversation) {
                                "Tap to jump back into your conversation with ${user.displayTitle}."
                            } else {
                                "Connect directly via end-to-end private 1-on-1 chat."
                            },
                            onClick = { onMessageClick(user) },
                            showChevron = true,
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                        ProfileOpenFlatRow(
                            icon = Icons.Rounded.Lock,
                            title = "Private Media Encryption",
                            subtitle = "Images and files shared in 1-on-1 chat use ephemeral ECDH + AES-256-GCM keys and zero cloud storage.",
                        )
                        if (user.city.isNotBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                            ProfileOpenFlatRow(
                                icon = Icons.Rounded.LocationCity,
                                title = "Broad Metro Zone",
                                subtitle = "${user.city} · Exact coordinates are never shared.",
                            )
                        }
                        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
                    }

                    PeerProfileTab.STALLS -> {
                        if (joinedStalls.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (stallsDisplayCount > 0) "$stallsDisplayCount joined Stalls" else "No public Stalls shared",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChitTextPrimary,
                                )
                                Text(
                                    text = "${user.displayTitle} hasn't listed any public Stalls yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChitTextSecondary,
                                )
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
                                }
                                if (index < joinedStalls.lastIndex) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = ChitBorderSubtle, thickness = 0.8.dp)
                                }
                            }
                            HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass Top Header Bar over Banner
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = statusTopPadding, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                ChitGlassIconButton(
                    onClick = onBack,
                    liquidState = peerLiquidState,
                    size = 44.dp,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = ChitTextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .chitLiquidGlass(
                            liquidState = peerLiquidState,
                            shape = CircleShape,
                            frost = 8.dp,
                            refraction = 0.34f,
                            curve = 0.22f,
                            edge = 0.036f,
                            dispersion = 0.042f,
                            elevation = 10.dp,
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = user.handleLabel.ifBlank { user.displayTitle },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChitTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            ChitGlassIconButton(
                onClick = { onMessageClick(user) },
                liquidState = peerLiquidState,
                accentTint = true,
                size = 44.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = "Message",
                    tint = ChitTextPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }

    when (previewImage) {
        PreviewImageKind.AVATAR -> avatarBitmap?.let { bmp ->
            FullProfileImageDialog(
                bitmap = bmp,
                title = user.displayTitle,
                isCircularAvatar = true,
                onDismiss = { previewImage = null },
            )
        }
        PreviewImageKind.BANNER -> bannerBitmap?.let { bmp ->
            FullProfileImageDialog(
                bitmap = bmp,
                title = user.displayTitle,
                isCircularAvatar = false,
                onDismiss = { previewImage = null },
            )
        }
        null -> Unit
    }
}
