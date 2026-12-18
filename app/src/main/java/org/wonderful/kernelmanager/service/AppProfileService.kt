package org.wonderful.kernelmanager.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.wonderful.kernelmanager.R
import org.wonderful.kernelmanager.data.AppProfileRule
import org.wonderful.kernelmanager.data.AppProfileStore
import org.wonderful.kernelmanager.data.KernelRepository
import org.wonderful.kernelmanager.data.SettingsStore
import org.wonderful.kernelmanager.hardware.HardwareDetector
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.root.RootShell

/**
 * Lightweight foreground watcher for Per-App Profiles.
 * Only polls the foreground package while the screen is interactive (~0% deep-sleep drain).
 */
class AppProfileService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var watchJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        val notif = buildNotification("Watching per-app kernel profiles")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }

        if (watchJob?.isActive != true) {
            watchJob = scope.launch { runLoop() }
        }
        return START_STICKY
    }

    private suspend fun runLoop() {
        val appStore = AppProfileStore(this)
        val settings = SettingsStore(this)
        val repo = KernelRepository(this, settings)
        val pm = getSystemService(PowerManager::class.java)

        if (!RootShell.probeRoot()) {
            updateNotification("Root unavailable; per-app watcher paused")
            stopSelf()
            return
        }

        val hw = HardwareDetector.detect(this)
        var activeRule: AppProfileRule? = null
        var vmAppliedByRule = false
        var bypassAppliedByRule = false

        while (scope.isActive) {
            if (!appStore.watcherEnabled) {
                stopSelf()
                break
            }
            if (pm?.isInteractive == false) {
                delay(5000L)
                continue
            }

            val rules = appStore.listRules()
            if (rules.isEmpty()) {
                delay(4000L)
                continue
            }

            val topPkg = detectForegroundPackage()
            val matched = topPkg?.let { pkg -> rules.find { it.packageName == pkg } }

            if (matched != null && matched.packageName != activeRule?.packageName) {
                repo.applyProfile(hw, matched.profile)
                if (matched.enableVmMode && !settings.idroidModeEnabled) {
                    repo.setIdroidMode(hw, true)
                    vmAppliedByRule = true
                }
                if (matched.enableBypassCharging) {
                    applyBypass(hw, enabled = true)
                    bypassAppliedByRule = true
                }
                activeRule = matched
                updateNotification("${matched.appLabel} → ${matched.profile.title}")
            } else if (matched == null && activeRule != null) {
                // Ignore transient systemui / own manager switches? Restoring on any non-matched launcher/app keeps behavior predictable.
                if (topPkg != null && topPkg != "com.android.systemui") {
                    repo.applyProfile(hw, appStore.defaultProfile)
                    if (vmAppliedByRule) {
                        repo.setIdroidMode(hw, false)
                        vmAppliedByRule = false
                    }
                    if (bypassAppliedByRule) {
                        applyBypass(hw, enabled = false)
                        bypassAppliedByRule = false
                    }
                    activeRule = null
                    updateNotification("Default (${appStore.defaultProfile.title}) · ${rules.size} app rule(s)")
                }
            }

            delay(2000L)
        }
    }

    private suspend fun detectForegroundPackage(): String? {
        val out = RootShell.exec(
            "dumpsys activity activities 2>/dev/null | grep -m1 -E 'topResumedActivity|mResumedActivity'"
        ).stdout
        if (out.isBlank()) return null
        val m = PKG_REGEX.find(out) ?: return null
        return m.groupValues[1].takeIf { it.contains('.') }
    }

    private suspend fun applyBypass(hw: HardwareProfile, enabled: Boolean) {
        val c = hw.charger
        when {
            c.chargerDir != null && c.hasBypassCharging ->
                RootShell.writeFile("${c.chargerDir}/bypass_charging", if (enabled) "1" else "0")
            c.genericSuspendPath != null -> {
                val v = if (c.genericSuspendInvert) {
                    if (enabled) "0" else "1"
                } else {
                    if (enabled) "1" else "0"
                }
                RootShell.writeFile(c.genericSuspendPath, v)
            }
        }
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Per-App Profiles", NotificationManager.IMPORTANCE_MIN)
        )
    }

    private fun buildNotification(text: String): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_wonderful_mono)
            .setContentTitle("Wonderful Per-App Profiles")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    private fun updateNotification(text: String) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIF_ID, buildNotification(text))
    }

    override fun onDestroy() {
        watchJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "wonderful_app_profiles"
        private const val NOTIF_ID = 1010
        private val PKG_REGEX = Regex("""([a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)/""")

        fun syncRunningState(context: Context, enabled: Boolean) {
            val intent = Intent(context.applicationContext, AppProfileService::class.java)
            if (enabled) {
                context.applicationContext.startForegroundService(intent)
            } else {
                context.applicationContext.stopService(intent)
            }
        }
    }
}
