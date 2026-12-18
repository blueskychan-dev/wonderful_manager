package org.wonderful.kernelmanager.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.wonderful.kernelmanager.data.AndroidDisplaySettings
import org.wonderful.kernelmanager.data.AppProfileRule
import org.wonderful.kernelmanager.data.AppProfileStore
import org.wonderful.kernelmanager.data.FlashTargetSlot
import org.wonderful.kernelmanager.data.FvTableInfo
import org.wonderful.kernelmanager.data.InstalledAppEntry
import org.wonderful.kernelmanager.data.KernelFlasher
import org.wonderful.kernelmanager.data.KernelRepository
import org.wonderful.kernelmanager.data.KernelZipInspect
import org.wonderful.kernelmanager.data.LiveSnapshot
import org.wonderful.kernelmanager.data.MemoryCleanMode
import org.wonderful.kernelmanager.data.ProcessEntry
import org.wonderful.kernelmanager.data.ProcessMonitor
import org.wonderful.kernelmanager.data.ProcessMonitorSnapshot
import org.wonderful.kernelmanager.data.ProfileImportPreview
import org.wonderful.kernelmanager.data.ProfileTransfer
import org.wonderful.kernelmanager.data.ScriptAuditor
import org.wonderful.kernelmanager.data.ScriptModule
import org.wonderful.kernelmanager.data.ScriptModuleStore
import org.wonderful.kernelmanager.data.ScriptSourceType
import org.wonderful.kernelmanager.data.SettingsStore
import org.wonderful.kernelmanager.data.ThermalMode
import org.wonderful.kernelmanager.data.TuningProfile
import org.wonderful.kernelmanager.hardware.DeviceIdentifierReader
import org.wonderful.kernelmanager.hardware.DeviceIdentifiers
import org.wonderful.kernelmanager.hardware.HardwareDetector
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.root.RootShell
import org.wonderful.kernelmanager.service.AppProfileService
import org.wonderful.kernelmanager.ui.screens.PendingScriptReview
import org.wonderful.kernelmanager.ui.theme.ThemeColorSource
import org.wonderful.kernelmanager.ui.theme.ThemeConfig
import org.wonderful.kernelmanager.ui.theme.ThemeMode
import org.wonderful.kernelmanager.ui.theme.ThemePresets
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

data class BootSettingsState(
    val applyOnBoot: Boolean = false,
    val applyVoltageOnBoot: Boolean = false,
    val bootDelaySec: Int = 15,
    val uvGuardTripped: Boolean = false,
    val savedTweaksCount: Int = 0,
    val savedUvCount: Int = 0,
    val activeProfile: String = "Balanced",
)

data class GraphHistory(
    val cpuPct: List<Float> = emptyList(),
    val gpuPct: List<Float> = emptyList(),
    val ramPct: List<Float> = emptyList(),
    val ioMbSec: List<Float> = emptyList(),
)

enum class FlashStage {
    IDLE,
    CONFIRM,
    BACKING_UP,
    FLASHING,
    SUCCESS,
    FAILED,
}

data class FlashSessionState(
    val stage: FlashStage = FlashStage.IDLE,
    val inspect: KernelZipInspect? = null,
    val targetSlot: FlashTargetSlot = FlashTargetSlot.ACTIVE,
    val preservePkvmOff: Boolean = false,
    val logs: List<String> = emptyList(),
)

