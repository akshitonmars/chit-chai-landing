package com.chitchai.app.ui.components

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chitchai.app.ui.screens.contrastingAvatarForeground
import com.chitchai.app.ui.screens.parseAvatarHexColor
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.LocalChitPalette
import com.chitchai.app.ui.theme.chitFrostedGlass

@Composable
internal fun ProfileHeroBannerAndAvatar(
    bannerHeight: Dp,
    surfaceColor: Color,
    bannerBitmap: Bitmap?,
    avatarBitmap: Bitmap?,
    avatarColorHex: String,
    displayName: String,
    isAnonymousMode: Boolean = false,
    allowMediaEdit: Boolean = false,
    onBannerClick: (() -> Unit)? = null,
    onAvatarClick: (() -> Unit)? = null,
    trailingActions: @Composable RowScope.() -> Unit,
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
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(bannerHeight)
                .then(
                    if (onBannerClick != null) Modifier.clickable(onClick = onBannerClick) else Modifier,
                ),
        ) {
            if (!isAnonymousMode && bannerBitmap != null) {
                val img = remember(bannerBitmap) { bannerBitmap.asImageBitmap() }
                Image(
                    bitmap = img,
                    contentDescription = "$displayName banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CuratedArchitecturalBanner(
                    isAnonymous = isAnonymousMode,
                    seedColor = avatarColor,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = if (!isAnonymousMode && bannerBitmap != null) 0.28f else 0.10f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )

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

            if (allowMediaEdit && !isAnonymousMode && onBannerClick != null) {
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
                        .clickable(onClick = onBannerClick)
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
        }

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
                    .background(if (isAnonymousMode) Color(0xFF0D0D0D) else avatarColor)
                    .then(
                        if (onAvatarClick != null) Modifier.clickable(onClick = onAvatarClick) else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isAnonymousMode) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = "Anonymous Avatar",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                } else if (avatarBitmap != null) {
                    val img = remember(avatarBitmap) { avatarBitmap.asImageBitmap() }
                    Image(
                        bitmap = img,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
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

            if (allowMediaEdit && !isAnonymousMode && onAvatarClick != null) {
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
                        .clickable(onClick = onAvatarClick),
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
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = trailingActions,
        )
    }
    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
internal fun CuratedArchitecturalBanner(
    isAnonymous: Boolean,
    seedColor: Color = Color.Unspecified,
) {
    val palette = LocalChitPalette.current
    val resolvedSeed = if (seedColor == Color.Unspecified) palette.accent else seedColor
    val accentForCanvas = palette.accent
    val darkModeCanvas = palette.isDark
    val surfaceDeep = palette.surface
    val surfaceElevated = palette.surfaceElevated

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
        } else if (darkModeCanvas) {
            val topTint = lerp(surfaceElevated, accentForCanvas, 0.34f)
            val midTint = lerp(surfaceDeep, resolvedSeed, 0.24f)
            Brush.linearGradient(
                colors = listOf(
                    topTint,
                    midTint,
                    surfaceDeep,
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            )
        } else {
            val topTint = lerp(accentForCanvas, resolvedSeed, 0.32f)
            val midTint = lerp(Color(0xFFF6E299), resolvedSeed, 0.16f)
            Brush.linearGradient(
                colors = listOf(
                    topTint,
                    midTint,
                    Color(0xFFF3ECE0),
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            )
        }
        drawRect(brush = gradient)

        val arcColor = if (isAnonymous || darkModeCanvas) {
            accentForCanvas.copy(alpha = 0.20f)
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
            color = if (isAnonymous) accentForCanvas.copy(alpha = 0.10f) else resolvedSeed.copy(alpha = 0.20f),
            radius = size.width * 0.30f,
            center = Offset(size.width * 0.14f, size.height * 0.78f),
        )
    }
}

@Composable
internal fun ProfileStatsRow(
    friendsCount: Int,
    joinedStallsCount: Int,
    onFriendsClick: (() -> Unit)? = null,
    onStallsClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .then(if (onFriendsClick != null) Modifier.clickable(onClick = onFriendsClick) else Modifier)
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
                .then(if (onStallsClick != null) Modifier.clickable(onClick = onStallsClick) else Modifier)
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
internal fun ProfileInterestsInlineRow(interests: List<String>) {
    FlowRow(
        modifier = Modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        interests.forEach { tag ->
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(LocalChitPalette.current.pillNeutralFill)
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
internal fun ProfileOpenFlatRow(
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

@Composable
internal fun FullProfileImageDialog(
    bitmap: Bitmap,
    title: String,
    isCircularAvatar: Boolean,
    onDismiss: () -> Unit,
) {
    val img = remember(bitmap) { bitmap.asImageBitmap() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 40.dp, end = 16.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close preview",
                    tint = Color.White,
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(
                    bitmap = img,
                    contentDescription = title,
                    contentScale = if (isCircularAvatar) ContentScale.Crop else ContentScale.Fit,
                    modifier = if (isCircularAvatar) {
                        Modifier
                            .size(280.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                    },
                )
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
            }
        }
    }
}
