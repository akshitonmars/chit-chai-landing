package com.chitchai.app.data

import androidx.compose.ui.graphics.Color
import com.chitchai.app.ui.theme.buildChitThemePalette
import com.chitchai.app.ui.theme.resolveDarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePaletteTest {

    @Test
    fun resolveDarkThemeFollowsModeOverrideAndSystem() {
        assertFalse(resolveDarkTheme(ChitThemeMode.SYSTEM, systemIsDark = false))
        assertTrue(resolveDarkTheme(ChitThemeMode.SYSTEM, systemIsDark = true))
        assertFalse(resolveDarkTheme(ChitThemeMode.LIGHT, systemIsDark = true))
        assertTrue(resolveDarkTheme(ChitThemeMode.DARK, systemIsDark = false))
    }

    @Test
    fun lightAndDarkPalettesMaintainHighContrastTextAndSurfaces() {
        val goldPref = ChitThemePreference(
            mode = ChitThemeMode.LIGHT,
            preset = ChitThemePreset.CHAI_GOLD,
            surfaceTintStrength = 0.35f,
        )
        val light = buildChitThemePalette(goldPref, systemIsDark = false)
        val dark = buildChitThemePalette(goldPref.copy(mode = ChitThemeMode.DARK), systemIsDark = false)

        assertFalse(light.isDark)
        assertTrue(dark.isDark)
        assertTrue(ChitColorMath.relativeLuminance(light.background) > 0.7f)
        assertTrue(ChitColorMath.relativeLuminance(dark.background) < 0.05f)
        assertTrue(ChitColorMath.relativeLuminance(light.textPrimary) < 0.05f)
        assertTrue(ChitColorMath.relativeLuminance(dark.textPrimary) > 0.8f)

        // Bright saffron gold uses dark ink onAccent
        assertEquals(Color(0xFF0D0D0D), light.onAccent)
        assertEquals(Color(0xFF0D0D0D), dark.onAccent)
    }

    @Test
    fun darkAccentsSwitchOnAccentToWhiteForLegibility() {
        val cobaltPref = ChitThemePreference(
            mode = ChitThemeMode.LIGHT,
            preset = ChitThemePreset.MONSOON_BLUE,
        )
        val rosePref = ChitThemePreference(
            mode = ChitThemeMode.DARK,
            preset = ChitThemePreset.ROSE_CARDAMOM,
        )
        val cobaltPalette = buildChitThemePalette(cobaltPref, systemIsDark = false)
        val rosePalette = buildChitThemePalette(rosePref, systemIsDark = true)

        assertEquals(Color.White, cobaltPalette.onAccent)
        assertEquals(Color.White, rosePalette.onAccent)
    }

    @Test
    fun customHueAndSurfaceTintAlterAccentAndCanvasColors() {
        val neutralCustom = ChitThemePreference(
            mode = ChitThemeMode.DARK,
            preset = ChitThemePreset.CUSTOM,
            customHue = 200f,
            surfaceTintStrength = 0f,
        )
        val vibrantCustom = neutralCustom.copy(
            customHue = 315f,
            surfaceTintStrength = 1f,
        )

        val neutralPalette = buildChitThemePalette(neutralCustom, systemIsDark = false)
        val vibrantPalette = buildChitThemePalette(vibrantCustom, systemIsDark = false)

        assertNotEquals(neutralPalette.accent, vibrantPalette.accent)
        assertNotEquals(neutralPalette.wallpaperBgTop, vibrantPalette.wallpaperBgTop)
        assertNotEquals(neutralPalette.glassCanvas, vibrantPalette.glassCanvas)
        assertTrue(ChitColorMath.formatHex(vibrantPalette.accent).startsWith("#"))
    }

    @Test
    fun preferenceNormalizationWrapsHueAndClampsTint() {
        val raw = ChitThemePreference(
            mode = ChitThemeMode.SYSTEM,
            preset = ChitThemePreset.CUSTOM,
            customHue = 735f,
            surfaceTintStrength = 2.4f,
        ).normalized()

        assertEquals(15f, raw.customHue, 0.01f)
        assertEquals(1f, raw.surfaceTintStrength, 0.001f)
        assertEquals("chai_gold", ChitThemePreset.fromKey("unknown_key").storageKey)
        assertEquals(ChitThemeMode.SYSTEM, ChitThemeMode.fromKey("invalid_mode"))
    }
}
