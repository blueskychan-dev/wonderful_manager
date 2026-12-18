package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.data.AuditSeverity
import org.wonderful.kernelmanager.data.ScriptAuditReport
import org.wonderful.kernelmanager.data.ScriptAuditor
import org.wonderful.kernelmanager.data.ScriptModule
import org.wonderful.kernelmanager.data.ScriptSourceType
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.components.StatusPill
import org.wonderful.kernelmanager.ui.components.TonalCard
import java.util.UUID

data class PendingScriptReview(
    val actionTitle: String,
    val confirmLabel: String,
    val module: ScriptModule,
    val audit: ScriptAuditReport,
    val previousSha256: String? = null,
    val onConfirm: (ScriptModule) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScriptModulesScreen(
    modules: List<ScriptModule>,
    hasRoot: Boolean,
    busy: Boolean,
    onClose: () -> Unit,
    onPickLocalScript: () -> Unit,
    onFetchRemoteScript: (url: String, existingModuleId: String?) -> Unit,
    onSaveModule: (ScriptModule) -> Unit,
    onRunModule: (ScriptModule) -> Unit,
    onToggleBoot: (id: String, enabled: Boolean) -> Unit,
    onDeleteModule: (id: String) -> Unit,
    pendingReview: PendingScriptReview?,
    onDismissReview: () -> Unit,
    onRequestReview: (PendingScriptReview) -> Unit,
) {
    var showUrlDialog by remember { mutableStateOf(false) }
    var showEditorDialog by remember { mutableStateOf<ScriptModule?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    if (showUrlDialog) {
        RemoteScriptUrlDialog(
            onFetch = { url ->
                showUrlDialog = false
                onFetchRemoteScript(url, null)
            },
            onDismiss = { showUrlDialog = false },
        )
    }

    if (isCreatingNew || showEditorDialog != null) {
        val editing = showEditorDialog
        ScriptEditorDialog(
            initial = editing,
            onReviewAndSave = { draft ->
                isCreatingNew = false
                showEditorDialog = null
                val audit = ScriptAuditor.audit(draft.script)
                val ready = draft.copy(sha256 = audit.sha256)
                onRequestReview(
                    PendingScriptReview(
                        actionTitle = if (editing == null) "Review new script module" else "Review edited script module",
                        confirmLabel = "Save module",
                        module = ready,
                        audit = audit,
                        previousSha256 = editing?.sha256,
                        onConfirm = onSaveModule,
                    ),
                )
            },
            onDismiss = {
                isCreatingNew = false
                showEditorDialog = null
            },
        )
    }

    pendingReview?.let { rev ->
        ScriptReviewWarningDialog(
            review = rev,
            onDismiss = onDismissReview,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Script Modules") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "intro_warn") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Root Script Modules (Audited)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "Load optimization scripts from GitHub/raw HTTPS URLs, local .sh files, or raw text. Every script is statically scanned for suspicious commands and requires your source & risk confirmation before saving, syncing, or running as root.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            item(key = "actions") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { showUrlDialog = true },
                        enabled = !busy,
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import URL / Git")
                    }
                    OutlinedButton(
                        onClick = onPickLocalScript,
                        enabled = !busy,
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import .sh file")
                    }
                    OutlinedButton(
                        onClick = { isCreatingNew = true },
                        enabled = !busy,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New script")
                    }
                }
            }

            if (busy) {
                item(key = "busy") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Working...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (modules.isEmpty()) {
                item(key = "empty") {
                    TonalCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("No script modules installed", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Add a raw shell tweak script or import one from a GitHub/raw HTTPS link. Optional metadata headers (# @name, # @author, # @version, # @description) are parsed automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                items(modules, key = { it.id }) { mod ->
                    val audit = remember(mod.script) { ScriptAuditor.audit(mod.script) }
                    ScriptModuleCard(
                        module = mod,
                        audit = audit,
                        hasRoot = hasRoot,
                        busy = busy,
                        onRun = {
                            onRequestReview(
                                PendingScriptReview(
                                    actionTitle = "Confirm run as root",
                                    confirmLabel = "Run now",
                                    module = mod,
                                    audit = audit,
                                    onConfirm = onRunModule,
                                ),
                            )
                        },
                        onSync = {
                            if (mod.sourceType == ScriptSourceType.URL && mod.sourceLocation.isNotBlank()) {
                                onFetchRemoteScript(mod.sourceLocation, mod.id)
                            }
                        },
                        onEdit = { showEditorDialog = mod },
                        onToggleBoot = { enable ->
                            if (enable) {
                                onRequestReview(
                                    PendingScriptReview(
                                        actionTitle = "Enable module on boot?",
                                        confirmLabel = "Enable on boot",
                                        module = mod,
                                        audit = audit,
                                        onConfirm = { onToggleBoot(mod.id, true) },
                                    ),
                                )
                            } else {
                                onToggleBoot(mod.id, false)
                            }
                        },
                        onDelete = { onDeleteModule(mod.id) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptModuleCard(
    module: ScriptModule,
    audit: ScriptAuditReport,
    hasRoot: Boolean,
    busy: Boolean,
    onRun: () -> Unit,
    onSync: () -> Unit,
    onEdit: () -> Unit,
    onToggleBoot: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    TonalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = module.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "v${module.version} · by ${module.author}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Boot",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(4.dp))
                Switch(
                    checked = module.enabledOnBoot,
                    enabled = hasRoot && !busy,
                    onCheckedChange = onToggleBoot,
                )
            }
        }

        if (module.description.isNotBlank()) {
            Text(
                text = module.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StatusPill(label = module.sourceType.label, active = true)
            StatusPill(
                label = when {
                    audit.hasCritical -> "${audit.criticalCount} critical flag(s)"
                    audit.warningCount > 0 -> "${audit.warningCount} warning(s)"
                    else -> "No risk flags"
                },
                active = !audit.hasWarnings,
                icon = if (audit.hasWarnings) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
            )
            StatusPill(label = "SHA ${module.sha256.take(10)}", active = false)
        }

        if (module.sourceLocation.isNotBlank()) {
            Text(
                text = "Source: ${module.sourceLocation}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        module.lastRunOutput?.let { out ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (module.lastRunOk == true) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${module.lastRunAt ?: "Last run"}: $out",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = if (module.lastRunOk == true) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }

        HorizontalDivider()
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilledTonalButton(
                onClick = onRun,
                enabled = hasRoot && !busy,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Run")
            }
            if (module.sourceType == ScriptSourceType.URL && module.sourceLocation.isNotBlank()) {
                OutlinedButton(onClick = onSync, enabled = !busy) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync")
                }
            }
            OutlinedButton(onClick = onEdit, enabled = !busy) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit")
            }
            OutlinedButton(
                onClick = onDelete,
                enabled = !busy,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Remove")
            }
        }
    }
}

@Composable
private fun RemoteScriptUrlDialog(
    onFetch: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.CloudDownload, contentDescription = null) },
        title = { Text("Import script from URL / Git") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a raw HTTPS script URL or a GitHub/GitLab file link (blob URLs are converted to raw automatically). Nothing runs until you review the security audit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; err = null },
                    label = { Text("HTTPS URL") },
                    placeholder = { Text("https://github.com/user/repo/blob/main/tweak.sh") },
                    singleLine = true,
                    isError = err != null,
                    supportingText = err?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val norm = ScriptAuditor.normalizeRemoteUrl(url)
                    if (norm.isSuccess) {
                        onFetch(url.trim())
                    } else {
                        err = norm.exceptionOrNull()?.message ?: "Invalid HTTPS URL"
                    }
                },
            ) {
                Text("Fetch & audit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ScriptEditorDialog(
    initial: ScriptModule?,
    onReviewAndSave: (ScriptModule) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var author by remember { mutableStateOf(initial?.author ?: "User") }
    var version by remember { mutableStateOf(initial?.version ?: "1.0") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var script by remember {
        mutableStateOf(
            initial?.script ?: "#!/system/bin/sh\n# @name Custom Tweak\n# @author User\n# @version 1.0\n# @description My kernel tweak script\n\n",
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New script module" else "Edit script module") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Module name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = version,
                        onValueChange = { version = it },
                        label = { Text("Version") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f),
                    )
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = script,
                    onValueChange = { script = it },
                    label = { Text("Shell script") },
                    minLines = 7,
                    maxLines = 14,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = script.isNotBlank(),
                onClick = {
                    val parsed = ScriptAuditor.parseMetadata(script)
                    val mod = ScriptModule(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        name = name.trim().ifEmpty { parsed.name ?: "Custom script" },
                        author = author.trim().ifEmpty { parsed.author ?: "User" },
                        version = version.trim().ifEmpty { parsed.version ?: "1.0" },
                        description = desc.trim().ifEmpty { parsed.description.orEmpty() },
                        sourceType = initial?.sourceType ?: ScriptSourceType.RAW,
                        sourceLocation = initial?.sourceLocation?.ifBlank { "Manual editor" } ?: "Manual editor",
                        script = script,
                        sha256 = ScriptAuditor.sha256Hex(script),
                        enabledOnBoot = initial?.enabledOnBoot ?: false,
                        lastSyncedAt = initial?.lastSyncedAt,
                    )
                    onReviewAndSave(mod)
                },
            ) {
                Text("Audit & review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ScriptReviewWarningDialog(
    review: PendingScriptReview,
    onDismiss: () -> Unit,
) {
    val audit = review.audit
    val mod = review.module
    var acknowledged by remember(review) { mutableStateOf(false) }
    var showFullScript by remember(review) { mutableStateOf(audit.hasWarnings) }
    val requiresAck = audit.hasWarnings || mod.sourceType == ScriptSourceType.URL || review.previousSha256 != null

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = when {
                    audit.hasCritical -> Icons.Rounded.GppBad
                    audit.warningCount > 0 -> Icons.Rounded.WarningAmber
                    else -> Icons.Rounded.Security
                },
                contentDescription = null,
                tint = if (audit.hasCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(review.actionTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Always display source & root warning
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (audit.hasCritical) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (audit.hasCritical) {
                                "Suspicious or destructive commands detected!"
                            } else {
                                "Root execution warning — verify source & actions"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (audit.hasCritical) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                        Text(
                            text = "Scripts run with full UID 0 root access. Only approve scripts from sources you trust and understand.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (audit.hasCritical) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                }

                InfoKeyValueRow("Module", "${mod.name} (v${mod.version})")
                InfoKeyValueRow("Author", mod.author)
                InfoKeyValueRow("Source", mod.sourceLocation.ifBlank { mod.sourceType.label }, monospace = true)
                InfoKeyValueRow("SHA-256", audit.sha256.take(24) + "...", monospace = true)
                if (review.previousSha256 != null && review.previousSha256 != audit.sha256) {
                    InfoKeyValueRow("Previous SHA", review.previousSha256.take(24) + "...", monospace = true)
                }
                InfoKeyValueRow("Audit result", audit.summaryLabel)

                if (audit.findings.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Static security findings",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    for (f in audit.findings) {
                        val bg = when (f.severity) {
                            AuditSeverity.CRITICAL -> MaterialTheme.colorScheme.errorContainer
                            AuditSeverity.WARNING -> MaterialTheme.colorScheme.tertiaryContainer
                            AuditSeverity.INFO -> MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                        val fg = when (f.severity) {
                            AuditSeverity.CRITICAL -> MaterialTheme.colorScheme.onErrorContainer
                            AuditSeverity.WARNING -> MaterialTheme.colorScheme.onTertiaryContainer
                            AuditSeverity.INFO -> MaterialTheme.colorScheme.onSurface
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = bg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "[${f.severity.label}] Line ${f.lineNumber}: ${f.category}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fg,
                                )
                                Text(
                                    text = f.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fg,
                                )
                                Text(
                                    text = f.snippet,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = fg.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }

                TextButton(onClick = { showFullScript = !showFullScript }) {
                    Text(if (showFullScript) "Hide full script (${audit.lineCount} lines)" else "Inspect full script (${audit.lineCount} lines)")
                }
                if (showFullScript) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val numbered = remember(mod.script) {
                            mod.script.lines().mapIndexed { i, l -> "${(i + 1).toString().padStart(3)} | $l" }.joinToString("\n")
                        }
                        Text(
                            text = numbered,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }

                if (requiresAck) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = acknowledged,
                            onCheckedChange = { acknowledged = it },
                        )
                        Text(
                            text = if (audit.hasCritical) {
                                "I inspected the flagged critical lines, trust this source, and accept full responsibility"
                            } else {
                                "I checked the source and understand what this script does"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !requiresAck || acknowledged,
                colors = if (audit.hasCritical) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
                onClick = {
                    val m = review.module.copy(sha256 = review.audit.sha256)
                    onDismiss()
                    review.onConfirm(m)
                },
            ) {
                Text(review.confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
