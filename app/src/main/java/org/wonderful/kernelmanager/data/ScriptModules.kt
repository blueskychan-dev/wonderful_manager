package org.wonderful.kernelmanager.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.wonderful.kernelmanager.root.RootShell
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class AuditSeverity(val label: String) {
    CRITICAL("Critical"),
    WARNING("Warning"),
    INFO("Tuning"),
}

data class ScriptAuditFinding(
    val lineNumber: Int,
    val severity: AuditSeverity,
    val category: String,
    val detail: String,
    val snippet: String,
)

data class ScriptAuditReport(
    val sha256: String,
    val lineCount: Int,
    val findings: List<ScriptAuditFinding>,
    val criticalCount: Int,
    val warningCount: Int,
    val tuningCount: Int,
) {
    val hasCritical: Boolean get() = criticalCount > 0
    val hasWarnings: Boolean get() = warningCount > 0 || criticalCount > 0
    val summaryLabel: String
        get() = when {
            criticalCount > 0 -> "High risk · $criticalCount critical, $warningCount warning(s)"
            warningCount > 0 -> "Review carefully · $warningCount warning(s)"
            tuningCount > 0 -> "Standard tuning · $tuningCount detected tweak(s)"
            else -> "No flagged patterns · review script before running"
        }
}

enum class ScriptSourceType(val key: String, val label: String) {
    RAW("raw", "Manual / Raw text"),
    LOCAL_FILE("file", "Local file"),
    URL("url", "Remote URL / Git");

    companion object {
        fun fromKey(key: String?): ScriptSourceType =
            entries.find { it.key == key } ?: RAW
    }
}

data class ScriptModule(
    val id: String,
    val name: String,
    val author: String,
    val version: String,
    val description: String,
    val sourceType: ScriptSourceType,
    val sourceLocation: String,
    val script: String,
    val sha256: String,
    val enabledOnBoot: Boolean = false,
    val lastSyncedAt: String? = null,
    val lastRunAt: String? = null,
    val lastRunOk: Boolean? = null,
    val lastRunOutput: String? = null,
)

data class ScriptMetadataHeader(
    val name: String?,
    val author: String?,
    val version: String?,
    val description: String?,
)

/**
 * Static safety auditor for user and remote shell scripts.
 *
 * Flags destructive commands, remote code execution, obfuscation, credential/data
 * access, security tampering, and external boot persistence — while also listing
 * recognized kernel tuning writes so the user sees what a script actually touches.
 */
object ScriptAuditor {
    private data class Rule(
        val severity: AuditSeverity,
        val category: String,
        val detail: String,
        val pattern: Regex,
    )

