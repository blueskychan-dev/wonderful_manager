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
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero Status Card
        item {
            val heroBg = when {
                state.hasRoot && build.isWonderfulKernel -> MaterialTheme.colorScheme.primaryContainer
                state.hasRoot -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val heroFg = when {
                state.hasRoot && build.isWonderfulKernel -> MaterialTheme.colorScheme.onPrimaryContainer
                state.hasRoot -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = heroBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.size(56.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_wonderful_logo),
                                contentDescription = "Wonderful Manager",
                                modifier = Modifier
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = when {
                                    state.hasRoot && build.isWonderfulKernel -> "Wonderful Kernel Active"
                                    state.hasRoot -> "Root Active • Standard Kernel"
                                    else -> "Read-Only • No Root"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = heroFg,
                            )
                            Text(
                                text = "${hw.deviceModel} (${hw.deviceCodename}) • ${dev.socName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = heroFg.copy(alpha = 0.88f),
                            )
                            Text(
                                text = build.release,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = heroFg.copy(alpha = 0.78f),
                            )
                        }
                    }

                    // Quick Action Strip
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onOpenDeviceInfo,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Device Specs", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(
                            onClick = onRequestFlashKernel,
                            enabled = state.hasRoot && !state.busy,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Flash Kernel", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onRequestExportProfile,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onRequestImportProfile,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import", style = MaterialTheme.typography.labelMedium)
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
                    title = "Root Access Not Granted",
                    message = "Running in read-only mode. Device, battery, display, sensor, and memory telemetry remain available; grant root in KernelSU-Next or Magisk to unlock kernel tuning and flashing.",
                    isError = true,
                )
            }
        }
        if (!build.isWonderfulKernel) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.WarningAmber,
                    title = "Not Running Wonderful Kernel",
                    message = "Detected '${build.release}'. Standard Linux/Android tweaks still work with root, while Tensor ACPM voltage margins, ECT/SRAM FV tables, and PPS charging wattage limits require Wonderful Kernel.",
                    isError = false,
                )
            }
        }

        // Root & Kernel Stack Badges (using authentic KSU-Next, Magisk, APatch, SUSFS icons!)
        item {
            SectionHeader(
                title = "Root & Kernel Stack",
                icon = Icons.Rounded.Security,
                tip = SettingTips.kernelFeatures,
            )
        }
        item {
            val rootPainter = rootMethodPainter(features.rootMethod)
            val rootLabel = buildString {
                append(features.rootMethod.displayName)
                features.rootVersion?.take(14)?.let { append(" $it") }
            }
            val susLabel = if (features.hasSusfs) {
                "SUSFS ${features.susfsVersion.orEmpty()}".trim()
            } else {
                "SUSFS"
            }
            val nmLabel = if (features.hasNoMount) {
                "NoMount ${features.noMountVersion.orEmpty()}".trim()
            } else {
                "NoMount"
            }

            TonalCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        label = rootLabel,
                        active = features.rootMethod != RootMethod.NONE,
                        painter = rootPainter,
                        icon = if (rootPainter == null) {
                            if (features.rootMethod == RootMethod.NONE) Icons.Rounded.GppBad else Icons.Rounded.AdminPanelSettings
                        } else {
                            null
                        },
                    )
                    StatusPill(
                        label = susLabel,
                        active = features.hasSusfs,
                        painter = painterResource(id = R.drawable.ic_susfs),
                    )
                    StatusPill(
                        label = nmLabel,
                        active = features.hasNoMount,
                        icon = Icons.Rounded.LayersClear,
                    )
                    StatusPill(
                        label = "Droidspaces",
                        active = features.droidspacesReady,
                        icon = Icons.Rounded.ViewInAr,
                    )
                    StatusPill(
                        label = "MGLRU",
                        active = features.hasMglru,
                        icon = Icons.Rounded.Memory,
                    )
                    StatusPill(
                        label = if (build.hasTcpPlb) "BBRv3 + PLB" else "BBRv3",
                        active = features.hasBbr,
                        icon = Icons.Rounded.NetworkCheck,
                    )
                    StatusPill(
                        label = "CASS",
                        active = build.hasCassScheduler,
                        icon = Icons.Rounded.Hub,
                    )
                    StatusPill(
                        label = "GCC LTO",
                        active = build.hasGccLto,
                        icon = Icons.Rounded.Build,
                    )
                    StatusPill(
                        label = if (features.virtualization.hasKvmDevice) "KVM" else "KVM Off",
                        active = features.virtualization.hasKvmDevice,
                        painter = painterResource(id = R.drawable.ic_linux),
                    )
                }
            }
        }

        // Tuning Profiles
        item {
            SectionHeader(
                title = "Tuning Profiles",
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
                                { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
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
                    title = "Live Usage Graphs",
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
                        title = "CPU Usage",
                        valueLabel = String.format("%.0f%%", snap.cpuUsagePct),
                        samples = hist.cpuPct,
                        maxValue = 100f,
                        color = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.Memory,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    UsageSparklineCard(
                        title = "GPU Usage",
                        valueLabel = String.format("%.0f%%", snap.gpuUsagePct),
                        samples = hist.gpuPct,
                        maxValue = 100f,
                        color = MaterialTheme.colorScheme.tertiary,
                        icon = Icons.Rounded.GraphicEq,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    val ramTotalMb = snap.ramTotalMb.takeIf { it > 0L } ?: dev.ramTotalMb.coerceAtLeast(1L)
                    val ramPctNow = ((snap.ramUsedMb.toFloat() / ramTotalMb.toFloat()) * 100f).coerceIn(0f, 100f)
                    UsageSparklineCard(
                        title = "RAM Usage",
                        valueLabel = String.format(
                            "%.1f / %.1f GB (%.0f%%)",
                            snap.ramUsedMb / 1024f,
                            ramTotalMb / 1024f,
                            ramPctNow,
                        ),
                        samples = hist.ramPct,
                        maxValue = 100f,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        icon = Icons.Rounded.DeveloperBoard,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    val ioMax = (hist.ioMbSec.maxOrNull() ?: 10f).coerceAtLeast(10f)
                    UsageSparklineCard(
                        title = "Storage I/O (${hw.blockDevice ?: "disk"})",
                        valueLabel = String.format("%.1f MB/s", snap.ioThroughputMbSec),
                        samples = hist.ioMbSec,
                        maxValue = ioMax,
                        color = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Rounded.Storage,
                    )
                }
            }
        }

        // Live Frequencies
        if (snap != null && (hw.clusters.isNotEmpty() || snap.gpu != null)) {
            item {
                SectionHeader(title = "Live Frequencies", icon = Icons.Rounded.Speed)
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
                SectionHeader(title = "Live Snapshot", icon = Icons.Rounded.Memory)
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
                            label = "iDroid Boost",
                            value = "Active",
                            valueColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
