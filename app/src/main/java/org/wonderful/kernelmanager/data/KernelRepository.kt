package org.wonderful.kernelmanager.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import org.wonderful.kernelmanager.hardware.GpuBackend
import org.wonderful.kernelmanager.hardware.HardwareProfile
import org.wonderful.kernelmanager.hardware.SocFamily
import org.wonderful.kernelmanager.root.RootShell
import org.wonderful.kernelmanager.root.WonderfulCtl
import kotlin.math.abs

data class ClusterLiveState(
    val policyId: Int,
    val curKhz: Long,
    val minKhz: Long,
    val maxKhz: Long,
    val governor: String,
    val schedutilRateLimitUs: Long?,
    val schedutilUpRateLimitUs: Long? = null,
    val schedutilDownRateLimitUs: Long? = null,
    val rateLimitGov: String = "schedutil",
)

data class GpuLiveState(
    val curKhz: Long,
    val minKhz: Long,
    val maxKhz: Long,
    val governor: String,
    val utilizationPct: Int?,
    val headroom: Int?,
    val powerPolicy: String?,
    val availablePowerPolicies: List<String> = emptyList(),
    val historyDepth: Int? = null,
    val dvfsPeriodMs: Int? = null,
    val shaderPwroffUs: Int? = null,
    val idleHysteresisUs: Int? = null,
    val highspeedClockKhz: Long? = null,
    val highspeedLoad: Int? = null,
    val adrenoThrottling: Boolean? = null,
    val adrenoBoost: Int? = null,
    val adrenoForceClk: Boolean? = null,
    val adrenoForceBus: Boolean? = null,
    val adrenoDefaultPwrlevel: Int? = null,
)

data class OdpmRailPower(
    val label: String,
    val powerMw: Float,
)

data class OdpmPowerSnapshot(
    val totalMw: Float,
    val rails: List<OdpmRailPower>,
)

data class DevfreqBusLiveState(
    val name: String,
    val curFreqHz: Long,
    val minFreqHz: Long,
    val maxFreqHz: Long,
    val governor: String?,
)

data class DisplayLiveState(
    val refreshRateHz: Int? = null,
    val minVrefreshHz: Int? = null,
    val hbmMode: Int? = null,
    val dimmingOn: Boolean? = null,
    val aclMode: Int? = null,
    val cabcMode: Int? = null,
    val kcalEnabled: Boolean? = null,
    val kcalR: Int? = null,
    val kcalG: Int? = null,
    val kcalB: Int? = null,
    val kcalSat: Int? = null,
    val kcalCont: Int? = null,
    val kcalVal: Int? = null,
    val kcalHue: Int? = null,
    val mdnieMode: Int? = null,
    val mdnieScenario: Int? = null,
)

data class AndroidDisplaySettings(
    val minRefreshRate: Float? = null,
    val peakRefreshRate: Float? = null,
    val windowAnimScale: Float? = null,
    val transitionAnimScale: Float? = null,
    val animatorDurationScale: Float? = null,
)

enum class MemoryCleanMode(val label: String) {
    DROP_CACHES("Drop caches"),
    COMPACT("Compact RAM"),
    TRIM_BG_APPS("Trim background apps"),
    FULL("Full clean"),
}

data class MemoryCleanResult(
    val ok: Boolean,
    val freedMb: Long,
    val availAfterMb: Long,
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
    val genericSuspended: Boolean? = null,
    val fallbackCurrentLimitMa: Int? = null,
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
    val uclampMin: Int? = null,
    val uclampMax: Int? = null,
    val schedAutogroup: Boolean? = null,
    val schedChildRunsFirst: Boolean? = null,
    val schedBore: Boolean? = null,
    val exynosHotplug: Boolean? = null,
    val exynosCstate: Boolean? = null,
    val ksmRun: Int? = null,
    val ksmPagesToScan: Int? = null,
    val ksmSleepMs: Int? = null,
    val ksmPagesSharing: Long? = null,
    val ksmPagesShared: Long? = null,
    val wbtLatUsec: Int? = null,
    val fsyncEnabled: Boolean? = null,
    val printkLevel: Int? = null,
    val entropyReadThresh: Int? = null,
    val entropyWriteThresh: Int? = null,
    val wakelockStates: Map<String, Boolean> = emptyMap(),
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
    val display: DisplayLiveState = DisplayLiveState(),
    val devfreqBuses: List<DevfreqBusLiveState> = emptyList(),
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val ramCachedMb: Long,
    val ramAvailMb: Long,
    val loadAvg: String?,
    val cpuUsagePct: Float,
    val gpuUsagePct: Float,
    val ioThroughputMbSec: Float,
    val ioReadMbSec: Float = 0f,
    val ioWriteMbSec: Float = 0f,
    val odpmPower: OdpmPowerSnapshot? = null,
)

enum class ThermalMode(val title: String, val shortLabel: String, val subtitle: String) {
    STOCK(
        title = "Stock",
        shortLabel = "Stock",
        subtitle = "Default Pixel thermal-hal skin & charger throttling (37–45°C)",
    ),
    RELAXED(
        title = "Relaxed",
        shortLabel = "Relaxed",
        subtitle = "Pixel game thermal profile: disables 37–43°C CPU skin throttling; keeps thermal-hal, 45°C SoC/GPU & charger limits active",
    ),
    BYPASS(
        title = "Bypass Soft Throttling",
        shortLabel = "Bypass Soft",
        subtitle = "Disables thermal-hal soft cooling via vendor.disable.thermalhal.control=1 while keeping IThermal & 115°C hardware safety active",
    );

    fun subtitleFor(soc: SocFamily): String = if (soc == SocFamily.EXYNOS_9810) {
        when (this) {
            STOCK -> "Default Exynos TMU / IPA control (85/90°C passive trips, 2 W sustainable power)"
            RELAXED -> "Raises Exynos IPA control trips to 93/96°C (3 W sustainable power) & clears soft cooling caps"
            BYPASS -> "Raises Exynos IPA passive trips to 100/105°C (4.5 W sustainable power; 115°C hardware safety active)"
        }
    } else {
        subtitle
    }
}

enum class TuningProfile(val title: String, val subtitle: String) {
    BATTERY("Daily Battery", "Lowest Little idle floor (324 MHz), gentle Prime/Mid cap, stock MIF/DSU/GPU & Stock thermals"),
    BALANCED("Balanced", "Stock 820 MHz Little floor, full burst clocks, BBRv3 + fq, MGLRU & Stock thermals"),
    PERFORMANCE("Performance", "Fast 1 ms schedutil, elevated MIF/DSU/GPU floors & 10 ms Mali DVFS"),
    GAMING("Gaming & VM", "High CPU/GPU/MIF/DSU floors, 8 ms Mali DVFS, Relaxed thermals & iDroid/KVM flags");

    fun subtitleFor(soc: SocFamily): String = when (soc) {
        SocFamily.EXYNOS_9810 -> when (this) {
            BATTERY -> "Lowest A55 idle floor, gentle M3 & Mali-G72 cap, stock MIF & Stock Exynos TMU"
            BALANCED -> "Balanced A55/M3 clocks, unlocked Mali-G72 DVFS, BBR + fq & Stock Exynos TMU"
            PERFORMANCE -> "Fast 1 ms schedutil, elevated MIF/Mali-G72 floors & Stock Exynos TMU"
            GAMING -> "High A55/M3/Mali-G72/MIF floors, Relaxed Exynos IPA thermals & KVM/THP flags"
        }
        SocFamily.SNAPDRAGON -> when (this) {
            BATTERY -> "Lowest CPU/Adreno idle floors, gentle big/prime cap & power-efficient workqueues"
            BALANCED -> "Stock CPU/Adreno range, responsive walt/schedutil, BBR + fq & MGLRU"
            PERFORMANCE -> "Fast 1 ms walt/schedutil ramp, elevated Adreno floor & high I/O affinity"
            GAMING -> "High CPU/Adreno floors, KGSL throttling off, fast 0.5 ms ramp & iDroid/VM flags"
        }
        SocFamily.MEDIATEK, SocFamily.GENERIC -> when (this) {
            BATTERY -> "Lowest CPU/GPU idle floors, gentle big-core cap & power-efficient workqueues"
            BALANCED -> "Stock CPU/GPU range, balanced governor ramp, BBR + fq & MGLRU"
            PERFORMANCE -> "Fast 1 ms governor ramp, elevated GPU floor & high I/O affinity"
            GAMING -> "High CPU/GPU floors, fast 0.5 ms ramp, THP madvise & iDroid/VM flags"
        }
        SocFamily.TENSOR_G4, SocFamily.TENSOR_LEGACY -> subtitle
    }
}

