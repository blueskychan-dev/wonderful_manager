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
 * Persistent root shell backed by a single interactive `su` session.
 *
 * Uses POSIX/mksh shell built-ins (`read -r`, `echo`, `[ -e ]`) instead of
 * spawning external `cat` / `printf` binaries on every sysfs node, cutting
 * polling and tuning latency by >20x.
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

    suspend fun execLocal(vararg args: String): ShellResult = withContext(Dispatchers.IO) {
        try {
            val pb = ProcessBuilder(*args)
            pb.redirectErrorStream(true)
            val p = pb.start()
            val out = p.inputStream.bufferedReader().use { it.readText().trim() }
            val code = p.waitFor()
            ShellResult(code, out)
        } catch (_: Throwable) {
            ShellResult(-1, "")
        }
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
                // Use shell built-in `echo` so no external `printf` binary is forked.
                w.write("_wm_rc=\$?; echo ''; echo '$token:'\"\$_wm_rc\"")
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

    suspend fun readFile(path: String): String? = withContext(Dispatchers.IO) {
        try {
            val f = File(path)
            if (f.canRead()) {
                return@withContext f.readText().trim()
            }
        } catch (_: Throwable) {
        }
        if (!isRootAvailable) return@withContext null
        val res = exec("cat ${shellQuote(path)} 2>/dev/null")
        if (res.ok) res.stdout.trim() else null
    }

    /**
     * Batch-reads sysfs/proc files in a single root shell round-trip.
     * Single-line files use built-in `IFS= read -r` + `echo` (zero subprocess forks!).
     * Paths in [multilinePaths] use `cat` so multi-line proc files stay intact.
     */
    suspend fun readFiles(
        paths: List<String>,
        multilinePaths: Set<String> = DEFAULT_MULTILINE_PATHS,
    ): Map<String, String> = withContext(Dispatchers.IO) {
        if (paths.isEmpty()) return@withContext emptyMap()
        if (!isRootAvailable) {
            val map = LinkedHashMap<String, String>(paths.size)
            for (p in paths) {
                runCatching {
                    val f = File(p)
                    if (f.canRead()) {
                        map[p] = f.readText().trim()
                    }
                }
            }
            return@withContext map
        }

        val sep = "__WM_FSEP__"
        val sb = StringBuilder(paths.size * 72)
        for (p in paths) {
            val q = shellQuote(p)
            if (p in multilinePaths) {
                sb.append("if [ -r ").append(q).append(" ]; then echo ")
                    .append(shellQuote("$sep$p"))
                    .append("; cat ").append(q).append(" 2>/dev/null; echo ''; fi\n")
            } else if (p.startsWith("/proc/sys/")) {
                // Linux proc_dointvec rejects 1-byte reads after ppos > 0, so mksh's
                // `read -r` truncates numbers to 1 digit! mksh's `$(<file)` reads in a
                // single buffered read with zero forks, with `cat` fallback for ash/dash.
                sb.append("if [ -r ").append(q).append(" ]; then _v=$(<").append(q)
                    .append(") 2>/dev/null; [ -z \"\$_v\" ] && _v=$(cat ").append(q)
                    .append(" 2>/dev/null); echo ").append(shellQuote("$sep$p"))
                    .append("; echo \"V:\$_v\"; fi\n")
            } else {
                // Zero-fork built-in read; prefix with "V:" so values starting with '-' never confuse `echo`.
                sb.append("if [ -r ").append(q).append(" ]; then _v=''; IFS= read -r _v < ")
                    .append(q).append(" 2>/dev/null; echo ").append(shellQuote("$sep$p"))
                    .append("; echo \"V:\$_v\"; fi\n")
            }
        }
        val res = exec(sb.toString())
        if (res.stdout.isEmpty()) return@withContext emptyMap()

        val map = LinkedHashMap<String, String>(paths.size)
        var currentKey: String? = null
        var isSingleLine = false
        val buf = StringBuilder()

        fun flushCurrent() {
            val key = currentKey ?: return
            val value = buf.toString().trim()
            if (value.isNotEmpty()) {
                map[key] = value
            }
        }

        for (line in res.stdout.lineSequence()) {
            if (line.startsWith(sep)) {
                flushCurrent()
                currentKey = line.removePrefix(sep)
                isSingleLine = currentKey !in multilinePaths
                buf.setLength(0)
            } else if (currentKey != null) {
                val cleaned = if (isSingleLine && line.startsWith("V:")) line.substring(2) else line
                if (buf.isNotEmpty()) buf.append('\n')
                buf.append(cleaned)
            }
        }
        flushCurrent()
        map
    }

    /**
     * Checks existence of many paths in a single zero-fork shell round-trip.
     */
    suspend fun existsAll(paths: List<String>): Set<String> = withContext(Dispatchers.IO) {
        if (paths.isEmpty()) return@withContext emptySet()
        if (!isRootAvailable) {
            return@withContext paths.filterTo(LinkedHashSet()) {
                runCatching { File(it).exists() }.getOrDefault(false)
            }
        }
        val sb = StringBuilder(paths.size * 48)
        for (p in paths) {
            val q = shellQuote(p)
            sb.append("[ -e ").append(q).append(" ] && echo ").append(q).append('\n')
        }
        val res = exec(sb.toString())
        if (res.stdout.isBlank()) return@withContext emptySet()
        res.stdout.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toCollection(LinkedHashSet())
    }

    suspend fun exists(path: String): Boolean = withContext(Dispatchers.IO) {
        if (runCatching { File(path).exists() }.getOrDefault(false)) return@withContext true
        if (!isRootAvailable) return@withContext false
        exec("[ -e ${shellQuote(path)} ]").ok
    }

    suspend fun listDir(path: String): List<String> = withContext(Dispatchers.IO) {
        if (!isRootAvailable) {
            return@withContext runCatching {
                File(path).list()?.toList().orEmpty()
            }.getOrDefault(emptyList())
        }
        val res = exec("ls -1 ${shellQuote(path)} 2>/dev/null")
        if (!res.ok || res.stdout.isBlank()) return@withContext emptyList()
        res.stdout.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    }

    /**
     * Writes a sysfs or `/proc/sys/` node with minimal overhead.
     * Falls back to `sysctl -w` for `/proc/sys/` paths and `chmod 0644` if needed.
     */
    suspend fun writeFile(path: String, value: String): Boolean =
        writeAndReadFile(path, value).first

    /**
     * Writes a sysfs / procctl node and reads back its new single-line value in
     * one shell round-trip. For `/proc/sys/` nodes, automatically falls back to
     * `sysctl -w` if direct redirection fails or does not take effect.
     */
    suspend fun writeAndReadFile(path: String, value: String): Pair<Boolean, String?> {
        if (!isRootAvailable) return false to null
        val qPath = shellQuote(path)
        val writeExpr = if (value.startsWith("-")) {
            "printf '%s' ${shellQuote(value)} > $qPath"
        } else {
            "echo ${shellQuote(value)} > $qPath"
        }
        val sysctlFallback = if (path.startsWith("/proc/sys/")) {
            val key = path.removePrefix("/proc/sys/").replace('/', '.')
            "sysctl -w ${shellQuote("$key=$value")} >/dev/null 2>&1"
        } else {
            null
        }
        val attemptChain = buildString {
            append("(($writeExpr) 2>/dev/null")
            if (sysctlFallback != null) {
                append(" || $sysctlFallback")
            }
            append(" || { chmod 0644 $qPath 2>/dev/null; $writeExpr; })")
        }
        val cmd = if (sysctlFallback != null) {
            """
            _ok=0
            $attemptChain && _ok=1
            _v=$(<$qPath) 2>/dev/null; [ -z "${'$'}_v" ] && _v=$(cat $qPath 2>/dev/null)
            if [ "${'$'}_v" != ${shellQuote(value)} ]; then
              $sysctlFallback && _ok=1
              _v=$(<$qPath) 2>/dev/null; [ -z "${'$'}_v" ] && _v=$(cat $qPath 2>/dev/null)
            fi
            echo "V:${'$'}_v"
            [ "${'$'}_ok" = "1" ]
            """.trimIndent()
        } else {
            "$attemptChain && { _v=''; IFS= read -r _v < $qPath 2>/dev/null; echo \"V:\$_v\"; }"
        }
        val res = exec(cmd)
        val line = res.stdout.lineSequence().lastOrNull { it.startsWith("V:") }?.substring(2)?.trim()
        return res.ok to line
    }

    fun shellQuote(arg: String): String = "'" + arg.replace("'", "'\\''") + "'"

    private val DEFAULT_MULTILINE_PATHS = setOf(
        "/proc/meminfo",
        "/proc/stat",
        "/proc/cpuinfo",
        "/proc/version",
    )
}
