package org.wonderful.kernelmanager.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.os.SystemClock
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.root.RootShell
import java.util.concurrent.ConcurrentHashMap

enum class ProcessSort(val label: String) {
    CPU("CPU"),
    MEMORY("Memory"),
    IO("Disk I/O"),
    GPU("GPU"),
}

data class ProcessEntry(
    val pid: Int,
    val uid: Int,
    val name: String,
    val packageName: String?,
    val displayName: String,
    val cpuPct: Float,
    val rssMb: Float,
    val ioReadKbSec: Float,
    val ioWriteKbSec: Float,
    val ioTotalMb: Float,
    val gpuPct: Float,
    val isUserApp: Boolean,
    val canStop: Boolean,
) {
    val ioTotalKbSec: Float get() = ioReadKbSec + ioWriteKbSec
}

data class ProcessMonitorSnapshot(
    val processes: List<ProcessEntry> = emptyList(),
    val gpuTopSupported: Boolean = false,
    val memTotalMb: Long = 0L,
    val memUsedMb: Long = 0L,
    val memCachedMb: Long = 0L,
    val memAvailMb: Long = 0L,
    val zramUsedMb: Long = 0L,
    val zramTotalMb: Long = 0L,
    val totalProcessCount: Int = 0,
    val timestampMs: Long = 0L,
)

/**
 * Lightweight on-demand watcher for per-process CPU, RAM, Disk I/O, and Pixel Mali GPU usage.
 * Only polled while the Monitor sheet/screen is open, keeping idle overhead at zero.
 */
