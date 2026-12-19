package org.wonderful.kernelmanager.data

import android.os.Build
import org.json.JSONObject
import org.wonderful.kernelmanager.hardware.HardwareProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class ProfileImportPreview(
    val sourceDeviceModel: String,
    val sourceCodename: String,
    val sourceSocFamily: String,
    val exportedAt: String,
    val activeProfile: String,
    val applyOnBoot: Boolean,
    val applyVoltageOnBoot: Boolean,
    val bootDelaySeconds: Int,
    val zramAlgo: String?,
    val zramSizeMb: Int = -1,
    val sysfsTweaks: Map<String, String>,
    val voltageMargins: Map<String, Int>,
    val deviceMismatch: Boolean,
    val sourceOrigin: String = "Local file",
    val author: String? = null,
    val notes: String? = null,
    val warnings: List<String> = emptyList(),
)

object ProfileTransfer {
    private const val SCHEMA = "wonderful-manager-profile"
    private const val FORMAT_VERSION = 2
    private const val MIN_UV = -100000
    private const val MAX_UV = 50000
    private const val STEP_UV = 6250

    fun exportToJson(
        store: SettingsStore,
        hw: HardwareProfile?,
        author: String? = null,
        notes: String? = null,
    ): String {
        val root = JSONObject()
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        root.put("schema", SCHEMA)
        root.put("version", FORMAT_VERSION)
        root.put("exportedAt", fmt.format(Date()))
        root.put("deviceModel", hw?.deviceModel ?: Build.MODEL)
        root.put("deviceCodename", hw?.deviceCodename ?: Build.DEVICE)
        root.put("socFamily", hw?.socFamily?.name ?: "GENERIC")
        author?.trim()?.takeIf { it.isNotEmpty() }?.let { root.put("author", it) }
        notes?.trim()?.takeIf { it.isNotEmpty() }?.let { root.put("notes", it) }
        root.put("activeProfile", store.activeProfile)
        root.put("applyOnBoot", store.applyOnBoot)
        root.put("applyVoltageOnBoot", store.applyVoltageOnBoot)
        root.put("bootDelaySeconds", store.bootDelaySeconds)
        store.savedZramAlgo?.let { root.put("zramAlgo", it) }
        if (store.savedZramSizeMb >= 0) {
            root.put("zramSizeMb", store.savedZramSizeMb)
        }

        val sysfsObj = JSONObject()
        for ((k, v) in store.getSavedSysfsTweaks()) {
            sysfsObj.put(k, v)
        }
        root.put("sysfsTweaks", sysfsObj)

        val uvObj = JSONObject()
        for ((k, v) in store.getSavedVoltageMargins()) {
            uvObj.put(k, v)
        }
        root.put("voltageMargins", uvObj)

        return root.toString(2)
    }

    fun parseImportJson(
        raw: String,
        currentHw: HardwareProfile?,
        sourceOrigin: String = "Local file",
    ): Result<ProfileImportPreview> = runCatching {
        val root = JSONObject(raw)
        val schema = root.optString("schema")
        require(schema == SCHEMA) { "Unrecognized file format (expected $SCHEMA)" }
        val ver = root.optInt("version", 0)
        require(ver in 1..FORMAT_VERSION) { "Unsupported profile version: $ver" }

        val srcModel = root.optString("deviceModel", "Unknown")
        val srcCodename = root.optString("deviceCodename", "unknown")
        val srcSoc = root.optString("socFamily", "GENERIC")
        val exportedAt = root.optString("exportedAt", "")
        val author = root.optString("author", "").trim().takeIf { it.isNotEmpty() }
        val notes = root.optString("notes", "").trim().takeIf { it.isNotEmpty() }
        val activeProfile = root.optString("activeProfile", "Balanced")
        val applyOnBoot = root.optBoolean("applyOnBoot", false)
        val applyUvOnBoot = root.optBoolean("applyVoltageOnBoot", false)
        val delaySec = root.optInt("bootDelaySeconds", 15).coerceIn(5, 90)
        val zramAlgo = root.optString("zramAlgo", "").takeIf { it.isNotBlank() }
        val zramSizeMb = if (root.has("zramSizeMb")) {
            root.optInt("zramSizeMb", -1).coerceIn(0, 16384)
        } else {
            -1
        }

        val warnings = mutableListOf<String>()
        var rejectedPaths = 0
        val sysfsMap = LinkedHashMap<String, String>()
        root.optJSONObject("sysfsTweaks")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val path = keys.next()
                if (isAllowedSysfsPath(path)) {
                    val value = obj.optString(path, "").trim()
                    if (value.isNotEmpty() && value.length <= 128 && '\n' !in value) {
                        if (path == "/sys/fs/selinux/enforce" && value == "0") {
                            warnings += "Attempts to set SELinux to Permissive (/sys/fs/selinux/enforce=0)"
                        } else if ("thermal" in path.lowercase() && value == "0") {
                            warnings += "Modifies thermal throttling path: $path=$value"
                        } else if ("bypass_charging" in path || "input_suspend" in path) {
                            warnings += "Modifies charging state: $path=$value"
                        }
                        sysfsMap[path] = value
                    }
                } else {
                    rejectedPaths++
                }
            }
        }
        if (rejectedPaths > 0) {
            warnings += "Blocked $rejectedPaths disallowed path(s) outside /sys/ and /proc/sys/"
        }

        val uvMap = LinkedHashMap<String, Int>()
        root.optJSONObject("voltageMargins")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val path = keys.next()
                if (path.startsWith("wonderful:volt:") ||
                    path.startsWith("/sys/kernel/wonderful/volt_margin/") ||
                    path.startsWith("/sys/power/percent_margin/")
                ) {
                    val rawUv = obj.optInt(path, 0).coerceIn(MIN_UV, MAX_UV)
                    val snapped = if (rawUv == 0) 0 else ((rawUv.toFloat() / STEP_UV).roundToInt() * STEP_UV)
                    if (snapped != 0) {
                        uvMap[path] = snapped
                    }
                }
            }
        }
        if (uvMap.isNotEmpty()) {
            warnings += "Contains ${uvMap.size} voltage margin override(s). Verify stability on your silicon."
        }

        val mismatch = currentHw != null &&
            (srcCodename != currentHw.deviceCodename || srcSoc != currentHw.socFamily.name)

        ProfileImportPreview(
            sourceDeviceModel = srcModel,
            sourceCodename = srcCodename,
            sourceSocFamily = srcSoc,
            exportedAt = exportedAt,
            activeProfile = activeProfile,
            applyOnBoot = applyOnBoot,
            applyVoltageOnBoot = applyUvOnBoot,
            bootDelaySeconds = delaySec,
            zramAlgo = zramAlgo,
            zramSizeMb = zramSizeMb,
            sysfsTweaks = sysfsMap,
            voltageMargins = uvMap,
            deviceMismatch = mismatch,
            sourceOrigin = sourceOrigin,
            author = author,
            notes = notes,
            warnings = warnings,
        )
    }

    private fun isAllowedSysfsPath(path: String): Boolean {
        if (".." in path || path.length > 256) return false
        return path.startsWith("/sys/") || path.startsWith("/proc/sys/")
    }
}