    private val rules = listOf(
        // CRITICAL: destructive storage / partition / system wipe
        Rule(
            AuditSeverity.CRITICAL,
            "Partition / raw disk write",
            "Writes directly to raw block devices or partitions (can brick device or wipe data)",
            Regex("""\bdd\b.*\bof\s*=\s*/dev/|\b(mkfs|mke2fs|wipefs|fdisk|sgdisk|parted|blkdiscard)\b|>\s*/dev/block/"""),
        ),
        Rule(
            AuditSeverity.CRITICAL,
            "Recursive destructive delete",
            "Recursive deletion targeting root, system, data, or storage paths",
            Regex("""\brm\s+-[a-zA-Z]*[rf][a-zA-Z]*\s+(/($|\s)|/data\b|/system\b|/vendor\b|/sdcard\b|/storage\b|/mnt\b|\${'$'}HOME\b|\*)"""),
        ),
        Rule(
            AuditSeverity.CRITICAL,
            "Remote code execution / pipe to shell",
            "Downloads remote payload and pipes or executes it directly in a shell",
            Regex("""(\bcurl\b|\bwget\b|\bnc\b|\bnetcat\b|\bfetch\b).*(\|\s*(sh|bash|ash|su)\b|>\s*\S+\s*&&.*\b(sh|chmod\s+\+x))"""),
        ),
        Rule(
            AuditSeverity.CRITICAL,
            "Obfuscated / encoded execution",
            "Decodes or evaluates obfuscated commands at runtime (common malware pattern)",
            Regex("""\bbase64\b.*(-d|--decode).*(\|\s*(sh|bash|su)|eval)|\beval\s+["'$`]|\\x[0-9a-fA-F]{2}\\x[0-9a-fA-F]{2}\\x[0-9a-fA-F]{2}|\bxxd\s+-r\b"""),
        ),
        Rule(
            AuditSeverity.CRITICAL,
            "External root persistence",
            "Writes outside the manager into Magisk/KernelSU boot hooks or system init",
            Regex("""/data/adb/(service\.d|post-fs-data\.d|modules|ksu|magisk|ap)/|/system/etc/init|/vendor/etc/init"""),
        ),
        Rule(
            AuditSeverity.CRITICAL,
            "Sensitive user data access",
            "Accesses app private data, credentials, accounts, Wi-Fi keys, or lockscreen DB",
            Regex("""/data/(data|user|user_de|misc/wifi|system/users)/|accounts\.db|locksettings\.db|WifiConfigStore"""),
        ),

        // WARNING: network, security policy, package manager, binary exec
        Rule(
            AuditSeverity.WARNING,
            "Network access",
            "Makes outbound network requests or opens sockets (could exfiltrate data or fetch untrusted code)",
            Regex("""\b(curl|wget|nc|ncat|netcat|telnet|ssh|scp|ftp|ping|socat)\b|/dev/tcp/"""),
        ),
        Rule(
            AuditSeverity.WARNING,
            "SELinux / security modification",
            "Disables SELinux enforcement, alters SEPolicy, or relaxes file permissions globally",
            Regex("""\bsetenforce\s+0\b|/sys/fs/selinux/enforce|\b(magiskpolicy|supolicy|ksud\s+sepolicy)\b|\bchmod\s+(-R\s+)?0?777\b"""),
        ),
        Rule(
            AuditSeverity.WARNING,
            "Package / app modification",
            "Installs, uninstalls, disables, or grants permissions to Android packages",
            Regex("""\b(pm\s+(install|uninstall|disable|grant|revoke)|appops\s+set|cmd\s+package\s+(install|uninstall))\b"""),
        ),
        Rule(
            AuditSeverity.WARNING,
            "System partition / mount / hosts change",
            "Remounts read-only partitions, edits hosts/firewall, or modifies boot properties",
            Regex("""\bmount\b.*remount,rw|\b(iptables|ip6tables|nft)\b|/etc/hosts\b|\bresetprop\b|\bmagiskboot\b"""),
        ),
        Rule(
            AuditSeverity.WARNING,
            "Power / reboot command",
            "Reboots, shuts down, or enters bootloader/recovery",
            Regex("""\b(reboot|svc\s+power\s+reboot|setprop\s+sys\.powerctl)\b"""),
        ),
        Rule(
            AuditSeverity.WARNING,
            "Personal media / clipboard / dumpsys read",
            "Reads external storage files or system service dumps",
            Regex("""/sdcard/(DCIM|Pictures|Download|Documents)|\b(dumpsys|content\s+query)\b"""),
        ),

        // INFO: expected kernel / Android tuning
        Rule(
            AuditSeverity.INFO,
            "CPU / GPU / Devfreq tuning",
            "Adjusts CPU clusters, governors, GPU, or SoC bus sysfs nodes",
            Regex("""/sys/devices/system/cpu/|/sys/class/kgsl/|/sys/class/devfreq/|/sys/devices/platform/[^/\s]*mali"""),
        ),
        Rule(
            AuditSeverity.INFO,
            "Memory / I/O / Network sysctl",
            "Tunes VM, ZRAM, MGLRU, block storage, or TCP kernel parameters",
            Regex("""/proc/sys/(vm|net|kernel)/|/sys/block/|/sys/kernel/mm/|/sys/module/|\bsysctl\s+-w\b"""),
        ),
        Rule(
            AuditSeverity.INFO,
            "Android runtime tuning",
            "Updates Android device_config or settings values",
            Regex("""\b(device_config|settings\s+put)\b"""),
        ),
    )

    fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun parseMetadata(script: String): ScriptMetadataHeader {
        var name: String? = null
        var author: String? = null
        var version: String? = null
        var desc: String? = null
        for (rawLine in script.lineSequence().take(40)) {
            val line = rawLine.trim()
            if (!line.startsWith("#")) continue
            val body = line.removePrefix("#").trim()
            when {
                body.startsWith("@name", ignoreCase = true) ->
                    name = body.substringAfter(' ', "").trim().takeIf { it.isNotEmpty() }
                body.startsWith("@author", ignoreCase = true) ->
                    author = body.substringAfter(' ', "").trim().takeIf { it.isNotEmpty() }
                body.startsWith("@version", ignoreCase = true) ->
                    version = body.substringAfter(' ', "").trim().takeIf { it.isNotEmpty() }
                body.startsWith("@description", ignoreCase = true) ->
                    desc = body.substringAfter(' ', "").trim().takeIf { it.isNotEmpty() }
                body.startsWith("@desc", ignoreCase = true) ->
                    desc = body.substringAfter(' ', "").trim().takeIf { it.isNotEmpty() }
            }
        }
        return ScriptMetadataHeader(name, author, version, desc)
    }

