package org.wonderful.kernelmanager.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.wonderful.kernelmanager.data.FvTableInfo
import org.wonderful.kernelmanager.data.KernelRepository
import org.wonderful.kernelmanager.data.LiveSnapshot
import org.wonderful.kernelmanager.data.SettingsStore
import org.wonderful.kernelmanager.data.TuningProfile
import org.wonderful.kernelmanager.hardware.HardwareDetector
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.root.RootShell

data class BootSettingsState(
    val applyOnBoot: Boolean = false,
    val applyVoltageOnBoot: Boolean = false,
    val bootDelaySec: Int = 15,
    val uvGuardTripped: Boolean = false,
    val savedTweaksCount: Int = 0,
    val savedUvCount: Int = 0,
    val activeProfile: String = "Balanced",
)

data class MainUiState(
    val loading: Boolean = true,
    val hasRoot: Boolean = false,
    val profile: HardwareProfile? = null,
    val snapshot: LiveSnapshot? = null,
    val bootSettings: BootSettingsState = BootSettingsState(),
    val inspectedFvTable: FvTableInfo? = null,
    val busy: Boolean = false,
    val message: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    private val repo = KernelRepository(store)

    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    private var pollJob: Job? = null

    init {
        refreshHardware()
    }

    fun refreshHardware() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val rooted = RootShell.probeRoot()
            val hw = HardwareDetector.detect()
            val snap = runCatching { repo.poll(hw) }.getOrNull()
            _state.update {
                it.copy(
                    loading = false,
                    hasRoot = rooted,
                    profile = hw,
                    snapshot = snap,
                    bootSettings = readBootSettings(),
                )
            }
        }
    }

    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(1500L)
                val hw = _state.value.profile ?: continue
                if (_state.value.busy) continue
                val snap = runCatching { repo.poll(hw) }.getOrNull()
                if (snap != null) {
                    _state.update { it.copy(snapshot = snap) }
                }
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun applySysfs(path: String, value: String, label: String? = null) {
        viewModelScope.launch {
            val ok = repo.applySysfs(path, value)
            pollOnce()
            _state.update {
                it.copy(
                    bootSettings = readBootSettings(),
                    message = if (ok) label?.let { l -> "Updated $l" } else "Failed to write $path",
                )
            }
        }
    }

    fun applyVoltageMargin(domainId: String, path: String, uv: Int) {
        val step = _state.value.profile?.voltage?.stepUv ?: 6250
        viewModelScope.launch {
            val ok = repo.applyVoltageMargin(path, uv, step)
            pollOnce()
            val mvStr = formatMv(uv)
            _state.update {
                it.copy(
                    bootSettings = readBootSettings(),
                    message = if (ok) "$domainId margin set to $mvStr" else "Failed to set $domainId margin",
                )
            }
        }
    }

    fun resetAllVoltages() {
        val hw = _state.value.profile ?: return
        viewModelScope.launch {
            val ok = repo.resetAllVoltageMargins(hw)
            pollOnce()
            _state.update {
                it.copy(
                    bootSettings = readBootSettings(),
                    message = if (ok) "All voltage margins reset to 0 mV" else "Some margins failed to reset",
                )
            }
        }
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

    fun switchZramAlgo(algo: String) {
        viewModelScope.launch {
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

    fun applyProfile(preset: TuningProfile) {
        val hw = _state.value.profile ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            repo.applyProfile(hw, preset)
            pollOnce()
            _state.update {
                it.copy(
                    busy = false,
                    bootSettings = readBootSettings(),
                    message = "Applied ${preset.title} profile",
                )
            }
        }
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

    private suspend fun pollOnce() {
        val hw = _state.value.profile ?: return
        val snap = runCatching { repo.poll(hw) }.getOrNull()
        if (snap != null) {
            _state.update { it.copy(snapshot = snap) }
        }
    }

    private fun readBootSettings(): BootSettingsState = BootSettingsState(
        applyOnBoot = store.applyOnBoot,
        applyVoltageOnBoot = store.applyVoltageOnBoot,
        bootDelaySec = store.bootDelaySeconds,
        uvGuardTripped = store.uvBootGuardTripped,
        savedTweaksCount = store.getSavedSysfsTweaks().size + (if (store.savedZramAlgo != null) 1 else 0),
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
