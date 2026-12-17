package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import org.wonderful.kernelmanager.ui.components.ChipSelector
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SliderSettingRow
import org.wonderful.kernelmanager.ui.components.SwitchSettingRow
import org.wonderful.kernelmanager.ui.components.TonalCard
import kotlin.math.roundToInt

@Composable
fun SystemScreen(
    state: MainUiState,
    onApplySysfs: (path: String, value: String, label: String?) -> Unit,
    onSwitchZramAlgo: (String) -> Unit,
    onSetApplyOnBoot: (Boolean) -> Unit,
    onSetApplyVoltageOnBoot: (Boolean) -> Unit,
    onSetBootDelay: (Int) -> Unit,
    onClearSaved: () -> Unit,
) {
    val hw = state.profile ?: return
    val sys = state.snapshot?.system
    val boot = state.bootSettings

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionHeader("Memory & ZRAM") }
        item {
            TonalCard {
                if (sys != null && sys.zramAvailableAlgos.isNotEmpty()) {
                    Text(
                        text = "ZRAM: ${sys.zramUsedMb} / ${sys.zramTotalMb} MB",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    ChipSelector(
                        label = "Compression algorithm (live swapoff/reset/swapon)",
                        selected = sys.zramAlgo,
                        options = sys.zramAvailableAlgos,
                        enabled = state.hasRoot && !state.busy,
                        onSelected = onSwitchZramAlgo,
                    )
                }

                if (hw.features.hasMglru) {
                    SwitchSettingRow(
                        title = "Multi-Gen LRU (MGLRU)",
                        subtitle = "Reduces direct-reclaim stutter under heavy multitasking",
                        checked = sys?.mglruEnabled == true,
                        enabled = state.hasRoot,
                        onCheckedChange = { enabled ->
                            onApplySysfs(
                                "/sys/kernel/mm/lru_gen/enabled",
                                if (enabled) "7" else "0",
                                "MGLRU",
                            )
                        },
                    )
                }

                sys?.swappiness?.let { cur ->
                    var swapVal by remember(cur) { mutableFloatStateOf(cur.toFloat().coerceIn(0f, 200f)) }
                    SliderSettingRow(
                        title = "vm.swappiness",
                        valueLabel = "${swapVal.roundToInt()}",
                        value = swapVal,
                        valueRange = 0f..200f,
                        steps = 19,
                        enabled = state.hasRoot,
                        onValueChange = { swapVal = (it / 10f).roundToInt() * 10f },
                        onValueChangeFinished = {
                            onApplySysfs(
                                "/proc/sys/vm/swappiness",
                                swapVal.roundToInt().toString(),
                                "swappiness",
                            )
                        },
                    )
                }
            }
        }

        hw.blockDevice?.let { dev ->
            item { SectionHeader("Storage ($dev)") }
            item {
                TonalCard {
                    if (!sys?.ioAvailableSchedulers.isNullOrEmpty()) {
                        ChipSelector(
                            label = "I/O scheduler",
                            selected = sys?.ioScheduler,
                            options = sys!!.ioAvailableSchedulers,
                            enabled = state.hasRoot,
                            onSelected = {
                                onApplySysfs("/sys/block/$dev/queue/scheduler", it, "I/O scheduler")
                            },
                        )
                    }
                    sys?.readAheadKb?.let { curRa ->
                        ChipSelector(
                            label = "Read-ahead (KB)",
                            selected = curRa.toString(),
                            options = listOf("64", "128", "256", "512", "1024", "2048"),
                            enabled = state.hasRoot,
                            onSelected = {
                                onApplySysfs("/sys/block/$dev/queue/read_ahead_kb", it, "read-ahead")
                            },
                        )
                    }
                }
            }
        }

        item { SectionHeader("Networking") }
        item {
            TonalCard {
                if (!sys?.tcpAvailableCongestions.isNullOrEmpty()) {
                    ChipSelector(
                        label = "TCP congestion control",
                        selected = sys?.tcpCongestion,
                        options = sys!!.tcpAvailableCongestions,
                        enabled = state.hasRoot,
                        onSelected = {
                            onApplySysfs("/proc/sys/net/ipv4/tcp_congestion_control", it, "TCP congestion")
                        },
                    )
                }
                ChipSelector(
                    label = "Default qdisc",
                    selected = sys?.defaultQdisc,
                    options = listOf("fq", "fq_codel", "pfifo_fast"),
                    enabled = state.hasRoot,
                    onSelected = {
                        onApplySysfs("/proc/sys/net/core/default_qdisc", it, "default qdisc")
                    },
                )
            }
        }

        item { SectionHeader("Apply on Boot") }
        item {
            TonalCard {
                SwitchSettingRow(
                    title = "Apply kernel tweaks on boot",
                    subtitle = "${boot.savedTweaksCount} saved settings",
                    checked = boot.applyOnBoot,
                    onCheckedChange = onSetApplyOnBoot,
                )
                SwitchSettingRow(
                    title = "Apply voltage margins on boot",
                    subtitle = "${boot.savedUvCount} saved domains • protected by boot-loop guard",
                    checked = boot.applyVoltageOnBoot,
                    onCheckedChange = onSetApplyVoltageOnBoot,
                )
                var delayVal by remember(boot.bootDelaySec) { mutableFloatStateOf(boot.bootDelaySec.toFloat()) }
                SliderSettingRow(
                    title = "Boot delay",
                    valueLabel = "${delayVal.roundToInt()} s",
                    value = delayVal,
                    valueRange = 5f..60f,
                    steps = 10,
                    onValueChange = { delayVal = (it / 5f).roundToInt() * 5f },
                    onValueChangeFinished = { onSetBootDelay(delayVal.roundToInt()) },
                )
                OutlinedButton(
                    onClick = onClearSaved,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Clear all saved boot settings")
                }
            }
        }
    }
}
