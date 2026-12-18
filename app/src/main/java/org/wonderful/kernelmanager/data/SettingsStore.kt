package org.wonderful.kernelmanager.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists user kernel settings and boot-loop safety state.
 *
 * Voltage margins are kept separate from general sysfs tweaks and guarded by a
 * pending-apply flag during boot. If the device crashes while applying UV, the
 * next boot detects the uncleared flag and skips voltage margins automatically.
 */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var applyOnBoot: Boolean
        get() = prefs.getBoolean(KEY_APPLY_ON_BOOT, false)
        set(value) = prefs.edit().putBoolean(KEY_APPLY_ON_BOOT, value).apply()

    var applyVoltageOnBoot: Boolean
        get() = prefs.getBoolean(KEY_APPLY_UV_ON_BOOT, false)
        set(value) = prefs.edit().putBoolean(KEY_APPLY_UV_ON_BOOT, value).apply()

    var bootDelaySeconds: Int
        get() = prefs.getInt(KEY_BOOT_DELAY, 15).coerceIn(5, 90)
        set(value) = prefs.edit().putInt(KEY_BOOT_DELAY, value.coerceIn(5, 90)).apply()

    var uvBootGuardTripped: Boolean
        get() = prefs.getBoolean(KEY_UV_GUARD_TRIPPED, false)
        set(value) = prefs.edit().putBoolean(KEY_UV_GUARD_TRIPPED, value).apply()

    var uvBootApplyInProgress: Boolean
        get() = prefs.getBoolean(KEY_UV_IN_PROGRESS, false)
        set(value) = prefs.edit().putBoolean(KEY_UV_IN_PROGRESS, value).commit().let {}

    var savedZramAlgo: String?
        get() = prefs.getString(KEY_ZRAM_ALGO, null)
        set(value) = prefs.edit().putString(KEY_ZRAM_ALGO, value).apply()

    var savedZramSizeMb: Int
        get() = prefs.getInt(KEY_ZRAM_SIZE_MB, -1)
        set(value) = prefs.edit().putInt(KEY_ZRAM_SIZE_MB, value).apply()

    var showOverviewGraphs: Boolean
        get() = prefs.getBoolean(KEY_SHOW_GRAPHS, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_GRAPHS, value).apply()

    var idroidModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_IDROID_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_IDROID_MODE, value).apply()

    var activeProfile: String
        get() = prefs.getString(KEY_ACTIVE_PROFILE, "Balanced") ?: "Balanced"
        set(value) = prefs.edit().putString(KEY_ACTIVE_PROFILE, value).apply()

    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, "system") ?: "system"
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value).apply()

    var themeColorSource: String
        get() = prefs.getString(KEY_THEME_COLOR_SOURCE, "dynamic") ?: "dynamic"
        set(value) = prefs.edit().putString(KEY_THEME_COLOR_SOURCE, value).apply()

    var themeSeedColor: Int
        get() = prefs.getInt(KEY_THEME_SEED_COLOR, 0xFF0061A4.toInt())
        set(value) = prefs.edit().putInt(KEY_THEME_SEED_COLOR, value).apply()

    var kernelManifestUrl: String
        get() = prefs.getString(KEY_KERNEL_MANIFEST_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_KERNEL_MANIFEST_URL, value.trim()).apply()

    /** Remembers whether the user patched boot.img WND_PKVM_OFF=1 on a given slot+kernel in case dmesg wraps. */
    fun getPkvmBootPatchDisabled(slot: String?, kernelRelease: String): Boolean {
        val key = "$PREFIX_PKVM_PATCH${slot.orEmpty()}:$kernelRelease"
        return prefs.getBoolean(key, false)
    }

    fun setPkvmBootPatchDisabled(slot: String?, kernelRelease: String, disabled: Boolean) {
        val key = "$PREFIX_PKVM_PATCH${slot.orEmpty()}:$kernelRelease"
        prefs.edit().putBoolean(key, disabled).apply()
    }

    fun saveSysfsTweak(path: String, value: String) {
        prefs.edit().putString("$PREFIX_SYSFS$path", value).apply()
    }

    fun saveVoltageMargin(path: String, uv: Int) {
        if (uv == 0) {
            prefs.edit().remove("$PREFIX_UV$path").apply()
        } else {
            prefs.edit().putInt("$PREFIX_UV$path", uv).apply()
        }
    }

    fun getSavedSysfsTweaks(): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for ((k, v) in prefs.all) {
            if (k.startsWith(PREFIX_SYSFS) && v is String) {
                out[k.removePrefix(PREFIX_SYSFS)] = v
            }
        }
        return out
    }

    fun getSavedVoltageMargins(): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        for ((k, v) in prefs.all) {
            if (k.startsWith(PREFIX_UV) && v is Int) {
                out[k.removePrefix(PREFIX_UV)] = v
            }
        }
        return out
    }

    fun clearVoltageMargins() {
        val editor = prefs.edit()
        for (k in prefs.all.keys) {
            if (k.startsWith(PREFIX_UV)) editor.remove(k)
        }
        editor.putBoolean(KEY_UV_GUARD_TRIPPED, false)
        editor.putBoolean(KEY_UV_IN_PROGRESS, false)
        editor.apply()
    }

    fun clearAllTweaks() {
        val editor = prefs.edit()
        for (k in prefs.all.keys) {
            if (k.startsWith(PREFIX_SYSFS) || k.startsWith(PREFIX_UV)) {
                editor.remove(k)
            }
        }
        editor.remove(KEY_ZRAM_ALGO)
        editor.remove(KEY_ZRAM_SIZE_MB)
        editor.putBoolean(KEY_UV_GUARD_TRIPPED, false)
        editor.putBoolean(KEY_UV_IN_PROGRESS, false)
        editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "wonderful_manager_v2"
        private const val PREFIX_SYSFS = "sysfs:"
        private const val PREFIX_UV = "uv:"
        private const val KEY_APPLY_ON_BOOT = "apply_on_boot"
        private const val KEY_APPLY_UV_ON_BOOT = "apply_uv_on_boot"
        private const val KEY_BOOT_DELAY = "boot_delay_sec"
        private const val KEY_UV_GUARD_TRIPPED = "uv_guard_tripped"
        private const val KEY_UV_IN_PROGRESS = "uv_in_progress"
        private const val KEY_ZRAM_ALGO = "zram_algo"
        private const val KEY_ZRAM_SIZE_MB = "zram_size_mb"
        private const val KEY_SHOW_GRAPHS = "show_overview_graphs"
        private const val KEY_IDROID_MODE = "idroid_mode_enabled"
        private const val KEY_ACTIVE_PROFILE = "active_profile"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_COLOR_SOURCE = "theme_color_source"
        private const val KEY_THEME_SEED_COLOR = "theme_seed_color"
        private const val KEY_KERNEL_MANIFEST_URL = "kernel_manifest_url"
        private const val PREFIX_PKVM_PATCH = "pkvm_patch:"
    }
}
