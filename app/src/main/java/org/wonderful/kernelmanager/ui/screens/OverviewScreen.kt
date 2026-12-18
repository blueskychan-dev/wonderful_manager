package org.wonderful.kernelmanager.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.R
import org.wonderful.kernelmanager.data.ThermalMode
import org.wonderful.kernelmanager.data.TuningProfile
import org.wonderful.kernelmanager.hardware.RootMethod
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.AlertBannerCard
import org.wonderful.kernelmanager.ui.components.ChannelBadge
import org.wonderful.kernelmanager.ui.components.rootLabel
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.components.KernelFeaturesDialog
import org.wonderful.kernelmanager.ui.components.KernelUpdaterDialog
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SettingTips
import org.wonderful.kernelmanager.ui.components.StatusPill
import org.wonderful.kernelmanager.ui.components.TonalCard
import org.wonderful.kernelmanager.ui.components.UsageSparklineCard
import org.wonderful.kernelmanager.ui.components.formatKhz
import org.wonderful.kernelmanager.ui.components.openExternalUrl
import org.wonderful.kernelmanager.ui.components.rootMethodPainter
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewScreen(
    state: MainUiState,
    onApplyProfile: (TuningProfile) -> Unit,
    onToggleGraphs: (Boolean) -> Unit,
    onOpenDeviceInfo: () -> Unit,
    onOpenMonitor: () -> Unit,
    onOpenTune: () -> Unit,
    onOpenPower: () -> Unit,
    onRequestFlashKernel: () -> Unit,
    onFlashDownloadedZip: (Uri) -> Unit = {},
) {
    val hw = state.profile ?: return
    val snap = state.snapshot
    val features = hw.features
    val build = features.build
    val dev = hw.deviceInfo
    val rootPainter = rootMethodPainter(features.rootMethod)
    val context = LocalContext.current
    var showFeaturesDialog by remember { mutableStateOf(false) }
    var showUpdaterDialog by remember { mutableStateOf(false) }

    if (showFeaturesDialog) {
        KernelFeaturesDialog(hw = hw, onDismiss = { showFeaturesDialog = false })
    }
    if (showUpdaterDialog) {
        KernelUpdaterDialog(
            hw = hw,
            hasRoot = state.hasRoot,
            onDismiss = { showUpdaterDialog = false },
            onOpenFlasher = onRequestFlashKernel,
            onFlashDownloadedZip = onFlashDownloadedZip,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Status hero card with official Wonderful SVG icon, metadata rows & quick actions
        item(key = "hero") {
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
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val wb = build.wonderfulBuild
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_wonderful_logo),
                            contentDescription = "Wonderful Kernel",
                            modifier = Modifier.size(52.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (build.isWonderfulKernel) "Wonderful Kernel" else "Kernel",
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (wb != null) {
                                    ChannelBadge(wb.channel)
                                } else {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (state.hasRoot) Icons.Rounded.CheckCircle else Icons.Rounded.GppBad,
                                                contentDescription = null,
                                                tint = heroFg,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = if (state.hasRoot) "Active" else "Read-only",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = heroFg,
                                            )
                                        }
                                    }
                                }
                            }
                            val versionText = listOfNotNull(
                                wb?.formattedVersion ?: build.inferredVersion?.let { if (it.first().isDigit()) "v$it" else it },
                                build.buildNumber,
                            ).joinToString(" · ")
                            val devName = wb?.displayDeveloper ?: build.builder
                            val ghUrl = wb?.githubUrl
                            val isVerified = wb?.isSignedAndVerified == true
                            if (versionText.isNotEmpty() || devName != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = if (ghUrl != null) {
                                        Modifier.clickable { openExternalUrl(context, ghUrl) }
                                    } else {
                                        Modifier
                                    },
                                ) {
                                    Text(
                                        text = listOfNotNull(
                                            versionText.takeIf { it.isNotEmpty() },
                                            devName?.let { "by $it" },
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = heroFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isVerified) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "Signed by ${wb?.verifiedMaintainer?.name}",
                                            tint = heroFg,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    } else if (ghUrl != null) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Open GitHub profile",
                                            tint = heroFg.copy(alpha = 0.75f),
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = build.release,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = heroFg.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    HorizontalDivider(color = heroFg.copy(alpha = 0.14f))

                    // Clean icon-led device & root summary lines
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = heroFg,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = "${hw.deviceModel} (${hw.deviceCodename}) · ${dev.socName}",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (rootPainter != null) {
                                Icon(
                                    painter = rootPainter,
                                    contentDescription = null,
                                    tint = heroFg,
                                    modifier = Modifier.size(17.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = if (state.hasRoot) Icons.Rounded.AdminPanelSettings else Icons.Rounded.GppBad,
                                    contentDescription = null,
                                    tint = heroFg,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Text(
                                text = if (state.hasRoot) {
                                    rootLabel(features) + (features.rootUapi?.let { " · UAPI $it" } ?: "")
                                } else {
                                    "Root not granted · read-only mode"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onRequestFlashKernel,
                            enabled = state.hasRoot && !state.busy,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Flash", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { showFeaturesDialog = true },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                Icons.Rounded.DeveloperBoard,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Features", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showUpdaterDialog = true },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Update", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Live Glance 2x2 Quick Metrics (tappable shortcuts!)
        if (snap != null) {
            item(key = "glance") {
                val ramTotal = snap.ramTotalMb.takeIf { it > 0L } ?: dev.ramTotalMb.coerceAtLeast(1L)
                val ramPct = ((snap.ramUsedMb * 100f) / ramTotal).coerceIn(0f, 100f)
                val maxClusterKhz = snap.clusters.maxOfOrNull { it.curKhz } ?: 0L
                val batSub = if (abs(snap.battery.powerWatts) >= 0.05f) {
                    String.format("%+.1f W · %.1f°C", snap.battery.powerWatts, snap.battery.tempC)
                } else {
                    String.format("%s · %.1f°C", snap.battery.status, snap.battery.tempC)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OverviewGlanceTile(
                            icon = Icons.Rounded.Speed,
                            title = "CPU",
                            value = String.format("%.0f%%", snap.cpuUsagePct),
                            subtitle = if (maxClusterKhz > 0L) formatKhz(maxClusterKhz) else "Tap to tune",
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onOpenTune,
                            modifier = Modifier.weight(1f),
                        )
                        OverviewGlanceTile(
                            icon = Icons.Rounded.CleaningServices,
                            title = "RAM · Clean",
                            value = String.format("%.1f GB", snap.ramUsedMb / 1024f),
                            subtitle = String.format("%.0f%% of %.0f GB", ramPct, ramTotal / 1024f),
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenMonitor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OverviewGlanceTile(
                            icon = Icons.Rounded.BatteryChargingFull,
                            title = "Battery",
                            value = "${snap.battery.capacityPct}%",
                            subtitle = batSub,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onOpenPower,
                            modifier = Modifier.weight(1f),
                        )
                        OverviewGlanceTile(
                            icon = Icons.Rounded.GraphicEq,
                            title = "GPU & I/O",
                            value = String.format("%.0f%%", snap.gpuUsagePct),
                            subtitle = String.format("I/O %.1f MB/s", snap.ioThroughputMbSec),
                            accent = MaterialTheme.colorScheme.tertiary,
                            onClick = onOpenMonitor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Alerts when unrooted or non-Wonderful kernel
        if (!state.hasRoot) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.GppBad,
                    title = "Root not granted",
                    message = "Read-only mode. Grant root in KernelSU-Next or Magisk to tune or flash.",
                    isError = true,
                )
            }
        }
        if (!build.isWonderfulKernel) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.WarningAmber,
                    title = "Standard kernel mode",
                    message = "Running ${build.release}. CPU, GPU, memory, I/O, network, charging, and VM/iDroid tuning work with root; Wonderful-only voltage, pKVM toggle, and build signing are hidden.",
                    isError = false,
                )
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
                        val selected = state.bootSettings.activeProfile == preset.title
                        val profileIcon = when (preset) {
                            TuningProfile.BALANCED -> Icons.Rounded.Balance
                            TuningProfile.BATTERY -> Icons.Rounded.BatterySaver
                            TuningProfile.PERFORMANCE -> Icons.Rounded.Speed
                            TuningProfile.GAMING -> Icons.Rounded.SportsEsports
                        }
                        FilterChip(
                            selected = selected,
                            enabled = state.hasRoot && !state.busy,
                            onClick = { onApplyProfile(preset) },
                            label = { Text(preset.title) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (selected) Icons.Rounded.Check else profileIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            },
                        )
                    }
                }
                val activePreset = TuningProfile.entries.find { it.title == state.bootSettings.activeProfile }
                if (activePreset != null) {
                    Text(
                        text = activePreset.subtitleFor(hw.socFamily),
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
                        valueLabel = String.format("R %.1f / W %.1f MB/s", snap.ioReadMbSec, snap.ioWriteMbSec),
                        samples = hist.ioMbSec,
                        maxValue = ioMax,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        icon = Icons.Rounded.Storage,
                    )
                    TextButton(onClick = onOpenMonitor) {
                        Icon(Icons.Rounded.MonitorHeart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Inspect per-process CPU, GPU, RAM & I/O")
                    }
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
                                    text = hw.gpu.displayName.ifBlank { "GPU" } + (gpu.utilizationPct?.let { " ($it%)" } ?: ""),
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
                    if (state.thermalMode != ThermalMode.STOCK) {
                        InfoKeyValueRow(
                            label = "Thermal throttling",
                            value = state.thermalMode.title,
                            valueColor = if (state.thermalMode == ThermalMode.BYPASS) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }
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

@Composable
private fun OverviewGlanceTile(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
