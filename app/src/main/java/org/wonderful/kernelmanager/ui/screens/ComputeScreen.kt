package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.wonderful.kernelmanager.data.CpuTimeInStateSnapshot
import org.wonderful.kernelmanager.data.SystemDiagnostics
import org.wonderful.kernelmanager.data.ThermalMode
import org.wonderful.kernelmanager.data.TuningProfile
import org.wonderful.kernelmanager.hardware.GpuBackend
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.ChipSelector
import org.wonderful.kernelmanager.ui.components.DropdownSelectorRow
import org.wonderful.kernelmanager.ui.components.ExpandableSectionCard
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.SettingTips
import org.wonderful.kernelmanager.ui.components.SliderSettingRow
import org.wonderful.kernelmanager.ui.components.SwitchSettingRow
import org.wonderful.kernelmanager.ui.components.TonalCard
import org.wonderful.kernelmanager.ui.components.formatKhz
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComputeScreen(
    state: MainUiState,
    onApplySysfs: (path: String, value: String, label: String?) -> Unit,
    onApplyProfile: (TuningProfile) -> Unit,
    onSetThermalMode: (ThermalMode) -> Unit,
) {
    val hw = state.profile ?: return
    val snap = state.snapshot

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "profiles_hdr") {
            SectionHeader(
                title = "Quick profiles",
                icon = Icons.Rounded.Tune,
                tip = SettingTips.profiles,
            )
        }
        item(key = "profiles_card") {
            TonalCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (preset in TuningProfile.entries) {
                        val selected = state.bootSettings.activeProfile == preset.title
                        val profileIcon = when (preset) {
                            TuningProfile.BATTERY -> Icons.Rounded.BatterySaver
                            TuningProfile.BALANCED -> Icons.Rounded.Balance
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

        if (hw.thermalControl.supported) {
            item(key = "thermal_hdr") {
                SectionHeader(
                    title = "Thermal throttling",
                    icon = Icons.Rounded.Thermostat,
                    tip = SettingTips.thermalControl,
                )
            }
            item(key = "thermal_card") {
                TonalCard {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (mode in ThermalMode.entries) {
                            val selected = state.thermalMode == mode
                            val modeIcon = when (mode) {
                                ThermalMode.STOCK -> Icons.Rounded.Thermostat
                                ThermalMode.RELAXED -> Icons.Rounded.Speed
                                ThermalMode.BYPASS -> Icons.Rounded.LocalFireDepartment
                            }
                            FilterChip(
                                selected = selected,
                                enabled = state.hasRoot && !state.busy,
                                onClick = { onSetThermalMode(mode) },
                                label = { Text(mode.shortLabel) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (selected) Icons.Rounded.Check else modeIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                                    )
                                },
                            )
                        }
                    }
                    Text(
                        text = state.thermalMode.subtitleFor(hw.socFamily) + " · Resets to Stock on reboot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.thermalMode == ThermalMode.BYPASS) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Soft thermal throttling bypassed. Use a phone cooler or short benchmarks only, as the device will run hotter. Hardware 115°C emergency trip remains active.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "CPU Clusters",
                icon = Icons.Rounded.Memory,
                tip = SettingTips.cpuClusters,
            )
        }

        if (hw.clusters.isEmpty()) {
            item {
                TonalCard {
                    Text(
                        text = "CPU frequency policies are not readable without root on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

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

                    val rlGov = live?.rateLimitGov ?: "schedutil"
                    live?.schedutilRateLimitUs?.let { rate ->
                        var sliderVal by remember(rate) { mutableFloatStateOf(rate.toFloat().coerceIn(500f, 10000f)) }
                        SliderSettingRow(
                            title = "$rlGov rate limit",
                            valueLabel = "${sliderVal.roundToInt()} us",
                            value = sliderVal,
                            valueRange = 500f..10000f,
                            steps = 18,
                            enabled = state.hasRoot,
                            tip = SettingTips.schedutilRateLimit,
                            onValueChange = { sliderVal = (it / 500f).roundToInt() * 500f },
                            onValueChangeFinished = {
                                onApplySysfs(
                                    "${spec.basePath}/$rlGov/rate_limit_us",
                                    sliderVal.roundToInt().toString(),
                                    "${spec.label} rate limit",
                                )
                            },
                        )
                    }

                    live?.schedutilUpRateLimitUs?.let { rate ->
                        var upVal by remember(rate) { mutableFloatStateOf(rate.toFloat().coerceIn(0f, 10000f)) }
                        SliderSettingRow(
                            title = "$rlGov up rate limit",
                            valueLabel = "${upVal.roundToInt()} us",
                            value = upVal,
                            valueRange = 0f..10000f,
                            steps = 19,
                            enabled = state.hasRoot,
                            onValueChange = { upVal = (it / 500f).roundToInt() * 500f },
                            onValueChangeFinished = {
                                onApplySysfs("${spec.basePath}/$rlGov/up_rate_limit_us", upVal.roundToInt().toString(), "${spec.label} up rate")
                            },
                        )
                    }

                    live?.schedutilDownRateLimitUs?.let { rate ->
                        var downVal by remember(rate) { mutableFloatStateOf(rate.toFloat().coerceIn(0f, 20000f)) }
                        SliderSettingRow(
                            title = "$rlGov down rate limit",
                            valueLabel = "${downVal.roundToInt()} us",
                            value = downVal,
                            valueRange = 0f..20000f,
                            steps = 19,
                            enabled = state.hasRoot,
                            onValueChange = { downVal = (it / 1000f).roundToInt() * 1000f },
                            onValueChangeFinished = {
                                onApplySysfs("${spec.basePath}/$rlGov/down_rate_limit_us", downVal.roundToInt().toString(), "${spec.label} down rate")
                            },
                        )
                    }
                }
            }
        }

        val misc = hw.miscControl
        val hasSchedCard = hw.hasPowerEfficientWq || misc.hasUclamp || misc.hasSchedAutogroup ||
            misc.hasSchedChildRunsFirst || misc.hasSchedBore || hw.hasExynosHotplug || hw.hasExynosCstate
        if (hasSchedCard) {
            item(key = "sched_hdr") {
                SectionHeader(
                    title = "Scheduler, boost & power",
                    icon = Icons.Rounded.Tune,
                    tip = if (misc.hasUclamp) SettingTips.uclamp else SettingTips.powerEfficientWq,
                )
            }
            item(key = "sched_card") {
                val sys = snap?.system
                TonalCard {
                    if (hw.hasPowerEfficientWq) {
                        SwitchSettingRow(
                            title = "Power-efficient workqueues",
                            subtitle = "Migrate unbound workqueues to awake CPUs instead of waking idle cores",
                            checked = sys?.powerEfficientWq == true,
                            enabled = state.hasRoot,
                            tip = SettingTips.powerEfficientWq,
                            onCheckedChange = { enabled ->
                                onApplySysfs(
                                    "/sys/module/workqueue/parameters/power_efficient",
                                    if (enabled) "Y" else "N",
                                    "power-efficient workqueues",
                                )
                            },
                        )
                    }
                    if (misc.hasUclamp && sys?.uclampMin != null) {
                        var minU by remember(sys.uclampMin) { mutableFloatStateOf(sys.uclampMin.toFloat().coerceIn(0f, 1024f)) }
                        SliderSettingRow(
                            title = "Max allowed UCLAMP boost (sched_util_clamp_min)",
                            valueLabel = "${minU.roundToInt()} (${(minU / 10.24f).roundToInt()}%)",
                            value = minU,
                            valueRange = 0f..1024f,
                            steps = 15,
                            enabled = state.hasRoot,
                            tip = SettingTips.uclamp,
                            onValueChange = { minU = (it / 64f).roundToInt() * 64f },
                            onValueChangeFinished = {
                                onApplySysfs("/proc/sys/kernel/sched_util_clamp_min", minU.roundToInt().toString(), "UCLAMP min cap")
                            },
                        )
                    }
                    if (misc.hasUclamp && sys?.uclampMax != null) {
                        var maxU by remember(sys.uclampMax) { mutableFloatStateOf(sys.uclampMax.toFloat().coerceIn(128f, 1024f)) }
                        SliderSettingRow(
                            title = "Global UCLAMP max ceiling (sched_util_clamp_max)",
                            valueLabel = "${maxU.roundToInt()} (${(maxU / 10.24f).roundToInt()}%)",
                            value = maxU,
                            valueRange = 128f..1024f,
                            steps = 13,
                            enabled = state.hasRoot,
                            onValueChange = { maxU = (it / 64f).roundToInt() * 64f },
                            onValueChangeFinished = {
                                onApplySysfs("/proc/sys/kernel/sched_util_clamp_max", maxU.roundToInt().toString(), "UCLAMP max")
                            },
                        )
                    }
                    if (misc.hasSchedAutogroup && sys?.schedAutogroup != null) {
                        SwitchSettingRow(
                            title = "Scheduler autogroup",
                            subtitle = "Groups interactive sessions to improve desktop/foreground responsiveness",
                            checked = sys.schedAutogroup,
                            enabled = state.hasRoot,
                            onCheckedChange = {
                                onApplySysfs("/proc/sys/kernel/sched_autogroup_enabled", if (it) "1" else "0", "sched_autogroup")
                            },
                        )
                    }
                    if (misc.hasSchedChildRunsFirst && sys?.schedChildRunsFirst != null) {
                        SwitchSettingRow(
                            title = "Child runs first after fork",
                            subtitle = "Schedules newly forked processes before parent",
                            checked = sys.schedChildRunsFirst,
                            enabled = state.hasRoot,
                            onCheckedChange = {
                                onApplySysfs("/proc/sys/kernel/sched_child_runs_first", if (it) "1" else "0", "child_runs_first")
                            },
                        )
                    }
                    if (misc.hasSchedBore && sys?.schedBore != null) {
                        SwitchSettingRow(
                            title = "BORE CPU scheduler",
                            subtitle = "Burst-Oriented Response Enhancer prioritizes short interactive tasks",
                            checked = sys.schedBore,
                            enabled = state.hasRoot,
                            onCheckedChange = {
                                onApplySysfs("/proc/sys/kernel/sched_bore", if (it) "1" else "0", "BORE scheduler")
                            },
                        )
                    }
                    if (hw.hasExynosHotplug && sys?.exynosHotplug != null) {
                        SwitchSettingRow(
                            title = "Exynos CPU hotplug",
                            subtitle = "Dynamically offlines idle CPU cores",
                            checked = sys.exynosHotplug,
                            enabled = state.hasRoot,
                            onCheckedChange = {
                                onApplySysfs("/sys/power/cpuhotplug/enabled", if (it) "1" else "0", "CPU hotplug")
                            },
                        )
                    }
                    if (hw.hasExynosCstate && sys?.exynosCstate != null) {
                        SwitchSettingRow(
                            title = "Exynos deep C-states",
                            subtitle = "Allow deeper CPU sleep states when idle",
                            checked = sys.exynosCstate,
                            enabled = state.hasRoot,
                            onCheckedChange = {
                                onApplySysfs("/sys/power/cstate_control", if (it) "1" else "0", "C-state control")
                            },
                        )
                    }
                }
            }
        }

        if (hw.gpu.backend != GpuBackend.NONE) {
            item {
                SectionHeader(
                    title = "GPU",
                    icon = Icons.Rounded.GraphicEq,
                    tip = SettingTips.gpuControl,
                )
            }
            item {
                val gpu = snap?.gpu
                val mul = hw.gpu.freqWriteMultiplier.coerceAtLeast(1L)
                val freqOptions = hw.gpu.availableFreqsKhz.map { (it * mul).toString() to formatKhz(it) }
                val minNode = hw.gpu.minClockNode
                val maxNode = hw.gpu.maxClockNode
                val govNode = when (hw.gpu.backend) {
                    GpuBackend.PIXEL_MALI, GpuBackend.GENERIC_DEVFREQ -> "governor"
                    GpuBackend.EXYNOS_MALI -> "dvfs_governor"
                    GpuBackend.ADRENO_KGSL -> "devfreq/governor"
                    GpuBackend.NONE -> "governor"
                }
                val gpuTitle = hw.gpu.displayName.ifBlank {
                    when (hw.gpu.backend) {
                        GpuBackend.PIXEL_MALI -> "Pixel Mali GPU"
                        GpuBackend.EXYNOS_MALI -> "Exynos Mali GPU"
                        GpuBackend.ADRENO_KGSL -> "Adreno GPU"
                        GpuBackend.GENERIC_DEVFREQ -> "GPU"
                        GpuBackend.NONE -> "GPU"
                    }
                }

                TonalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = gpuTitle,
                            style = MaterialTheme.typography.titleSmall,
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
                            onSelected = { selectedGov ->
                                val writeVal = if (hw.gpu.governorUsesIndex) {
                                    val idx = hw.gpu.availableGovernors.indexOf(selectedGov)
                                    if (idx >= 0) idx.toString() else selectedGov
                                } else {
                                    selectedGov
                                }
                                onApplySysfs("${hw.gpu.basePath}/$govNode", writeVal, "GPU governor")
                            },
                        )
                    }

                    if (hw.gpu.hasHighspeedClock && gpu?.highspeedClockKhz != null && freqOptions.isNotEmpty()) {
                        DropdownSelectorRow(
                            label = "Highspeed boost clock",
                            selectedText = formatKhz(gpu.highspeedClockKhz),
                            options = freqOptions,
                            enabled = state.hasRoot,
                            onSelected = {
                                onApplySysfs("${hw.gpu.basePath}/highspeed_clock", it, "GPU highspeed clock")
                            },
                        )
                    }

                    if (hw.gpu.hasHighspeedLoad && gpu?.highspeedLoad != null) {
                        var hsLoad by remember(gpu.highspeedLoad) {
                            mutableFloatStateOf(gpu.highspeedLoad.toFloat().coerceIn(50f, 100f))
                        }
                        SliderSettingRow(
                            title = "Highspeed boost load",
                            valueLabel = "${hsLoad.roundToInt()}%",
                            value = hsLoad,
                            valueRange = 50f..100f,
                            steps = 9,
                            enabled = state.hasRoot,
                            onValueChange = { hsLoad = (it / 5f).roundToInt() * 5f },
                            onValueChangeFinished = {
                                onApplySysfs(
                                    "${hw.gpu.basePath}/highspeed_load",
                                    hsLoad.roundToInt().toString(),
                                    "GPU highspeed load",
                                )
                            },
                        )
                    }

                    if (hw.gpu.hasDvfsPeriod && gpu?.dvfsPeriodMs != null) {
                        ChipSelector(
                            label = "DVFS poll period (ms)",
                            selected = gpu.dvfsPeriodMs.toString(),
                            options = listOf("8", "10", "16", "20", "30"),
                            enabled = state.hasRoot,
                            showCurrentValue = true,
                            onSelected = {
                                onApplySysfs("${hw.gpu.basePath}/dvfs_period", it, "GPU DVFS period")
                            },
                        )
                    }

                    if (hw.gpu.hasShaderPwroffTimeout && gpu?.shaderPwroffUs != null) {
                        ChipSelector(
                            label = "Shader power-off timeout (us)",
                            selected = gpu.shaderPwroffUs.toString(),
                            options = listOf("800", "2000", "4000", "8000"),
                            enabled = state.hasRoot,
                            showCurrentValue = true,
                            onSelected = {
                                onApplySysfs("${hw.gpu.basePath}/mcu_shader_pwroff_timeout", it, "GPU shader wake timeout")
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
                            tip = SettingTips.gpuControl,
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

                    if (hw.gpu.hasHistoryDepth && gpu?.historyDepth != null) {
                        ChipSelector(
                            label = "DVFS history depth",
                            selected = gpu.historyDepth.toString(),
                            options = listOf("1", "2", "4", "8", "12"),
                            enabled = state.hasRoot,
                            showCurrentValue = true,
                            onSelected = {
                                onApplySysfs("${hw.gpu.basePath}/capacity_history_depth", it, "GPU history depth")
                            },
                        )
                    }

                    if (hw.gpu.hasPowerPolicy && !gpu?.availablePowerPolicies.isNullOrEmpty()) {
                        ChipSelector(
                            label = "GPU power policy",
                            selected = gpu?.powerPolicy,
                            options = gpu!!.availablePowerPolicies,
                            enabled = state.hasRoot,
                            onSelected = {
                                onApplySysfs("${hw.gpu.basePath}/power_policy", it, "GPU power policy")
                            },
                        )
                    }

                    if (hw.gpu.hasAdrenoThrottling && gpu?.adrenoThrottling != null) {
                        SwitchSettingRow(
                            title = "Adreno KGSL thermal throttling",
                            subtitle = "Disable to avoid aggressive KGSL clock drops during sustained GPU/iDroid load",
                            checked = gpu.adrenoThrottling,
                            enabled = state.hasRoot,
                            onCheckedChange = { enabled ->
                                onApplySysfs(
                                    "${hw.gpu.basePath}/throttling",
                                    if (enabled) "1" else "0",
                                    "Adreno throttling",
                                )
                            },
                        )
                    }

                    if (hw.gpu.hasAdrenoBoost && gpu?.adrenoBoost != null) {
                        val boostLabels = listOf("Off", "Low", "Medium", "High")
                        ChipSelector(
                            label = "Adreno boost",
                            selected = boostLabels.getOrNull(gpu.adrenoBoost) ?: gpu.adrenoBoost.toString(),
                            options = boostLabels,
                            enabled = state.hasRoot,
                            onSelected = { label ->
                                val idx = boostLabels.indexOf(label).coerceAtLeast(0)
                                onApplySysfs("${hw.gpu.basePath}/adrenoboost", idx.toString(), "Adreno boost")
                            },
                        )
                    }

                    if (hw.gpu.hasAdrenoForceClk && gpu?.adrenoForceClk != null) {
                        SwitchSettingRow(
                            title = "Keep GPU clocks awake",
                            subtitle = "Disables KGSL clock gating between frames (increases idle power draw)",
                            checked = gpu.adrenoForceClk,
                            enabled = state.hasRoot,
                            onCheckedChange = { enabled ->
                                onApplySysfs(
                                    "${hw.gpu.basePath}/force_clk_on",
                                    if (enabled) "1" else "0",
                                    "GPU force clocks",
                                )
                            },
                        )
                    }

                    if (hw.gpu.hasAdrenoPwrlevel && gpu?.adrenoDefaultPwrlevel != null && hw.gpu.adrenoNumPwrlevels > 0) {
                        val maxLvl = (hw.gpu.adrenoNumPwrlevels - 1).coerceAtLeast(0)
                        val opts = (0..maxLvl).map { it.toString() }
                        ChipSelector(
                            label = "Adreno default power level (0 = highest)",
                            selected = gpu.adrenoDefaultPwrlevel.toString(),
                            options = opts,
                            enabled = state.hasRoot,
                            showCurrentValue = true,
                            onSelected = {
                                onApplySysfs("${hw.gpu.basePath}/default_pwrlevel", it, "Adreno default pwrlevel")
                            },
                        )
                    }

                    if (hw.gpu.hasAdrenoForceBus && gpu?.adrenoForceBus != null) {
                        SwitchSettingRow(
                            title = "Keep GPU memory bus awake",
                            subtitle = "Holds Adreno bus vote active for lower frame-time jitter",
                            checked = gpu.adrenoForceBus,
                            enabled = state.hasRoot,
                            onCheckedChange = { enabled ->
                                onApplySysfs(
                                    "${hw.gpu.basePath}/force_bus_on",
                                    if (enabled) "1" else "0",
                                    "GPU force bus",
                                )
                            },
                        )
                    }
                }
            }
        }

        // CPU Time-in-State & Deep Sleep (CpuSpy)
        if (hw.clusters.isNotEmpty()) {
            item(key = "cpu_tis") {
                val scope = rememberCoroutineScope()
                var tisRaw by remember { mutableStateOf<CpuTimeInStateSnapshot?>(null) }
                var tisBase by remember { mutableStateOf<CpuTimeInStateSnapshot?>(null) }
                LaunchedEffect(hw.clusters.size, state.hasRoot) {
                    tisRaw = runCatching { SystemDiagnostics.readCpuTimeInState(hw) }.getOrNull()
                }
                val view = tisRaw?.subtract(tisBase)
                val sleepPct = view?.let {
                    if (it.totalElapsedMs > 0L) ((it.deepSleepMs * 100f) / it.totalElapsedMs).roundToInt() else 0
                }
                ExpandableSectionCard(
                    title = "CPU Time in State & Deep Sleep",
                    subtitle = if (view != null) {
                        "Deep sleep ${SystemDiagnostics.formatDurationMs(view.deepSleepMs)} ($sleepPct%)"
                    } else {
                        "Tap to inspect frequency residency"
                    },
                    icon = Icons.Rounded.History,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    tisRaw = runCatching { SystemDiagnostics.readCpuTimeInState(hw) }.getOrNull()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Refresh")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val fresh = runCatching { SystemDiagnostics.readCpuTimeInState(hw) }.getOrNull()
                                    tisRaw = fresh
                                    tisBase = fresh
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Reset timer")
                        }
                    }
                    if (view != null) {
                        val total = view.totalElapsedMs.coerceAtLeast(1L)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Deep sleep", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${SystemDiagnostics.formatDurationMs(view.deepSleepMs)} ($sleepPct%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (view.deepSleepMs.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        for (cl in view.clusters) {
                            HorizontalDivider()
                            Text(
                                text = cl.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            val activeTotal = cl.totalActiveMs.coerceAtLeast(1L)
                            val nonZero = cl.states.filter { it.second > 0L }.sortedByDescending { it.second }.take(8)
                            if (nonZero.isEmpty()) {
                                Text(
                                    text = "No transitions recorded since reset.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                for ((freqKhz, durMs) in nonZero) {
                                    val pct = ((durMs * 100f) / activeTotal).roundToInt()
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = formatKhz(freqKhz),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                            )
                                            Text(
                                                text = "${SystemDiagnostics.formatDurationMs(durMs)} ($pct%)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (durMs.toFloat() / activeTotal.toFloat()).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // SoC Buses & Devfreq (MIF / INT / DISP / TPU / DSU / LLCC)
        if (hw.devfreqBuses.isNotEmpty()) {
            item(key = "bus_hdr") {
                SectionHeader(
                    title = "SoC buses & devfreq",
                    icon = Icons.Rounded.DeveloperBoard,
                    tip = SettingTips.devfreqBuses,
                )
            }
            for (bus in hw.devfreqBuses) {
                item(key = "bus_${bus.name}") {
                    val live = snap?.devfreqBuses?.find { it.name == bus.name }
                    val curMhz = formatDevfreqHz(live?.curFreqHz ?: 0L)
                    val freqOpts = bus.availableFreqsHz.map { it.toString() to formatDevfreqHz(it) }
                    ExpandableSectionCard(
                        title = bus.label,
                        subtitle = "$curMhz" + (live?.governor?.let { " · $it" } ?: ""),
                        icon = Icons.Rounded.DeveloperBoard,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Current clock", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(curMhz, style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                        }
                        DropdownSelectorRow(
                            label = "Min frequency",
                            selectedText = formatDevfreqHz(live?.minFreqHz ?: 0L),
                            options = freqOpts,
                            enabled = state.hasRoot,
                            onSelected = { onApplySysfs("${bus.basePath}/${bus.minFreqNode}", it, "${bus.label} min freq") },
                        )
                        if (bus.maxFreqWritable) {
                            DropdownSelectorRow(
                                label = "Max frequency",
                                selectedText = formatDevfreqHz(live?.maxFreqHz ?: 0L),
                                options = freqOpts,
                                enabled = state.hasRoot,
                                onSelected = { onApplySysfs("${bus.basePath}/max_freq", it, "${bus.label} max freq") },
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Max frequency", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatDevfreqHz(live?.maxFreqHz ?: 0L), style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (bus.availableGovernors.isNotEmpty()) {
                            HorizontalDivider()
                            ChipSelector(
                                label = "Governor",
                                selected = live?.governor,
                                options = bus.availableGovernors,
                                enabled = state.hasRoot,
                                onSelected = { onApplySysfs("${bus.basePath}/governor", it, "${bus.label} governor") },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatDevfreqHz(raw: Long): String {
    if (raw <= 0L) return "--"
    // Some Exynos/Pixel devfreq nodes report kHz (<= 10_000_000), others Hz (> 10_000_000)
    val khz = if (raw > 10_000_000L) raw / 1000L else raw
    return formatKhz(khz)
}
