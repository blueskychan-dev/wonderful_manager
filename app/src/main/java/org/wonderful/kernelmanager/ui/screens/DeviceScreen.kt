package org.wonderful.kernelmanager.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.R
import org.wonderful.kernelmanager.hardware.BuildSignatureStatus
import org.wonderful.kernelmanager.hardware.DeviceIdentifiers
import org.wonderful.kernelmanager.hardware.DeviceInfo
import org.wonderful.kernelmanager.hardware.FeatureFlags
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.hardware.RootMethod
import org.wonderful.kernelmanager.ui.MainUiState
import org.wonderful.kernelmanager.ui.components.ChannelBadge
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.components.KernelFeaturesDialog
import org.wonderful.kernelmanager.ui.components.SectionHeader
import org.wonderful.kernelmanager.ui.components.StatusPill
import org.wonderful.kernelmanager.ui.components.TonalCard
import org.wonderful.kernelmanager.ui.components.VendorLogo
import org.wonderful.kernelmanager.ui.components.formatKhz
import org.wonderful.kernelmanager.ui.components.formatUptime
import org.wonderful.kernelmanager.ui.components.openExternalUrl
import org.wonderful.kernelmanager.ui.components.rootLabel
import org.wonderful.kernelmanager.ui.components.rootMethodPainter

private enum class DeviceCategory(val label: String) {
    ALL("All"),
    HARDWARE("Hardware"),
    PRIVATE("Identifiers"),
    OS("Software"),
    KERNEL("Kernel"),
    HEALTH("Health"),
    SENSORS("Sensors"),
}

