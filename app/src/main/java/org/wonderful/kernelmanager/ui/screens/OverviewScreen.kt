package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.data.TuningProfile
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.StatusPill
import org.wonderful.kernelmanager.ui.components.TonalCard
import org.wonderful.kernelmanager.ui.components.formatKhz

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewScreen(
    state: MainUiState,
    onApplyProfile: (TuningProfile) -> Unit,
) {
    val hw = state.profile ?: return
    val snap = state.snapshot

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TonalCard {
                Text(
                    text = "${hw.deviceModel} (${hw.deviceCodename})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${hw.socFamily.displayName} • ${hw.androidVersion}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = hw.features.kernelRelease,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusPill(
                        label = if (state.hasRoot) "Root OK" else "No Root",
                        active = state.hasRoot,
                    )
                    StatusPill(
                        label = hw.features.ksuVersion?.let { "KSUN $it" } ?: "KernelSU-Next",
                        active = hw.features.hasKernelSu,
                    )
                    StatusPill(
                        label = hw.features.susfsVersion?.let { "SUSFS $it" } ?: "SUSFS",
                        active = hw.features.hasSusfs,
                    )
                    StatusPill(label = "Droidspaces", active = hw.features.droidspacesReady)
                    StatusPill(label = "MGLRU", active = hw.features.hasMglru)
                    StatusPill(label = "BBRv3", active = hw.features.hasBbr)
                }
            }
        }

        item { SectionHeader("Profiles") }
        item {
            TonalCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (preset in TuningProfile.entries) {
                        FilterChip(
                            selected = state.bootSettings.activeProfile == preset.title,
                            enabled = state.hasRoot && !state.busy,
                            onClick = { onApplyProfile(preset) },
                            label = { Text(preset.title) },
                        )
                    }
                }
                val active = TuningProfile.entries.find { it.title == state.bootSettings.activeProfile }
                if (active != null) {
                    Text(
                        text = active.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (snap != null) {
            item { SectionHeader("Live Frequencies") }
            item {
                TonalCard {
                    for (spec in hw.clusters) {
                        val live = snap.clusters.find { it.policyId == spec.policyId } ?: continue
                        val ceiling = spec.availableFreqsKhz.lastOrNull()?.coerceAtLeast(1L) ?: 1L
                        val ratio = (live.curKhz.toFloat() / ceiling.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${spec.label} (CPU ${spec.affectedCpus})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${formatKhz(live.curKhz)} / ${formatKhz(live.maxKhz)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }
                    }

                    snap.gpu?.let { g ->
                        val ceiling = hw.gpu.availableFreqsKhz.lastOrNull()?.coerceAtLeast(1L) ?: 1L
                        val ratio = (g.curKhz.toFloat() / ceiling.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "GPU" + (g.utilizationPct?.let { " ($it%)" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${formatKhz(g.curKhz)} / ${formatKhz(g.maxKhz)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }
                    }
                }
            }

            item { SectionHeader("System Snapshot") }
            item {
                TonalCard {
                    MetricRow("Battery", "${snap.battery.capacityPct}% • ${String.format("%.1f°C", snap.battery.tempC)} • ${snap.battery.currentMa} mA (${snap.battery.status})")
                    MetricRow("Memory", "${snap.ramUsedMb} / ${snap.ramTotalMb} MB")
                    MetricRow("ZRAM", "${snap.system.zramUsedMb} / ${snap.system.zramTotalMb} MB (${snap.system.zramAlgo})")
                    MetricRow("Network", "${snap.system.tcpCongestion ?: "--"} / ${snap.system.defaultQdisc ?: "--"}")
                    MetricRow("I/O", "${snap.system.ioScheduler ?: "--"} • ${snap.system.readAheadKb ?: 0} KB")
                }
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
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
