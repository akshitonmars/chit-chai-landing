package com.chitchai.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ChitBackground = Color(0xFF0D0D0D)
val ChitSurface = Color(0xFF1A1A1A)
val ChitSurfaceElevated = Color(0xFF222222)
val ChitAccent = Color(0xFFFFCC00)
val ChitAccentMuted = Color(0x26FFCC00)
val ChitTextPrimary = Color(0xFFFFFFFF)
val ChitTextSecondary = Color(0xFFA0A0A0)
val ChitBorderSubtle = Color(0x14FFFFFF)
val ChitBorderStrong = Color(0x29FFFFFF)
val ChitSuccess = Color(0xFF4ADE80)
val ChitDanger = Color(0xFFF87171)

private val ChitDarkColorScheme = darkColorScheme(
    primary = ChitAccent,
    onPrimary = ChitBackground,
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
    onError = ChitBackground,
)

private val ChitTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun ChitChaiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChitDarkColorScheme,
        typography = ChitTypography,
        content = content,
    )
}
