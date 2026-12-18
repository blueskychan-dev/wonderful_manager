package org.wonderful.kernelmanager.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class AppProfileRule(
    val packageName: String,
    val appLabel: String,
    val profile: TuningProfile = TuningProfile.GAMING,
    val enableVmMode: Boolean = false,
    val enableBypassCharging: Boolean = false,
)

data class InstalledAppEntry(
    val packageName: String,
    val label: String,
)

class AppProfileStore(context: Context) {
    private val appContext = context.applicationContext
    private val file = File(appContext.filesDir, "app_profiles.json")
    private val prefs = appContext.getSharedPreferences("wonderful_app_profiles", Context.MODE_PRIVATE)

    var watcherEnabled: Boolean
        get() = prefs.getBoolean("watcher_enabled", false)
        set(value) = prefs.edit().putBoolean("watcher_enabled", value).apply()

    var defaultProfile: TuningProfile
        get() = TuningProfile.entries.find { it.name == prefs.getString("default_profile", null) }
            ?: TuningProfile.BALANCED
        set(value) = prefs.edit().putString("default_profile", value.name).apply()

    fun listRules(): List<AppProfileRule> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pkg = o.optString("packageName", "").trim()
                    if (pkg.isEmpty()) continue
                    val prof = TuningProfile.entries.find { it.name == o.optString("profile") }
                        ?: TuningProfile.GAMING
                    add(
                        AppProfileRule(
                            packageName = pkg,
                            appLabel = o.optString("appLabel", pkg),
                            profile = prof,
                            enableVmMode = o.optBoolean("enableVmMode", false),
                            enableBypassCharging = o.optBoolean("enableBypassCharging", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveRules(rules: List<AppProfileRule>) {
        val arr = JSONArray()
        for (r in rules) {
            arr.put(
                JSONObject().apply {
                    put("packageName", r.packageName)
                    put("appLabel", r.appLabel)
                    put("profile", r.profile.name)
                    put("enableVmMode", r.enableVmMode)
                    put("enableBypassCharging", r.enableBypassCharging)
                }
            )
        }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(arr.toString(2), Charsets.UTF_8)
        tmp.renameTo(file)
    }

    fun upsertRule(rule: AppProfileRule): List<AppProfileRule> {
        val list = listRules().toMutableList()
        val idx = list.indexOfFirst { it.packageName == rule.packageName }
        if (idx >= 0) list[idx] = rule else list.add(0, rule)
        saveRules(list)
        return list
    }

    fun deleteRule(packageName: String): List<AppProfileRule> {
        val list = listRules().filterNot { it.packageName == packageName }
        saveRules(list)
        return list
    }

    suspend fun loadLaunchableApps(): List<InstalledAppEntry> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())
        val ownPkg = appContext.packageName
        resolved
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == ownPkg) return@mapNotNull null
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                InstalledAppEntry(pkg, label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
