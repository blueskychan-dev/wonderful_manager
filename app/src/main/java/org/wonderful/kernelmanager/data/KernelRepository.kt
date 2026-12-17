package org.wonderful.kernelmanager.data

import org.wonderful.kernelmanager.hardware.GpuBackend
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.root.RootShell

data class ClusterLiveState(
    val policyId: Int,
    val curKhz: Long,
    val minKhz: Long,
    val maxKhz: Long,
    val governor: String,
    val schedutilRateLimitUs: Long?,
)

data class GpuLiveState(
    val curKhz: Long,
    val minKhz: Long,
    val maxKhz: Long,
    val governor: String,
    val utilizationPct: Int?,
    val headroom: Int?,
    val powerPolicy: String?,
)

data class BatteryLiveState(
    val capacityPct: Int,
    val tempC: Float,
    val voltageMv: Int,
    val currentMa: Int,
    val status: String,
    val bypassCharging: Boolean,
    val chargeStopLevel: Int?,
    val chargeStartLevel: Int?,
)

data class ThermalReading(
    val name: String,
    val tempC: Float,
)

data class BclCounter(
    val name: String,
    val count: Long,
)

data class FvTableEntry(
    val freqKhz: Long,
    val bootUv: Long,
    val sramUv: Long,
)

data class FvTableInfo(
    val domainId: String,
    val minKhz: Long,
    val maxKhz: Long,
    val marginUv: Int,
    val rows: List<FvTableEntry>,
)

data class SystemLiveState(
    val zramUsedMb: Long,
    val zramTotalMb: Long,
    val zramAlgo: String,
    val zramAvailableAlgos: List<String>,
    val mglruEnabled: Boolean?,
    val mglruMinTtlMs: Long?,
    val swappiness: Int?,
    val ioScheduler: String?,
    val ioAvailableSchedulers: List<String>,
    val readAheadKb: Int?,
    val tcpCongestion: String?,
    val tcpAvailableCongestions: List<String>,
    val defaultQdisc: String?,
    val powerEfficientWq: Boolean?,
)

data class LiveSnapshot(
    val clusters: List<ClusterLiveState>,
    val gpu: GpuLiveState?,
    val battery: BatteryLiveState,
    val thermals: List<ThermalReading>,
    val bclCounters: List<BclCounter>,
    val voltageMarginsUv: Map<String, Int>,
    val system: SystemLiveState,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
)

enum class TuningProfile(val title: String, val subtitle: String) {
    BALANCED("Balanced", "Stock frequencies, BBRv3 + fq, MGLRU, power-efficient workqueues"),
    BATTERY("Battery", "Caps prime/big clocks, power-saving workqueues, higher MGLRU reclaim"),
    PERFORMANCE("Performance", "Fast schedutil ramp, unlocked clocks, higher GPU headroom"),
    GAMING("Gaming", "Max clocks, elevated GPU floor, optional bypass charging recommended"),
}

class KernelRepository(private val store: SettingsStore) {

