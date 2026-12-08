package com.chitchai.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.chitchai.app.R
import com.chitchai.app.data.ChitColorMath
import com.chitchai.app.data.ChitThemeMode
import com.chitchai.app.data.ChitThemePreference
import com.chitchai.app.data.ChitThemePreset

val SoraFontFamily = FontFamily(
    Font(R.font.sora_regular, FontWeight.Normal),
    Font(R.font.sora_medium, FontWeight.Medium),
    Font(R.font.sora_semibold, FontWeight.SemiBold),
    Font(R.font.sora_bold, FontWeight.Bold),
)

@Immutable
data class ChitThemePalette(
    val isDark: Boolean,
    val preference: ChitThemePreference,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val accent: Color,
    val accentMuted: Color,
    val accentText: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val success: Color,
    val danger: Color,
    val errorBannerBg: Color,
    // Liquid Glass tokens
    val glassCanvas: Color,
    val glassAccentTop: Color,
    val glassAccentBottom: Color,
    val glassRimBright: Color,
    val glassRimSoft: Color,
    val glassNeutralFillTop: Color,
    val glassNeutralFillBottom: Color,
    val glassFrostedTop: Color,
    val glassFrostedBottom: Color,
    val glassBorderNeutral: Color,
    val glassShadowNeutral: Color,
    // Shared structural surfaces for cards, rows, and inputs
    val cardSurface: Color,
    val rowFillTop: Color,
    val rowFillBottom: Color,
    val inputFocused: Color,
    val inputUnfocused: Color,
    val pillNeutralFill: Color,
    val scrimDark: Color,
    // Backdrop & conversation wallpaper tokens
    val backdropTop: Color,
    val backdropBottom: Color,
    val auroraPrimary: Color,
    val auroraSecondary: Color,
    val auroraTertiary: Color,
    val wallpaperBgTop: Color,
    val wallpaperBgBottom: Color,
    val wallpaperGlow: Color,
    val wallpaperInkPrimary: Color,
    val wallpaperInkSecondary: Color,
) {
    fun toColorScheme(): ColorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = surfaceElevated,
            onSecondary = textPrimary,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            outline = borderStrong,
            error = danger,
            onError = Color(0xFF1A0707),
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = surfaceElevated,
            onSecondary = textPrimary,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            outline = borderStrong,
            error = danger,
            onError = Color.White,
        )
    }
}

fun resolveDarkTheme(mode: ChitThemeMode, systemIsDark: Boolean): Boolean = when (mode) {
    ChitThemeMode.SYSTEM -> systemIsDark
    ChitThemeMode.LIGHT -> false
    ChitThemeMode.DARK -> true
}

