package org.wonderful.kernelmanager.root

import android.content.Context
import java.io.File

/**
 * Root-only client for Wonderful Kernel's prctl(0x574E4446) supercall via the
 * bundled 2 KB static ARM64 helper (`libwonderful_ctl.so`).
 *
 * Non-root apps receive standard `-EINVAL` from the kernel and see zero files
 * in /sys or /proc.
 */
object WonderfulCtl {
    const val VOLT_PREFIX = "wonderful:volt:"
    const val FV_PREFIX = "wonderful:fv:"

    @Volatile
    private var binaryPath: String? = null

    @Volatile
    var magiskbootPath: String? = null
        private set

    fun init(context: Context) {
        val dir = context.applicationInfo.nativeLibraryDir ?: return
        val f = File(dir, "libwonderful_ctl.so")
        binaryPath = if (f.exists()) f.absolutePath else null
        val mb = File(dir, "libmagiskboot.so")
        magiskbootPath = if (mb.exists()) mb.absolutePath else null
    }

    private suspend fun run(vararg args: String): ShellResult? {
        if (!RootShell.isRootAvailable) return null
        val bin = binaryPath ?: return null
        val cmd = buildString {
            append(RootShell.shellQuote(bin))
            for (a in args) {
                append(' ')
                append(RootShell.shellQuote(a))
            }
        }
        return RootShell.exec(cmd)
    }

    suspend fun ping(): Boolean {
        val res = run("ping") ?: return false
        return res.ok && res.stdout.trim() == "ok"
    }

    suspend fun readBuildInfo(): String? {
        val res = run("build-info") ?: return null
        return if (res.ok && res.stdout.isNotBlank()) res.stdout else null
    }

    suspend fun listVoltageDomains(): List<String> {
        val res = run("volt-list") ?: return emptyList()
        if (!res.ok || res.stdout.isBlank()) return emptyList()
        return res.stdout.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    }

    suspend fun getAllVoltageMargins(): Map<String, Int> {
        val res = run("volt-get-all") ?: return emptyMap()
        if (!res.ok || res.stdout.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, Int>()
        for (line in res.stdout.lineSequence()) {
            val idx = line.indexOf('=')
            if (idx <= 0) continue
            val k = line.substring(0, idx).trim()
            val v = line.substring(idx + 1).trim().toIntOrNull() ?: continue
            out[k] = v
        }
        return out
    }

    suspend fun setVoltageMargin(domain: String, uv: Int): Pair<Boolean, Int> {
        val res = run("volt-set", domain, uv.toString()) ?: return false to uv
        if (!res.ok) return false to uv
        val actual = res.stdout.trim().toIntOrNull() ?: uv
        return true to actual
    }

    suspend fun readFvTable(domain: String): String? {
        val res = run("fv-table", domain) ?: return null
        return if (res.ok && res.stdout.isNotBlank()) res.stdout else null
    }

    fun isSupercallVoltPath(path: String): Boolean = path.startsWith(VOLT_PREFIX)
    fun domainFromVoltPath(path: String): String = path.removePrefix(VOLT_PREFIX)
    fun isSupercallFvPath(path: String): Boolean = path.startsWith(FV_PREFIX)
    fun domainFromFvPath(path: String): String = path.removePrefix(FV_PREFIX)
}