    suspend fun poll(profile: HardwareProfile): LiveSnapshot {
        val paths = mutableListOf<String>()

        for (c in profile.clusters) {
            paths += "${c.basePath}/scaling_cur_freq"
            paths += "${c.basePath}/scaling_min_freq"
            paths += "${c.basePath}/scaling_max_freq"
            paths += "${c.basePath}/scaling_governor"
            paths += "${c.basePath}/schedutil/rate_limit_us"
        }

        when (profile.gpu.backend) {
            GpuBackend.PIXEL_MALI -> {
                val g = profile.gpu.basePath
                paths += "$g/cur_freq"
                paths += "$g/scaling_min_freq"
                paths += "$g/scaling_max_freq"
                paths += "$g/governor"
                paths += "$g/utilization"
                if (profile.gpu.hasHeadroom) paths += "$g/capacity_headroom"
                if (profile.gpu.hasPowerPolicy) paths += "$g/power_policy"
            }
            GpuBackend.EXYNOS_MALI -> {
                val g = profile.gpu.basePath
                paths += "$g/clock"
                paths += "$g/min_clock"
                paths += "$g/max_clock"
                paths += "$g/dvfs_governor"
                paths += "$g/utilization"
                if (profile.gpu.hasPowerPolicy) paths += "$g/power_policy"
            }
            GpuBackend.NONE -> Unit
        }

        for (d in profile.voltage.domains) {
            paths += d.marginPath
        }

        paths += listOf(
            "/sys/class/power_supply/battery/capacity",
            "/sys/class/power_supply/battery/temp",
            "/sys/class/power_supply/battery/voltage_now",
            "/sys/class/power_supply/battery/current_now",
            "/sys/class/power_supply/battery/status",
        )
        profile.charger.chargerDir?.let { cdir ->
            if (profile.charger.hasBypassCharging) paths += "$cdir/bypass_charging"
            if (profile.charger.hasChargeStopLevel) paths += "$cdir/charge_stop_level"
            if (profile.charger.hasChargeStartLevel) paths += "$cdir/charge_start_level"
        }

        paths += listOf(
            "/sys/block/zram0/disksize",
            "/sys/block/zram0/mm_stat",
            "/sys/block/zram0/comp_algorithm",
            "/sys/kernel/mm/lru_gen/enabled",
            "/sys/kernel/mm/lru_gen/min_ttl_ms",
            "/proc/sys/vm/swappiness",
            "/proc/sys/net/ipv4/tcp_congestion_control",
            "/proc/sys/net/ipv4/tcp_available_congestion_control",
            "/proc/sys/net/core/default_qdisc",
            "/sys/module/workqueue/parameters/power_efficient",
            "/proc/meminfo",
        )
        profile.blockDevice?.let { dev ->
            paths += "/sys/block/$dev/queue/scheduler"
            paths += "/sys/block/$dev/queue/read_ahead_kb"
        }

        val data = RootShell.readFiles(paths)

        val clusterStates = profile.clusters.map { c ->
            ClusterLiveState(
                policyId = c.policyId,
                curKhz = data["${c.basePath}/scaling_cur_freq"]?.toLongOrNull() ?: 0L,
                minKhz = data["${c.basePath}/scaling_min_freq"]?.toLongOrNull() ?: 0L,
                maxKhz = data["${c.basePath}/scaling_max_freq"]?.toLongOrNull() ?: 0L,
                governor = data["${c.basePath}/scaling_governor"] ?: "unknown",
                schedutilRateLimitUs = data["${c.basePath}/schedutil/rate_limit_us"]?.toLongOrNull(),
            )
        }

        val gpuState = when (profile.gpu.backend) {
            GpuBackend.PIXEL_MALI -> {
                val g = profile.gpu.basePath
                GpuLiveState(
                    curKhz = data["$g/cur_freq"]?.toLongOrNull() ?: 0L,
                    minKhz = data["$g/scaling_min_freq"]?.toLongOrNull() ?: 0L,
                    maxKhz = data["$g/scaling_max_freq"]?.toLongOrNull() ?: 0L,
                    governor = data["$g/governor"] ?: "unknown",
                    utilizationPct = data["$g/utilization"]?.toIntOrNull(),
                    headroom = data["$g/capacity_headroom"]?.toIntOrNull(),
                    powerPolicy = parseBracketSelection(data["$g/power_policy"]).first,
                )
            }
            GpuBackend.EXYNOS_MALI -> {
                val g = profile.gpu.basePath
                GpuLiveState(
                    curKhz = data["$g/clock"]?.toLongOrNull() ?: 0L,
                    minKhz = data["$g/min_clock"]?.toLongOrNull() ?: 0L,
                    maxKhz = data["$g/max_clock"]?.toLongOrNull() ?: 0L,
                    governor = data["$g/dvfs_governor"] ?: "unknown",
                    utilizationPct = data["$g/utilization"]?.toIntOrNull(),
                    headroom = null,
                    powerPolicy = parseBracketSelection(data["$g/power_policy"]).first,
                )
            }
            GpuBackend.NONE -> null
        }

        val margins = LinkedHashMap<String, Int>()
        for (d in profile.voltage.domains) {
            margins[d.id] = data[d.marginPath]?.toIntOrNull() ?: 0
        }

        val rawVolt = data["/sys/class/power_supply/battery/voltage_now"]?.toLongOrNull() ?: 0L
        val voltMv = if (rawVolt > 100_000) (rawVolt / 1000L).toInt() else rawVolt.toInt()
        val rawCurr = data["/sys/class/power_supply/battery/current_now"]?.toLongOrNull() ?: 0L
        val currMa = if (kotlin.math.abs(rawCurr) > 10_000) (rawCurr / 1000L).toInt() else rawCurr.toInt()
        val cdir = profile.charger.chargerDir
        val battery = BatteryLiveState(
            capacityPct = data["/sys/class/power_supply/battery/capacity"]?.toIntOrNull() ?: 0,
            tempC = (data["/sys/class/power_supply/battery/temp"]?.toFloatOrNull() ?: 0f) / 10f,
            voltageMv = voltMv,
            currentMa = currMa,
            status = data["/sys/class/power_supply/battery/status"] ?: "Unknown",
            bypassCharging = cdir != null && data["$cdir/bypass_charging"] == "1",
            chargeStopLevel = cdir?.let { data["$it/charge_stop_level"]?.toIntOrNull() },
            chargeStartLevel = cdir?.let { data["$it/charge_start_level"]?.toIntOrNull() },
        )

        val (zramCur, zramAlgos) = parseBracketSelection(data["/sys/block/zram0/comp_algorithm"])
        val zramDiskBytes = data["/sys/block/zram0/disksize"]?.toLongOrNull() ?: 0L
        val zramUsedBytes = data["/sys/block/zram0/mm_stat"]
            ?.split(Regex("\\s+"))
            ?.firstOrNull()
            ?.toLongOrNull() ?: 0L

        val (ioCur, ioList) = profile.blockDevice?.let {
            parseBracketSelection(data["/sys/block/$it/queue/scheduler"])
        } ?: (null to emptyList())

        val mglruRaw = data["/sys/kernel/mm/lru_gen/enabled"]
        val mglruOn = mglruRaw?.let {
            val cleaned = it.removePrefix("0x").removePrefix("0X")
            (cleaned.toIntOrNull(16) ?: cleaned.toIntOrNull() ?: 0) != 0
        }

        val wqRaw = data["/sys/module/workqueue/parameters/power_efficient"]
        val wqOn = wqRaw?.let { it.equals("Y", ignoreCase = true) || it == "1" }

        val system = SystemLiveState(
            zramUsedMb = zramUsedBytes / (1024L * 1024L),
            zramTotalMb = zramDiskBytes / (1024L * 1024L),
            zramAlgo = zramCur ?: "unknown",
            zramAvailableAlgos = zramAlgos,
            mglruEnabled = mglruOn,
            mglruMinTtlMs = data["/sys/kernel/mm/lru_gen/min_ttl_ms"]?.toLongOrNull(),
            swappiness = data["/proc/sys/vm/swappiness"]?.toIntOrNull(),
            ioScheduler = ioCur,
            ioAvailableSchedulers = ioList,
            readAheadKb = profile.blockDevice?.let { data["/sys/block/$it/queue/read_ahead_kb"]?.toIntOrNull() },
            tcpCongestion = data["/proc/sys/net/ipv4/tcp_congestion_control"],
            tcpAvailableCongestions = data["/proc/sys/net/ipv4/tcp_available_congestion_control"]
                ?.split(Regex("\\s+"))?.filter { it.isNotBlank() } ?: emptyList(),
            defaultQdisc = data["/proc/sys/net/core/default_qdisc"],
            powerEfficientWq = wqOn,
        )

        val (ramUsed, ramTotal) = parseMeminfo(data["/proc/meminfo"].orEmpty())
        val thermals = pollThermals()
        val bcl = profile.bclDir?.let { pollBcl(it) } ?: emptyList()

        return LiveSnapshot(
            clusters = clusterStates,
            gpu = gpuState,
            battery = battery,
            thermals = thermals,
            bclCounters = bcl,
            voltageMarginsUv = margins,
            system = system,
            ramUsedMb = ramUsed,
            ramTotalMb = ramTotal,
        )
    }

