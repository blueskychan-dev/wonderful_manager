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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import org.wonderful.kernelmanager.ui.components.formatUptime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewScreen(
    state: MainUiState,
    onApplyProfile: (TuningProfile) -> Unit,
    onToggleGraphs: (Boolean) -> Unit,
    onRequestExportProfile: () -> Unit,
    onRequestImportProfile: () -> Unit,
    onRequestFlashKernel: () -> Unit,
) {
    val hw = state.profile ?: return
    val snap = state.snapshot
    val features = hw.features
    val build = features.build
    val dev = hw.deviceInfo
    var showCmdline by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero Status Card (KernelSU-Next style with Wonderful App Icon)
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
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = heroBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = when {
                                    state.hasRoot && build.isWonderfulKernel -> "Working • Wonderful Kernel"
                                    state.hasRoot -> "Root Active • Custom/Stock Kernel"
                                    else -> "Read-Only • No Root"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = heroFg,
                            )
                            Text(
                                text = "${hw.deviceModel} (${hw.deviceCodename}) • ${hw.socFamily.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = heroFg.copy(alpha = 0.85f),
                            )
                            Text(
                                text = features.kernelRelease,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = heroFg.copy(alpha = 0.9f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onRequestFlashKernel,
                            enabled = state.hasRoot && !state.busy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Flash Kernel")
                        }
                        OutlinedButton(
                            onClick = onRequestExportProfile,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = onRequestImportProfile,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import")
                        }
                    }
                }
            }
        }

        // Alerts for Non-Root or Non-Wonderful Kernel
        if (!state.hasRoot) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.GppBad,
                    title = "Root Access Not Granted",
                    message = "Wonderful Manager is running in non-root read-only mode. Device, battery, and memory telemetry remain available; grant root in KernelSU-Next or Magisk to unlock kernel tuning and flashing.",
                    isError = true,
                )
            }
        }

        if (!build.isWonderfulKernel) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.WarningAmber,
                    title = "Not Running Wonderful Kernel",
                    message = "Detected kernel '${features.kernelRelease}'. Standard Linux/Android tweaks still work with root, while Wonderful-specific controls (Tensor ACPM voltage margins, ECT/SRAM FV tables, PPS bypass & watt limits) require Wonderful Kernel.",
                    isError = false,
                )
            }
        }

        // Kernel Stack & Feature Badges with distinct icons
        item {
            SectionHeader(
                title = "Root & Kernel Stack",
                icon = Icons.Rounded.VerifiedUser,
                tip = SettingTips.kernelFeatures,
            )
        }
        item {
            TonalCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val rootLabel = buildString {
                        append(features.rootMethod.displayName)
                        features.rootVersion?.takeIf { it.isNotBlank() }?.let { v ->
                            append(" ")
                            append(v.take(18))
                        }
                    }
                    StatusPill(
                        label = rootLabel,
                        active = state.hasRoot,
                        icon = rootMethodIcon(features.rootMethod),
                    )
                    StatusPill(
                        label = features.susfsVersion?.let { "SUSFS $it" } ?: "SUSFS",
                        active = features.hasSusfs,
                        icon = Icons.Rounded.VisibilityOff,
                    )
                    StatusPill(
                        label = features.noMountVersion?.let { "NoMount $it" } ?: "NoMount",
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
                        icon = Icons.Rounded.Speed,
                    )
                    StatusPill(
                        label = "CASS",
                        active = build.hasCassScheduler,
                        icon = Icons.Rounded.Hub,
                    )
                    StatusPill(
                        label = "GCC LTO",
                        active = build.hasGccLto,
                        icon = Icons.Rounded.AutoAwesome,
                    )
                    StatusPill(
                        label = "ZRAM WB",
                        active = features.hasZramWriteback,
                        icon = Icons.Rounded.Storage,
                    )
                }
            }
        }

        // Profiles Card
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

        // Live Usage Graphs (CPU / GPU / Storage I/O) with toggle option
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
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
        }

        // System Snapshot (Works both Root & Non-Root!)
        if (snap != null) {
            item {
                SectionHeader(title = "System Snapshot", icon = Icons.Rounded.DeveloperBoard)
            }
            item {
                TonalCard {
                    InfoKeyValueRow(
                        label = "Battery",
                        value = "${snap.battery.capacityPct}% • ${String.format("%.1f°C", snap.battery.tempC)} • ${String.format("%.1fW", kotlin.math.abs(snap.battery.powerWatts))} (${snap.battery.status})",
                        icon = Icons.Rounded.BatteryChargingFull,
                    )
                    InfoKeyValueRow(
                        label = "Memory",
                        value = "${snap.ramUsedMb} / ${snap.ramTotalMb} MB",
                        icon = Icons.Rounded.Memory,
                    )
                    InfoKeyValueRow(
                        label = "ZRAM",
                        value = if (snap.system.zramTotalMb > 0) {
                            "${snap.system.zramUsedMb} / ${snap.system.zramTotalMb} MB (${snap.system.zramAlgo})"
                        } else {
                            "Unavailable / Off"
                        },
                        icon = Icons.Rounded.Storage,
                    )
                    InfoKeyValueRow(
                        label = "Network",
                        value = "${snap.system.tcpCongestion ?: "--"} / ${snap.system.defaultQdisc ?: "--"}",
                        icon = Icons.Rounded.NetworkCheck,
                    )
                    InfoKeyValueRow(
                        label = "Storage I/O",
                        value = "${snap.system.ioScheduler ?: "--"} • ${snap.system.readAheadKb ?: 0} KB",
                        icon = Icons.Rounded.Storage,
                    )
                }
            }
        }

        // Wonderful Kernel Build Details
        item {
            SectionHeader(title = "Kernel Build Details", icon = Icons.Rounded.Build)
        }
        item {
            TonalCard {
                InfoKeyValueRow("Release", build.release, monospace = true)
                InfoKeyValueRow("Architecture", build.arch, monospace = true)
                build.compiler?.let { InfoKeyValueRow("Toolchain", it) }
                build.buildDate?.let { InfoKeyValueRow("Built", it) }
                InfoKeyValueRow(
                    "Build Profile",
                    listOfNotNull(
                        if (build.isWonderfulKernel) "Wonderful" else "Third-Party/Stock",
                        if (build.hasGccLto) "GCC LTO" else null,
                        if (build.hasIntegratedModules) "Integrated Modules" else null,
                        if (build.hasCassScheduler) "CASS" else null,
                    ).joinToString(" • "),
                )
                if (!build.cmdline.isNullOrBlank()) {
                    TextButton(
                        onClick = { showCmdline = !showCmdline },
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(if (showCmdline) "Hide /proc/cmdline" else "Show /proc/cmdline")
                    }
                    if (showCmdline) {
                        Text(
                            text = build.cmdline,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Deep Device & Security Info (Non-Root + Root!)
        item {
            SectionHeader(title = "Device & Boot Security", icon = Icons.Rounded.PhoneAndroid)
        }
        item {
            TonalCard {
                InfoKeyValueRow("Device", "${dev.manufacturer} ${dev.model}")
                InfoKeyValueRow("Codename / Board", "${dev.codename} / ${dev.board}", monospace = true)
                InfoKeyValueRow("SoC", "${dev.socName} (${dev.cpuCores} cores)")
                InfoKeyValueRow("Android", "Android ${dev.androidRelease} (SDK ${dev.sdkInt})")
                InfoKeyValueRow("Security Patch", dev.securityPatch, monospace = true)
                InfoKeyValueRow("Build ID", dev.buildDisplay, monospace = true)
                InfoKeyValueRow("Display", dev.displaySummary)
                InfoKeyValueRow("Total RAM", "${dev.ramTotalMb} MB")
                InfoKeyValueRow(
                    "Internal Storage",
                    String.format("%.1f / %.1f GB", dev.storageUsedGb, dev.storageTotalGb),
                )
                InfoKeyValueRow("Uptime", formatUptime(dev.uptimeMs))
                InfoKeyValueRow("Bootloader", dev.bootloader, monospace = true)
                InfoKeyValueRow("Baseband", dev.baseband, monospace = true)
                InfoKeyValueRow("ABIs", dev.abiList, monospace = true)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                dev.selinuxMode?.let {
                    InfoKeyValueRow(
                        label = "SELinux",
                        value = it,
                        icon = Icons.Rounded.Security,
                        valueColor = if (it.equals("Enforcing", ignoreCase = true)) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }
                dev.verifiedBootState?.let {
                    InfoKeyValueRow("Verified Boot", it, icon = Icons.Rounded.Shield, monospace = true)
                }
                dev.verityMode?.let {
                    InfoKeyValueRow("dm-verity", it, monospace = true)
                }
                dev.activeSlot?.let {
                    InfoKeyValueRow("Active Slot", it, monospace = true)
                }
                dev.bootloaderLockState?.let {
                    InfoKeyValueRow("Bootloader State", it)
                }
            }
        }
    }
}

private fun rootMethodIcon(method: RootMethod): ImageVector = when (method) {
    RootMethod.KERNELSU_NEXT -> Icons.Rounded.AdminPanelSettings
    RootMethod.KERNELSU -> Icons.Rounded.VerifiedUser
    RootMethod.MAGISK -> Icons.Rounded.Security
    RootMethod.APATCH -> Icons.Rounded.Shield
    RootMethod.SU_OTHER -> Icons.Rounded.Terminal
    RootMethod.NONE -> Icons.Rounded.GppBad
}
