package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.data.MemoryCleanMode
import org.wonderful.kernelmanager.data.ProcessEntry
import org.wonderful.kernelmanager.data.ProcessSort
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SettingTips
import org.wonderful.kernelmanager.ui.components.TonalCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MonitorScreen(
    state: MainUiState,
    onClose: () -> Unit,
    onTogglePaused: () -> Unit,
    onRefreshNow: () -> Unit,
    onCleanMemory: (MemoryCleanMode) -> Unit,
    onStopProcess: (ProcessEntry) -> Unit,
) {
    val mon = state.monitorSnapshot
    val snap = state.snapshot
    var sortBy by rememberSaveable { mutableStateOf(ProcessSort.CPU) }
    var appsOnly by rememberSaveable { mutableStateOf(false) }
    var pendingStop by remember { mutableStateOf<ProcessEntry?>(null) }

    pendingStop?.let { proc ->
        AlertDialog(
            onDismissRequest = { pendingStop = null },
            icon = { Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Stop ${proc.displayName}?") },
            text = {
                Text(
                    "Force-stops ${proc.packageName ?: proc.name} (PID ${proc.pid}, ${String.format("%.0f MB", proc.rssMb)}). Any unsaved state inside this app will be closed.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingStop = null
                        onStopProcess(proc)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Force stop")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingStop = null }) { Text("Cancel") }
            },
        )
    }

    val filtered = remember(mon.processes, sortBy, appsOnly) {
        val base = if (appsOnly) mon.processes.filter { it.isUserApp } else mon.processes
        when (sortBy) {
            ProcessSort.CPU -> base.sortedWith(compareByDescending<ProcessEntry> { it.cpuPct }.thenByDescending { it.rssMb })
            ProcessSort.MEMORY -> base.sortedByDescending { it.rssMb }
            ProcessSort.IO -> base.sortedWith(compareByDescending<ProcessEntry> { it.ioTotalKbSec }.thenByDescending { it.ioTotalMb })
            ProcessSort.GPU -> base.sortedWith(compareByDescending<ProcessEntry> { it.gpuPct }.thenByDescending { it.cpuPct })
        }.take(40)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text("Monitor & RAM Cleaner", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (state.monitorPaused) "Paused · ${mon.totalProcessCount} procs" else "Live (2s) · ${mon.totalProcessCount} procs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onTogglePaused) {
                        Icon(
                            if (state.monitorPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (state.monitorPaused) "Resume" else "Pause",
                        )
                    }
                    IconButton(onClick = onRefreshNow) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh now")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Live System Strip (CPU / GPU / RAM / I/O)
            if (snap != null) {
                item(key = "sys_strip") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiveStatTile(
                            icon = Icons.Rounded.Speed,
                            label = "CPU",
                            value = String.format("%.0f%%", snap.cpuUsagePct),
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        LiveStatTile(
                            icon = Icons.Rounded.GraphicEq,
                            label = "GPU",
                            value = String.format("%.0f%%", snap.gpuUsagePct),
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                        LiveStatTile(
                            icon = Icons.Rounded.Storage,
                            label = "I/O",
                            value = String.format("%.1f MB/s", snap.ioThroughputMbSec),
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 2. Memory Breakdown & Cleanup Card
            item(key = "mem_clean_hdr") {
                SectionHeader(
                    title = "Memory & cleanup",
                    icon = Icons.Rounded.CleaningServices,
                    tip = SettingTips.processMonitor,
                )
            }
            item(key = "mem_clean_card") {
                val totalMb = (mon.memTotalMb.takeIf { it > 0L } ?: snap?.ramTotalMb ?: 1L).coerceAtLeast(1L)
                val usedMb = mon.memUsedMb.takeIf { mon.memTotalMb > 0L } ?: snap?.ramUsedMb ?: 0L
                val cachedMb = mon.memCachedMb.takeIf { mon.memTotalMb > 0L } ?: snap?.ramCachedMb ?: 0L
                val availMb = mon.memAvailMb.takeIf { mon.memTotalMb > 0L } ?: snap?.ramAvailMb ?: 0L
                val usedFrac = (usedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, 1f)
                val cachedFrac = (cachedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, (1f - usedFrac).coerceAtLeast(0f))

                TonalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = String.format("%.1f / %.1f GB", usedMb / 1024f, totalMb / 1024f),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(
                                text = "Free ${availMb} MB · Reclaimable cache ${cachedMb} MB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (mon.zramTotalMb > 0L) {
                                Text(
                                    text = "ZRAM ${mon.zramUsedMb} / ${mon.zramTotalMb} MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = String.format("%.0f%%", usedFrac * 100f),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    // Stacked RAM bar (Used + Cached + Free)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    ) {
                        if (usedFrac > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(usedFrac)
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                        if (cachedFrac > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(cachedFrac)
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.tertiary),
                            )
                        }
                        val freeFrac = (1f - usedFrac - cachedFrac).coerceAtLeast(0f)
                        if (freeFrac > 0.01f) {
                            Spacer(modifier = Modifier.weight(freeFrac))
                        }
                    }

                    state.lastCleanedSummary?.let { summary ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    Button(
                        onClick = { onCleanMemory(MemoryCleanMode.FULL) },
                        enabled = state.hasRoot && !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text("Clean RAM now")
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onCleanMemory(MemoryCleanMode.DROP_CACHES) },
                            enabled = state.hasRoot && !state.busy,
                        ) { Text("Drop caches") }
                        OutlinedButton(
                            onClick = { onCleanMemory(MemoryCleanMode.COMPACT) },
                            enabled = state.hasRoot && !state.busy,
                        ) { Text("Compact") }
                        OutlinedButton(
                            onClick = { onCleanMemory(MemoryCleanMode.TRIM_BG_APPS) },
                            enabled = state.hasRoot && !state.busy,
                        ) { Text("Trim bg apps") }
                    }
                }
            }

            // 3. Process Watcher Header & Sort Chips
            item(key = "procs_hdr") {
                SectionHeader(
                    title = "Active processes",
                    icon = Icons.Rounded.MonitorHeart,
                )
            }
            item(key = "procs_filters") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (mode in ProcessSort.entries) {
                        if (mode == ProcessSort.GPU && !mon.gpuTopSupported) continue
                        FilterChip(
                            selected = sortBy == mode,
                            onClick = { sortBy = mode },
                            label = { Text(mode.label) },
                        )
                    }
                    FilterChip(
                        selected = appsOnly,
                        onClick = { appsOnly = !appsOnly },
                        leadingIcon = { Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Apps only") },
                    )
                }
            }

            if (state.monitorLoading && filtered.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (filtered.isEmpty()) {
                item(key = "empty") {
                    TonalCard {
                        Text(
                            text = if (state.hasRoot) "No matching processes." else "Grant root to inspect all system & app processes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(items = filtered, key = { it.pid }) { proc ->
                    ProcessRowCard(
                        proc = proc,
                        sortBy = sortBy,
                        showGpu = mon.gpuTopSupported,
                        canAct = state.hasRoot && proc.canStop,
                        onRequestStop = { pendingStop = proc },
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ProcessRowCard(
    proc: ProcessEntry,
    sortBy: ProcessSort,
    showGpu: Boolean,
    canAct: Boolean,
    onRequestStop: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (proc.isUserApp) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (proc.isUserApp) Icons.Rounded.Apps else Icons.Rounded.SettingsApplications,
                        contentDescription = null,
                        tint = if (proc.isUserApp) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = proc.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append("PID ${proc.pid}")
                        if (proc.packageName != null && proc.packageName != proc.displayName) {
                            append(" · ${proc.packageName}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetricChipText(
                        text = String.format("CPU %.1f%%", proc.cpuPct),
                        highlight = sortBy == ProcessSort.CPU && proc.cpuPct >= 1f,
                    )
                    MetricChipText(
                        text = String.format("%.0f MB", proc.rssMb),
                        highlight = sortBy == ProcessSort.MEMORY,
                    )
                    if (proc.ioTotalKbSec >= 1f || sortBy == ProcessSort.IO) {
                        val ioText = if (proc.ioTotalKbSec >= 1024f) {
                            String.format("I/O %.1f MB/s", proc.ioTotalKbSec / 1024f)
                        } else if (proc.ioTotalKbSec >= 1f) {
                            String.format("I/O %.0f KB/s", proc.ioTotalKbSec)
                        } else {
                            String.format("I/O %.0f MB", proc.ioTotalMb)
                        }
                        MetricChipText(text = ioText, highlight = sortBy == ProcessSort.IO)
                    }
                    if (showGpu && (proc.gpuPct >= 0.1f || sortBy == ProcessSort.GPU)) {
                        MetricChipText(
                            text = String.format("GPU %.1f%%", proc.gpuPct),
                            highlight = sortBy == ProcessSort.GPU && proc.gpuPct >= 0.1f,
                        )
                    }
                }
            }

            if (canAct) {
                IconButton(onClick = onRequestStop) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Force stop ${proc.displayName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricChipText(text: String, highlight: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = FontFamily.Monospace,
        color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
