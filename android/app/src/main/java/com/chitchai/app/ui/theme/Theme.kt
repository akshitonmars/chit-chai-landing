package com.chitchai.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.chitchai.app.R

val SoraFontFamily = FontFamily(
    Font(R.font.sora_regular, FontWeight.Normal),
    Font(R.font.sora_medium, FontWeight.Medium),
    Font(R.font.sora_semibold, FontWeight.SemiBold),
    Font(R.font.sora_bold, FontWeight.Bold),
)

val ChitBackground = Color(0xFFFFFFFF)
val ChitSurface = Color(0xFFF6F6F4)
val ChitSurfaceElevated = Color(0xFFECECE8)
val ChitAccent = Color(0xFFFFCC00)
val ChitAccentMuted = Color(0x33FFCC00)
val ChitAccentText = Color(0xFF8A6500)
val ChitTextPrimary = Color(0xFF0D0D0D)
val ChitTextSecondary = Color(0xFF5A5A60)
val ChitBorderSubtle = Color(0x140D0D0D)
val ChitBorderStrong = Color(0x260D0D0D)
val ChitSuccess = Color(0xFF15803D)
val ChitDanger = Color(0xFFDC2626)

// Liquid Glass palette tokens
val ChitGlassCanvas = Color(0xFFFAF9F5)
val ChitGlassAccentTop = Color(0xEEFFE169)
val ChitGlassAccentBottom = Color(0xD8FFCC00)
val ChitGlassRimBright = Color(0xF2FFFFFF)
val ChitGlassRimSoft = Color(0x4DFFFFFF)

private val ChitLightColorScheme = lightColorScheme(
    primary = ChitAccent,
    onPrimary = ChitTextPrimary,
    secondary = ChitSurfaceElevated,
    onSecondary = ChitTextPrimary,
    background = ChitBackground,
    onBackground = ChitTextPrimary,
    surface = ChitSurface,
    onSurface = ChitTextPrimary,
    surfaceVariant = ChitSurfaceElevated,
    onSurfaceVariant = ChitTextSecondary,
    outline = ChitBorderStrong,
    error = ChitDanger,
    onError = Color.White,
)

private val ChitTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = SoraFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun ChitChaiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChitLightColorScheme,
        typography = ChitTypography,
        content = content,
    )
}