    fun audit(script: String): ScriptAuditReport {
        val lines = script.lines()
        val findings = mutableListOf<ScriptAuditFinding>()
        val seenKeys = HashSet<String>()

        lines.forEachIndexed { idx, rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEachIndexed
            // Strip inline comments only outside quotes (simple heuristic: keep full line for safety!)
            for (rule in rules) {
                if (rule.pattern.containsMatchIn(trimmed)) {
                    // Deduplicate INFO tuning lines by category so 50 echo /sys/... lines stay concise
                    if (rule.severity == AuditSeverity.INFO) {
                        val key = "INFO:${rule.category}"
                        if (!seenKeys.add(key)) continue
                    }
                    findings += ScriptAuditFinding(
                        lineNumber = idx + 1,
                        severity = rule.severity,
                        category = rule.category,
                        detail = rule.detail,
                        snippet = trimmed.take(120),
                    )
                }
            }
        }

        // Flag huge single-line blobs (often minified or obfuscated payloads)
        lines.forEachIndexed { idx, rawLine ->
            val trimmed = rawLine.trim()
            if (!trimmed.startsWith("#") && trimmed.length > 400) {
                findings += ScriptAuditFinding(
                    lineNumber = idx + 1,
                    severity = AuditSeverity.WARNING,
                    category = "Long obfuscated line",
                    detail = "Line is ${trimmed.length} characters long; inspect carefully for hidden payloads",
                    snippet = trimmed.take(100) + "...",
                )
            }
        }

        val sorted = findings.sortedWith(compareBy<ScriptAuditFinding> { it.severity.ordinal }.thenBy { it.lineNumber })
        return ScriptAuditReport(
            sha256 = sha256Hex(script),
            lineCount = lines.size,
            findings = sorted,
            criticalCount = sorted.count { it.severity == AuditSeverity.CRITICAL },
            warningCount = sorted.count { it.severity == AuditSeverity.WARNING },
            tuningCount = sorted.count { it.severity == AuditSeverity.INFO },
        )
    }

    /**
     * Normalizes GitHub/GitLab blob URLs to raw text endpoints so users can paste
     * standard repository file URLs directly. Enforces HTTPS only.
     */
    fun normalizeRemoteUrl(input: String): Result<String> = runCatching {
        val trimmed = input.trim()
        require(trimmed.startsWith("https://", ignoreCase = true)) {
            "Only HTTPS URLs are allowed for remote script sync"
        }
        val ghBlob = Regex("""^https://github\.com/([^/]+)/([^/]+)/blob/(.+)$""")
        ghBlob.matchEntire(trimmed)?.let { m ->
            return@runCatching "https://raw.githubusercontent.com/${m.groupValues[1]}/${m.groupValues[2]}/${m.groupValues[3]}"
        }
        val glBlob = Regex("""^https://gitlab\.com/(.+)/-/blob/(.+)$""")
        glBlob.matchEntire(trimmed)?.let { m ->
            return@runCatching "https://gitlab.com/${m.groupValues[1]}/-/raw/${m.groupValues[2]}"
        }
        trimmed
    }

    suspend fun fetchRemoteText(rawUrl: String, maxBytes: Int = 512 * 1024): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = normalizeRemoteUrl(rawUrl).getOrThrow()
                val conn = (URL(normalized).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "WonderfulKernelManager/1.0")
                }
                try {
                    val code = conn.responseCode
                    require(code in 200..299) { "HTTP $code from $normalized" }
                    val bytes = conn.inputStream.use { input ->
                        val buf = ByteArray(maxBytes + 1)
                        var total = 0
                        while (total < buf.size) {
                            val r = input.read(buf, total, buf.size - total)
                            if (r <= 0) break
                            total += r
                        }
                        require(total <= maxBytes) { "Remote file exceeds ${maxBytes / 1024} KB safety limit" }
                        buf.copyOf(total)
                    }
                    val text = bytes.toString(Charsets.UTF_8)
                    require(text.isNotBlank()) { "Remote file is empty" }
                    normalized to text
                } finally {
                    conn.disconnect()
                }
            }
        }
}

