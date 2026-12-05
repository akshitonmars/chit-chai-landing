package com.chitchai.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.BuildConfig
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitSurface
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary

@Composable
fun ChitChaiLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h) / 64f

        // Crisp light rounded tile matching white theme
        drawRoundRect(
            color = ChitSurface,
            topLeft = Offset.Zero,
            size = this.size,
            cornerRadius = CornerRadius(16f * s, 16f * s),
        )
        drawRoundRect(
            color = ChitBorderStrong,
            topLeft = Offset(0.75f * s, 0.75f * s),
            size = Size(w - 1.5f * s, h - 1.5f * s),
            cornerRadius = CornerRadius(15.25f * s, 15.25f * s),
            style = Stroke(width = 1.4f * s),
        )

        // Steam three-dot chat bubble
        drawRoundRect(
            color = ChitAccent,
            topLeft = Offset(20f * s, 9f * s),
            size = Size(28f * s, 16f * s),
            cornerRadius = CornerRadius(8f * s, 8f * s),
        )
        val dotRadius = 1.85f * s
        drawCircle(color = ChitTextPrimary, radius = dotRadius, center = Offset(28f * s, 17f * s))
        drawCircle(color = ChitTextPrimary, radius = dotRadius, center = Offset(34f * s, 17f * s))
        drawCircle(color = ChitTextPrimary, radius = dotRadius, center = Offset(40f * s, 17f * s))

        // Steam swirl connecting glass to bubble
        val steamPath = Path().apply {
            moveTo(27.5f * s, 31.5f * s)
            cubicTo(25.5f * s, 29f * s, 30.5f * s, 27.5f * s, 28.5f * s, 24f * s)
        }
        drawPath(
            path = steamPath,
            color = Color(0xFFD99B00),
            style = Stroke(width = 2.4f * s, cap = StrokeCap.Round),
        )

        // Minimalist cutting chai glass in high-contrast ink
        val glassPath = Path().apply {
            moveTo(17.5f * s, 34.5f * s)
            lineTo(42.5f * s, 34.5f * s)
            lineTo(38.7f * s, 52.8f * s)
            cubicTo(38.4f * s, 54.1f * s, 37.3f * s, 55f * s, 36f * s, 55f * s)
            lineTo(24f * s, 55f * s)
            cubicTo(22.7f * s, 55f * s, 21.6f * s, 54.1f * s, 21.3f * s, 52.8f * s)
            close()
        }
        drawPath(
            path = glassPath,
            color = ChitTextPrimary,
            style = Stroke(
                width = 2.4f * s,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        // Chai level line & glass flutes
        drawLine(
            color = Color(0xFFEAB308),
            start = Offset(19.3f * s, 41.5f * s),
            end = Offset(40.7f * s, 41.5f * s),
            strokeWidth = 2f * s,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = ChitTextPrimary.copy(alpha = 0.28f),
            start = Offset(26f * s, 45.5f * s),
            end = Offset(26.9f * s, 51.5f * s),
            strokeWidth = 1.7f * s,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = ChitTextPrimary.copy(alpha = 0.28f),
            start = Offset(34f * s, 45.5f * s),
            end = Offset(33.1f * s, 51.5f * s),
            strokeWidth = 1.7f * s,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ChitChaiTopBar(
    onOpenOnboarding: () -> Unit,
    onOpenWeb: () -> Unit,
    onShareApp: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ChitBackground.copy(alpha = 0.96f))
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
                        text = "GitHub of Social Groups",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = ChitTextSecondary,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenOnboarding) {
                    Icon(
                        imageVector = Icons.Rounded.WavingHand,
                        contentDescription = "Open Onboarding",
                        tint = ChitTextSecondary,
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ChitBorderSubtle),
        )
    }
}

@Composable
fun SectionEyebrow(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(ChitAccentMuted)
            .border(1.dp, ChitAccent.copy(alpha = 0.55f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp),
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
    containerColor: Color = ChitSurface,
    borderColor: Color = ChitBorderSubtle,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content,
        )
    }
}

fun openChitChaiWebsite(context: Context) {
    val uri = Uri.parse(BuildConfig.WEB_URL)
    try {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, uri)
    } catch (_: Exception) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }
}

fun shareChitChai(context: Context) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Chit Chai — TALK")
        putExtra(
            Intent.EXTRA_TEXT,
            "Chit Chai — The GitHub of Social Groups. Private 1-on-1 messaging + branchable Social Stalls: ${BuildConfig.WEB_URL}",
        )
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Share Chit Chai"))
    }
}
