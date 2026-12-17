package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.ChipSelector
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SettingTips
import org.wonderful.kernelmanager.ui.components.SliderSettingRow
import org.wonderful.kernelmanager.ui.components.SwitchSettingRow
import org.wonderful.kernelmanager.ui.components.TonalCard
import kotlin.math.roundToInt

private val hbmOptions = listOf(
    "0" to "Off",
    "1" to "On (IRC)",
    "2" to "Max (No-IRC)",
)

private val aclOptions = listOf(
    "0" to "Off",
    "1" to "Low",
    "2" to "Medium",
    "3" to "High",
)

private val animScalePresets = listOf(
    "Off" to "0",
    "0.5x" to "0.5",
    "1.0x" to "1",
    "1.5x" to "1.5",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisplayScreen(
    state: MainUiState,
    onApplySysfs: (path: String, value: String, label: String?) -> Unit,
    onApplyAndroidSetting: (namespace: String, key: String, value: String?, label: String) -> Unit,
) {
    val hw = state.profile ?: return
    val dc = hw.displayControl
    val live = state.snapshot?.display
    val dev = hw.deviceInfo
    val androidDisp = state.androidDisplay

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Live Display Summary
        item(key = "disp_summary") {
            SectionHeader(
                title = "Display panel",
                icon = Icons.Rounded.DisplaySettings,
                tip = SettingTips.displayPanel,
            )
        }
        item(key = "disp_card") {
            TonalCard {
                InfoKeyValueRow("Active mode", dev.displaySummary, monospace = true)
                live?.refreshRateHz?.let { hz ->
                    InfoKeyValueRow(
                        label = "Live panel refresh",
                        value = "$hz Hz",
                        monospace = true,
                        valueColor = MaterialTheme.colorScheme.primary,
                    )
                }
                dev.displayModes?.let { InfoKeyValueRow("Supported rates", it, monospace = true) }
                InfoKeyValueRow("Color gamut", if (dev.wideColorGamut) "Display P3" else "sRGB")
            }
        }

        // Hardware Panel Controls (Pixel / Tensor gs_panel & Samsung backlight sysfs)
        if (dc.hasPanelControls) {
            item(key = "panel_hw_hdr") {
                SectionHeader(
                    title = "Hardware panel controls",
                    icon = Icons.Rounded.BrightnessHigh,
                    tip = SettingTips.displayPanel,
                )
            }
            item(key = "panel_hw_card") {
                TonalCard {
                    val blDir = dc.backlightDir
                    val panelDir = dc.panelDir

                    if (dc.hasHbmMode && blDir != null) {
                        val curHbm = live?.hbmMode?.toString()
                        LabeledChipRow(
                            label = "High Brightness Mode (HBM)",
                            selectedKey = curHbm,
                            options = hbmOptions,
                            enabled = state.hasRoot,
                            onSelect = { v, lbl ->
                                onApplySysfs("$blDir/hbm_mode", v, "HBM ($lbl)")
                            },
                        )
                    }

                    if (dc.hasDimmingOn && blDir != null && live?.dimmingOn != null) {
                        SwitchSettingRow(
                            title = "Smooth brightness dimming",
                            subtitle = "Gradual hardware brightness ramping between levels",
                            checked = live.dimmingOn,
                            enabled = state.hasRoot,
                            onCheckedChange = { on ->
                                onApplySysfs("$blDir/dimming_on", if (on) "1" else "0", "panel dimming")
                            },
                        )
                    }

                    if (dc.hasAclMode && blDir != null) {
                        LabeledChipRow(
                            label = "OLED ACL power saving",
                            selectedKey = live?.aclMode?.toString(),
                            options = aclOptions,
                            enabled = state.hasRoot,
                            onSelect = { v, lbl ->
                                onApplySysfs("$blDir/acl_mode", v, "OLED ACL ($lbl)")
                            },
                        )
                    }

                    if (dc.hasCabcMode && blDir != null) {
                        ChipSelector(
                            label = "CABC backlight mode",
                            selected = live?.cabcMode?.toString(),
                            options = listOf("0", "1", "2", "3"),
                            enabled = state.hasRoot,
                            showCurrentValue = true,
                            onSelected = { onApplySysfs("$blDir/cabc_mode", it, "CABC mode") },
                        )
                    }

                    if (dc.hasMinVrefresh && panelDir != null) {
                        HorizontalDivider()
                        ChipSelector(
                            label = "Panel min refresh floor (Hz, 0 = LTPO auto)",
                            selected = live?.minVrefreshHz?.toString(),
                            options = listOf("0", "1", "30", "60", "90", "120"),
                            enabled = state.hasRoot,
                            showCurrentValue = true,
                            onSelected = { onApplySysfs("$panelDir/min_vrefresh", it, "panel min_vrefresh") },
                        )
                    }
                }
            }
        }

        // KCAL Color Calibration (Snapdragon / KCAL-patched kernels)
        dc.kcalDir?.let { kdir ->
            item(key = "kcal_hdr") {
                SectionHeader(title = "KCAL color calibration", icon = Icons.Rounded.ColorLens)
            }
            item(key = "kcal_card") {
                TonalCard {
                    live?.kcalEnabled?.let { enabled ->
                        SwitchSettingRow(
                            title = "Enable KCAL color control",
                            checked = enabled,
                            enabled = state.hasRoot,
                            onCheckedChange = {
                                onApplySysfs("$kdir/kcal_enable", if (it) "1" else "0", "KCAL")
                            },
                        )
                    }
                    val rInit = (live?.kcalR ?: 256).coerceIn(35, 256)
                    val gInit = (live?.kcalG ?: 256).coerceIn(35, 256)
                    val bInit = (live?.kcalB ?: 256).coerceIn(35, 256)
                    var rVal by remember(rInit) { mutableFloatStateOf(rInit.toFloat()) }
                    var gVal by remember(gInit) { mutableFloatStateOf(gInit.toFloat()) }
                    var bVal by remember(bInit) { mutableFloatStateOf(bInit.toFloat()) }
                    val commitRgb = {
                        onApplySysfs("$kdir/kcal", "${rVal.roundToInt()} ${gVal.roundToInt()} ${bVal.roundToInt()}", "KCAL RGB")
                    }
                    SliderSettingRow("Red gain", "${rVal.roundToInt()}", rVal, 35f..256f, 0, state.hasRoot, onValueChange = { rVal = it }, onValueChangeFinished = commitRgb)
                    SliderSettingRow("Green gain", "${gVal.roundToInt()}", gVal, 35f..256f, 0, state.hasRoot, onValueChange = { gVal = it }, onValueChangeFinished = commitRgb)
                    SliderSettingRow("Blue gain", "${bVal.roundToInt()}", bVal, 35f..256f, 0, state.hasRoot, onValueChange = { bVal = it }, onValueChangeFinished = commitRgb)
                    live?.kcalSat?.let { cur ->
                        var v by remember(cur) { mutableFloatStateOf(cur.toFloat().coerceIn(224f, 383f)) }
                        SliderSettingRow("Saturation", "${v.roundToInt()}", v, 224f..383f, 0, state.hasRoot, onValueChange = { v = it }) {
                            onApplySysfs("$kdir/kcal_sat", v.roundToInt().toString(), "KCAL saturation")
                        }
                    }
                    live?.kcalCont?.let { cur ->
                        var v by remember(cur) { mutableFloatStateOf(cur.toFloat().coerceIn(128f, 383f)) }
                        SliderSettingRow("Contrast", "${v.roundToInt()}", v, 128f..383f, 0, state.hasRoot, onValueChange = { v = it }) {
                            onApplySysfs("$kdir/kcal_cont", v.roundToInt().toString(), "KCAL contrast")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onApplySysfs("$kdir/kcal", "256 256 256", "KCAL RGB reset")
                            onApplySysfs("$kdir/kcal_sat", "255", null)
                            onApplySysfs("$kdir/kcal_cont", "255", null)
                        },
                        enabled = state.hasRoot,
                    ) {
                        Text("Reset KCAL to stock")
                    }
                }
            }
        }

        // Samsung mDNIe (Exynos devices)
        dc.mdnieDir?.let { mdir ->
            item(key = "mdnie_hdr") {
                SectionHeader(title = "Samsung mDNIe", icon = Icons.Rounded.ColorLens)
            }
            item(key = "mdnie_card") {
                TonalCard {
                    LabeledChipRow(
                        label = "Color mode",
                        selectedKey = live?.mdnieMode?.toString(),
                        options = listOf("0" to "Dynamic", "1" to "Standard", "2" to "Natural", "3" to "Cinema", "4" to "Adaptive"),
                        enabled = state.hasRoot,
                        onSelect = { v, lbl -> onApplySysfs("$mdir/mode", v, "mDNIe ($lbl)") },
                    )
                }
            }
        }

        // Universal Android Refresh Rate Overrides
        item(key = "rr_hdr") {
            SectionHeader(title = "Refresh rate limits", icon = Icons.Rounded.Speed)
        }
        item(key = "rr_card") {
            TonalCard {
                val rrOptions = listOf("Auto" to null, "60 Hz" to "60.0", "90 Hz" to "90.0", "120 Hz" to "120.0")
                val minCur = androidDisp.minRefreshRate?.roundToInt()?.takeIf { it > 0 }?.let { "$it.0" }
                val peakCur = androidDisp.peakRefreshRate?.roundToInt()?.takeIf { it > 0 }?.let { "$it.0" }

                Text("Minimum refresh rate", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for ((label, v) in rrOptions) {
                        FilterChip(
                            selected = v == minCur,
                            enabled = state.hasRoot,
                            onClick = { onApplyAndroidSetting("system", "min_refresh_rate", v, "min refresh rate ($label)") },
                            label = { Text(label) },
                        )
                    }
                }
                HorizontalDivider()
                Text("Peak refresh rate", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for ((label, v) in rrOptions) {
                        FilterChip(
                            selected = v == peakCur,
                            enabled = state.hasRoot,
                            onClick = { onApplyAndroidSetting("system", "peak_refresh_rate", v, "peak refresh rate ($label)") },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }

        // Animation Speed Scales (makes UI feel dramatically snappier)
        item(key = "anim_hdr") {
            SectionHeader(title = "UI animation speed", icon = Icons.Rounded.Animation)
        }
        item(key = "anim_card") {
            TonalCard {
                val curScale = androidDisp.windowAnimScale ?: 1f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Window / transition / animator scale",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${curScale}x",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for ((label, scaleVal) in animScalePresets) {
                        val selected = kotlin.math.abs(curScale - (scaleVal.toFloatOrNull() ?: 1f)) < 0.05f
                        FilterChip(
                            selected = selected,
                            enabled = state.hasRoot,
                            onClick = {
                                onApplyAndroidSetting("global", "window_animation_scale", scaleVal, "animation scale ($label)")
                                onApplyAndroidSetting("global", "transition_animation_scale", scaleVal, "transition scale ($label)")
                                onApplyAndroidSetting("global", "animator_duration_scale", scaleVal, "animator scale ($label)")
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LabeledChipRow(
    label: String,
    selectedKey: String?,
    options: List<Pair<String, String>>,
    enabled: Boolean,
    onSelect: (value: String, display: String) -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for ((value, display) in options) {
            FilterChip(
                selected = selectedKey == value,
                enabled = enabled,
                onClick = { onSelect(value, display) },
                label = { Text(display) },
            )
        }
    }
}
