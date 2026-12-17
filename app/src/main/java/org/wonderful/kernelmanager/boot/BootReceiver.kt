package org.wonderful.kernelmanager.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.wonderful.kernelmanager.data.SettingsStore

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }
        val store = SettingsStore(context)
        if (!store.applyOnBoot && !store.applyVoltageOnBoot) return

        val svc = Intent(context, ApplyOnBootService::class.java)
        context.startForegroundService(svc)
    }
}
