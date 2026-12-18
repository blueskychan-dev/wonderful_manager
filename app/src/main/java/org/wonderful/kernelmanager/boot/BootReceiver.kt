package org.wonderful.kernelmanager.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.wonderful.kernelmanager.data.AppProfileStore
import org.wonderful.kernelmanager.data.ScriptModuleStore
import org.wonderful.kernelmanager.data.SettingsStore
import org.wonderful.kernelmanager.service.AppProfileService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }
        val store = SettingsStore(context)
        val hasBootScripts = ScriptModuleStore(context).hasEnabledBootModules()
        if (store.applyOnBoot || store.applyVoltageOnBoot || hasBootScripts) {
            val svc = Intent(context, ApplyOnBootService::class.java)
            context.startForegroundService(svc)
        }
        if (AppProfileStore(context).watcherEnabled) {
            AppProfileService.syncRunningState(context, true)
        }
    }
}
