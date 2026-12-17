package org.wonderful.kernelmanager.ui.screens

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import org.wonderful.kernelmanager.ui.theme.ThemeColorSource
import org.wonderful.kernelmanager.ui.theme.ThemeConfig
import org.wonderful.kernelmanager.ui.theme.ThemeMode
import org.wonderful.kernelmanager.ui.theme.ThemePresets
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeDialog(
    config: ThemeConfig,
    onSetMode: (ThemeMode) -> Unit,
    onSetColorSource: (ThemeColorSource) -> Unit,
    onSetSeedColor: (Int, ThemeColorSource) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isDynamicActive = supportsDynamic && config.colorSource == ThemeColorSource.DYNAMIC

    val initialHsv = remember {
        FloatArray(3).also { AndroidColor.colorToHSV(config.seedColorArgb, it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.15f)) }
    var hexInput by remember { mutableStateOf(String.format("%06X", config.seedColorArgb and 0xFFFFFF)) }
    var hexError by remember { mutableStateOf(false) }

    // Keep sliders/hex in sync when user clicks a preset or Reset
    LaunchedEffect(config.seedColorArgb) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(config.seedColorArgb, hsv)
        val currentFromSliders = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)) and 0xFFFFFF
        if (currentFromSliders != (config.seedColorArgb and 0xFFFFFF)) {
            hue = hsv[0]
            sat = hsv[1]
            value = hsv[2].coerceAtLeast(0.15f)
        }
        val expectedHex = String.format("%06X", config.seedColorArgb and 0xFFFFFF)
        if (!hexInput.equals(expectedHex, ignoreCase = true)) {
            hexInput = expectedHex
            hexError = false
        }
    }

    fun applyHsv(h: Float, s: Float, v: Float) {
        hue = h
        sat = s
        value = v
        val argb = AndroidColor.HSVToColor(floatArrayOf(h, s, v))
        hexInput = String.format("%06X", argb and 0xFFFFFF)
        hexError = false
        onSetSeedColor(argb, ThemeColorSource.CUSTOM)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Appearance & Theme",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Mode selector (System / White / Dark / AMOLED)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Theme mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val modeIcons = mapOf(
                            ThemeMode.SYSTEM to Icons.Rounded.BrightnessAuto,
                            ThemeMode.LIGHT to Icons.Rounded.LightMode,
                            ThemeMode.DARK to Icons.Rounded.DarkMode,
                            ThemeMode.AMOLED to Icons.Rounded.Contrast,
                        )
                        for (mode in ThemeMode.entries) {
                            val selected = config.mode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSetMode(mode) },
                                label = { Text(mode.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = modeIcons.getValue(mode),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }

                // 2. Dynamic Material You toggle (Android 12+)
                if (supportsDynamic) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetColorSource(
                                        if (isDynamicActive) ThemeColorSource.PRESET else ThemeColorSource.DYNAMIC,
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Wallpaper color (Material You)",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = if (config.mode == ThemeMode.AMOLED) {
                                        "Follows wallpaper accent on pure black AMOLED surfaces"
                                    } else {
                                        "Automatically adapts to your system wallpaper"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = isDynamicActive,
                                onCheckedChange = { useDynamic ->
                                    onSetColorSource(
                                        if (useDynamic) ThemeColorSource.DYNAMIC else ThemeColorSource.PRESET,
                                    )
                                },
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 3. Curated color presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Color presets",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (!isDynamicActive) {
                            Text(
                                text = ThemePresets.nameForSeed(config.seedColorArgb) ?: ThemeConfig.formatHex(config.seedColorArgb),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        for (preset in ThemePresets.all) {
                            val selected = !isDynamicActive &&
                                (config.seedColorArgb and 0xFFFFFF) == (preset.argb and 0xFFFFFF)
                            ColorSwatchCircle(
                                argb = preset.argb,
                                selected = selected,
                                onClick = { onSetSeedColor(preset.argb, ThemeColorSource.PRESET) },
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 4. Custom Any-Color picker (Hue / Saturation / Brightness + #RRGGBB Hex)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Any color (custom)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(config.seedColorArgb or 0xFF000000.toInt()))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                            )
                            Text(
                                text = ThemeConfig.formatHex(config.seedColorArgb),
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Hue bar + slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Hue", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${hue.roundToInt()}°",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        RainbowGradientBar(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                        )
                        Slider(
                            value = hue,
                            onValueChange = { applyHsv(it, sat, value) },
                            valueRange = 0f..360f,
                        )
                    }

                    // Saturation slider
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Saturation", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${(sat * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Slider(
                            value = sat,
                            onValueChange = { applyHsv(hue, it, value) },
                            valueRange = 0f..1f,
                        )
                    }

                    // Brightness slider
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Brightness", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${(value * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Slider(
                            value = value,
                            onValueChange = { applyHsv(hue, sat, it) },
                            valueRange = 0.15f..1f,
                        )
                    }

                    // Hex input (#RRGGBB)
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().removePrefix("#").filter { it in "0123456789ABCDEF" }.take(6)
                            hexInput = clean
                            if (clean.length == 6) {
                                val parsed = clean.toIntOrNull(16)
                                if (parsed != null) {
                                    hexError = false
                                    onSetSeedColor(0xFF000000.toInt() or parsed, ThemeColorSource.CUSTOM)
                                } else {
                                    hexError = true
                                }
                            } else {
                                hexError = clean.isNotEmpty()
                            }
                        },
                        label = { Text("Hex color") },
                        prefix = { Text("#", fontFamily = FontFamily.Monospace) },
                        singleLine = true,
                        isError = hexError,
                        supportingText = if (hexError) {
                            { Text("Enter 6 hex digits (e.g. 0061A4 or FF4081)") }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // 5. Live M3 palette preview strip
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PalettePreviewChip(
                            label = "Primary",
                            bg = MaterialTheme.colorScheme.primary,
                            fg = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        PalettePreviewChip(
                            label = "Container",
                            bg = MaterialTheme.colorScheme.primaryContainer,
                            fg = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        PalettePreviewChip(
                            label = "Secondary",
                            bg = MaterialTheme.colorScheme.secondaryContainer,
                            fg = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        },
        dismissButton = {
            TextButton(onClick = onReset) { Text("Reset") }
        },
    )
}

@Composable
private fun ColorSwatchCircle(
    argb: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val fill = Color(argb or 0xFF000000.toInt())
    val checkTint = if (ColorUtils.calculateLuminance(argb) > 0.45) Color(0xFF111318) else Color.White
    val ringColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = ringColor,
                shape = CircleShape,
            )
            .padding(if (selected) 3.dp else 1.dp)
            .clip(CircleShape)
            .background(fill)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = checkTint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun RainbowGradientBar(modifier: Modifier = Modifier) {
    val brush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFFF0000),
                Color(0xFFFFFF00),
                Color(0xFF00FF00),
                Color(0xFF00FFFF),
                Color(0xFF0000FF),
                Color(0xFFFF00FF),
                Color(0xFFFF0000),
            ),
        )
    }
    Canvas(modifier = modifier) {
        drawRect(brush = brush)
    }
}

@Composable
private fun PalettePreviewChip(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(bg)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
        )
    }
}