    private suspend fun pollThermals(): List<ThermalReading> {
        val out = RootShell.exec(
            """
            for z in /sys/class/thermal/thermal_zone*; do
              t=$(cat "${'$'}z/type" 2>/dev/null) || continue
              case "${'$'}t" in
                BIG|MID|LITTLE|G3D|TPU|battery|quiet_therm|skin*|soc*|cpu*|gpu*)
                  v=$(cat "${'$'}z/temp" 2>/dev/null) || continue
                  printf '%s=%s\n' "${'$'}t" "${'$'}v"
                  ;;
              esac
            done | head -n 12
            """.trimIndent()
        ).stdout
        return out.lineSequence().mapNotNull { line ->
            val i = line.indexOf('=')
            if (i <= 0) return@mapNotNull null
            val name = line.substring(0, i)
            val raw = line.substring(i + 1).trim().toFloatOrNull() ?: return@mapNotNull null
            val tempC = if (raw > 1000f) raw / 1000f else if (raw > 150f) raw / 10f else raw
            if (tempC in -20f..140f) ThermalReading(name, tempC) else null
        }.toList()
    }

    private suspend fun pollBcl(bclDir: String): List<BclCounter> {
        val names = listOf(
            "vdroop1_count", "vdroop2_count", "batoilo_count",
            "ocp_cpu1_count", "ocp_cpu2_count", "ocp_gpu_count", "ocp_tpu_count"
        )
        val map = RootShell.readFiles(names.map { "$bclDir/$it" })
        return names.mapNotNull { n ->
            val v = map["$bclDir/$n"]?.toLongOrNull() ?: return@mapNotNull null
            BclCounter(n.removeSuffix("_count"), v)
        }
    }

