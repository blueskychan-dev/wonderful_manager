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
import org.wonderful.kernelmanager.hardware.GpuBackend
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.ChipSelector
import org.wonderful.kernelmanager.ui.components.DropdownSelectorRow
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SliderSettingRow
import org.wonderful.kernelmanager.ui.components.SwitchSettingRow
import org.wonderful.kernelmanager.ui.components.TonalCard
import org.wonderful.kernelmanager.ui.components.formatKhz
import kotlin.math.roundToInt

@Composable
fun ComputeScreen(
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
        item { SectionHeader("CPU Clusters") }

        for (spec in hw.clusters) {
            item(key = "cpu_${spec.policyId}") {
                val live = snap?.clusters?.find { it.policyId == spec.policyId }
                val freqOptions = spec.availableFreqsKhz.map { it.toString() to formatKhz(it) }

                TonalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${spec.label} • CPU ${spec.affectedCpus}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = formatKhz(live?.curKhz ?: 0L),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    DropdownSelectorRow(
                        label = "Min frequency",
                        selectedText = formatKhz(live?.minKhz ?: 0L),
                        options = freqOptions,
                        enabled = state.hasRoot,
                        onSelected = {
                            onApplySysfs("${spec.basePath}/scaling_min_freq", it, "${spec.label} min freq")
                        },
                    )
                    DropdownSelectorRow(
                        label = "Max frequency",
                        selectedText = formatKhz(live?.maxKhz ?: 0L),
                        options = freqOptions,
                        enabled = state.hasRoot,
                        onSelected = {
                            onApplySysfs("${spec.basePath}/scaling_max_freq", it, "${spec.label} max freq")
                        },
                    )
                    if (spec.availableGovernors.isNotEmpty()) {
                        ChipSelector(
                            label = "Governor",
                            selected = live?.governor,
                            options = spec.availableGovernors,
                            enabled = state.hasRoot,
                            onSelected = {
                                onApplySysfs("${spec.basePath}/scaling_governor", it, "${spec.label} governor")
                            },
                        )
                    }

                    live?.schedutilRateLimitUs?.let { rate ->
                        var sliderVal by remember(rate) { mutableFloatStateOf(rate.toFloat().coerceIn(500f, 10000f)) }
                        SliderSettingRow(
                            title = "schedutil rate limit",
                            valueLabel = "${sliderVal.roundToInt()} us",
                            value = sliderVal,
                            valueRange = 500f..10000f,
                            steps = 18,
                            enabled = state.hasRoot,
                            onValueChange = { sliderVal = (it / 500f).roundToInt() * 500f },
                            onValueChangeFinished = {
                                onApplySysfs(
                                    "${spec.basePath}/schedutil/rate_limit_us",
                                    sliderVal.roundToInt().toString(),
                                    "${spec.label} rate limit",
                                )
                            },
                        )
                    }
                }
            }
        }

        if (hw.hasPowerEfficientWq) {
            item {
                TonalCard {
                    SwitchSettingRow(
                        title = "Power-efficient workqueues",
                        subtitle = "Allow unbound workqueues to migrate to awake CPUs instead of waking idle cores",
                        checked = snap?.system?.powerEfficientWq == true,
                        enabled = state.hasRoot,
                        onCheckedChange = { enabled ->
                            onApplySysfs(
                                "/sys/module/workqueue/parameters/power_efficient",
                                if (enabled) "Y" else "N",
                                "power-efficient workqueues",
                            )
                        },
                    )
                }
            }
        }

        if (hw.gpu.backend != GpuBackend.NONE) {
            item { SectionHeader("GPU") }
            item {
                val gpu = snap?.gpu
                val freqOptions = hw.gpu.availableFreqsKhz.map { it.toString() to formatKhz(it) }
                val minNode = if (hw.gpu.backend == GpuBackend.PIXEL_MALI) "scaling_min_freq" else "min_clock"
                val maxNode = if (hw.gpu.backend == GpuBackend.PIXEL_MALI) "scaling_max_freq" else "max_clock"
                val govNode = if (hw.gpu.backend == GpuBackend.PIXEL_MALI) "governor" else "dvfs_governor"

                TonalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (hw.gpu.backend == GpuBackend.PIXEL_MALI) "Pixel Mali GPU" else "Exynos Mali GPU",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = formatKhz(gpu?.curKhz ?: 0L) +
                                (gpu?.utilizationPct?.let { " • $it%" } ?: ""),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    DropdownSelectorRow(
                        label = "Min frequency",
                        selectedText = formatKhz(gpu?.minKhz ?: 0L),
                        options = freqOptions,
                        enabled = state.hasRoot,
                        onSelected = {
                            onApplySysfs("${hw.gpu.basePath}/$minNode", it, "GPU min freq")
                        },
                    )
                    DropdownSelectorRow(
                        label = "Max frequency",
                        selectedText = formatKhz(gpu?.maxKhz ?: 0L),
                        options = freqOptions,
                        enabled = state.hasRoot,
                        onSelected = {
                            onApplySysfs("${hw.gpu.basePath}/$maxNode", it, "GPU max freq")
                        },
                    )
                    if (hw.gpu.availableGovernors.isNotEmpty()) {
                        ChipSelector(
                            label = "Governor",
                            selected = gpu?.governor,
                            options = hw.gpu.availableGovernors,
                            enabled = state.hasRoot,
                            onSelected = {
                                onApplySysfs("${hw.gpu.basePath}/$govNode", it, "GPU governor")
                            },
                        )
                    }

                    if (hw.gpu.hasHeadroom && gpu?.headroom != null) {
                        var hr by remember(gpu.headroom) {
                            mutableFloatStateOf(gpu.headroom.toFloat().coerceIn(0f, 5000f))
                        }
                        SliderSettingRow(
                            title = "Capacity headroom",
                            valueLabel = "${hr.roundToInt()}",
                            value = hr,
                            valueRange = 0f..5000f,
                            steps = 9,
                            enabled = state.hasRoot,
                            onValueChange = { hr = (it / 500f).roundToInt() * 500f },
                            onValueChangeFinished = {
                                onApplySysfs(
                                    "${hw.gpu.basePath}/capacity_headroom",
                                    hr.roundToInt().toString(),
                                    "GPU headroom",
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