data class MainUiState(
    val loading: Boolean = true,
    val hasRoot: Boolean = false,
    val profile: HardwareProfile? = null,
    val snapshot: LiveSnapshot? = null,
    val graphHistory: GraphHistory = GraphHistory(),
    val showOverviewGraphs: Boolean = true,
    val themeConfig: ThemeConfig = ThemeConfig(),
    val idroidModeEnabled: Boolean = false,
    val pkvmOverrideDisabled: Boolean = false,
    val thermalMode: ThermalMode = ThermalMode.STOCK,
    val bootSettings: BootSettingsState = BootSettingsState(),
    val inspectedFvTable: FvTableInfo? = null,
    val importPreview: ProfileImportPreview? = null,
    val flashState: FlashSessionState = FlashSessionState(),
    val busy: Boolean = false,
    val message: String? = null,
    /** Revealed on demand only; never persisted. */
    val identifiers: DeviceIdentifiers? = null,
    val identifiersLoading: Boolean = false,
    /** Android system/global display settings (refresh rate & animation scales). */
    val androidDisplay: AndroidDisplaySettings = AndroidDisplaySettings(),
    /** Live process & memory monitor (only polled when Monitor screen is open). */
    val monitorOpen: Boolean = false,
    val monitorPaused: Boolean = false,
    val monitorSnapshot: ProcessMonitorSnapshot = ProcessMonitorSnapshot(),
    val monitorLoading: Boolean = false,
    val lastCleanedSummary: String? = null,
    /** Audited Script Modules screen & state. */
    val scriptModulesOpen: Boolean = false,
    val scriptModules: List<ScriptModule> = emptyList(),
    val pendingScriptReview: PendingScriptReview? = null,
    /** Per-App Profiles screen & state. */
    val appProfilesOpen: Boolean = false,
    val appWatcherEnabled: Boolean = false,
    val appDefaultProfile: TuningProfile = TuningProfile.BALANCED,
    val appProfileRules: List<AppProfileRule> = emptyList(),
    val installedApps: List<InstalledAppEntry> = emptyList(),
    val appsLoading: Boolean = false,
    /** Kernel & system logs viewer modal. */
    val logViewerOpen: Boolean = false,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val appContext = app.applicationContext
    private val store = SettingsStore(appContext)
    private val scriptStore = ScriptModuleStore(appContext)
    private val appProfileStore = AppProfileStore(appContext)
    private val repo = KernelRepository(appContext, store)
    private val processMonitor = ProcessMonitor(appContext)

    private val _state = MutableStateFlow(
        MainUiState(
            showOverviewGraphs = store.showOverviewGraphs,
            themeConfig = ThemeConfig(
                mode = ThemeMode.fromKey(store.themeMode),
                colorSource = ThemeColorSource.fromKey(store.themeColorSource),
                seedColorArgb = store.themeSeedColor,
            ),
            idroidModeEnabled = store.idroidModeEnabled,
            scriptModules = scriptStore.listModules(),
            appWatcherEnabled = appProfileStore.watcherEnabled,
            appDefaultProfile = appProfileStore.defaultProfile,
            appProfileRules = appProfileStore.listRules(),
        )
    )
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var monitorJob: Job? = null
    // Monotonic mutation guard: any in-flight poll that started before a user
    // write is discarded so sliders/switches never snap back to stale values.
    private val mutationGen = AtomicLong(0L)

    init {
        refreshHardware()
    }

    fun refreshHardware() {
        viewModelScope.launch {
            val gen = mutationGen.incrementAndGet()
            _state.update { it.copy(loading = true) }
            val rooted = RootShell.probeRoot()
            val hw = HardwareDetector.detect(appContext)
            val snap = runCatching { repo.poll(hw) }.getOrNull()
            val androidDisp = runCatching { repo.readAndroidDisplaySettings() }.getOrDefault(AndroidDisplaySettings())
            val thermMode = runCatching { repo.readThermalMode(hw) }.getOrDefault(ThermalMode.STOCK)
            val virt = hw.features.virtualization
            val slot = hw.deviceInfo.activeSlot
            val kRel = hw.features.kernelRelease
            val resolvedPkvmDisabled = when {
                virt.pkvmDisabledByCmdline -> true
                virt.pkvmBootMarker != null -> {
                    store.setPkvmBootPatchDisabled(slot, kRel, virt.pkvmBootMarker)
                    virt.pkvmBootMarker
                }
                virt.pkvmOverriddenByBoot -> {
                    store.setPkvmBootPatchDisabled(slot, kRel, true)
                    true
                }
                virt.dmesgKvmInit == "protected" -> {
                    store.setPkvmBootPatchDisabled(slot, kRel, false)
                    false
                }
                else -> store.getPkvmBootPatchDisabled(slot, kRel)
            }
            if (mutationGen.get() == gen) {
                _state.update { prev ->
                    prev.copy(
                        loading = false,
                        hasRoot = rooted,
                        profile = hw,
                        pkvmOverrideDisabled = resolvedPkvmDisabled,
                        snapshot = snap,
                        androidDisplay = androidDisp,
                        thermalMode = thermMode,
                        graphHistory = snap?.let { appendHistory(prev.graphHistory, it) } ?: prev.graphHistory,
                        bootSettings = readBootSettings(),
                    )
                }
            } else {
                _state.update { it.copy(loading = false, hasRoot = rooted, profile = hw, pkvmOverrideDisabled = resolvedPkvmDisabled, androidDisplay = androidDisp, thermalMode = thermMode) }
            }
        }
    }

    fun revealIdentifiers() {
        if (_state.value.identifiers != null || _state.value.identifiersLoading) return
        _state.update { it.copy(identifiersLoading = true) }
        viewModelScope.launch {
            val ids = runCatching { DeviceIdentifierReader.read(appContext) }.getOrNull()
            _state.update { it.copy(identifiers = ids, identifiersLoading = false) }
        }
    }

    fun hideIdentifiers() {
        _state.update { it.copy(identifiers = null) }
    }

    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(1500L)
                val hw = _state.value.profile ?: continue
                if (_state.value.busy) continue
                val startGen = mutationGen.get()
                val snap = runCatching { repo.poll(hw) }.getOrNull() ?: continue
                if (mutationGen.get() != startGen) continue
                _state.update { prev ->
                    prev.copy(
                        snapshot = snap,
                        graphHistory = appendHistory(prev.graphHistory, snap),
                    )
                }
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
        monitorJob?.cancel()
        monitorJob = null
    }

    fun openMonitor() {
        _state.update { it.copy(monitorOpen = true, monitorPaused = false, monitorLoading = true) }
        startMonitorPolling()
    }

    fun closeMonitor() {
        monitorJob?.cancel()
        monitorJob = null
        _state.update { it.copy(monitorOpen = false, monitorLoading = false) }
    }

    fun toggleMonitorPaused() {
        val nextPaused = !_state.value.monitorPaused
        _state.update { it.copy(monitorPaused = nextPaused) }
        if (nextPaused) {
            monitorJob?.cancel()
            monitorJob = null
        } else if (_state.value.monitorOpen) {
            startMonitorPolling()
        }
    }

    fun refreshMonitorNow() {
        viewModelScope.launch {
            val snap = runCatching { processMonitor.sample(_state.value.profile) }.getOrNull() ?: return@launch
            _state.update { it.copy(monitorSnapshot = snap, monitorLoading = false) }
        }
    }

    private fun startMonitorPolling() {
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            while (isActive && _state.value.monitorOpen && !_state.value.monitorPaused) {
                val snap = runCatching { processMonitor.sample(_state.value.profile) }.getOrNull()
                if (snap != null) {
                    _state.update { it.copy(monitorSnapshot = snap, monitorLoading = false) }
                } else {
                    _state.update { it.copy(monitorLoading = false) }
                }
                delay(2000L)
            }
        }
    }

    fun stopProcess(entry: ProcessEntry) {
        viewModelScope.launch {
            val ok = processMonitor.stopProcess(entry)
            if (ok) {
                val snap = runCatching { processMonitor.sample(_state.value.profile) }.getOrNull()
                _state.update {
                    it.copy(
                        monitorSnapshot = snap ?: it.monitorSnapshot,
                        message = "Stopped ${entry.displayName}",
                    )
                }
            } else {
                _state.update { it.copy(message = "Couldn't stop ${entry.displayName}") }
            }
        }
    }

    fun cleanMemory(mode: MemoryCleanMode) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val res = repo.cleanMemory(mode)
            pollOnce()
            val monSnap = if (_state.value.monitorOpen) {
                runCatching { processMonitor.sample(_state.value.profile) }.getOrNull()
            } else null
            val summary = if (res.ok) {
                if (res.freedMb > 0L) "Freed ${res.freedMb} MB · ${res.availAfterMb} MB available"
                else "${mode.label} complete · ${res.availAfterMb} MB available"
            } else {
                "${mode.label} failed (check root)"
            }
            _state.update {
                it.copy(
                    busy = false,
                    monitorSnapshot = monSnap ?: it.monitorSnapshot,
                    lastCleanedSummary = if (res.ok) summary else it.lastCleanedSummary,
                    message = summary,
                )
            }
        }
    }

    fun runFstrim() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val (ok, msg) = repo.runFstrim()
            _state.update {
                it.copy(
                    busy = false,
                    message = if (ok) "TRIM: $msg" else "TRIM failed: $msg",
                )
            }
        }
    }

    fun applyAndroidSetting(namespace: String, key: String, value: String?, label: String) {
        viewModelScope.launch {
            val ok = repo.setAndroidSetting(namespace, key, value)
            val refreshed = runCatching { repo.readAndroidDisplaySettings() }.getOrDefault(_state.value.androidDisplay)
            _state.update {
                it.copy(
                    androidDisplay = refreshed,
                    message = if (ok) "Updated $label" else "Failed to update $label (check root)",
                )
            }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun setShowOverviewGraphs(show: Boolean) {
        store.showOverviewGraphs = show
        _state.update { it.copy(showOverviewGraphs = show) }
    }

    fun setThemeMode(mode: ThemeMode) {
        store.themeMode = mode.key
        _state.update { it.copy(themeConfig = it.themeConfig.copy(mode = mode)) }
    }

    fun setThemeColorSource(source: ThemeColorSource) {
        store.themeColorSource = source.key
        _state.update { it.copy(themeConfig = it.themeConfig.copy(colorSource = source)) }
    }

    fun setThemeSeedColor(argb: Int, source: ThemeColorSource) {
        val opaque = argb or 0xFF000000.toInt()
        store.themeSeedColor = opaque
        store.themeColorSource = source.key
        _state.update {
            it.copy(
                themeConfig = it.themeConfig.copy(
                    colorSource = source,
                    seedColorArgb = opaque,
                ),
            )
        }
    }

    fun resetTheme() {
        val def = ThemeConfig(
            mode = ThemeMode.SYSTEM,
            colorSource = ThemeColorSource.DYNAMIC,
            seedColorArgb = ThemePresets.DEFAULT_SEED_ARGB,
        )
        store.themeMode = def.mode.key
        store.themeColorSource = def.colorSource.key
        store.themeSeedColor = def.seedColorArgb
        _state.update { it.copy(themeConfig = def) }
    }

    fun applySysfs(path: String, value: String, label: String? = null, persist: Boolean = true) {
        viewModelScope.launch {
            val gen = mutationGen.incrementAndGet()
            val (ok, readBack) = repo.applySysfs(path, value, persist)
            pollOnce(gen)
            val expectedNum = value.trim().toLongOrNull()
            val actualNum = readBack?.trim()?.toLongOrNull()
            val mismatch = ok && expectedNum != null && actualNum != null && expectedNum != actualNum
            val msg = when {
                !ok -> "Failed to write ${label ?: path}"
                mismatch -> "${label ?: path} stayed at $actualNum (rejected or clamped)"
                label != null -> "$label = ${readBack?.takeIf { it.isNotBlank() && it.length <= 24 } ?: value}"
                else -> null
            }
            _state.update {
                it.copy(
                    bootSettings = readBootSettings(),
                    message = msg ?: it.message,
                )
            }
        }
    }

    /**
     * Instant optimistic UV update + single ~2 ms write-and-readback round-trip
     * (no full poll stall, no slider snap-back).
     */
    fun applyVoltageMargin(domainId: String, path: String, uv: Int) {
        val step = _state.value.profile?.voltage?.stepUv ?: 6250
        val snapped = if (uv == 0) 0 else (uv / step) * step

        // Immediate optimistic UI update so the slider & Live readout respond in 0 ms.
        mutationGen.incrementAndGet()
        _state.update { prev ->
            val snap = prev.snapshot ?: return@update prev
            val nextMargins = snap.voltageMarginsUv.toMutableMap().apply { put(domainId, snapped) }
            prev.copy(snapshot = snap.copy(voltageMarginsUv = nextMargins))
        }

        viewModelScope.launch {
            val (ok, actual) = repo.applyVoltageMarginFast(path, snapped, step)
            _state.update { prev ->
                val snap = prev.snapshot
                val updatedSnap = if (snap != null && ok) {
                    val nextMargins = snap.voltageMarginsUv.toMutableMap().apply { put(domainId, actual) }
                    snap.copy(voltageMarginsUv = nextMargins)
                } else {
                    snap
                }
                prev.copy(
                    snapshot = updatedSnap,
                    bootSettings = readBootSettings(),
                    message = if (!ok) "Failed to write $domainId margin" else prev.message,
                )
            }
        }
    }

    fun applyVoltagePreset(targetUv: Int, label: String) {
        val hw = _state.value.profile ?: return
        viewModelScope.launch {
            mutationGen.incrementAndGet()
            val (ok, updatedMap) = repo.applyVoltagePreset(hw, targetUv)
            _state.update { prev ->
                val snap = prev.snapshot
                val nextSnap = if (snap != null) {
                    val merged = snap.voltageMarginsUv.toMutableMap().apply { putAll(updatedMap) }
                    snap.copy(voltageMarginsUv = merged)
                } else {
                    null
                }
                prev.copy(
                    snapshot = nextSnap,
                    bootSettings = readBootSettings(),
                    message = if (ok) "Applied $label voltage preset" else "Some voltage margins failed",
                )
            }
        }
    }

    fun resetAllVoltages() {
        applyVoltagePreset(0, "Stock (0 mV)")
    }

    fun inspectFvTable(domainId: String, fvTablePath: String) {
        viewModelScope.launch {
            val table = repo.readFvTable(domainId, fvTablePath)
            _state.update {
                if (table != null) {
                    it.copy(inspectedFvTable = table)
                } else {
                    it.copy(message = "Could not read FV table for $domainId")
                }
            }
        }
    }

    fun dismissFvTable() {
        _state.update { it.copy(inspectedFvTable = null) }
    }

    fun setIdroidMode(enabled: Boolean) {
        val hw = _state.value.profile ?: return
        _state.update { it.copy(idroidModeEnabled = enabled) }
        viewModelScope.launch {
            mutationGen.incrementAndGet()
            val ok = repo.setIdroidMode(hw, enabled)
            pollOnce()
            _state.update {
                it.copy(
                    idroidModeEnabled = if (ok) enabled else !enabled,
                    message = when {
                        ok && enabled -> "VM & emulation mode on"
                        ok -> "VM & emulation mode off"
                        else -> "Couldn't change VM & emulation mode (check root)"
                    },
                )
            }
        }
    }

    fun setPixelPkvmDisabled(disablePkvm: Boolean) {
        val hw = _state.value.profile
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val (ok, msg) = repo.setPixelPkvmDisabled(disablePkvm)
            if (ok && hw != null) {
                store.setPkvmBootPatchDisabled(hw.deviceInfo.activeSlot, hw.features.kernelRelease, disablePkvm)
            }
            _state.update {
                it.copy(
                    busy = false,
                    pkvmOverrideDisabled = if (ok) disablePkvm else it.pkvmOverrideDisabled,
                    message = msg,
                )
            }
        }
    }

    fun switchZramAlgo(algo: String) {
        viewModelScope.launch {
            mutationGen.incrementAndGet()
            _state.update { it.copy(busy = true) }
            val ok = repo.switchZramAlgorithm(algo)
            pollOnce()
            _state.update {
                it.copy(
                    busy = false,
                    bootSettings = readBootSettings(),
                    message = if (ok) "ZRAM switched to $algo" else "Failed to switch ZRAM algorithm",
                )
            }
        }
    }

    fun resizeZram(sizeMb: Int) {
        viewModelScope.launch {
            mutationGen.incrementAndGet()
            _state.update { it.copy(busy = true) }
            val ok = repo.resizeZram(sizeMb)
            pollOnce()
            val label = if (sizeMb <= 0) "disabled" else "${sizeMb / 1024} GB"
            _state.update {
                it.copy(
                    busy = false,
                    bootSettings = readBootSettings(),
                    message = if (ok) "ZRAM set to $label" else "Failed to resize ZRAM",
                )
            }
        }
    }

    fun dropCaches() {
        viewModelScope.launch {
            val ok = repo.dropCaches()
            pollOnce()
            _state.update {
                it.copy(message = if (ok) "Dropped clean page caches" else "Failed to drop caches")
            }
        }
    }

    fun setSelinuxEnforcing(enforcing: Boolean) {
        viewModelScope.launch {
            mutationGen.incrementAndGet()
            val ok = repo.setSelinuxEnforcing(enforcing)
            pollOnce()
            _state.update {
                it.copy(
                    message = if (ok) {
                        "SELinux set to ${if (enforcing) "Enforcing" else "Permissive"}"
                    } else {
                        "Failed to switch SELinux mode"
                    }
                )
            }
        }
    }

    fun setThermalMode(mode: ThermalMode) {
        val hw = _state.value.profile ?: return
        viewModelScope.launch {
            mutationGen.incrementAndGet()
            _state.update { it.copy(busy = true) }
            val (ok, actual) = repo.setThermalMode(hw, mode)
            pollOnce()
            _state.update {
                it.copy(
                    busy = false,
                    thermalMode = actual,
                    message = if (ok) {
                        "Thermal throttling: ${actual.title}"
                    } else {
                        "Couldn't switch thermal mode (active: ${actual.title})"
                    },
                )
            }
        }
    }

    fun applyProfile(preset: TuningProfile) {
        val hw = _state.value.profile ?: return
        viewModelScope.launch {
            mutationGen.incrementAndGet()
            _state.update { it.copy(busy = true) }
            val appliedThermal = repo.applyProfile(hw, preset)
            pollOnce()
            _state.update {
                it.copy(
                    busy = false,
                    thermalMode = appliedThermal,
                    bootSettings = readBootSettings(),
                    message = "Applied ${preset.title} profile",
                )
            }
        }
    }

    fun exportProfileToUri(uri: Uri) {
        viewModelScope.launch {
            val json = ProfileTransfer.exportToJson(store, _state.value.profile)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }.isSuccess
            }
            _state.update {
                it.copy(message = if (ok) "Profile exported successfully" else "Failed to export profile")
            }
        }
    }

    fun inspectProfileImportUri(uri: Uri) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (raw.isNullOrBlank()) {
                _state.update { it.copy(message = "Could not read selected profile file") }
                return@launch
            }
            val origin = "Local file: ${uri.lastPathSegment ?: uri}"
            val parsed = ProfileTransfer.parseImportJson(raw, _state.value.profile, sourceOrigin = origin)
            parsed.onSuccess { preview ->
                _state.update { it.copy(importPreview = preview) }
            }.onFailure { err ->
                _state.update { it.copy(message = "Invalid profile: ${err.message}") }
            }
        }
    }

    fun inspectProfileImportUrl(rawUrl: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val fetched = ScriptAuditor.fetchRemoteText(rawUrl, maxBytes = 256 * 1024)
            fetched.onSuccess { (normalizedUrl, text) ->
                val parsed = ProfileTransfer.parseImportJson(
                    raw = text,
                    currentHw = _state.value.profile,
                    sourceOrigin = "Remote URL: $normalizedUrl",
                )
                parsed.onSuccess { preview ->
                    _state.update { it.copy(busy = false, importPreview = preview) }
                }.onFailure { err ->
                    _state.update { it.copy(busy = false, message = "Invalid remote profile: ${err.message}") }
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, message = err.message ?: "Failed to fetch profile URL") }
            }
        }
    }

    // ---- Script Modules (Audited) ----

    fun openScriptModules() {
        _state.update {
            it.copy(
                scriptModulesOpen = true,
                scriptModules = scriptStore.listModules(),
            )
        }
    }

    fun closeScriptModules() {
        _state.update { it.copy(scriptModulesOpen = false, pendingScriptReview = null) }
    }

    fun requestScriptReview(review: PendingScriptReview) {
        _state.update { it.copy(pendingScriptReview = review) }
    }

    fun dismissScriptReview() {
        _state.update { it.copy(pendingScriptReview = null) }
    }

    fun importLocalScriptUri(uri: Uri) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (raw.isNullOrBlank()) {
                _state.update { it.copy(message = "Could not read selected script file") }
                return@launch
            }
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "imported.sh"
            val meta = ScriptAuditor.parseMetadata(raw)
            val audit = ScriptAuditor.audit(raw)
            val mod = ScriptModule(
                id = UUID.randomUUID().toString(),
                name = meta.name ?: fileName.removeSuffix(".sh"),
                author = meta.author ?: "Local file",
                version = meta.version ?: "1.0",
                description = meta.description.orEmpty(),
                sourceType = ScriptSourceType.LOCAL_FILE,
                sourceLocation = "Local file: $fileName",
                script = raw,
                sha256 = audit.sha256,
            )
            _state.update {
                it.copy(
                    pendingScriptReview = PendingScriptReview(
                        actionTitle = "Review imported script",
                        confirmLabel = "Save module",
                        module = mod,
                        audit = audit,
                        onConfirm = ::saveScriptModule,
                    ),
                )
            }
        }
    }

    fun fetchRemoteScript(rawUrl: String, existingModuleId: String?) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val fetched = ScriptAuditor.fetchRemoteText(rawUrl)
            fetched.onSuccess { (normalizedUrl, text) ->
                val existing = existingModuleId?.let { id -> scriptStore.listModules().find { it.id == id } }
                val meta = ScriptAuditor.parseMetadata(text)
                val audit = ScriptAuditor.audit(text)
                if (existing != null && existing.sha256 == audit.sha256) {
                    val synced = existing.copy(lastSyncedAt = ScriptModuleStore.utcTimestamp())
                    val updated = scriptStore.upsert(synced)
                    _state.update {
                        it.copy(
                            busy = false,
                            scriptModules = updated,
                            message = "${existing.name} is already up to date",
                        )
                    }
                    return@onSuccess
                }
                val fileName = normalizedUrl.substringAfterLast('/').substringBefore('?').ifBlank { "remote_script" }
                val mod = ScriptModule(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    name = meta.name ?: existing?.name ?: fileName.removeSuffix(".sh"),
                    author = meta.author ?: existing?.author ?: normalizedUrl.removePrefix("https://").substringBefore('/'),
                    version = meta.version ?: existing?.version ?: "1.0",
                    description = meta.description ?: existing?.description.orEmpty(),
                    sourceType = ScriptSourceType.URL,
                    sourceLocation = normalizedUrl,
                    script = text,
                    sha256 = audit.sha256,
                    enabledOnBoot = existing?.enabledOnBoot ?: false,
                    lastSyncedAt = ScriptModuleStore.utcTimestamp(),
                )
                _state.update {
                    it.copy(
                        busy = false,
                        pendingScriptReview = PendingScriptReview(
                            actionTitle = if (existing == null) "Review remote script" else "Remote script changed — re-audit",
                            confirmLabel = if (existing == null) "Save module" else "Approve update",
                            module = mod,
                            audit = audit,
                            previousSha256 = existing?.sha256,
                            onConfirm = ::saveScriptModule,
                        ),
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, message = err.message ?: "Failed to fetch remote script") }
            }
        }
    }

    fun saveScriptModule(module: ScriptModule) {
        val updated = scriptStore.upsert(module)
        _state.update {
            it.copy(
                scriptModules = updated,
                message = "Saved module '${module.name}'",
            )
        }
    }

    fun runScriptModule(module: ScriptModule) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val (ok, output) = scriptStore.executeModule(appContext, module)
            pollOnce()
            _state.update {
                it.copy(
                    busy = false,
                    scriptModules = scriptStore.listModules(),
                    message = if (ok) "Ran '${module.name}': ${output.take(80)}" else "Failed '${module.name}': ${output.take(80)}",
                )
            }
        }
    }

    fun toggleScriptModuleBoot(id: String, enabled: Boolean) {
        val updated = scriptStore.setEnabledOnBoot(id, enabled)
        _state.update {
            it.copy(
                scriptModules = updated,
                message = if (enabled) "Module enabled on boot" else "Module disabled on boot",
            )
        }
    }

    fun deleteScriptModule(id: String) {
        val updated = scriptStore.delete(id)
        _state.update { it.copy(scriptModules = updated, message = "Removed script module") }
    }

    // ---- Per-App Profiles ----

    fun openAppProfiles() {
        _state.update {
            it.copy(
                appProfilesOpen = true,
                appWatcherEnabled = appProfileStore.watcherEnabled,
                appDefaultProfile = appProfileStore.defaultProfile,
                appProfileRules = appProfileStore.listRules(),
            )
        }
    }

    fun closeAppProfiles() {
        _state.update { it.copy(appProfilesOpen = false) }
    }

    fun toggleAppWatcher(enabled: Boolean) {
        appProfileStore.watcherEnabled = enabled
        AppProfileService.syncRunningState(appContext, enabled)
        _state.update {
            it.copy(
                appWatcherEnabled = enabled,
                message = if (enabled) "Per-app profile watcher started" else "Per-app profile watcher stopped",
            )
        }
    }

    fun setAppDefaultProfile(profile: TuningProfile) {
        appProfileStore.defaultProfile = profile
        _state.update { it.copy(appDefaultProfile = profile) }
    }

    fun loadInstalledApps() {
        if (_state.value.installedApps.isNotEmpty() || _state.value.appsLoading) return
        _state.update { it.copy(appsLoading = true) }
        viewModelScope.launch {
            val apps = appProfileStore.loadLaunchableApps()
            _state.update { it.copy(installedApps = apps, appsLoading = false) }
        }
    }

    fun saveAppProfileRule(rule: AppProfileRule) {
        val updated = appProfileStore.upsertRule(rule)
        _state.update {
            it.copy(
                appProfileRules = updated,
                message = "Saved rule for ${rule.appLabel}",
            )
        }
    }

    fun deleteAppProfileRule(packageName: String) {
        val updated = appProfileStore.deleteRule(packageName)
        _state.update { it.copy(appProfileRules = updated, message = "Removed app rule") }
    }

    // ---- Kernel & System Logs ----

    fun openLogViewer() {
        _state.update { it.copy(logViewerOpen = true) }
    }

    fun closeLogViewer() {
        _state.update { it.copy(logViewerOpen = false) }
    }

    fun confirmImportProfile(applyNow: Boolean) {
        val preview = _state.value.importPreview ?: return
        viewModelScope.launch {
            mutationGen.incrementAndGet()
            _state.update { it.copy(importPreview = null, busy = true) }
            val (applied, failed) = repo.importProfile(preview, applyNow)
            pollOnce()
            val msg = if (applyNow) {
                if (failed == 0) "Imported & applied $applied tweaks" else "Imported ($applied applied, $failed skipped)"
            } else {
                "Imported ${preview.sysfsTweaks.size} tweaks & ${preview.voltageMargins.size} UV domains"
            }
            _state.update {
                it.copy(
                    busy = false,
                    bootSettings = readBootSettings(),
                    message = msg,
                )
            }
        }
    }

    fun dismissImportPreview() {
        _state.update { it.copy(importPreview = null) }
    }

    fun inspectKernelZipUri(
        uri: Uri,
        initialTargetSlot: FlashTargetSlot = FlashTargetSlot.ACTIVE,
    ) {
        val codename = _state.value.profile?.deviceCodename ?: android.os.Build.DEVICE
        val hasAb = KernelFlasher.oppositeSlot(_state.value.profile?.deviceInfo?.activeSlot) != null
        val targetSlot = if (hasAb) initialTargetSlot else FlashTargetSlot.ACTIVE
        val preservePkvm = _state.value.pkvmOverrideDisabled
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val res = KernelFlasher.inspectZip(appContext, uri, codename)
            res.onSuccess { inspect ->
                _state.update {
                    it.copy(
                        busy = false,
                        flashState = FlashSessionState(
                            stage = FlashStage.CONFIRM,
                            inspect = inspect,
                            targetSlot = targetSlot,
                            preservePkvmOff = preservePkvm,
                            logs = emptyList(),
                        ),
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        busy = false,
                        message = err.message ?: "Invalid AnyKernel3 archive",
                    )
                }
            }
        }
    }

    fun selectFlashTargetSlot(targetSlot: FlashTargetSlot) {
        _state.update { cur ->
            cur.copy(flashState = cur.flashState.copy(targetSlot = targetSlot))
        }
    }

    fun setFlashPreservePkvmOff(preserve: Boolean) {
        _state.update { cur ->
            cur.copy(flashState = cur.flashState.copy(preservePkvmOff = preserve))
        }
    }

    fun startKernelFlash(
        inspect: KernelZipInspect,
        targetSlot: FlashTargetSlot = FlashTargetSlot.ACTIVE,
        preservePkvmOff: Boolean = false,
    ) {
        val activeSlot = _state.value.profile?.deviceInfo?.activeSlot
        val targetSuffix = KernelFlasher.resolveTargetSlotSuffix(activeSlot, targetSlot)
        val slotDesc = when {
            targetSuffix != null && targetSlot == FlashTargetSlot.INACTIVE -> "inactive slot $targetSuffix (After OTA)"
            targetSuffix != null -> "active slot $targetSuffix"
            else -> "boot partition"
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    busy = true,
                    flashState = it.flashState.copy(
                        stage = FlashStage.FLASHING,
                        targetSlot = targetSlot,
                        preservePkvmOff = preservePkvmOff,
                        logs = listOf("==> Staging ${inspect.displayName} for $slotDesc..."),
                    ),
                )
            }
            val outcome = KernelFlasher.flashAnyKernelZip(appContext, inspect, targetSlot) { line ->
                _state.update { cur ->
                    cur.copy(flashState = cur.flashState.copy(logs = cur.flashState.logs + line))
                }
            }
            val finalOk = outcome.success
            val postLogs = mutableListOf<String>()
            val kRel = _state.value.profile?.features?.kernelRelease.orEmpty()
            if (outcome.success && preservePkvmOff) {
                postLogs += "==> Re-applying Disable pKVM (nVHE) on ${targetSuffix ?: "boot"}..."
                val (pkvmOk, pkvmMsg) = repo.setPixelPkvmDisabled(true, slotOverride = targetSuffix)
                if (pkvmOk) store.setPkvmBootPatchDisabled(targetSuffix, kRel, true)
                postLogs += if (pkvmOk) "==> $pkvmMsg" else "==> Warning (pKVM toggle): $pkvmMsg"
            } else if (outcome.success && targetSuffix != null) {
                store.setPkvmBootPatchDisabled(targetSuffix, kRel, false)
            }
            val finalLine = if (finalOk) {
                if (targetSlot == FlashTargetSlot.INACTIVE && targetSuffix != null) {
                    "==> Flash succeeded on inactive slot $targetSuffix (exit 0). Reboot to boot the updated OTA with Wonderful Kernel."
                } else {
                    "==> Flash succeeded (exit 0). Reboot to load the new kernel."
                }
            } else {
                "==> Flash failed (exit ${outcome.exitCode})."
            }
            _state.update { cur ->
                cur.copy(
                    busy = false,
                    flashState = cur.flashState.copy(
                        stage = if (finalOk) FlashStage.SUCCESS else FlashStage.FAILED,
                        logs = cur.flashState.logs + postLogs + finalLine,
                    ),
                )
            }
        }
    }

    fun backupBootPartitions(targetSlot: FlashTargetSlot = FlashTargetSlot.ACTIVE) {
        viewModelScope.launch {
            val prevFlash = _state.value.flashState
            val prevInspect = prevFlash.inspect
            _state.update {
                it.copy(
                    busy = true,
                    flashState = prevFlash.copy(
                        stage = FlashStage.BACKING_UP,
                        targetSlot = targetSlot,
                        logs = listOf("==> Starting boot partition backup..."),
                    ),
                )
            }
            val res = KernelFlasher.backupBootPartitions(targetSlot) { line ->
                _state.update { cur ->
                    cur.copy(flashState = cur.flashState.copy(logs = cur.flashState.logs + line))
                }
            }
            _state.update { cur ->
                val outLine = res.fold(
                    onSuccess = { dir -> "==> Saved to $dir" },
                    onFailure = { e -> "==> Backup error: ${e.message}" },
                )
                cur.copy(
                    busy = false,
                    flashState = cur.flashState.copy(
                        stage = if (prevInspect != null) FlashStage.CONFIRM else {
                            if (res.isSuccess) FlashStage.SUCCESS else FlashStage.FAILED
                        },
                        logs = cur.flashState.logs + outLine,
                    ),
                    message = if (res.isSuccess) "Boot partitions backed up to Downloads/WonderfulBackups" else "Backup failed",
                )
            }
        }
    }

    fun rebootDevice(mode: String = "") {
        viewModelScope.launch {
            val ok = KernelFlasher.reboot(mode)
            if (!ok) {
                _state.update { it.copy(message = "Reboot command failed (check root)") }
            }
        }
    }

    fun dismissFlashDialog() {
        _state.update { it.copy(flashState = FlashSessionState()) }
    }

    fun setApplyOnBoot(enabled: Boolean) {
        store.applyOnBoot = enabled
        _state.update { it.copy(bootSettings = readBootSettings()) }
    }

    fun setApplyVoltageOnBoot(enabled: Boolean) {
        store.applyVoltageOnBoot = enabled
        if (enabled) store.uvBootGuardTripped = false
        _state.update { it.copy(bootSettings = readBootSettings()) }
    }

    fun setBootDelay(seconds: Int) {
        store.bootDelaySeconds = seconds
        _state.update { it.copy(bootSettings = readBootSettings()) }
    }

    fun clearSavedSettings() {
        store.clearAllTweaks()
        _state.update {
            it.copy(
                bootSettings = readBootSettings(),
                message = "Cleared saved boot settings",
            )
        }
    }

    fun showToast(msg: String) {
        _state.update { it.copy(message = msg) }
    }

    private suspend fun pollOnce(expectedGen: Long = mutationGen.get()) {
        val hw = _state.value.profile ?: return
        val snap = runCatching { repo.poll(hw) }.getOrNull() ?: return
        if (mutationGen.get() != expectedGen) return
        _state.update { prev ->
            prev.copy(
                snapshot = snap,
                graphHistory = appendHistory(prev.graphHistory, snap),
            )
        }
    }

    private fun appendHistory(prev: GraphHistory, snap: LiveSnapshot): GraphHistory {
        val maxSamples = 40
        val ramPct = if (snap.ramTotalMb > 0L) {
            ((snap.ramUsedMb.toFloat() / snap.ramTotalMb.toFloat()) * 100f).coerceIn(0f, 100f)
        } else {
            0f
        }
        return GraphHistory(
            cpuPct = (prev.cpuPct + snap.cpuUsagePct).takeLast(maxSamples),
            gpuPct = (prev.gpuPct + snap.gpuUsagePct).takeLast(maxSamples),
            ramPct = (prev.ramPct + ramPct).takeLast(maxSamples),
            ioMbSec = (prev.ioMbSec + snap.ioThroughputMbSec).takeLast(maxSamples),
        )
    }

    private fun readBootSettings(): BootSettingsState = BootSettingsState(
        applyOnBoot = store.applyOnBoot,
        applyVoltageOnBoot = store.applyVoltageOnBoot,
        bootDelaySec = store.bootDelaySeconds,
        uvGuardTripped = store.uvBootGuardTripped,
        savedTweaksCount = store.getSavedSysfsTweaks().size +
            (if (store.savedZramAlgo != null) 1 else 0) +
            (if (store.savedZramSizeMb >= 0) 1 else 0),
        savedUvCount = store.getSavedVoltageMargins().size,
        activeProfile = store.activeProfile,
    )

    companion object {
        fun formatMv(uv: Int): String {
            val mv = uv / 1000.0
            return if (uv > 0) String.format("+%.2f mV", mv) else String.format("%.2f mV", mv)
        }
    }
}
