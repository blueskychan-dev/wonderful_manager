package org.wonderful.kernelmanager.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.wonderful.kernelmanager.data.KernelRepository
import org.wonderful.kernelmanager.data.SettingsStore
import org.wonderful.kernelmanager.data.TuningProfile
import org.wonderful.kernelmanager.hardware.HardwareDetector
import org.wonderful.kernelmanager.root.RootShell

/**
 * Quick Settings tile: toggle Hardware Bypass Charging (Wonderful or stock input_suspend/slate).
 */
class BypassChargingTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch { refreshTile() }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            if (!RootShell.probeRoot()) {
                setTile(Tile.STATE_UNAVAILABLE, "No root")
                return@launch
            }
            val hw = HardwareDetector.detect(this@BypassChargingTileService)
            val c = hw.charger
            val (path, invert) = when {
                c.chargerDir != null && c.hasBypassCharging -> "${c.chargerDir}/bypass_charging" to false
                c.genericSuspendPath != null -> c.genericSuspendPath to c.genericSuspendInvert
                else -> {
                    setTile(Tile.STATE_UNAVAILABLE, "Unsupported")
                    return@launch
                }
            }
            val curRaw = RootShell.readFile(path)?.trim()
            val curOn = if (invert) curRaw == "0" else curRaw == "1"
            val nextOn = !curOn
            val writeVal = if (invert) (if (nextOn) "0" else "1") else (if (nextOn) "1" else "0")
            RootShell.writeFile(path, writeVal)
            refreshTile()
        }
    }

    private suspend fun refreshTile() {
        if (!RootShell.probeRoot()) {
            setTile(Tile.STATE_UNAVAILABLE, "Root required")
            return
        }
        val hw = HardwareDetector.detect(this)
        val c = hw.charger
        val (path, invert) = when {
            c.chargerDir != null && c.hasBypassCharging -> "${c.chargerDir}/bypass_charging" to false
            c.genericSuspendPath != null -> c.genericSuspendPath to c.genericSuspendInvert
            else -> {
                setTile(Tile.STATE_UNAVAILABLE, "Unavailable")
                return
            }
        }
        val curRaw = RootShell.readFile(path)?.trim()
        val curOn = if (invert) curRaw == "0" else curRaw == "1"
        setTile(if (curOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE, if (curOn) "Active" else "Off")
    }

    private fun setTile(state: Int, subtitle: String) {
        qsTile?.apply {
            this.state = state
            label = "Bypass Charging"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                this.subtitle = subtitle
            }
            updateTile()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

/**
 * Quick Settings tile: toggle VM & emulation mode (iDroid / KVM).
 */
class VmModeTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        val enabled = SettingsStore(this).idroidModeEnabled
        setTile(if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE, if (enabled) "On" else "Off")
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            if (!RootShell.probeRoot()) {
                setTile(Tile.STATE_UNAVAILABLE, "No root")
                return@launch
            }
            val store = SettingsStore(this@VmModeTileService)
            val repo = KernelRepository(this@VmModeTileService, store)
            val hw = HardwareDetector.detect(this@VmModeTileService)
            val target = !store.idroidModeEnabled
            repo.setIdroidMode(hw, target)
            setTile(if (target) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE, if (target) "On" else "Off")
        }
    }

    private fun setTile(state: Int, subtitle: String) {
        qsTile?.apply {
            this.state = state
            label = "VM / iDroid Mode"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                this.subtitle = subtitle
            }
            updateTile()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

/**
 * Quick Settings tile: cycle through Wonderful tuning profiles.
 */
class ProfileCycleTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val cycleOrder = listOf(
        TuningProfile.BALANCED,
        TuningProfile.PERFORMANCE,
        TuningProfile.GAMING,
        TuningProfile.BATTERY,
    )

    override fun onStartListening() {
        super.onStartListening()
        val active = SettingsStore(this).activeProfile
        setTile(
            if (active == TuningProfile.BALANCED.title) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE,
            active,
        )
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            if (!RootShell.probeRoot()) {
                setTile(Tile.STATE_UNAVAILABLE, "No root")
                return@launch
            }
            val store = SettingsStore(this@ProfileCycleTileService)
            val repo = KernelRepository(this@ProfileCycleTileService, store)
            val hw = HardwareDetector.detect(this@ProfileCycleTileService)
            val curIdx = cycleOrder.indexOfFirst { it.title == store.activeProfile }.coerceAtLeast(0)
            val next = cycleOrder[(curIdx + 1) % cycleOrder.size]
            repo.applyProfile(hw, next)
            setTile(
                if (next == TuningProfile.BALANCED) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE,
                next.title,
            )
        }
    }

    private fun setTile(state: Int, subtitle: String) {
        qsTile?.apply {
            this.state = state
            label = "Kernel Profile"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                this.subtitle = subtitle
            }
            updateTile()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
