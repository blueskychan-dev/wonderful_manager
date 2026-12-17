package org.wonderful.kernelmanager.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.R
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.hardware.RootMethod
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.StatusPill
import org.wonderful.kernelmanager.ui.components.TonalCard
import org.wonderful.kernelmanager.ui.components.formatKhz
import org.wonderful.kernelmanager.ui.components.formatUptime
import org.wonderful.kernelmanager.ui.components.rootMethodPainter

private enum class DeviceCategory(val label: String) {
    ALL("All"),
    HARDWARE("Hardware"),
    OS("OS & Boot"),
    KERNEL("Kernel & Virt"),
    HEALTH("Health"),
    SENSORS("Sensors"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceScreen(
    state: MainUiState,
    onCopiedReport: (String) -> Unit,
) {
    val hw = state.profile ?: return
    val snap = state.snapshot
    val dev = hw.deviceInfo
    val build = hw.features.build
    val virt = hw.features.virtualization
    val bat = hw.batteryHealth
    val ufs = hw.ufsHealth
    val context = LocalContext.current

    var category by remember { mutableStateOf(DeviceCategory.ALL) }
    var showAllFeatures by remember { mutableStateOf(false) }
    var showFingerprint by remember { mutableStateOf(false) }
    var showCmdline by remember { mutableStateOf(false) }
    var showAllSensors by remember { mutableStateOf(false) }

    fun visible(target: DeviceCategory) = category == DeviceCategory.ALL || category == target

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Copy Spec Report
        item {
            TonalCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${dev.manufacturer} ${dev.model}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${dev.codename} • ${dev.socName} • Android ${dev.androidRelease} (API ${dev.sdkInt})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            val report = buildSpecReport(hw, state)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Wonderful Device Specs", report))
                            onCopiedReport("Copied full device specs to clipboard")
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy", style = MaterialTheme.typography.labelMedium)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (cat in DeviceCategory.entries) {
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
            }
        }

        // 1. Hardware & SoC Identity
        if (visible(DeviceCategory.HARDWARE)) {
            item { SectionHeader("Device & Silicon Identity", icon = Icons.Rounded.PhoneAndroid) }
            item {
                TonalCard {
                    InfoKeyValueRow("Model", "${dev.manufacturer} ${dev.model} (${dev.brand})")
                    InfoKeyValueRow("Codename / Product", "${dev.codename} / ${dev.product}", monospace = true)
                    InfoKeyValueRow("Board / Hardware", "${dev.board} / ${dev.hardware}", monospace = true)
                    dev.hardwareRevision?.let { InfoKeyValueRow("Hardware revision", it, monospace = true) }
                    InfoKeyValueRow("SoC", dev.socName)
                    InfoKeyValueRow("Supported ABIs", dev.abiList, monospace = true)
                    InfoKeyValueRow("Kernel page size", "${dev.pageSizeKb} KB", monospace = true)
                    dev.gpuDriver?.let { InfoKeyValueRow("EGL / GPU driver", it, monospace = true) }
                    dev.vulkanVersion?.let { InfoKeyValueRow("Vulkan API", it, monospace = true) }
                }
            }

            // CPU Topology & ISA
            item { SectionHeader("CPU Topology & ISA", icon = Icons.Rounded.Memory) }
            item {
                TonalCard {
                    InfoKeyValueRow("Logical cores", "${dev.cpuCores} cores (${build.arch})", monospace = true)
                    snap?.loadAvg?.let { InfoKeyValueRow("Load avg (1/5/15m)", it, monospace = true) }
                    InfoKeyValueRow(
                        "Uptime / Deep sleep",
                        "${formatUptime(dev.uptimeMs)} / ${formatUptime(dev.deepSleepMs)}",
                        monospace = true,
                    )
                    if (hw.clusters.isNotEmpty()) {
                        HorizontalDivider()
                        for (c in hw.clusters) {
                            val minF = formatKhz(c.availableFreqsKhz.firstOrNull() ?: 0L)
                            val maxF = formatKhz(c.availableFreqsKhz.lastOrNull() ?: 0L)
                            InfoKeyValueRow(
                                label = "${c.label} (CPU ${c.affectedCpus})",
                                value = "$minF – $maxF",
                                monospace = true,
                            )
                        }
                    }
                    if (dev.cpuCaches.isNotEmpty()) {
                        HorizontalDivider()
                        InfoKeyValueRow("CPU caches", dev.cpuCaches.joinToString(" • "), monospace = true)
                    }
                    if (dev.cpuFeatures.isNotEmpty()) {
                        HorizontalDivider()
                        val keyFlags = listOf("atomics", "paca", "pacg", "sve", "sve2", "aes", "sha2", "asimddp", "i8mm", "bf16", "bti", "mte")
                        val presentKey = keyFlags.filter { k -> dev.cpuFeatures.any { it.equals(k, ignoreCase = true) } }
                        if (presentKey.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (flag in presentKey) {
                                    StatusPill(label = flag.uppercase(), active = true)
                                }
                            }
                        }
                        TextButton(
                            onClick = { showAllFeatures = !showAllFeatures },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(if (showAllFeatures) "Hide full ISA flags" else "Show all ${dev.cpuFeatures.size} ISA flags")
                        }
                        if (showAllFeatures) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ) {
                                Text(
                                    text = dev.cpuFeatures.joinToString(" "),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Display
            item { SectionHeader("Display", icon = Icons.Rounded.DisplaySettings) }
            item {
                TonalCard {
                    InfoKeyValueRow("Active mode", dev.displaySummary, monospace = true)
                    dev.displayModes?.let { InfoKeyValueRow("Refresh rates", it, monospace = true) }
                    dev.hdrCapabilities?.let { InfoKeyValueRow("HDR support", it) }
                    InfoKeyValueRow("Wide color gamut", if (dev.wideColorGamut) "Supported (P3)" else "Standard sRGB")
                }
            }

            // Memory & Storage
            item { SectionHeader("Memory & Partitions", icon = Icons.Rounded.SdStorage) }
            item {
                TonalCard {
                    val ramTotal = (snap?.ramTotalMb ?: dev.ramTotalMb).coerceAtLeast(1L)
                    val ramUsed = snap?.ramUsedMb ?: 0L
                    InfoKeyValueRow("Physical RAM", "$ramUsed / $ramTotal MB", monospace = true)
                    LinearProgressIndicator(
                        progress = { (ramUsed.toFloat() / ramTotal.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (snap != null && (snap.ramAvailMb > 0L || snap.ramCachedMb > 0L)) {
                        InfoKeyValueRow(
                            "Available / Cached",
                            "${snap.ramAvailMb} MB / ${snap.ramCachedMb} MB",
                            monospace = true,
                        )
                    }
                    snap?.system?.let { sys ->
                        InfoKeyValueRow(
                            "ZRAM swap",
                            if (sys.zramTotalMb > 0L) "${sys.zramUsedMb} / ${sys.zramTotalMb} MB (${sys.zramAlgo})" else "Off / Unavailable",
                            monospace = true,
                        )
                    }
                    HorizontalDivider()
                    val dataFrac = if (dev.storageTotalGb > 0f) (dev.storageUsedGb / dev.storageTotalGb).coerceIn(0f, 1f) else 0f
                    InfoKeyValueRow(
                        "Userdata (/data)",
                        String.format("%.1f / %.1f GB (%.0f%%)", dev.storageUsedGb, dev.storageTotalGb, dataFrac * 100f),
                        monospace = true,
                    )
                    LinearProgressIndicator(progress = { dataFrac }, modifier = Modifier.fillMaxWidth())
                    if (dev.systemTotalGb > 0f) {
                        val sysFrac = (dev.systemUsedGb / dev.systemTotalGb).coerceIn(0f, 1f)
                        InfoKeyValueRow(
                            "System (/)",
                            String.format("%.2f / %.2f GB (%.0f%%)", dev.systemUsedGb, dev.systemTotalGb, sysFrac * 100f),
                            monospace = true,
                        )
                    }
                }
            }
        }

        // 2. OS & Boot Security
        if (visible(DeviceCategory.OS)) {
            item { SectionHeader("Android OS & Boot Security", icon = Icons.Rounded.Security) }
            item {
                TonalCard {
                    InfoKeyValueRow("Android version", "Android ${dev.androidRelease} (SDK ${dev.sdkInt})")
                    InfoKeyValueRow("Security patch", dev.securityPatch, monospace = true)
                    InfoKeyValueRow("Build ID / Display", "${dev.buildId} • ${dev.buildDisplay}", monospace = true)
                    InfoKeyValueRow("Build type / tags", "${dev.buildType} / ${dev.buildTags}", monospace = true)
                    InfoKeyValueRow("Bootloader", dev.bootloader, monospace = true)
                    InfoKeyValueRow("Baseband / Radio", dev.baseband, monospace = true)
                    HorizontalDivider()
                    dev.activeSlot?.let { InfoKeyValueRow("Active A/B slot", it, monospace = true) }
                    InfoKeyValueRow("SELinux", dev.selinuxMode ?: "Restricted (needs root)")
                    dev.verifiedBootState?.let { InfoKeyValueRow("Verified Boot", it) }
                    dev.verityMode?.let { InfoKeyValueRow("dm-verity", it) }
                    dev.bootloaderLockState?.let { InfoKeyValueRow("Bootloader lock", it) }
                    dev.encryptionState?.let { InfoKeyValueRow("Encryption", it) }
                    dev.trebleEnabled?.let {
                        val vndk = dev.vndkVersion?.let { v -> " (VNDK $v)" }.orEmpty()
                        InfoKeyValueRow("Project Treble", (if (it) "Supported" else "No") + vndk)
                    }
                    TextButton(
                        onClick = { showFingerprint = !showFingerprint },
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(if (showFingerprint) "Hide build fingerprint" else "Show build fingerprint")
                    }
                    if (showFingerprint) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ) {
                            Text(
                                text = dev.fingerprint,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. Kernel, Root Manager & Virtualization (KVM / pKVM / iDroid readiness)
        if (visible(DeviceCategory.KERNEL)) {
            item { SectionHeader("Root Manager & Kernel Stack", icon = Icons.Rounded.DeveloperBoard) }
            item {
                val rootPainter = rootMethodPainter(hw.features.rootMethod)
                TonalCard {
                    // Dedicated Root Manager highlight tile with its own brand icon
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (state.hasRoot) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (state.hasRoot) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                modifier = Modifier.size(40.dp),
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    if (rootPainter != null) {
                                        Icon(
                                            painter = rootPainter,
                                            contentDescription = hw.features.rootMethod.displayName,
                                            tint = if (state.hasRoot) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(24.dp),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (hw.features.rootMethod == RootMethod.NONE) {
                                                Icons.Rounded.GppBad
                                            } else {
                                                Icons.Rounded.AdminPanelSettings
                                            },
                                            contentDescription = hw.features.rootMethod.displayName,
                                            tint = if (state.hasRoot) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Root Manager",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = hw.features.rootMethod.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                hw.features.rootVersion?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            StatusPill(
                                label = if (state.hasRoot) "Active" else "Not Rooted",
                                active = state.hasRoot,
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(
                            label = if (hw.features.hasSusfs) "SUSFS ${hw.features.susfsVersion.orEmpty()}".trim() else "SUSFS",
                            active = hw.features.hasSusfs,
                            painter = painterResource(id = R.drawable.ic_susfs),
                        )
                        StatusPill(
                            label = if (hw.features.hasNoMount) "NoMount ${hw.features.noMountVersion.orEmpty()}".trim() else "NoMount",
                            active = hw.features.hasNoMount,
                            icon = Icons.Rounded.LayersClear,
                        )
                        StatusPill(
                            label = "Droidspaces",
                            active = hw.features.droidspacesReady,
                            icon = Icons.Rounded.ViewInAr,
                        )
                        StatusPill(
                            label = "Linux ${build.arch}",
                            active = true,
                            painter = painterResource(id = R.drawable.ic_linux),
                        )
                    }

                    HorizontalDivider()
                    InfoKeyValueRow("Kernel release", build.release, monospace = true)
                    build.compiler?.let { InfoKeyValueRow("Toolchain", it) }
                    build.buildDate?.let { InfoKeyValueRow("Build date", it) }
                    HorizontalDivider()
                    Text(
                        text = "KVM, Hypervisor & iDroid Readiness",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    InfoKeyValueRow("KVM hypervisor", virt.kvmMode)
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
                        StatusPill(label = "THP", active = virt.hasThp)
                    }
                    snap?.system?.maxMapCount?.let {
                        InfoKeyValueRow("vm.max_map_count", it.toString(), monospace = true)
                    }
                    snap?.system?.kvmHaltPollNs?.let {
                        InfoKeyValueRow("kvm.halt_poll_ns", "$it ns", monospace = true)
                    }
                    if (!build.cmdline.isNullOrBlank()) {
                        TextButton(
                            onClick = { showCmdline = !showCmdline },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (showCmdline) "Hide /proc/cmdline" else "Inspect /proc/cmdline")
                        }
                        if (showCmdline) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ) {
                                Text(
                                    text = build.cmdline,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Battery & UFS Health
        if (visible(DeviceCategory.HEALTH)) {
            item { SectionHeader("Battery & Flash Health", icon = Icons.Rounded.BatteryChargingFull) }
            item {
                TonalCard {
                    InfoKeyValueRow("Battery health", bat.healthLabel + (bat.healthPercent?.let { " ($it%)" }.orEmpty()))
                    bat.cycleCount?.let { InfoKeyValueRow("Charge cycles", "$it cycles", monospace = true) }
                    if (bat.fullCapacityMah != null || bat.designCapacityMah != null) {
                        InfoKeyValueRow(
                            "Full / Design mAh",
                            "${bat.fullCapacityMah ?: "--"} / ${bat.designCapacityMah ?: "--"} mAh",
                            monospace = true,
                        )
                    }
                    bat.mfgDate?.let { InfoKeyValueRow("Battery mfg date", it, monospace = true) }
                    bat.firstUsageDate?.let { InfoKeyValueRow("First usage date", it, monospace = true) }
                    bat.resistanceMohm?.let { InfoKeyValueRow("Internal resistance", "$it mΩ", monospace = true) }
                    HorizontalDivider()
                    val flashId = listOfNotNull(ufs.vendor, ufs.model, ufs.revision?.let { "rev $it" })
                        .joinToString(" ").ifBlank { "Requires root" }
                    InfoKeyValueRow("UFS flash chip", flashId)
                    ufs.specVersion?.let { InfoKeyValueRow("UFS spec", it, monospace = true) }
                    ufs.gearInfo?.let { InfoKeyValueRow("UFS link", it, monospace = true) }
                    ufs.lifeTimeA?.let { InfoKeyValueRow("Wear (Life Time A)", it) }
                    ufs.lifeTimeB?.let { InfoKeyValueRow("Wear (Life Time B)", it) }
                    ufs.preEolInfo?.let { InfoKeyValueRow("Pre-EOL reserve", it) }
                }
            }
        }

        // 5. Hardware Sensors
        if (visible(DeviceCategory.SENSORS) && dev.sensors.isNotEmpty()) {
            item { SectionHeader("Hardware Sensors (${dev.sensors.size})", icon = Icons.Rounded.Sensors) }
            item {
                TonalCard {
                    val shown = if (showAllSensors) dev.sensors else dev.sensors.take(8)
                    shown.forEachIndexed { idx, s ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = s.typeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = s.vendor,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = s.name,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    if (dev.sensors.size > 8) {
                        TextButton(
                            onClick = { showAllSensors = !showAllSensors },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(
                                if (showAllSensors) "Show fewer sensors"
                                else "Show all ${dev.sensors.size} sensors",
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildSpecReport(hw: HardwareProfile, state: MainUiState): String = buildString {
    val dev = hw.deviceInfo
    val b = hw.features.build
    val v = hw.features.virtualization
    appendLine("=== Wonderful Manager Device Report ===")
    appendLine("Device: ${dev.manufacturer} ${dev.model} (${dev.codename})")
    appendLine("SoC: ${dev.socName} | Board: ${dev.board} | ABIs: ${dev.abiList}")
    appendLine("Android: ${dev.androidRelease} (SDK ${dev.sdkInt}) | Patch: ${dev.securityPatch}")
    appendLine("Build: ${dev.buildDisplay} (${dev.buildId})")
    appendLine("Kernel: ${b.release}")
    b.compiler?.let { appendLine("Compiler: $it") }
    appendLine("Root: ${hw.features.rootMethod.displayName} ${hw.features.rootVersion.orEmpty()}")
    appendLine("Modules: SUSFS=${hw.features.hasSusfs} NoMount=${hw.features.hasNoMount} Droidspaces=${hw.features.droidspacesReady}")
    appendLine("Page size: ${dev.pageSizeKb} KB | RAM: ${dev.ramTotalMb} MB | Storage: ${String.format("%.1f/%.1f GB", dev.storageUsedGb, dev.storageTotalGb)}")
    appendLine("Display: ${dev.displaySummary} ${dev.displayModes?.let { "($it)" }.orEmpty()}")
    appendLine("KVM: ${v.kvmMode} | LSE=${v.hasLseAtomics} | PAC=${v.hasPtrAuth} | BPF_JIT=${v.hasBpfJit}")
    hw.batteryHealth.cycleCount?.let { appendLine("Battery: ${hw.batteryHealth.healthLabel}, $it cycles, health=${hw.batteryHealth.healthPercent ?: "--"}%") }
    hw.ufsHealth.model?.let { appendLine("UFS: ${hw.ufsHealth.vendor.orEmpty()} $it | A=${hw.ufsHealth.lifeTimeA ?: "--"} | EOL=${hw.ufsHealth.preEolInfo ?: "--"}") }
    state.snapshot?.let { snap ->
        appendLine("Live: CPU=${String.format("%.0f%%", snap.cpuUsagePct)} Battery=${snap.battery.capacityPct}% (${String.format("%.1f°C", snap.battery.tempC)})")
    }
}
