package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.data.FvTableInfo
import org.wonderful.kernelmanager.hardware.VoltageBackend
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.MainViewModel
import org.wonderful.kernelmanager.ui.components.AlertBannerCard
import org.wonderful.kernelmanager.ui.components.InfoTipButton
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SettingTips
import org.wonderful.kernelmanager.ui.components.SliderSettingRow
import org.wonderful.kernelmanager.ui.components.TonalCard
import org.wonderful.kernelmanager.ui.components.formatKhz
import kotlin.math.roundToInt

@Composable
fun VoltageScreen(
    state: MainUiState,
    onApplyMargin: (domainId: String, path: String, uv: Int) -> Unit,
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (voltSpec.backend == VoltageBackend.NONE) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.Bolt,
                    title = "Voltage Margin Control Unavailable",
                    message = "This kernel does not expose /sys/kernel/wonderful/volt_margin or /sys/power/percent_margin. Flash Wonderful Kernel (with root) to adjust per-domain ACPM voltage margins and inspect live ECT/SRAM FV tables.",
                    isError = false,
                )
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
                        text = if (voltSpec.backend == VoltageBackend.WONDERFUL_TENSOR) {
                            "Tensor ACPM Voltage Margins"
                        } else {
                            "Exynos ACPM Voltage Margins"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    InfoTipButton(tip = SettingTips.voltageMargins)
                }
                Text(
                    text = "Adjusts per-domain ACPM margin in ${voltSpec.stepUv / 1000.0} mV steps. Start gently (-12.5 mV) and stress-test before enabling Apply UV on Boot. Tap FV / ECT Table to check live SRAM voltage readback.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onResetAll,
                    enabled = state.hasRoot,
                    shape = RoundedCornerShape(12.dp),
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
                    var draftUv by remember(domain.id, liveUv) { mutableFloatStateOf(liveUv.toFloat()) }

                    TonalCard {
                        SliderSettingRow(
                            title = domain.label,
                            valueLabel = MainViewModel.formatMv(draftUv.roundToInt()),
                            value = draftUv,
                            valueRange = voltSpec.minUv.toFloat()..voltSpec.maxUv.toFloat(),
                            steps = stepCount.coerceAtLeast(0),
                            enabled = state.hasRoot,
                            onValueChange = { raw ->
                                val snapped = (raw / voltSpec.stepUv).roundToInt() * voltSpec.stepUv
                                draftUv = snapped.toFloat()
                            },
                            onValueChangeFinished = {
                                val target = (draftUv / voltSpec.stepUv).roundToInt() * voltSpec.stepUv
                                onApplyMargin(domain.id, domain.marginPath, target)
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Live: ${MainViewModel.formatMv(liveUv)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            domain.fvTablePath?.let { fvPath ->
                                FilledTonalButton(
                                    onClick = { onInspectFvTable(domain.id, fvPath) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text("FV / ECT Table", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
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
