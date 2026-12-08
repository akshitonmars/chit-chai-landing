package com.chitchai.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.BuildConfig
import com.chitchai.app.R
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitGlassEdge
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.chitFrostedGlass
import com.chitchai.app.ui.theme.chitGlassChrome
import com.chitchai.app.ui.theme.chitLiquidGlass
import com.kyant.backdrop.Backdrop
import io.github.fletchmckee.liquid.LiquidState

@Composable
fun ChitChaiLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Image(
        painter = painterResource(id = R.drawable.chitchai_logo),
        contentDescription = "Chit Chai logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}

@Composable
fun ChitChaiTopBar(
    signedInHandle: String? = null,
    onOpenOnboarding: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenWeb: () -> Unit,
    onShareApp: () -> Unit,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
) {
    val headerShape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .chitGlassChrome(backdrop, headerShape, ChitGlassEdge.Bottom)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChitChaiLogoMark(size = 36.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Chit Chai",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = ChitTextPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ChitAccentMuted)
                                .border(1.dp, ChitAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "TALK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ChitAccentText,
                            )
                        }
                    }
                    Text(
                        text = if (!signedInHandle.isNullOrBlank()) "@" + signedInHandle else "GitHub of Social Groups",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = if (!signedInHandle.isNullOrBlank()) ChitAccentText else ChitTextSecondary,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = if (signedInHandle.isNullOrBlank()) onOpenOnboarding else onOpenProfile) {
                    Icon(
                        imageVector = Icons.Rounded.WavingHand,
                        contentDescription = if (signedInHandle.isNullOrBlank()) "Open Onboarding" else "Open Profile",
                        tint = if (!signedInHandle.isNullOrBlank()) ChitAccentText else ChitTextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onOpenWeb) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = "Open chitchai.vercel.app",
                        tint = ChitTextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onShareApp) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share Chit Chai",
                        tint = ChitTextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SectionEyebrow(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .chitFrostedGlass(
                shape = CircleShape,
                highlighted = true,
                elevation = 4.dp,
            )
            .background(ChitAccentMuted, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(ChitAccentText),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            ),
            color = ChitAccentText,
        )
    }
}

@Composable
fun ChitCard(
    modifier: Modifier = Modifier,
    liquidState: LiquidState? = null,
    highlighted: Boolean = false,
    borderColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    val cardModifier = if (liquidState != null) {
        modifier.chitLiquidGlass(
            liquidState = liquidState,
            shape = shape,
            frost = 14.dp,
            elevation = 8.dp,
            accentGlow = highlighted,
        )
    } else {
        modifier.chitFrostedGlass(
            shape = shape,
            highlighted = highlighted,
            elevation = 5.dp,
        )
    }
    Column(
        modifier = cardModifier
            .fillMaxWidth()
            .then(
                if (borderColor != Color.Unspecified && borderColor != ChitBorderSubtle) {
                    Modifier.border(1.dp, borderColor, shape)
                } else {
                    Modifier
                },
            )
            .padding(18.dp),
        content = content,
    )
}

fun openChitChaiWebsite(context: Context) {
    val uri = Uri.parse(BuildConfig.WEB_URL)
    try {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, uri)
    } catch (_: Exception) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
    }
}

fun shareChitChai(context: Context) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Chit Chai — TALK")
        putExtra(
            Intent.EXTRA_TEXT,
            "Chit Chai — The GitHub of Social Groups. Private 1-on-1 messaging + branchable Social Stalls: " + BuildConfig.WEB_URL,
        )
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Share Chit Chai"))
    }
}