/**
 * Stores toggleable script modules in app-private storage (`filesDir/script_modules.json`)
 * and runs them safely with SHA-256 verification and captured stdout/stderr.
 */
class ScriptModuleStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "script_modules.json")

    fun listModules(): List<ScriptModule> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ScriptModule(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            name = o.optString("name", "Untitled module"),
                            author = o.optString("author", "Unknown"),
                            version = o.optString("version", "1.0"),
                            description = o.optString("description", ""),
                            sourceType = ScriptSourceType.fromKey(o.optString("sourceType")),
                            sourceLocation = o.optString("sourceLocation", ""),
                            script = o.optString("script", ""),
                            sha256 = o.optString("sha256", ""),
                            enabledOnBoot = o.optBoolean("enabledOnBoot", false),
                            lastSyncedAt = o.optString("lastSyncedAt", "").takeIf { it.isNotBlank() },
                            lastRunAt = o.optString("lastRunAt", "").takeIf { it.isNotBlank() },
                            lastRunOk = if (o.has("lastRunOk")) o.optBoolean("lastRunOk") else null,
                            lastRunOutput = o.optString("lastRunOutput", "").takeIf { it.isNotBlank() },
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveModules(modules: List<ScriptModule>) {
        val arr = JSONArray()
        for (m in modules) {
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("author", m.author)
                    put("version", m.version)
                    put("description", m.description)
                    put("sourceType", m.sourceType.key)
                    put("sourceLocation", m.sourceLocation)
                    put("script", m.script)
                    put("sha256", m.sha256)
                    put("enabledOnBoot", m.enabledOnBoot)
                    m.lastSyncedAt?.let { put("lastSyncedAt", it) }
                    m.lastRunAt?.let { put("lastRunAt", it) }
                    m.lastRunOk?.let { put("lastRunOk", it) }
                    m.lastRunOutput?.let { put("lastRunOutput", it) }
                }
            )
        }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(arr.toString(2), Charsets.UTF_8)
        tmp.renameTo(file)
    }

    fun upsert(module: ScriptModule): List<ScriptModule> {
        val current = listModules().toMutableList()
        val idx = current.indexOfFirst { it.id == module.id }
        if (idx >= 0) current[idx] = module else current.add(0, module)
        saveModules(current)
        return current
    }

    fun delete(id: String): List<ScriptModule> {
        val updated = listModules().filterNot { it.id == id }
        saveModules(updated)
        return updated
    }

    fun setEnabledOnBoot(id: String, enabled: Boolean): List<ScriptModule> {
        val updated = listModules().map {
            if (it.id == id) it.copy(enabledOnBoot = enabled) else it
        }
        saveModules(updated)
        return updated
    }

    fun hasEnabledBootModules(): Boolean = listModules().any { it.enabledOnBoot }

    /**
     * Executes a stored script module via root shell after verifying its SHA-256 matches
     * what the user approved.
     */
    suspend fun executeModule(context: Context, module: ScriptModule): Pair<Boolean, String> =
        withContext(Dispatchers.IO) {
            if (!RootShell.isRootAvailable) {
                return@withContext false to "Root access required"
            }
            val actualHash = ScriptAuditor.sha256Hex(module.script)
            if (module.sha256.isNotBlank() && actualHash != module.sha256) {
                return@withContext false to "Integrity check failed (script SHA-256 mismatch)"
            }
            val tempFile = File(context.cacheDir, "wm_mod_${module.id.take(8)}.sh")
            try {
                tempFile.writeText(module.script.replace("\r\n", "\n"), Charsets.UTF_8)
                val qPath = RootShell.shellQuote(tempFile.absolutePath)
                val res = RootShell.exec("sh $qPath 2>&1")
                val out = res.stdout.trim().take(2000).ifBlank {
                    if (res.ok) "Completed (exit 0)" else "Exited with code ${res.exitCode}"
                }
                val now = utcTimestamp()
                val updated = listModules().map {
                    if (it.id == module.id) {
                        it.copy(lastRunAt = now, lastRunOk = res.ok, lastRunOutput = out)
                    } else {
                        it
                    }
                }
                saveModules(updated)
                res.ok to out
            } finally {
                runCatching { tempFile.delete() }
            }
        }

    companion object {
        fun utcTimestamp(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("UTC")
            return fmt.format(Date())
        }
    }
}
