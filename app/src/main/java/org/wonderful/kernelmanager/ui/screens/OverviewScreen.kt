package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.R
import org.wonderful.kernelmanager.data.TuningProfile
import org.wonderful.kernelmanager.hardware.RootMethod
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.AlertBannerCard
import org.wonderful.kernelmanager.ui.components.ChannelBadge
import org.wonderful.kernelmanager.ui.components.rootLabel
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SettingTips
import org.wonderful.kernelmanager.ui.components.StatusPill
import org.wonderful.kernelmanager.ui.components.TonalCard
import org.wonderful.kernelmanager.ui.components.UsageSparklineCard
import org.wonderful.kernelmanager.ui.components.formatKhz
import org.wonderful.kernelmanager.ui.components.rootMethodPainter
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewScreen(
    state: MainUiState,
    onApplyProfile: (TuningProfile) -> Unit,
    onToggleGraphs: (Boolean) -> Unit,
    onOpenDeviceInfo: () -> Unit,
    onRequestExportProfile: () -> Unit,
    onRequestImportProfile: () -> Unit,
    onRequestFlashKernel: () -> Unit,
) {
    val hw = state.profile ?: return
    val snap = state.snapshot
    val features = hw.features
    val build = features.build
    val dev = hw.deviceInfo

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Status hero: one tonal surface, one primary action.
        item {
            val heroBg = when {
                state.hasRoot && build.isWonderfulKernel -> MaterialTheme.colorScheme.primaryContainer
                state.hasRoot -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHighest
            }
            val heroFg = when {
                state.hasRoot && build.isWonderfulKernel -> MaterialTheme.colorScheme.onPrimaryContainer
                state.hasRoot -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = heroBg, contentColor = heroFg),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    val wb = build.wonderfulBuild
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = when {
                                build.isWonderfulKernel -> "Wonderful Kernel"
                                else -> "Stock kernel"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        wb?.let { ChannelBadge(it.channel) }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val versionLine = listOfNotNull(
                            wb?.version?.let { if (it.first().isDigit()) "v$it" else it },
                            (wb?.developer ?: build.builder)?.let { "by $it" },
                        ).joinToString(" · ")
                        if (versionLine.isNotEmpty()) {
                            Text(versionLine, style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = build.release,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                        )
                    }
                    HorizontalDivider(color = heroFg.copy(alpha = 0.12f))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${hw.deviceModel} · ${dev.socName}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (state.hasRoot) rootLabel(features) else "Root not granted · read-only",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRequestFlashKernel,
                            enabled = state.hasRoot && !state.busy,
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                            )
                            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                            Text("Flash kernel")
                        }
                        OutlinedButton(onClick = onOpenDeviceInfo) {
                            Text("Device specs")
                        }
                    }
                }
            }
        }

        // Alerts when unrooted or non-Wonderful kernel
        if (!state.hasRoot) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.GppBad,
                    title = "Root access not granted",
                    message = "Running in read-only mode. Device, battery, display, sensor, and memory telemetry remain available; grant root in KernelSU-Next or Magisk to unlock kernel tuning and flashing.",
                    isError = true,
                )
            }
        }
        if (!build.isWonderfulKernel) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.WarningAmber,
                    title = "Not running Wonderful Kernel",
                    message = "Detected '${build.release}'. Standard Linux/Android tweaks still work with root, while Tensor ACPM voltage margins, ECT/SRAM FV tables, and PPS charging wattage limits require Wonderful Kernel.",
                    isError = false,
                )
            }
        }

        // Root & Kernel Stack Badges (using authentic KSU-Next, Magisk, APatch, SUSFS icons!)
        item {
            SectionHeader(
                title = "Root & kernel stack",
                icon = Icons.Rounded.Security,
                tip = SettingTips.kernelFeatures,
            )
        }
        item {
            val rootPainter = rootMethodPainter(features.rootMethod)
            TonalCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (features.rootMethod != RootMethod.NONE) {
                        StatusPill(
                            label = rootLabel(features),
                            active = true,
                            painter = rootPainter,
                            icon = if (rootPainter == null) Icons.Rounded.AdminPanelSettings else null,
                        )
                    }
                    if (features.hasSusfs) {
                        StatusPill(
                            label = "SUSFS ${features.susfsVersion.orEmpty()}".trim(),
                            active = true,
                            painter = painterResource(id = R.drawable.ic_susfs),
                        )
                    }
                    if (features.hasNoMount) {
                        StatusPill("NoMount ${features.noMountVersion.orEmpty()}".trim(), active = true, icon = Icons.Rounded.LayersClear)
                    }
                    if (features.droidspacesReady) StatusPill("Droidspaces", active = true, icon = Icons.Rounded.ViewInAr)
                    if (features.hasMglru) StatusPill("MGLRU", active = true, icon = Icons.Rounded.Memory)
                    if (features.hasBbr) StatusPill(if (build.hasTcpPlb) "BBRv3 + PLB" else "BBRv3", active = true, icon = Icons.Rounded.NetworkCheck)
                    if (build.hasCassScheduler) StatusPill("CASS", active = true, icon = Icons.Rounded.Hub)
                    if (build.hasGccLto) StatusPill("GCC LTO", active = true, icon = Icons.Rounded.Build)
                    if (features.virtualization.hasKvmDevice) {
                        StatusPill("KVM", active = true, painter = painterResource(id = R.drawable.ic_linux))
                    }
                }
            }
        }

        // Tuning Profiles
        item {
            SectionHeader(
                title = "Tuning profiles",
                icon = Icons.Rounded.Tune,
                tip = SettingTips.profiles,
            )
        }
        item {
            TonalCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (preset in TuningProfile.entries) {
                        FilterChip(
                            selected = state.bootSettings.activeProfile == preset.title,
                            enabled = state.hasRoot && !state.busy,
                            onClick = { onApplyProfile(preset) },
                            label = { Text(preset.title) },
                            leadingIcon = if (state.bootSettings.activeProfile == preset.title) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                            } else {
                                null
                            },
                        )
                    }
                }
                val activePreset = TuningProfile.entries.find { it.title == state.bootSettings.activeProfile }
                if (activePreset != null) {
                    Text(
                        text = activePreset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Live Usage Graphs (toggled)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionHeader(
                    title = "Live usage graphs",
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    tip = SettingTips.liveGraphs,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = state.showOverviewGraphs,
                    onCheckedChange = onToggleGraphs,
                )
            }
        }

        if (state.showOverviewGraphs && snap != null) {
            item {
                val hist = state.graphHistory
                TonalCard {
                    UsageSparklineCard(
                        title = "CPU",
                        valueLabel = String.format("%.0f%%", snap.cpuUsagePct),
                        samples = hist.cpuPct,
                        maxValue = 100f,
                        color = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.Memory,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    UsageSparklineCard(
                        title = "GPU",
                        valueLabel = String.format("%.0f%%", snap.gpuUsagePct),
                        samples = hist.gpuPct,
                        maxValue = 100f,
                        color = MaterialTheme.colorScheme.tertiary,
                        icon = Icons.Rounded.GraphicEq,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val ramTotalMb = snap.ramTotalMb.takeIf { it > 0L } ?: dev.ramTotalMb.coerceAtLeast(1L)
                    val ramPctNow = ((snap.ramUsedMb.toFloat() / ramTotalMb.toFloat()) * 100f).coerceIn(0f, 100f)
                    UsageSparklineCard(
                        title = "RAM",
                        valueLabel = String.format(
                            "%.1f / %.1f GB (%.0f%%)",
                            snap.ramUsedMb / 1024f,
                            ramTotalMb / 1024f,
                            ramPctNow,
                        ),
                        samples = hist.ramPct,
                        maxValue = 100f,
                        color = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Rounded.DeveloperBoard,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val ioMax = (hist.ioMbSec.maxOrNull() ?: 10f).coerceAtLeast(10f)
                    UsageSparklineCard(
                        title = "Storage I/O (${hw.blockDevice ?: "disk"})",
                        valueLabel = String.format("%.1f MB/s", snap.ioThroughputMbSec),
                        samples = hist.ioMbSec,
                        maxValue = ioMax,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        icon = Icons.Rounded.Storage,
                    )
                }
            }
        }

        // Live Frequencies
        if (snap != null && (hw.clusters.isNotEmpty() || snap.gpu != null)) {
            item {
                SectionHeader(title = "Live frequencies", icon = Icons.Rounded.Speed)
            }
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
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    snap.gpu?.let { gpu ->
                        val ceil = hw.gpu.availableFreqsKhz.lastOrNull()?.coerceAtLeast(1L) ?: 1L
                        val ratio = (gpu.curKhz.toFloat() / ceil.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Mali GPU" + (gpu.utilizationPct?.let { " ($it%)" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${formatKhz(gpu.curKhz)} / ${formatKhz(gpu.maxKhz)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }
        }

        // Compact Live System Snapshot
        if (snap != null) {
            item {
                SectionHeader(title = "Live snapshot", icon = Icons.Rounded.Memory)
            }
            item {
                TonalCard {
                    val wattsStr = if (abs(snap.battery.powerWatts) >= 0.05f) {
                        String.format(" • %+.1f W", snap.battery.powerWatts)
                    } else {
                        ""
                    }
                    InfoKeyValueRow(
                        label = "Battery",
                        value = "${snap.battery.capacityPct}% • ${String.format("%.1f°C", snap.battery.tempC)}$wattsStr",
                        icon = Icons.Rounded.BatteryChargingFull,
                        monospace = true,
                    )
                    val ramTotal = snap.ramTotalMb.takeIf { it > 0L } ?: dev.ramTotalMb
                    val ramPct = if (ramTotal > 0L) ((snap.ramUsedMb * 100f) / ramTotal).coerceIn(0f, 100f) else 0f
                    InfoKeyValueRow(
                        label = "Memory",
                        value = String.format("%d / %d MB (%.0f%%)", snap.ramUsedMb, ramTotal, ramPct),
                        icon = Icons.Rounded.Memory,
                        monospace = true,
                    )
                    LinearProgressIndicator(
                        progress = { (ramPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    InfoKeyValueRow(
                        label = "ZRAM",
                        value = if (snap.system.zramTotalMb > 0L) {
                            "${snap.system.zramUsedMb} / ${snap.system.zramTotalMb} MB (${snap.system.zramAlgo})"
                        } else {
                            "Unavailable / Off"
                        },
                        icon = Icons.Rounded.Storage,
                        monospace = true,
                    )
                    InfoKeyValueRow(
                        label = "Network",
                        value = "${snap.system.tcpCongestion ?: "--"} / ${snap.system.defaultQdisc ?: "--"}",
                        icon = Icons.Rounded.NetworkCheck,
                        monospace = true,
                    )
                    if (state.idroidModeEnabled) {
                        InfoKeyValueRow(
                            label = "VM & emulation mode",
                            value = "On",
                            valueColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
