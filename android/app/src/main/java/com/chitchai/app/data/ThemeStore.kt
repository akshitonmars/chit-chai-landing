package com.chitchai.app.data

import android.app.UiModeManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ChitThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    ;

    companion object {
        fun fromKey(key: String?): ChitThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

enum class ChitThemePreset(
    val storageKey: String,
    val label: String,
    val subtitle: String,
    val accentHex: String,
    val accentHue: Float,
    val accentSaturation: Float,
    val accentLightnessLight: Float,
    val accentLightnessDark: Float,
) {
    CHAI_GOLD(
        storageKey = "chai_gold",
        label = "Chai Gold",
        subtitle = "Signature saffron",
        accentHex = "#FFCC00",
        accentHue = 48f,
        accentSaturation = 1.0f,
        accentLightnessLight = 0.50f,
        accentLightnessDark = 0.52f,
    ),
    MATCHA_LEAF(
        storageKey = "matcha_leaf",
        label = "Matcha",
        subtitle = "Fresh botanical",
        accentHex = "#16A34A",
        accentHue = 142f,
        accentSaturation = 0.76f,
        accentLightnessLight = 0.38f,
        accentLightnessDark = 0.50f,
    ),
    MONSOON_BLUE(
        storageKey = "monsoon_blue",
        label = "Monsoon",
        subtitle = "Cobalt azure",
        accentHex = "#2563EB",
        accentHue = 221f,
        accentSaturation = 0.84f,
        accentLightnessLight = 0.53f,
        accentLightnessDark = 0.62f,
    ),
    ROSE_CARDAMOM(
        storageKey = "rose_cardamom",
        label = "Rose",
        subtitle = "Warm crimson",
        accentHex = "#E11D48",
        accentHue = 347f,
        accentSaturation = 0.80f,
        accentLightnessLight = 0.50f,
        accentLightnessDark = 0.62f,
    ),
    LAVENDER_DUSK(
        storageKey = "lavender_dusk",
        label = "Lavender",
        subtitle = "Royal violet",
        accentHex = "#7C3AED",
        accentHue = 262f,
        accentSaturation = 0.83f,
        accentLightnessLight = 0.58f,
        accentLightnessDark = 0.68f,
    ),
    TANGERINE_CHAI(
        storageKey = "tangerine_chai",
        label = "Tangerine",
        subtitle = "Spiced amber",
        accentHex = "#EA580C",
        accentHue = 21f,
        accentSaturation = 0.90f,
        accentLightnessLight = 0.48f,
        accentLightnessDark = 0.60f,
    ),
    CUSTOM(
        storageKey = "custom",
        label = "Custom",
        subtitle = "Your studio hue",
        accentHex = "#0EA5E9",
        accentHue = 199f,
        accentSaturation = 0.88f,
        accentLightnessLight = 0.48f,
        accentLightnessDark = 0.56f,
    ),
    ;

    companion object {
        fun fromKey(key: String?): ChitThemePreset =
            entries.firstOrNull { it.storageKey == key } ?: CHAI_GOLD
    }
}

data class ChitThemePreference(
    val mode: ChitThemeMode = ChitThemeMode.SYSTEM,
    val preset: ChitThemePreset = ChitThemePreset.CHAI_GOLD,
    val customHue: Float = 199f,
    val surfaceTintStrength: Float = 0.35f,
) {
    fun normalized(): ChitThemePreference = copy(
        customHue = ((customHue % 360f) + 360f) % 360f,
        surfaceTintStrength = surfaceTintStrength.coerceIn(0f, 1f),
    )

    fun effectiveHue(): Float = if (preset == ChitThemePreset.CUSTOM) {
        ((customHue % 360f) + 360f) % 360f
    } else {
        preset.accentHue
    }

    fun previewAccentColor(isDark: Boolean): Color {
        return if (preset == ChitThemePreset.CUSTOM) {
            val l = if (isDark) 0.56f else 0.48f
            ChitColorMath.hslToColor(effectiveHue(), 0.86f, l)
        } else {
            ChitColorMath.hslToColor(
                preset.accentHue,
                preset.accentSaturation,
                if (isDark) preset.accentLightnessDark else preset.accentLightnessLight,
            )
        }
    }
}

/**
 * Pure Kotlin color math helpers so palette derivations are deterministic and testable on the JVM
 * without relying on `android.graphics.Color`.
 */
object ChitColorMath {
    fun hslToColor(hue: Float, saturation: Float, lightness: Float, alpha: Float = 1f): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = l - c / 2f

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        return Color(
            red = (r1 + m).coerceIn(0f, 1f),
            green = (g1 + m).coerceIn(0f, 1f),
            blue = (b1 + m).coerceIn(0f, 1f),
            alpha = alpha.coerceIn(0f, 1f),
        )
    }

    fun blend(from: Color, to: Color, fraction: Float): Color {
        val t = fraction.coerceIn(0f, 1f)
        return Color(
            red = from.red + (to.red - from.red) * t,
            green = from.green + (to.green - from.green) * t,
            blue = from.blue + (to.blue - from.blue) * t,
            alpha = from.alpha + (to.alpha - from.alpha) * t,
        )
    }

    /** Relative sRGB luminance in [0, 1] per WCAG 2.x. */
    fun relativeLuminance(color: Color): Float {
        fun linearize(channel: Float): Float {
            return if (channel <= 0.03928f) {
                channel / 12.92f
            } else {
                Math.pow(((channel + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
            }
        }
        return 0.2126f * linearize(color.red) +
            0.7152f * linearize(color.green) +
            0.0722f * linearize(color.blue)
    }

    fun idealOnColor(background: Color): Color {
        // Luminance threshold ~0.34 gives crisp black text on saffron gold & bright lime/cyan,
        // and crisp white text on cobalt blue, crimson, violet, and deep emerald.
        return if (relativeLuminance(background) > 0.34f) {
            Color(0xFF0D0D0D)
        } else {
            Color(0xFFFFFFFF)
        }
    }

    fun formatHex(color: Color): String {
        val r = (color.red.coerceIn(0f, 1f) * 255f).roundToInt()
        val g = (color.green.coerceIn(0f, 1f) * 255f).roundToInt()
        val b = (color.blue.coerceIn(0f, 1f) * 255f).roundToInt()
        return "#%02X%02X%02X".format(r, g, b)
    }

    /** Exact hue extraction in [0, 360). */
    fun colorToHue(color: Color): Float {
        val r = color.red
        val g = color.green
        val b = color.blue
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        if (delta < 1e-4f) return 0f
        val raw = when (maxC) {
            r -> ((g - b) / delta) % 6f
            g -> (b - r) / delta + 2f
            else -> (r - g) / delta + 4f
        }
        return ((raw * 60f) % 360f + 360f) % 360f
    }
}

object ChitThemeStore {
    private const val PREFS_NAME = "chit_chai_theme_prefs"
    private const val KEY_MODE = "theme_mode"
    private const val KEY_PRESET = "theme_preset"
    private const val KEY_CUSTOM_HUE = "custom_hue"
    private const val KEY_TINT_STRENGTH = "surface_tint_strength"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _preference = MutableStateFlow(ChitThemePreference())
    val preference: StateFlow<ChitThemePreference> = _preference.asStateFlow()

    fun init(context: Context): ChitThemePreference {
        val sharedPrefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sharedPrefs
        val loaded = readFromPrefs(sharedPrefs)
        _preference.value = loaded
        applySystemNightMode(context, loaded.mode)
        return loaded
    }

    fun updatePreference(
        context: Context,
        transform: (ChitThemePreference) -> ChitThemePreference,
    ): ChitThemePreference {
        val sharedPrefs = prefs
            ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .also { prefs = it }
        val updated = transform(_preference.value).normalized()
        _preference.value = updated
        sharedPrefs.edit()
            .putString(KEY_MODE, updated.mode.storageKey)
            .putString(KEY_PRESET, updated.preset.storageKey)
            .putFloat(KEY_CUSTOM_HUE, updated.customHue)
            .putFloat(KEY_TINT_STRENGTH, updated.surfaceTintStrength)
            .apply()
        applySystemNightMode(context, updated.mode)
        return updated
    }

    fun applySystemNightMode(context: Context, mode: ChitThemeMode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val uiModeManager = context.getSystemService(UiModeManager::class.java)
            if (uiModeManager != null) {
                val nightMode = when (mode) {
                    ChitThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                    ChitThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                    ChitThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                }
                runCatching { uiModeManager.setApplicationNightMode(nightMode) }
            }
        }
    }

    private fun readFromPrefs(sharedPrefs: SharedPreferences): ChitThemePreference {
        val mode = ChitThemeMode.fromKey(sharedPrefs.getString(KEY_MODE, null))
        val preset = ChitThemePreset.fromKey(sharedPrefs.getString(KEY_PRESET, null))
        val hue = sharedPrefs.getFloat(KEY_CUSTOM_HUE, 199f)
        val tint = sharedPrefs.getFloat(KEY_TINT_STRENGTH, 0.35f)
        return ChitThemePreference(
            mode = mode,
            preset = preset,
            customHue = hue,
            surfaceTintStrength = tint,
        ).normalized()
    }
}
