package org.wonderful.kernelmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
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
import org.wonderful.kernelmanager.data.ScriptAuditor
import org.wonderful.kernelmanager.data.FlashTargetSlot
import org.wonderful.kernelmanager.hardware.SocFamily
import org.wonderful.kernelmanager.ui.FlashStage
import org.wonderful.kernelmanager.ui.MainViewModel
import org.wonderful.kernelmanager.ui.components.InfoKeyValueRow
import org.wonderful.kernelmanager.ui.screens.AboutDialog
import org.wonderful.kernelmanager.ui.screens.AppProfilesScreen
import org.wonderful.kernelmanager.ui.screens.DeviceScreen
import org.wonderful.kernelmanager.ui.screens.KernelFlasherDialog
import org.wonderful.kernelmanager.ui.screens.LogViewerScreen
import org.wonderful.kernelmanager.ui.screens.MonitorScreen
import org.wonderful.kernelmanager.ui.screens.OverviewScreen
import org.wonderful.kernelmanager.ui.screens.PowerScreen
import org.wonderful.kernelmanager.ui.screens.ScriptModulesScreen
import org.wonderful.kernelmanager.ui.screens.SystemScreen
import org.wonderful.kernelmanager.ui.screens.ThemeDialog
import org.wonderful.kernelmanager.ui.screens.TuneScreen
import org.wonderful.kernelmanager.ui.theme.WonderfulTheme

