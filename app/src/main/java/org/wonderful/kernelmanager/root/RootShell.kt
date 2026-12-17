package org.wonderful.kernelmanager.root

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
) {
    val ok: Boolean get() = exitCode == 0
}

/**
 * Persistent root shell backed by `su`. Keeping a single session alive avoids
 * spawning dozens of su processes every time the dashboard polls sysfs.
 */
object RootShell {
    private val mutex = Mutex()
    private val seq = AtomicLong(0)

    private var process: Process? = null
    private var stdin: BufferedWriter? = null
    private var stdout: BufferedReader? = null

    @Volatile
    var isRootAvailable: Boolean = false
        private set

    private fun ensureSession(): Boolean {
        val proc = process
        if (proc != null && proc.isAlive && stdin != null && stdout != null) {
            return true
        }
        closeQuietly()
        return try {
            val pb = ProcessBuilder("su")
            pb.redirectErrorStream(true)
            val started = pb.start()
            process = started
            stdin = BufferedWriter(OutputStreamWriter(started.outputStream))
            stdout = BufferedReader(InputStreamReader(started.inputStream))
            true
        } catch (_: Throwable) {
            closeQuietly()
            false
        }
    }

    private fun closeQuietly() {
        runCatching { stdin?.close() }
        runCatching { stdout?.close() }
        runCatching { process?.destroy() }
        stdin = null
        stdout = null
        process = null
    }

    suspend fun probeRoot(): Boolean {
        val res = exec("id -u")
        val rooted = res.ok && res.stdout.trim() == "0"
        isRootAvailable = rooted
        return rooted
    }

    suspend fun exec(command: String): ShellResult = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!ensureSession()) {
                return@withContext ShellResult(-1, "")
            }
            val token = "__WM_END_${seq.incrementAndGet()}__"
            try {
                val w = stdin ?: return@withContext ShellResult(-1, "")
                val r = stdout ?: return@withContext ShellResult(-1, "")
                w.write(command)
                w.newLine()
                w.write("printf '\\n%s:%d\\n' '$token' \$?")
                w.newLine()
                w.flush()

                val out = StringBuilder()
                var exitCode = -1
                while (true) {
                    val line = r.readLine()
                    if (line == null) {
                        closeQuietly()
                        break
                    }
                    if (line.startsWith("$token:")) {
                        exitCode = line.substringAfter(':').trim().toIntOrNull() ?: 1
                        break
                    }
                    if (out.isNotEmpty()) out.append('\n')
                    out.append(line)
                }
                ShellResult(exitCode, out.toString().trimEnd())
            } catch (_: Throwable) {
                closeQuietly()
                ShellResult(-1, "")
            }
        }
    }

    /**
     * Read a single file, trying direct Java I/O first for world-readable sysfs
     * nodes and falling back to root when SELinux/DAC denies direct access.
     */
    suspend fun readFile(path: String): String? = withContext(Dispatchers.IO) {
        try {
            val f = File(path)
            if (f.canRead()) {
                return@withContext f.readText().trim()
            }
        } catch (_: Throwable) {
        }
        val res = exec("cat ${shellQuote(path)} 2>/dev/null")
        if (res.ok) res.stdout.trim() else null
    }

    /**
     * Read multiple sysfs paths in a single root shell round-trip.
     */
    suspend fun readFiles(paths: List<String>): Map<String, String> {
        if (paths.isEmpty()) return emptyMap()
        val sep = "__WM_FSEP__"
        val sb = StringBuilder()
        for (p in paths) {
            val q = shellQuote(p)
            sb.append("if [ -r ").append(q).append(" ]; then printf '%s\\n' ")
                .append(shellQuote("$sep$p"))
                .append("; cat ").append(q).append(" 2>/dev/null; printf '\\n'; fi\n")
        }
        val res = exec(sb.toString())
        if (res.stdout.isEmpty()) return emptyMap()

        val map = LinkedHashMap<String, String>(paths.size)
        var currentKey: String? = null
        val buf = StringBuilder()
        for (line in res.stdout.lineSequence()) {
            if (line.startsWith(sep)) {
                currentKey?.let { map[it] = buf.toString().trim() }
                currentKey = line.removePrefix(sep)
                buf.setLength(0)
            } else if (currentKey != null) {
                if (buf.isNotEmpty()) buf.append('\n')
                buf.append(line)
            }
        }
        currentKey?.let { map[it] = buf.toString().trim() }
        return map
    }

    suspend fun exists(path: String): Boolean {
        val f = File(path)
        if (f.exists()) return true
        return exec("[ -e ${shellQuote(path)} ]").ok
    }

    suspend fun listDir(path: String): List<String> {
        val res = exec("ls -1 ${shellQuote(path)} 2>/dev/null")
        if (!res.ok || res.stdout.isBlank()) return emptyList()
        return res.stdout.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    }

    suspend fun writeFile(path: String, value: String): Boolean {
        val qPath = shellQuote(path)
        val qVal = shellQuote(value)
        // Temporarily ensure owner-write on readonly cpufreq/sysfs knobs where needed.
        val res = exec("chmod 0644 $qPath 2>/dev/null; printf '%s' $qVal > $qPath")
        return res.ok
    }

    fun shellQuote(arg: String): String = "'" + arg.replace("'", "'\\''") + "'"
}
