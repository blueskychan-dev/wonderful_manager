package org.wonderful.kernelmanager.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import org.wonderful.kernelmanager.hardware.GpuBackend
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.root.RootShell
import kotlin.math.abs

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
    val powerWatts: Float,
    val status: String,
    val bypassCharging: Boolean,
    val chargeCurrentLimitMa: Int?,
    val chargeVoltageLimitMv: Int?,
    val chargeStopLevel: Int?,
    val chargeStartLevel: Int?,
    val adapterType: String?,
    val adapterVoltageMv: Int?,
    val adapterCurrentMa: Int?,
    val adapterMaxWatts: Float?,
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

data class LedLiveState(
    val brightness: Int,
    val activeTrigger: String?,
    val availableTriggers: List<String>,
)

data class SystemLiveState(
    val zramUsedMb: Long,
    val zramTotalMb: Long,
    val zramAlgo: String,
    val zramAvailableAlgos: List<String>,
    val zramWritebackLimit: Long?,
    val mglruEnabled: Boolean?,
    val mglruMinTtlMs: Long?,
    val swappiness: Int?,
    val vfsCachePressure: Int?,
    val dirtyRatio: Int?,
    val dirtyBgRatio: Int?,
    val pageCluster: Int?,
    val watermarkScaleFactor: Int?,
    val maxMapCount: Int?,
    val kvmHaltPollNs: Long?,
    val thpMode: String?,
    val thpAvailableModes: List<String>,
    val ioScheduler: String?,
    val ioAvailableSchedulers: List<String>,
    val readAheadKb: Int?,
    val ioStats: Boolean?,
    val ioAddRandom: Boolean?,
    val ioRqAffinity: Int?,
    val ioNrRequests: Int?,
    val ioNoMerges: Int?,
    val ufsClkScale: Boolean?,
    val ufsClkGate: Boolean?,
    val tcpCongestion: String?,
    val tcpAvailableCongestions: List<String>,
    val defaultQdisc: String?,
    val tcpEcn: Int?,
    val tcpPlb: Boolean?,
    val tcpFastOpen: Int?,
    val tcpTimestamps: Boolean?,
    val tcpSack: Boolean?,
    val powerEfficientWq: Boolean?,
    val selinuxEnforcing: Boolean?,
    val entropyAvail: Int?,
)

data class LiveSnapshot(
    val clusters: List<ClusterLiveState>,
    val gpu: GpuLiveState?,
    val battery: BatteryLiveState,
    val thermals: List<ThermalReading>,
    val bclCounters: List<BclCounter>,
    val voltageMarginsUv: Map<String, Int>,
    val leds: Map<String, LedLiveState>,
    val system: SystemLiveState,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val ramCachedMb: Long,
    val ramAvailMb: Long,
    val loadAvg: String?,
    val cpuUsagePct: Float,
    val gpuUsagePct: Float,
    val ioThroughputMbSec: Float,
)

enum class TuningProfile(val title: String, val subtitle: String) {
    BALANCED("Balanced", "Stock frequencies, BBRv3 + fq, MGLRU, power-efficient workqueues"),
    BATTERY("Battery", "Caps prime/big clocks, power-saving workqueues, higher MGLRU reclaim"),
    PERFORMANCE("Performance", "Fast schedutil ramp, unlocked clocks, higher GPU headroom"),
    GAMING("Gaming", "Max clocks, elevated GPU floor, optional bypass charging recommended"),
}