class KernelRepository(
    private val context: Context,
    private val store: SettingsStore,
) {
    private var prevCpuTotal: Long = -1L
    private var prevCpuIdle: Long = -1L
    private var prevIoReadSectors: Long = -1L
    private var prevIoWriteSectors: Long = -1L
    private var prevIoTimestampMs: Long = -1L
    private var prevOdpmSamples: Map<String, Pair<Long, Long>> = emptyMap()
    private var lastOdpmSnapshot: OdpmPowerSnapshot? = null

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
            paths += "${c.basePath}/schedutil/up_rate_limit_us"
            paths += "${c.basePath}/schedutil/down_rate_limit_us"
            if ("walt" in c.availableGovernors) {
                paths += "${c.basePath}/walt/up_rate_limit_us"
                paths += "${c.basePath}/walt/down_rate_limit_us"
            }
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
                if (profile.gpu.hasHistoryDepth) paths += "$g/capacity_history_depth"
                if (profile.gpu.hasPowerPolicy) paths += "$g/power_policy"
                if (profile.gpu.hasDvfsPeriod) paths += "$g/dvfs_period"
                if (profile.gpu.hasShaderPwroffTimeout) paths += "$g/mcu_shader_pwroff_timeout"
                if (profile.gpu.hasIdleHysteresis) paths += "$g/idle_hysteresis_time"
            }
            GpuBackend.EXYNOS_MALI -> {
                val g = profile.gpu.basePath
                paths += "$g/clock"
                paths += "$g/${profile.gpu.minClockNode}"
                paths += "$g/${profile.gpu.maxClockNode}"
                paths += "$g/dvfs_governor"
                paths += "$g/utilization"
                if (profile.gpu.hasPowerPolicy) paths += "$g/power_policy"
                if (profile.gpu.hasHighspeedClock) paths += "$g/highspeed_clock"
                if (profile.gpu.hasHighspeedLoad) paths += "$g/highspeed_load"
            }
            GpuBackend.ADRENO_KGSL -> {
                val g = profile.gpu.basePath
                paths += "$g/devfreq/cur_freq"
                paths += "$g/devfreq/min_freq"
                paths += "$g/devfreq/max_freq"
                paths += "$g/devfreq/governor"
                if (profile.gpu.hasAdrenoBusyPct) paths += "$g/gpu_busy_percentage"
                if (profile.gpu.hasAdrenoThrottling) paths += "$g/throttling"
                if (profile.gpu.hasAdrenoBoost) paths += "$g/adrenoboost"
                if (profile.gpu.hasAdrenoForceClk) paths += "$g/force_clk_on"
                if (profile.gpu.hasAdrenoForceBus) paths += "$g/force_bus_on"
                if (profile.gpu.hasAdrenoPwrlevel) paths += "$g/default_pwrlevel"
            }
            GpuBackend.GENERIC_DEVFREQ -> {
                val g = profile.gpu.basePath
                paths += "$g/cur_freq"
                paths += "$g/min_freq"
                paths += "$g/max_freq"
                paths += "$g/governor"
            }
            GpuBackend.NONE -> Unit
        }

        var usesSupercallVolt = false
        for (d in profile.voltage.domains) {
            if (WonderfulCtl.isSupercallVoltPath(d.marginPath)) {
                usesSupercallVolt = true
            } else {
                paths += d.marginPath
            }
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
        profile.charger.genericSuspendPath?.let { paths += it }
        if (!profile.charger.hasChargeCurrentLimit) {
            profile.charger.fallbackCurrentLimitPath?.let { paths += it }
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
        val misc = profile.miscControl
        if (misc.hasWbtLat && profile.blockDevice != null) {
            paths += "/sys/block/${profile.blockDevice}/queue/wbt_lat_usec"
        }
        if (misc.hasUclamp) {
            paths += "/proc/sys/kernel/sched_util_clamp_min"
            paths += "/proc/sys/kernel/sched_util_clamp_max"
        }
        if (misc.hasSchedAutogroup) paths += "/proc/sys/kernel/sched_autogroup_enabled"
        if (misc.hasSchedChildRunsFirst) paths += "/proc/sys/kernel/sched_child_runs_first"
        if (misc.hasSchedBore) paths += "/proc/sys/kernel/sched_bore"
        if (profile.hasExynosHotplug) paths += "/sys/power/cpuhotplug/enabled"
        if (profile.hasExynosCstate) paths += "/sys/power/cstate_control"
        if (misc.hasKsm) {
            paths += "/sys/kernel/mm/ksm/run"
            paths += "/sys/kernel/mm/ksm/pages_to_scan"
            paths += "/sys/kernel/mm/ksm/sleep_millisecs"
            paths += "/sys/kernel/mm/ksm/pages_sharing"
            paths += "/sys/kernel/mm/ksm/pages_shared"
        }
        misc.fsyncPath?.let { paths += it }
        if (misc.hasPrintk) paths += "/proc/sys/kernel/printk"
        if (misc.hasEntropyThresholds) {
            paths += "/proc/sys/kernel/random/read_wakeup_threshold"
            paths += "/proc/sys/kernel/random/write_wakeup_threshold"
        }
        for ((_, wp) in misc.wakelockParams) paths += wp

        val dc = profile.displayControl
        dc.backlightDir?.let { bl ->
            if (dc.hasHbmMode) paths += "$bl/hbm_mode"
            if (dc.hasDimmingOn) paths += "$bl/dimming_on"
            if (dc.hasAclMode) paths += "$bl/acl_mode"
            if (dc.hasCabcMode) paths += "$bl/cabc_mode"
        }
        dc.panelDir?.let { pdir ->
            if (dc.hasRefreshRate) paths += "$pdir/refresh_rate"
            if (dc.hasMinVrefresh) paths += "$pdir/min_vrefresh"
        }
        dc.kcalDir?.let { k ->
            paths += "$k/kcal_enable"
            paths += "$k/kcal"
            paths += "$k/kcal_sat"
            paths += "$k/kcal_cont"
            paths += "$k/kcal_val"
            paths += "$k/kcal_hue"
        }
        dc.mdnieDir?.let { m ->
            paths += "$m/mode"
            paths += "$m/scenario"
        }
        for (bus in profile.devfreqBuses) {
            paths += "${bus.basePath}/cur_freq"
            paths += "${bus.basePath}/${bus.minFreqNode}"
            paths += "${bus.basePath}/max_freq"
            paths += "${bus.basePath}/governor"
        }

        for (odpm in profile.odpmEnergyPaths) {
            paths += odpm
        }

        // Single round-trip; only /proc/meminfo and ODPM energy_value need full multiline cat.
        val multiline = buildSet {
            add("/proc/meminfo")
            addAll(profile.odpmEnergyPaths)
            if (profile.gpu.backend == GpuBackend.EXYNOS_MALI) {
                add("${profile.gpu.basePath}/dvfs_governor")
            }
        }
        val data = RootShell.readFiles(paths, multilinePaths = multiline)

        val clusterStates = profile.clusters.map { c ->
            val gov = data["${c.basePath}/scaling_governor"] ?: "unknown"
            val waltUp = data["${c.basePath}/walt/up_rate_limit_us"]?.toLongOrNull()
            val waltDown = data["${c.basePath}/walt/down_rate_limit_us"]?.toLongOrNull()
            val suRate = data["${c.basePath}/schedutil/rate_limit_us"]?.toLongOrNull()
            val suUp = data["${c.basePath}/schedutil/up_rate_limit_us"]?.toLongOrNull()
            val suDown = data["${c.basePath}/schedutil/down_rate_limit_us"]?.toLongOrNull()
            val useWalt = gov == "walt" || (suRate == null && suUp == null && suDown == null && (waltUp != null || waltDown != null))
            ClusterLiveState(
                policyId = c.policyId,
                curKhz = data["${c.basePath}/scaling_cur_freq"]?.toLongOrNull() ?: 0L,
                minKhz = data["${c.basePath}/scaling_min_freq"]?.toLongOrNull() ?: 0L,
                maxKhz = data["${c.basePath}/scaling_max_freq"]?.toLongOrNull() ?: 0L,
                governor = gov,
                schedutilRateLimitUs = if (useWalt) null else suRate,
                schedutilUpRateLimitUs = if (useWalt) waltUp else suUp,
                schedutilDownRateLimitUs = if (useWalt) waltDown else suDown,
                rateLimitGov = if (useWalt) "walt" else "schedutil",
            )
        }

        val gpuState = when (profile.gpu.backend) {
            GpuBackend.PIXEL_MALI -> {
                val g = profile.gpu.basePath
                val (polCur, polAvail) = parseBracketSelection(data["$g/power_policy"])
                GpuLiveState(
                    curKhz = data["$g/cur_freq"]?.toLongOrNull() ?: 0L,
                    minKhz = data["$g/scaling_min_freq"]?.toLongOrNull() ?: 0L,
                    maxKhz = data["$g/scaling_max_freq"]?.toLongOrNull() ?: 0L,
                    governor = data["$g/governor"] ?: "unknown",
                    utilizationPct = data["$g/utilization"]?.toIntOrNull(),
                    headroom = data["$g/capacity_headroom"]?.toIntOrNull(),
                    powerPolicy = polCur,
                    availablePowerPolicies = polAvail,
                    historyDepth = data["$g/capacity_history_depth"]?.toIntOrNull(),
                    dvfsPeriodMs = data["$g/dvfs_period"]?.toIntOrNull(),
                    shaderPwroffUs = data["$g/mcu_shader_pwroff_timeout"]?.toIntOrNull(),
                    idleHysteresisUs = data["$g/idle_hysteresis_time"]?.toIntOrNull(),
                )
            }
            GpuBackend.EXYNOS_MALI -> {
                val g = profile.gpu.basePath
                val (polCur, polAvail) = parseBracketSelection(data["$g/power_policy"])
                val rawMin = data["$g/${profile.gpu.minClockNode}"]?.toLongOrNull() ?: -1L
                val rawMax = data["$g/${profile.gpu.maxClockNode}"]?.toLongOrNull() ?: -1L
                val minKhz = if (rawMin > 0L) rawMin else (profile.gpu.availableFreqsKhz.firstOrNull() ?: 0L)
                val maxKhz = if (rawMax > 0L) rawMax else (profile.gpu.availableFreqsKhz.lastOrNull() ?: 0L)
                val govRaw = data["$g/dvfs_governor"]
                val currentGov = govRaw?.lineSequence()
                    ?.map { it.trim() }
                    ?.firstOrNull { it.startsWith("[Current Governor]") }
                    ?.removePrefix("[Current Governor]")
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: govRaw?.lineSequence()?.map { it.trim() }?.firstOrNull { it.isNotEmpty() }
                    ?: "unknown"
                GpuLiveState(
                    curKhz = data["$g/clock"]?.toLongOrNull() ?: 0L,
                    minKhz = minKhz,
                    maxKhz = maxKhz,
                    governor = currentGov,
                    utilizationPct = data["$g/utilization"]?.toIntOrNull(),
                    headroom = null,
                    powerPolicy = polCur,
                    availablePowerPolicies = polAvail,
                    highspeedClockKhz = data["$g/highspeed_clock"]?.toLongOrNull(),
                    highspeedLoad = data["$g/highspeed_load"]?.toIntOrNull(),
                )
            }
            GpuBackend.ADRENO_KGSL -> {
                val g = profile.gpu.basePath
                val div = profile.gpu.freqWriteMultiplier.coerceAtLeast(1L)
                fun toKhz(raw: String?): Long = (raw?.toLongOrNull() ?: 0L) / div
                val busyPct = data["$g/gpu_busy_percentage"]
                    ?.trim()
                    ?.takeWhile { it.isDigit() }
                    ?.toIntOrNull()
                    ?.coerceIn(0, 100)
                GpuLiveState(
                    curKhz = toKhz(data["$g/devfreq/cur_freq"]),
                    minKhz = toKhz(data["$g/devfreq/min_freq"]),
                    maxKhz = toKhz(data["$g/devfreq/max_freq"]),
                    governor = data["$g/devfreq/governor"]?.trim()?.takeIf { it.isNotEmpty() } ?: "unknown",
                    utilizationPct = busyPct,
                    headroom = null,
                    powerPolicy = null,
                    adrenoThrottling = parseBool01(data["$g/throttling"]),
                    adrenoBoost = data["$g/adrenoboost"]?.trim()?.toIntOrNull(),
                    adrenoForceClk = parseBool01(data["$g/force_clk_on"]),
                    adrenoForceBus = parseBool01(data["$g/force_bus_on"]),
                    adrenoDefaultPwrlevel = data["$g/default_pwrlevel"]?.trim()?.toIntOrNull(),
                )
            }
            GpuBackend.GENERIC_DEVFREQ -> {
                val g = profile.gpu.basePath
                val div = profile.gpu.freqWriteMultiplier.coerceAtLeast(1L)
                fun toKhz(raw: String?): Long = (raw?.toLongOrNull() ?: 0L) / div
                GpuLiveState(
                    curKhz = toKhz(data["$g/cur_freq"]),
                    minKhz = toKhz(data["$g/min_freq"]),
                    maxKhz = toKhz(data["$g/max_freq"]),
                    governor = data["$g/governor"]?.trim()?.takeIf { it.isNotEmpty() } ?: "unknown",
                    utilizationPct = null,
                    headroom = null,
                    powerPolicy = null,
                )
            }
            GpuBackend.NONE -> null
        }

        val margins = LinkedHashMap<String, Int>()
        if (usesSupercallVolt) {
            val scMargins = WonderfulCtl.getAllVoltageMargins()
            for (d in profile.voltage.domains) {
                margins[d.id] = scMargins[d.id] ?: 0
            }
        } else {
            for (d in profile.voltage.domains) {
                margins[d.id] = data[d.marginPath]?.toIntOrNull() ?: 0
            }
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
            uclampMin = data["/proc/sys/kernel/sched_util_clamp_min"]?.toIntOrNull(),
            uclampMax = data["/proc/sys/kernel/sched_util_clamp_max"]?.toIntOrNull(),
            schedAutogroup = parseBool01(data["/proc/sys/kernel/sched_autogroup_enabled"]),
            schedChildRunsFirst = parseBool01(data["/proc/sys/kernel/sched_child_runs_first"]),
            schedBore = parseBool01(data["/proc/sys/kernel/sched_bore"]),
            exynosHotplug = parseBool01(data["/sys/power/cpuhotplug/enabled"]),
            exynosCstate = parseBool01(data["/sys/power/cstate_control"]),
            ksmRun = data["/sys/kernel/mm/ksm/run"]?.toIntOrNull(),
            ksmPagesToScan = data["/sys/kernel/mm/ksm/pages_to_scan"]?.toIntOrNull(),
            ksmSleepMs = data["/sys/kernel/mm/ksm/sleep_millisecs"]?.toIntOrNull(),
            ksmPagesSharing = data["/sys/kernel/mm/ksm/pages_sharing"]?.toLongOrNull(),
            ksmPagesShared = data["/sys/kernel/mm/ksm/pages_shared"]?.toLongOrNull(),
            wbtLatUsec = bdev?.let { data["/sys/block/$it/queue/wbt_lat_usec"]?.toIntOrNull() },
            fsyncEnabled = misc.fsyncPath?.let { parseBool01(data[it]) },
            printkLevel = data["/proc/sys/kernel/printk"]?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.toIntOrNull(),
            entropyReadThresh = data["/proc/sys/kernel/random/read_wakeup_threshold"]?.toIntOrNull(),
            entropyWriteThresh = data["/proc/sys/kernel/random/write_wakeup_threshold"]?.toIntOrNull(),
            wakelockStates = misc.wakelockParams.mapNotNull { (_, wp) ->
                parseBool01(data[wp])?.let { wp to it }
            }.toMap(),
        )

        val kcalParts = dc.kcalDir?.let { data["$it/kcal"]?.trim()?.split(Regex("\\s+"))?.mapNotNull { n -> n.toIntOrNull() } }
        val displayState = DisplayLiveState(
            refreshRateHz = dc.panelDir?.let { data["$it/refresh_rate"]?.toIntOrNull() },
            minVrefreshHz = dc.panelDir?.let { data["$it/min_vrefresh"]?.toIntOrNull() },
            hbmMode = dc.backlightDir?.let { data["$it/hbm_mode"]?.toIntOrNull() },
            dimmingOn = dc.backlightDir?.let { parseBool01(data["$it/dimming_on"]) },
            aclMode = dc.backlightDir?.let { data["$it/acl_mode"]?.toIntOrNull() },
            cabcMode = dc.backlightDir?.let { data["$it/cabc_mode"]?.toIntOrNull() },
            kcalEnabled = dc.kcalDir?.let { parseBool01(data["$it/kcal_enable"]) },
            kcalR = kcalParts?.getOrNull(0),
            kcalG = kcalParts?.getOrNull(1),
            kcalB = kcalParts?.getOrNull(2),
            kcalSat = dc.kcalDir?.let { data["$it/kcal_sat"]?.toIntOrNull() },
            kcalCont = dc.kcalDir?.let { data["$it/kcal_cont"]?.toIntOrNull() },
            kcalVal = dc.kcalDir?.let { data["$it/kcal_val"]?.toIntOrNull() },
            kcalHue = dc.kcalDir?.let { data["$it/kcal_hue"]?.toIntOrNull() },
            mdnieMode = dc.mdnieDir?.let { data["$it/mode"]?.trim()?.substringBefore(' ')?.toIntOrNull() },
            mdnieScenario = dc.mdnieDir?.let { data["$it/scenario"]?.trim()?.substringBefore(' ')?.toIntOrNull() },
        )

        val devfreqStates = profile.devfreqBuses.map { bus ->
            DevfreqBusLiveState(
                name = bus.name,
                curFreqHz = data["${bus.basePath}/cur_freq"]?.toLongOrNull() ?: 0L,
                minFreqHz = data["${bus.basePath}/${bus.minFreqNode}"]?.toLongOrNull() ?: 0L,
                maxFreqHz = data["${bus.basePath}/max_freq"]?.toLongOrNull() ?: 0L,
                governor = data["${bus.basePath}/governor"]?.trim()?.takeIf { it.isNotEmpty() },
            )
        }

        val mem = readRamBreakdown(data["/proc/meminfo"])
        val loadAvg = data["/proc/loadavg"]?.split(Regex("\\s+"))?.take(3)?.joinToString(" / ")

        val cpuPct = computeCpuUsagePct(data["/proc/stat"], clusterStates, profile)
        val gpuPct = gpuState?.utilizationPct?.toFloat()?.coerceIn(0f, 100f)
            ?: gpuState?.let { g ->
                val max = profile.gpu.availableFreqsKhz.lastOrNull()?.coerceAtLeast(1L) ?: 1L
                ((g.curKhz.toFloat() / max.toFloat()) * 100f).coerceIn(0f, 100f)
            } ?: 0f
        val (ioReadMb, ioWriteMb) = bdev?.let { computeIoMbSec(data["/sys/block/$it/stat"]) } ?: (0f to 0f)
        val odpmPower = computeOdpmPower(profile.odpmEnergyPaths, data)

        return LiveSnapshot(
            clusters = clusterStates,
            gpu = gpuState,
            battery = battery,
            thermals = thermals,
            bclCounters = bcl,
            voltageMarginsUv = margins,
            leds = ledStates,
            system = system,
            display = displayState,
            devfreqBuses = devfreqStates,
            ramUsedMb = mem.usedMb,
            ramTotalMb = mem.totalMb,
            ramCachedMb = mem.cachedMb,
            ramAvailMb = mem.availMb,
            loadAvg = loadAvg,
            cpuUsagePct = cpuPct,
            gpuUsagePct = gpuPct,
            ioThroughputMbSec = ioReadMb + ioWriteMb,
            ioReadMbSec = ioReadMb,
            ioWriteMbSec = ioWriteMb,
            odpmPower = odpmPower,
        )
    }

    private fun computeOdpmPower(
        odpmPaths: List<String>,
        data: Map<String, String>,
    ): OdpmPowerSnapshot? {
        if (odpmPaths.isEmpty()) return null
        val curSamples = LinkedHashMap<String, Pair<Long, Long>>()
        var curTsMs = -1L
        for (p in odpmPaths) {
            val raw = data[p] ?: continue
            for (line in raw.lineSequence()) {
                val tStart = line.indexOf("(T=")
                if (tStart > 0) {
                    val tEnd = line.indexOf(')', tStart + 3)
                    if (tEnd > tStart + 3) {
                        curTsMs = line.substring(tStart + 3, tEnd).trim().toLongOrNull() ?: curTsMs
                    }
                }
                val lb = line.indexOf('[')
                val rb = line.indexOf(']', lb + 1)
                val comma = line.indexOf(',', rb + 1)
                if (lb >= 0 && rb > lb + 1 && comma > rb) {
                    val rail = line.substring(lb + 1, rb).trim()
                    val energyUj = line.substring(comma + 1).trim().toLongOrNull() ?: continue
                    if (curTsMs > 0L) {
                        curSamples[rail] = curTsMs to energyUj
                    }
                }
            }
        }
        if (curSamples.isEmpty()) return lastOdpmSnapshot
        val prev = prevOdpmSamples
        prevOdpmSamples = curSamples
        if (prev.isEmpty()) return lastOdpmSnapshot

        fun railMw(vararg names: String): Float {
            var sum = 0f
            for (n in names) {
                val (t2, e2) = curSamples[n] ?: continue
                val (t1, e1) = prev[n] ?: continue
                val dt = t2 - t1
                val de = e2 - e1
                if (dt > 50L && de >= 0L) {
                    sum += de.toFloat() / dt.toFloat()
                }
            }
            return sum
        }

        val grouped = listOf(
            OdpmRailPower("CPU Prime (X4)", railMw("S3M_VDD_CPUCL2")),
            OdpmRailPower("CPU Mid (A720)", railMw("S2M_VDD_CPUCL1", "S9M_VDD_CPUCL1_M")),
            OdpmRailPower("CPU Little (A520)", railMw("S4M_VDD_CPUCL0")),
            OdpmRailPower("GPU (Mali)", railMw("S2S_VDD_G3D")),
            OdpmRailPower("Memory (DDR + MIF)", railMw("S1M_VDD_MIF", "S4S_VDD2H_MEM", "S5S_VDDQ_MEM", "L21S_VDD2L_MEM")),
            OdpmRailPower("Interconnect (INT)", railMw("S5M_VDD_INT")),
            OdpmRailPower("Edge TPU", railMw("S7M_VDD_TPU")),
            OdpmRailPower("Display", railMw("VSYS_PWR_DISPLAY")),
            OdpmRailPower("Modem / Cellular", railMw("VSYS_PWR_MODEM", "VSYS_PWR_MMWAVE", "VSYS_PWR_RFFE")),
            OdpmRailPower("Wi-Fi / BT", railMw("VSYS_PWR_WLAN_BT")),
        ).filter { it.powerMw >= 0.5f || it.label.startsWith("CPU") || it.label.startsWith("GPU") || it.label.startsWith("Display") }

        val total = grouped.sumOf { it.powerMw.toDouble() }.toFloat()
        val snap = OdpmPowerSnapshot(totalMw = total, rails = grouped)
        lastOdpmSnapshot = snap
        return snap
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

    private fun computeIoMbSec(blockStat: String?): Pair<Float, Float> {
        if (blockStat.isNullOrBlank()) return 0f to 0f
        val cols = blockStat.trim().split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }
        if (cols.size < 7) return 0f to 0f
        val readSec = cols[2]
        val writeSec = cols[6]
        val now = SystemClock.elapsedRealtime()
        val prevR = prevIoReadSectors
        val prevW = prevIoWriteSectors
        val prevTs = prevIoTimestampMs
        prevIoReadSectors = readSec
        prevIoWriteSectors = writeSec
        prevIoTimestampMs = now
        if (prevR < 0L || prevW < 0L || prevTs < 0L || now <= prevTs) return 0f to 0f
        val deltaSec = (now - prevTs) / 1000.0
        val readMb = (((readSec - prevR).coerceAtLeast(0L) * 512.0) / (1024.0 * 1024.0) / deltaSec).toFloat()
        val writeMb = (((writeSec - prevW).coerceAtLeast(0L) * 512.0) / (1024.0 * 1024.0) / deltaSec).toFloat()
        return readMb.coerceAtLeast(0f) to writeMb.coerceAtLeast(0f)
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
        // Standard Linux power_supply reports µA; Samsung Exynos 9810 sec_battery reports mA.
        val sysCurrMa = rawCurr?.let {
            if (profile.socFamily == SocFamily.EXYNOS_9810 && abs(it) < 20_000L) {
                it.toInt()
            } else {
                (it / 1000L).toInt()
            }
        }
        val apiCurrMa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?.takeIf { it != Int.MIN_VALUE }
            ?.let { it / 1000 }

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

        val genericSuspended = profile.charger.genericSuspendPath?.let { p ->
            parseBool01(data[p])?.let { raw -> if (profile.charger.genericSuspendInvert) !raw else raw }
        }
        val fallbackLimitMa = if (!profile.charger.hasChargeCurrentLimit) {
            profile.charger.fallbackCurrentLimitPath?.let { p ->
                data[p]?.toLongOrNull()?.takeIf { it > 0L }?.let { raw ->
                    if (raw > 20_000L) (raw / 1000L).toInt() else raw.toInt()
                }
            }
        } else {
            null
        }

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
            genericSuspended = genericSuspended,
            fallbackCurrentLimitMa = fallbackLimitMa,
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
        val text = if (WonderfulCtl.isSupercallFvPath(fvTablePath)) {
            WonderfulCtl.readFvTable(WonderfulCtl.domainFromFvPath(fvTablePath))
        } else {
            RootShell.readFile(fvTablePath)
        } ?: return null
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

    suspend fun applySysfs(path: String, value: String, persist: Boolean = true): Pair<Boolean, String?> {
        val (ok, readBack) = RootShell.writeAndReadFile(path, value)
        if (ok && persist) {
            store.saveSysfsTweak(path, value)
        }
        return ok to readBack
    }

    /**
     * Writes and reads back the ACPM voltage margin in a single ~2 ms round-trip
     * (no full dashboard poll required).
     */
    suspend fun applyVoltageMarginFast(path: String, uv: Int, stepUv: Int = 6250): Pair<Boolean, Int> {
        val snapped = if (uv == 0) 0 else (uv / stepUv) * stepUv
        val (ok, actual) = if (WonderfulCtl.isSupercallVoltPath(path)) {
            WonderfulCtl.setVoltageMargin(WonderfulCtl.domainFromVoltPath(path), snapped)
        } else {
            val (wOk, readBack) = RootShell.writeAndReadFile(path, snapped.toString())
            wOk to (readBack?.toIntOrNull() ?: snapped)
        }
        if (ok) {
            store.saveVoltageMargin(path, actual)
        }
        return ok to actual
    }

    suspend fun applyVoltagePreset(profile: HardwareProfile, targetUv: Int): Pair<Boolean, Map<String, Int>> {
        val step = profile.voltage.stepUv
        val snapped = if (targetUv == 0) 0 else (targetUv / step) * step
        val targetDomains = profile.voltage.domains.filter { it.id in setOf("lit", "mid", "big", "dsu", "g3d", "g3dl2") }
        val domains = if (targetUv == 0) profile.voltage.domains else targetDomains
        var allOk = true
        val updated = LinkedHashMap<String, Int>()
        val usesSupercall = domains.any { WonderfulCtl.isSupercallVoltPath(it.marginPath) }
        if (usesSupercall) {
            for (d in domains) {
                val (ok, actual) = WonderfulCtl.setVoltageMargin(d.id, snapped)
                if (!ok) allOk = false
                updated[d.id] = actual
            }
        } else {
            val sb = StringBuilder()
            for (d in domains) {
                val qPath = RootShell.shellQuote(d.marginPath)
                val writeExpr = if (snapped < 0) "printf '%s' '$snapped' > $qPath" else "echo '$snapped' > $qPath"
                sb.append("($writeExpr) 2>/dev/null || true\n")
            }
            allOk = RootShell.exec(sb.toString()).ok
            for (d in domains) updated[d.id] = snapped
        }
        if (targetUv == 0) {
            store.clearVoltageMargins()
            for (d in profile.voltage.domains) updated[d.id] = 0
        } else {
            for (d in domains) {
                store.saveVoltageMargin(d.marginPath, updated[d.id] ?: snapped)
            }
        }
        return allOk to updated
    }

    suspend fun resetAllVoltageMargins(profile: HardwareProfile): Boolean {
        return applyVoltagePreset(profile, 0).first
    }

    /**
     * Enables or disables VM & emulation mode (iDroid + AVF/KVM/QEMU):
     * - Disables Android's phantom process killer so iDroid's child iOS processes
     *   (150+ processes: launchd, SpringBoard, backboardd, etc.) aren't killed.
     * - Raises vm.max_map_count to 524288 for large dyld shared caches & Mach-O maps.
     * - Enables THP madvise so AVF crosvm (--hugepages) / QEMU / ikernel use 2 MB hugepages.
     * - Applies persistent Mali-G715 DVFS tuning (8 ms poll, 4 ms shader wake timeout,
     *   467 MHz floor) — measured on Pixel 9 Pro XL to cut iDroid worst-case frame
     *   spikes by ~42-55% while drawing lower total SoC power than stock (capacity_headroom
     *   was removed because Pixel PowerHAL resets it to 0).
     * - Sets kvm.halt_poll_ns=500000 for snappy KVM/pKVM vCPU wake latency.
     */
    suspend fun setIdroidMode(profile: HardwareProfile, enabled: Boolean): Boolean {
        val cmds = StringBuilder()
        if (enabled) {
            cmds.appendLine("device_config set_sync_disabled_for_tests persistent 2>/dev/null || true")
            cmds.appendLine("device_config put activity_manager max_phantom_processes 2147483647 2>/dev/null || true")
            cmds.appendLine("settings put global settings_enable_monitor_phantom_procs false 2>/dev/null || true")
            cmds.appendLine("echo 524288 > /proc/sys/vm/max_map_count 2>/dev/null || sysctl -w vm.max_map_count=524288 >/dev/null 2>&1 || true")
            cmds.appendLine("echo 0 > /proc/sys/vm/page-cluster 2>/dev/null || true")
            if (profile.features.virtualization.hasThp) {
                cmds.appendLine("echo madvise > /sys/kernel/mm/transparent_hugepage/enabled 2>/dev/null || true")
            }
            if (profile.hasPowerEfficientWq) {
                cmds.appendLine("echo N > /sys/module/workqueue/parameters/power_efficient 2>/dev/null || true")
            }
            for (c in profile.clusters) {
                cmds.appendLine("echo 500 > ${RootShell.shellQuote("${c.basePath}/schedutil/rate_limit_us")} 2>/dev/null || true")
                cmds.appendLine("echo 500 > ${RootShell.shellQuote("${c.basePath}/schedutil/up_rate_limit_us")} 2>/dev/null || true")
                cmds.appendLine("echo 5000 > ${RootShell.shellQuote("${c.basePath}/schedutil/down_rate_limit_us")} 2>/dev/null || true")
                if ("walt" in c.availableGovernors) {
                    cmds.appendLine("echo 500 > ${RootShell.shellQuote("${c.basePath}/walt/up_rate_limit_us")} 2>/dev/null || true")
                    cmds.appendLine("echo 5000 > ${RootShell.shellQuote("${c.basePath}/walt/down_rate_limit_us")} 2>/dev/null || true")
                }
            }
            when (profile.gpu.backend) {
                GpuBackend.PIXEL_MALI -> {
                    val g = profile.gpu.basePath
                    if (profile.gpu.hasDvfsPeriod) {
                        cmds.appendLine("echo 8 > ${RootShell.shellQuote("$g/dvfs_period")} 2>/dev/null || true")
                    }
                    if (profile.gpu.hasShaderPwroffTimeout) {
                        cmds.appendLine("echo 4000 > ${RootShell.shellQuote("$g/mcu_shader_pwroff_timeout")} 2>/dev/null || true")
                    }
                    if (profile.gpu.hasIdleHysteresis) {
                        cmds.appendLine("echo 4000 > ${RootShell.shellQuote("$g/idle_hysteresis_time")} 2>/dev/null || true")
                    }
                    val floorKhz = profile.gpu.availableFreqsKhz.firstOrNull { it >= 467000L }
                        ?: profile.gpu.availableFreqsKhz.getOrNull(profile.gpu.availableFreqsKhz.size / 3)
                    if (floorKhz != null) {
                        cmds.appendLine("echo $floorKhz > ${RootShell.shellQuote("$g/scaling_min_freq")} 2>/dev/null || true")
                    }
                }
                GpuBackend.EXYNOS_MALI -> {
                    val g = profile.gpu.basePath
                    val floorKhz = profile.gpu.availableFreqsKhz.firstOrNull { it >= 338000L }
                        ?: profile.gpu.availableFreqsKhz.getOrNull(1)
                    if (floorKhz != null) {
                        cmds.appendLine("echo $floorKhz > ${RootShell.shellQuote("$g/${profile.gpu.minClockNode}")} 2>/dev/null || true")
                    }
                    if (profile.gpu.hasHighspeedLoad) {
                        cmds.appendLine("echo 75 > ${RootShell.shellQuote("$g/highspeed_load")} 2>/dev/null || true")
                    }
                }
                GpuBackend.ADRENO_KGSL -> {
                    val g = profile.gpu.basePath
                    val mul = profile.gpu.freqWriteMultiplier.coerceAtLeast(1L)
                    val floorKhz = profile.gpu.availableFreqsKhz.firstOrNull { it >= 450000L }
                        ?: profile.gpu.availableFreqsKhz.getOrNull(profile.gpu.availableFreqsKhz.size / 3)
                    if (floorKhz != null) {
                        cmds.appendLine("echo ${floorKhz * mul} > ${RootShell.shellQuote("$g/devfreq/min_freq")} 2>/dev/null || true")
                    }
                    if (profile.gpu.hasAdrenoThrottling) {
                        cmds.appendLine("echo 0 > ${RootShell.shellQuote("$g/throttling")} 2>/dev/null || true")
                    }
                }
                GpuBackend.GENERIC_DEVFREQ -> {
                    val g = profile.gpu.basePath
                    val mul = profile.gpu.freqWriteMultiplier.coerceAtLeast(1L)
                    val floorKhz = profile.gpu.availableFreqsKhz.getOrNull(profile.gpu.availableFreqsKhz.size / 3)
                    if (floorKhz != null) {
                        cmds.appendLine("echo ${floorKhz * mul} > ${RootShell.shellQuote("$g/min_freq")} 2>/dev/null || true")
                    }
                }
                GpuBackend.NONE -> Unit
            }
            if (profile.features.virtualization.hasKvmHaltPoll) {
                cmds.appendLine("echo 500000 > /sys/module/kvm/parameters/halt_poll_ns 2>/dev/null || true")
            }
        } else {
            cmds.appendLine("device_config set_sync_disabled_for_tests none 2>/dev/null || true")
            cmds.appendLine("device_config delete activity_manager max_phantom_processes 2>/dev/null || true")
            cmds.appendLine("settings put global settings_enable_monitor_phantom_procs true 2>/dev/null || true")
            cmds.appendLine("echo 262144 > /proc/sys/vm/max_map_count 2>/dev/null || sysctl -w vm.max_map_count=262144 >/dev/null 2>&1 || true")
            if (profile.features.virtualization.hasThp) {
                cmds.appendLine("echo never > /sys/kernel/mm/transparent_hugepage/enabled 2>/dev/null || true")
            }
            if (profile.hasPowerEfficientWq) {
                cmds.appendLine("echo Y > /sys/module/workqueue/parameters/power_efficient 2>/dev/null || true")
            }
            for (c in profile.clusters) {
                cmds.appendLine("echo 2000 > ${RootShell.shellQuote("${c.basePath}/schedutil/rate_limit_us")} 2>/dev/null || true")
                cmds.appendLine("echo 2000 > ${RootShell.shellQuote("${c.basePath}/schedutil/up_rate_limit_us")} 2>/dev/null || true")
                cmds.appendLine("echo 5000 > ${RootShell.shellQuote("${c.basePath}/schedutil/down_rate_limit_us")} 2>/dev/null || true")
                if ("walt" in c.availableGovernors) {
                    cmds.appendLine("echo 2000 > ${RootShell.shellQuote("${c.basePath}/walt/up_rate_limit_us")} 2>/dev/null || true")
                    cmds.appendLine("echo 5000 > ${RootShell.shellQuote("${c.basePath}/walt/down_rate_limit_us")} 2>/dev/null || true")
                }
            }
            when (profile.gpu.backend) {
                GpuBackend.PIXEL_MALI -> {
                    val g = profile.gpu.basePath
                    if (profile.gpu.hasDvfsPeriod) {
                        cmds.appendLine("echo 20 > ${RootShell.shellQuote("$g/dvfs_period")} 2>/dev/null || true")
                    }
                    if (profile.gpu.hasShaderPwroffTimeout) {
                        cmds.appendLine("echo 800 > ${RootShell.shellQuote("$g/mcu_shader_pwroff_timeout")} 2>/dev/null || true")
                    }
                    if (profile.gpu.hasIdleHysteresis) {
                        cmds.appendLine("echo 1000 > ${RootShell.shellQuote("$g/idle_hysteresis_time")} 2>/dev/null || true")
                    }
                    profile.gpu.availableFreqsKhz.firstOrNull()?.let { minKhz ->
                        cmds.appendLine("echo $minKhz > ${RootShell.shellQuote("$g/scaling_min_freq")} 2>/dev/null || true")
                    }
                }
                GpuBackend.EXYNOS_MALI -> {
                    val g = profile.gpu.basePath
                    val unlockMin = if (profile.gpu.minClockNode == "dvfs_min_lock") "0" else profile.gpu.availableFreqsKhz.firstOrNull()?.toString()
                    if (unlockMin != null) {
                        cmds.appendLine("echo $unlockMin > ${RootShell.shellQuote("$g/${profile.gpu.minClockNode}")} 2>/dev/null || true")
                    }
                    if (profile.gpu.hasHighspeedLoad) {
                        cmds.appendLine("echo 98 > ${RootShell.shellQuote("$g/highspeed_load")} 2>/dev/null || true")
                    }
                }
                GpuBackend.ADRENO_KGSL -> {
                    val g = profile.gpu.basePath
                    val mul = profile.gpu.freqWriteMultiplier.coerceAtLeast(1L)
                    profile.gpu.availableFreqsKhz.firstOrNull()?.let { minKhz ->
                        cmds.appendLine("echo ${minKhz * mul} > ${RootShell.shellQuote("$g/devfreq/min_freq")} 2>/dev/null || true")
                    }
                    if (profile.gpu.hasAdrenoThrottling) {
                        cmds.appendLine("echo 1 > ${RootShell.shellQuote("$g/throttling")} 2>/dev/null || true")
                    }
                }
                GpuBackend.GENERIC_DEVFREQ -> {
                    val g = profile.gpu.basePath
                    val mul = profile.gpu.freqWriteMultiplier.coerceAtLeast(1L)
                    profile.gpu.availableFreqsKhz.firstOrNull()?.let { minKhz ->
                        cmds.appendLine("echo ${minKhz * mul} > ${RootShell.shellQuote("$g/min_freq")} 2>/dev/null || true")
                    }
                }
                GpuBackend.NONE -> Unit
            }
            if (profile.features.virtualization.hasKvmHaltPoll) {
                cmds.appendLine("echo 200000 > /sys/module/kvm/parameters/halt_poll_ns 2>/dev/null || true")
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

    suspend fun cleanMemory(mode: MemoryCleanMode): MemoryCleanResult {
        val before = readRamBreakdown(RootShell.readFile("/proc/meminfo")).availMb
        val cmd = when (mode) {
            MemoryCleanMode.DROP_CACHES -> "sync && echo 3 > /proc/sys/vm/drop_caches"
            MemoryCleanMode.COMPACT -> "echo 1 > /proc/sys/vm/compact_memory"
            MemoryCleanMode.TRIM_BG_APPS -> "am kill-all"
            MemoryCleanMode.FULL -> "am kill-all 2>/dev/null || true; sync; echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || true; echo 1 > /proc/sys/vm/compact_memory 2>/dev/null || true"
        }
        val ok = RootShell.exec(cmd).ok
        val after = readRamBreakdown(RootShell.readFile("/proc/meminfo")).availMb
        return MemoryCleanResult(ok = ok, freedMb = (after - before).coerceAtLeast(0L), availAfterMb = after)
    }

    suspend fun runFstrim(): Pair<Boolean, String> {
        val res = RootShell.exec("fstrim -v /data 2>&1 || sm fstrim 2>&1")
        val msg = res.stdout.lineSequence().firstOrNull { it.isNotBlank() } ?: if (res.ok) "TRIM complete" else "TRIM failed"
        return res.ok to msg
    }

    suspend fun readAndroidDisplaySettings(): AndroidDisplaySettings {
        if (!RootShell.isRootAvailable) return AndroidDisplaySettings()
        val out = RootShell.exec(
            """
            echo "MIN_RR=$(settings get system min_refresh_rate 2>/dev/null)"
            echo "PEAK_RR=$(settings get system peak_refresh_rate 2>/dev/null)"
            echo "WIN=$(settings get global window_animation_scale 2>/dev/null)"
            echo "TRANS=$(settings get global transition_animation_scale 2>/dev/null)"
            echo "ANIM=$(settings get global animator_duration_scale 2>/dev/null)"
            """.trimIndent()
        ).stdout
        val kv = out.lineSequence().mapNotNull { l ->
            val i = l.indexOf('=')
            if (i > 0) l.substring(0, i) to l.substring(i + 1).trim() else null
        }.toMap()
        fun String?.asFloat(): Float? = this?.takeIf { it.isNotBlank() && it != "null" }?.toFloatOrNull()
        return AndroidDisplaySettings(
            minRefreshRate = kv["MIN_RR"].asFloat(),
            peakRefreshRate = kv["PEAK_RR"].asFloat(),
            windowAnimScale = kv["WIN"].asFloat(),
            transitionAnimScale = kv["TRANS"].asFloat(),
            animatorDurationScale = kv["ANIM"].asFloat(),
        )
    }

    suspend fun setAndroidSetting(namespace: String, key: String, value: String?): Boolean {
        val cmd = if (value == null) {
            "settings delete ${RootShell.shellQuote(namespace)} ${RootShell.shellQuote(key)}"
        } else {
            "settings put ${RootShell.shellQuote(namespace)} ${RootShell.shellQuote(key)} ${RootShell.shellQuote(value)}"
        }
        return RootShell.exec(cmd).ok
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
        val supercallReady = applyNow && RootShell.isRootAvailable && WonderfulCtl.ping()
        for ((path, uv) in preview.voltageMargins) {
            store.saveVoltageMargin(path, uv)
            if (applyNow && RootShell.isRootAvailable) {
                val ok = when {
                    WonderfulCtl.isSupercallVoltPath(path) ->
                        WonderfulCtl.setVoltageMargin(WonderfulCtl.domainFromVoltPath(path), uv).first
                    supercallReady && path.startsWith("/sys/kernel/wonderful/volt_margin/") ->
                        WonderfulCtl.setVoltageMargin(path.removePrefix("/sys/kernel/wonderful/volt_margin/"), uv).first
                    else -> RootShell.writeFile(path, uv.toString())
                }
                if (ok) applied++ else failed++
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

    suspend fun readThermalMode(profile: HardwareProfile): ThermalMode {
        if (!RootShell.isRootAvailable || !profile.thermalControl.supported) return ThermalMode.STOCK
        val tripPath = profile.thermalControl.bigPassiveTripPath
        val tripCmd = if (tripPath != null) {
            "TRIP=\$(cat ${RootShell.shellQuote(tripPath)} 2>/dev/null || true)"
        } else {
            "TRIP=''"
        }
        val out = RootShell.exec(
            """
            SVC=$(getprop init.svc.vendor.thermal-hal 2>/dev/null || true)
            CTRL=$(getprop vendor.disable.thermalhal.control 2>/dev/null || true)
            PROF=$(getprop vendor.thermal.VIRTUAL-SKIN-CPU-HIGH.profile 2>/dev/null || true)
            $tripCmd
            echo "SVC=${'$'}SVC"
            echo "CTRL=${'$'}CTRL"
            echo "PROF=${'$'}PROF"
            echo "TRIP=${'$'}TRIP"
            """.trimIndent()
        ).stdout
        val kv = out.lineSequence().mapNotNull { l ->
            val i = l.indexOf('=')
            if (i > 0) l.substring(0, i) to l.substring(i + 1).trim() else null
        }.toMap()
        val svc = kv["SVC"].orEmpty()
        val ctrl = kv["CTRL"].orEmpty()
        val prof = kv["PROF"].orEmpty()
        val trip = kv["TRIP"]?.toIntOrNull()
        if (!profile.thermalControl.hasThermalHal && trip != null) {
            return when {
                trip >= 98000 -> ThermalMode.BYPASS
                trip >= 90000 -> ThermalMode.RELAXED
                else -> ThermalMode.STOCK
            }
        }
        val ctrlDisabled = ctrl == "1" || ctrl.equals("true", ignoreCase = true)
        return when {
            ctrlDisabled || svc == "stopped" -> ThermalMode.BYPASS
            prof == "game" -> ThermalMode.RELAXED
            else -> ThermalMode.STOCK
        }
    }

    /**
     * Adjusts soft thermal throttling without ever touching 115°C hardware hot/critical trips.
     * Supports Pixel vendor.thermal-hal and Exynos TMU/IPA passive control trips.
     * Session-only by design — resets to Stock automatically on reboot.
     */
    suspend fun setThermalMode(profile: HardwareProfile, mode: ThermalMode): Pair<Boolean, ThermalMode> {
        if (!RootShell.isRootAvailable || !profile.thermalControl.supported) {
            return false to ThermalMode.STOCK
        }
        val cmd = if (!profile.thermalControl.hasThermalHal) {
            // Exynos TMU / IPA thermal control (adjusts passive trip_point_2_temp & sustainable_power;
            // leaves 115°C hardware trip_point_7 hot safety untouched).
            when (mode) {
                ThermalMode.STOCK -> """
                    for z in /sys/class/thermal/thermal_zone*; do
                      [ -r "${'$'}z/type" ] && [ -w "${'$'}z/trip_point_2_temp" ] || continue
                      t=''; pt=''
                      IFS= read -r t < "${'$'}z/type" 2>/dev/null
                      IFS= read -r pt < "${'$'}z/trip_point_2_type" 2>/dev/null
                      [ "${'$'}pt" = "passive" ] || continue
                      case "${'$'}t" in
                        BIG)
                          echo 85000 > "${'$'}z/trip_point_2_temp" 2>/dev/null || true
                          [ -w "${'$'}z/sustainable_power" ] && echo 2000 > "${'$'}z/sustainable_power" 2>/dev/null || true
                          ;;
                        G3D)
                          echo 90000 > "${'$'}z/trip_point_2_temp" 2>/dev/null || true
                          [ -w "${'$'}z/sustainable_power" ] && echo 2000 > "${'$'}z/sustainable_power" 2>/dev/null || true
                          ;;
                      esac
                    done
                """.trimIndent()

                ThermalMode.RELAXED -> """
                    for c in /sys/class/thermal/cooling_device*; do
                      [ -r "${'$'}c/type" ] && [ -w "${'$'}c/cur_state" ] || continue
                      ct=''; IFS= read -r ct < "${'$'}c/type" 2>/dev/null
                      case "${'$'}ct" in
                        thermal-cpufreq-*|thermal-gpufreq-*)
                          echo 0 > "${'$'}c/cur_state" 2>/dev/null || true
                          ;;
                      esac
                    done
                    for z in /sys/class/thermal/thermal_zone*; do
                      [ -r "${'$'}z/type" ] && [ -w "${'$'}z/trip_point_2_temp" ] || continue
                      t=''; pt=''
                      IFS= read -r t < "${'$'}z/type" 2>/dev/null
                      IFS= read -r pt < "${'$'}z/trip_point_2_type" 2>/dev/null
                      [ "${'$'}pt" = "passive" ] || continue
                      case "${'$'}t" in
                        BIG)
                          echo 93000 > "${'$'}z/trip_point_2_temp" 2>/dev/null || true
                          [ -w "${'$'}z/sustainable_power" ] && echo 3000 > "${'$'}z/sustainable_power" 2>/dev/null || true
                          ;;
                        G3D)
                          echo 96000 > "${'$'}z/trip_point_2_temp" 2>/dev/null || true
                          [ -w "${'$'}z/sustainable_power" ] && echo 3000 > "${'$'}z/sustainable_power" 2>/dev/null || true
                          ;;
                      esac
                    done
                """.trimIndent()

                ThermalMode.BYPASS -> """
                    for c in /sys/class/thermal/cooling_device*; do
                      [ -r "${'$'}c/type" ] && [ -w "${'$'}c/cur_state" ] || continue
                      ct=''; IFS= read -r ct < "${'$'}c/type" 2>/dev/null
                      case "${'$'}ct" in
                        thermal-cpufreq-*|thermal-gpufreq-*)
                          echo 0 > "${'$'}c/cur_state" 2>/dev/null || true
                          ;;
                      esac
                    done
                    for z in /sys/class/thermal/thermal_zone*; do
                      [ -r "${'$'}z/type" ] && [ -w "${'$'}z/trip_point_2_temp" ] || continue
                      t=''; pt=''
                      IFS= read -r t < "${'$'}z/type" 2>/dev/null
                      IFS= read -r pt < "${'$'}z/trip_point_2_type" 2>/dev/null
                      [ "${'$'}pt" = "passive" ] || continue
                      case "${'$'}t" in
                        BIG)
                          echo 100000 > "${'$'}z/trip_point_2_temp" 2>/dev/null || true
                          [ -w "${'$'}z/sustainable_power" ] && echo 4500 > "${'$'}z/sustainable_power" 2>/dev/null || true
                          ;;
                        G3D)
                          echo 105000 > "${'$'}z/trip_point_2_temp" 2>/dev/null || true
                          [ -w "${'$'}z/sustainable_power" ] && echo 4500 > "${'$'}z/sustainable_power" 2>/dev/null || true
                          ;;
                      esac
                    done
                """.trimIndent()
            }
        } else {
            // Pixel thermal-hal control: NEVER leave vendor.thermal-hal stopped, because
            // camera.provider / face-service / hal_usb / hal_power block on IThermal/default.
            // Use Pixel's native game profile props (Relaxed) and vendor.disable.thermalhal.control=1
            // + clean restart (Bypass Soft) so IThermal/default stays alive and responsive.
            when (mode) {
                ThermalMode.STOCK -> """
                    PREV=$(getprop vendor.disable.thermalhal.control 2>/dev/null || true)
                    SVC=$(getprop init.svc.vendor.thermal-hal 2>/dev/null || true)
                    setprop vendor.thermal.VIRTUAL-SKIN-CPU-LIGHT-ODPM.profile "" 2>/dev/null || true
                    setprop vendor.thermal.VIRTUAL-SKIN-CPU-MID.profile "" 2>/dev/null || true
                    setprop vendor.thermal.VIRTUAL-SKIN-CPU-ODPM.profile "" 2>/dev/null || true
                    setprop vendor.thermal.VIRTUAL-SKIN-CPU-HIGH.profile "" 2>/dev/null || true
                    setprop vendor.disable.thermalhal.control 0 2>/dev/null || true
                    if [ "${'$'}PREV" = "1" ] || [ "${'$'}PREV" = "true" ] || [ "${'$'}SVC" != "running" ]; then
                      stop vendor.thermal-hal 2>/dev/null || true
                      start vendor.thermal-hal 2>/dev/null || true
                      i=0
                      while [ "${'$'}i" -lt 15 ] && [ "$(getprop init.svc.vendor.thermal-hal 2>/dev/null)" != "running" ]; do
                        sleep 0.1
                        i=$((i + 1))
                      done
                    fi
                """.trimIndent()

                ThermalMode.RELAXED -> """
                    PREV=$(getprop vendor.disable.thermalhal.control 2>/dev/null || true)
                    SVC=$(getprop init.svc.vendor.thermal-hal 2>/dev/null || true)
                    setprop vendor.disable.thermalhal.control 0 2>/dev/null || true
                    setprop vendor.thermal.VIRTUAL-SKIN-CPU-LIGHT-ODPM.profile game 2>/dev/null || true
                    setprop vendor.thermal.VIRTUAL-SKIN-CPU-MID.profile game 2>/dev/null || true
                    setprop vendor.thermal.VIRTUAL-SKIN-CPU-ODPM.profile game 2>/dev/null || true
                    setprop vendor.thermal.VIRTUAL-SKIN-CPU-HIGH.profile game 2>/dev/null || true
                    if [ "${'$'}PREV" = "1" ] || [ "${'$'}PREV" = "true" ] || [ "${'$'}SVC" != "running" ]; then
                      stop vendor.thermal-hal 2>/dev/null || true
                      start vendor.thermal-hal 2>/dev/null || true
                      i=0
                      while [ "${'$'}i" -lt 15 ] && [ "$(getprop init.svc.vendor.thermal-hal 2>/dev/null)" != "running" ]; do
                        sleep 0.1
                        i=$((i + 1))
                      done
                    fi
                    for c in /sys/class/thermal/cooling_device*; do
                      [ -r "${'$'}c/type" ] && [ -w "${'$'}c/cur_state" ] || continue
                      ct=''; IFS= read -r ct < "${'$'}c/type" 2>/dev/null
                      case "${'$'}ct" in
                        thermal-cpufreq-*|thermal-uclamp-*)
                          echo 0 > "${'$'}c/cur_state" 2>/dev/null || true
                          ;;
                      esac
                    done
                """.trimIndent()

                ThermalMode.BYPASS -> """
                    PREV=$(getprop vendor.disable.thermalhal.control 2>/dev/null || true)
                    SVC=$(getprop init.svc.vendor.thermal-hal 2>/dev/null || true)
                    setprop vendor.disable.thermalhal.control 1 2>/dev/null || true
                    if [ "${'$'}SVC" != "running" ] || { [ "${'$'}PREV" != "1" ] && [ "${'$'}PREV" != "true" ]; }; then
                      stop vendor.thermal-hal 2>/dev/null || true
                      start vendor.thermal-hal 2>/dev/null || true
                      i=0
                      while [ "${'$'}i" -lt 15 ] && [ "$(getprop init.svc.vendor.thermal-hal 2>/dev/null)" != "running" ]; do
                        sleep 0.1
                        i=$((i + 1))
                      done
                    fi
                    for c in /sys/class/thermal/cooling_device*; do
                      [ -r "${'$'}c/type" ] && [ -w "${'$'}c/cur_state" ] || continue
                      ct=''; IFS= read -r ct < "${'$'}c/type" 2>/dev/null
                      case "${'$'}ct" in
                        thermal-cpufreq-*|thermal-uclamp-*|thermal-gpufreq-*|chg_mdis|dc_icl)
                          echo 0 > "${'$'}c/cur_state" 2>/dev/null || true
                          ;;
                      esac
                    done
                """.trimIndent()
            }
        }
        val ok = RootShell.exec(cmd).ok
        val verified = readThermalMode(profile)
        return (ok && verified == mode) to verified
    }

    suspend fun applyProfile(profile: HardwareProfile, preset: TuningProfile): ThermalMode {
        val lastIdx = profile.clusters.lastIndex
        val writes = mutableListOf<Pair<String, String>>()
        val mifBus = profile.devfreqBuses.find { "mif" in it.name.lowercase() }
        val dsuBus = profile.devfreqBuses.find { "dsu" in it.name.lowercase() }
        val bciBus = profile.devfreqBuses.find { "bci" in it.name.lowercase() }

        fun findBusFreqAtLeast(bus: org.wonderful.kernelmanager.hardware.DevfreqBusSpec, targetKhz: Long): Long? {
            val isHz = (bus.availableFreqsHz.lastOrNull() ?: 0L) > 10_000_000L
            val target = if (isHz) targetKhz * 1000L else targetKhz
            return bus.availableFreqsHz.firstOrNull { it >= target } ?: bus.availableFreqsHz.lastOrNull()
        }

        fun writeClusterGovRates(
            c: org.wonderful.kernelmanager.hardware.CpuClusterSpec,
            rateUs: String,
            upUs: String,
            downUs: String,
        ) {
            when {
                "walt" in c.availableGovernors -> {
                    writes += "${c.basePath}/scaling_governor" to "walt"
                    writes += "${c.basePath}/walt/up_rate_limit_us" to upUs
                    writes += "${c.basePath}/walt/down_rate_limit_us" to downUs
                }
                "schedutil" in c.availableGovernors -> {
                    writes += "${c.basePath}/scaling_governor" to "schedutil"
                    writes += "${c.basePath}/schedutil/rate_limit_us" to rateUs
                    writes += "${c.basePath}/schedutil/up_rate_limit_us" to upUs
                    writes += "${c.basePath}/schedutil/down_rate_limit_us" to downUs
                }
            }
        }

        val gpuMul = profile.gpu.freqWriteMultiplier.coerceAtLeast(1L)

        val targetThermal = when (preset) {
            TuningProfile.BALANCED -> {
                for ((idx, c) in profile.clusters.withIndex()) {
                    val minFreq = if (idx == 0 && profile.socFamily == SocFamily.TENSOR_G4) {
                        // Keep stock 820 MHz Little floor on Balanced when unlocked 324 MHz exists.
                        c.availableFreqsKhz.firstOrNull { it >= 800_000L } ?: c.availableFreqsKhz.firstOrNull()
                    } else {
                        c.availableFreqsKhz.firstOrNull()
                    }
                    minFreq?.let { writes += "${c.basePath}/scaling_min_freq" to it.toString() }
                    c.availableFreqsKhz.lastOrNull()?.let { writes += "${c.basePath}/scaling_max_freq" to it.toString() }
                    writeClusterGovRates(c, "2000", "2000", "5000")
                }
                when (profile.gpu.backend) {
                    GpuBackend.PIXEL_MALI -> {
                        profile.gpu.availableFreqsKhz.firstOrNull()?.let {
                            writes += "${profile.gpu.basePath}/scaling_min_freq" to it.toString()
                        }
                        profile.gpu.availableFreqsKhz.lastOrNull()?.let {
                            writes += "${profile.gpu.basePath}/scaling_max_freq" to it.toString()
                        }
                        if (profile.gpu.hasDvfsPeriod) writes += "${profile.gpu.basePath}/dvfs_period" to "20"
                        if (profile.gpu.hasShaderPwroffTimeout) writes += "${profile.gpu.basePath}/mcu_shader_pwroff_timeout" to "800"
                        if (profile.gpu.hasIdleHysteresis) writes += "${profile.gpu.basePath}/idle_hysteresis_time" to "1000"
                    }
                    GpuBackend.EXYNOS_MALI -> {
                        val unlockMin = if (profile.gpu.minClockNode == "dvfs_min_lock") "0" else profile.gpu.availableFreqsKhz.firstOrNull()?.toString()
                        val unlockMax = if (profile.gpu.maxClockNode == "dvfs_max_lock") "0" else profile.gpu.availableFreqsKhz.lastOrNull()?.toString()
                        unlockMin?.let { writes += "${profile.gpu.basePath}/${profile.gpu.minClockNode}" to it }
                        unlockMax?.let { writes += "${profile.gpu.basePath}/${profile.gpu.maxClockNode}" to it }
                        if (profile.gpu.hasHighspeedClock) writes += "${profile.gpu.basePath}/highspeed_clock" to "455000"
                        if (profile.gpu.hasHighspeedLoad) writes += "${profile.gpu.basePath}/highspeed_load" to "75"
                        writes += "/dev/stune/top-app/schedtune.prefer_idle" to "1"
                        writes += "/dev/stune/top-app/schedtune.boost" to "5"
                        writes += "/dev/stune/foreground/schedtune.prefer_idle" to "1"
                    }
                    GpuBackend.ADRENO_KGSL -> {
                        profile.gpu.availableFreqsKhz.firstOrNull()?.let {
                            writes += "${profile.gpu.basePath}/devfreq/min_freq" to (it * gpuMul).toString()
                        }
                        profile.gpu.availableFreqsKhz.lastOrNull()?.let {
                            writes += "${profile.gpu.basePath}/devfreq/max_freq" to (it * gpuMul).toString()
                        }
                        if (profile.gpu.hasAdrenoThrottling) writes += "${profile.gpu.basePath}/throttling" to "1"
                        if (profile.gpu.hasAdrenoBoost) writes += "${profile.gpu.basePath}/adrenoboost" to "0"
                    }
                    GpuBackend.GENERIC_DEVFREQ -> {
                        profile.gpu.availableFreqsKhz.firstOrNull()?.let {
                            writes += "${profile.gpu.basePath}/min_freq" to (it * gpuMul).toString()
                        }
                        profile.gpu.availableFreqsKhz.lastOrNull()?.let {
                            writes += "${profile.gpu.basePath}/max_freq" to (it * gpuMul).toString()
                        }
                    }
                    GpuBackend.NONE -> Unit
                }
                for (bus in listOfNotNull(mifBus, dsuBus, bciBus)) {
                    bus.availableFreqsHz.firstOrNull()?.let { writes += "${bus.basePath}/${bus.minFreqNode}" to it.toString() }
                    if (bus.maxFreqWritable) {
                        bus.availableFreqsHz.lastOrNull()?.let { writes += "${bus.basePath}/max_freq" to it.toString() }
                    }
                }
                profile.blockDevice?.let { writes += "/sys/block/$it/queue/rq_affinity" to "1" }
                if (profile.hasPowerEfficientWq) writes += "/sys/module/workqueue/parameters/power_efficient" to "Y"
                if (profile.features.hasBbr) {
                    writes += "/proc/sys/net/ipv4/tcp_congestion_control" to "bbr"
                    writes += "/proc/sys/net/core/default_qdisc" to "fq"
                }
                if (profile.features.hasMglru) writes += "/sys/kernel/mm/lru_gen/enabled" to "7"
                ThermalMode.STOCK
            }

            TuningProfile.BATTERY -> {
                for ((idx, c) in profile.clusters.withIndex()) {
                    // Uses the unlocked 324 MHz Little idle OPP on Wonderful Kernel v2.5.0+.
                    c.availableFreqsKhz.firstOrNull()?.let { writes += "${c.basePath}/scaling_min_freq" to it.toString() }
                    val capIdx = if (idx == lastIdx && c.availableFreqsKhz.size > 4) {
                        (c.availableFreqsKhz.size * 3) / 4
                    } else if (idx > 0 && c.availableFreqsKhz.size > 3) {
                        (c.availableFreqsKhz.size * 4) / 5
                    } else {
                        c.availableFreqsKhz.lastIndex
                    }
                    c.availableFreqsKhz.getOrNull(capIdx)?.let {
                        writes += "${c.basePath}/scaling_max_freq" to it.toString()
                    }
                    writeClusterGovRates(c, "4000", "4000", "2000")
                }
                when (profile.gpu.backend) {
                    GpuBackend.PIXEL_MALI -> if (profile.gpu.availableFreqsKhz.size > 4) {
                        val cap = profile.gpu.availableFreqsKhz[(profile.gpu.availableFreqsKhz.size * 3) / 4]
                        writes += "${profile.gpu.basePath}/scaling_min_freq" to profile.gpu.availableFreqsKhz.first().toString()
                        writes += "${profile.gpu.basePath}/scaling_max_freq" to cap.toString()
                        if (profile.gpu.hasDvfsPeriod) writes += "${profile.gpu.basePath}/dvfs_period" to "20"
                        if (profile.gpu.hasShaderPwroffTimeout) writes += "${profile.gpu.basePath}/mcu_shader_pwroff_timeout" to "800"
                    }
                    GpuBackend.EXYNOS_MALI -> if (profile.gpu.availableFreqsKhz.size > 3) {
                        val unlockMin = if (profile.gpu.minClockNode == "dvfs_min_lock") "0" else profile.gpu.availableFreqsKhz.first().toString()
                        val cap = profile.gpu.availableFreqsKhz[(profile.gpu.availableFreqsKhz.size * 3) / 4]
                        writes += "${profile.gpu.basePath}/${profile.gpu.minClockNode}" to unlockMin
                        writes += "${profile.gpu.basePath}/${profile.gpu.maxClockNode}" to cap.toString()
                        if (profile.gpu.hasHighspeedClock) writes += "${profile.gpu.basePath}/highspeed_clock" to "338000"
                        if (profile.gpu.hasHighspeedLoad) writes += "${profile.gpu.basePath}/highspeed_load" to "85"
                        writes += "/dev/stune/top-app/schedtune.prefer_idle" to "0"
                        writes += "/dev/stune/top-app/schedtune.boost" to "0"
                        writes += "/dev/stune/foreground/schedtune.prefer_idle" to "0"
                    }
                    GpuBackend.ADRENO_KGSL -> if (profile.gpu.availableFreqsKhz.size > 3) {
                        val cap = profile.gpu.availableFreqsKhz[(profile.gpu.availableFreqsKhz.size * 3) / 4]
                        writes += "${profile.gpu.basePath}/devfreq/min_freq" to (profile.gpu.availableFreqsKhz.first() * gpuMul).toString()
                        writes += "${profile.gpu.basePath}/devfreq/max_freq" to (cap * gpuMul).toString()
                        if (profile.gpu.hasAdrenoThrottling) writes += "${profile.gpu.basePath}/throttling" to "1"
                        if (profile.gpu.hasAdrenoBoost) writes += "${profile.gpu.basePath}/adrenoboost" to "0"
                    }
                    GpuBackend.GENERIC_DEVFREQ -> if (profile.gpu.availableFreqsKhz.size > 3) {
                        val cap = profile.gpu.availableFreqsKhz[(profile.gpu.availableFreqsKhz.size * 3) / 4]
                        writes += "${profile.gpu.basePath}/min_freq" to (profile.gpu.availableFreqsKhz.first() * gpuMul).toString()
                        writes += "${profile.gpu.basePath}/max_freq" to (cap * gpuMul).toString()
                    }
                    GpuBackend.NONE -> Unit
                }
                for (bus in listOfNotNull(mifBus, dsuBus, bciBus)) {
                    bus.availableFreqsHz.firstOrNull()?.let { writes += "${bus.basePath}/${bus.minFreqNode}" to it.toString() }
                    if (bus.maxFreqWritable) {
                        bus.availableFreqsHz.lastOrNull()?.let { writes += "${bus.basePath}/max_freq" to it.toString() }
                    }
                }
                profile.blockDevice?.let { writes += "/sys/block/$it/queue/rq_affinity" to "1" }
                if (profile.hasPowerEfficientWq) writes += "/sys/module/workqueue/parameters/power_efficient" to "Y"
                ThermalMode.STOCK
            }

            TuningProfile.PERFORMANCE -> {
                for ((idx, c) in profile.clusters.withIndex()) {
                    val minFreq = if (idx == 0) {
                        c.availableFreqsKhz.firstOrNull { it >= 800_000L } ?: c.availableFreqsKhz.firstOrNull()
                    } else {
                        c.availableFreqsKhz.firstOrNull()
                    }
                    minFreq?.let { writes += "${c.basePath}/scaling_min_freq" to it.toString() }
                    c.availableFreqsKhz.lastOrNull()?.let { writes += "${c.basePath}/scaling_max_freq" to it.toString() }
                    writeClusterGovRates(c, "1000", "1000", "5000")
                }
                when (profile.gpu.backend) {
                    GpuBackend.PIXEL_MALI -> {
                        val gpuFloor = profile.gpu.availableFreqsKhz.firstOrNull { it >= 302_000L }
                            ?: profile.gpu.availableFreqsKhz.firstOrNull()
                        gpuFloor?.let { writes += "${profile.gpu.basePath}/scaling_min_freq" to it.toString() }
                        profile.gpu.availableFreqsKhz.lastOrNull()?.let {
                            writes += "${profile.gpu.basePath}/scaling_max_freq" to it.toString()
                        }
                        if (profile.gpu.hasDvfsPeriod) writes += "${profile.gpu.basePath}/dvfs_period" to "10"
                        if (profile.gpu.hasShaderPwroffTimeout) writes += "${profile.gpu.basePath}/mcu_shader_pwroff_timeout" to "2500"
                    }
                    GpuBackend.EXYNOS_MALI -> if (profile.gpu.availableFreqsKhz.size > 2) {
                        val gpuFloor = profile.gpu.availableFreqsKhz.firstOrNull { it >= 338_000L }
                            ?: profile.gpu.availableFreqsKhz[1]
                        val unlockMax = if (profile.gpu.maxClockNode == "dvfs_max_lock") "0" else profile.gpu.availableFreqsKhz.last().toString()
                        writes += "${profile.gpu.basePath}/${profile.gpu.minClockNode}" to gpuFloor.toString()
                        writes += "${profile.gpu.basePath}/${profile.gpu.maxClockNode}" to unlockMax
                        if (profile.gpu.hasHighspeedClock) writes += "${profile.gpu.basePath}/highspeed_clock" to "546000"
                        if (profile.gpu.hasHighspeedLoad) writes += "${profile.gpu.basePath}/highspeed_load" to "70"
                        writes += "/dev/stune/top-app/schedtune.prefer_idle" to "1"
                        writes += "/dev/stune/top-app/schedtune.boost" to "10"
                        writes += "/dev/stune/foreground/schedtune.prefer_idle" to "1"
                    }
                    GpuBackend.ADRENO_KGSL -> if (profile.gpu.availableFreqsKhz.size > 2) {
                        val gpuFloor = profile.gpu.availableFreqsKhz.firstOrNull { it >= 350_000L }
                            ?: profile.gpu.availableFreqsKhz[1]
                        writes += "${profile.gpu.basePath}/devfreq/min_freq" to (gpuFloor * gpuMul).toString()
                        writes += "${profile.gpu.basePath}/devfreq/max_freq" to (profile.gpu.availableFreqsKhz.last() * gpuMul).toString()
                        if (profile.gpu.hasAdrenoThrottling) writes += "${profile.gpu.basePath}/throttling" to "1"
                        if (profile.gpu.hasAdrenoBoost) writes += "${profile.gpu.basePath}/adrenoboost" to "1"
                    }
                    GpuBackend.GENERIC_DEVFREQ -> if (profile.gpu.availableFreqsKhz.size > 2) {
                        val gpuFloor = profile.gpu.availableFreqsKhz[profile.gpu.availableFreqsKhz.size / 4]
                        writes += "${profile.gpu.basePath}/min_freq" to (gpuFloor * gpuMul).toString()
                        writes += "${profile.gpu.basePath}/max_freq" to (profile.gpu.availableFreqsKhz.last() * gpuMul).toString()
                    }
                    GpuBackend.NONE -> Unit
                }
                mifBus?.let { bus ->
                    findBusFreqAtLeast(bus, 1_014_000L)?.let { writes += "${bus.basePath}/${bus.minFreqNode}" to it.toString() }
                    if (bus.maxFreqWritable) {
                        bus.availableFreqsHz.lastOrNull()?.let { writes += "${bus.basePath}/max_freq" to it.toString() }
                    }
                }
                dsuBus?.let { bus ->
                    findBusFreqAtLeast(bus, 970_000L)?.let { writes += "${bus.basePath}/${bus.minFreqNode}" to it.toString() }
                    if (bus.maxFreqWritable) {
                        bus.availableFreqsHz.lastOrNull()?.let { writes += "${bus.basePath}/max_freq" to it.toString() }
                    }
                }
                profile.blockDevice?.let { writes += "/sys/block/$it/queue/rq_affinity" to "2" }
                if (profile.hasPowerEfficientWq) writes += "/sys/module/workqueue/parameters/power_efficient" to "N"
                ThermalMode.STOCK
            }

            TuningProfile.GAMING -> {
                for ((idx, c) in profile.clusters.withIndex()) {
                    val minFreq = if (idx == 0) {
                        c.availableFreqsKhz.firstOrNull { it >= 955_000L } ?: c.availableFreqsKhz.firstOrNull()
                    } else if (c.availableFreqsKhz.size > 4) {
                        c.availableFreqsKhz[2]
                    } else {
                        c.availableFreqsKhz.firstOrNull()
                    }
                    minFreq?.let { writes += "${c.basePath}/scaling_min_freq" to it.toString() }
                    c.availableFreqsKhz.lastOrNull()?.let { writes += "${c.basePath}/scaling_max_freq" to it.toString() }
                    writeClusterGovRates(c, "500", "500", "5000")
                }
                when (profile.gpu.backend) {
                    GpuBackend.PIXEL_MALI -> if (profile.gpu.availableFreqsKhz.size > 3) {
                        val floor = profile.gpu.availableFreqsKhz.firstOrNull { it >= 467_000L }
                            ?: profile.gpu.availableFreqsKhz[profile.gpu.availableFreqsKhz.size / 3]
                        writes += "${profile.gpu.basePath}/scaling_min_freq" to floor.toString()
                        writes += "${profile.gpu.basePath}/scaling_max_freq" to profile.gpu.availableFreqsKhz.last().toString()
                        if (profile.gpu.hasDvfsPeriod) writes += "${profile.gpu.basePath}/dvfs_period" to "8"
                        if (profile.gpu.hasShaderPwroffTimeout) writes += "${profile.gpu.basePath}/mcu_shader_pwroff_timeout" to "4000"
                        if (profile.gpu.hasIdleHysteresis) writes += "${profile.gpu.basePath}/idle_hysteresis_time" to "4000"
                    }
                    GpuBackend.EXYNOS_MALI -> if (profile.gpu.availableFreqsKhz.size > 2) {
                        val floor = profile.gpu.availableFreqsKhz.firstOrNull { it >= 377_000L }
                            ?: profile.gpu.availableFreqsKhz[profile.gpu.availableFreqsKhz.size / 2]
                        val unlockMax = if (profile.gpu.maxClockNode == "dvfs_max_lock") "0" else profile.gpu.availableFreqsKhz.last().toString()
                        writes += "${profile.gpu.basePath}/${profile.gpu.minClockNode}" to floor.toString()
                        writes += "${profile.gpu.basePath}/${profile.gpu.maxClockNode}" to unlockMax
                        if (profile.gpu.hasHighspeedClock) writes += "${profile.gpu.basePath}/highspeed_clock" to "546000"
                        if (profile.gpu.hasHighspeedLoad) writes += "${profile.gpu.basePath}/highspeed_load" to "70"
                        writes += "/dev/stune/top-app/schedtune.prefer_idle" to "1"
                        writes += "/dev/stune/top-app/schedtune.boost" to "10"
                        writes += "/dev/stune/foreground/schedtune.prefer_idle" to "1"
                    }
                    GpuBackend.ADRENO_KGSL -> if (profile.gpu.availableFreqsKhz.size > 2) {
                        val floor = profile.gpu.availableFreqsKhz.firstOrNull { it >= 450_000L }
                            ?: profile.gpu.availableFreqsKhz[profile.gpu.availableFreqsKhz.size / 3]
                        writes += "${profile.gpu.basePath}/devfreq/min_freq" to (floor * gpuMul).toString()
                        writes += "${profile.gpu.basePath}/devfreq/max_freq" to (profile.gpu.availableFreqsKhz.last() * gpuMul).toString()
                        if (profile.gpu.hasAdrenoThrottling) writes += "${profile.gpu.basePath}/throttling" to "0"
                        if (profile.gpu.hasAdrenoBoost) writes += "${profile.gpu.basePath}/adrenoboost" to "2"
                    }
                    GpuBackend.GENERIC_DEVFREQ -> if (profile.gpu.availableFreqsKhz.size > 2) {
                        val floor = profile.gpu.availableFreqsKhz[profile.gpu.availableFreqsKhz.size / 3]
                        writes += "${profile.gpu.basePath}/min_freq" to (floor * gpuMul).toString()
                        writes += "${profile.gpu.basePath}/max_freq" to (profile.gpu.availableFreqsKhz.last() * gpuMul).toString()
                    }
                    GpuBackend.NONE -> Unit
                }
                mifBus?.let { bus ->
                    findBusFreqAtLeast(bus, 1_352_000L)?.let { writes += "${bus.basePath}/${bus.minFreqNode}" to it.toString() }
                    if (bus.maxFreqWritable) {
                        bus.availableFreqsHz.lastOrNull()?.let { writes += "${bus.basePath}/max_freq" to it.toString() }
                    }
                }
                dsuBus?.let { bus ->
                    findBusFreqAtLeast(bus, 1_197_000L)?.let { writes += "${bus.basePath}/${bus.minFreqNode}" to it.toString() }
                    if (bus.maxFreqWritable) {
                        bus.availableFreqsHz.lastOrNull()?.let { writes += "${bus.basePath}/max_freq" to it.toString() }
                    }
                }
                profile.blockDevice?.let { writes += "/sys/block/$it/queue/rq_affinity" to "2" }
                if (profile.hasPowerEfficientWq) writes += "/sys/module/workqueue/parameters/power_efficient" to "N"
                if (profile.features.virtualization.hasThp) {
                    writes += "/sys/kernel/mm/transparent_hugepage/enabled" to "madvise"
                }
                if (profile.features.virtualization.hasKvmHaltPoll) {
                    writes += "/sys/module/kvm/parameters/halt_poll_ns" to "500000"
                }
                writes += "/proc/sys/vm/max_map_count" to "524288"
                ThermalMode.RELAXED
            }
        }

        // Batch all profile writes in ONE shell call so applying a profile is instant!
        val sb = StringBuilder()
        for ((p, v) in writes) {
            sb.append("echo ").append(RootShell.shellQuote(v)).append(" > ").append(RootShell.shellQuote(p)).append(" 2>/dev/null || true\n")
            store.saveSysfsTweak(p, v)
        }
        if (preset == TuningProfile.GAMING) {
            sb.appendLine("device_config set_sync_disabled_for_tests persistent 2>/dev/null || true")
            sb.appendLine("device_config put activity_manager max_phantom_processes 2147483647 2>/dev/null || true")
            sb.appendLine("settings put global settings_enable_monitor_phantom_procs false 2>/dev/null || true")
        }
        RootShell.exec(sb.toString())
        store.activeProfile = preset.title

        return if (profile.thermalControl.supported) {
            setThermalMode(profile, targetThermal).second
        } else {
            ThermalMode.STOCK
        }
    }

    /**
     * Patches the `boot` partition's `WND_PKVM_OFF` marker via `magiskboot`
     * so Pixel Tensor devices can switch pKVM <-> standard nVHE without modifying
     * `vendor_boot` (keeping stock AVB / dm-verity untouched). Requires reboot.
     *
     * Pass [slotOverride] (`"_a"` or `"_b"`) to patch the inactive A/B slot
     * directly (e.g. right after an OTA flash).
     */
    suspend fun setPixelPkvmDisabled(
        disablePkvm: Boolean,
        slotOverride: String? = null,
    ): Pair<Boolean, String> {
        if (!RootShell.isRootAvailable) return false to "Root required"
        // WND_PKVM_OFF=0\0 <-> WND_PKVM_OFF=1\0
        val fromHex = if (disablePkvm) "574e445f504b564d5f4f46463d3000" else "574e445f504b564d5f4f46463d3100"
        val toHex = if (disablePkvm) "574e445f504b564d5f4f46463d3100" else "574e445f504b564d5f4f46463d3000"
        val targetLabel = if (disablePkvm) "Standard nVHE (pKVM off)" else "Protected KVM (pKVM on)"
        val bundledMb = WonderfulCtl.magiskbootPath?.let { RootShell.shellQuote(it) } ?: "''"
        val slotExpr = when (slotOverride) {
            "_a", "_b" -> "SLOT=${RootShell.shellQuote(slotOverride)}"
            else -> "SLOT=$(getprop ro.boot.slot_suffix 2>/dev/null || true)"
        }
        val script = """
            set -e
            MB=""
            for c in $bundledMb /data/adb/ksu/bin/magiskboot /data/adb/ap/bin/magiskboot /data/adb/magisk/magiskboot; do
                if [ -n "${'$'}c" ] && [ -x "${'$'}c" ]; then MB="${'$'}c"; break; fi
            done
            if [ -z "${'$'}MB" ]; then echo "ERR:magiskboot not found"; exit 2; fi
            $slotExpr
            BOOT="/dev/block/by-name/boot${'$'}SLOT"
            if [ ! -e "${'$'}BOOT" ]; then echo "ERR:boot partition not found (${'$'}BOOT)"; exit 3; fi
            WORK="/data/local/tmp/wnd_pkvm_patch"
            rm -rf "${'$'}WORK" && mkdir -p "${'$'}WORK"
            trap 'rm -rf "${'$'}WORK"' EXIT
            dd if="${'$'}BOOT" of="${'$'}WORK/boot.img" bs=4096 2>/dev/null
            mkdir -p /data/adb/wonderful
            if [ ! -f "/data/adb/wonderful/boot_orig${'$'}SLOT.img" ]; then
                cp "${'$'}WORK/boot.img" "/data/adb/wonderful/boot_orig${'$'}SLOT.img"
            fi
            cd "${'$'}WORK"
            if ! "${'$'}MB" unpack boot.img >/dev/null 2>&1; then
                echo "ERR:failed to unpack boot.img"
                exit 4
            fi
            if [ ! -f kernel ]; then echo "ERR:kernel missing in boot.img"; exit 4; fi
            if "${'$'}MB" hexpatch kernel "$toHex" "$toHex" >/dev/null 2>&1; then
                echo "ALREADY"
                exit 0
            fi
            if ! "${'$'}MB" hexpatch kernel "$fromHex" "$toHex" >/dev/null 2>&1; then
                echo "ERR:Wonderful Kernel v2.6.0+ required for boot-only pKVM toggle"
                exit 5
            fi
            if ! "${'$'}MB" repack boot.img new-boot.img >/dev/null 2>&1 || [ ! -s new-boot.img ]; then
                echo "ERR:repack failed"
                exit 6
            fi
            dd if=new-boot.img of="${'$'}BOOT" bs=4096 conv=fsync 2>/dev/null
            echo "OK:${'$'}SLOT"
        """.trimIndent()
        val res = RootShell.exec(script)
        val out = res.stdout.trim()
        return when {
            out.contains("ALREADY") -> true to "Already configured for $targetLabel (reboot if not active yet)"
            out.contains("OK:") -> true to "Patched boot for $targetLabel — reboot to apply"
            else -> {
                val err = out.lineSequence().firstOrNull { it.startsWith("ERR:") }?.removePrefix("ERR:")
                    ?: "Failed to patch boot partition"
                false to err
            }
        }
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