class ProcessMonitor(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val ownPackage: String = context.packageName
    private val ownPid: Int = Process.myPid()

    private val uidLabelCache = ConcurrentHashMap<Int, Pair<String?, String>>()
    private var prevIoBytes = HashMap<Int, Pair<Long, Long>>()
    private var prevIoSampleMs: Long = -1L

    suspend fun sample(profile: HardwareProfile?): ProcessMonitorSnapshot {
        val gpuTopPath = profile?.gpu?.takeIf { it.hasGpuTop }?.let { "${it.basePath}/gpu_top" }
        val gpuCmd = if (gpuTopPath != null) {
            "echo '__GPU__'; cat ${RootShell.shellQuote(gpuTopPath)} 2>/dev/null"
        } else {
            ""
        }

        // Single shell round-trip: ps list + /proc/meminfo + zram + /proc/<pid>/io for top 40 RSS/CPU procs + Mali gpu_top
        val cmd = """
            echo '__MEM__'
            grep -E '^(MemTotal|MemAvailable|Buffers|Cached|SReclaimable):' /proc/meminfo 2>/dev/null
            echo "ZRAM_DISK=$(cat /sys/block/zram0/disksize 2>/dev/null || echo 0)"
            echo "ZRAM_STAT=$(cat /sys/block/zram0/mm_stat 2>/dev/null || echo 0)"
            echo '__PS__'
            ps -A -o PID,UID,RSS,PCPU,NAME 2>/dev/null | tail -n +2
            echo '__IO__'
            for pid in $(ps -A -o PID,RSS,PCPU 2>/dev/null | tail -n +2 | sort -k3,3nr -k2,2nr | head -n 40 | awk '{print ${'$'}1}'); do
              if [ -r "/proc/${'$'}pid/io" ]; then
                r=''; w=''
                while IFS=': ' read -r k v; do
                  case "${'$'}k" in
                    read_bytes) r="${'$'}v" ;;
                    write_bytes) w="${'$'}v" ;;
                  esac
                done < "/proc/${'$'}pid/io" 2>/dev/null
                [ -n "${'$'}r" ] && echo "${'$'}pid ${'$'}r ${'$'}{w:-0}"
              fi
            done
            $gpuCmd
        """.trimIndent()

        val raw = if (RootShell.isRootAvailable) {
            RootShell.exec(cmd).stdout
        } else {
            RootShell.execLocal("sh", "-c", "echo '__MEM__'; grep -E '^(MemTotal|MemAvailable|Cached):' /proc/meminfo 2>/dev/null; echo '__PS__'; ps -A -o PID,UID,RSS,PCPU,NAME 2>/dev/null | tail -n +2").stdout
        }

        var section = ""
        var memTotalKb = 0L
        var memAvailKb = 0L
        var memCachedKb = 0L
        var zramDiskBytes = 0L
        var zramUsedBytes = 0L
        val psRows = ArrayList<RawPs>(128)
        val curIo = HashMap<Int, Pair<Long, Long>>(48)
        val gpuByUid = HashMap<Int, Float>(16)

        for (line in raw.lineSequence()) {
            when (line.trim()) {
                "__MEM__", "__PS__", "__IO__", "__GPU__" -> {
                    section = line.trim()
                    continue
                }
            }
            if (line.isBlank()) continue
            when (section) {
                "__MEM__" -> when {
                    line.startsWith("MemTotal:") -> memTotalKb = firstLong(line)
                    line.startsWith("MemAvailable:") -> memAvailKb = firstLong(line)
                    line.startsWith("Cached:") || line.startsWith("Buffers:") || line.startsWith("SReclaimable:") ->
                        memCachedKb += firstLong(line)
                    line.startsWith("ZRAM_DISK=") -> zramDiskBytes = line.substringAfter('=').trim().toLongOrNull() ?: 0L
                    line.startsWith("ZRAM_STAT=") ->
                        zramUsedBytes = line.substringAfter('=').trim().split(Regex("\\s+")).firstOrNull()?.toLongOrNull() ?: 0L
                }
                "__PS__" -> {
                    val parts = line.trim().split(Regex("\\s+"), limit = 5)
                    if (parts.size >= 5) {
                        val pid = parts[0].toIntOrNull() ?: continue
                        val uid = parts[1].toIntOrNull() ?: continue
                        val rssKb = parts[2].toLongOrNull() ?: 0L
                        val pcpu = parts[3].toFloatOrNull() ?: 0f
                        val name = parts[4].trim()
                        if (name.startsWith("[") && name.endsWith("]") && rssKb == 0L && pcpu < 0.2f) continue
                        // Exclude our own transient sampling commands
                        if (name == "ps" || name == "grep" || name == "awk" || name == "sort" || name == "head" || name == "tail") continue
                        psRows += RawPs(pid, uid, rssKb, pcpu, name)
                    }
                }
                "__IO__" -> {
                    val parts = line.trim().split(Regex("\\s+"))
                    if (parts.size >= 3) {
                        val pid = parts[0].toIntOrNull() ?: continue
                        val r = parts[1].toLongOrNull() ?: 0L
                        val w = parts[2].toLongOrNull() ?: 0L
                        curIo[pid] = r to w
                    }
                }
                "__GPU__" -> {
                    val parts = line.trim().split(',')
                    if (parts.size >= 2) {
                        val uid = parts[0].trim().toIntOrNull() ?: continue
                        val pct = parts[1].trim().toFloatOrNull() ?: continue
                        gpuByUid[uid] = (gpuByUid[uid] ?: 0f) + pct
                    }
                }
            }
        }

        val now = SystemClock.elapsedRealtime()
        val deltaSec = if (prevIoSampleMs > 0L && now > prevIoSampleMs) {
            ((now - prevIoSampleMs) / 1000.0).coerceAtLeast(0.2)
        } else {
            0.0
        }

        // Attribute per-UID GPU % to the heaviest process of that UID
        val primaryPidForUid = HashMap<Int, Int>()
        for (p in psRows) {
            val existing = primaryPidForUid[p.uid]
            if (existing == null) {
                primaryPidForUid[p.uid] = p.pid
            } else {
                val curBest = psRows.find { it.pid == existing }
                if (curBest == null || p.cpuPct > curBest.cpuPct || (p.cpuPct == curBest.cpuPct && p.rssKb > curBest.rssKb)) {
                    primaryPidForUid[p.uid] = p.pid
                }
            }
        }

        val entries = psRows.map { p ->
            val (rNow, wNow) = curIo[p.pid] ?: (0L to 0L)
            val prev = prevIoBytes[p.pid]
            val rKbSec = if (deltaSec > 0.0 && prev != null && rNow >= prev.first) {
                (((rNow - prev.first) / 1024.0) / deltaSec).toFloat()
            } else {
                0f
            }
            val wKbSec = if (deltaSec > 0.0 && prev != null && wNow >= prev.second) {
                (((wNow - prev.second) / 1024.0) / deltaSec).toFloat()
            } else {
                0f
            }
            val totalIoMb = (rNow + wNow) / (1024f * 1024f)
            val gpuPct = if (primaryPidForUid[p.uid] == p.pid) (gpuByUid[p.uid] ?: 0f) else 0f

            val isUserApp = p.uid >= 10_000
            val (pkg, label) = resolveName(p.uid, p.name)
            val canStop = isUserApp &&
                p.pid != ownPid &&
                pkg != ownPackage &&
                p.name != ownPackage &&
                !p.name.startsWith("com.android.systemui")

            ProcessEntry(
                pid = p.pid,
                uid = p.uid,
                name = p.name,
                packageName = pkg,
                displayName = label,
                cpuPct = p.cpuPct,
                rssMb = p.rssKb / 1024f,
                ioReadKbSec = rKbSec,
                ioWriteKbSec = wKbSec,
                ioTotalMb = totalIoMb,
                gpuPct = gpuPct,
                isUserApp = isUserApp,
                canStop = canStop,
            )
        }

        // Also surface active GPU UIDs whose process wasn't in psRows (rare)
        prevIoBytes = curIo
        prevIoSampleMs = now

        val memTotalMb = memTotalKb / 1024L
        val memAvailMb = memAvailKb / 1024L
        val memUsedMb = (memTotalMb - memAvailMb).coerceAtLeast(0L)

        return ProcessMonitorSnapshot(
            processes = entries,
            gpuTopSupported = gpuTopPath != null,
            memTotalMb = memTotalMb,
            memUsedMb = memUsedMb,
            memCachedMb = memCachedKb / 1024L,
            memAvailMb = memAvailMb,
            zramUsedMb = zramUsedBytes / (1024L * 1024L),
            zramTotalMb = zramDiskBytes / (1024L * 1024L),
            totalProcessCount = psRows.size,
            timestampMs = now,
        )
    }

    suspend fun stopProcess(entry: ProcessEntry): Boolean {
        if (!RootShell.isRootAvailable || !entry.canStop) return false
        val pkg = entry.packageName ?: entry.name.substringBefore(':').takeIf { '.' in it }
        return if (pkg != null) {
            RootShell.exec("am force-stop ${RootShell.shellQuote(pkg)}").ok
        } else {
            RootShell.exec("kill -9 ${entry.pid}").ok
        }
    }

    private fun resolveName(uid: Int, rawName: String): Pair<String?, String> {
        if (uid < 10_000) {
            return null to rawName.substringAfterLast('/')
        }
        val cached = uidLabelCache[uid]
        if (cached != null) {
            val basePkg = rawName.substringBefore(':')
            val suffix = rawName.substringAfter(':', "").takeIf { it.isNotEmpty() }
            val label = if (suffix != null) "${cached.second} ($suffix)" else cached.second
            return (cached.first ?: basePkg.takeIf { '.' in it }) to label
        }
        val pkg = runCatching { pm.getPackagesForUid(uid)?.firstOrNull() }.getOrNull()
            ?: rawName.substringBefore(':').takeIf { '.' in it }
        val appLabel = pkg?.let { p ->
            runCatching {
                val ai = pm.getApplicationInfo(p, 0)
                pm.getApplicationLabel(ai).toString().takeIf { it.isNotBlank() }
            }.getOrNull()
        } ?: rawName.substringAfterLast('.')
        uidLabelCache[uid] = pkg to appLabel
        val suffix = rawName.substringAfter(':', "").takeIf { it.isNotEmpty() }
        return pkg to (if (suffix != null) "$appLabel ($suffix)" else appLabel)
    }

    private fun firstLong(line: String): Long =
        line.substringAfter(':').trim().substringBefore(' ').toLongOrNull() ?: 0L

    private data class RawPs(
        val pid: Int,
        val uid: Int,
        val rssKb: Long,
        val cpuPct: Float,
        val name: String,
    )
}
