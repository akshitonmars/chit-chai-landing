package com.chitchai.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.ChitColorMath
import com.chitchai.app.data.ChitThemeMode
import com.chitchai.app.data.ChitThemePreset
import com.chitchai.app.data.ChitThemeStore
import com.chitchai.app.ui.components.ChitChaiLogoMark
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitOnAccent
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.LocalChitPalette
import com.chitchai.app.ui.theme.buildChitThemePalette
import com.chitchai.app.ui.theme.chitFrostedGlass
import kotlin.math.roundToInt

/**
 * Appearance, Dark Theme, and Custom Studio Theme selector inside Settings.
 * Updates all UI chrome, wallpapers, liquid glass rims, system bars, and splash screen dynamically.
 */
@Composable
fun ThemeSettingsSection(
    onPreviewSplash: () -> Unit,
) {
    val context = LocalContext.current
    val preference by ChitThemeStore.preference.collectAsState()
    val palette = LocalChitPalette.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "APPEARANCE & THEME",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            ),
            color = ChitAccentText,
        )

        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.rowFillTop)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ChitAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (palette.isDark) Icons.Rounded.DarkMode else Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = ChitAccentText,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Theme Mode & Custom Palette",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                        color = ChitTextPrimary,
                    )
                    Text(
                        text = buildString {
                            append(preference.mode.label)
                            append(" · ")
                            append(preference.preset.label)
                            append(" (${ChitColorMath.formatHex(palette.accent)})")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ChitTextSecondary,
                    )
                }
            }

            // 3-way Theme Mode Segmented Control: System / Light / Dark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .border(1.dp, ChitBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ChitThemeMode.entries.forEach { mode ->
                    val selected = preference.mode == mode
                    val modeIcon: ImageVector = when (mode) {
                        ChitThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                        ChitThemeMode.LIGHT -> Icons.Rounded.LightMode
                        ChitThemeMode.DARK -> Icons.Rounded.DarkMode
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (selected) {
                                    Modifier.chitFrostedGlass(
                                        shape = RoundedCornerShape(12.dp),
                                        accentFill = true,
                                        elevation = 3.dp,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clickable {
                                ChitThemeStore.updatePreference(context) { it.copy(mode = mode) }
                            }
                            .padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = mode.label,
                            tint = if (selected) ChitOnAccent else ChitTextSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) ChitOnAccent else ChitTextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Theme Presets Carousel + Custom Studio
            Text(
                text = "ACCENT & STUDIO PRESET",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = ChitAccentText,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ChitThemePreset.entries.forEach { preset ->
                    val selected = preference.preset == preset
                    val swatchPalette = buildChitThemePalette(
                        preference = preference.copy(preset = preset),
                        systemIsDark = palette.isDark,
                    )
                    Column(
                        modifier = Modifier
                            .width(86.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) palette.surfaceElevated else palette.surface.copy(alpha = 0.72f),
                            )
                            .border(
                                width = if (selected) 1.6.dp else 0.9.dp,
                                color = if (selected) ChitAccent else ChitBorderSubtle,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable {
                                ChitThemeStore.updatePreference(context) { curr ->
                                    if (preset == ChitThemePreset.CUSTOM && curr.preset != ChitThemePreset.CUSTOM) {
                                        curr.copy(preset = ChitThemePreset.CUSTOM)
                                    } else {
                                        curr.copy(preset = preset)
                                    }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (preset == ChitThemePreset.CUSTOM) {
                                        Brush.sweepGradient(
                                            listOf(
                                                Color(0xFFFFCC00),
                                                Color(0xFF16A34A),
                                                Color(0xFF0EA5E9),
                                                Color(0xFF7C3AED),
                                                Color(0xFFE11D48),
                                                Color(0xFFFFCC00),
                                            ),
                                        )
                                    } else {
                                        Brush.linearGradient(
                                            listOf(swatchPalette.glassAccentTop, swatchPalette.accent),
                                        )
                                    },
                                )
                                .border(1.4.dp, palette.glassBorderNeutral, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected ${preset.label}",
                                    tint = swatchPalette.onAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else if (preset == ChitThemePreset.CUSTOM) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Custom color",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                            ),
                            color = if (selected) ChitTextPrimary else ChitTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Custom Accent Hue Slider (when Custom is active)
            AnimatedVisibility(visible = preference.preset == ChitThemePreset.CUSTOM) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface.copy(alpha = 0.85f))
                        .border(1.dp, ChitBorderSubtle, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Custom Accent Color",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ChitTextPrimary,
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ChitAccent)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = ChitColorMath.formatHex(palette.accent),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                ),
                                color = ChitOnAccent,
                            )
                        }
                    }

                    // Rainbow spectrum indicator bar
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                    ) {
                        val spectrum = (0..12).map { step ->
                            ChitColorMath.hslToColor(step * 30f, 0.90f, 0.52f)
                        }
                        drawRoundRect(
                            brush = Brush.horizontalGradient(spectrum),
                            cornerRadius = CornerRadius(size.height / 2f),
                        )
                    }

                    Slider(
                        value = preference.customHue,
                        onValueChange = { hue ->
                            ChitThemeStore.updatePreference(context) { curr ->
                                curr.copy(preset = ChitThemePreset.CUSTOM, customHue = hue)
                            }
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = ChitAccent,
                            activeTrackColor = ChitAccent,
                            inactiveTrackColor = ChitBorderStrong,
                        ),
                    )
                }
            }

            // Surface & Wallpaper Tint Strength Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface.copy(alpha = 0.82f))
                    .border(1.dp, ChitBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Backdrop & Wallpaper Tint",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ChitTextPrimary,
                    )
                    Text(
                        text = "${(preference.surfaceTintStrength * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChitAccentText,
                    )
                }
                Slider(
                    value = preference.surfaceTintStrength,
                    onValueChange = { strength ->
                        ChitThemeStore.updatePreference(context) { curr ->
                            curr.copy(surfaceTintStrength = strength)
                        }
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = ChitAccent,
                        activeTrackColor = ChitAccent,
                        inactiveTrackColor = ChitBorderStrong,
                    ),
                )
            }

            // Live Mini Splash + Chat Preview Card with instant "Preview Splash" trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.wallpaperBgTop)
                    .border(1.dp, ChitBorderSubtle, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Mini Splash preview tile
                Box(
                    modifier = Modifier
                        .size(width = 58.dp, height = 68.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.glassCanvas)
                        .border(1.dp, ChitAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(palette.auroraPrimary, Color.Transparent),
                                ),
                                CircleShape,
                            ),
                    )
                    ChitChaiLogoMark(size = 28.dp)
                }

                // Live incoming + outgoing message bubble preview
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .chitFrostedGlass(
                                shape = RoundedCornerShape(10.dp),
                                elevation = 1.dp,
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "Steaming chai ready!",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChitTextPrimary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.End)
                            .chitFrostedGlass(
                                shape = RoundedCornerShape(10.dp),
                                accentFill = true,
                                elevation = 2.dp,
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "Custom theme looks sharp",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ChitOnAccent,
                        )
                    }
                }

                // Play live full-screen Splash Screen preview
                Box(
                    modifier = Modifier
                        .chitFrostedGlass(
                            shape = CircleShape,
                            accentFill = true,
                            elevation = 4.dp,
                        )
                        .clip(CircleShape)
                        .clickable(onClick = onPreviewSplash)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Preview splash screen",
                            tint = ChitOnAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Splash",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChitOnAccent,
                        )
                    }
                }
            }
        }
    }
}