    suspend fun readFvTable(domainId: String, fvTablePath: String): FvTableInfo? {
        val text = RootShell.readFile(fvTablePath) ?: return null
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty()) return null

        var minKhz = 0L
        var maxKhz = 0L
        var marginUv = 0
        for (tok in lines.first().split(Regex("\\s+"))) {
            val k = tok.substringBefore('=')
            val v = tok.substringAfter('=', "")
            when (k) {
                "min_khz" -> minKhz = v.toLongOrNull() ?: 0L
                "max_khz" -> maxKhz = v.toLongOrNull() ?: 0L
                "margin_uv" -> marginUv = v.toIntOrNull() ?: 0
            }
        }
        val rows = lines.drop(1).mapNotNull { line ->
            val p = line.split(Regex("\\s+"))
            if (p.size < 3) return@mapNotNull null
            FvTableEntry(
                freqKhz = p[0].toLongOrNull() ?: return@mapNotNull null,
                bootUv = p[1].toLongOrNull() ?: return@mapNotNull null,
                sramUv = p[2].toLongOrNull() ?: return@mapNotNull null,
            )
        }
        return FvTableInfo(domainId, minKhz, maxKhz, marginUv, rows)
    }

    suspend fun applySysfs(path: String, value: String, persist: Boolean = true): Boolean {
        val ok = RootShell.writeFile(path, value)
        if (ok && persist) {
            store.saveSysfsTweak(path, value)
        }
        return ok
    }

    suspend fun applyVoltageMargin(path: String, uv: Int, stepUv: Int = 6250): Boolean {
        val snapped = if (uv == 0) 0 else (uv / stepUv) * stepUv
        val ok = RootShell.writeFile(path, snapped.toString())
        if (ok) {
            store.saveVoltageMargin(path, snapped)
        }
        return ok
    }

    suspend fun resetAllVoltageMargins(profile: HardwareProfile): Boolean {
        var allOk = true
        for (d in profile.voltage.domains) {
            if (!RootShell.writeFile(d.marginPath, "0")) {
                allOk = false
            }
        }
        store.clearVoltageMargins()
        return allOk
    }

    suspend fun switchZramAlgorithm(algo: String): Boolean {
        val qAlgo = RootShell.shellQuote(algo)
        val cmd = """
            SIZE=$(cat /sys/block/zram0/disksize 2>/dev/null)
            [ -n "${'$'}SIZE" ] && [ "${'$'}SIZE" -gt 0 ] || exit 1
            swapoff /dev/block/zram0 2>/dev/null || true
            echo 1 > /sys/block/zram0/reset || exit 1
            echo $qAlgo > /sys/block/zram0/comp_algorithm || exit 1
            echo "${'$'}SIZE" > /sys/block/zram0/disksize || exit 1
            mkswap /dev/block/zram0 >/dev/null || exit 1
            swapon /dev/block/zram0 || exit 1
        """.trimIndent()
        val ok = RootShell.exec(cmd).ok
        if (ok) store.savedZramAlgo = algo
        return ok
    }

    suspend fun applyProfile(profile: HardwareProfile, preset: TuningProfile) {
        val lastIdx = profile.clusters.lastIndex
        when (preset) {
            TuningProfile.BALANCED -> {
                for (c in profile.clusters) {
                    c.availableFreqsKhz.firstOrNull()?.let { applySysfs("${c.basePath}/scaling_min_freq", it.toString()) }
                    c.availableFreqsKhz.lastOrNull()?.let { applySysfs("${c.basePath}/scaling_max_freq", it.toString()) }
                    if ("schedutil" in c.availableGovernors) {
                        applySysfs("${c.basePath}/scaling_governor", "schedutil")
                    }
                }
                if (profile.gpu.backend == GpuBackend.PIXEL_MALI) {
                    profile.gpu.availableFreqsKhz.firstOrNull()?.let {
                        applySysfs("${profile.gpu.basePath}/scaling_min_freq", it.toString())
                    }
                    profile.gpu.availableFreqsKhz.lastOrNull()?.let {
                        applySysfs("${profile.gpu.basePath}/scaling_max_freq", it.toString())
                    }
                }
                if (profile.hasPowerEfficientWq) {
                    applySysfs("/sys/module/workqueue/parameters/power_efficient", "Y")
                }
                if (profile.features.hasBbr) {
                    applySysfs("/proc/sys/net/ipv4/tcp_congestion_control", "bbr")
                    applySysfs("/proc/sys/net/core/default_qdisc", "fq")
                }
                if (profile.features.hasMglru) {
                    applySysfs("/sys/kernel/mm/lru_gen/enabled", "7")
                }
            }

            TuningProfile.BATTERY -> {
                for ((idx, c) in profile.clusters.withIndex()) {
                    c.availableFreqsKhz.firstOrNull()?.let { applySysfs("${c.basePath}/scaling_min_freq", it.toString()) }
                    // Cap mid/prime at ~70-75% of max frequency to stay in the sweet spot of the V/F curve.
                    val capIdx = if (idx == lastIdx && c.availableFreqsKhz.size > 4) {
                        (c.availableFreqsKhz.size * 2) / 3
                    } else if (idx > 0 && c.availableFreqsKhz.size > 3) {
                        (c.availableFreqsKhz.size * 3) / 4
                    } else {
                        c.availableFreqsKhz.lastIndex
                    }
                    c.availableFreqsKhz.getOrNull(capIdx)?.let {
                        applySysfs("${c.basePath}/scaling_max_freq", it.toString())
                    }
                }
                if (profile.gpu.backend == GpuBackend.PIXEL_MALI && profile.gpu.availableFreqsKhz.size > 4) {
                    val cap = profile.gpu.availableFreqsKhz[(profile.gpu.availableFreqsKhz.size * 2) / 3]
                    applySysfs("${profile.gpu.basePath}/scaling_min_freq", profile.gpu.availableFreqsKhz.first().toString())
                    applySysfs("${profile.gpu.basePath}/scaling_max_freq", cap.toString())
                }
                if (profile.hasPowerEfficientWq) {
                    applySysfs("/sys/module/workqueue/parameters/power_efficient", "Y")
                }
            }

            TuningProfile.PERFORMANCE -> {
                for (c in profile.clusters) {
                    c.availableFreqsKhz.firstOrNull()?.let { applySysfs("${c.basePath}/scaling_min_freq", it.toString()) }
                    c.availableFreqsKhz.lastOrNull()?.let { applySysfs("${c.basePath}/scaling_max_freq", it.toString()) }
                    if ("schedutil" in c.availableGovernors) {
                        applySysfs("${c.basePath}/scaling_governor", "schedutil")
                        applySysfs("${c.basePath}/schedutil/rate_limit_us", "1000")
                    }
                }
                if (profile.gpu.backend == GpuBackend.PIXEL_MALI) {
                    profile.gpu.availableFreqsKhz.lastOrNull()?.let {
                        applySysfs("${profile.gpu.basePath}/scaling_max_freq", it.toString())
                    }
                    if (profile.gpu.hasHeadroom) {
                        applySysfs("${profile.gpu.basePath}/capacity_headroom", "2000")
                    }
                }
                if (profile.hasPowerEfficientWq) {
                    applySysfs("/sys/module/workqueue/parameters/power_efficient", "N")
                }
            }

            TuningProfile.GAMING -> {
                for ((idx, c) in profile.clusters.withIndex()) {
                    val minIdx = if (idx > 0 && c.availableFreqsKhz.size > 4) 2 else 0
                    c.availableFreqsKhz.getOrNull(minIdx)?.let {
                        applySysfs("${c.basePath}/scaling_min_freq", it.toString())
                    }
                    c.availableFreqsKhz.lastOrNull()?.let {
                        applySysfs("${c.basePath}/scaling_max_freq", it.toString())
                    }
                }
                if (profile.gpu.backend == GpuBackend.PIXEL_MALI && profile.gpu.availableFreqsKhz.size > 3) {
                    val floor = profile.gpu.availableFreqsKhz[profile.gpu.availableFreqsKhz.size / 3]
                    applySysfs("${profile.gpu.basePath}/scaling_min_freq", floor.toString())
                    applySysfs("${profile.gpu.basePath}/scaling_max_freq", profile.gpu.availableFreqsKhz.last().toString())
                    if (profile.gpu.hasHeadroom) {
                        applySysfs("${profile.gpu.basePath}/capacity_headroom", "3000")
                    }
                }
                if (profile.hasPowerEfficientWq) {
                    applySysfs("/sys/module/workqueue/parameters/power_efficient", "N")
                }
            }
        }
        store.activeProfile = preset.title
    }

    private fun parseBracketSelection(raw: String?): Pair<String?, List<String>> {
        if (raw.isNullOrBlank()) return null to emptyList()
        var current: String? = null
        val list = mutableListOf<String>()
        for (token in raw.trim().split(Regex("\\s+"))) {
            if (token.startsWith("[") && token.endsWith("]") && token.length > 2) {
                val clean = token.substring(1, token.length - 1)
                current = clean
                list += clean
            } else if (token.isNotBlank()) {
                list += token
            }
        }
        return current to list
    }

    private fun parseMeminfo(raw: String): Pair<Long, Long> {
        var totalKb = 0L
        var availKb = 0L
        for (line in raw.lineSequence()) {
            when {
                line.startsWith("MemTotal:") ->
                    totalKb = line.substringAfter(':').trim().substringBefore(' ').toLongOrNull() ?: 0L
                line.startsWith("MemAvailable:") ->
                    availKb = line.substringAfter(':').trim().substringBefore(' ').toLongOrNull() ?: 0L
            }
        }
        val totalMb = totalKb / 1024L
        val usedMb = ((totalKb - availKb).coerceAtLeast(0L)) / 1024L
        return usedMb to totalMb
    }
}
