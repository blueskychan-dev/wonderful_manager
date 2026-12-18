package org.wonderful.kernelmanager.data

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.root.RootShell

data class ClusterTimeInState(
    val policyId: Int,
    val label: String,
    /** Pairs of (freqKhz, durationMs) sorted by frequency ascending. */
    val states: List<Pair<Long, Long>>,
) {
    val totalActiveMs: Long get() = states.sumOf { it.second }
}

data class CpuTimeInStateSnapshot(
    val deepSleepMs: Long,
    val uptimeMs: Long,
    val totalElapsedMs: Long,
    val clusters: List<ClusterTimeInState>,
) {
    fun subtract(baseline: CpuTimeInStateSnapshot?): CpuTimeInStateSnapshot {
        if (baseline == null) return this
        val dSleep = (deepSleepMs - baseline.deepSleepMs).coerceAtLeast(0L)
        val dUp = (uptimeMs - baseline.uptimeMs).coerceAtLeast(0L)
        val dTotal = (totalElapsedMs - baseline.totalElapsedMs).coerceAtLeast(dSleep + dUp)
        val baseMap = baseline.clusters.associateBy { it.policyId }
        val diffClusters = clusters.map { c ->
            val bStates = baseMap[c.policyId]?.states?.toMap().orEmpty()
            c.copy(
                states = c.states.map { (freq, ms) ->
                    freq to (ms - (bStates[freq] ?: 0L)).coerceAtLeast(0L)
                },
            )
        }
        return CpuTimeInStateSnapshot(
            deepSleepMs = dSleep,
            uptimeMs = dUp,
            totalElapsedMs = dTotal,
            clusters = diffClusters,
        )
    }
}

data class WakeupSourceEntry(
    val name: String,
    val activeCount: Long,
    val wakeupCount: Long,
    val totalTimeMs: Long,
    val preventSuspendMs: Long,
    val activeNow: Boolean,
)

enum class KernelLogSource(val label: String) {
    DMESG("Kernel (dmesg)"),
    PSTORE("Last Crash (pstore)"),
    LOGCAT("Android (logcat)"),
}