fun buildChitThemePalette(
    preference: ChitThemePreference,
    systemIsDark: Boolean,
): ChitThemePalette {
    val norm = preference.normalized()
    val isDark = resolveDarkTheme(norm.mode, systemIsDark)
    val hue = norm.effectiveHue()
    val tint = norm.surfaceTintStrength

    val accent = when (norm.preset) {
        ChitThemePreset.CHAI_GOLD -> if (isDark) Color(0xFFFFD01A) else Color(0xFFFFCC00)
        ChitThemePreset.CUSTOM -> norm.previewAccentColor(isDark)
        else -> norm.previewAccentColor(isDark)
    }
    val onAccent = ChitColorMath.idealOnColor(accent)
    val accentText = when {
        norm.preset == ChitThemePreset.CHAI_GOLD && !isDark -> Color(0xFF8A6500)
        norm.preset == ChitThemePreset.CHAI_GOLD && isDark -> Color(0xFFFFDC52)
        isDark -> ChitColorMath.hslToColor(hue, 0.84f, 0.74f)
        else -> ChitColorMath.hslToColor(hue, 0.78f, 0.30f)
    }

    val background = if (isDark) {
        ChitColorMath.blend(Color(0xFF0C0C0E), ChitColorMath.hslToColor(hue, 0.30f, 0.06f), tint)
    } else {
        ChitColorMath.blend(Color(0xFFFFFFFF), ChitColorMath.hslToColor(hue, 0.36f, 0.97f), tint * 0.85f)
    }
    val glassCanvas = if (isDark) {
        ChitColorMath.blend(Color(0xFF0E0E10), ChitColorMath.hslToColor(hue, 0.32f, 0.07f), tint)
    } else {
        ChitColorMath.blend(Color(0xFFFAF9F5), ChitColorMath.hslToColor(hue, 0.34f, 0.96f), tint)
    }
    val surface = if (isDark) {
        ChitColorMath.blend(Color(0xFF17171A), ChitColorMath.hslToColor(hue, 0.26f, 0.105f), tint)
    } else {
        ChitColorMath.blend(Color(0xFFF6F6F4), ChitColorMath.hslToColor(hue, 0.28f, 0.93f), tint)
    }
    val surfaceElevated = if (isDark) {
        ChitColorMath.blend(Color(0xFF222226), ChitColorMath.hslToColor(hue, 0.24f, 0.145f), tint)
    } else {
        ChitColorMath.blend(Color(0xFFECECE8), ChitColorMath.hslToColor(hue, 0.24f, 0.89f), tint)
    }

    val textPrimary = if (isDark) Color(0xFFF5F4EF) else Color(0xFF0D0D0D)
    val textSecondary = if (isDark) Color(0xFFA7A59D) else Color(0xFF5A5A60)
    val borderSubtle = if (isDark) Color(0x1FF5F4EF) else Color(0x140D0D0D)
    val borderStrong = if (isDark) Color(0x36F5F4EF) else Color(0x260D0D0D)
    val success = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val danger = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    val errorBannerBg = if (isDark) Color(0xEB2A1416) else Color(0xECFFF5F5)

    val secondaryHue = (hue + 28f) % 360f
    val secondaryGlowColor = ChitColorMath.hslToColor(
        secondaryHue,
        0.78f,
        if (isDark) 0.56f else 0.70f,
    )

    val wallpaperBgTop = if (isDark) {
        ChitColorMath.blend(Color(0xFF12110E), ChitColorMath.hslToColor(hue, 0.28f, 0.09f), 0.35f + tint * 0.45f)
    } else {
        ChitColorMath.blend(Color(0xFFF7F2E3), ChitColorMath.hslToColor(hue, 0.42f, 0.94f), 0.28f + tint * 0.45f)
    }
    val wallpaperBgBottom = if (isDark) {
        ChitColorMath.blend(Color(0xFF171511), ChitColorMath.hslToColor(secondaryHue, 0.26f, 0.11f), 0.35f + tint * 0.45f)
    } else {
        ChitColorMath.blend(Color(0xFFEFE7D1), ChitColorMath.hslToColor(secondaryHue, 0.38f, 0.90f), 0.28f + tint * 0.45f)
    }
    val wallpaperGlow = if (isDark) {
        accent.copy(alpha = 0.08f)
    } else {
        ChitColorMath.blend(Color(0xFFFFF9E8), ChitColorMath.hslToColor(hue, 0.55f, 0.96f), 0.35f)
    }
    val wallpaperInkPrimary = if (isDark) {
        ChitColorMath.blend(Color(0xFFD6BA7A), accent, 0.35f)
    } else {
        ChitColorMath.blend(Color(0xFF8C6239), accent, 0.22f)
    }

    val neutralGlassTop = if (isDark) {
        surfaceElevated.copy(alpha = 0.84f)
    } else {
        Color(0xE8FFFFFF)
    }
    val neutralGlassBottom = if (isDark) {
        surface.copy(alpha = 0.78f)
    } else {
        Color(0xCCFFFFFF)
    }

    return ChitThemePalette(
        isDark = isDark,
        preference = norm,
        background = background,
        surface = surface,
        surfaceElevated = surfaceElevated,
        accent = accent,
        accentMuted = accent.copy(alpha = if (isDark) 0.24f else 0.20f),
        accentText = accentText,
        onAccent = onAccent,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        borderSubtle = borderSubtle,
        borderStrong = borderStrong,
        success = success,
        danger = danger,
        errorBannerBg = errorBannerBg,
        glassCanvas = glassCanvas,
        glassAccentTop = ChitColorMath.blend(accent, Color.White, if (isDark) 0.16f else 0.28f)
            .copy(alpha = if (isDark) 0.92f else 0.93f),
        glassAccentBottom = accent.copy(alpha = if (isDark) 0.82f else 0.85f),
        glassRimBright = if (isDark) Color(0x47FFFFFF) else Color(0xF2FFFFFF),
        glassRimSoft = if (isDark) Color(0x18FFFFFF) else Color(0x4DFFFFFF),
        glassNeutralFillTop = neutralGlassTop,
        glassNeutralFillBottom = neutralGlassBottom,
        glassFrostedTop = if (isDark) surfaceElevated.copy(alpha = 0.78f) else Color(0xD6FFFFFF),
        glassFrostedBottom = if (isDark) surface.copy(alpha = 0.72f) else Color(0xBAFAF9F4),
        glassBorderNeutral = if (isDark) Color(0x36FFFFFF) else Color(0xE6FFFFFF),
        glassShadowNeutral = if (isDark) Color(0x66000000) else Color(0x160D0D0D),
        cardSurface = if (isDark) surface.copy(alpha = 0.82f) else Color(0xA6FFFFFF),
        rowFillTop = if (isDark) surfaceElevated.copy(alpha = 0.64f) else Color(0xAAFFFFFF),
        rowFillBottom = if (isDark) surface.copy(alpha = 0.50f) else surface.copy(alpha = 0.45f),
        inputFocused = if (isDark) surfaceElevated.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.90f),
        inputUnfocused = if (isDark) surface.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.64f),
        pillNeutralFill = if (isDark) surfaceElevated.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.72f),
        scrimDark = Color(0xDB141311),
        backdropTop = if (isDark) {
            background
        } else {
            ChitColorMath.blend(Color(0xFFFFFFFF), ChitColorMath.hslToColor(hue, 0.35f, 0.97f), tint * 0.65f)
        },
        backdropBottom = if (isDark) {
            surface
        } else {
            ChitColorMath.blend(Color(0xFFF5F2EA), ChitColorMath.hslToColor(hue, 0.35f, 0.94f), 0.30f + tint * 0.55f)
        },
        auroraPrimary = accent.copy(alpha = if (isDark) 0.16f else 0.15f),
        auroraSecondary = secondaryGlowColor.copy(alpha = if (isDark) 0.12f else 0.13f),
        auroraTertiary = if (isDark) {
            accent.copy(alpha = 0.08f)
        } else {
            ChitColorMath.blend(Color(0xFFFFF6CC), accent, 0.30f).copy(alpha = 0.24f)
        },
        wallpaperBgTop = wallpaperBgTop,
        wallpaperBgBottom = wallpaperBgBottom,
        wallpaperGlow = wallpaperGlow,
        wallpaperInkPrimary = wallpaperInkPrimary,
        wallpaperInkSecondary = accent,
    )
}

val LocalChitPalette = staticCompositionLocalOf {
    buildChitThemePalette(ChitThemePreference(), systemIsDark = false)
}

val ChitBackground: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.background

val ChitSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.surface

val ChitSurfaceElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.surfaceElevated

val ChitAccent: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.accent

val ChitAccentMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.accentMuted

val ChitAccentText: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.accentText

val ChitOnAccent: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.onAccent

val ChitTextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.textPrimary

val ChitTextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.textSecondary

val ChitBorderSubtle: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.borderSubtle

val ChitBorderStrong: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.borderStrong

val ChitSuccess: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.success

val ChitDanger: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.danger

// Liquid Glass palette tokens
val ChitGlassCanvas: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.glassCanvas

val ChitGlassAccentTop: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.glassAccentTop

val ChitGlassAccentBottom: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.glassAccentBottom

val ChitGlassRimBright: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.glassRimBright

val ChitGlassRimSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalChitPalette.current.glassRimSoft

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
fun ChitChaiTheme(
    preference: ChitThemePreference = ChitThemePreference(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val palette = buildChitThemePalette(preference = preference, systemIsDark = systemDark)
    CompositionLocalProvider(LocalChitPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = ChitTypography,
            content = content,
        )
    }
}
