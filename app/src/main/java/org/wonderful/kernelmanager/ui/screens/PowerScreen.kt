package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.wonderful.kernelmanager.data.SystemDiagnostics
import org.wonderful.kernelmanager.data.WakeupSourceEntry
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.ChipSelector
import org.wonderful.kernelmanager.ui.components.ExpandableSectionCard
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.components.InfoTipButton
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SettingTips
import org.wonderful.kernelmanager.ui.components.SliderSettingRow
import org.wonderful.kernelmanager.ui.components.StatusPill
import org.wonderful.kernelmanager.ui.components.SwitchSettingRow
import org.wonderful.kernelmanager.ui.components.TonalCard
import kotlin.math.abs
import kotlin.math.roundToInt

private data class ChargePreset(val label: String, val ma: Int)

private val chargeSpeedPresets = listOf(
    ChargePreset("Stock", 0),
    ChargePreset("~5 W", 1200),
    ChargePreset("~10 W", 2300),
    ChargePreset("~15 W", 3400),
    ChargePreset("~20 W", 4600),
    ChargePreset("~25 W", 5800),
    ChargePreset("~30 W", 6900),
)

private val chargeVoltagePresets = listOf(
    "Stock" to 0,
    "4100 mV" to 4100,
    "4200 mV" to 4200,
    "4300 mV" to 4300,
    "4350 mV" to 4350,
    "4400 mV" to 4400,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowerScreen(
    state: MainUiState,
    onApplySysfs: (path: String, value: String, label: String?, persist: Boolean) -> Unit,
) {
    val hw = state.profile ?: return
    val snap = state.snapshot
    val batHealth = hw.batteryHealth
    val ufs = hw.ufsHealth

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Live Battery & USB-PD Power
        snap?.battery?.let { bat ->
            item {
                SectionHeader(
                    title = "Live Battery & Power",
                    icon = Icons.Rounded.BatteryChargingFull,
                )
            }
            item {
                TonalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "${bat.capacityPct}%",
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            Text(
                                text = "${bat.status} • ${batHealth.pluggedType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val wattsStr = if (abs(bat.powerWatts) >= 0.05f) {
                            String.format("%+.2f W", bat.powerWatts)
                        } else {
                            "0.00 W"
                        }
                        StatusPill(
                            label = wattsStr,
                            active = bat.status.equals("Charging", ignoreCase = true) ||
                                bat.bypassCharging ||
                                bat.genericSuspended == true,
                            icon = Icons.Rounded.Bolt,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (bat.capacityPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    InfoKeyValueRow(
                        label = "Battery temperature",
                        value = String.format("%.1f °C", bat.tempC),
                        valueColor = thermalColor(bat.tempC),
                        monospace = true,
                    )
                    InfoKeyValueRow(
                        label = "Battery voltage",
                        value = if (bat.voltageMv > 0) "${bat.voltageMv} mV" else "--",
                        monospace = true,
                    )
                    InfoKeyValueRow(
                        label = "Battery current",
                        value = "${bat.currentMa} mA",
                        monospace = true,
                    )

                    val hasAdapter = bat.adapterType != null || bat.adapterVoltageMv != null || bat.adapterMaxWatts != null
                    if (hasAdapter) {
                        HorizontalDivider()
                        Text(
                            text = "USB-PD / Adapter Telemetry",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        bat.adapterType?.let {
                            InfoKeyValueRow("Charging protocol", it)
                        }
                        if (bat.adapterVoltageMv != null || bat.adapterCurrentMa != null) {
                            val vStr = bat.adapterVoltageMv?.let { String.format("%.2f V", it / 1000f) } ?: "--"
                            val aStr = bat.adapterCurrentMa?.let { String.format("%.2f A", it / 1000f) } ?: "--"
                            val liveAdapterW = if (bat.adapterVoltageMv != null && bat.adapterCurrentMa != null) {
                                String.format(" (%.1f W)", (bat.adapterVoltageMv / 1000f) * (bat.adapterCurrentMa / 1000f))
                            } else {
                                ""
                            }
                            InfoKeyValueRow("Adapter live", "$vStr • $aStr$liveAdapterW", monospace = true)
                        }
                        bat.adapterMaxWatts?.let {
                            InfoKeyValueRow("Negotiated max", String.format("%.1f W", it), monospace = true)
                        }
                    }
                }
            }
        }

        // Hardware Power Rails (Tensor ODPM)
        snap?.odpmPower?.takeIf { it.rails.isNotEmpty() }?.let { odpm ->
            item {
                SectionHeader(
                    title = "Hardware Power Rails (ODPM)",
                    icon = Icons.Rounded.Speed,
                    tip = SettingTips.odpmRails,
                )
            }
            item {
                TonalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = String.format("%.2f W", odpm.totalMw / 1000f),
                                style = MaterialTheme.typography.headlineSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Live PMIC energy counter delta (per-rail mW)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(
                            label = "${odpm.rails.size} rails",
                            active = true,
                            icon = Icons.Rounded.Bolt,
                        )
                    }
                    HorizontalDivider()
                    val maxRailMw = odpm.rails.maxOfOrNull { it.powerMw }?.coerceAtLeast(100f) ?: 100f
                    for (rail in odpm.rails.sortedByDescending { it.powerMw }) {
                        val frac = (rail.powerMw / maxRailMw).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = rail.label,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = if (rail.powerMw >= 1000f) {
                                        String.format("%.2f W", rail.powerMw / 1000f)
                                    } else {
                                        String.format("%.0f mW", rail.powerMw)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (rail.powerMw >= 1000f) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // Charging Controls
        val cdir = hw.charger.chargerDir
        val hasWonderfulChargerControl = cdir != null && (
            hw.charger.hasBypassCharging ||
                hw.charger.hasChargeCurrentLimit ||
                hw.charger.hasChargeVoltageLimit ||
                hw.charger.hasChargeStopLevel
            )
        val hasGenericSuspend = !hw.charger.hasBypassCharging && hw.charger.genericSuspendPath != null
        val hasFallbackCurrentLimit = !hw.charger.hasChargeCurrentLimit && hw.charger.fallbackCurrentLimitPath != null
        val hasAnyChargerControl = hasWonderfulChargerControl || hasGenericSuspend || hasFallbackCurrentLimit
        item {
            SectionHeader(
                title = "Charging Controls",
                icon = Icons.Rounded.Bolt,
                tip = SettingTips.chargePowerLimit,
            )
        }
        item {
            TonalCard {
                if (!hasAnyChargerControl) {
                    Text(
                        text = if (!state.hasRoot) {
                            "Root access is required to inspect and control hardware charging limits."
                        } else {
                            "No writable charger control sysfs nodes were detected on this kernel."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    if (hasWonderfulChargerControl && cdir != null) {
                        val dir = cdir
                        if (hw.charger.hasBypassCharging) {
                            SwitchSettingRow(
                                title = "Hardware bypass charging",
                                subtitle = "Stops battery charging while keeping the USB buck active so the adapter powers the phone directly without heating the battery",
                                checked = snap?.battery?.bypassCharging == true,
                                enabled = state.hasRoot,
                                tip = SettingTips.bypassCharging,
                                onCheckedChange = { enabled ->
                                    onApplySysfs(
                                        "$dir/bypass_charging",
                                        if (enabled) "1" else "0",
                                        "bypass charging",
                                        true,
                                    )
                                },
                            )
                        }

                        if (hw.charger.hasChargeCurrentLimit) {
                            HorizontalDivider()
                            val curLimitMa = snap?.battery?.chargeCurrentLimitMa ?: 0
                            val approxW = if (curLimitMa > 0) String.format("~%.1f W", (curLimitMa / 1000f) * 4.35f) else "Stock (max)"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Charging speed / wattage limit",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    InfoTipButton(tip = SettingTips.chargePowerLimit)
                                }
                                Text(
                                    text = if (curLimitMa > 0) "$curLimitMa mA ($approxW)" else "Stock",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                for (preset in chargeSpeedPresets) {
                                    val selected = if (preset.ma == 0) {
                                        curLimitMa == 0
                                    } else {
                                        abs(curLimitMa - preset.ma) <= 150
                                    }
                                    FilterChip(
                                        selected = selected,
                                        enabled = state.hasRoot,
                                        onClick = {
                                            onApplySysfs(
                                                "$dir/charge_current_limit_ma",
                                                preset.ma.toString(),
                                                "charge limit (${preset.label})",
                                                true,
                                            )
                                        },
                                        label = { Text(preset.label) },
                                    )
                                }
                            }

                            var sliderMa by remember(curLimitMa) {
                                mutableFloatStateOf(if (curLimitMa in 500..8500) curLimitMa.toFloat() else 8500f)
                            }
                            SliderSettingRow(
                                title = "Fine current cap",
                                valueLabel = if (sliderMa >= 8500f && curLimitMa == 0) {
                                    "Stock"
                                } else {
                                    "${sliderMa.roundToInt()} mA (~${String.format("%.1f", (sliderMa / 1000f) * 4.35f)} W)"
                                },
                                value = sliderMa,
                                valueRange = 500f..8500f,
                                steps = 31,
                                enabled = state.hasRoot,
                                onValueChange = { sliderMa = (it / 250f).roundToInt() * 250f },
                                onValueChangeFinished = {
                                    val target = sliderMa.roundToInt()
                                    val writeVal = if (target >= 8500) 0 else target
                                    onApplySysfs(
                                        "$dir/charge_current_limit_ma",
                                        writeVal.toString(),
                                        if (writeVal == 0) "charge limit (Stock)" else "charge limit ($writeVal mA)",
                                        true,
                                    )
                                },
                            )
                        }

                        if (hw.charger.hasChargeVoltageLimit) {
                            HorizontalDivider()
                            val curFv = snap?.battery?.chargeVoltageLimitMv ?: 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Max charge voltage ceiling",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    InfoTipButton(tip = SettingTips.chargeVoltageLimit)
                                }
                                Text(
                                    text = if (curFv > 0) "$curFv mV" else "Stock",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                for ((label, mv) in chargeVoltagePresets) {
                                    FilterChip(
                                        selected = curFv == mv,
                                        enabled = state.hasRoot,
                                        onClick = {
                                            onApplySysfs(
                                                "$dir/charge_voltage_limit_mv",
                                                mv.toString(),
                                                "charge voltage ($label)",
                                                true,
                                            )
                                        },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }

                        if (hw.charger.hasChargeStopLevel) {
                            HorizontalDivider()
                            val curStop = (snap?.battery?.chargeStopLevel ?: 100).coerceIn(50, 100)
                            var stopVal by remember(curStop) { mutableFloatStateOf(curStop.toFloat()) }
                            SliderSettingRow(
                                title = "Charge stop level",
                                valueLabel = "${stopVal.roundToInt()}%",
                                value = stopVal,
                                valueRange = 50f..100f,
                                steps = 9,
                                enabled = state.hasRoot,
                                tip = SettingTips.chargeStopLevel,
                                onValueChange = { stopVal = (it / 5f).roundToInt() * 5f },
                                onValueChangeFinished = {
                                    val target = stopVal.roundToInt()
                                    val startLevel = (target - 5).coerceAtLeast(45)
                                    if (hw.charger.hasChargeStartLevel) {
                                        onApplySysfs("$dir/charge_start_level", startLevel.toString(), null, true)
                                    }
                                    onApplySysfs("$dir/charge_stop_level", target.toString(), "charge stop level", true)
                                },
                            )
                        }
                    }

                    if (hasGenericSuspend) {
                        val suspendPath = hw.charger.genericSuspendPath!!
                        if (hasWonderfulChargerControl) HorizontalDivider()
                        SwitchSettingRow(
                            title = hw.charger.genericSuspendLabel ?: "Pause charging",
                            subtitle = "Suspends battery charging via stock power_supply sysfs while plugged in",
                            checked = snap?.battery?.genericSuspended == true,
                            enabled = state.hasRoot,
                            tip = SettingTips.bypassCharging,
                            onCheckedChange = { paused ->
                                val writeVal = if (hw.charger.genericSuspendInvert) {
                                    if (paused) "0" else "1"
                                } else {
                                    if (paused) "1" else "0"
                                }
                                onApplySysfs(suspendPath, writeVal, "charging suspend", false)
                            },
                        )
                    }

                    if (hasFallbackCurrentLimit) {
                        val limitPath = hw.charger.fallbackCurrentLimitPath!!
                        if (hasWonderfulChargerControl || hasGenericSuspend) HorizontalDivider()
                        val curFallbackMa = snap?.battery?.fallbackCurrentLimitMa
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Max charge current (stock sysfs)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = curFallbackMa?.let { "$it mA" } ?: "--",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        val stockPresets = listOf(500, 1000, 1500, 2000, 3000, 4500)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (ma in stockPresets) {
                                FilterChip(
                                    selected = curFallbackMa != null && abs(curFallbackMa - ma) <= 150,
                                    enabled = state.hasRoot,
                                    onClick = {
                                        onApplySysfs(
                                            limitPath,
                                            (ma * 1000).toString(),
                                            "charge current ($ma mA)",
                                            false,
                                        )
                                    },
                                    label = { Text("$ma mA") },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Battery Health Telemetry (works for root & non-root)
        item {
            SectionHeader(
                title = "Battery Health Telemetry",
                icon = Icons.Rounded.HealthAndSafety,
                tip = SettingTips.batteryHealth,
            )
        }
        item {
            TonalCard {
                batHealth.healthPercent?.let { pct ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Estimated cell health",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.titleMedium,
                            color = when {
                                pct >= 85 -> MaterialTheme.colorScheme.primary
                                pct >= 75 -> Color(0xFFFFB300)
                                else -> MaterialTheme.colorScheme.error
                            },
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (pct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                InfoKeyValueRow("Health status", batHealth.healthLabel, icon = Icons.Rounded.Favorite)
                batHealth.cycleCount?.let {
                    InfoKeyValueRow("Charge cycles", "$it cycles", monospace = true)
                }
                if (batHealth.fullCapacityMah != null || batHealth.designCapacityMah != null) {
                    val full = batHealth.fullCapacityMah?.let { "$it mAh" } ?: "--"
                    val design = batHealth.designCapacityMah?.let { "$it mAh" } ?: "--"
                    InfoKeyValueRow("Full / Design capacity", "$full / $design", monospace = true)
                }
                InfoKeyValueRow("Chemistry", batHealth.technology)
                batHealth.mfgDate?.let { InfoKeyValueRow("Manufacturing date", it, monospace = true) }
                batHealth.firstUsageDate?.let { InfoKeyValueRow("First usage date", it, monospace = true) }
                batHealth.resistanceMohm?.let { InfoKeyValueRow("Internal resistance", "$it mΩ", monospace = true) }
                if (!state.hasRoot && batHealth.designCapacityMah == null) {
                    Text(
                        text = "Grant root to unlock deep fuel-gauge telemetry (design vs full capacity, mfg date, internal resistance).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // UFS / Storage Health Telemetry
        item {
            SectionHeader(
                title = "UFS Storage Health",
                icon = Icons.Rounded.SdStorage,
                tip = SettingTips.ufsHealth,
            )
        }
        item {
            TonalCard {
                val storageFrac = if (ufs.storageTotalGb > 0f) {
                    (ufs.storageUsedGb / ufs.storageTotalGb).coerceIn(0f, 1f)
                } else {
                    0f
                }
                InfoKeyValueRow(
                    label = "Userdata usage",
                    value = String.format("%.1f / %.1f GB (%.0f%%)", ufs.storageUsedGb, ufs.storageTotalGb, storageFrac * 100f),
                    monospace = true,
                )
                LinearProgressIndicator(
                    progress = { storageFrac },
                    modifier = Modifier.fillMaxWidth(),
                )
                val hardwareLabel = listOfNotNull(ufs.vendor, ufs.model, ufs.revision?.let { "rev $it" })
                    .joinToString(" ")
                    .takeIf { it.isNotBlank() }
                hardwareLabel?.let { InfoKeyValueRow("Flash chip", it) }
                ufs.specVersion?.let { InfoKeyValueRow("UFS spec", it, monospace = true) }
                ufs.gearInfo?.let { InfoKeyValueRow("Link gear / lanes", it, icon = Icons.Rounded.Speed, monospace = true) }
                ufs.lifeTimeA?.let { InfoKeyValueRow("Life Time A (SLC/MLC)", it) }
                ufs.lifeTimeB?.let { InfoKeyValueRow("Life Time B (TLC/QLC)", it) }
                ufs.preEolInfo?.let { eol ->
                    val warn = eol.startsWith("Warning") || eol.startsWith("Urgent")
                    InfoKeyValueRow(
                        label = "Pre-EOL reserve",
                        value = eol,
                        valueColor = if (warn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (!state.hasRoot && ufs.lifeTimeA == null) {
                    Text(
                        text = "UFS NAND wear descriptors (Life Time A/B & Pre-EOL) require root access.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Hardware LEDs & Torch
        if (hw.leds.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Hardware LEDs & Torch",
                    icon = Icons.Rounded.FlashlightOn,
                    tip = SettingTips.ledsControl,
                )
            }
            item {
                TonalCard {
                    hw.leds.forEachIndexed { idx, led ->
                        if (idx > 0) HorizontalDivider()
                        val live = snap?.leds?.get(led.name)
                        val curBr = (live?.brightness ?: 0).coerceIn(0, led.maxBrightness)
                        var brVal by remember(led.name, curBr) { mutableFloatStateOf(curBr.toFloat()) }

                        SliderSettingRow(
                            title = led.label,
                            valueLabel = "${brVal.roundToInt()} / ${led.maxBrightness}",
                            value = brVal,
                            valueRange = 0f..led.maxBrightness.toFloat(),
                            steps = 0,
                            enabled = state.hasRoot,
                            onValueChange = { brVal = it },
                            onValueChangeFinished = {
                                onApplySysfs(
                                    "${led.basePath}/brightness",
                                    brVal.roundToInt().toString(),
                                    led.label,
                                    false,
                                )
                            },
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    brVal = 0f
                                    onApplySysfs("${led.basePath}/brightness", "0", "${led.label} off", false)
                                },
                                enabled = state.hasRoot,
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text("Off")
                            }
                            OutlinedButton(
                                onClick = {
                                    val half = (led.maxBrightness / 2).coerceAtLeast(1)
                                    brVal = half.toFloat()
                                    onApplySysfs("${led.basePath}/brightness", half.toString(), "${led.label} 50%", false)
                                },
                                enabled = state.hasRoot,
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text("50%")
                            }
                            OutlinedButton(
                                onClick = {
                                    brVal = led.maxBrightness.toFloat()
                                    onApplySysfs(
                                        "${led.basePath}/brightness",
                                        led.maxBrightness.toString(),
                                        "${led.label} max",
                                        false,
                                    )
                                },
                                enabled = state.hasRoot,
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text("Max")
                            }
                        }

                        if (live != null && live.availableTriggers.isNotEmpty()) {
                            ChipSelector(
                                label = "Trigger",
                                selected = live.activeTrigger,
                                options = live.availableTriggers,
                                enabled = state.hasRoot,
                                onSelected = { trig ->
                                    onApplySysfs("${led.basePath}/trigger", trig, "${led.label} trigger", false)
                                },
                            )
                        }
                    }
                }
            }
        }

        // Thermal Zones
        if (!snap?.thermals.isNullOrEmpty()) {
            item {
                SectionHeader(
                    title = "Thermal Zones",
                    icon = Icons.Rounded.DeviceThermostat,
                )
            }
            item {
                TonalCard {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (t in snap!!.thermals) {
                            val col = thermalColor(t.tempC)
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = col.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = t.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = String.format("%.1f°C", t.tempC),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = col,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Wakeup Sources / Wakelock Monitor
        if (state.hasRoot) {
            item(key = "wakeup_sources") {
                val scope = rememberCoroutineScope()
                var wakeups by remember { mutableStateOf<List<WakeupSourceEntry>>(emptyList()) }
                var wakeLoading by remember { mutableStateOf(false) }
                LaunchedEffect(state.hasRoot) {
                    wakeLoading = true
                    wakeups = runCatching { SystemDiagnostics.readWakeupSources(limit = 20) }.getOrDefault(emptyList())
                    wakeLoading = false
                }
                val topName = wakeups.firstOrNull()?.let {
                    "${it.name} (${SystemDiagnostics.formatDurationMs(it.totalTimeMs)})"
                } ?: "Inspect kernel wakeup sources"
                ExpandableSectionCard(
                    title = "Wakeup Sources & Wakelocks",
                    subtitle = topName,
                    icon = Icons.Rounded.NotificationsActive,
                ) {
                    OutlinedButton(
                        enabled = !wakeLoading,
                        onClick = {
                            wakeLoading = true
                            scope.launch {
                                wakeups = runCatching { SystemDiagnostics.readWakeupSources(limit = 20) }.getOrDefault(emptyList())
                                wakeLoading = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (wakeLoading) "Reading wakeup sources..." else "Refresh wakeup sources")
                    }
                    if (wakeups.isEmpty() && !wakeLoading) {
                        Text(
                            text = "No active kernel wakeup sources reported.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        for (w in wakeups) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = w.name + if (w.activeNow) " • active" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (w.activeNow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "events ${w.activeCount} · wakeups ${w.wakeupCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = SystemDiagnostics.formatDurationMs(w.totalTimeMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        // BCL Mitigation Counters
        if (!snap?.bclCounters.isNullOrEmpty()) {
            item {
                SectionHeader(
                    title = "BCL Mitigation Counters",
                    icon = Icons.Rounded.Shield,
                    tip = SettingTips.bclCounters,
                )
            }
            item {
                TonalCard {
                    for (c in snap!!.bclCounters) {
                        InfoKeyValueRow(
                            label = c.name,
                            value = c.count.toString(),
                            monospace = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun thermalColor(tempC: Float): Color = when {
    tempC >= 55f -> MaterialTheme.colorScheme.error
    tempC >= 40f -> Color(0xFFFFA000)
    else -> MaterialTheme.colorScheme.primary
}