class KernelRepository(
    private val context: Context,
    private val store: SettingsStore,
) {
    private var prevCpuTotal: Long = -1L
    private var prevCpuIdle: Long = -1L
    private var prevIoSectors: Long = -1L
    private var prevIoTimestampMs: Long = -1L

    /**
     * Polls all live telemetry in ONE single zero-fork root shell round-trip
     * (including cached thermal zones and BCL counters), taking ~5–15 ms instead
     * of hundreds of ms.
     */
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

        for (led in profile.leds) {
            paths += "${led.basePath}/brightness"
            if (led.hasTrigger) paths += "${led.basePath}/trigger"
        }

        for (tz in profile.thermalZones) {
            paths += tz.tempPath
        }

        profile.bclDir?.let { bdir ->
            for (n in BCL_COUNTER_NAMES) {
                paths += "$bdir/$n"
            }
        }

        paths += listOf(
            "/sys/class/power_supply/battery/capacity",
            "/sys/class/power_supply/battery/temp",
            "/sys/class/power_supply/battery/voltage_now",
            "/sys/class/power_supply/battery/current_now",
            "/sys/class/power_supply/battery/status",
            "/sys/class/power_supply/usb/voltage_now",
            "/sys/class/power_supply/usb/voltage_max",
            "/sys/class/power_supply/usb/current_now",
            "/sys/class/power_supply/usb/current_max",
            "/sys/class/power_supply/usb/usb_type",
        )
        profile.charger.chargerDir?.let { cdir ->
            if (profile.charger.hasBypassCharging) paths += "$cdir/bypass_charging"
            if (profile.charger.hasChargeCurrentLimit) paths += "$cdir/charge_current_limit_ma"
            if (profile.charger.hasChargeVoltageLimit) paths += "$cdir/charge_voltage_limit_mv"
            if (profile.charger.hasChargeStopLevel) paths += "$cdir/charge_stop_level"
            if (profile.charger.hasChargeStartLevel) paths += "$cdir/charge_start_level"
            paths += "$cdir/charging_type"
        }

        paths += listOf(
            "/sys/block/zram0/disksize",
            "/sys/block/zram0/mm_stat",
            "/sys/block/zram0/comp_algorithm",
            "/sys/block/zram0/writeback_limit",
            "/sys/kernel/mm/lru_gen/enabled",
            "/sys/kernel/mm/lru_gen/min_ttl_ms",
            "/sys/kernel/mm/transparent_hugepage/enabled",
            "/proc/sys/vm/swappiness",
            "/proc/sys/vm/vfs_cache_pressure",
            "/proc/sys/vm/dirty_ratio",
            "/proc/sys/vm/dirty_background_ratio",
            "/proc/sys/vm/page-cluster",
            "/proc/sys/vm/watermark_scale_factor",
            "/proc/sys/vm/max_map_count",
            "/proc/sys/net/ipv4/tcp_congestion_control",
            "/proc/sys/net/ipv4/tcp_available_congestion_control",
            "/proc/sys/net/core/default_qdisc",
            "/proc/sys/net/ipv4/tcp_ecn",
            "/proc/sys/net/ipv4/tcp_plb_enabled",
            "/proc/sys/net/ipv4/tcp_fastopen",
            "/proc/sys/net/ipv4/tcp_timestamps",
            "/proc/sys/net/ipv4/tcp_sack",
            "/sys/module/workqueue/parameters/power_efficient",
            "/sys/fs/selinux/enforce",
            "/proc/sys/kernel/random/entropy_avail",
            "/proc/loadavg",
            "/proc/meminfo",
            "/proc/stat",
        )
        if (profile.features.virtualization.hasKvmHaltPoll) {
            paths += "/sys/module/kvm/parameters/halt_poll_ns"
        }
        profile.blockDevice?.let { dev ->
            paths += "/sys/block/$dev/queue/scheduler"
            paths += "/sys/block/$dev/queue/read_ahead_kb"
            paths += "/sys/block/$dev/queue/iostats"
            paths += "/sys/block/$dev/queue/add_random"
            paths += "/sys/block/$dev/queue/rq_affinity"
            paths += "/sys/block/$dev/queue/nr_requests"
            paths += "/sys/block/$dev/queue/nomerges"
            paths += "/sys/block/$dev/stat"
        }
        profile.ufsDir?.let { ufs ->
            paths += "$ufs/clkscale_enable"
            paths += "$ufs/clkgate_enable"
        }

        // Single round-trip; only /proc/meminfo needs cat (first line of /proc/stat is aggregate `cpu `!).
        val data = RootShell.readFiles(paths, multilinePaths = setOf("/proc/meminfo"))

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

        val ledStates = LinkedHashMap<String, LedLiveState>()
        for (led in profile.leds) {
            val br = data["${led.basePath}/brightness"]?.toIntOrNull() ?: 0
            val (activeTrig, availTrigs) = if (led.hasTrigger) {
                parseBracketSelection(data["${led.basePath}/trigger"])
            } else {
                null to emptyList()
            }
            ledStates[led.name] = LedLiveState(br, activeTrig, availTrigs.take(12))
        }

        val thermals = profile.thermalZones.mapNotNull { tz ->
            val raw = data[tz.tempPath]?.toFloatOrNull() ?: return@mapNotNull null
            val tempC = if (raw > 1000f) raw / 1000f else if (raw > 150f) raw / 10f else raw
            if (tempC in -20f..140f) ThermalReading(tz.name, tempC) else null
        }

        val bcl = profile.bclDir?.let { bdir ->
            BCL_COUNTER_NAMES.mapNotNull { n ->
                val v = data["$bdir/$n"]?.toLongOrNull() ?: return@mapNotNull null
                BclCounter(n.removeSuffix("_count"), v)
            }
        } ?: emptyList()

        val battery = buildBatteryState(profile, data)

        val (zramCur, zramAlgos) = parseBracketSelection(data["/sys/block/zram0/comp_algorithm"])
        val zramDiskBytes = data["/sys/block/zram0/disksize"]?.toLongOrNull() ?: 0L
        val zramUsedBytes = data["/sys/block/zram0/mm_stat"]
            ?.split(Regex("\\s+"))
            ?.firstOrNull()
            ?.toLongOrNull() ?: 0L

        val (ioCur, ioList) = profile.blockDevice?.let {
            parseBracketSelection(data["/sys/block/$it/queue/scheduler"])
        } ?: (null to emptyList())

        val (thpCur, thpList) = parseBracketSelection(data["/sys/kernel/mm/transparent_hugepage/enabled"])

        val mglruRaw = data["/sys/kernel/mm/lru_gen/enabled"]
        val mglruOn = mglruRaw?.let {
            val cleaned = it.removePrefix("0x").removePrefix("0X")
            (cleaned.toIntOrNull(16) ?: cleaned.toIntOrNull() ?: 0) != 0
        }

        val wqRaw = data["/sys/module/workqueue/parameters/power_efficient"]
        val wqOn = wqRaw?.let { it.equals("Y", ignoreCase = true) || it == "1" }

        val bdev = profile.blockDevice
        val ufs = profile.ufsDir

        val system = SystemLiveState(
            zramUsedMb = zramUsedBytes / (1024L * 1024L),
            zramTotalMb = zramDiskBytes / (1024L * 1024L),
            zramAlgo = zramCur ?: "unknown",
            zramAvailableAlgos = zramAlgos,
            zramWritebackLimit = data["/sys/block/zram0/writeback_limit"]?.toLongOrNull(),
            mglruEnabled = mglruOn,
            mglruMinTtlMs = data["/sys/kernel/mm/lru_gen/min_ttl_ms"]?.toLongOrNull(),
            swappiness = data["/proc/sys/vm/swappiness"]?.toIntOrNull(),
            vfsCachePressure = data["/proc/sys/vm/vfs_cache_pressure"]?.toIntOrNull(),
            dirtyRatio = data["/proc/sys/vm/dirty_ratio"]?.toIntOrNull(),
            dirtyBgRatio = data["/proc/sys/vm/dirty_background_ratio"]?.toIntOrNull(),
            pageCluster = data["/proc/sys/vm/page-cluster"]?.toIntOrNull(),
            watermarkScaleFactor = data["/proc/sys/vm/watermark_scale_factor"]?.toIntOrNull(),
            maxMapCount = data["/proc/sys/vm/max_map_count"]?.toIntOrNull(),
            kvmHaltPollNs = data["/sys/module/kvm/parameters/halt_poll_ns"]?.toLongOrNull(),
            thpMode = thpCur,
            thpAvailableModes = thpList,
            ioScheduler = ioCur,
            ioAvailableSchedulers = ioList,
            readAheadKb = bdev?.let { data["/sys/block/$it/queue/read_ahead_kb"]?.toIntOrNull() },
            ioStats = bdev?.let { parseBool01(data["/sys/block/$it/queue/iostats"]) },
            ioAddRandom = bdev?.let { parseBool01(data["/sys/block/$it/queue/add_random"]) },
            ioRqAffinity = bdev?.let { data["/sys/block/$it/queue/rq_affinity"]?.toIntOrNull() },
            ioNrRequests = bdev?.let { data["/sys/block/$it/queue/nr_requests"]?.toIntOrNull() },
            ioNoMerges = bdev?.let { data["/sys/block/$it/queue/nomerges"]?.toIntOrNull() },
            ufsClkScale = ufs?.let { parseBool01(data["$it/clkscale_enable"]) },
            ufsClkGate = ufs?.let { parseBool01(data["$it/clkgate_enable"]) },
            tcpCongestion = data["/proc/sys/net/ipv4/tcp_congestion_control"],
            tcpAvailableCongestions = data["/proc/sys/net/ipv4/tcp_available_congestion_control"]
                ?.split(Regex("\\s+"))?.filter { it.isNotBlank() } ?: emptyList(),
            defaultQdisc = data["/proc/sys/net/core/default_qdisc"],
            tcpEcn = data["/proc/sys/net/ipv4/tcp_ecn"]?.toIntOrNull(),
            tcpPlb = parseBool01(data["/proc/sys/net/ipv4/tcp_plb_enabled"]),
            tcpFastOpen = data["/proc/sys/net/ipv4/tcp_fastopen"]?.toIntOrNull(),
            tcpTimestamps = parseBool01(data["/proc/sys/net/ipv4/tcp_timestamps"]),
            tcpSack = parseBool01(data["/proc/sys/net/ipv4/tcp_sack"]),
            powerEfficientWq = wqOn,
            selinuxEnforcing = parseBool01(data["/sys/fs/selinux/enforce"]),
            entropyAvail = data["/proc/sys/kernel/random/entropy_avail"]?.toIntOrNull(),
        )

        val mem = readRamBreakdown(data["/proc/meminfo"])
        val loadAvg = data["/proc/loadavg"]?.split(Regex("\\s+"))?.take(3)?.joinToString(" / ")

        val cpuPct = computeCpuUsagePct(data["/proc/stat"], clusterStates, profile)
        val gpuPct = gpuState?.utilizationPct?.toFloat()?.coerceIn(0f, 100f)
            ?: gpuState?.let { g ->
                val max = profile.gpu.availableFreqsKhz.lastOrNull()?.coerceAtLeast(1L) ?: 1L
                ((g.curKhz.toFloat() / max.toFloat()) * 100f).coerceIn(0f, 100f)
            } ?: 0f
        val ioMbSec = bdev?.let { computeIoMbSec(data["/sys/block/$it/stat"]) } ?: 0f

        return LiveSnapshot(
            clusters = clusterStates,
            gpu = gpuState,
            battery = battery,
            thermals = thermals,
            bclCounters = bcl,
            voltageMarginsUv = margins,
            leds = ledStates,
            system = system,
            ramUsedMb = mem.usedMb,
            ramTotalMb = mem.totalMb,
            ramCachedMb = mem.cachedMb,
            ramAvailMb = mem.availMb,
            loadAvg = loadAvg,
            cpuUsagePct = cpuPct,
            gpuUsagePct = gpuPct,
            ioThroughputMbSec = ioMbSec,
        )
    }

    private fun computeCpuUsagePct(
        procStat: String?,
        clusters: List<ClusterLiveState>,
        profile: HardwareProfile,
    ): Float {
        if (!procStat.isNullOrBlank()) {
            val first = procStat.lineSequence().firstOrNull { it.startsWith("cpu ") }
            if (first != null) {
                val nums = first.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
                if (nums.size >= 4) {
                    val idle = nums[3] + (nums.getOrNull(4) ?: 0L)
                    val total = nums.sum()
                    val dTotal = total - prevCpuTotal
                    val dIdle = idle - prevCpuIdle
                    val prevValid = prevCpuTotal >= 0L && dTotal > 0L
                    prevCpuTotal = total
                    prevCpuIdle = idle
                    if (prevValid) {
                        return (((dTotal - dIdle).toFloat() / dTotal.toFloat()) * 100f).coerceIn(0f, 100f)
                    }
                }
            }
        }
        if (clusters.isNotEmpty()) {
            var sum = 0f
            var count = 0
            for (c in clusters) {
                val ceil = profile.clusters.find { it.policyId == c.policyId }
                    ?.availableFreqsKhz?.lastOrNull()?.coerceAtLeast(1L) ?: c.maxKhz.coerceAtLeast(1L)
                if (c.curKhz > 0L) {
                    sum += (c.curKhz.toFloat() / ceil.toFloat()) * 100f
                    count++
                }
            }
            if (count > 0) return (sum / count).coerceIn(0f, 100f)
        }
        return 0f
    }

    private fun computeIoMbSec(blockStat: String?): Float {
        if (blockStat.isNullOrBlank()) return 0f
        val cols = blockStat.trim().split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }
        if (cols.size < 7) return 0f
        val sectors = cols[2] + cols[6]
        val now = SystemClock.elapsedRealtime()
        val prevSec = prevIoSectors
        val prevTs = prevIoTimestampMs
        prevIoSectors = sectors
        prevIoTimestampMs = now
        if (prevSec < 0L || prevTs < 0L || now <= prevTs || sectors < prevSec) return 0f
        val deltaBytes = (sectors - prevSec) * 512.0
        val deltaSec = (now - prevTs) / 1000.0
        return (deltaBytes / (1024.0 * 1024.0) / deltaSec).toFloat().coerceAtLeast(0f)
    }

    private fun buildBatteryState(profile: HardwareProfile, data: Map<String, String>): BatteryLiveState {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

        val sysCap = data["/sys/class/power_supply/battery/capacity"]?.toIntOrNull()
        val apiCap = intent?.let {
            val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level >= 0 && scale > 0) (level * 100) / scale else null
        }

        val sysTemp = data["/sys/class/power_supply/battery/temp"]?.toFloatOrNull()?.let { it / 10f }
        val apiTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?.takeIf { it != Int.MIN_VALUE }?.let { it / 10f }

        val rawVolt = data["/sys/class/power_supply/battery/voltage_now"]?.toLongOrNull()
        val sysVoltMv = rawVolt?.let { if (it > 100_000) (it / 1000L).toInt() else it.toInt() }
        val apiVoltMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)?.takeIf { it > 0 }

        val rawCurr = data["/sys/class/power_supply/battery/current_now"]?.toLongOrNull()
        val sysCurrMa = rawCurr?.let { if (abs(it) > 10_000) (it / 1000L).toInt() else it.toInt() }
        val apiCurrMa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?.takeIf { it != Int.MIN_VALUE }
            ?.let { if (abs(it) > 10_000) it / 1000 else it }

        val apiStatus = when (intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Unknown"
        }

        val voltMv = sysVoltMv ?: apiVoltMv ?: 0
        val currMa = sysCurrMa ?: apiCurrMa ?: 0
        val watts = (voltMv / 1000f) * (currMa / 1000f)

        val cdir = profile.charger.chargerDir
        val rawUsbV = data["/sys/class/power_supply/usb/voltage_now"]?.toLongOrNull()
        val rawUsbI = data["/sys/class/power_supply/usb/current_now"]?.toLongOrNull()
        val rawUsbVmax = data["/sys/class/power_supply/usb/voltage_max"]?.toLongOrNull()
        val rawUsbImax = data["/sys/class/power_supply/usb/current_max"]?.toLongOrNull()
        val usbVMv = rawUsbV?.let { if (it > 100_000) (it / 1000L).toInt() else it.toInt() }?.takeIf { it > 0 }
        val usbIMa = rawUsbI?.let { if (abs(it) > 10_000) (it / 1000L).toInt() else it.toInt() }?.takeIf { it > 0 }
        val usbMaxW = if (rawUsbVmax != null && rawUsbImax != null && rawUsbVmax > 0 && rawUsbImax > 0) {
            val v = if (rawUsbVmax > 100_000) rawUsbVmax / 1_000_000f else rawUsbVmax / 1000f
            val a = if (rawUsbImax > 10_000) rawUsbImax / 1_000_000f else rawUsbImax / 1000f
            (v * a).takeIf { it > 0.1f }
        } else {
            null
        }
        val usbType = cdir?.let { data["$it/charging_type"]?.takeIf { s -> s.isNotBlank() && s != "Unknown" } }
            ?: parseBracketSelection(data["/sys/class/power_supply/usb/usb_type"]).first?.takeIf { it != "Unknown" }

        return BatteryLiveState(
            capacityPct = sysCap ?: apiCap ?: 0,
            tempC = sysTemp ?: apiTemp ?: 0f,
            voltageMv = voltMv,
            currentMa = currMa,
            powerWatts = watts,
            status = data["/sys/class/power_supply/battery/status"]?.takeIf { it.isNotBlank() } ?: apiStatus,
            bypassCharging = cdir != null && data["$cdir/bypass_charging"] == "1",
            chargeCurrentLimitMa = cdir?.let { data["$it/charge_current_limit_ma"]?.toIntOrNull() },
            chargeVoltageLimitMv = cdir?.let { data["$it/charge_voltage_limit_mv"]?.toIntOrNull() },
            chargeStopLevel = cdir?.let { data["$it/charge_stop_level"]?.toIntOrNull() },
            chargeStartLevel = cdir?.let { data["$it/charge_start_level"]?.toIntOrNull() },
            adapterType = usbType,
            adapterVoltageMv = usbVMv,
            adapterCurrentMa = usbIMa,
            adapterMaxWatts = usbMaxW,
        )
    }

    private data class RamBreakdown(
        val usedMb: Long,
        val totalMb: Long,
        val cachedMb: Long,
        val availMb: Long,
    )

    private fun readRamBreakdown(meminfoRaw: String?): RamBreakdown {
        if (!meminfoRaw.isNullOrBlank()) {
            var totalKb = 0L
            var availKb = 0L
            var cachedKb = 0L
            for (line in meminfoRaw.lineSequence()) {
                when {
                    line.startsWith("MemTotal:") ->
                        totalKb = line.substringAfter(':').trim().substringBefore(' ').toLongOrNull() ?: 0L
                    line.startsWith("MemAvailable:") ->
                        availKb = line.substringAfter(':').trim().substringBefore(' ').toLongOrNull() ?: 0L
                    line.startsWith("Cached:") ->
                        cachedKb = line.substringAfter(':').trim().substringBefore(' ').toLongOrNull() ?: 0L
                }
            }
            if (totalKb > 0L) {
                return RamBreakdown(
                    usedMb = ((totalKb - availKb).coerceAtLeast(0L)) / 1024L,
                    totalMb = totalKb / 1024L,
                    cachedMb = cachedKb / 1024L,
                    availMb = availKb / 1024L,
                )
            }
        }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return RamBreakdown(0L, 0L, 0L, 0L)
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val totalMb = info.totalMem / (1024L * 1024L)
        val availMb = info.availMem / (1024L * 1024L)
        return RamBreakdown((totalMb - availMb).coerceAtLeast(0L), totalMb, 0L, availMb)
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

    /**
     * Writes and reads back the ACPM voltage margin in a single ~2 ms round-trip
     * (no full dashboard poll required).
     */
    suspend fun applyVoltageMarginFast(path: String, uv: Int, stepUv: Int = 6250): Pair<Boolean, Int> {
        val snapped = if (uv == 0) 0 else (uv / stepUv) * stepUv
        val (ok, readBack) = RootShell.writeAndReadFile(path, snapped.toString())
        val actual = readBack?.toIntOrNull() ?: snapped
        if (ok) {
            store.saveVoltageMargin(path, actual)
        }
        return ok to actual
    }

    suspend fun applyVoltagePreset(profile: HardwareProfile, targetUv: Int): Pair<Boolean, Map<String, Int>> {
        val step = profile.voltage.stepUv
        val snapped = if (targetUv == 0) 0 else (targetUv / step) * step
        val sb = StringBuilder()
        val targetDomains = profile.voltage.domains.filter { it.id in setOf("lit", "mid", "big", "dsu", "g3d", "g3dl2") }
        val domains = if (targetUv == 0) profile.voltage.domains else targetDomains
        for (d in domains) {
            val qPath = RootShell.shellQuote(d.marginPath)
            val writeExpr = if (snapped < 0) "printf '%s' '$snapped' > $qPath" else "echo '$snapped' > $qPath"
            sb.append("($writeExpr) 2>/dev/null || true\n")
        }
        val ok = RootShell.exec(sb.toString()).ok
        val updated = LinkedHashMap<String, Int>()
        if (targetUv == 0) {
            store.clearVoltageMargins()
            for (d in profile.voltage.domains) updated[d.id] = 0
        } else {
            for (d in domains) {
                store.saveVoltageMargin(d.marginPath, snapped)
                updated[d.id] = snapped
            }
        }
        return ok to updated
    }

    suspend fun resetAllVoltageMargins(profile: HardwareProfile): Boolean {
        return applyVoltagePreset(profile, 0).first
    }

    /**
     * Enables or disables iDroid & Virtualization performance mode:
     * - Disables Android's phantom process killer so iDroid's child iOS processes
     *   (launchd, SpringBoard, backboardd, etc.) aren't terminated.
     * - Raises vm.max_map_count to 262144 for large dyld shared cache & Mach-O mappings.
     * - Tunes Mali GPU capacity_headroom & schedutil rate_limit for 120 FPS Metal->Vulkan.
     * - Tunes kvm.halt_poll_ns (if exposed) for snappier AVF/KVM VM wake latency.
     */
    suspend fun setIdroidMode(profile: HardwareProfile, enabled: Boolean): Boolean {
        val cmds = StringBuilder()
        if (enabled) {
            cmds.appendLine("device_config set_sync_disabled_for_tests persistent 2>/dev/null || true")
            cmds.appendLine("device_config put activity_manager max_phantom_processes 2147483647 2>/dev/null || true")
            cmds.appendLine("settings put global settings_enable_monitor_phantom_procs false 2>/dev/null || true")
            cmds.appendLine("echo 262144 > /proc/sys/vm/max_map_count 2>/dev/null || true")
            cmds.appendLine("echo 0 > /proc/sys/vm/page-cluster 2>/dev/null || true")
            if (profile.hasPowerEfficientWq) {
                cmds.appendLine("echo N > /sys/module/workqueue/parameters/power_efficient 2>/dev/null || true")
            }
            for (c in profile.clusters) {
                cmds.appendLine("echo 500 > ${RootShell.shellQuote("${c.basePath}/schedutil/rate_limit_us")} 2>/dev/null || true")
            }
            if (profile.gpu.backend == GpuBackend.PIXEL_MALI && profile.gpu.hasHeadroom) {
                cmds.appendLine("echo 2500 > ${RootShell.shellQuote("${profile.gpu.basePath}/capacity_headroom")} 2>/dev/null || true")
            }
            if (profile.features.virtualization.hasKvmHaltPoll) {
                cmds.appendLine("echo 200000 > /sys/module/kvm/parameters/halt_poll_ns 2>/dev/null || true")
            }
        } else {
            cmds.appendLine("device_config set_sync_disabled_for_tests none 2>/dev/null || true")
            cmds.appendLine("device_config delete activity_manager max_phantom_processes 2>/dev/null || true")
            cmds.appendLine("settings put global settings_enable_monitor_phantom_procs true 2>/dev/null || true")
            cmds.appendLine("echo 65530 > /proc/sys/vm/max_map_count 2>/dev/null || true")
            if (profile.hasPowerEfficientWq) {
                cmds.appendLine("echo Y > /sys/module/workqueue/parameters/power_efficient 2>/dev/null || true")
            }
            for (c in profile.clusters) {
                cmds.appendLine("echo 2000 > ${RootShell.shellQuote("${c.basePath}/schedutil/rate_limit_us")} 2>/dev/null || true")
            }
            if (profile.gpu.backend == GpuBackend.PIXEL_MALI && profile.gpu.hasHeadroom) {
                cmds.appendLine("echo 1000 > ${RootShell.shellQuote("${profile.gpu.basePath}/capacity_headroom")} 2>/dev/null || true")
            }
        }
        val ok = RootShell.exec(cmds.toString()).ok
        if (ok) {
            store.idroidModeEnabled = enabled
        }
        return ok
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

    suspend fun resizeZram(sizeMb: Int): Boolean {
        val bytes = sizeMb.toLong() * 1024L * 1024L
        val cmd = if (sizeMb <= 0) {
            """
            swapoff /dev/block/zram0 2>/dev/null || true
            echo 1 > /sys/block/zram0/reset || exit 1
            """.trimIndent()
        } else {
            """
            ALGO=$(tr ' ' '\n' < /sys/block/zram0/comp_algorithm 2>/dev/null | grep '^\[' | tr -d '[]')
            swapoff /dev/block/zram0 2>/dev/null || true
            echo 1 > /sys/block/zram0/reset || exit 1
            [ -n "${'$'}ALGO" ] && echo "${'$'}ALGO" > /sys/block/zram0/comp_algorithm 2>/dev/null || true
            echo $bytes > /sys/block/zram0/disksize || exit 1
            mkswap /dev/block/zram0 >/dev/null || exit 1
            swapon /dev/block/zram0 || exit 1
            """.trimIndent()
        }
        val ok = RootShell.exec(cmd).ok
        if (ok) store.savedZramSizeMb = sizeMb
        return ok
    }

    suspend fun dropCaches(): Boolean {
        return RootShell.exec("sync && echo 3 > /proc/sys/vm/drop_caches").ok
    }

    suspend fun setSelinuxEnforcing(enforcing: Boolean): Boolean {
        val v = if (enforcing) "1" else "0"
        return RootShell.exec("setenforce $v").ok
    }

    suspend fun importProfile(preview: ProfileImportPreview, applyNow: Boolean): Pair<Int, Int> {
        store.clearAllTweaks()
        store.activeProfile = preview.activeProfile
        store.applyOnBoot = preview.applyOnBoot
        store.applyVoltageOnBoot = preview.applyVoltageOnBoot
        store.bootDelaySeconds = preview.bootDelaySeconds
        store.savedZramAlgo = preview.zramAlgo
        store.savedZramSizeMb = preview.zramSizeMb

        var applied = 0
        var failed = 0

        for ((path, value) in preview.sysfsTweaks) {
            store.saveSysfsTweak(path, value)
            if (applyNow && RootShell.isRootAvailable) {
                if (RootShell.writeFile(path, value)) applied++ else failed++
            }
        }
        for ((path, uv) in preview.voltageMargins) {
            store.saveVoltageMargin(path, uv)
            if (applyNow && RootShell.isRootAvailable) {
                if (RootShell.writeFile(path, uv.toString())) applied++ else failed++
            }
        }
        if (applyNow && RootShell.isRootAvailable && preview.zramSizeMb >= 0) {
            if (resizeZram(preview.zramSizeMb)) applied++ else failed++
        }
        if (applyNow && RootShell.isRootAvailable && preview.zramAlgo != null && preview.zramSizeMb != 0) {
            if (switchZramAlgorithm(preview.zramAlgo)) applied++ else failed++
        }
        return applied to failed
    }

    suspend fun applyProfile(profile: HardwareProfile, preset: TuningProfile) {
        val lastIdx = profile.clusters.lastIndex
        val writes = mutableListOf<Pair<String, String>>()
        when (preset) {
            TuningProfile.BALANCED -> {
                for (c in profile.clusters) {
                    c.availableFreqsKhz.firstOrNull()?.let { writes += "${c.basePath}/scaling_min_freq" to it.toString() }
                    c.availableFreqsKhz.lastOrNull()?.let { writes += "${c.basePath}/scaling_max_freq" to it.toString() }
                    if ("schedutil" in c.availableGovernors) {
                        writes += "${c.basePath}/scaling_governor" to "schedutil"
                    }
                }
                if (profile.gpu.backend == GpuBackend.PIXEL_MALI) {
                    profile.gpu.availableFreqsKhz.firstOrNull()?.let {
                        writes += "${profile.gpu.basePath}/scaling_min_freq" to it.toString()
                    }
                    profile.gpu.availableFreqsKhz.lastOrNull()?.let {
                        writes += "${profile.gpu.basePath}/scaling_max_freq" to it.toString()
                    }
                }
                if (profile.hasPowerEfficientWq) writes += "/sys/module/workqueue/parameters/power_efficient" to "Y"
                if (profile.features.hasBbr) {
                    writes += "/proc/sys/net/ipv4/tcp_congestion_control" to "bbr"
                    writes += "/proc/sys/net/core/default_qdisc" to "fq"
                }
                if (profile.features.hasMglru) writes += "/sys/kernel/mm/lru_gen/enabled" to "7"
            }

            TuningProfile.BATTERY -> {
                for ((idx, c) in profile.clusters.withIndex()) {
                    c.availableFreqsKhz.firstOrNull()?.let { writes += "${c.basePath}/scaling_min_freq" to it.toString() }
                    val capIdx = if (idx == lastIdx && c.availableFreqsKhz.size > 4) {
                        (c.availableFreqsKhz.size * 2) / 3
                    } else if (idx > 0 && c.availableFreqsKhz.size > 3) {
                        (c.availableFreqsKhz.size * 3) / 4
                    } else {
                        c.availableFreqsKhz.lastIndex
                    }
                    c.availableFreqsKhz.getOrNull(capIdx)?.let {
                        writes += "${c.basePath}/scaling_max_freq" to it.toString()
                    }
                }
                if (profile.gpu.backend == GpuBackend.PIXEL_MALI && profile.gpu.availableFreqsKhz.size > 4) {
                    val cap = profile.gpu.availableFreqsKhz[(profile.gpu.availableFreqsKhz.size * 2) / 3]
                    writes += "${profile.gpu.basePath}/scaling_min_freq" to profile.gpu.availableFreqsKhz.first().toString()
                    writes += "${profile.gpu.basePath}/scaling_max_freq" to cap.toString()
                }
                if (profile.hasPowerEfficientWq) writes += "/sys/module/workqueue/parameters/power_efficient" to "Y"
            }

            TuningProfile.PERFORMANCE -> {
                for (c in profile.clusters) {
                    c.availableFreqsKhz.firstOrNull()?.let { writes += "${c.basePath}/scaling_min_freq" to it.toString() }
                    c.availableFreqsKhz.lastOrNull()?.let { writes += "${c.basePath}/scaling_max_freq" to it.toString() }
                    if ("schedutil" in c.availableGovernors) {
                        writes += "${c.basePath}/scaling_governor" to "schedutil"
                        writes += "${c.basePath}/schedutil/rate_limit_us" to "1000"
                    }
                }
                if (profile.gpu.backend == GpuBackend.PIXEL_MALI) {
                    profile.gpu.availableFreqsKhz.lastOrNull()?.let {
                        writes += "${profile.gpu.basePath}/scaling_max_freq" to it.toString()
                    }
                    if (profile.gpu.hasHeadroom) writes += "${profile.gpu.basePath}/capacity_headroom" to "2000"
                }
                if (profile.hasPowerEfficientWq) writes += "/sys/module/workqueue/parameters/power_efficient" to "N"
            }

            TuningProfile.GAMING -> {
                for ((idx, c) in profile.clusters.withIndex()) {
                    val minIdx = if (idx > 0 && c.availableFreqsKhz.size > 4) 2 else 0
                    c.availableFreqsKhz.getOrNull(minIdx)?.let {
                        writes += "${c.basePath}/scaling_min_freq" to it.toString()
                    }
                    c.availableFreqsKhz.lastOrNull()?.let {
                        writes += "${c.basePath}/scaling_max_freq" to it.toString()
                    }
                }
                if (profile.gpu.backend == GpuBackend.PIXEL_MALI && profile.gpu.availableFreqsKhz.size > 3) {
                    val floor = profile.gpu.availableFreqsKhz[profile.gpu.availableFreqsKhz.size / 3]
                    writes += "${profile.gpu.basePath}/scaling_min_freq" to floor.toString()
                    writes += "${profile.gpu.basePath}/scaling_max_freq" to profile.gpu.availableFreqsKhz.last().toString()
                    if (profile.gpu.hasHeadroom) writes += "${profile.gpu.basePath}/capacity_headroom" to "3000"
                }
                if (profile.hasPowerEfficientWq) writes += "/sys/module/workqueue/parameters/power_efficient" to "N"
            }
        }

        // Batch all profile writes in ONE shell call so applying a profile is instant!
        val sb = StringBuilder()
        for ((p, v) in writes) {
            sb.append("echo ").append(RootShell.shellQuote(v)).append(" > ").append(RootShell.shellQuote(p)).append(" 2>/dev/null || true\n")
            store.saveSysfsTweak(p, v)
        }
        RootShell.exec(sb.toString())
        store.activeProfile = preset.title
    }

    private fun parseBool01(raw: String?): Boolean? {
        val v = raw?.trim() ?: return null
        return when {
            v == "1" || v.equals("Y", ignoreCase = true) || v.equals("true", ignoreCase = true) -> true
            v == "0" || v.equals("N", ignoreCase = true) || v.equals("false", ignoreCase = true) -> false
            else -> null
        }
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

    companion object {
        private val BCL_COUNTER_NAMES = listOf(
            "vdroop1_count",
            "vdroop2_count",
            "batoilo_count",
            "ocp_cpu1_count",
            "ocp_cpu2_count",
            "ocp_gpu_count",
            "ocp_tpu_count",
        )
    }
}