private data class NavTab(
    val label: String,
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            WonderfulTheme(config = state.themeConfig) {
                WonderfulApp(vm = vm, state = state)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WonderfulApp(vm: MainViewModel, state: org.wonderful.kernelmanager.ui.MainUiState) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAbout by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showProfileUrlDialog by remember { mutableStateOf(false) }
    var pendingFlashSlot by remember { mutableStateOf(FlashTargetSlot.ACTIVE) }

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

    val localScriptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) vm.importLocalScriptUri(uri)
    }

    val flashZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) vm.inspectKernelZipUri(uri, pendingFlashSlot)
    }

    val launchExport = {
        val codename = state.profile?.deviceCodename ?: "device"
        exportLauncher.launch("wonderful-profile-$codename.json")
    }
    val launchImport = {
        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }
    val launchLocalScript = {
        localScriptLauncher.launch(arrayOf("text/plain", "application/x-sh", "*/*"))
    }
    val launchFlashPicker: (FlashTargetSlot) -> Unit = { targetSlot ->
        pendingFlashSlot = targetSlot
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

    if (showThemeDialog) {
        ThemeDialog(
            config = state.themeConfig,
            onSetMode = vm::setThemeMode,
            onSetColorSource = vm::setThemeColorSource,
            onSetSeedColor = vm::setThemeSeedColor,
            onReset = vm::resetTheme,
            onDismiss = { showThemeDialog = false },
        )
    }

    if (state.flashState.stage != FlashStage.IDLE) {
        val hwProfile = state.profile
        val supportsPkvm = hwProfile != null &&
            (hwProfile.socFamily == SocFamily.TENSOR_G4 || hwProfile.socFamily == SocFamily.TENSOR_LEGACY) &&
            hwProfile.features.build.isWonderfulKernel &&
            hwProfile.features.virtualization.hasKvmDevice &&
            !hwProfile.features.virtualization.pkvmDisabledByCmdline
        KernelFlasherDialog(
            flashState = state.flashState,
            activeSlot = state.profile?.deviceInfo?.activeSlot,
            hasRoot = state.hasRoot,
            supportsPkvmOverride = supportsPkvm,
            onSelectTargetSlot = vm::selectFlashTargetSlot,
            onSetPreservePkvmOff = vm::setFlashPreservePkvmOff,
            onConfirmFlash = vm::startKernelFlash,
            onBackupFirst = vm::backupBootPartitions,
            onReboot = vm::rebootDevice,
            onDismiss = vm::dismissFlashDialog,
        )
    }

    if (showProfileUrlDialog) {
        ProfileUrlImportDialog(
            onFetch = { url ->
                showProfileUrlDialog = false
                vm.inspectProfileImportUrl(url)
            },
            onDismiss = { showProfileUrlDialog = false },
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

    if (state.scriptModulesOpen) {
        BackHandler(onBack = vm::closeScriptModules)
        ScriptModulesScreen(
            modules = state.scriptModules,
            hasRoot = state.hasRoot,
            busy = state.busy,
            onClose = vm::closeScriptModules,
            onPickLocalScript = launchLocalScript,
            onFetchRemoteScript = vm::fetchRemoteScript,
            onSaveModule = vm::saveScriptModule,
            onRunModule = vm::runScriptModule,
            onToggleBoot = vm::toggleScriptModuleBoot,
            onDeleteModule = vm::deleteScriptModule,
            pendingReview = state.pendingScriptReview,
            onDismissReview = vm::dismissScriptReview,
            onRequestReview = vm::requestScriptReview,
        )
        return
    }

    if (state.appProfilesOpen) {
        BackHandler(onBack = vm::closeAppProfiles)
        AppProfilesScreen(
            watcherEnabled = state.appWatcherEnabled,
            defaultProfile = state.appDefaultProfile,
            rules = state.appProfileRules,
            installedApps = state.installedApps,
            appsLoading = state.appsLoading,
            hasRoot = state.hasRoot,
            onClose = vm::closeAppProfiles,
            onToggleWatcher = vm::toggleAppWatcher,
            onSetDefaultProfile = vm::setAppDefaultProfile,
            onRequestLoadApps = vm::loadInstalledApps,
            onSaveRule = vm::saveAppProfileRule,
            onDeleteRule = vm::deleteAppProfileRule,
        )
        return
    }

    if (state.logViewerOpen) {
        BackHandler(onBack = vm::closeLogViewer)
        LogViewerScreen(
            onClose = vm::closeLogViewer,
            onCopied = vm::showToast,
        )
        return
    }

    if (state.monitorOpen) {
        BackHandler(onBack = vm::closeMonitor)
        MonitorScreen(
            state = state,
            onClose = vm::closeMonitor,
            onTogglePaused = vm::toggleMonitorPaused,
            onRefreshNow = vm::refreshMonitorNow,
            onCleanMemory = vm::cleanMemory,
            onStopProcess = vm::stopProcess,
        )
        return
    }

    val tabs = remember {
        listOf(
            NavTab("Overview", "Wonderful Kernel Manager", Icons.Outlined.Dashboard, Icons.Filled.Dashboard),
            NavTab("Device", "Device Info", Icons.Outlined.PhoneAndroid, Icons.Filled.PhoneAndroid),
            NavTab("Tune", "Tune", Icons.Outlined.Tune, Icons.Filled.Tune),
            NavTab("Power", "Power & Health", Icons.Outlined.BatteryChargingFull, Icons.Filled.BatteryChargingFull),
            NavTab("System", "System & Flasher", Icons.Outlined.Settings, Icons.Filled.Settings),
        )
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var overflowOpen by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (selectedTab == 0) {
                            Image(
                                painter = painterResource(R.drawable.ic_wonderful_logo),
                                contentDescription = "Wonderful Kernel Manager",
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(MaterialTheme.shapes.small),
                            )
                        }
                        Text(
                            text = tabs[selectedTab].title,
                            style = if (selectedTab == 0) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = vm::openMonitor) {
                        Icon(Icons.Rounded.MonitorHeart, contentDescription = "Monitor & RAM Cleaner")
                    }
                    IconButton(onClick = { vm.refreshHardware() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                    }
                    Box {
                        IconButton(onClick = { overflowOpen = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = overflowOpen,
                            onDismissRequest = { overflowOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Script modules") },
                                leadingIcon = { Icon(Icons.Rounded.Extension, contentDescription = null) },
                                onClick = { overflowOpen = false; vm.openScriptModules() },
                            )
                            DropdownMenuItem(
                                text = { Text("Per-app profiles") },
                                leadingIcon = { Icon(Icons.Rounded.Apps, contentDescription = null) },
                                onClick = { overflowOpen = false; vm.openAppProfiles() },
                            )
                            DropdownMenuItem(
                                text = { Text("Kernel logs") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Article, contentDescription = null) },
                                onClick = { overflowOpen = false; vm.openLogViewer() },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Theme & colors") },
                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                onClick = { overflowOpen = false; showThemeDialog = true },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Import profile (file)") },
                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                onClick = { overflowOpen = false; launchImport() },
                            )
                            DropdownMenuItem(
                                text = { Text("Import profile (URL)") },
                                leadingIcon = { Icon(Icons.Rounded.CloudDownload, contentDescription = null) },
                                onClick = { overflowOpen = false; showProfileUrlDialog = true },
                            )
                            DropdownMenuItem(
                                text = { Text("Export profile") },
                                leadingIcon = { Icon(Icons.Rounded.Upload, contentDescription = null) },
                                onClick = { overflowOpen = false; launchExport() },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("About") },
                                leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                                onClick = { overflowOpen = false; showAbout = true },
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = {
                            Icon(
                                if (selectedTab == idx) tab.selectedIcon else tab.icon,
                                contentDescription = null,
                            )
                        },
                        label = { Text(text = tab.label, maxLines = 1) },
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
                // M3 fade-through between top-level destinations.
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (fadeIn(tween(210, delayMillis = 90)) +
                            scaleIn(tween(210, delayMillis = 90), initialScale = 0.92f))
                            .togetherWith(fadeOut(tween(90)))
                    },
                    label = "tab",
                ) { tab ->
                when (tab) {
                    0 -> OverviewScreen(
                        state = state,
                        onApplyProfile = vm::applyProfile,
                        onToggleGraphs = vm::setShowOverviewGraphs,
                        onOpenDeviceInfo = { selectedTab = 1 },
                        onOpenMonitor = vm::openMonitor,
                        onOpenTune = { selectedTab = 2 },
                        onOpenPower = { selectedTab = 3 },
                        onRequestFlashKernel = { launchFlashPicker(FlashTargetSlot.ACTIVE) },
                        onFlashDownloadedZip = { uri -> vm.inspectKernelZipUri(uri, FlashTargetSlot.ACTIVE) },
                    )
                    1 -> DeviceScreen(
                        state = state,
                        onCopiedReport = vm::showToast,
                        onRevealIdentifiers = vm::revealIdentifiers,
                        onHideIdentifiers = vm::hideIdentifiers,
                    )
                    2 -> TuneScreen(
                        state = state,
                        onApplySysfs = { p, v, l -> vm.applySysfs(p, v, l) },
                        onApplyProfile = vm::applyProfile,
                        onSetThermalMode = vm::setThermalMode,
                        onApplyAndroidSetting = vm::applyAndroidSetting,
                        onApplyMargin = vm::applyVoltageMargin,
                        onApplyVoltagePreset = vm::applyVoltagePreset,
                        onResetAllVoltages = vm::resetAllVoltages,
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
                        onCleanMemory = vm::cleanMemory,
                        onRunFstrim = vm::runFstrim,
                        onSetSelinuxEnforcing = vm::setSelinuxEnforcing,
                        onSetIdroidMode = vm::setIdroidMode,
                        onSetPixelPkvmDisabled = vm::setPixelPkvmDisabled,
                        onRequestFlashKernel = launchFlashPicker,
                        onBackupBootPartitions = vm::backupBootPartitions,
                        onReboot = vm::rebootDevice,
                        onRequestExportProfile = launchExport,
                        onRequestImportProfile = launchImport,
                        onRequestImportProfileUrl = { showProfileUrlDialog = true },
                        onOpenScriptModules = vm::openScriptModules,
                        onOpenAppProfiles = vm::openAppProfiles,
                        onOpenLogViewer = vm::openLogViewer,
                        onSetApplyOnBoot = vm::setApplyOnBoot,
                        onSetApplyVoltageOnBoot = vm::setApplyVoltageOnBoot,
                        onSetBootDelay = vm::setBootDelay,
                        onClearSaved = vm::clearSavedSettings,
                        onSetThemeMode = vm::setThemeMode,
                        onOpenThemePicker = { showThemeDialog = true },
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun ProfileUrlImportDialog(
    onFetch: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.CloudDownload, contentDescription = null) },
        title = { Text("Import shared profile from URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste an HTTPS raw JSON URL or GitHub file link. All sysfs paths are validated and shown with source & risk warnings before applying.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; err = null },
                    label = { Text("HTTPS profile URL") },
                    placeholder = { Text("https://github.com/user/repo/blob/main/profile.json") },
                    singleLine = true,
                    isError = err != null,
                    supportingText = err?.let { m -> { Text(m) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val norm = ScriptAuditor.normalizeRemoteUrl(url)
                    if (norm.isSuccess) onFetch(url.trim()) else err = norm.exceptionOrNull()?.message ?: "Invalid HTTPS URL"
                },
            ) {
                Text("Fetch & inspect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ProfileImportDialog(
    preview: ProfileImportPreview,
    hasRoot: Boolean,
    onSaveAndApply: () -> Unit,
    onSaveOnly: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showPaths by remember(preview) { mutableStateOf(false) }
    var acknowledged by remember(preview) { mutableStateOf(false) }
    val requiresAck = preview.deviceMismatch || preview.warnings.isNotEmpty() || preview.sourceOrigin.startsWith("Remote URL")

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (preview.deviceMismatch || preview.warnings.isNotEmpty()) Icons.Rounded.WarningAmber else Icons.Rounded.Download,
                contentDescription = null,
                tint = if (preview.deviceMismatch) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Review Shared Profile",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Verify the source and every tweak below before applying root kernel parameters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                InfoKeyValueRow("Source", preview.sourceOrigin, monospace = true)
                preview.author?.let { InfoKeyValueRow("Author", it) }
                preview.notes?.let { InfoKeyValueRow("Notes", it) }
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
                                text = "This profile was exported from a different device (${preview.sourceCodename}). Applying foreign voltage margins or clocks may cause instability.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                for (w in preview.warnings) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Warning: $w",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }

                if (preview.sysfsTweaks.isNotEmpty()) {
                    TextButton(onClick = { showPaths = !showPaths }) {
                        Text(if (showPaths) "Hide sysfs writes" else "Inspect ${preview.sysfsTweaks.size} sysfs writes")
                    }
                    if (showPaths) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val summary = preview.sysfsTweaks.entries.joinToString("\n") { (k, v) -> "$k = $v" }
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                }

                if (requiresAck) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(checked = acknowledged, onCheckedChange = { acknowledged = it })
                        Text(
                            text = "I verified the profile source and understand what tweaks will be applied",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (hasRoot) {
                Button(enabled = !requiresAck || acknowledged, onClick = onSaveAndApply) { Text("Save & Apply") }
            } else {
                Button(enabled = !requiresAck || acknowledged, onClick = onSaveOnly) { Text("Save Only") }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasRoot) {
                    TextButton(enabled = !requiresAck || acknowledged, onClick = onSaveOnly) { Text("Save Only") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
