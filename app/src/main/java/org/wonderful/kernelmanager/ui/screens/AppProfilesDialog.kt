package org.wonderful.kernelmanager.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.data.AppProfileRule
import org.wonderful.kernelmanager.data.InstalledAppEntry
import org.wonderful.kernelmanager.data.TuningProfile
import org.wonderful.kernelmanager.ui.components.StatusPill
import org.wonderful.kernelmanager.ui.components.SwitchSettingRow
import org.wonderful.kernelmanager.ui.components.TonalCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppProfilesScreen(
    watcherEnabled: Boolean,
    defaultProfile: TuningProfile,
    rules: List<AppProfileRule>,
    installedApps: List<InstalledAppEntry>,
    appsLoading: Boolean,
    hasRoot: Boolean,
    onClose: () -> Unit,
    onToggleWatcher: (Boolean) -> Unit,
    onSetDefaultProfile: (TuningProfile) -> Unit,
    onRequestLoadApps: () -> Unit,
    onSaveRule: (AppProfileRule) -> Unit,
    onDeleteRule: (packageName: String) -> Unit,
) {
    var showAppPicker by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<AppProfileRule?>(null) }

    if (showAppPicker) {
        AppPickerDialog(
            apps = installedApps,
            loading = appsLoading,
            existingPackages = rules.map { it.packageName }.toSet(),
            onPicked = { app ->
                showAppPicker = false
                editingRule = AppProfileRule(
                    packageName = app.packageName,
                    appLabel = app.label,
                    profile = TuningProfile.GAMING,
                    enableVmMode = app.packageName.contains("idroid", ignoreCase = true) ||
                        app.packageName.contains("qemu", ignoreCase = true) ||
                        app.packageName.contains("vectras", ignoreCase = true),
                    enableBypassCharging = false,
                )
            },
            onDismiss = { showAppPicker = false },
        )
    }

    editingRule?.let { draft ->
        EditAppRuleDialog(
            initial = draft,
            onSave = { rule ->
                editingRule = null
                onSaveRule(rule)
            },
            onDismiss = { editingRule = null },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Per-App Profiles") },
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
            item(key = "watcher_cfg") {
                TonalCard {
                    SwitchSettingRow(
                        title = "Enable per-app profile watcher",
                        subtitle = "Switches tuning automatically when configured apps enter the foreground; pauses while screen is off",
                        checked = watcherEnabled,
                        enabled = hasRoot,
                        onCheckedChange = onToggleWatcher,
                    )
                    HorizontalDivider()
                    Text(
                        text = "Default profile (when leaving configured apps)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (p in TuningProfile.entries) {
                            FilterChip(
                                selected = defaultProfile == p,
                                onClick = { onSetDefaultProfile(p) },
                                label = { Text(p.title) },
                            )
                        }
                    }
                }
            }

            item(key = "add_btn") {
                FilledTonalButton(
                    onClick = {
                        onRequestLoadApps()
                        showAppPicker = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add app rule")
                }
            }

            if (rules.isEmpty()) {
                item(key = "empty") {
                    TonalCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "No app rules yet. Add iDroid, games, or emulators to automatically switch CPU/GPU profiles, VM mode, or bypass charging.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(rules, key = { it.packageName }) { rule ->
                    TonalCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingRule = rule },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.appLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = rule.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onDeleteRule(rule.packageName) }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Remove rule",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StatusPill(label = rule.profile.title, active = true)
                            if (rule.enableVmMode) StatusPill(label = "VM / iDroid mode", active = true)
                            if (rule.enableBypassCharging) StatusPill(label = "Bypass charging", active = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppPickerDialog(
    apps: List<InstalledAppEntry>,
    loading: Boolean,
    existingPackages: Set<String>,
    onPicked: (InstalledAppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query, existingPackages) {
        val q = query.trim().lowercase()
        apps.filter { app ->
            app.packageName !in existingPackages && (
                q.isEmpty() ||
                    app.label.lowercase().contains(q) ||
                    app.packageName.lowercase().contains(q)
                )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose an app") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    label = { Text("Search apps or package name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (loading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPicked(app) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                            ) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            HorizontalDivider()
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditAppRuleDialog(
    initial: AppProfileRule,
    onSave: (AppProfileRule) -> Unit,
    onDismiss: () -> Unit,
) {
    var profile by remember { mutableStateOf(initial.profile) }
    var vmMode by remember { mutableStateOf(initial.enableVmMode) }
    var bypass by remember { mutableStateOf(initial.enableBypassCharging) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(initial.appLabel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = initial.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Tuning profile", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (p in TuningProfile.entries) {
                        FilterChip(
                            selected = profile == p,
                            onClick = { profile = p },
                            label = { Text(p.title) },
                        )
                    }
                }
                HorizontalDivider()
                SwitchSettingRow(
                    title = "Enable VM & emulation mode",
                    subtitle = "Disables phantom process killer & raises GPU floor while app is active",
                    checked = vmMode,
                    onCheckedChange = { vmMode = it },
                )
                SwitchSettingRow(
                    title = "Enable bypass charging",
                    subtitle = "Pauses battery charging while plugged in to keep temperatures down",
                    checked = bypass,
                    onCheckedChange = { bypass = it },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            profile = profile,
                            enableVmMode = vmMode,
                            enableBypassCharging = bypass,
                        ),
                    )
                },
            ) {
                Text("Save rule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
