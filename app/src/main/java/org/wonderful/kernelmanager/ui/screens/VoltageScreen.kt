package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.data.FvTableInfo
import org.wonderful.kernelmanager.hardware.SocFamily
import org.wonderful.kernelmanager.hardware.VoltageBackend
import org.wonderful.kernelmanager.hardware.VoltageDomainSpec
import org.wonderful.kernelmanager.hardware.VoltageSpec
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.MainViewModel
import org.wonderful.kernelmanager.ui.components.AlertBannerCard
import org.wonderful.kernelmanager.ui.components.InfoTipButton
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SettingTips
import org.wonderful.kernelmanager.ui.components.TonalCard
import org.wonderful.kernelmanager.ui.components.formatKhz
import kotlin.math.roundToInt

private val uvPresets = listOf(
    "Stock (0 mV)" to 0,
    "Mild (-18.75 mV)" to -18750,
    "Moderate (-31.25 mV)" to -31250,
    "Aggressive (-43.75 mV)" to -43750,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoltageScreen(
    state: MainUiState,
    onApplyMargin: (domainId: String, path: String, uv: Int) -> Unit,
    onApplyVoltagePreset: (targetUv: Int, label: String) -> Unit,
    onResetAll: () -> Unit,
    onInspectFvTable: (domainId: String, fvTablePath: String) -> Unit,
    onDismissFvTable: () -> Unit,
) {
    val hw = state.profile ?: return
    val voltSpec = hw.voltage
    val snap = state.snapshot

    state.inspectedFvTable?.let { table ->
        FvTableDialog(table = table, onDismiss = onDismissFvTable)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (voltSpec.backend == VoltageBackend.NONE) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.Bolt,
                    title = "Voltage Margin Control Unavailable",
                    message = "This kernel does not expose Wonderful Kernel's root-only voltage control or /sys/power/percent_margin. Flash Wonderful Kernel (with root) to adjust per-domain SRAM/ACPM voltage margins and inspect live ECT/SRAM FV tables.",
                    isError = false,
                )
            }
            return@LazyColumn
        }

        if (!voltSpec.writable) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.Bolt,
                    title = "Factory ASV / FV Tables (Read-Only)",
                    message = "Production Tensor ACPM firmware locks voltage margin writes (rej-margin-cmd) and hardware-protects APM SRAM. Live factory ASV / ECT frequency-voltage tables can still be inspected below.",
                    isError = false,
                )
            }

            val grouped = voltSpec.domains.groupBy { it.group }
            for ((groupName, domains) in grouped) {
                val inspectable = domains.filter { it.fvTablePath != null }
                if (inspectable.isEmpty()) continue
                item(key = "ro_hdr_$groupName") {
                    SectionHeader(
                        title = groupName,
                        icon = Icons.Rounded.TableChart,
                        tip = if (groupName == grouped.keys.firstOrNull()) SettingTips.voltageMargins else null,
                    )
                }
                item(key = "ro_card_$groupName") {
                    TonalCard {
                        inspectable.forEachIndexed { idx, domain ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            val fvPath = domain.fvTablePath!!
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInspectFvTable(domain.id, fvPath) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = domain.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "Domain: ${domain.id}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onInspectFvTable(domain.id, fvPath) },
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text("View FV table", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
            return@LazyColumn
        }

        if (state.bootSettings.uvGuardTripped) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.WarningAmber,
                    title = "Boot-Loop Guard Triggered",
                    message = "The previous boot did not finish applying voltage margins cleanly, so UV was skipped on boot. Dial back your margins before re-enabling Apply UV on Boot.",
                    isError = true,
                )
            }
        }

        item {
            TonalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (hw.socFamily == SocFamily.EXYNOS_9810 || voltSpec.backend == VoltageBackend.EXYNOS_PERCENT) {
                            "Exynos ACPM Voltage Margins"
                        } else {
                            "Tensor ACPM Voltage Margins"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    InfoTipButton(tip = SettingTips.voltageMargins)
                }
                Text(
                    text = "Live ${voltSpec.stepUv / 1000.0} mV steps with instant apply. Quick presets tune CPU + DSU + GPU domains together; fine-tune individual domains below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val canWrite = state.hasRoot && voltSpec.writable
                    val litLive = snap?.voltageMarginsUv?.get("lit") ?: 0
                    val bigLive = snap?.voltageMarginsUv?.get("big") ?: 0
                    for ((label, uv) in uvPresets) {
                        FilterChip(
                            selected = litLive == uv && bigLive == uv,
                            enabled = canWrite,
                            onClick = { onApplyVoltagePreset(uv, label) },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedButton(
                    onClick = onResetAll,
                    enabled = state.hasRoot && voltSpec.writable,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Reset all domains to 0 mV")
                }
            }
        }

        val grouped = voltSpec.domains.groupBy { it.group }
        val stepCount = ((voltSpec.maxUv - voltSpec.minUv) / voltSpec.stepUv) - 1

        for ((groupName, domains) in grouped) {
            item { SectionHeader(title = groupName, icon = Icons.Rounded.Bolt) }
            for (domain in domains) {
                item(key = "uv_${domain.id}") {
                    val liveUv = snap?.voltageMarginsUv?.get(domain.id) ?: 0
                    VoltageDomainCard(
                        domain = domain,
                        voltSpec = voltSpec,
                        stepCount = stepCount,
                        liveUv = liveUv,
                        canWrite = state.hasRoot && voltSpec.writable,
                        onApplyMargin = onApplyMargin,
                        onInspectFvTable = onInspectFvTable,
                    )
                }
            }
        }
    }
}

@Composable
private fun VoltageDomainCard(
    domain: VoltageDomainSpec,
    voltSpec: VoltageSpec,
    stepCount: Int,
    liveUv: Int,
    canWrite: Boolean,
    onApplyMargin: (domainId: String, path: String, uv: Int) -> Unit,
    onInspectFvTable: (domainId: String, fvTablePath: String) -> Unit,
) {
    var sliderUv by remember(domain.id) { mutableFloatStateOf(liveUv.toFloat()) }
    var dragging by remember(domain.id) { mutableStateOf(false) }

    // Keep slider synced with kernel readback only when user isn't actively dragging.
    LaunchedEffect(liveUv) {
        if (!dragging) {
            sliderUv = liveUv.toFloat()
        }
    }

    fun stepBy(deltaSteps: Int) {
        val next = (liveUv + deltaSteps * voltSpec.stepUv).coerceIn(voltSpec.minUv, voltSpec.maxUv)
        sliderUv = next.toFloat()
        onApplyMargin(domain.id, domain.marginPath, next)
    }

    val shownUv = sliderUv.roundToInt()

    TonalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = domain.label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "Active: ${MainViewModel.formatMv(liveUv)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = if (liveUv != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = MainViewModel.formatMv(shownUv),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
                color = when {
                    shownUv < 0 -> MaterialTheme.colorScheme.primary
                    shownUv > 0 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalIconButton(
                onClick = { stepBy(-1) },
                enabled = canWrite && liveUv > voltSpec.minUv,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "-6.25 mV", modifier = Modifier.size(18.dp))
            }

            Slider(
                value = sliderUv.coerceIn(voltSpec.minUv.toFloat(), voltSpec.maxUv.toFloat()),
                onValueChange = { raw ->
                    dragging = true
                    val snapped = (raw / voltSpec.stepUv).roundToInt() * voltSpec.stepUv
                    sliderUv = snapped.toFloat()
                },
                onValueChangeFinished = {
                    dragging = false
                    val target = (sliderUv / voltSpec.stepUv).roundToInt() * voltSpec.stepUv
                    onApplyMargin(domain.id, domain.marginPath, target)
                },
                valueRange = voltSpec.minUv.toFloat()..voltSpec.maxUv.toFloat(),
                steps = stepCount.coerceAtLeast(0),
                enabled = canWrite,
                modifier = Modifier.weight(1f),
            )

            FilledTonalIconButton(
                onClick = { stepBy(1) },
                enabled = canWrite && liveUv < voltSpec.maxUv,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "+6.25 mV", modifier = Modifier.size(18.dp))
            }
        }

        if (domain.fvTablePath != null || liveUv != 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (liveUv != 0) {
                    TextButton(
                        onClick = {
                            sliderUv = 0f
                            onApplyMargin(domain.id, domain.marginPath, 0)
                        },
                        enabled = canWrite,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text("Reset 0 mV", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Text(
                        text = if (canWrite) "Stock voltage" else "Firmware locked (read-only)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                domain.fvTablePath?.let { fvPath ->
                    FilledTonalButton(
                        onClick = { onInspectFvTable(domain.id, fvPath) },
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text("FV / ECT Table", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun FvTableDialog(
    table: FvTableInfo,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "ECT / SRAM FV Table (${table.domainId})",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ECT min: ${formatKhz(table.minKhz)} • max: ${formatKhz(table.maxKhz)} • margin: ${MainViewModel.formatMv(table.marginUv)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Freq", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text("Boot mV", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text("Live SRAM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(table.rows) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = formatKhz(row.freqKhz),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(
                                text = String.format("%.1f", row.bootUv / 1000.0),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(
                                text = String.format("%.1f", row.sramUv / 1000.0),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = if (row.sramUv != row.bootUv) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
