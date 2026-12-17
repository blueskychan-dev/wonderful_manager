package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SliderSettingRow
import org.wonderful.kernelmanager.ui.components.SwitchSettingRow
import org.wonderful.kernelmanager.ui.components.TonalCard
import kotlin.math.roundToInt

@Composable
fun PowerScreen(
    state: MainUiState,
    onApplySysfs: (path: String, value: String, label: String?) -> Unit,
) {
    val hw = state.profile ?: return
    val snap = state.snapshot

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        snap?.battery?.let { bat ->
            item { SectionHeader("Battery") }
            item {
                TonalCard {
                    PowerRow("Charge level", "${bat.capacityPct}% (${bat.status})")
                    PowerRow("Temperature", String.format("%.1f °C", bat.tempC))
                    PowerRow("Current", "${bat.currentMa} mA")
                    PowerRow("Voltage", "${bat.voltageMv} mV")
                }
            }
        }

        val cdir = hw.charger.chargerDir
        if (cdir != null && (hw.charger.hasBypassCharging || hw.charger.hasChargeStopLevel)) {
            item { SectionHeader("Charging Controls") }
            item {
                TonalCard {
                    if (hw.charger.hasBypassCharging) {
                        SwitchSettingRow(
                            title = "Hardware bypass charging",
                            subtitle = "Holds battery current at 0 mA while USB powers the phone directly to cut heat while gaming",
                            checked = snap?.battery?.bypassCharging == true,
                            enabled = state.hasRoot,
                            onCheckedChange = { enabled ->
                                onApplySysfs(
                                    "$cdir/bypass_charging",
                                    if (enabled) "1" else "0",
                                    "bypass charging",
                                )
                            },
                        )
                    }

                    if (hw.charger.hasChargeStopLevel) {
                        val curStop = (snap?.battery?.chargeStopLevel ?: 100).coerceIn(50, 100)
                        var stopVal by remember(curStop) { mutableFloatStateOf(curStop.toFloat()) }
                        SliderSettingRow(
                            title = "Charge stop level",
                            valueLabel = "${stopVal.roundToInt()}%",
                            value = stopVal,
                            valueRange = 50f..100f,
                            steps = 9,
                            enabled = state.hasRoot,
                            onValueChange = { stopVal = (it / 5f).roundToInt() * 5f },
                            onValueChangeFinished = {
                                val target = stopVal.roundToInt()
                                val startLevel = (target - 5).coerceAtLeast(45)
                                if (hw.charger.hasChargeStartLevel) {
                                    onApplySysfs("$cdir/charge_start_level", startLevel.toString(), null)
                                }
                                onApplySysfs("$cdir/charge_stop_level", target.toString(), "charge stop level")
                            },
                        )
                    }
                }
            }
        }

        if (!snap?.thermals.isNullOrEmpty()) {
            item { SectionHeader("Thermal Zones") }
            item {
                TonalCard {
                    for (t in snap!!.thermals) {
                        PowerRow(t.name, String.format("%.1f °C", t.tempC))
                    }
                }
            }
        }

        if (!snap?.bclCounters.isNullOrEmpty()) {
            item { SectionHeader("BCL Mitigation Counters") }
            item {
                TonalCard {
                    for (c in snap!!.bclCounters) {
                        PowerRow(c.name, c.count.toString())
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}