private val AndroidGreen = Color(0xFF3DDC84)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceScreen(
    state: MainUiState,
    onCopiedReport: (String) -> Unit,
    onRevealIdentifiers: () -> Unit,
    onHideIdentifiers: () -> Unit,
) {
    val hw = state.profile ?: return
    val snap = state.snapshot
    val dev = hw.deviceInfo
    val features = hw.features
    val build = features.build
    val virt = features.virtualization
    val bat = hw.batteryHealth
    val ufs = hw.ufsHealth
    val hasRoot = state.hasRoot
    val identifiers = state.identifiers
    val identifiersLoading = state.identifiersLoading
    val context = LocalContext.current

    var category by rememberSaveable { mutableStateOf(DeviceCategory.ALL) }
    var showAllFeatures by remember { mutableStateOf(false) }
    var showFingerprint by remember { mutableStateOf(false) }
    var showCmdline by remember { mutableStateOf(false) }
    var showAllSensors by remember { mutableStateOf(false) }

    fun visible(target: DeviceCategory) = category == DeviceCategory.ALL || category == target

    val copyText: (String, String) -> Unit = { label, text ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        onCopiedReport("$label copied")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            DeviceHeaderCard(
                dev = dev,
                onCopyReport = { copyText("Device report", buildSpecReport(hw, state)) },
            )
        }

        item(key = "categories") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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

        if (visible(DeviceCategory.HARDWARE)) {
            item(key = "h-id") { SectionHeader("Device", icon = Icons.Rounded.PhoneAndroid) }
            item(key = "c-id") {
                TonalCard {
                    InfoKeyValueRow("Model", "${dev.manufacturer} ${dev.model}")
                    InfoKeyValueRow("Brand", dev.brand)
                    InfoKeyValueRow("Codename", dev.codename, monospace = true)
                    InfoKeyValueRow("Product", dev.product, monospace = true)
                    InfoKeyValueRow("Board / hardware", "${dev.board} / ${dev.hardware}", monospace = true)
                    dev.hardwareRevision?.let { InfoKeyValueRow("Hardware revision", it, monospace = true) }
                    InfoKeyValueRow("SoC", dev.socName)
                    InfoKeyValueRow("ABIs", dev.abiList, monospace = true)
                    InfoKeyValueRow("Page size", "${dev.pageSizeKb} KB", monospace = true)
                    dev.gpuDriver?.let { InfoKeyValueRow("GPU driver", it, monospace = true) }
                    dev.vulkanVersion?.let { InfoKeyValueRow("Vulkan", it, monospace = true) }
                }
            }

            item(key = "h-cpu") { SectionHeader("CPU", icon = Icons.Rounded.Memory) }
            item(key = "c-cpu") {
                TonalCard {
                    InfoKeyValueRow("Cores", "${dev.cpuCores} (${build.arch})", monospace = true)
                    snap?.loadAvg?.let { InfoKeyValueRow("Load 1/5/15 min", it, monospace = true) }
                    InfoKeyValueRow(
                        "Uptime / deep sleep",
                        "${formatUptime(dev.uptimeMs)} / ${formatUptime(dev.deepSleepMs)}",
                        monospace = true,
                    )
                    if (hw.clusters.isNotEmpty()) {
                        HorizontalDivider()
                        for (c in hw.clusters) {
                            InfoKeyValueRow(
                                label = "${c.label} (${c.affectedCpus})",
                                value = "${formatKhz(c.availableFreqsKhz.firstOrNull() ?: 0L)} – " +
                                    formatKhz(c.availableFreqsKhz.lastOrNull() ?: 0L),
                                monospace = true,
                            )
                        }
                    }
                    if (dev.cpuCaches.isNotEmpty()) {
                        HorizontalDivider()
                        InfoKeyValueRow("Caches", dev.cpuCaches.joinToString(" · "), monospace = true)
                    }
                    if (dev.cpuFeatures.isNotEmpty()) {
                        HorizontalDivider()
                        val keyFlags = listOf("atomics", "paca", "pacg", "sve", "sve2", "aes", "sha2", "asimddp", "i8mm", "bf16", "bti", "mte")
                        val present = keyFlags.filter { k -> dev.cpuFeatures.any { it.equals(k, ignoreCase = true) } }
                        if (present.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for (flag in present) StatusPill(label = flag.uppercase(), active = true)
                            }
                        }
                        TextButton(onClick = { showAllFeatures = !showAllFeatures }) {
                            Text(if (showAllFeatures) "Hide ISA flags" else "Show all ${dev.cpuFeatures.size} ISA flags")
                        }
                        if (showAllFeatures) CodeBlock(dev.cpuFeatures.joinToString(" "))
                    }
                }
            }

            item(key = "h-disp") { SectionHeader("Display", icon = Icons.Rounded.DisplaySettings) }
            item(key = "c-disp") {
                TonalCard {
                    InfoKeyValueRow("Active mode", dev.displaySummary, monospace = true)
                    dev.displayModes?.let { InfoKeyValueRow("Refresh rates", it, monospace = true) }
                    dev.hdrCapabilities?.let { InfoKeyValueRow("HDR", it) }
                    InfoKeyValueRow("Wide color", if (dev.wideColorGamut) "Display P3" else "sRGB")
                }
            }

            item(key = "h-mem") { SectionHeader("Memory & storage", icon = Icons.Rounded.SdStorage) }
            item(key = "c-mem") {
                TonalCard {
                    val ramTotal = (snap?.ramTotalMb ?: dev.ramTotalMb).coerceAtLeast(1L)
                    val ramUsed = snap?.ramUsedMb ?: 0L
                    InfoKeyValueRow("RAM", "$ramUsed / $ramTotal MB", monospace = true)
                    LinearProgressIndicator(
                        progress = { (ramUsed.toFloat() / ramTotal.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (snap != null && (snap.ramAvailMb > 0L || snap.ramCachedMb > 0L)) {
                        InfoKeyValueRow("Available / cached", "${snap.ramAvailMb} / ${snap.ramCachedMb} MB", monospace = true)
                    }
                    snap?.system?.let { sys ->
                        InfoKeyValueRow(
                            "ZRAM",
                            if (sys.zramTotalMb > 0L) "${sys.zramUsedMb} / ${sys.zramTotalMb} MB (${sys.zramAlgo})" else "Off",
                            monospace = true,
                        )
                    }
                    HorizontalDivider()
                    val dataFrac = if (dev.storageTotalGb > 0f) (dev.storageUsedGb / dev.storageTotalGb).coerceIn(0f, 1f) else 0f
                    InfoKeyValueRow(
                        "Data",
                        String.format("%.1f / %.1f GB", dev.storageUsedGb, dev.storageTotalGb),
                        monospace = true,
                    )
                    LinearProgressIndicator(progress = { dataFrac }, modifier = Modifier.fillMaxWidth())
                    if (dev.systemTotalGb > 0f) {
                        InfoKeyValueRow(
                            "System",
                            String.format("%.2f / %.2f GB", dev.systemUsedGb, dev.systemTotalGb),
                            monospace = true,
                        )
                    }
                }
            }
        }

        if (visible(DeviceCategory.PRIVATE)) {
            item(key = "h-private") { SectionHeader("Identifiers", icon = Icons.Rounded.Lock) }
            item(key = "c-private") {
                IdentifiersCard(
                    identifiers = identifiers,
                    loading = identifiersLoading,
                    hasRoot = hasRoot,
                    onReveal = onRevealIdentifiers,
                    onHide = onHideIdentifiers,
                    onCopy = copyText,
                )
            }
        }

        if (visible(DeviceCategory.OS)) {
            item(key = "h-os") { SectionHeader("Software", icon = Icons.Rounded.Android) }
            item(key = "c-os") {
                TonalCard {
                    InfoKeyValueRow("Android", "${dev.androidRelease} (API ${dev.sdkInt})")
                    InfoKeyValueRow("Security patch", dev.securityPatch, monospace = true)
                    InfoKeyValueRow("Build", dev.buildDisplay, monospace = true)
                    InfoKeyValueRow("Build ID", dev.buildId, monospace = true)
                    InfoKeyValueRow("Type / tags", "${dev.buildType} / ${dev.buildTags}", monospace = true)
                    InfoKeyValueRow("Bootloader", dev.bootloader, monospace = true)
                    InfoKeyValueRow("Baseband", dev.baseband, monospace = true)
                }
            }
            item(key = "h-boot") { SectionHeader("Boot & security", icon = Icons.Rounded.Security) }
            item(key = "c-boot") {
                TonalCard {
                    dev.activeSlot?.let { InfoKeyValueRow("Active slot", it, monospace = true) }
                    InfoKeyValueRow("SELinux", dev.selinuxMode ?: "Needs root")
                    dev.verifiedBootState?.let { InfoKeyValueRow("Verified boot", it) }
                    dev.verityMode?.let { InfoKeyValueRow("dm-verity", it) }
                    dev.bootloaderLockState?.let { InfoKeyValueRow("Bootloader", it) }
                    dev.encryptionState?.let { InfoKeyValueRow("Encryption", it) }
                    dev.trebleEnabled?.let {
                        val vndk = dev.vndkVersion?.let { v -> " (VNDK $v)" }.orEmpty()
                        InfoKeyValueRow("Treble", (if (it) "Supported" else "No") + vndk)
                    }
                    TextButton(onClick = { showFingerprint = !showFingerprint }) {
                        Text(if (showFingerprint) "Hide fingerprint" else "Show build fingerprint")
                    }
                    if (showFingerprint) CodeBlock(dev.fingerprint)
                }
            }
        }

        if (visible(DeviceCategory.KERNEL)) {
            item(key = "h-kbuild") { SectionHeader("Kernel build", icon = Icons.Rounded.DeveloperBoard) }
            item(key = "c-kbuild") { KernelBuildCard(hw) }

            item(key = "h-root") { SectionHeader("Root", icon = Icons.Rounded.AdminPanelSettings) }
            item(key = "c-root") {
                TonalCard {
                    RootManagerRow(features, hasRoot)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(
                            label = if (features.hasSusfs) "SUSFS ${features.susfsVersion.orEmpty()}".trim() else "SUSFS",
                            active = features.hasSusfs,
                            painter = painterResource(id = R.drawable.ic_susfs),
                        )
                        StatusPill(
                            label = if (features.hasNoMount) "NoMount ${features.noMountVersion.orEmpty()}".trim() else "NoMount",
                            active = features.hasNoMount,
                            icon = Icons.Rounded.LayersClear,
                        )
                        StatusPill(
                            label = "Droidspaces",
                            active = features.droidspacesReady,
                            icon = Icons.Rounded.ViewInAr,
                        )
                    }
                }
            }

            item(key = "h-virt") { SectionHeader("Virtualization", icon = Icons.Rounded.ViewInAr) }
            item(key = "c-virt") {
                TonalCard {
                    InfoKeyValueRow("KVM", virt.kvmMode)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(label = "/dev/kvm", active = virt.hasKvmDevice)
                        StatusPill(label = "BPF JIT", active = virt.hasBpfJit)
                        StatusPill(label = "LSE atomics", active = virt.hasLseAtomics)
                        StatusPill(label = "PAC", active = virt.hasPtrAuth)
                        StatusPill(label = "vhost-vsock", active = virt.hasVhostVsock)
                        StatusPill(label = "vhost-net", active = virt.hasVhostNet)
                        StatusPill(label = "THP", active = virt.hasThp)
                    }
                    snap?.system?.maxMapCount?.let { InfoKeyValueRow("vm.max_map_count", it.toString(), monospace = true) }
                    snap?.system?.kvmHaltPollNs?.let { InfoKeyValueRow("kvm.halt_poll_ns", "$it ns", monospace = true) }
                    if (!build.cmdline.isNullOrBlank()) {
                        TextButton(onClick = { showCmdline = !showCmdline }) {
                            Text(if (showCmdline) "Hide kernel cmdline" else "Show kernel cmdline")
                        }
                        if (showCmdline) CodeBlock(build.cmdline)
                    }
                }
            }
        }

        if (visible(DeviceCategory.HEALTH)) {
            item(key = "h-health") { SectionHeader("Battery & storage health", icon = Icons.Rounded.BatteryChargingFull) }
            item(key = "c-health") {
                TonalCard {
                    InfoKeyValueRow("Battery health", bat.healthLabel + (bat.healthPercent?.let { " ($it%)" }.orEmpty()))
                    bat.cycleCount?.let { InfoKeyValueRow("Charge cycles", "$it", monospace = true) }
                    if (bat.fullCapacityMah != null || bat.designCapacityMah != null) {
                        InfoKeyValueRow(
                            "Full / design",
                            "${bat.fullCapacityMah ?: "--"} / ${bat.designCapacityMah ?: "--"} mAh",
                            monospace = true,
                        )
                    }
                    bat.mfgDate?.let { InfoKeyValueRow("Manufactured", it, monospace = true) }
                    bat.firstUsageDate?.let { InfoKeyValueRow("First used", it, monospace = true) }
                    bat.resistanceMohm?.let { InfoKeyValueRow("Resistance", "$it mΩ", monospace = true) }
                    HorizontalDivider()
                    val flashId = listOfNotNull(ufs.vendor, ufs.model, ufs.revision?.let { "rev $it" })
                        .joinToString(" ").ifBlank { "Needs root" }
                    InfoKeyValueRow("UFS chip", flashId)
                    ufs.specVersion?.let { InfoKeyValueRow("UFS spec", it, monospace = true) }
                    ufs.gearInfo?.let { InfoKeyValueRow("UFS link", it, monospace = true) }
                    ufs.lifeTimeA?.let { InfoKeyValueRow("Wear A", it) }
                    ufs.lifeTimeB?.let { InfoKeyValueRow("Wear B", it) }
                    ufs.preEolInfo?.let { InfoKeyValueRow("Pre-EOL", it) }
                }
            }
        }

        if (visible(DeviceCategory.SENSORS) && dev.sensors.isNotEmpty()) {
            item(key = "h-sensors") { SectionHeader("Sensors (${dev.sensors.size})", icon = Icons.Rounded.Sensors) }
            item(key = "c-sensors") {
                TonalCard {
                    val shown = if (showAllSensors) dev.sensors else dev.sensors.take(8)
                    shown.forEachIndexed { idx, s ->
                        if (idx > 0) HorizontalDivider()
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(s.typeLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(s.vendor, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(s.name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (dev.sensors.size > 8) {
                        TextButton(onClick = { showAllSensors = !showAllSensors }) {
                            Text(if (showAllSensors) "Show fewer" else "Show all ${dev.sensors.size}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceHeaderCard(dev: DeviceInfo, onCopyReport: () -> Unit) {
    TonalCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            VendorLogo(
                manufacturer = dev.manufacturer,
                brand = dev.brand,
                model = dev.model,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dev.manufacturer.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = dev.model,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${dev.codename} · ${dev.socName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    Icons.Rounded.Android,
                    contentDescription = "Android",
                    tint = AndroidGreen,
                    modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Android ${dev.androidRelease}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "API ${dev.sdkInt} · patch ${dev.securityPatch}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        OutlinedButton(
            onClick = onCopyReport,
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text("Copy report")
        }
    }
}

@Composable
private fun KernelBuildCard(hw: HardwareProfile) {
    val features = hw.features
    val build = features.build
    val info = build.wonderfulBuild
    val context = LocalContext.current
    var showRawVersion by remember { mutableStateOf(false) }
    var showFeaturesDialog by remember { mutableStateOf(false) }

    if (showFeaturesDialog) {
        KernelFeaturesDialog(hw = hw, onDismiss = { showFeaturesDialog = false })
    }

    TonalCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (build.isWonderfulKernel) {
                Image(
                    painter = painterResource(R.drawable.ic_wonderful_logo),
                    contentDescription = "Wonderful Kernel",
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = if (build.isWonderfulKernel) "Wonderful Kernel" else "Kernel",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            info?.let { ChannelBadge(it.channel) }
        }
        (info?.version ?: build.inferredVersion)?.let { v ->
            val fmt = if (v.firstOrNull()?.isDigit() == true) "v$v" else v
            InfoKeyValueRow("Version", fmt, monospace = true)
        }
        InfoKeyValueRow("Release", build.release, monospace = true)
        listOfNotNull(build.buildNumber, build.preemptModel).joinToString(" · ")
            .takeIf { it.isNotBlank() }
            ?.let { InfoKeyValueRow("Build / preempt", it, monospace = true) }
        val devName = info?.displayDeveloper ?: build.builder
        val ghUrl = info?.githubUrl
        if (devName != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (ghUrl != null) Modifier.clickable { openExternalUrl(context, ghUrl) } else Modifier),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Built by",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = devName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (ghUrl != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (info?.isSignedAndVerified == true) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified signature",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    } else if (ghUrl != null) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open GitHub profile",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
        if (info != null) {
            val sigText = when (info.signatureStatus) {
                BuildSignatureStatus.VERIFIED -> "Verified"
                BuildSignatureStatus.INVALID -> "Invalid"
                BuildSignatureStatus.UNKNOWN_KEY -> "Unknown key"
                BuildSignatureStatus.UNSIGNED -> "Unsigned"
            }
            InfoKeyValueRow("Signature", sigText, monospace = true)
        }
        (info?.buildDate ?: build.buildDate)?.let { InfoKeyValueRow("Build date", it) }
        info?.commit?.let { InfoKeyValueRow("Commit", it, monospace = true) }
        (info?.variant ?: build.inferredVariant)?.let { InfoKeyValueRow("Variant", it, monospace = true) }
        info?.device?.let { InfoKeyValueRow("Target", it, monospace = true) }
        build.compiler?.let { InfoKeyValueRow("Toolchain", it) }
        build.ltoMode?.let { InfoKeyValueRow("Optimization (LTO)", it, monospace = true) }
        info?.extra?.filterKeys { it != "lto" }?.forEach { (k, v) ->
            InfoKeyValueRow(k.replace('_', ' ').replaceFirstChar { it.uppercase() }, v)
        }

        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onClick = { showFeaturesDialog = true }) {
                Icon(Icons.Rounded.DeveloperBoard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Features")
            }
            TextButton(onClick = { showRawVersion = !showRawVersion }) {
                Text(if (showRawVersion) "Hide /proc/version" else "/proc/version")
            }
        }
        if (showRawVersion) {
            CodeBlock(build.fullVersionString)
        }
    }
}

@Composable
private fun RootManagerRow(features: FeatureFlags, hasRoot: Boolean) {
    val painter = rootMethodPainter(features.rootMethod)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = if (hasRoot) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                val tint = if (hasRoot) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                if (painter != null) {
                    Icon(painter, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                } else {
                    Icon(
                        if (features.rootMethod == RootMethod.NONE) Icons.Rounded.GppBad else Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(rootLabel(features), style = MaterialTheme.typography.titleMedium)
            Text(
                text = when {
                    !hasRoot -> "Not granted"
                    features.rootUapi != null -> "Granted · UAPI ${features.rootUapi}"
                    else -> "Granted"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun IdentifiersCard(
    identifiers: DeviceIdentifiers?,
    loading: Boolean,
    hasRoot: Boolean,
    onReveal: () -> Unit,
    onHide: () -> Unit,
    onCopy: (String, String) -> Unit,
) {
    TonalCard {
        if (identifiers == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = if (hasRoot) {
                        "IMEI, serial number and MAC addresses stay hidden until you ask. They're never saved or added to the device report."
                    } else {
                        "Reading IMEI, serial and MAC addresses needs root. Only the app-scoped Android ID is available."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
            FilledTonalButton(onClick = onReveal, enabled = !loading) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(ButtonDefaults.IconSize), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                }
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Load identifiers")
            }
        } else {
            val rows = buildList {
                identifiers.imeis.forEachIndexed { i, v ->
                    add((if (identifiers.imeis.size > 1) "IMEI ${i + 1}" else "IMEI") to v)
                }
                identifiers.serial?.let { add("Serial number" to it) }
                identifiers.oemSerial?.let { add("OEM serial" to it) }
                identifiers.wifiMac?.let { add("Wi-Fi MAC" to it) }
                identifiers.bluetoothMac?.let { add("Bluetooth MAC" to it) }
                identifiers.androidId?.let { add("Android ID" to it) }
            }
            if (rows.isEmpty()) {
                Text("No identifiers could be read.", style = MaterialTheme.typography.bodyMedium)
            }
            for ((label, value) in rows) {
                SecretRow(label, value, onCopy)
            }
            TextButton(onClick = onHide) {
                Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Hide and forget")
            }
        }
    }
}

/** A value that stays masked until the user taps the eye. */
@Composable
private fun SecretRow(label: String, value: String, onCopy: (String, String) -> Unit) {
    var shown by remember(value) { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (shown) value else maskOf(value),
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = FontFamily.Monospace,
            )
        }
        IconButton(onClick = { shown = !shown }) {
            Icon(
                if (shown) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = if (shown) "Hide $label" else "Show $label",
            )
        }
        IconButton(onClick = { onCopy(label, value) }) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label")
        }
    }
}

/** Keeps separators and the last 2 characters so users can tell values apart. */
private fun maskOf(v: String): String =
    v.mapIndexed { i, c -> if (c == ':' || i >= v.length - 2) c else '•' }.joinToString("")

@Composable
private fun CodeBlock(text: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        )
    }
}

private fun buildSpecReport(hw: HardwareProfile, state: MainUiState): String = buildString {
    val dev = hw.deviceInfo
    val f = hw.features
    val b = f.build
    val v = f.virtualization
    appendLine("=== Wonderful Kernel Manager · device report ===")
    appendLine("Device: ${dev.manufacturer} ${dev.model} (${dev.codename})")
    appendLine("SoC: ${dev.socName} | Board: ${dev.board} | ABIs: ${dev.abiList}")
    appendLine("Android: ${dev.androidRelease} (SDK ${dev.sdkInt}) | Patch: ${dev.securityPatch}")
    appendLine("Build: ${dev.buildDisplay} (${dev.buildId})")
    appendLine("Kernel: ${b.release}")
    b.wonderfulBuild?.let { w ->
        appendLine(
            "Wonderful: " + listOfNotNull(
                w.version?.let { "v$it" },
                w.channel.label,
                w.developer?.let { "by $it" },
                w.commit,
            ).joinToString(" · "),
        )
    } ?: b.builder?.let { appendLine("Built by: $it") }
    b.compiler?.let { appendLine("Compiler: $it") }
    listOfNotNull(b.buildNumber, b.preemptModel, b.ltoMode, if (b.hasRelr) "RELR" else null)
        .takeIf { it.isNotEmpty() }
        ?.let { appendLine("Build flags: ${it.joinToString(" · ")}") }
    appendLine("Root: ${rootLabel(f)}" + (f.rootUapi?.let { " (UAPI $it)" } ?: ""))
    appendLine("Modules: SUSFS=${f.hasSusfs} NoMount=${f.hasNoMount} Droidspaces=${f.droidspacesReady}")
    appendLine("Page size: ${dev.pageSizeKb} KB | RAM: ${dev.ramTotalMb} MB | Storage: ${String.format("%.1f/%.1f GB", dev.storageUsedGb, dev.storageTotalGb)}")
    appendLine("Display: ${dev.displaySummary} ${dev.displayModes?.let { "($it)" }.orEmpty()}")
    appendLine("KVM: ${v.kvmMode} | LSE=${v.hasLseAtomics} | PAC=${v.hasPtrAuth} | BPF_JIT=${v.hasBpfJit}")
    hw.batteryHealth.cycleCount?.let { appendLine("Battery: ${hw.batteryHealth.healthLabel}, $it cycles, health=${hw.batteryHealth.healthPercent ?: "--"}%") }
    hw.ufsHealth.model?.let { appendLine("UFS: ${hw.ufsHealth.vendor.orEmpty()} $it | A=${hw.ufsHealth.lifeTimeA ?: "--"} | EOL=${hw.ufsHealth.preEolInfo ?: "--"}") }
    state.snapshot?.let { snap ->
        appendLine("Live: CPU=${String.format("%.0f%%", snap.cpuUsagePct)} Battery=${snap.battery.capacityPct}% (${String.format("%.1f°C", snap.battery.tempC)})")
    }
}
