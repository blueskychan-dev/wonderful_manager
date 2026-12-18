package org.wonderful.kernelmanager.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.wonderful.kernelmanager.BuildConfig
import org.wonderful.kernelmanager.data.AppReleaseInfo
import org.wonderful.kernelmanager.data.KernelManifestInfo
import org.wonderful.kernelmanager.data.SettingsStore
import org.wonderful.kernelmanager.data.UpdateChecker
import org.wonderful.kernelmanager.hardware.BuildSignatureStatus
import org.wonderful.kernelmanager.hardware.GpuBackend
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.hardware.RootMethod
import org.wonderful.kernelmanager.hardware.VoltageBackend

fun openExternalUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Throwable) {
    }
}

private data class KernelFeatureEntry(
    val name: String,
    val detail: String,
)

private fun kernelMajorVersion(release: String): Int =
    release.substringBefore('.').toIntOrNull() ?: 0

/**
 * Lists only features actually detected on the running device and kernel.
 */
@Composable
fun KernelFeaturesDialog(
    hw: HardwareProfile,
    onDismiss: () -> Unit,
) {
    val features = hw.features
    val build = features.build
    val virt = features.virtualization
    val major = kernelMajorVersion(build.release)

    val rootItems = buildList {
        if (features.rootMethod != RootMethod.NONE) {
            val uapi = features.rootUapi?.let { "UAPI $it" } ?: "Active"
            add(KernelFeatureEntry(rootLabel(features), uapi))
        }
        if (features.hasSusfs) {
            add(KernelFeatureEntry("SUSFS", features.susfsVersion?.ifBlank { "Active" } ?: "Active"))
        }
        if (features.hasNoMount) {
            add(KernelFeatureEntry("NoMount", features.noMountVersion?.ifBlank { "Active" } ?: "Active"))
        }
        if (features.droidspacesReady) {
            add(KernelFeatureEntry("Droidspaces", "Ready"))
        }
    }

    val virtItems = buildList {
        if (virt.hasKvmDevice || build.hasExynosKvmEl2) {
            val mode = when {
                virt.kvmMode.contains("Protected", ignoreCase = true) -> "Protected (pKVM)"
                virt.kvmMode.contains("nVHE", ignoreCase = true) -> "nVHE (EL2)"
                build.hasExynosKvmEl2 -> "EL2 (nVHE)"
                else -> "Enabled"
            }
            add(KernelFeatureEntry("KVM", mode))
        }
        if (virt.hasVhostNet) add(KernelFeatureEntry("vhost-net", "Enabled"))
        if (virt.hasVhostVsock) add(KernelFeatureEntry("vhost-vsock", "Enabled"))
        if (virt.hasThp) add(KernelFeatureEntry("THP", "Enabled"))
        if (build.hasHugetlb) add(KernelFeatureEntry("HugeTLB", "Enabled"))
        if (build.hasKsm) add(KernelFeatureEntry("KSM", "Enabled"))
        if (virt.hasBpfJit) add(KernelFeatureEntry("BPF JIT", "Enabled"))
    }

    val kernelItems = buildList {
        if (features.hasBbr) {
            val bbrLabel = when {
                build.hasTcpPlb -> "BBRv3 + PLB"
                major >= 6 -> "BBRv3"
                else -> "BBR"
            }
            add(KernelFeatureEntry("TCP congestion", bbrLabel))
        }
        if (build.hasCassScheduler) add(KernelFeatureEntry("Scheduler", "CASS"))
        if (features.hasMglru) add(KernelFeatureEntry("MGLRU", "Enabled"))
        build.ltoMode?.takeIf { !it.equals("Disabled", ignoreCase = true) }?.let {
            add(KernelFeatureEntry("LTO", it))
        }
        if (build.hasRelr) add(KernelFeatureEntry("RELR", "Enabled"))
        if (build.hasRamoops) add(KernelFeatureEntry("pstore / ramoops", "Enabled"))
        if (features.hasZramWriteback) add(KernelFeatureEntry("ZRAM writeback", "Enabled"))
        if (hw.gpu.backend != GpuBackend.NONE) {
            val gpuLabel = hw.gpu.displayName.ifBlank { hw.gpu.backend.name }
            add(KernelFeatureEntry("GPU control", gpuLabel))
        }
        if (hw.hasPowerEfficientWq) add(KernelFeatureEntry("Power-efficient WQ", "Supported"))
        if (hw.hasExynosHotplug) add(KernelFeatureEntry("Exynos hotplug", "Supported"))
        if (hw.hasExynosCstate) add(KernelFeatureEntry("Exynos C-state", "Supported"))
    }

    val powerItems = buildList {
        if (hw.voltage.domains.isNotEmpty() || hw.voltage.backend != VoltageBackend.NONE) {
            val label = when {
                hw.voltage.writable -> "Writable (${hw.voltage.stepUv / 1000.0} mV)"
                else -> "Read-only FV tables"
            }
            add(KernelFeatureEntry("Voltage", label))
        }
        if (hw.charger.hasBypassCharging || hw.charger.genericSuspendPath != null) {
            add(KernelFeatureEntry("Bypass / pause charging", "Supported"))
        }
        if (hw.charger.hasChargeStopLevel) add(KernelFeatureEntry("Charge stop limit", "Supported"))
        if (hw.charger.hasChargeCurrentLimit || hw.charger.fallbackCurrentLimitPath != null) {
            add(KernelFeatureEntry("Current limit", "Supported"))
        }
        if (hw.charger.hasChargeVoltageLimit) add(KernelFeatureEntry("Voltage limit", "Supported"))
        if (hw.thermalControl.supported) add(KernelFeatureEntry("Thermal modes", "Supported"))
        if (hw.odpmEnergyPaths.isNotEmpty()) add(KernelFeatureEntry("ODPM power rails", "${hw.odpmEnergyPaths.size} rails"))
    }

    val sections = listOf(
        Triple("Root & hiding", Icons.Rounded.Security, rootItems),
        Triple("Virtualization", Icons.Rounded.ViewInAr, virtItems),
        Triple("Kernel & network", Icons.Rounded.DeveloperBoard, kernelItems),
        Triple("Power & voltage", Icons.Rounded.BatteryChargingFull, powerItems),
    ).filter { it.third.isNotEmpty() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Kernel features")
                Text(
                    text = "${hw.deviceModel} (${hw.deviceCodename})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (sections.isEmpty()) {
                    Text(
                        text = "No extra kernel features detected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    sections.forEachIndexed { idx, (title, icon, items) ->
                        if (idx > 0) HorizontalDivider()
                        FeatureGroupSection(title = title, icon = icon, items = items)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
private fun FeatureGroupSection(
    title: String,
    icon: ImageVector,
    items: List<KernelFeatureEntry>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        for (item in items) {
            InfoKeyValueRow(label = item.name, value = item.detail, monospace = false)
        }
    }
}

/**
 * In-app updater for Wonderful Kernel Manager (GitHub Releases) and AnyKernel3
 * kernel manifests (HTTPS JSON with optional SHA-256 verification before flashing).
 */
@Composable
fun KernelUpdaterDialog(
    hw: HardwareProfile,
    hasRoot: Boolean,
    onDismiss: () -> Unit,
    onOpenFlasher: () -> Unit,
    onFlashDownloadedZip: (Uri) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { SettingsStore(context) }
    val build = hw.features.build
    val wb = build.wonderfulBuild
    val version = wb?.formattedVersion
        ?: build.inferredVersion?.let { if (it.first().isDigit()) "v$it" else it }
        ?: "Unknown"

    var appChecking by remember { mutableStateOf(false) }
    var appRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var appError by remember { mutableStateOf<String?>(null) }

    val initialManifest = remember(wb?.url) {
        store.kernelManifestUrl.ifBlank {
            wb?.url?.takeIf { it.startsWith("https://") && it.endsWith(".json", ignoreCase = true) }.orEmpty()
        }
    }
    var manifestUrl by remember { mutableStateOf(initialManifest) }
    var manifestChecking by remember { mutableStateOf(false) }
    var manifestInfo by remember { mutableStateOf<KernelManifestInfo?>(null) }
    var manifestError by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.CloudDownload, contentDescription = null) },
        title = { Text("Kernel & App Updater") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InfoKeyValueRow("Installed kernel", version, monospace = true)
                wb?.channel?.label?.let { InfoKeyValueRow("Channel", it) }
                InfoKeyValueRow("Target", wb?.device ?: hw.deviceCodename, monospace = true)
                wb?.commit?.let { InfoKeyValueRow("Commit", it, monospace = true) }
                val sigLabel = when (wb?.signatureStatus) {
                    BuildSignatureStatus.VERIFIED -> "Verified (${wb.verifiedMaintainer?.name})"
                    BuildSignatureStatus.INVALID -> "Invalid"
                    BuildSignatureStatus.UNKNOWN_KEY -> "Unknown key"
                    BuildSignatureStatus.UNSIGNED, null -> "Unsigned"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Signature",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (wb?.isSignedAndVerified == true) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = sigLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = if (wb?.isSignedAndVerified == true) FontFamily.Default else FontFamily.Monospace,
                        )
                    }
                }

                val downloadPageUrl = wb?.url?.takeIf { it.startsWith("http", ignoreCase = true) }
                if (downloadPageUrl != null) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, downloadPageUrl) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open kernel downloads page")
                    }
                }

                HorizontalDivider()
                Text(
                    text = "Manager update (v${BuildConfig.VERSION_NAME})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                FilledTonalButton(
                    enabled = !appChecking,
                    onClick = {
                        appChecking = true
                        appError = null
                        scope.launch {
                            val res = UpdateChecker.checkManagerUpdates()
                            appChecking = false
                            res.onSuccess { appRelease = it }
                                .onFailure { appError = it.message ?: "Update check failed" }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (appChecking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Checking GitHub Releases...")
                    } else {
                        Text("Check Manager updates")
                    }
                }
                appError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                appRelease?.let { rel ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (rel.isNewerThanInstalled) {
                                    "Available: ${rel.tagName} (${rel.publishedAt})"
                                } else {
                                    "Up to date (${rel.tagName})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            if (rel.notes.isNotBlank()) {
                                Text(
                                    text = rel.notes.take(260),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            TextButton(onClick = { openExternalUrl(context, rel.apkDownloadUrl ?: rel.htmlUrl) }) {
                                Text(if (rel.apkDownloadUrl != null) "Download APK" else "Open release page")
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text(
                    text = "Kernel JSON manifest (HTTPS)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(
                    value = manifestUrl,
                    onValueChange = { manifestUrl = it; manifestError = null },
                    label = { Text("Manifest JSON URL") },
                    placeholder = { Text("https://.../kernel-manifest.json") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    enabled = manifestUrl.startsWith("https://") && !manifestChecking && !downloading,
                    onClick = {
                        store.kernelManifestUrl = manifestUrl
                        manifestChecking = true
                        manifestError = null
                        manifestInfo = null
                        scope.launch {
                            val res = UpdateChecker.fetchKernelManifest(manifestUrl)
                            manifestChecking = false
                            res.onSuccess { manifestInfo = it }
                                .onFailure { manifestError = it.message ?: "Manifest fetch failed" }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (manifestChecking) "Checking manifest..." else "Fetch kernel manifest")
                }
                manifestError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                manifestInfo?.let { info ->
                    val deviceMismatch = info.device.isNotBlank() &&
                        !info.device.equals(hw.deviceCodename, ignoreCase = true) &&
                        !info.device.equals(wb?.device, ignoreCase = true)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (deviceMismatch) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            InfoKeyValueRow("Manifest version", "${info.version} (${info.channel})", monospace = true)
                            if (info.device.isNotBlank()) InfoKeyValueRow("Device", info.device, monospace = true)
                            InfoKeyValueRow("Source", info.downloadUrl, monospace = true)
                            InfoKeyValueRow("SHA-256", info.expectedSha256?.take(20)?.plus("...") ?: "Not specified (verify source)", monospace = true)
                            if (deviceMismatch) {
                                Text(
                                    text = "Warning: manifest target (${info.device}) does not match this device (${hw.deviceCodename}).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            if (info.changelog.isNotBlank()) {
                                Text(info.changelog.take(280), style = MaterialTheme.typography.bodySmall)
                            }
                            if (downloading) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else if (hasRoot) {
                                Button(
                                    onClick = {
                                        downloading = true
                                        downloadProgress = 0f
                                        manifestError = null
                                        scope.launch {
                                            val dl = UpdateChecker.downloadKernelZip(context, info) { p ->
                                                downloadProgress = p
                                            }
                                            downloading = false
                                            dl.onSuccess { uri ->
                                                onDismiss()
                                                onFlashDownloadedZip(uri)
                                            }.onFailure { err ->
                                                manifestError = err.message ?: "Download failed"
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Download, verify & inspect ZIP")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (hasRoot) {
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenFlasher()
                    },
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Flash local zip")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
