package org.wonderful.kernelmanager.boot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.wonderful.kernelmanager.R
import org.wonderful.kernelmanager.data.KernelRepository
import org.wonderful.kernelmanager.data.ScriptModuleStore
import org.wonderful.kernelmanager.data.SettingsStore
import org.wonderful.kernelmanager.root.RootShell
import org.wonderful.kernelmanager.root.WonderfulCtl

class ApplyOnBootService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        val pendingNotif = buildNotification("Waiting to apply saved kernel settings...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, pendingNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, pendingNotif)
        }

        scope.launch {
            runApply()
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private suspend fun runApply() {
        val store = SettingsStore(this)
        val repo = KernelRepository(this, store)
        WonderfulCtl.init(this)
        delay(store.bootDelaySeconds * 1000L)

        if (!RootShell.probeRoot()) {
            notifyDone("Root access unavailable; skipped apply on boot.")
            return
        }

        var applied = 0
        if (store.applyOnBoot) {
            for ((path, value) in store.getSavedSysfsTweaks()) {
                if (RootShell.writeFile(path, value)) applied++
            }
            val savedZramSize = store.savedZramSizeMb
            if (savedZramSize >= 0) {
                if (repo.resizeZram(savedZramSize)) applied++
            }
            if (savedZramSize != 0) {
                store.savedZramAlgo?.let { algo ->
                    if (repo.switchZramAlgorithm(algo)) applied++
                }
            }
        }

        var uvStatus = ""
        if (store.applyVoltageOnBoot) {
            val uvMap = store.getSavedVoltageMargins()
            if (uvMap.isNotEmpty()) {
                if (store.uvBootApplyInProgress) {
                    // Previous boot crashed before voltage apply finished — back off safely.
                    store.uvBootGuardTripped = true
                    store.uvBootApplyInProgress = false
                    uvStatus = " (UV skipped by boot-loop guard)"
                } else {
                    store.uvBootApplyInProgress = true
                    var uvCount = 0
                    val supercallReady = WonderfulCtl.ping()
                    for ((path, uv) in uvMap) {
                        val ok = when {
                            WonderfulCtl.isSupercallVoltPath(path) ->
                                WonderfulCtl.setVoltageMargin(WonderfulCtl.domainFromVoltPath(path), uv).first
                            supercallReady && path.startsWith("/sys/kernel/wonderful/volt_margin/") ->
                                WonderfulCtl.setVoltageMargin(path.removePrefix("/sys/kernel/wonderful/volt_margin/"), uv).first
                            else -> RootShell.writeFile(path, uv.toString())
                        }
                        if (ok) uvCount++
                    }
                    // Wait briefly under load before declaring the voltage table stable.
                    delay(4000L)
                    store.uvBootApplyInProgress = false
                    store.uvBootGuardTripped = false
                    applied += uvCount
                }
            }
        }

        val scriptStore = ScriptModuleStore(this)
        val bootModules = scriptStore.listModules().filter { it.enabledOnBoot }
        var scriptRan = 0
        for (mod in bootModules) {
            val (ok, _) = scriptStore.executeModule(this, mod)
            if (ok) scriptRan++
        }
        val scriptSuffix = if (bootModules.isNotEmpty()) " · $scriptRan/${bootModules.size} script module(s)" else ""

        notifyDone("Applied $applied saved kernel settings$uvStatus$scriptSuffix.")
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val ch = NotificationChannel(
            CHANNEL_ID,
            "Apply on Boot",
            NotificationManager.IMPORTANCE_LOW,
        )
        nm.createNotificationChannel(ch)
    }

    private fun buildNotification(text: String): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_wonderful_mono)
            .setContentTitle("Wonderful Kernel Manager")
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .build()

    private fun notifyDone(text: String) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIF_DONE_ID, buildNotification(text))
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "wonderful_boot"
        private const val NOTIF_ID = 1001
        private const val NOTIF_DONE_ID = 1002
    }
}
