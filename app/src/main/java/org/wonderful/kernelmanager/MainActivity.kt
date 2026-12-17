package org.wonderful.kernelmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.wonderful.kernelmanager.data.ProfileImportPreview
import org.wonderful.kernelmanager.ui.FlashStage
import org.wonderful.kernelmanager.ui.MainViewModel
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.screens.AboutDialog
import org.wonderful.kernelmanager.ui.screens.ComputeScreen
import org.wonderful.kernelmanager.ui.screens.KernelFlasherDialog
import org.wonderful.kernelmanager.ui.screens.OverviewScreen
import org.wonderful.kernelmanager.ui.screens.PowerScreen
import org.wonderful.kernelmanager.ui.screens.SystemScreen
import org.wonderful.kernelmanager.ui.screens.VoltageScreen
import org.wonderful.kernelmanager.ui.theme.WonderfulTheme

private data class NavTab(
    val label: String,
    val icon: ImageVector,
)

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WonderfulTheme {
                WonderfulApp(vm = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WonderfulApp(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAbout by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) vm.exportProfileToUri(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) vm.inspectProfileImportUri(uri)
    }

    val flashZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) vm.inspectKernelZipUri(uri)
    }

    val launchExport = {
        val codename = state.profile?.deviceCodename ?: "device"
        exportLauncher.launch("wonderful-profile-$codename.json")
    }
    val launchImport = {
        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }
    val launchFlashPicker = {
        flashZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.startPolling()
                Lifecycle.Event.ON_STOP -> vm.stopPolling()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.stopPolling()
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }

    if (state.flashState.stage != FlashStage.IDLE) {
        KernelFlasherDialog(
            flashState = state.flashState,
            activeSlot = state.profile?.deviceInfo?.activeSlot,
            hasRoot = state.hasRoot,
            onConfirmFlash = vm::startKernelFlash,
            onBackupFirst = vm::backupBootPartitions,
            onReboot = vm::rebootDevice,
            onDismiss = vm::dismissFlashDialog,
        )
    }

    state.importPreview?.let { preview ->
        ProfileImportDialog(
            preview = preview,
            hasRoot = state.hasRoot,
            onSaveAndApply = { vm.confirmImportProfile(applyNow = true) },
            onSaveOnly = { vm.confirmImportProfile(applyNow = false) },
            onDismiss = vm::dismissImportPreview,
        )
    }

    val tabs = remember {
        listOf(
            NavTab("Overview", Icons.Rounded.Dashboard),
            NavTab("Compute", Icons.Rounded.Memory),
            NavTab("Voltage", Icons.Rounded.Bolt),
            NavTab("Power", Icons.Rounded.BatteryChargingFull),
            NavTab("System", Icons.Rounded.Tune),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (selectedTab == 0) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_wonderful_logo),
                                contentDescription = "Wonderful Manager",
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        }
                        Text(
                            text = if (selectedTab == 0) "Wonderful Manager" else tabs[selectedTab].label,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showAbout = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "About & Credits")
                    }
                    IconButton(onClick = { vm.refreshHardware() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (state.loading && state.profile == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                when (selectedTab) {
                    0 -> OverviewScreen(
                        state = state,
                        onApplyProfile = vm::applyProfile,
                        onToggleGraphs = vm::setShowOverviewGraphs,
                        onRequestExportProfile = launchExport,
                        onRequestImportProfile = launchImport,
                        onRequestFlashKernel = launchFlashPicker,
                    )
                    1 -> ComputeScreen(
                        state = state,
                        onApplySysfs = { p, v, l -> vm.applySysfs(p, v, l) },
                    )
                    2 -> VoltageScreen(
                        state = state,
                        onApplyMargin = vm::applyVoltageMargin,
                        onResetAll = vm::resetAllVoltages,
                        onInspectFvTable = vm::inspectFvTable,
                        onDismissFvTable = vm::dismissFvTable,
                    )
                    3 -> PowerScreen(
                        state = state,
                        onApplySysfs = { p, v, l, persist -> vm.applySysfs(p, v, l, persist) },
                    )
                    4 -> SystemScreen(
                        state = state,
                        onApplySysfs = { p, v, l -> vm.applySysfs(p, v, l) },
                        onSwitchZramAlgo = vm::switchZramAlgo,
                        onResizeZram = vm::resizeZram,
                        onDropCaches = vm::dropCaches,
                        onSetSelinuxEnforcing = vm::setSelinuxEnforcing,
                        onRequestFlashKernel = launchFlashPicker,
                        onBackupBootPartitions = vm::backupBootPartitions,
                        onReboot = vm::rebootDevice,
                        onRequestExportProfile = launchExport,
                        onRequestImportProfile = launchImport,
                        onSetApplyOnBoot = vm::setApplyOnBoot,
                        onSetApplyVoltageOnBoot = vm::setApplyVoltageOnBoot,
                        onSetBootDelay = vm::setBootDelay,
                        onClearSaved = vm::clearSavedSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileImportDialog(
    preview: ProfileImportPreview,
    hasRoot: Boolean,
    onSaveAndApply: () -> Unit,
    onSaveOnly: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Import Profile",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoKeyValueRow("Source device", "${preview.sourceDeviceModel} (${preview.sourceCodename})")
                InfoKeyValueRow("SoC family", preview.sourceSocFamily)
                InfoKeyValueRow("Active preset", preview.activeProfile)
                InfoKeyValueRow("Sysfs tweaks", "${preview.sysfsTweaks.size}")
                InfoKeyValueRow("Voltage domains", "${preview.voltageMargins.size}")
                preview.zramAlgo?.let { InfoKeyValueRow("ZRAM algo", it) }
                if (preview.zramSizeMb >= 0) {
                    val sz = if (preview.zramSizeMb == 0) "Off" else "${preview.zramSizeMb / 1024} GB"
                    InfoKeyValueRow("ZRAM size", sz)
                }
                if (preview.exportedAt.isNotBlank()) {
                    InfoKeyValueRow("Exported", preview.exportedAt, monospace = true)
                }

                if (preview.deviceMismatch) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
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
                                text = "This profile was exported from a different device (${preview.sourceCodename}). Applying foreign voltage margins or clocks may cause instability.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (hasRoot) {
                Button(onClick = onSaveAndApply) { Text("Save & Apply") }
            } else {
                Button(onClick = onSaveOnly) { Text("Save Only") }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasRoot) {
                    TextButton(onClick = onSaveOnly) { Text("Save Only") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
