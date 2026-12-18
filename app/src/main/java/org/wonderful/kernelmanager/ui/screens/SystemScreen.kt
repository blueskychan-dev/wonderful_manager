package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.data.FlashTargetSlot
import org.wonderful.kernelmanager.data.KernelFlasher
import org.wonderful.kernelmanager.data.MemoryCleanMode
import org.wonderful.kernelmanager.hardware.GpuBackend
import org.wonderful.kernelmanager.hardware.SocFamily
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.theme.ThemeMode
import org.wonderful.kernelmanager.ui.components.AlertBannerCard
import org.wonderful.kernelmanager.ui.components.ChipSelector
import org.wonderful.kernelmanager.ui.components.ExpandableSectionCard
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.components.InfoTipButton
import org.wonderful.kernelmanager.ui.components.SettingTips
import org.wonderful.kernelmanager.ui.components.SliderSettingRow
import org.wonderful.kernelmanager.ui.components.StatusPill
import org.wonderful.kernelmanager.ui.components.SwitchSettingRow
import kotlin.math.abs
import kotlin.math.roundToInt

private val zramSizeOptions = listOf(
    "Off" to 0,
    "2 GB" to 2048,
    "4 GB" to 4096,
    "6 GB" to 6144,
    "8 GB" to 8192,
    "10 GB" to 10240,
    "12 GB" to 12288,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemScreen(
    state: MainUiState,
    onApplySysfs: (path: String, value: String, label: String?) -> Unit,
    onSwitchZramAlgo: (String) -> Unit,
    onResizeZram: (Int) -> Unit,
    onCleanMemory: (MemoryCleanMode) -> Unit,
    onRunFstrim: () -> Unit,
    onSetSelinuxEnforcing: (Boolean) -> Unit,
    onSetIdroidMode: (Boolean) -> Unit,
    onSetPixelPkvmDisabled: (Boolean) -> Unit = {},
    onRequestFlashKernel: (FlashTargetSlot) -> Unit,
    onBackupBootPartitions: (FlashTargetSlot) -> Unit,
    onReboot: (String) -> Unit,
    onRequestExportProfile: () -> Unit,
    onRequestImportProfile: () -> Unit,
    onRequestImportProfileUrl: () -> Unit = {},
    onOpenScriptModules: () -> Unit = {},
    onOpenAppProfiles: () -> Unit = {},
    onOpenLogViewer: () -> Unit = {},
    onSetApplyOnBoot: (Boolean) -> Unit,
    onSetApplyVoltageOnBoot: (Boolean) -> Unit,
    onSetBootDelay: (Int) -> Unit,
    onClearSaved: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onOpenThemePicker: () -> Unit,
) {
    val hw = state.profile ?: return
    val sys = state.snapshot?.system
    val boot = state.bootSettings
    val virt = hw.features.virtualization

    var pendingRebootMode by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingPkvmToggle by remember { mutableStateOf<Boolean?>(null) }

    pendingPkvmToggle?.let { disablePkvm ->
        AlertDialog(
            onDismissRequest = { pendingPkvmToggle = null },
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null) },
            title = { Text(if (disablePkvm) "Disable pKVM for QEMU?" else "Restore Protected KVM?") },
            text = {
                Text(
                    if (disablePkvm) {
                        "Patches only the active boot partition to switch pKVM to standard nVHE on next boot (fixes QEMU -EPERM on readonly/dirty-log memslots). vendor_boot and dm-verity stay untouched."
                    } else {
                        "Restores stock Protected KVM (pKVM) mode in the active boot partition on next boot."
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPkvmToggle = null
                        onSetPixelPkvmDisabled(disablePkvm)
                    },
                ) {
                    Text("Patch boot")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPkvmToggle = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    pendingRebootMode?.let { (label, mode) ->
        AlertDialog(
            onDismissRequest = { pendingRebootMode = null },
            icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
            title = { Text("Confirm $label") },
            text = { Text("Are you sure you want to $label now? Any unsaved app state will be closed.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRebootMode = null
                        onReboot(mode)
                    },
                ) {
                    Text("Reboot")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRebootMode = null }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (boot.uvGuardTripped) {
            item {
                AlertBannerCard(
                    icon = Icons.Rounded.WarningAmber,
                    title = "UV Boot-Loop Guard Tripped",
                    message = "A previous boot failed while applying voltage margins. UV apply-on-boot was skipped automatically for safety.",
                    isError = true,
                )
            }
        }

        // 1. Kernel Flasher & Backups (expanded by default — quick access!)
        item {
            val activeSlot = KernelFlasher.normalizeSlot(hw.deviceInfo.activeSlot)
            val inactiveSlot = KernelFlasher.oppositeSlot(activeSlot)
            val isAb = activeSlot != null && inactiveSlot != null
            ExpandableSectionCard(
                title = "Kernel Flasher & Backups",
                subtitle = if (isAb) {
                    "A/B active $activeSlot • inactive $inactiveSlot (After OTA) • Backups"
                } else {
                    "Flash AnyKernel3 ZIP • Backup boot partitions • Power menu"
                },
                icon = Icons.Rounded.SystemUpdate,
                tip = SettingTips.kernelFlasher,
                initiallyExpanded = true,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { onRequestFlashKernel(FlashTargetSlot.ACTIVE) },
                        enabled = state.hasRoot && !state.busy,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isAb) "Flash ($activeSlot)" else "Flash ZIP")
                    }
                    OutlinedButton(
                        onClick = { onBackupBootPartitions(FlashTargetSlot.ACTIVE) },
                        enabled = state.hasRoot && !state.busy,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup Boot")
                    }
                }
                if (isAb) {
                    OutlinedButton(
                        onClick = { onRequestFlashKernel(FlashTargetSlot.INACTIVE) },
                        enabled = state.hasRoot && !state.busy,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Flash to Inactive Slot ($inactiveSlot · After OTA)")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { pendingRebootMode = "reboot" to "" },
                        enabled = state.hasRoot,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reboot")
                    }
                    OutlinedButton(
                        onClick = { pendingRebootMode = "reboot to Bootloader" to "bootloader" },
                        enabled = state.hasRoot,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Bootloader")
                    }
                    OutlinedButton(
                        onClick = { pendingRebootMode = "reboot to Recovery" to "recovery" },
                        enabled = state.hasRoot,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Recovery")
                    }
                }
            }
        }

        // 1b. Script Modules, Per-App Profiles & Kernel Logs
        item(key = "tools_hub") {
            val modCount = state.scriptModules.size
            val ruleCount = state.appProfileRules.size
            val watcherStr = if (state.appWatcherEnabled) "Watcher on" else "Watcher off"
            ExpandableSectionCard(
                title = "Modules, Per-App Rules & Logs",
                subtitle = "$modCount script module(s) • $ruleCount app rule(s) ($watcherStr)",
                icon = Icons.Rounded.Extension,
                initiallyExpanded = true,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(onClick = onOpenScriptModules) {
                        Icon(Icons.Rounded.Extension, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Script Modules ($modCount)")
                    }
                    OutlinedButton(onClick = onOpenAppProfiles) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Per-App Profiles ($ruleCount)")
                    }
                    OutlinedButton(onClick = onOpenLogViewer) {
                        Icon(Icons.AutoMirrored.Rounded.Article, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kernel Logs")
                    }
                }
            }
        }

        // 2. Virtualization (KVM / QEMU / containers; iDroid on >= 5.10)
        item {
            val kParts = hw.features.kernelRelease.split('.')
            val kMajor = kParts.getOrNull(0)?.toIntOrNull() ?: 0
            val kMinor = kParts.getOrNull(1)?.toIntOrNull() ?: 0
            val supportsIdroid = kMajor > 5 || (kMajor == 5 && kMinor >= 10)
            val vmTip = if (supportsIdroid) SettingTips.idroidBoost else SettingTips.vmEmulationBoost
            val vmSubtitle = when {
                hw.gpu.backend == GpuBackend.ADRENO_KGSL ->
                    "Disables phantom process killer, raises vm.max_map_count to 524k, sets Adreno floor & throttling off, fast walt/schedutil ramp & THP madvise"
                hw.gpu.backend == GpuBackend.EXYNOS_MALI ->
                    "Disables phantom process killer, raises vm.max_map_count to 524k, enables THP madvise, tunes Mali floor (338 MHz, 75% highspeed), 500 us schedutil & KVM halt_poll"
                hw.gpu.backend == GpuBackend.PIXEL_MALI && supportsIdroid ->
                    "Disables phantom process killer, raises vm.max_map_count to 524k, tunes Mali DVFS (8 ms poll, 467 MHz floor) & fast schedutil ramp"
                hw.gpu.backend == GpuBackend.GENERIC_DEVFREQ ->
                    "Disables phantom process killer, raises vm.max_map_count to 524k, elevates GPU floor, fast 500 us ramp & THP madvise"
                else ->
                    "Disables phantom process killer, raises vm.max_map_count to 524k, enables THP madvise, 500 us governor ramp & KVM halt_poll"
            }
            ExpandableSectionCard(
                title = "VMs & emulation",
                subtitle = (if (state.idroidModeEnabled) "Mode on" else "Mode off") + " • ${virt.kvmMode}",
                icon = if (supportsIdroid) Icons.Rounded.PhoneIphone else Icons.Rounded.Memory,
                tip = vmTip,
                initiallyExpanded = true,
            ) {
                SwitchSettingRow(
                    title = "VM & emulation mode",
                    subtitle = vmSubtitle,
                    checked = state.idroidModeEnabled,
                    enabled = state.hasRoot && !state.busy,
                    tip = vmTip,
                    onCheckedChange = onSetIdroidMode,
                )

                if ((hw.socFamily == SocFamily.TENSOR_G4 || hw.socFamily == SocFamily.TENSOR_LEGACY) && hw.features.build.isWonderfulKernel && virt.hasKvmDevice) {
                    HorizontalDivider()
                    val pkvmChecked = virt.pkvmDisabledByCmdline || state.pkvmOverrideDisabled
                    val pkvmSubtitle = when {
                        virt.pkvmDisabledByCmdline ->
                            "Already disabled via kernel cmdline (kvm-arm.mode=${virt.cmdlineKvmMode ?: "default"}) — standard nVHE is active."
                        state.pkvmOverrideDisabled ->
                            "Overridden to standard nVHE via boot.img patch (keeps vendor_boot & dm-verity stock). Toggle off to restore pKVM."
                        else ->
                            "Patches boot.img only (keeps vendor_boot & dm-verity stock). Requires reboot."
                    }
                    SwitchSettingRow(
                        title = "Disable pKVM (nVHE for QEMU)",
                        subtitle = pkvmSubtitle,
                        checked = pkvmChecked,
                        enabled = state.hasRoot && !state.busy && !virt.pkvmDisabledByCmdline,
                        onCheckedChange = { pendingPkvmToggle = it },
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusPill(label = "/dev/kvm", active = virt.hasKvmDevice)
                    StatusPill(label = "BPF JIT", active = virt.hasBpfJit)
                    StatusPill(label = "LSE Atomics", active = virt.hasLseAtomics)
                    StatusPill(label = "ARMv8.3 PAC", active = virt.hasPtrAuth)
                    StatusPill(label = "vhost-vsock", active = virt.hasVhostVsock)
                    StatusPill(label = "vhost-net", active = virt.hasVhostNet)
                }

                sys?.maxMapCount?.let { cur ->
                    ChipSelector(
                        label = if (supportsIdroid) "vm.max_map_count (iDroid & large VMs)" else "vm.max_map_count (KVM, QEMU & containers)",
                        selected = cur.toString(),
                        options = listOf("65530", "131072", "262144", "524288", "1048576"),
                        enabled = state.hasRoot,
                        showCurrentValue = true,
                        onSelected = { onApplySysfs("/proc/sys/vm/max_map_count", it, "vm.max_map_count") },
                    )
                }

                sys?.kvmHaltPollNs?.let { curNs ->
                    ChipSelector(
                        label = "KVM halt_poll_ns (VM wakeup latency)",
                        selected = curNs.toString(),
                        options = listOf("0", "50000", "200000", "400000", "500000"),
                        enabled = state.hasRoot,
                        showCurrentValue = true,
                        onSelected = {
                            onApplySysfs("/sys/module/kvm/parameters/halt_poll_ns", it, "KVM halt_poll_ns")
                        },
                    )
                }
            }
        }

        // 3. Memory, ZRAM & VM
        item {
            val zramSummary = if (sys != null && sys.zramTotalMb > 0L) {
                "ZRAM ${sys.zramUsedMb}/${sys.zramTotalMb} MB (${sys.zramAlgo}) • swap ${sys.swappiness ?: "--"}"
            } else {
                "MGLRU • Virtual Memory • Page Cache"
            }
            ExpandableSectionCard(
                title = "Memory, ZRAM & Swap",
                subtitle = zramSummary,
                icon = Icons.Rounded.Memory,
                tip = SettingTips.vmTuning,
            ) {
                if (sys != null && (sys.zramTotalMb > 0L || sys.zramAvailableAlgos.isNotEmpty())) {
                    val zramFrac = if (sys.zramTotalMb > 0L) {
                        (sys.zramUsedMb.toFloat() / sys.zramTotalMb.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    InfoKeyValueRow(
                        label = "ZRAM usage",
                        value = if (sys.zramTotalMb > 0L) {
                            "${sys.zramUsedMb} / ${sys.zramTotalMb} MB (${sys.zramAlgo})"
                        } else {
                            "Disabled"
                        },
                        monospace = true,
                    )
                    if (sys.zramTotalMb > 0L) {
                        LinearProgressIndicator(progress = { zramFrac }, modifier = Modifier.fillMaxWidth())
                    }
                    sys.zramWritebackLimit?.let { wb ->
                        InfoKeyValueRow("Writeback limit", "$wb pages", monospace = true)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "ZRAM disk size",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        InfoTipButton(tip = SettingTips.zramSize)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for ((label, sizeMb) in zramSizeOptions) {
                            val selected = if (sizeMb == 0) {
                                sys.zramTotalMb == 0L
                            } else {
                                abs(sys.zramTotalMb - sizeMb.toLong()) <= 256L
                            }
                            FilterChip(
                                selected = selected,
                                enabled = state.hasRoot && !state.busy,
                                onClick = { onResizeZram(sizeMb) },
                                label = { Text(label) },
                            )
                        }
                    }

                    if (sys.zramAvailableAlgos.isNotEmpty()) {
                        ChipSelector(
                            label = "Compression algorithm",
                            selected = sys.zramAlgo,
                            options = sys.zramAvailableAlgos,
                            enabled = state.hasRoot && !state.busy && sys.zramTotalMb > 0L,
                            tip = SettingTips.zramAlgo,
                            onSelected = onSwitchZramAlgo,
                        )
                    }
                    HorizontalDivider()
                }

                if (hw.features.hasMglru) {
                    SwitchSettingRow(
                        title = "Multi-Gen LRU (MGLRU)",
                        subtitle = "Reduces direct-reclaim stutter under heavy multitasking",
                        checked = sys?.mglruEnabled == true,
                        enabled = state.hasRoot,
                        tip = SettingTips.mglru,
                        onCheckedChange = { enabled ->
                            onApplySysfs("/sys/kernel/mm/lru_gen/enabled", if (enabled) "7" else "0", "MGLRU")
                        },
                    )
                    sys?.mglruMinTtlMs?.let { curTtl ->
                        var ttlVal by remember(curTtl) { mutableFloatStateOf(curTtl.toFloat().coerceIn(0f, 5000f)) }
                        SliderSettingRow(
                            title = "MGLRU min_ttl_ms",
                            valueLabel = "${ttlVal.roundToInt()} ms",
                            value = ttlVal,
                            valueRange = 0f..5000f,
                            steps = 9,
                            enabled = state.hasRoot && sys.mglruEnabled == true,
                            onValueChange = { ttlVal = (it / 500f).roundToInt() * 500f },
                            onValueChangeFinished = {
                                onApplySysfs("/sys/kernel/mm/lru_gen/min_ttl_ms", ttlVal.roundToInt().toString(), "MGLRU min_ttl_ms")
                            },
                        )
                    }
                    HorizontalDivider()
                }

                sys?.swappiness?.let { cur ->
                    var swapVal by remember(cur) { mutableFloatStateOf(cur.toFloat().coerceIn(0f, 200f)) }
                    SliderSettingRow(
                        title = "vm.swappiness",
                        valueLabel = "${swapVal.roundToInt()}",
                        value = swapVal,
                        valueRange = 0f..200f,
                        steps = 19,
                        enabled = state.hasRoot,
                        tip = SettingTips.swappiness,
                        onValueChange = { swapVal = (it / 10f).roundToInt() * 10f },
                        onValueChangeFinished = {
                            onApplySysfs("/proc/sys/vm/swappiness", swapVal.roundToInt().toString(), "swappiness")
                        },
                    )
                }

                sys?.vfsCachePressure?.let { cur ->
                    var vfsVal by remember(cur) { mutableFloatStateOf(cur.toFloat().coerceIn(10f, 200f)) }
                    SliderSettingRow(
                        title = "vm.vfs_cache_pressure",
                        valueLabel = "${vfsVal.roundToInt()}",
                        value = vfsVal,
                        valueRange = 10f..200f,
                        steps = 18,
                        enabled = state.hasRoot,
                        onValueChange = { vfsVal = (it / 10f).roundToInt() * 10f },
                        onValueChangeFinished = {
                            onApplySysfs("/proc/sys/vm/vfs_cache_pressure", vfsVal.roundToInt().toString(), "vfs_cache_pressure")
                        },
                    )
                }

                sys?.dirtyRatio?.let { cur ->
                    var dirtyVal by remember(cur) { mutableFloatStateOf(cur.toFloat().coerceIn(5f, 60f)) }
                    SliderSettingRow(
                        title = "vm.dirty_ratio",
                        valueLabel = "${dirtyVal.roundToInt()}%",
                        value = dirtyVal,
                        valueRange = 5f..60f,
                        steps = 10,
                        enabled = state.hasRoot,
                        onValueChange = { dirtyVal = (it / 5f).roundToInt() * 5f },
                        onValueChangeFinished = {
                            onApplySysfs("/proc/sys/vm/dirty_ratio", dirtyVal.roundToInt().toString(), "dirty_ratio")
                        },
                    )
                }

                sys?.dirtyBgRatio?.let { cur ->
                    var bgVal by remember(cur) { mutableFloatStateOf(cur.toFloat().coerceIn(1f, 30f)) }
                    SliderSettingRow(
                        title = "vm.dirty_background_ratio",
                        valueLabel = "${bgVal.roundToInt()}%",
                        value = bgVal,
                        valueRange = 1f..30f,
                        steps = 28,
                        enabled = state.hasRoot,
                        onValueChange = { bgVal = it.roundToInt().toFloat() },
                        onValueChangeFinished = {
                            onApplySysfs("/proc/sys/vm/dirty_background_ratio", bgVal.roundToInt().toString(), "dirty_background_ratio")
                        },
                    )
                }

                sys?.pageCluster?.let { cur ->
                    ChipSelector(
                        label = "vm.page-cluster (0 recommended for ZRAM)",
                        selected = cur.toString(),
                        options = listOf("0", "1", "2", "3"),
                        enabled = state.hasRoot,
                        onSelected = { onApplySysfs("/proc/sys/vm/page-cluster", it, "page-cluster") },
                    )
                }

                sys?.watermarkScaleFactor?.let { cur ->
                    ChipSelector(
                        label = "vm.watermark_scale_factor",
                        selected = cur.toString(),
                        options = listOf("10", "50", "100", "150", "200", "300"),
                        enabled = state.hasRoot,
                        onSelected = { onApplySysfs("/proc/sys/vm/watermark_scale_factor", it, "watermark_scale_factor") },
                    )
                }

                if (!sys?.thpAvailableModes.isNullOrEmpty()) {
                    ChipSelector(
                        label = "Transparent Hugepages (THP)",
                        selected = sys?.thpMode,
                        options = sys!!.thpAvailableModes,
                        enabled = state.hasRoot,
                        tip = SettingTips.thp,
                        onSelected = { onApplySysfs("/sys/kernel/mm/transparent_hugepage/enabled", it, "THP mode") },
                    )
                }

                // Kernel Samepage Merging (KSM)
                if (hw.miscControl.hasKsm && sys?.ksmRun != null) {
                    HorizontalDivider()
                    val ksmOn = sys.ksmRun == 1
                    val pageKb = hw.deviceInfo.pageSizeKb.coerceAtLeast(4)
                    val savedMb = ((sys.ksmPagesSharing ?: 0L) * pageKb) / 1024L
                    SwitchSettingRow(
                        title = "Kernel Samepage Merging (KSM)",
                        subtitle = if (ksmOn) "Active · ~${savedMb} MB deduplicated" else "Merges identical RAM pages (great for VMs & containers)",
                        checked = ksmOn,
                        enabled = state.hasRoot,
                        tip = SettingTips.ksm,
                        onCheckedChange = { on ->
                            onApplySysfs("/sys/kernel/mm/ksm/run", if (on) "1" else "0", "KSM")
                        },
                    )
                    if (ksmOn) {
                        sys.ksmPagesToScan?.let { cur ->
                            ChipSelector(
                                label = "KSM pages per scan",
                                selected = cur.toString(),
                                options = listOf("64", "100", "256", "512", "1024"),
                                enabled = state.hasRoot,
                                showCurrentValue = true,
                                onSelected = { onApplySysfs("/sys/kernel/mm/ksm/pages_to_scan", it, "KSM pages_to_scan") },
                            )
                        }
                        sys.ksmSleepMs?.let { cur ->
                            ChipSelector(
                                label = "KSM scan interval (ms)",
                                selected = cur.toString(),
                                options = listOf("50", "100", "200", "500", "1000"),
                                enabled = state.hasRoot,
                                showCurrentValue = true,
                                onSelected = { onApplySysfs("/sys/kernel/mm/ksm/sleep_millisecs", it, "KSM sleep_ms") },
                            )
                        }
                    }
                }

                HorizontalDivider()
                Text(
                    text = "Memory cleanup",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                FilledTonalButton(
                    onClick = { onCleanMemory(MemoryCleanMode.FULL) },
                    enabled = state.hasRoot && !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Full RAM clean (trim apps + caches + compact)")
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
                    ) { Text("Compact RAM") }
                    OutlinedButton(
                        onClick = { onCleanMemory(MemoryCleanMode.TRIM_BG_APPS) },
                        enabled = state.hasRoot && !state.busy,
                    ) { Text("Trim bg apps") }
                }
            }
        }

        // 4. Storage & Block I/O
        hw.blockDevice?.let { dev ->
            item {
                ExpandableSectionCard(
                    title = "Storage & Block I/O ($dev)",
                    subtitle = "${sys?.ioScheduler ?: "--"} • ${sys?.readAheadKb ?: 0} KB read-ahead",
                    icon = Icons.Rounded.Storage,
                    tip = SettingTips.ioScheduler,
                ) {
                    val snap = state.snapshot
                    if (snap != null) {
                        InfoKeyValueRow(
                            label = "Live Read / Write",
                            value = String.format("%.1f / %.1f MB/s", snap.ioReadMbSec, snap.ioWriteMbSec),
                            monospace = true,
                        )
                    }
                    if (!sys?.ioAvailableSchedulers.isNullOrEmpty()) {
                        ChipSelector(
                            label = "I/O scheduler",
                            selected = sys?.ioScheduler,
                            options = sys!!.ioAvailableSchedulers,
                            enabled = state.hasRoot,
                            onSelected = { onApplySysfs("/sys/block/$dev/queue/scheduler", it, "I/O scheduler") },
                        )
                    }
                    sys?.readAheadKb?.let { curRa ->
                        ChipSelector(
                            label = "Read-ahead (KB)",
                            selected = curRa.toString(),
                            options = listOf("64", "128", "256", "512", "1024", "2048"),
                            enabled = state.hasRoot,
                            onSelected = { onApplySysfs("/sys/block/$dev/queue/read_ahead_kb", it, "read-ahead") },
                        )
                    }
                    sys?.ioStats?.let { cur ->
                        SwitchSettingRow(
                            title = "Block I/O statistics (iostats)",
                            subtitle = "Disable to trim slight per-I/O accounting overhead",
                            checked = cur,
                            enabled = state.hasRoot,
                            tip = SettingTips.blockQueueFlags,
                            onCheckedChange = { onApplySysfs("/sys/block/$dev/queue/iostats", if (it) "1" else "0", "iostats") },
                        )
                    }
                    sys?.ioAddRandom?.let { cur ->
                        SwitchSettingRow(
                            title = "Storage entropy (add_random)",
                            subtitle = "Use flash I/O timing as RNG input",
                            checked = cur,
                            enabled = state.hasRoot,
                            onCheckedChange = { onApplySysfs("/sys/block/$dev/queue/add_random", if (it) "1" else "0", "add_random") },
                        )
                    }
                    sys?.ioRqAffinity?.let { cur ->
                        ChipSelector(
                            label = "RQ affinity (0=off, 1=cluster, 2=strict CPU)",
                            selected = cur.toString(),
                            options = listOf("0", "1", "2"),
                            enabled = state.hasRoot,
                            onSelected = { onApplySysfs("/sys/block/$dev/queue/rq_affinity", it, "rq_affinity") },
                        )
                    }
                    sys?.ioNrRequests?.let { cur ->
                        ChipSelector(
                            label = "Queue depth (nr_requests)",
                            selected = cur.toString(),
                            options = listOf("64", "128", "256", "512"),
                            enabled = state.hasRoot,
                            onSelected = { onApplySysfs("/sys/block/$dev/queue/nr_requests", it, "nr_requests") },
                        )
                    }
                    sys?.ioNoMerges?.let { cur ->
                        ChipSelector(
                            label = "Request merging (0=all, 1=simple, 2=off)",
                            selected = cur.toString(),
                            options = listOf("0", "1", "2"),
                            enabled = state.hasRoot,
                            onSelected = { onApplySysfs("/sys/block/$dev/queue/nomerges", it, "nomerges") },
                        )
                    }
                    sys?.wbtLatUsec?.let { cur ->
                        ChipSelector(
                            label = "Writeback throttling latency (us, 0=off)",
                            selected = cur.toString(),
                            options = listOf("0", "2000", "5000", "25000", "75000"),
                            enabled = state.hasRoot,
                            showCurrentValue = true,
                            onSelected = { onApplySysfs("/sys/block/$dev/queue/wbt_lat_usec", it, "wbt_lat_usec") },
                        )
                    }
                    val ufsDir = hw.ufsDir
                    if (ufsDir != null && (sys?.ufsClkScale != null || sys?.ufsClkGate != null)) {
                        HorizontalDivider()
                        sys.ufsClkScale?.let { cur ->
                            SwitchSettingRow(
                                title = "UFS clock scaling",
                                subtitle = "Dynamically scales UFS bus frequency based on I/O load",
                                checked = cur,
                                enabled = state.hasRoot,
                                onCheckedChange = { onApplySysfs("$ufsDir/clkscale_enable", if (it) "1" else "0", "UFS clock scaling") },
                            )
                        }
                        sys.ufsClkGate?.let { cur ->
                            SwitchSettingRow(
                                title = "UFS clock gating",
                                subtitle = "Gates UFS interface clock when storage is idle",
                                checked = cur,
                                enabled = state.hasRoot,
                                onCheckedChange = { onApplySysfs("$ufsDir/clkgate_enable", if (it) "1" else "0", "UFS clock gating") },
                            )
                        }
                    }
                    HorizontalDivider()
                    OutlinedButton(
                        onClick = onRunFstrim,
                        enabled = state.hasRoot && !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run flash TRIM on /data")
                    }
                }
            }
        }

        // 5. Networking & TCP Stack
        item {
            ExpandableSectionCard(
                title = "Networking & TCP Stack",
                subtitle = "${sys?.tcpCongestion ?: "--"} • ${sys?.defaultQdisc ?: "--"}",
                icon = Icons.Rounded.NetworkCheck,
                tip = SettingTips.tcpCongestion,
            ) {
                if (!sys?.tcpAvailableCongestions.isNullOrEmpty()) {
                    ChipSelector(
                        label = "TCP congestion control",
                        selected = sys?.tcpCongestion,
                        options = sys!!.tcpAvailableCongestions,
                        enabled = state.hasRoot,
                        onSelected = { onApplySysfs("/proc/sys/net/ipv4/tcp_congestion_control", it, "TCP congestion") },
                    )
                }
                ChipSelector(
                    label = "Default qdisc",
                    selected = sys?.defaultQdisc,
                    options = listOf("fq", "fq_codel", "pfifo_fast"),
                    enabled = state.hasRoot,
                    onSelected = { onApplySysfs("/proc/sys/net/core/default_qdisc", it, "default qdisc") },
                )
                sys?.tcpEcn?.let { cur ->
                    ChipSelector(
                        label = "TCP ECN (0=off, 1=force, 2=passive)",
                        selected = cur.toString(),
                        options = listOf("0", "1", "2"),
                        enabled = state.hasRoot,
                        tip = SettingTips.tcpAdvanced,
                        onSelected = { onApplySysfs("/proc/sys/net/ipv4/tcp_ecn", it, "TCP ECN") },
                    )
                }
                sys?.tcpPlb?.let { cur ->
                    SwitchSettingRow(
                        title = "TCP PLB (Protective Load Balancing)",
                        subtitle = "Reroutes flows when congestion/ECN signals spike",
                        checked = cur,
                        enabled = state.hasRoot,
                        onCheckedChange = { onApplySysfs("/proc/sys/net/ipv4/tcp_plb_enabled", if (it) "1" else "0", "TCP PLB") },
                    )
                }
                sys?.tcpFastOpen?.let { cur ->
                    ChipSelector(
                        label = "TCP Fast Open (0=off, 1=client, 3=both)",
                        selected = cur.toString(),
                        options = listOf("0", "1", "3"),
                        enabled = state.hasRoot,
                        onSelected = { onApplySysfs("/proc/sys/net/ipv4/tcp_fastopen", it, "TCP Fast Open") },
                    )
                }
                sys?.tcpTimestamps?.let { cur ->
                    SwitchSettingRow(
                        title = "TCP timestamps",
                        subtitle = "Required for accurate RTT estimation (recommended ON for BBR)",
                        checked = cur,
                        enabled = state.hasRoot,
                        onCheckedChange = { onApplySysfs("/proc/sys/net/ipv4/tcp_timestamps", if (it) "1" else "0", "TCP timestamps") },
                    )
                }
                sys?.tcpSack?.let { cur ->
                    SwitchSettingRow(
                        title = "TCP SACK (Selective ACK)",
                        subtitle = "Speeds up recovery from isolated packet loss",
                        checked = cur,
                        enabled = state.hasRoot,
                        onCheckedChange = { onApplySysfs("/proc/sys/net/ipv4/tcp_sack", if (it) "1" else "0", "TCP SACK") },
                    )
                }
            }
        }

        // 6. Security & Runtime
        item {
            val seLabel = when (sys?.selinuxEnforcing) {
                true -> "SELinux Enforcing"
                false -> "SELinux Permissive"
                null -> hw.deviceInfo.selinuxMode ?: "Restricted (needs root)"
            }
            ExpandableSectionCard(
                title = "Security & Runtime",
                subtitle = "$seLabel • ${sys?.entropyAvail ?: "--"} bits entropy",
                icon = Icons.Rounded.Security,
                tip = SettingTips.selinuxControl,
            ) {
                val selinuxOn = sys?.selinuxEnforcing
                if (selinuxOn != null) {
                    SwitchSettingRow(
                        title = "SELinux Enforcing",
                        subtitle = if (selinuxOn) "Enforcing (recommended)" else "Permissive — debugging only",
                        checked = selinuxOn,
                        enabled = state.hasRoot,
                        tip = SettingTips.selinuxControl,
                        onCheckedChange = onSetSelinuxEnforcing,
                    )
                } else {
                    InfoKeyValueRow("SELinux mode", hw.deviceInfo.selinuxMode ?: "Restricted (needs root)")
                }
                sys?.entropyAvail?.let { ent ->
                    InfoKeyValueRow("Kernel RNG entropy", "$ent bits", monospace = true)
                }
            }
        }

        // 6b. Kernel Misc, Entropy & Wakelocks (auto-detected)
        val misc = hw.miscControl
        if (misc.fsyncPath != null || misc.hasPrintk || misc.hasEntropyThresholds || misc.wakelockParams.isNotEmpty()) {
            item {
                ExpandableSectionCard(
                    title = "Kernel misc & wakelocks",
                    subtitle = buildString {
                        append("Log level ${sys?.printkLevel ?: "--"}")
                        if (misc.wakelockParams.isNotEmpty()) append(" · ${misc.wakelockParams.size} wakelocks")
                    },
                    icon = Icons.Rounded.Tune,
                    tip = SettingTips.kernelMisc,
                ) {
                    misc.fsyncPath?.let { fpath ->
                        sys?.fsyncEnabled?.let { on ->
                            SwitchSettingRow(
                                title = if ("dyn_fsync" in fpath) "Dynamic FSync" else "Filesystem FSync",
                                subtitle = if ("dyn_fsync" in fpath) "Defers sync while screen is on" else "Disable only for benchmarks (risk of data loss on crash)",
                                checked = on,
                                enabled = state.hasRoot,
                                tip = SettingTips.kernelMisc,
                                onCheckedChange = { v -> onApplySysfs(fpath, if (v) "1" else "0", "FSync") },
                            )
                        }
                    }
                    if (misc.hasPrintk && sys?.printkLevel != null) {
                        val curLabel = when {
                            sys.printkLevel <= 2 -> "Quiet (1)"
                            sys.printkLevel <= 5 -> "Normal (4)"
                            else -> "Verbose (7)"
                        }
                        ChipSelector(
                            label = "Kernel printk log level",
                            selected = curLabel,
                            options = listOf("Quiet (1)", "Normal (4)", "Verbose (7)"),
                            enabled = state.hasRoot,
                            onSelected = { choice ->
                                val v = when {
                                    choice.startsWith("Quiet") -> "1 4 1 7"
                                    choice.startsWith("Verbose") -> "7 4 1 7"
                                    else -> "4 4 1 7"
                                }
                                onApplySysfs("/proc/sys/kernel/printk", v, "printk level")
                            },
                        )
                    }
                    if (misc.hasEntropyThresholds && sys?.entropyReadThresh != null) {
                        ChipSelector(
                            label = "Entropy read wakeup threshold",
                            selected = sys.entropyReadThresh.toString(),
                            options = listOf("64", "128", "256", "512", "1024"),
                            enabled = state.hasRoot,
                            showCurrentValue = true,
                            onSelected = { onApplySysfs("/proc/sys/kernel/random/read_wakeup_threshold", it, "entropy read threshold") },
                        )
                    }
                    if (misc.hasEntropyThresholds && sys?.entropyWriteThresh != null) {
                        ChipSelector(
                            label = "Entropy write wakeup threshold",
                            selected = sys.entropyWriteThresh.toString(),
                            options = listOf("128", "256", "512", "1024", "2048"),
                            enabled = state.hasRoot,
                            showCurrentValue = true,
                            onSelected = { onApplySysfs("/proc/sys/kernel/random/write_wakeup_threshold", it, "entropy write threshold") },
                        )
                    }
                    if (misc.wakelockParams.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = "Kernel wakelocks",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        for ((label, wpath) in misc.wakelockParams) {
                            val checked = sys?.wakelockStates?.get(wpath) ?: true
                            SwitchSettingRow(
                                title = label,
                                subtitle = if (checked) "Allowed (stock)" else "Blocked",
                                checked = checked,
                                enabled = state.hasRoot,
                                onCheckedChange = { allow ->
                                    onApplySysfs(wpath, if (allow) "Y" else "N", "$label wakelock")
                                },
                            )
                        }
                    }
                }
            }
        }

        // 7. Profiles & Apply on Boot
        item {
            ExpandableSectionCard(
                title = "Profiles & Apply on Boot",
                subtitle = "${boot.savedTweaksCount} tweaks • ${boot.savedUvCount} UV domains • delay ${boot.bootDelaySec}s",
                icon = Icons.Rounded.RestartAlt,
                tip = SettingTips.applyOnBoot,
                initiallyExpanded = true,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onRequestExportProfile,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = onRequestImportProfile,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import File")
                    }
                }
                OutlinedButton(
                    onClick = onRequestImportProfileUrl,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Shared Profile from URL / Git")
                }
                HorizontalDivider()
                SwitchSettingRow(
                    title = "Apply kernel tweaks on boot",
                    subtitle = "${boot.savedTweaksCount} saved settings",
                    checked = boot.applyOnBoot,
                    onCheckedChange = onSetApplyOnBoot,
                )
                SwitchSettingRow(
                    title = "Apply voltage margins on boot",
                    subtitle = "${boot.savedUvCount} saved domains • protected by boot-loop guard",
                    checked = boot.applyVoltageOnBoot,
                    onCheckedChange = onSetApplyVoltageOnBoot,
                )
                var delayVal by remember(boot.bootDelaySec) { mutableFloatStateOf(boot.bootDelaySec.toFloat()) }
                SliderSettingRow(
                    title = "Boot delay",
                    valueLabel = "${delayVal.roundToInt()} s",
                    value = delayVal,
                    valueRange = 5f..60f,
                    steps = 10,
                    onValueChange = { delayVal = (it / 5f).roundToInt() * 5f },
                    onValueChangeFinished = { onSetBootDelay(delayVal.roundToInt()) },
                )
                OutlinedButton(
                    onClick = onClearSaved,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Clear all saved boot settings")
                }
            }
        }

        // 8. Appearance & Theme
        item {
            val theme = state.themeConfig
            ExpandableSectionCard(
                title = "Appearance & Theme",
                subtitle = theme.summaryLabel(),
                icon = Icons.Rounded.Palette,
                initiallyExpanded = true,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (mode in ThemeMode.entries) {
                        FilterChip(
                            selected = theme.mode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    )
                    FilledTonalButton(
                        onClick = onOpenThemePicker,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Customize accent & any color")
                    }
                }
            }
        }
    }
}
