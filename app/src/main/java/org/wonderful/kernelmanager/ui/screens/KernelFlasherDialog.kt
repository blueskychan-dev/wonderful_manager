package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.data.FlashTargetSlot
import org.wonderful.kernelmanager.data.KernelFlasher
import org.wonderful.kernelmanager.data.KernelZipInspect
import org.wonderful.kernelmanager.ui.FlashSessionState
import org.wonderful.kernelmanager.ui.FlashStage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KernelFlasherDialog(
    flashState: FlashSessionState,
    activeSlot: String?,
    hasRoot: Boolean,
    supportsPkvmOverride: Boolean,
    onSelectTargetSlot: (FlashTargetSlot) -> Unit,
    onSetPreservePkvmOff: (Boolean) -> Unit,
    onConfirmFlash: (KernelZipInspect, FlashTargetSlot, Boolean) -> Unit,
    onBackupFirst: (FlashTargetSlot) -> Unit,
    onReboot: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val inspect = flashState.inspect
    val scrollState = rememberScrollState()
    val normActive = KernelFlasher.normalizeSlot(activeSlot)
    val inactiveSlot = KernelFlasher.oppositeSlot(normActive)
    val isAbDevice = normActive != null && inactiveSlot != null
    val effectiveTarget = if (isAbDevice) flashState.targetSlot else FlashTargetSlot.ACTIVE
    val resolvedSlotSuffix = KernelFlasher.resolveTargetSlotSuffix(normActive, effectiveTarget)

    LaunchedEffect(flashState.logs.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    val canDismiss = flashState.stage != FlashStage.FLASHING && flashState.stage != FlashStage.BACKING_UP

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        icon = {
            when (flashState.stage) {
                FlashStage.SUCCESS -> Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                FlashStage.FAILED -> Icon(
                    Icons.Rounded.Error,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
                else -> Icon(
                    Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
        title = {
            Text(
                text = when (flashState.stage) {
                    FlashStage.CONFIRM -> "Confirm Kernel Flash"
                    FlashStage.BACKING_UP -> "Backing Up Boot Partitions"
                    FlashStage.FLASHING -> "Flashing AnyKernel3..."
                    FlashStage.SUCCESS -> "Flash Completed"
                    FlashStage.FAILED -> "Flash Failed"
                    FlashStage.IDLE -> "Kernel Flasher"
                },
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (flashState.stage == FlashStage.CONFIRM && inspect != null) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = inspect.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            inspect.kernelString?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = "Size: ${String.format("%.2f MB", inspect.sizeBytes / (1024f * 1024f))}" +
                                    (resolvedSlotSuffix?.let { " • Target slot: $it" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (inspect.supportedDevices.isNotEmpty()) {
                                Text(
                                    text = "Devices: ${inspect.supportedDevices.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "SHA-256: ${inspect.sha256.take(16)}…",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (isAbDevice) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Target A/B slot",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                FilterChip(
                                    selected = effectiveTarget == FlashTargetSlot.ACTIVE,
                                    onClick = { onSelectTargetSlot(FlashTargetSlot.ACTIVE) },
                                    label = { Text("Active ($normActive)") },
                                )
                                FilterChip(
                                    selected = effectiveTarget == FlashTargetSlot.INACTIVE,
                                    onClick = { onSelectTargetSlot(FlashTargetSlot.INACTIVE) },
                                    label = { Text("Inactive ($inactiveSlot · After OTA)") },
                                )
                            }
                            if (effectiveTarget == FlashTargetSlot.INACTIVE) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = "Use right after an OTA finishes (before rebooting). Patches slot $inactiveSlot so you reboot into the updated OS with Wonderful Kernel and root, with no PC or fastboot needed. Make sure this zip matches the OTA's Android/vendor version.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                                if (inspect.hardcodedSlotSelect.equals("active", ignoreCase = true)) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                    ) {
                                        Text(
                                            text = "Warning: this zip's anykernel.sh explicitly forces slot_select=active and may ignore the inactive slot override.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (supportsPkvmOverride) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = flashState.preservePkvmOff,
                                onCheckedChange = onSetPreservePkvmOff,
                            )
                            Text(
                                text = "Re-apply Disable pKVM (nVHE) on ${resolvedSlotSuffix ?: "boot"} after flash",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }

                    if (!inspect.deviceMatchesCurrent) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Device codename is not listed in anykernel.sh. AnyKernel3 may abort or fail to boot.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onBackupFirst(effectiveTarget) },
                        enabled = hasRoot,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (resolvedSlotSuffix != null) {
                                "Backup $resolvedSlotSuffix boot partitions first"
                            } else {
                                "Backup current boot partitions first"
                            },
                        )
                    }
                }

                if (flashState.logs.isNotEmpty() || flashState.stage == FlashStage.FLASHING || flashState.stage == FlashStage.BACKING_UP) {
                    if (flashState.stage == FlashStage.FLASHING || flashState.stage == FlashStage.BACKING_UP) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = if (flashState.stage == FlashStage.BACKING_UP) {
                                    "Dumping boot partitions..."
                                } else {
                                    "Running AnyKernel3 update-binary..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 300.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .verticalScroll(scrollState)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = flashState.logs.joinToString("\n").ifEmpty { "Preparing..." },
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (flashState.stage) {
                FlashStage.CONFIRM -> {
                    Button(
                        onClick = { inspect?.let { onConfirmFlash(it, effectiveTarget, flashState.preservePkvmOff) } },
                        enabled = hasRoot && inspect != null,
                        colors = if (inspect?.deviceMatchesCurrent == false) {
                            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                    ) {
                        Text(
                            if (resolvedSlotSuffix != null) "Flash to $resolvedSlotSuffix" else "Flash Now",
                        )
                    }
                }
                FlashStage.SUCCESS -> {
                    Button(onClick = { onReboot("") }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Reboot", fontWeight = FontWeight.SemiBold)
                    }
                }
                else -> {
                    TextButton(onClick = onDismiss, enabled = canDismiss) { Text("Close") }
                }
            }
        },
        dismissButton = {
            when (flashState.stage) {
                FlashStage.CONFIRM -> {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
                FlashStage.SUCCESS -> {
                    TextButton(onClick = onDismiss) { Text("Later") }
                }
                else -> Unit
            }
        },
    )
}