object SystemDiagnostics {
    suspend fun readCpuTimeInState(profile: HardwareProfile): CpuTimeInStateSnapshot = withContext(Dispatchers.IO) {
        val elapsed = SystemClock.elapsedRealtime()
        val uptime = SystemClock.uptimeMillis()
        val deepSleep = (elapsed - uptime).coerceAtLeast(0L)

        val paths = profile.clusters.map { "${it.basePath}/stats/time_in_state" }
        val files = RootShell.readFiles(paths, multilinePaths = paths.toSet())
        val clusters = profile.clusters.mapNotNull { c ->
            val raw = files["${c.basePath}/stats/time_in_state"] ?: return@mapNotNull null
            val entries = raw.lineSequence().mapNotNull line@{ line ->
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size < 2) return@line null
                val freq = parts[0].toLongOrNull() ?: return@line null
                val ticks = parts[1].toLongOrNull() ?: return@line null
                // Linux cpufreq time_in_state reports USER_HZ (10 ms) ticks.
                freq to (ticks * 10L)
            }.sortedBy { it.first }.toList()
            if (entries.isEmpty()) null else ClusterTimeInState(c.policyId, c.label, entries)
        }
        CpuTimeInStateSnapshot(
            deepSleepMs = deepSleep,
            uptimeMs = uptime,
            totalElapsedMs = elapsed,
            clusters = clusters,
        )
    }

    suspend fun readWakeupSources(limit: Int = 25): List<WakeupSourceEntry> = withContext(Dispatchers.IO) {
        if (!RootShell.isRootAvailable) return@withContext emptyList()
        val script = """
            if [ -d /sys/class/wakeup ]; then
              for w in /sys/class/wakeup/wakeup*; do
                [ -r "${'$'}w/name" ] || continue
                IFS= read -r n < "${'$'}w/name" 2>/dev/null || continue
                IFS= read -r ac < "${'$'}w/active_count" 2>/dev/null || ac=0
                IFS= read -r wc < "${'$'}w/wakeup_count" 2>/dev/null || wc=0
                IFS= read -r tt < "${'$'}w/total_time_ms" 2>/dev/null || tt=0
                IFS= read -r ps < "${'$'}w/prevent_suspend_time_ms" 2>/dev/null || ps=0
                IFS= read -r at < "${'$'}w/active_time_ms" 2>/dev/null || at=0
                echo "SYS|${'$'}n|${'$'}ac|${'$'}wc|${'$'}tt|${'$'}ps|${'$'}at"
              done
            elif [ -r /sys/kernel/debug/wakeup_sources ]; then
              tail -n +2 /sys/kernel/debug/wakeup_sources 2>/dev/null | head -n 120 | while IFS= read -r line; do
                echo "DBG|${'$'}line"
              done
            fi
        """.trimIndent()
        val out = RootShell.exec(script).stdout
        val list = mutableListOf<WakeupSourceEntry>()
        for (line in out.lineSequence()) {
            when {
                line.startsWith("SYS|") -> {
                    val p = line.split('|')
                    if (p.size >= 7) {
                        val name = p[1].trim()
                        val ac = p[2].trim().toLongOrNull() ?: 0L
                        val wc = p[3].trim().toLongOrNull() ?: 0L
                        val tt = p[4].trim().toLongOrNull() ?: 0L
                        val ps = p[5].trim().toLongOrNull() ?: 0L
                        val at = p[6].trim().toLongOrNull() ?: 0L
                        if (name.isNotEmpty() && (tt > 0L || ps > 0L || ac > 0L)) {
                            list += WakeupSourceEntry(name, ac, wc, tt, ps, activeNow = at > 0L)
                        }
                    }
                }
                line.startsWith("DBG|") -> {
                    val cols = line.removePrefix("DBG|").trim().split('\t').map { it.trim() }
                    if (cols.size >= 9) {
                        val name = cols[0]
                        val ac = cols[1].toLongOrNull() ?: 0L
                        val wc = cols[3].toLongOrNull() ?: 0L
                        val at = cols[5].toLongOrNull() ?: 0L
                        val tt = cols[6].toLongOrNull() ?: 0L
                        val ps = cols[8].toLongOrNull() ?: 0L
                        if (name.isNotEmpty() && (tt > 0L || ps > 0L || ac > 0L)) {
                            list += WakeupSourceEntry(name, ac, wc, tt, ps, activeNow = at > 0L)
                        }
                    }
                }
            }
        }
        list.sortedWith(
            compareByDescending<WakeupSourceEntry> { it.preventSuspendMs }
                .thenByDescending { it.totalTimeMs }
                .thenByDescending { it.activeCount }
        ).take(limit)
    }

    suspend fun readLogs(source: KernelLogSource, maxLines: Int = 400): String = withContext(Dispatchers.IO) {
        if (!RootShell.isRootAvailable) {
            return@withContext "Root access is required to read kernel and system logs."
        }
        val cmd = when (source) {
            KernelLogSource.DMESG ->
                "(dmesg -T 2>/dev/null || dmesg 2>/dev/null) | tail -n $maxLines"
            KernelLogSource.PSTORE -> """
                FOUND=0
                for p in /sys/fs/pstore/console-ramoops-0 /sys/fs/pstore/console-ramoops /sys/fs/pstore/dmesg-ramoops-0 /proc/last_kmsg; do
                  if [ -r "${'$'}p" ]; then
                    echo "=== ${'$'}p ==="
                    tail -n $maxLines "${'$'}p" 2>/dev/null
                    FOUND=1
                  fi
                done
                if [ "${'$'}FOUND" = "0" ]; then
                  echo "No crash / pstore / last_kmsg files found (device booted cleanly)."
                fi
            """.trimIndent()
            KernelLogSource.LOGCAT ->
                "logcat -d -t $maxLines -v time 2>/dev/null"
        }
        val res = RootShell.exec(cmd)
        res.stdout.ifBlank { "No log output captured." }
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0L -> "${hours}h ${mins}m"
            mins > 0L -> "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    }
}
