package org.wonderful.kernelmanager.hardware

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import android.view.Display
import android.view.WindowManager
import org.wonderful.kernelmanager.root.RootShell
import org.wonderful.kernelmanager.root.WonderfulCtl

enum class SocFamily(val displayName: String) {
    TENSOR_G4("Google Tensor G4 (zumapro)"),
    TENSOR_LEGACY("Google Tensor (gs/zuma)"),
    EXYNOS_9810("Samsung Exynos 9810"),
    SNAPDRAGON("Qualcomm Snapdragon"),
    MEDIATEK("MediaTek"),
    GENERIC("Generic ARM64"),
}

enum class RootMethod(val displayName: String) {
    KERNELSU_NEXT("KernelSU-Next"),
    KERNELSU("KernelSU"),
    MAGISK("Magisk"),
    APATCH("APatch"),
    SU_OTHER("Root (su)"),
    NONE("No Root"),
}

data class CpuClusterSpec(
    val policyId: Int,
    val label: String,
    val basePath: String,
    val affectedCpus: String,
    val availableFreqsKhz: List<Long>,
    val availableGovernors: List<String>,
)

enum class GpuBackend {
    PIXEL_MALI,
    EXYNOS_MALI,
    ADRENO_KGSL,
    GENERIC_DEVFREQ,
    NONE,
}

data class GpuSpec(
    val backend: GpuBackend,
    val basePath: String,
    val availableFreqsKhz: List<Long>,
    val availableGovernors: List<String>,
    val hasHeadroom: Boolean,
    val hasPowerPolicy: Boolean,
    val hasHistoryDepth: Boolean = false,
    val hasGpuTop: Boolean = false,
    val hasDvfsPeriod: Boolean = false,
    val hasShaderPwroffTimeout: Boolean = false,
    val hasIdleHysteresis: Boolean = false,
    val minClockNode: String = "min_clock",
    val maxClockNode: String = "max_clock",
    val hasHighspeedClock: Boolean = false,
    val hasHighspeedLoad: Boolean = false,
    val governorUsesIndex: Boolean = false,
    val displayName: String = "",
    val freqWriteMultiplier: Long = 1L,
    val hasAdrenoThrottling: Boolean = false,
    val hasAdrenoBoost: Boolean = false,
    val hasAdrenoForceClk: Boolean = false,
    val hasAdrenoForceBus: Boolean = false,
    val hasAdrenoBusyPct: Boolean = false,
    val hasAdrenoPwrlevel: Boolean = false,
    val adrenoNumPwrlevels: Int = 0,
)

data class DisplayControlSpec(
    val backlightDir: String? = null,
    val panelDir: String? = null,
    val hasHbmMode: Boolean = false,
    val hasDimmingOn: Boolean = false,
    val hasAclMode: Boolean = false,
    val hasCabcMode: Boolean = false,
    val hasMinVrefresh: Boolean = false,
    val hasRefreshRate: Boolean = false,
    val kcalDir: String? = null,
    val mdnieDir: String? = null,
) {
    val hasPanelControls: Boolean
        get() = hasHbmMode || hasDimmingOn || hasAclMode || hasCabcMode || hasMinVrefresh
}

data class DevfreqBusSpec(
    val name: String,
    val label: String,
    val basePath: String,
    val availableFreqsHz: List<Long>,
    val availableGovernors: List<String>,
    val minFreqNode: String = "min_freq",
    val maxFreqWritable: Boolean = true,
)

data class MiscControlSpec(
    val hasKsm: Boolean = false,
    val hasUclamp: Boolean = false,
    val hasSchedAutogroup: Boolean = false,
    val hasSchedChildRunsFirst: Boolean = false,
    val hasSchedBore: Boolean = false,
    val fsyncPath: String? = null,
    val hasPrintk: Boolean = false,
    val hasEntropyThresholds: Boolean = false,
    val hasWbtLat: Boolean = false,
    val wakelockParams: List<Pair<String, String>> = emptyList(),
)

enum class VoltageBackend {
    WONDERFUL_TENSOR,
    EXYNOS_PERCENT,
    NONE,
}

data class VoltageDomainSpec(
    val id: String,
    val label: String,
    val group: String,
    val marginPath: String,
    val fvTablePath: String?,
)

data class VoltageSpec(
    val backend: VoltageBackend,
    val stepUv: Int,
    val minUv: Int,
    val maxUv: Int,
    val domains: List<VoltageDomainSpec>,
    val writable: Boolean = true,
)

data class ChargerSpec(
    val chargerDir: String?,
    val hasBypassCharging: Boolean,
    val hasChargeCurrentLimit: Boolean,
    val hasChargeVoltageLimit: Boolean,
    val hasChargeStopLevel: Boolean,
    val hasChargeStartLevel: Boolean,
    val fallbackCurrentLimitPath: String?,
    val genericSuspendPath: String? = null,
    val genericSuspendInvert: Boolean = false,
    val genericSuspendLabel: String? = null,
)

data class ThermalZoneSpec(
    val name: String,
    val tempPath: String,
)

data class ThermalControlSpec(
    val hasThermalHal: Boolean = false,
    val hasCoolingDevices: Boolean = false,
    val bigPassiveTripPath: String? = null,
) {
    val supported: Boolean
        get() = hasThermalHal || bigPassiveTripPath != null
}

data class KernelBuildDetails(
    val release: String,
    val fullVersionString: String,
    val compiler: String?,
    val buildDate: String?,
    val arch: String,
    val isWonderfulKernel: Boolean,
    val hasIntegratedModules: Boolean,
    val hasGccLto: Boolean,
    val hasCassScheduler: Boolean,
    val hasTcpPlb: Boolean,
    val cmdline: String?,
    /** `user@host` that compiled the kernel, from /proc/version. */
    val builder: String? = null,
    /** Self-reported Wonderful build metadata, null if the kernel doesn't expose it. */
    val wonderfulBuild: WonderfulBuildInfo? = null,
    /** Kernel build sequence number (e.g. "#10") from uname version. */
    val buildNumber: String? = null,
    /** Preemption & SMP model (e.g. "SMP PREEMPT") from uname version. */
    val preemptModel: String? = null,
    /** Detected LTO mode (e.g. "Clang Full LTO", "Clang ThinLTO", "GCC LTO"). */
    val ltoMode: String? = null,
    val hasRelr: Boolean = false,
    val hasRamoops: Boolean = false,
    val hasHugetlb: Boolean = false,
    val hasKsm: Boolean = false,
    val hasExynosKvmEl2: Boolean = false,
    val inferredVersion: String? = null,
    val inferredVariant: String? = null,
    val configAvailable: Boolean = false,
)

data class VirtualizationInfo(
    val hasKvmDevice: Boolean,
    val kvmMode: String,
    val hasVhostNet: Boolean,
    val hasVhostVsock: Boolean,
    val hasKvmHaltPoll: Boolean,
    val hasThp: Boolean,
    val hasBpfJit: Boolean,
    val hasLseAtomics: Boolean,
    val hasPtrAuth: Boolean,
    val cmdlineKvmMode: String? = null,
    val dmesgKvmInit: String? = null,
    val pkvmBootMarker: Boolean? = null,
    val pkvmOverriddenByBoot: Boolean = false,
    val pkvmDisabledByCmdline: Boolean = false,
)

data class FeatureFlags(
    val kernelRelease: String,
    val rootMethod: RootMethod,
    val rootVersion: String?,
    /** KernelSU kernel<->userspace API level (the "uapi" in `ksud -V`). */
    val rootUapi: Int? = null,
    val hasKernelSu: Boolean,
    val ksuVersion: String?,
    val hasSusfs: Boolean,
    val susfsVersion: String?,
    val hasNoMount: Boolean,
    val noMountVersion: String?,
    val droidspacesReady: Boolean,
    val hasMglru: Boolean,
    val hasBbr: Boolean,
    val hasZramWriteback: Boolean,
    val build: KernelBuildDetails,
    val virtualization: VirtualizationInfo,
)

data class SensorSummary(
    val name: String,
    val vendor: String,
    val typeLabel: String,
)

data class DeviceInfo(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val codename: String,
    val board: String,
    val product: String,
    val hardware: String,
    val hardwareRevision: String?,
    val socName: String,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildId: String,
    val buildDisplay: String,
    val buildType: String,
    val buildTags: String,
    val fingerprint: String,
    val bootloader: String,
    val baseband: String,
    val abiList: String,
    val pageSizeKb: Int,
    val cpuCores: Int,
    val cpuFeatures: List<String>,
    val cpuCaches: List<String>,
    val gpuDriver: String?,
    val vulkanVersion: String?,
    val displaySummary: String,
    val displayModes: String?,
    val hdrCapabilities: String?,
    val wideColorGamut: Boolean,
    val ramTotalMb: Long,
    val storageTotalGb: Float,
    val storageUsedGb: Float,
    val systemTotalGb: Float,
    val systemUsedGb: Float,
    val uptimeMs: Long,
    val deepSleepMs: Long,
    val selinuxMode: String?,
    val verifiedBootState: String?,
    val verityMode: String?,
    val activeSlot: String?,
    val bootloaderLockState: String?,
    val trebleEnabled: Boolean?,
    val vndkVersion: String?,
    val encryptionState: String?,
    val sensors: List<SensorSummary>,
)

data class BatteryHealthInfo(
    val cycleCount: Int?,
    val designCapacityMah: Int?,
    val fullCapacityMah: Int?,
    val healthPercent: Int?,
    val healthLabel: String,
    val technology: String,
    val mfgDate: String?,
    val firstUsageDate: String?,
    val pluggedType: String,
    val resistanceMohm: Int?,
)

data class UfsHealthInfo(
    val blockDevice: String?,
    val vendor: String?,
    val model: String?,
    val revision: String?,
    val lifeTimeA: String?,
    val lifeTimeB: String?,
    val preEolInfo: String?,
    val specVersion: String?,
    val gearInfo: String?,
    val storageTotalGb: Float,
    val storageUsedGb: Float,
)

data class LedSpec(
    val name: String,
    val label: String,
    val basePath: String,
    val maxBrightness: Int,
    val hasTrigger: Boolean,
)

data class HardwareProfile(
    val deviceModel: String,
    val deviceCodename: String,
    val androidVersion: String,
    val socFamily: SocFamily,
    val clusters: List<CpuClusterSpec>,
    val gpu: GpuSpec,
    val voltage: VoltageSpec,
    val charger: ChargerSpec,
    val blockDevice: String?,
    val ufsDir: String?,
    val bclDir: String?,
    val thermalZones: List<ThermalZoneSpec>,
    val leds: List<LedSpec>,
    val hasExynosHotplug: Boolean,
    val hasExynosCstate: Boolean,
    val hasPowerEfficientWq: Boolean,
    val features: FeatureFlags,
    val deviceInfo: DeviceInfo,
    val batteryHealth: BatteryHealthInfo,
    val ufsHealth: UfsHealthInfo,
    val displayControl: DisplayControlSpec = DisplayControlSpec(),
    val devfreqBuses: List<DevfreqBusSpec> = emptyList(),
    val miscControl: MiscControlSpec = MiscControlSpec(),
    val odpmEnergyPaths: List<String> = emptyList(),
    val thermalControl: ThermalControlSpec = ThermalControlSpec(),
)

object HardwareDetector {
    private val pixelDomainMeta = listOf(
        Triple("lit", "CPU Little (A520)", "CPU"),
        Triple("mid", "CPU Mid (A720)", "CPU"),
        Triple("big", "CPU Prime (X4)", "CPU"),
        Triple("dsu", "DSU / L3 Cache", "CPU"),
        Triple("g3d", "GPU Shaders", "GPU"),
        Triple("g3dl2", "GPU Top / L2", "GPU"),
        Triple("mif", "Memory (MIF)", "Bus & AI"),
        Triple("int", "Interconnect (INT)", "Bus & AI"),
        Triple("bci", "Bus Cache (BCI)", "Bus & AI"),
        Triple("tpu", "Edge TPU", "Bus & AI"),
        Triple("disp", "Display (DPU)", "Other"),
        Triple("mfc", "Video Codec (MFC)", "Other"),
    )

    private val exynosWonderfulDomainMeta = listOf(
        Triple("lit", "CPU Little (A55)", "CPU"),
        Triple("big", "CPU Big (M3)", "CPU"),
        Triple("g3d", "GPU (Mali-G72)", "GPU"),
        Triple("mif", "Memory (MIF)", "Bus & Media"),
        Triple("int", "Interconnect (INT)", "Bus & Media"),
        Triple("disp", "Display (DPU)", "Bus & Media"),
        Triple("cam", "Camera (CAM)", "Camera & NPU"),
        Triple("intcam", "Camera Bus (INTCAM)", "Camera & NPU"),
        Triple("iva", "Vision (IVA)", "Camera & NPU"),
        Triple("score", "DSP (SCORE)", "Camera & NPU"),
        Triple("fsys0", "Storage / USB (FSYS0)", "Other"),
        Triple("aud", "Audio (AUD)", "Other"),
        Triple("cp", "Modem (CP)", "Other"),
    )

    private val exynosDomainMeta = listOf(
        Triple("big", "CPU Big (M3)", "big_margin_percent"),
        Triple("lit", "CPU Little (A55)", "lit_margin_percent"),
        Triple("g3d", "GPU (Mali-G72)", "g3d_margin_percent"),
        Triple("mif", "Memory (MIF)", "mif_margin_percent"),
        Triple("int", "Interconnect (INT)", "int_margin_percent"),
    )

    suspend fun detect(context: Context): HardwareProfile {
        WonderfulCtl.init(context)
        val board = Build.BOARD.lowercase()
        val device = Build.DEVICE.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val uts = runCatching { Os.uname() }.getOrNull()
        val unameR = uts?.release?.takeIf { it.isNotBlank() }
            ?: RootShell.execLocal("uname", "-r").stdout.trim()
            .ifEmpty { System.getProperty("os.version") ?: "unknown" }

        val socMfr = if (Build.VERSION.SDK_INT >= 31) Build.SOC_MANUFACTURER.lowercase() else ""
        val socModel = if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL.lowercase() else ""
        val soc = when {
            device in setOf("komodo", "caiman", "tokay", "comet", "tegu") ||
                board.contains("zumapro") || board.contains("caimito") -> SocFamily.TENSOR_G4
            hardware.contains("gs101") || hardware.contains("gs201") ||
                hardware.contains("zuma") || board.contains("shusky") || board.contains("pantah") -> SocFamily.TENSOR_LEGACY
            hardware.contains("9810") || board.contains("9810") || device in setOf("crownlte", "star2lte", "starlte") -> SocFamily.EXYNOS_9810
            socMfr.contains("qti") || socMfr.contains("qualcomm") || hardware == "qcom" ||
                socModel.startsWith("sm") || socModel.startsWith("sdm") || socModel.startsWith("qcs") -> SocFamily.SNAPDRAGON
            socMfr.contains("mediatek") || hardware.startsWith("mt") || socModel.startsWith("mt") -> SocFamily.MEDIATEK
            else -> SocFamily.GENERIC
        }

        // Batch static existence checks in ONE zero-fork shell round-trip.
        val chargerDir = "/sys/devices/platform/google,charger"
        val samsungChargerDir = "/sys/class/power_supply/battery"
        val existProbe = RootShell.existsAll(
            listOf(
                "/sys/kernel/wonderful/volt_margin",
                "/sys/kernel/wonderful/fv_tables",
                "/sys/power/percent_margin",
                chargerDir,
                "$chargerDir/bypass_charging",
                "$chargerDir/charge_current_limit_ma",
                "$chargerDir/charge_voltage_limit_mv",
                "$chargerDir/charge_stop_level",
                "$chargerDir/charge_start_level",
                "$samsungChargerDir/bypass_charging",
                "$samsungChargerDir/charge_current_limit_ma",
                "$samsungChargerDir/charge_voltage_limit_mv",
                "$samsungChargerDir/charge_stop_level",
                "$samsungChargerDir/charge_start_level",
                "/sys/class/power_supply/battery/constant_charge_current_max",
                "/sys/class/power_supply/main-charger/constant_charge_current_max",
                "/sys/class/power_supply/battery/input_suspend",
                "/sys/class/power_supply/main-charger/input_suspend",
                "/sys/class/power_supply/battery/batt_slate_mode",
                "/sys/class/power_supply/battery/charging_enabled",
                "/sys/block/sda/queue/scheduler",
                "/sys/block/sda/size",
                "/sys/block/mmcblk0/queue/scheduler",
                "/sys/block/mmcblk0/size",
                "/sys/block/nvme0n1/queue/scheduler",
                "/sys/block/nvme0n1/size",
                "/sys/power/cpuhotplug/enabled",
                "/sys/power/cstate_control",
                "/sys/module/workqueue/parameters/power_efficient",
                "/dev/kvm",
                "/dev/vhost-net",
                "/dev/vhost-vsock",
                "/sys/module/kvm/parameters/halt_poll_ns",
                "/sys/kernel/mm/transparent_hugepage/enabled",
                "/sys/kernel/mm/lru_gen/enabled",
                "/sys/kernel/mm/ksm/run",
                "/sys/kernel/mm/hugepages",
                "/sys/fs/pstore",
                "/proc/config.gz",
                "/proc/sys/net/ipv4/tcp_plb_enabled",
                "/sys/block/zram0/writeback_limit",
                "/proc/sys/kernel/sched_util_clamp_min",
                "/proc/sys/kernel/sched_autogroup_enabled",
                "/proc/sys/kernel/sched_child_runs_first",
                "/proc/sys/kernel/sched_bore",
                "/proc/sys/kernel/printk",
                "/proc/sys/kernel/random/read_wakeup_threshold",
                "/sys/kernel/dyn_fsync/Dyn_fsync_active",
                "/sys/module/sync/parameters/fsync_enabled",
                "/sys/devices/platform/kcal_ctrl.0/kcal",
                "/sys/class/mdnie/mdnie/mode",
                "/sys/block/sda/queue/wbt_lat_usec",
                "/sys/block/mmcblk0/queue/wbt_lat_usec",
                "/sys/block/nvme0n1/queue/wbt_lat_usec",
            )
        )

        val clusters = detectClusters(soc)
        val gpu = detectGpu()
        val voltage = detectVoltage(existProbe, soc)
        val charger = detectCharger(chargerDir, samsungChargerDir, existProbe)
        val blockDev = when {
            "/sys/block/sda/queue/scheduler" in existProbe || "/sys/block/sda/size" in existProbe -> "sda"
            "/sys/block/mmcblk0/queue/scheduler" in existProbe || "/sys/block/mmcblk0/size" in existProbe -> "mmcblk0"
            "/sys/block/nvme0n1/queue/scheduler" in existProbe || "/sys/block/nvme0n1/size" in existProbe -> "nvme0n1"
            else -> null
        }

        // Single batched platform discovery (UFS, BCL, thermal zones, CPU caches, display, devfreq, wakelocks)
        val platformDiscovery = discoverPlatformPaths(existProbe)
        val ufsDir = platformDiscovery.ufsDir
        val bclDir = platformDiscovery.bclDir
        val thermalZones = platformDiscovery.thermalZones
        val leds = detectLeds()

        val miscControl = MiscControlSpec(
            hasKsm = "/sys/kernel/mm/ksm/run" in existProbe,
            hasUclamp = "/proc/sys/kernel/sched_util_clamp_min" in existProbe,
            hasSchedAutogroup = "/proc/sys/kernel/sched_autogroup_enabled" in existProbe,
            hasSchedChildRunsFirst = "/proc/sys/kernel/sched_child_runs_first" in existProbe,
            hasSchedBore = "/proc/sys/kernel/sched_bore" in existProbe,
            fsyncPath = when {
                "/sys/kernel/dyn_fsync/Dyn_fsync_active" in existProbe -> "/sys/kernel/dyn_fsync/Dyn_fsync_active"
                "/sys/module/sync/parameters/fsync_enabled" in existProbe -> "/sys/module/sync/parameters/fsync_enabled"
                else -> null
            },
            hasPrintk = "/proc/sys/kernel/printk" in existProbe,
            hasEntropyThresholds = "/proc/sys/kernel/random/read_wakeup_threshold" in existProbe,
            hasWbtLat = blockDev != null && "/sys/block/$blockDev/queue/wbt_lat_usec" in existProbe,
            wakelockParams = platformDiscovery.wakelockParams,
        )

        val cpuInfoRaw = RootShell.readFile("/proc/cpuinfo").orEmpty()
        val cpuFeatures = parseCpuFeatures(cpuInfoRaw)

        val features = detectFeatures(
            kernelRelease = unameR,
            utsVersion = uts?.version,
            utsMachine = uts?.machine,
            soc = soc,
            hasWonderfulSysfs = voltage.backend == VoltageBackend.WONDERFUL_TENSOR,
            existProbe = existProbe,
            cpuFeatures = cpuFeatures,
        )
        val deviceInfo = detectDeviceInfo(
            context = context,
            soc = soc,
            cpuFeatures = cpuFeatures,
            cpuCaches = platformDiscovery.cpuCaches,
        )
        val batteryHealth = detectBatteryHealth(context)
        val ufsHealth = detectUfsHealth(blockDev, ufsDir, deviceInfo.storageTotalGb, deviceInfo.storageUsedGb)

        return HardwareProfile(
            deviceModel = Build.MODEL,
            deviceCodename = Build.DEVICE,
            androidVersion = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            socFamily = soc,
            clusters = clusters,
            gpu = gpu,
            voltage = voltage,
            charger = charger,
            blockDevice = blockDev,
            ufsDir = ufsDir,
            bclDir = bclDir,
            thermalZones = thermalZones,
            leds = leds,
            hasExynosHotplug = "/sys/power/cpuhotplug/enabled" in existProbe,
            hasExynosCstate = "/sys/power/cstate_control" in existProbe,
            hasPowerEfficientWq = "/sys/module/workqueue/parameters/power_efficient" in existProbe,
            features = features,
            deviceInfo = deviceInfo,
            batteryHealth = batteryHealth,
            ufsHealth = ufsHealth,
            displayControl = platformDiscovery.displayControl,
            devfreqBuses = platformDiscovery.devfreqBuses,
            miscControl = miscControl,
            odpmEnergyPaths = platformDiscovery.odpmEnergyPaths,
            thermalControl = platformDiscovery.thermalControl,
        )
    }

    private data class PlatformDiscovery(
        val ufsDir: String?,
        val bclDir: String?,
        val thermalZones: List<ThermalZoneSpec>,
        val cpuCaches: List<String>,
        val displayControl: DisplayControlSpec = DisplayControlSpec(),
        val devfreqBuses: List<DevfreqBusSpec> = emptyList(),
        val wakelockParams: List<Pair<String, String>> = emptyList(),
        val odpmEnergyPaths: List<String> = emptyList(),
        val thermalControl: ThermalControlSpec = ThermalControlSpec(),
    )

    private suspend fun discoverPlatformPaths(existProbe: Set<String>): PlatformDiscovery {
        if (!RootShell.isRootAvailable) {
            return PlatformDiscovery(null, null, emptyList(), readLocalCpuCaches())
        }
        val out = RootShell.exec(
            """
            UFS_DIR=$(ls -d /sys/devices/platform/*.ufs /sys/devices/platform/soc/*.ufshc /sys/bus/platform/drivers/ufshcd-pltfrm/*.ufs 2>/dev/null | head -n 1)
            BCL_DIR=$(ls -d /sys/devices/virtual/mitigation/bcl /sys/devices/platform/*.mitigation 2>/dev/null | head -n 1)
            BL_DIR=$(ls -d /sys/class/backlight/panel0-backlight /sys/class/backlight/* 2>/dev/null | head -n 1)
            PANEL_DIR=$(ls -d /sys/class/drm/card0/device/primary-panel /sys/devices/platform/exynos-drm/primary-panel /sys/devices/platform/gs-drm-connector/panel 2>/dev/null | head -n 1)
            [ -z "${'$'}PANEL_DIR" ] && [ -n "${'$'}BL_DIR" ] && [ -e "${'$'}BL_DIR/device/refresh_rate" ] && PANEL_DIR="${'$'}BL_DIR/device"
            echo "UFS=${'$'}UFS_DIR"
            echo "BCL=${'$'}BCL_DIR"
            echo "BL=${'$'}BL_DIR"
            echo "PANEL=${'$'}PANEL_DIR"
            if [ -n "${'$'}BL_DIR" ]; then
              [ -e "${'$'}BL_DIR/hbm_mode" ] && echo "DISP=hbm"
              [ -e "${'$'}BL_DIR/dimming_on" ] && echo "DISP=dimming"
              [ -e "${'$'}BL_DIR/acl_mode" ] && echo "DISP=acl"
              [ -e "${'$'}BL_DIR/cabc_mode" ] && echo "DISP=cabc"
            fi
            if [ -n "${'$'}PANEL_DIR" ]; then
              [ -e "${'$'}PANEL_DIR/min_vrefresh" ] && echo "DISP=min_vrefresh"
              [ -e "${'$'}PANEL_DIR/refresh_rate" ] && echo "DISP=refresh_rate"
            fi
            COUNT=0
            for z in /sys/class/thermal/thermal_zone*; do
              [ -r "${'$'}z/type" ] && [ -r "${'$'}z/temp" ] || continue
              t=''; IFS= read -r t < "${'$'}z/type" 2>/dev/null
              case "${'$'}t" in
                BIG|MID|LITTLE|G3D|TPU|battery|quiet_therm|skin*|soc*|cpu*|gpu*)
                  echo "TZ=${'$'}t|${'$'}z/temp"
                  COUNT=$((COUNT + 1))
                  [ "${'$'}COUNT" -ge 12 ] && break
                  ;;
              esac
            done
            for c in /sys/devices/system/cpu/cpu0/cache/index*; do
              [ -r "${'$'}c/level" ] && [ -r "${'$'}c/size" ] || continue
              lv=''; tp=''; sz=''
              IFS= read -r lv < "${'$'}c/level" 2>/dev/null
              IFS= read -r tp < "${'$'}c/type" 2>/dev/null
              IFS= read -r sz < "${'$'}c/size" 2>/dev/null
              [ -n "${'$'}sz" ] && echo "CACHE=L${'$'}lv ${'$'}tp: ${'$'}sz"
            done
            DF_CNT=0
            for d in /sys/class/devfreq/*; do
              [ -r "${'$'}d/cur_freq" ] && [ -r "${'$'}d/available_frequencies" ] || continue
              n=${'$'}{d##*/}
              case "${'$'}n" in
                *mali*|*gpu*|*kgsl*) continue ;;
                *mif*|*int*|*disp*|*dsu*|*tpu*|*bci*|*llcc*|*ddr*|*bus*|*cam*|*ufshc*)
                  af=''; ag=''; mn='min_freq'; mxw=0
                  IFS= read -r af < "${'$'}d/available_frequencies" 2>/dev/null
                  IFS= read -r ag < "${'$'}d/available_governors" 2>/dev/null
                  [ -e "${'$'}d/scaling_devfreq_min" ] && mn='scaling_devfreq_min'
                  case "$(ls -l "${'$'}d/max_freq" 2>/dev/null)" in -?w*) mxw=1 ;; esac
                  [ -n "${'$'}af" ] && echo "DF=${'$'}n|${'$'}d|${'$'}af|${'$'}ag|${'$'}mn|${'$'}mxw"
                  DF_CNT=$((DF_CNT + 1))
                  [ "${'$'}DF_CNT" -ge 12 ] && break
                  ;;
              esac
            done
            for w in /sys/module/wakeup/parameters/enable_*_ws; do
              [ -r "${'$'}w" ] && echo "WL=${'$'}w"
            done
            for o in /sys/bus/iio/devices/iio:device*; do
              [ -r "${'$'}o/energy_value" ] && [ -r "${'$'}o/name" ] || continue
              on=''; IFS= read -r on < "${'$'}o/name" 2>/dev/null
              case "${'$'}on" in
                *odpm*|*ODPM*) echo "ODPM=${'$'}o/energy_value" ;;
              esac
            done
            THAL_ST=$(getprop init.svc.vendor.thermal-hal 2>/dev/null || true)
            [ -n "${'$'}THAL_ST" ] && echo "THAL=1"
            for cd in /sys/class/thermal/cooling_device*; do
              [ -r "${'$'}cd/type" ] || continue
              ct=''; IFS= read -r ct < "${'$'}cd/type" 2>/dev/null
              case "${'$'}ct" in
                thermal-cpufreq-*|thermal-gpufreq-*) echo "TCOOL=1"; break ;;
              esac
            done
            for tz in /sys/class/thermal/thermal_zone*; do
              [ -r "${'$'}tz/type" ] && [ -r "${'$'}tz/trip_point_2_temp" ] || continue
              tzt=''; IFS= read -r tzt < "${'$'}tz/type" 2>/dev/null
              if [ "${'$'}tzt" = "BIG" ]; then
                echo "TBIGTRIP=${'$'}tz/trip_point_2_temp"
                break
              fi
            done
            """.trimIndent()
        ).stdout

        var ufs: String? = null
        var bcl: String? = null
        var blDir: String? = null
        var panelDir: String? = null
        var hasThermalHal = false
        var hasCoolingDevs = false
        var bigPassiveTrip: String? = null
        val dispFlags = mutableSetOf<String>()
        val tzs = mutableListOf<ThermalZoneSpec>()
        val caches = mutableListOf<String>()
        val devfreqs = mutableListOf<DevfreqBusSpec>()
        val wakelocks = mutableListOf<Pair<String, String>>()
        val odpmPaths = mutableListOf<String>()
        for (line in out.lineSequence()) {
            when {
                line.startsWith("UFS=") -> ufs = line.removePrefix("UFS=").trim().takeIf { it.isNotEmpty() }
                line.startsWith("BCL=") -> bcl = line.removePrefix("BCL=").trim().takeIf { it.isNotEmpty() }
                line.startsWith("BL=") -> blDir = line.removePrefix("BL=").trim().takeIf { it.isNotEmpty() }
                line.startsWith("PANEL=") -> panelDir = line.removePrefix("PANEL=").trim().takeIf { it.isNotEmpty() }
                line.startsWith("DISP=") -> dispFlags += line.removePrefix("DISP=").trim()
                line == "THAL=1" -> hasThermalHal = true
                line == "TCOOL=1" -> hasCoolingDevs = true
                line.startsWith("TBIGTRIP=") -> bigPassiveTrip = line.removePrefix("TBIGTRIP=").trim().takeIf { it.isNotEmpty() }
                line.startsWith("TZ=") -> {
                    val rest = line.removePrefix("TZ=")
                    val sep = rest.indexOf('|')
                    if (sep > 0) {
                        tzs += ThermalZoneSpec(rest.substring(0, sep), rest.substring(sep + 1))
                    }
                }
                line.startsWith("CACHE=") -> {
                    val c = line.removePrefix("CACHE=").trim()
                    if (c.isNotEmpty()) caches += c
                }
                line.startsWith("DF=") -> {
                    val parts = line.removePrefix("DF=").split('|')
                    if (parts.size >= 4) {
                        val name = parts[0]
                        val path = parts[1]
                        val freqs = parts[2].trim().split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }.sorted().distinct()
                        val govs = parts[3].trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                        val minNode = parts.getOrNull(4)?.takeIf { it.isNotBlank() } ?: "min_freq"
                        val maxWritable = parts.getOrNull(5) != "0"
                        if (freqs.size >= 2) {
                            devfreqs += DevfreqBusSpec(name, prettifyDevfreqName(name), path, freqs, govs, minNode, maxWritable)
                        }
                    }
                }
                line.startsWith("WL=") -> {
                    val path = line.removePrefix("WL=").trim()
                    val base = path.substringAfterLast('/')
                        .removePrefix("enable_")
                        .removeSuffix("_ws")
                        .replace('_', ' ')
                        .replaceFirstChar { it.uppercase() }
                    if (base.isNotEmpty()) wakelocks += base to path
                }
                line.startsWith("ODPM=") -> {
                    val path = line.removePrefix("ODPM=").trim()
                    if (path.isNotEmpty()) odpmPaths += path
                }
            }
        }
        val displayCtrl = DisplayControlSpec(
            backlightDir = blDir,
            panelDir = panelDir,
            hasHbmMode = "hbm" in dispFlags,
            hasDimmingOn = "dimming" in dispFlags,
            hasAclMode = "acl" in dispFlags,
            hasCabcMode = "cabc" in dispFlags,
            hasMinVrefresh = "min_vrefresh" in dispFlags,
            hasRefreshRate = "refresh_rate" in dispFlags,
            kcalDir = if ("/sys/devices/platform/kcal_ctrl.0/kcal" in existProbe) "/sys/devices/platform/kcal_ctrl.0" else null,
            mdnieDir = if ("/sys/class/mdnie/mdnie/mode" in existProbe) "/sys/class/mdnie/mdnie" else null,
        )
        val sortedDevfreqs = devfreqs.sortedBy { bus ->
            val lo = bus.name.lowercase()
            when {
                "mif" in lo -> 0
                "dsu" in lo -> 1
                "bci" in lo -> 2
                "intcam" in lo -> 7
                "int" in lo -> 3
                "disp" in lo -> 4
                "tpu" in lo -> 5
                "cam" in lo -> 8
                else -> 6
            }
        }
        val thermalCtrl = ThermalControlSpec(
            hasThermalHal = hasThermalHal,
            hasCoolingDevices = hasCoolingDevs,
            bigPassiveTripPath = bigPassiveTrip,
        )
        return PlatformDiscovery(ufs, bcl, tzs, caches.distinct(), displayCtrl, sortedDevfreqs, wakelocks, odpmPaths.distinct(), thermalCtrl)
    }

    private fun prettifyDevfreqName(raw: String): String {
        val lo = raw.lowercase()
        return when {
            "mif" in lo -> "Memory Bus (MIF)"
            "intcam" in lo -> "Camera Bus (INTCAM)"
            "int" in lo -> "Interconnect (INT)"
            "disp" in lo -> "Display Bus (DISP)"
            "dsu" in lo -> "DSU / L3 Cache"
            "tpu" in lo -> "Edge TPU"
            "bci" in lo -> "Bus Cache (BCI)"
            "llcc" in lo -> "Last-Level Cache (LLCC)"
            "ddr" in lo -> "DDR Memory"
            "cam" in lo -> "Camera Bus"
            "ufshc" in lo -> "UFS Controller"
            else -> raw.substringAfterLast('.').ifBlank { raw }
        }
    }

    private fun readLocalCpuCaches(): List<String> {
        val out = mutableListOf<String>()
        val dir = java.io.File("/sys/devices/system/cpu/cpu0/cache")
        val indices = runCatching { dir.listFiles()?.filter { it.name.startsWith("index") }?.sortedBy { it.name } }.getOrNull().orEmpty()
        for (idx in indices) {
            runCatching {
                val lv = java.io.File(idx, "level").takeIf { it.canRead() }?.readText()?.trim() ?: return@runCatching
                val tp = java.io.File(idx, "type").takeIf { it.canRead() }?.readText()?.trim().orEmpty()
                val sz = java.io.File(idx, "size").takeIf { it.canRead() }?.readText()?.trim() ?: return@runCatching
                out += "L$lv $tp: $sz"
            }
        }
        return out.distinct()
    }

    private suspend fun detectClusters(soc: SocFamily): List<CpuClusterSpec> {
        val entries = RootShell.listDir("/sys/devices/system/cpu/cpufreq")
            .filter { it.startsWith("policy") }
            .sortedBy { it.removePrefix("policy").toIntOrNull() ?: 99 }
        if (entries.isEmpty()) return emptyList()

        // Batch ALL cluster metadata in ONE shell round-trip.
        val allPaths = entries.flatMap { entry ->
            val base = "/sys/devices/system/cpu/cpufreq/$entry"
            listOf(
                "$base/affected_cpus",
                "$base/scaling_available_frequencies",
                "$base/scaling_available_governors",
            )
        }
        val values = RootShell.readFiles(allPaths)

        return entries.mapIndexed { index, entry ->
            val id = entry.removePrefix("policy").toIntOrNull() ?: index
            val base = "/sys/devices/system/cpu/cpufreq/$entry"
            val freqs = values["$base/scaling_available_frequencies"]
                ?.split(Regex("\\s+"))
                ?.mapNotNull { it.toLongOrNull() }
                ?.sorted()
                ?: emptyList()
            val govs = values["$base/scaling_available_governors"]
                ?.split(Regex("\\s+"))
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            val affected = values["$base/affected_cpus"] ?: id.toString()

            val label = when (soc) {
                SocFamily.TENSOR_G4 -> when (index) {
                    0 -> "Little (A520)"
                    1 -> "Mid (A720)"
                    2 -> "Prime (X4)"
                    else -> "Cluster $index"
                }
                SocFamily.EXYNOS_9810 -> when (index) {
                    0 -> "Little (A55)"
                    1 -> "Big (M3)"
                    else -> "Cluster $index"
                }
                else -> when (entries.size) {
                    2 -> if (index == 0) "Little" else "Big"
                    3 -> listOf("Little", "Mid", "Prime").getOrElse(index) { "Cluster $index" }
                    4 -> listOf("Little", "Mid", "Performance", "Prime").getOrElse(index) { "Cluster $index" }
                    else -> "Policy $id"
                }
            }
            CpuClusterSpec(
                policyId = id,
                label = label,
                basePath = base,
                affectedCpus = affected,
                availableFreqsKhz = freqs,
                availableGovernors = govs,
            )
        }
    }

    private suspend fun detectGpu(): GpuSpec {
        if (!RootShell.isRootAvailable) {
            return GpuSpec(GpuBackend.NONE, "", emptyList(), emptyList(), hasHeadroom = false, hasPowerPolicy = false)
        }

        // 1. Qualcomm Adreno KGSL (/sys/class/kgsl/kgsl-3d0)
        val kgsl = "/sys/class/kgsl/kgsl-3d0"
        val kgslProbe = RootShell.existsAll(
            listOf(
                "$kgsl/devfreq/available_frequencies",
                "$kgsl/devfreq/min_freq",
                "$kgsl/devfreq/max_freq",
                "$kgsl/devfreq/governor",
                "$kgsl/devfreq/available_governors",
                "$kgsl/gpu_model",
                "$kgsl/gpu_busy_percentage",
                "$kgsl/throttling",
                "$kgsl/adrenoboost",
                "$kgsl/force_clk_on",
                "$kgsl/force_bus_on",
                "$kgsl/default_pwrlevel",
                "$kgsl/num_pwrlevels",
            )
        )
        if ("$kgsl/devfreq/available_frequencies" in kgslProbe &&
            "$kgsl/devfreq/min_freq" in kgslProbe &&
            "$kgsl/devfreq/max_freq" in kgslProbe
        ) {
            val files = RootShell.readFiles(
                listOf(
                    "$kgsl/devfreq/available_frequencies",
                    "$kgsl/devfreq/available_governors",
                    "$kgsl/gpu_model",
                    "$kgsl/num_pwrlevels",
                )
            )
            val rawFreqs = files["$kgsl/devfreq/available_frequencies"]
                ?.split(Regex("\\s+"))
                ?.mapNotNull { it.toLongOrNull() }
                ?.filter { it > 0L }
                ?.distinct()
                ?.sorted()
                ?: emptyList()
            val isHz = (rawFreqs.lastOrNull() ?: 0L) > 10_000_000L
            val freqsKhz = if (isHz) rawFreqs.map { it / 1000L } else rawFreqs
            val govs = files["$kgsl/devfreq/available_governors"]
                ?.split(Regex("\\s+"))
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            val rawModel = files["$kgsl/gpu_model"]?.trim().orEmpty()
            val prettyModel = formatAdrenoModel(rawModel)
            if (freqsKhz.isNotEmpty()) {
                return GpuSpec(
                    backend = GpuBackend.ADRENO_KGSL,
                    basePath = kgsl,
                    availableFreqsKhz = freqsKhz,
                    availableGovernors = govs,
                    hasHeadroom = false,
                    hasPowerPolicy = false,
                    minClockNode = "devfreq/min_freq",
                    maxClockNode = "devfreq/max_freq",
                    displayName = prettyModel,
                    freqWriteMultiplier = if (isHz) 1000L else 1L,
                    hasAdrenoThrottling = "$kgsl/throttling" in kgslProbe,
                    hasAdrenoBoost = "$kgsl/adrenoboost" in kgslProbe,
                    hasAdrenoForceClk = "$kgsl/force_clk_on" in kgslProbe,
                    hasAdrenoForceBus = "$kgsl/force_bus_on" in kgslProbe,
                    hasAdrenoBusyPct = "$kgsl/gpu_busy_percentage" in kgslProbe,
                    hasAdrenoPwrlevel = "$kgsl/default_pwrlevel" in kgslProbe,
                    adrenoNumPwrlevels = files["$kgsl/num_pwrlevels"]?.trim()?.toIntOrNull() ?: freqsKhz.size,
                )
            }
        }

        // 2. Pixel / Exynos Mali platform sysfs
        val candidates = RootShell.exec(
            "ls -d /sys/devices/platform/*.mali /sys/devices/platform/17500000.mali /sys/devices/platform/13900000.mali 2>/dev/null | head -n 4"
        ).stdout.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()

        if (candidates.isNotEmpty()) {
            val probePaths = candidates.flatMap { d ->
                listOf(
                    "$d/scaling_max_freq",
                    "$d/available_frequencies",
                    "$d/capacity_headroom",
                    "$d/capacity_history_depth",
                    "$d/gpu_top",
                    "$d/power_policy",
                    "$d/dvfs_period",
                    "$d/mcu_shader_pwroff_timeout",
                    "$d/idle_hysteresis_time",
                    "$d/max_clock",
                    "$d/dvfs_min_lock",
                    "$d/dvfs_max_lock",
                    "$d/dvfs_governor",
                    "$d/highspeed_clock",
                    "$d/highspeed_load",
                    "$d/dvfs_table",
                )
            }
            val present = RootShell.existsAll(probePaths)

            for (dir in candidates) {
                if ("$dir/scaling_max_freq" in present && "$dir/available_frequencies" in present) {
                    val files = RootShell.readFiles(
                        listOf("$dir/available_frequencies", "$dir/available_governors")
                    )
                    val freqs = files["$dir/available_frequencies"]
                        ?.split(Regex("\\s+"))
                        ?.mapNotNull { it.toLongOrNull() }
                        ?.sorted()
                        ?: emptyList()
                    val govs = files["$dir/available_governors"]
                        ?.split(Regex("\\s+"))
                        ?.filter { it.isNotBlank() }
                        ?: emptyList()
                    return GpuSpec(
                        backend = GpuBackend.PIXEL_MALI,
                        basePath = dir,
                        availableFreqsKhz = freqs,
                        availableGovernors = govs,
                        hasHeadroom = "$dir/capacity_headroom" in present,
                        hasPowerPolicy = "$dir/power_policy" in present,
                        hasHistoryDepth = "$dir/capacity_history_depth" in present,
                        hasGpuTop = "$dir/gpu_top" in present,
                        hasDvfsPeriod = "$dir/dvfs_period" in present,
                        hasShaderPwroffTimeout = "$dir/mcu_shader_pwroff_timeout" in present,
                        hasIdleHysteresis = "$dir/idle_hysteresis_time" in present,
                        minClockNode = "scaling_min_freq",
                        maxClockNode = "scaling_max_freq",
                        displayName = "Pixel Mali GPU",
                    )
                }
                if (("$dir/dvfs_max_lock" in present || "$dir/max_clock" in present) && "$dir/dvfs_table" in present) {
                    val files = RootShell.readFiles(
                        listOf("$dir/dvfs_table", "$dir/dvfs_governor"),
                        multilinePaths = setOf("$dir/dvfs_governor"),
                    )
                    val freqs = files["$dir/dvfs_table"]
                        ?.split(Regex("\\s+"))
                        ?.mapNotNull { it.toLongOrNull() }
                        ?.distinct()
                        ?.sorted()
                        ?: emptyList()
                    val rawGov = files["$dir/dvfs_governor"]
                    val usesIndex = rawGov?.contains("[Current Governor]") == true
                    val parsedGovs = rawGov
                        ?.lineSequence()
                        ?.map { it.trim() }
                        ?.filter { it.isNotEmpty() && !it.startsWith("[") }
                        ?.toList()
                        .orEmpty()
                    val govs = parsedGovs.ifEmpty {
                        listOf("Default", "Interactive", "Joint", "Static", "Booster", "Dynamic")
                    }
                    return GpuSpec(
                        backend = GpuBackend.EXYNOS_MALI,
                        basePath = dir,
                        availableFreqsKhz = freqs,
                        availableGovernors = govs,
                        hasHeadroom = false,
                        hasPowerPolicy = "$dir/power_policy" in present,
                        minClockNode = if ("$dir/dvfs_min_lock" in present) "dvfs_min_lock" else "min_clock",
                        maxClockNode = if ("$dir/dvfs_max_lock" in present) "dvfs_max_lock" else "max_clock",
                        hasHighspeedClock = "$dir/highspeed_clock" in present,
                        hasHighspeedLoad = "$dir/highspeed_load" in present,
                        governorUsesIndex = usesIndex,
                        displayName = "Exynos Mali GPU",
                    )
                }
            }
        }

        // 3. Generic devfreq GPU fallback (MediaTek Mali / Panfrost / PowerVR / other SoCs)
        val devfreqGpu = RootShell.exec(
            "ls -d /sys/class/devfreq/*mali* /sys/class/devfreq/*gpu* /sys/class/devfreq/*panfrost* /sys/class/devfreq/*pvr* 2>/dev/null | head -n 4"
        ).stdout.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()
        if (devfreqGpu.isNotEmpty()) {
            val probe = RootShell.existsAll(
                devfreqGpu.flatMap { d ->
                    listOf("$d/available_frequencies", "$d/min_freq", "$d/max_freq", "$d/cur_freq", "$d/available_governors")
                }
            )
            for (dir in devfreqGpu) {
                if ("$dir/available_frequencies" in probe && "$dir/min_freq" in probe && "$dir/max_freq" in probe) {
                    val files = RootShell.readFiles(listOf("$dir/available_frequencies", "$dir/available_governors"))
                    val rawFreqs = files["$dir/available_frequencies"]
                        ?.split(Regex("\\s+"))
                        ?.mapNotNull { it.toLongOrNull() }
                        ?.filter { it > 0L }
                        ?.distinct()
                        ?.sorted()
                        ?: emptyList()
                    val isHz = (rawFreqs.lastOrNull() ?: 0L) > 10_000_000L
                    val freqsKhz = if (isHz) rawFreqs.map { it / 1000L } else rawFreqs
                    val govs = files["$dir/available_governors"]
                        ?.split(Regex("\\s+"))
                        ?.filter { it.isNotBlank() }
                        ?: emptyList()
                    if (freqsKhz.isNotEmpty()) {
                        return GpuSpec(
                            backend = GpuBackend.GENERIC_DEVFREQ,
                            basePath = dir,
                            availableFreqsKhz = freqsKhz,
                            availableGovernors = govs,
                            hasHeadroom = false,
                            hasPowerPolicy = false,
                            minClockNode = "min_freq",
                            maxClockNode = "max_freq",
                            displayName = "GPU (${dir.substringAfterLast('/')})",
                            freqWriteMultiplier = if (isHz) 1000L else 1L,
                        )
                    }
                }
            }
        }

        return GpuSpec(GpuBackend.NONE, "", emptyList(), emptyList(), hasHeadroom = false, hasPowerPolicy = false)
    }

    private fun formatAdrenoModel(raw: String): String {
        if (raw.isBlank()) return "Adreno GPU"
        val clean = raw.replace(Regex("v\\d+$", RegexOption.IGNORE_CASE), "")
        val m = Regex("Adreno\\s*(\\d+\\w*)", RegexOption.IGNORE_CASE).find(clean)
        return if (m != null) "Adreno ${m.groupValues[1]}" else raw
    }

    private suspend fun detectVoltage(existProbe: Set<String>, soc: SocFamily): VoltageSpec {
        // 1) Prefer stealth root-only prctl supercall (zero /sys/kernel/wonderful exposure).
        val supercallDomains = WonderfulCtl.listVoltageDomains().toSet()
        if (supercallDomains.isNotEmpty()) {
            val domains = pixelDomainMeta.filter { it.first in supercallDomains }.map { (id, label, group) ->
                VoltageDomainSpec(
                    id = id,
                    label = label,
                    group = group,
                    marginPath = "${WonderfulCtl.VOLT_PREFIX}$id",
                    fvTablePath = "${WonderfulCtl.FV_PREFIX}$id",
                )
            }
            val currentMargins = WonderfulCtl.getAllVoltageMargins()
            val probeDomain = domains.firstOrNull()?.id ?: "lit"
            val probeCur = currentMargins[probeDomain] ?: 0
            val writable = probeTensorVoltageWritable(probeDomain, probeCur)
            return VoltageSpec(
                backend = VoltageBackend.WONDERFUL_TENSOR,
                stepUv = 6250,
                minUv = -100000,
                maxUv = 50000,
                domains = domains,
                writable = writable,
            )
        }

        // 2) /sys/kernel/wonderful sysfs backend (Exynos 9810 & legacy Tensor Wonderful Kernels).
        val wonderfulDir = "/sys/kernel/wonderful/volt_margin"
        if (wonderfulDir in existProbe) {
            val present = RootShell.listDir(wonderfulDir).toSet()
            val fvDir = "/sys/kernel/wonderful/fv_tables"
            val hasFv = fvDir in existProbe
            val meta = if (soc == SocFamily.EXYNOS_9810) exynosWonderfulDomainMeta else pixelDomainMeta
            val knownIds = meta.mapTo(mutableSetOf()) { it.first }
            val knownDomains = meta.filter { it.first in present }.map { (id, label, group) ->
                VoltageDomainSpec(
                    id = id,
                    label = label,
                    group = group,
                    marginPath = "$wonderfulDir/$id",
                    fvTablePath = if (hasFv) "$fvDir/$id" else null,
                )
            }
            val extraDomains = present.filter { it !in knownIds }.sorted().map { id ->
                VoltageDomainSpec(
                    id = id,
                    label = id.uppercase(),
                    group = "Other",
                    marginPath = "$wonderfulDir/$id",
                    fvTablePath = if (hasFv) "$fvDir/$id" else null,
                )
            }
            val domains = knownDomains + extraDomains
            val writable = if (soc == SocFamily.EXYNOS_9810 || !WonderfulCtl.ping()) {
                RootShell.isRootAvailable
            } else {
                val currentMargins = WonderfulCtl.getAllVoltageMargins()
                val probeDomain = domains.firstOrNull()?.id ?: "lit"
                val probeCur = currentMargins[probeDomain] ?: 0
                probeTensorVoltageWritable(probeDomain, probeCur)
            }
            return VoltageSpec(
                backend = VoltageBackend.WONDERFUL_TENSOR,
                stepUv = 6250,
                minUv = -100000,
                maxUv = 50000,
                domains = domains,
                writable = writable,
            )
        }

        val exynosDir = "/sys/power/percent_margin"
        if (exynosDir in existProbe) {
            val present = RootShell.listDir(exynosDir).toSet()
            val domains = exynosDomainMeta.filter { it.third in present }.map { (id, label, file) ->
                VoltageDomainSpec(
                    id = id,
                    label = label,
                    group = "Exynos",
                    marginPath = "$exynosDir/$file",
                    fvTablePath = null,
                )
            }
            return VoltageSpec(
                backend = VoltageBackend.EXYNOS_PERCENT,
                stepUv = 6250,
                minUv = -100000,
                maxUv = 50000,
                domains = domains,
            )
        }

        return VoltageSpec(VoltageBackend.NONE, 6250, -100000, 50000, emptyList())
    }

    /**
     * Verifies whether Tensor ACPM firmware actually applies voltage margins to APM SRAM.
     * Production Tensor G4 firmware rejects MARGIN_REQ (and can return 0 on a racy IPC reply
     * while leaving APM SRAM untouched), so we verify real SRAM voltage movement.
     */
    private suspend fun probeTensorVoltageWritable(domain: String, currentUv: Int): Boolean {
        fun parseFirstRow(raw: String?): Pair<Long, Long>? {
            val line = raw?.lineSequence()?.map { it.trim() }?.filter { it.isNotEmpty() }?.drop(1)?.firstOrNull()
                ?: return null
            val cols = line.split(Regex("\\s+"))
            if (cols.size < 3) return null
            val bootUv = cols[1].toLongOrNull() ?: return null
            val sramUv = cols[2].toLongOrNull() ?: return null
            return bootUv to sramUv
        }

        val before = parseFirstRow(WonderfulCtl.readFvTable(domain))
        if (currentUv != 0 && before != null) {
            return before.first != before.second
        }
        val (ok, _) = WonderfulCtl.setVoltageMargin(domain, -6250)
        if (!ok) return false
        val after = parseFirstRow(WonderfulCtl.readFvTable(domain))
        for (attempt in 0 until 3) {
            if (WonderfulCtl.setVoltageMargin(domain, 0).first) break
        }
        return before != null && after != null && before.second != after.second
    }

    private suspend fun detectCharger(googleDir: String, samsungDir: String, existProbe: Set<String>): ChargerSpec {
        val stockCandidates = listOf(
            "/sys/class/power_supply/battery/constant_charge_current_max",
            "/sys/class/power_supply/main-charger/constant_charge_current_max",
            "/sys/class/power_supply/battery/input_suspend",
            "/sys/class/power_supply/main-charger/input_suspend",
            "/sys/class/power_supply/battery/batt_slate_mode",
            "/sys/class/power_supply/battery/charging_enabled",
        ).filter { it in existProbe }

        val writable = if (stockCandidates.isNotEmpty() && RootShell.isRootAvailable) {
            val sb = StringBuilder()
            for (p in stockCandidates) {
                val q = RootShell.shellQuote(p)
                sb.append("m=\$(stat -L -c %A $q 2>/dev/null || true); case \"\$m\" in *w*) echo $q;; esac\n")
            }
            RootShell.exec(sb.toString()).stdout
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        } else {
            emptySet()
        }

        val fallbackLimit = listOf(
            "/sys/class/power_supply/battery/constant_charge_current_max",
            "/sys/class/power_supply/main-charger/constant_charge_current_max",
        ).firstOrNull { it in writable }

        val (genSuspendPath, genSuspendInvert, genSuspendLabel) = when {
            "/sys/class/power_supply/battery/input_suspend" in writable ->
                Triple("/sys/class/power_supply/battery/input_suspend", false, "Pause charging (input suspend)")
            "/sys/class/power_supply/main-charger/input_suspend" in writable ->
                Triple("/sys/class/power_supply/main-charger/input_suspend", false, "Pause charging (input suspend)")
            "/sys/class/power_supply/battery/batt_slate_mode" in writable ->
                Triple("/sys/class/power_supply/battery/batt_slate_mode", false, "Bypass charging (slate mode)")
            "/sys/class/power_supply/battery/charging_enabled" in writable ->
                Triple("/sys/class/power_supply/battery/charging_enabled", true, "Pause charging")
            else -> Triple(null, false, null)
        }

        val dir = when {
            googleDir in existProbe -> googleDir
            "$samsungDir/bypass_charging" in existProbe ||
                "$samsungDir/charge_current_limit_ma" in existProbe ||
                "$samsungDir/charge_voltage_limit_mv" in existProbe ||
                "$samsungDir/charge_stop_level" in existProbe ||
                "$samsungDir/charge_start_level" in existProbe -> samsungDir
            else -> null
        }

        if (dir == null) {
            return ChargerSpec(
                chargerDir = null,
                hasBypassCharging = false,
                hasChargeCurrentLimit = false,
                hasChargeVoltageLimit = false,
                hasChargeStopLevel = false,
                hasChargeStartLevel = false,
                fallbackCurrentLimitPath = fallbackLimit,
                genericSuspendPath = genSuspendPath,
                genericSuspendInvert = genSuspendInvert,
                genericSuspendLabel = genSuspendLabel,
            )
        }
        return ChargerSpec(
            chargerDir = dir,
            hasBypassCharging = "$dir/bypass_charging" in existProbe,
            hasChargeCurrentLimit = "$dir/charge_current_limit_ma" in existProbe,
            hasChargeVoltageLimit = "$dir/charge_voltage_limit_mv" in existProbe,
            hasChargeStopLevel = "$dir/charge_stop_level" in existProbe,
            hasChargeStartLevel = "$dir/charge_start_level" in existProbe,
            fallbackCurrentLimitPath = fallbackLimit,
            genericSuspendPath = if ("$dir/bypass_charging" in existProbe) null else genSuspendPath,
            genericSuspendInvert = genSuspendInvert,
            genericSuspendLabel = genSuspendLabel,
        )
    }

    private suspend fun detectLeds(): List<LedSpec> {
        val entries = RootShell.listDir("/sys/class/leds")
            .filter { name ->
                val low = name.lowercase()
                !low.contains("lcd") && !low.contains("backlight") && !low.contains("panel")
            }
            .sorted()
            .take(10)
        if (entries.isEmpty()) return emptyList()

        val maxPaths = entries.map { "/sys/class/leds/$it/max_brightness" }
        val triggerPaths = entries.map { "/sys/class/leds/$it/trigger" }
        val maxMap = RootShell.readFiles(maxPaths)
        val existingTriggers = RootShell.existsAll(triggerPaths)

        val out = mutableListOf<LedSpec>()
        for (name in entries) {
            val base = "/sys/class/leds/$name"
            val maxB = maxMap["$base/max_brightness"]?.toIntOrNull()?.takeIf { it > 0 } ?: continue
            val label = name.replace(":", " ").replace("_", " ")
                .replaceFirstChar { it.uppercase() }
            out += LedSpec(
                name = name,
                label = label,
                basePath = base,
                maxBrightness = maxB,
                hasTrigger = "$base/trigger" in existingTriggers,
            )
        }
        return out
    }

    private suspend fun detectFeatures(
        kernelRelease: String,
        utsVersion: String?,
        utsMachine: String?,
        soc: SocFamily,
        hasWonderfulSysfs: Boolean,
        existProbe: Set<String>,
        cpuFeatures: List<String>,
    ): FeatureFlags {
        val files = RootShell.readFiles(
            listOf("/proc/version", "/proc/cmdline", "/proc/sys/net/ipv4/tcp_available_congestion_control"),
            multilinePaths = setOf("/proc/version"),
        )
        val procVersion = files["/proc/version"]
            ?: "Linux version $kernelRelease (${utsVersion.orEmpty()})"
        val cmdline = files["/proc/cmdline"]
        val tcpAvail = files["/proc/sys/net/ipv4/tcp_available_congestion_control"].orEmpty()

        val kv = if (RootShell.isRootAvailable) {
            val probe = RootShell.exec(
                """
                SU_V=$(su -v 2>/dev/null || true)
                KSUD_V=$([ -x /data/adb/ksud ] && /data/adb/ksud -V 2>/dev/null || true)
                MAGISK_V=$(command -v magisk >/dev/null 2>&1 && magisk -v 2>/dev/null || true)
                APD_V=$([ -x /data/adb/apd ] && /data/adb/apd -V 2>/dev/null || true)
                SUSFS=$([ -x /data/adb/ksu/bin/ksu_susfs ] && /data/adb/ksu/bin/ksu_susfs show version 2>/dev/null || true)
                NM_V=$([ -x /data/adb/modules/nomount/bin/nm ] && /data/adb/modules/nomount/bin/nm version 2>/dev/null || true)
                CFG=""
                if [ -r /proc/config.gz ]; then
                  CFG=$(gzip -dc /proc/config.gz 2>/dev/null | grep -E '^CONFIG_(KSU|KSU_SUSFS|NOMOUNT|INTEGRATE_MODULES|LTO_GCC|LTO_CLANG|LTO_CLANG_FULL|LTO_CLANG_THIN|THINLTO|RELR|PSTORE_RAM|HUGETLBFS|KSM|EXYNOS_KVM_EL2|SCHED_CASS|BPF_JIT|KVM|VHOST_NET|VHOST_VSOCK|TRANSPARENT_HUGEPAGE)=' || true)
                fi
                has_cfg() { case "${'$'}CFG" in *"${'$'}1=y"*) return 0 ;; *) return 1 ;; esac; }
                CFG_KSU=0; has_cfg CONFIG_KSU && CFG_KSU=1
                CFG_SUSFS=0; has_cfg CONFIG_KSU_SUSFS && CFG_SUSFS=1
                CFG_NM=0; has_cfg CONFIG_NOMOUNT && CFG_NM=1
                CFG_INTMOD=0; has_cfg CONFIG_INTEGRATE_MODULES && CFG_INTMOD=1
                CFG_LTO=0; has_cfg CONFIG_LTO_GCC && CFG_LTO=1
                CFG_LTO_CLANG=0; has_cfg CONFIG_LTO_CLANG && CFG_LTO_CLANG=1
                CFG_LTO_FULL=0; has_cfg CONFIG_LTO_CLANG_FULL && CFG_LTO_FULL=1
                CFG_LTO_THIN=0; (has_cfg CONFIG_THINLTO || has_cfg CONFIG_LTO_CLANG_THIN) && CFG_LTO_THIN=1
                CFG_RELR=0; has_cfg CONFIG_RELR && CFG_RELR=1
                CFG_RAMOOPS=0; has_cfg CONFIG_PSTORE_RAM && CFG_RAMOOPS=1
                CFG_HUGETLB=0; has_cfg CONFIG_HUGETLBFS && CFG_HUGETLB=1
                CFG_KSM=0; has_cfg CONFIG_KSM && CFG_KSM=1
                CFG_EXYNOS_KVM=0; has_cfg CONFIG_EXYNOS_KVM_EL2 && CFG_EXYNOS_KVM=1
                CFG_CASS=0; has_cfg CONFIG_SCHED_CASS && CFG_CASS=1
                CFG_BPF_JIT=0; has_cfg CONFIG_BPF_JIT && CFG_BPF_JIT=1
                CFG_VHOST_NET=0; has_cfg CONFIG_VHOST_NET && CFG_VHOST_NET=1
                CFG_VHOST_VSOCK=0; has_cfg CONFIG_VHOST_VSOCK && CFG_VHOST_VSOCK=1
                CFG_THP=0; has_cfg CONFIG_TRANSPARENT_HUGEPAGE && CFG_THP=1
                DS=0; [ -e /proc/self/ns/pid ] && [ -e /proc/sys/kernel/msgmni ] && [ -e /proc/self/ns/ipc ] && DS=1
                HAS_KSUD=0; [ -e /data/adb/ksud ] && HAS_KSUD=1
                HAS_MAGISK=0; [ -d /data/adb/magisk ] && HAS_MAGISK=1
                HAS_APATCH=0; [ -e /data/adb/apd ] && HAS_APATCH=1
                DMESG_KVM=$(dmesg 2>/dev/null | grep -E 'overriding kvm-arm\.mode=protected|Protected nVHE mode initialized|Hyp mode initialized successfully|VHE mode initialized successfully' | tail -n 5 || true)
                PKVM_OV=0; case "${'$'}DMESG_KVM" in *"overriding kvm-arm.mode=protected -> nvhe"*) PKVM_OV=1 ;; esac
                KVM_INIT=""
                case "${'$'}DMESG_KVM" in
                  *"Protected nVHE mode initialized"*) KVM_INIT="protected" ;;
                  *"Hyp mode initialized successfully"*) KVM_INIT="nvhe" ;;
                  *"VHE mode initialized successfully"*) KVM_INIT="vhe" ;;
                esac
                echo "PKVM_OV=${'$'}PKVM_OV"
                echo "KVM_INIT=${'$'}KVM_INIT"
                echo "SU_V=${'$'}SU_V"
                echo "KSUD_V=${'$'}KSUD_V"
                echo "MAGISK_V=${'$'}MAGISK_V"
                echo "APD_V=${'$'}APD_V"
                echo "SUSFS=${'$'}SUSFS"
                echo "NM_V=${'$'}NM_V"
                echo "CFG_KSU=${'$'}CFG_KSU"
                echo "CFG_SUSFS=${'$'}CFG_SUSFS"
                echo "CFG_NM=${'$'}CFG_NM"
                echo "CFG_INTMOD=${'$'}CFG_INTMOD"
                echo "CFG_LTO=${'$'}CFG_LTO"
                echo "CFG_LTO_CLANG=${'$'}CFG_LTO_CLANG"
                echo "CFG_LTO_FULL=${'$'}CFG_LTO_FULL"
                echo "CFG_LTO_THIN=${'$'}CFG_LTO_THIN"
                echo "CFG_RELR=${'$'}CFG_RELR"
                echo "CFG_RAMOOPS=${'$'}CFG_RAMOOPS"
                echo "CFG_HUGETLB=${'$'}CFG_HUGETLB"
                echo "CFG_KSM=${'$'}CFG_KSM"
                echo "CFG_EXYNOS_KVM=${'$'}CFG_EXYNOS_KVM"
                echo "CFG_CASS=${'$'}CFG_CASS"
                echo "CFG_BPF_JIT=${'$'}CFG_BPF_JIT"
                echo "CFG_VHOST_NET=${'$'}CFG_VHOST_NET"
                echo "CFG_VHOST_VSOCK=${'$'}CFG_VHOST_VSOCK"
                echo "CFG_THP=${'$'}CFG_THP"
                echo "DS=${'$'}DS"
                echo "HAS_KSUD=${'$'}HAS_KSUD"
                echo "HAS_MAGISK=${'$'}HAS_MAGISK"
                echo "HAS_APATCH=${'$'}HAS_APATCH"
                """.trimIndent()
            ).stdout
            parseKv(probe)
        } else {
            emptyMap()
        }

        val suV = kv["SU_V"].orEmpty()
        val ksudV = kv["KSUD_V"]?.takeIf { it.isNotBlank() }
        val magiskV = kv["MAGISK_V"]?.takeIf { it.isNotBlank() }
        val apdV = kv["APD_V"]?.takeIf { it.isNotBlank() }
        val susVer = kv["SUSFS"]?.takeIf { it.isNotBlank() }
        val nmVer = kv["NM_V"]?.takeIf { it.isNotBlank() }

        val hasKsu = kv["CFG_KSU"] == "1" || ksudV != null || kv["HAS_KSUD"] == "1" ||
            suV.contains("KernelSU", ignoreCase = true)

        val (rootMethod, rootVersion) = when {
            !RootShell.isRootAvailable -> RootMethod.NONE to null
            suV.contains("KernelSU-Next", ignoreCase = true) ||
                (ksudV != null && (ksudV.contains("next", ignoreCase = true) || ksudV.startsWith("3.") || ksudV.contains("33"))) ->
                RootMethod.KERNELSU_NEXT to (ksudV ?: suV.ifBlank { null })
            hasKsu ->
                (if (kernelRelease.contains("Wonderful", ignoreCase = true)) RootMethod.KERNELSU_NEXT else RootMethod.KERNELSU) to
                    (ksudV ?: suV.ifBlank { null })
            magiskV != null || kv["HAS_MAGISK"] == "1" || suV.contains("MAGISK", ignoreCase = true) ->
                RootMethod.MAGISK to (magiskV ?: suV.ifBlank { null })
            apdV != null || kv["HAS_APATCH"] == "1" || suV.contains("APatch", ignoreCase = true) ->
                RootMethod.APATCH to (apdV ?: suV.ifBlank { null })
            else -> RootMethod.SU_OTHER to suV.ifBlank { null }
        }

        val wonderfulBuild = WonderfulBuildInfo.read()
        val isWonderful = hasWonderfulSysfs || wonderfulBuild != null ||
            kernelRelease.contains("Wonderful", ignoreCase = true)
        val (cleanRootVersion, rootUapi) = parseRootVersion(rootVersion)
        val builder = Regex("""^Linux version \S+ \(([^)\s]+@[^)\s]+)\)""").find(procVersion)
            ?.groupValues?.get(1)
        val compiler = parseCompiler(procVersion)
        val buildDate = utsVersion?.replace(Regex("^#\\d+\\s+(SMP\\s+)?(PREEMPT(?:_RT)?\\s+)?"), "")?.trim()
            ?.takeIf { it.isNotBlank() }
        val buildNum = Regex("""(#\d+)""").find(utsVersion ?: procVersion)?.groupValues?.get(1)
        val preempt = Regex("""\b(SMP\s+PREEMPT(?:_RT)?|PREEMPT(?:_RT)?|SMP)\b""").find(utsVersion ?: procVersion)
            ?.groupValues?.get(1)?.replace(Regex("\\s+"), " ")
        val releaseMatch = Regex("""wonderful-([0-9][A-Za-z0-9.]*)(?:-(.+))?$""", RegexOption.IGNORE_CASE)
            .find(kernelRelease)
        val inferredVersion = releaseMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
        val inferredVariant = releaseMatch?.groupValues?.getOrNull(2)?.takeIf { it.isNotBlank() }

        val hasKvmDev = "/dev/kvm" in existProbe
        val hasExynosKvmEl2 = kv["CFG_EXYNOS_KVM"] == "1" || (soc == SocFamily.EXYNOS_9810 && hasKvmDev)
        // Linux early_param("kvm-arm.mode", ...) applies occurrences in order, so the LAST one wins.
        // With CONFIG_CMDLINE_EXTEND=y, /proc/cmdline can contain both protected (builtin) and nvhe (appended).
        val lastKvmCmdlineMode = cmdline?.let {
            Regex("""(?:^|\s)kvm-arm\.mode=([^\s]+)""")
                .findAll(it)
                .lastOrNull()
                ?.groupValues?.get(1)
                ?.lowercase()
        }
        val dmesgKvmInit = kv["KVM_INIT"]?.takeIf { it.isNotBlank() }
        val isTensor = soc == SocFamily.TENSOR_G4 || soc == SocFamily.TENSOR_LEGACY
        // On Pixel Tensor Wonderful kernels with kvm-arm.mode=protected, dmesg wraps after a few hours
        // (1 MB ring buffer) so we inspect the actual WND_PKVM_OFF marker inside the active boot image.
        val pkvmBootMarker: Boolean? = if (
            RootShell.isRootAvailable && isTensor && hasKvmDev && isWonderful && lastKvmCmdlineMode == "protected"
        ) {
            val bundledMb = WonderfulCtl.magiskbootPath?.let { RootShell.shellQuote(it) } ?: "''"
            val bootProbe = RootShell.exec(
                """
                MB=""
                for c in $bundledMb /data/adb/ksu/bin/magiskboot /data/adb/ap/bin/magiskboot /data/adb/magisk/magiskboot; do
                  if [ -n "${'$'}c" ] && [ -x "${'$'}c" ]; then MB="${'$'}c"; break; fi
                done
                SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null || true)
                BOOT="/dev/block/by-name/boot${'$'}SLOT"
                if [ -n "${'$'}MB" ] && [ -e "${'$'}BOOT" ]; then
                  W="/data/local/tmp/wnd_pkvm_chk"
                  rm -rf "${'$'}W" && mkdir -p "${'$'}W"
                  if dd if="${'$'}BOOT" of="${'$'}W/boot.img" bs=1M 2>/dev/null && (cd "${'$'}W" && "${'$'}MB" unpack boot.img >/dev/null 2>&1) && [ -f "${'$'}W/kernel" ]; then
                    if "${'$'}MB" hexpatch "${'$'}W/kernel" 574e445f504b564d5f4f46463d3100 574e445f504b564d5f4f46463d3100 >/dev/null 2>&1; then
                      echo "PKVM_BOOT=1"
                    elif "${'$'}MB" hexpatch "${'$'}W/kernel" 574e445f504b564d5f4f46463d3000 574e445f504b564d5f4f46463d3000 >/dev/null 2>&1; then
                      echo "PKVM_BOOT=0"
                    fi
                  fi
                  rm -rf "${'$'}W"
                fi
                """.trimIndent(),
            ).stdout
            when (parseKv(bootProbe)["PKVM_BOOT"]) {
                "1" -> true
                "0" -> false
                else -> null
            }
        } else {
            null
        }
        val dmesgOverridden = kv["PKVM_OV"] == "1" ||
            (lastKvmCmdlineMode == "protected" && (dmesgKvmInit == "nvhe" || dmesgKvmInit == "vhe"))
        val pkvmOverridden = pkvmBootMarker ?: dmesgOverridden
        val pkvmDisabledByCmdline = when {
            lastKvmCmdlineMode == "nvhe" || lastKvmCmdlineMode == "none" -> true
            isTensor && hasKvmDev && lastKvmCmdlineMode == null && dmesgKvmInit != "protected" -> true
            else -> false
        }
        val kvmMode = when {
            pkvmBootMarker == true && dmesgKvmInit == "protected" -> "Protected KVM (nVHE pending reboot)"
            pkvmBootMarker == false && dmesgOverridden -> "nVHE Hypervisor (pKVM pending reboot)"
            pkvmOverridden -> "nVHE Hypervisor (pKVM overridden)"
            lastKvmCmdlineMode == "nvhe" -> "nVHE Hypervisor (cmdline)"
            lastKvmCmdlineMode == "none" -> "Disabled (cmdline)"
            dmesgKvmInit == "protected" || lastKvmCmdlineMode == "protected" -> "Protected KVM (pKVM)"
            dmesgKvmInit == "vhe" -> "VHE Hypervisor"
            dmesgKvmInit == "nvhe" -> "nVHE Hypervisor"
            hasExynosKvmEl2 -> "Exynos EL2 nVHE (/dev/kvm)"
            hasKvmDev -> "KVM Enabled (/dev/kvm)"
            else -> "Unavailable"
        }

        val ltoFromInfo = wonderfulBuild?.extra?.get("lto")?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
            when (raw.lowercase()) {
                "full" -> "Clang Full LTO"
                "thin", "default" -> "Clang ThinLTO"
                "gcc" -> "GCC LTO"
                "none" -> "Disabled"
                else -> raw
            }
        }
        val ltoMode = ltoFromInfo ?: when {
            kv["CFG_LTO_FULL"] == "1" || (kv["CFG_LTO_CLANG"] == "1" && kv["CFG_LTO_THIN"] != "1") -> "Clang Full LTO"
            kv["CFG_LTO_THIN"] == "1" -> "Clang ThinLTO"
            kv["CFG_LTO"] == "1" -> "GCC LTO"
            else -> null
        }
        val hasRelr = kv["CFG_RELR"] == "1" ||
            (wonderfulBuild?.extra?.get("tuning")?.contains("relr", ignoreCase = true) == true)
        val hasRamoops = kv["CFG_RAMOOPS"] == "1" || "/sys/fs/pstore" in existProbe ||
            (wonderfulBuild?.extra?.get("tuning")?.contains("carveout", ignoreCase = true) == true)
        val hasHugetlb = kv["CFG_HUGETLB"] == "1" || "/sys/kernel/mm/hugepages" in existProbe
        val hasKsm = kv["CFG_KSM"] == "1" || "/sys/kernel/mm/ksm/run" in existProbe

        val lowerFeats = cpuFeatures.map { it.lowercase() }.toSet()
        val virtInfo = VirtualizationInfo(
            hasKvmDevice = hasKvmDev,
            kvmMode = kvmMode,
            hasVhostNet = "/dev/vhost-net" in existProbe || kv["CFG_VHOST_NET"] == "1",
            hasVhostVsock = "/dev/vhost-vsock" in existProbe || kv["CFG_VHOST_VSOCK"] == "1",
            hasKvmHaltPoll = "/sys/module/kvm/parameters/halt_poll_ns" in existProbe,
            hasThp = "/sys/kernel/mm/transparent_hugepage/enabled" in existProbe || kv["CFG_THP"] == "1",
            hasBpfJit = kv["CFG_BPF_JIT"] == "1" || isWonderful,
            hasLseAtomics = "atomics" in lowerFeats || "lse" in lowerFeats,
            hasPtrAuth = "paca" in lowerFeats || "pacg" in lowerFeats,
            cmdlineKvmMode = lastKvmCmdlineMode,
            dmesgKvmInit = dmesgKvmInit,
            pkvmBootMarker = pkvmBootMarker,
            pkvmOverriddenByBoot = pkvmOverridden,
            pkvmDisabledByCmdline = pkvmDisabledByCmdline,
        )

        val buildDetails = KernelBuildDetails(
            release = kernelRelease,
            fullVersionString = procVersion,
            compiler = compiler,
            buildDate = buildDate,
            arch = utsMachine ?: Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64",
            isWonderfulKernel = isWonderful,
            hasIntegratedModules = kv["CFG_INTMOD"] == "1" || isWonderful,
            hasGccLto = kv["CFG_LTO"] == "1" || (compiler?.contains("gcc", ignoreCase = true) == true && isWonderful),
            hasCassScheduler = kv["CFG_CASS"] == "1" || (soc != SocFamily.EXYNOS_9810 && isWonderful),
            hasTcpPlb = "/proc/sys/net/ipv4/tcp_plb_enabled" in existProbe,
            cmdline = cmdline,
            builder = builder,
            wonderfulBuild = wonderfulBuild,
            buildNumber = buildNum,
            preemptModel = preempt,
            ltoMode = ltoMode,
            hasRelr = hasRelr,
            hasRamoops = hasRamoops,
            hasHugetlb = hasHugetlb,
            hasKsm = hasKsm,
            hasExynosKvmEl2 = hasExynosKvmEl2,
            inferredVersion = inferredVersion,
            inferredVariant = inferredVariant,
            configAvailable = "/proc/config.gz" in existProbe,
        )

        return FeatureFlags(
            kernelRelease = kernelRelease,
            rootMethod = rootMethod,
            rootVersion = cleanRootVersion,
            rootUapi = rootUapi,
            hasKernelSu = hasKsu,
            ksuVersion = parseRootVersion(ksudV).first ?: if (hasKsu && isWonderful) "v3.4.2" else null,
            hasSusfs = susVer != null || kv["CFG_SUSFS"] == "1",
            susfsVersion = susVer ?: if (kv["CFG_SUSFS"] == "1") "v2.4.0" else null,
            hasNoMount = nmVer != null || kv["CFG_NM"] == "1",
            noMountVersion = nmVer ?: if (kv["CFG_NM"] == "1") "v23" else null,
            droidspacesReady = kv["DS"] == "1",
            hasMglru = "/sys/kernel/mm/lru_gen/enabled" in existProbe,
            hasBbr = tcpAvail.split(Regex("\\s+")).contains("bbr"),
            hasZramWriteback = "/sys/block/zram0/writeback_limit" in existProbe,
            build = buildDetails,
            virtualization = virtInfo,
        )
    }

    private suspend fun detectDeviceInfo(
        context: Context,
        soc: SocFamily,
        cpuFeatures: List<String>,
        cpuCaches: List<String>,
    ): DeviceInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val ramTotalMb = memInfo.totalMem / (1024L * 1024L)

        val (storageTotalGb, storageUsedGb) = readStatFsGb(Environment.getDataDirectory().path)
        val (systemTotalGb, systemUsedGb) = readStatFsGb(Environment.getRootDirectory().path)

        val pageSizeKb = runCatching { (Os.sysconf(OsConstants._SC_PAGESIZE) / 1024L).toInt() }.getOrDefault(4)

        var displaySummary = "--"
        var displayModes: String? = null
        var hdrCaps: String? = null
        var wideColor = false
        runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            val dm = context.resources.displayMetrics
            @Suppress("DEPRECATION")
            val disp = wm?.defaultDisplay
            val refresh = disp?.refreshRate?.toInt() ?: 60
            val w = if (Build.VERSION.SDK_INT >= 30 && wm != null) wm.currentWindowMetrics.bounds.width() else dm.widthPixels
            val h = if (Build.VERSION.SDK_INT >= 30 && wm != null) wm.currentWindowMetrics.bounds.height() else dm.heightPixels
            displaySummary = "${w}×${h} @ ${refresh} Hz (${dm.densityDpi} dpi)"

            if (disp != null) {
                val rates = disp.supportedModes.map { it.refreshRate.toInt() }.distinct().sorted()
                if (rates.isNotEmpty()) {
                    displayModes = rates.joinToString(" / ") { "${it} Hz" }
                }
                @Suppress("DEPRECATION")
                val hdrTypes = disp.hdrCapabilities?.supportedHdrTypes?.toList().orEmpty()
                if (hdrTypes.isNotEmpty()) {
                    hdrCaps = hdrTypes.mapNotNull { t ->
                        when (t) {
                            Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                            Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                            Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                            Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                            else -> null
                        }
                    }.distinct().joinToString(", ").takeIf { it.isNotBlank() }
                }
                wideColor = disp.isWideColorGamut
            }
        }

        val vulkanVer = runCatching {
            val feat = context.packageManager.systemAvailableFeatures
                .firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION }
            feat?.version?.let { v ->
                val major = (v shr 22) and 0x3FF
                val minor = (v shr 12) and 0x3FF
                val patch = v and 0xFFF
                "Vulkan $major.$minor.$patch"
            }
        }.getOrNull()

        val sensors = runCatching {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            sm?.getSensorList(Sensor.TYPE_ALL)
                ?.map { s ->
                    SensorSummary(
                        name = s.name,
                        vendor = s.vendor,
                        typeLabel = sensorTypeLabel(s.type),
                    )
                }
                ?.distinctBy { "${it.typeLabel}:${it.name}" }
                ?.take(40)
                ?: emptyList()
        }.getOrDefault(emptyList())

        val socName = if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL.isNotBlank() && Build.SOC_MODEL != Build.UNKNOWN) {
            listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL)
                .filter { it.isNotBlank() && it != Build.UNKNOWN }
                .joinToString(" ")
        } else {
            soc.displayName
        }

        val props = if (RootShell.isRootAvailable) {
            val out = RootShell.exec(
                """
                echo "SELINUX=$(getenforce 2>/dev/null || true)"
                echo "VBSTATE=$(getprop ro.boot.verifiedbootstate 2>/dev/null || true)"
                echo "VERITY=$(getprop ro.boot.veritymode 2>/dev/null || true)"
                echo "SLOT=$(getprop ro.boot.slot_suffix 2>/dev/null || true)"
                echo "LOCKED=$(getprop ro.boot.flash.locked 2>/dev/null || true)"
                echo "HWREV=$(getprop ro.boot.hardware.revision 2>/dev/null || true)"
                echo "EGL=$(getprop ro.hardware.egl 2>/dev/null || true)"
                echo "TREBLE=$(getprop ro.treble.enabled 2>/dev/null || true)"
                echo "VNDK=$(getprop ro.vndk.version 2>/dev/null || true)"
                echo "CRYPTO=$(getprop ro.crypto.state 2>/dev/null || true)"
                """.trimIndent()
            ).stdout
            parseKv(out)
        } else {
            val selinuxOut = RootShell.execLocal("getenforce")
                .takeIf { it.ok }
                ?.stdout
                ?.trim()
                ?.takeIf { it in setOf("Enforcing", "Permissive", "Disabled") }

            mapOf(
                "SELINUX" to selinuxOut,
                "VBSTATE" to readLocalProp("ro.boot.verifiedbootstate"),
                "VERITY" to readLocalProp("ro.boot.veritymode"),
                "SLOT" to readLocalProp("ro.boot.slot_suffix"),
                "LOCKED" to readLocalProp("ro.boot.flash.locked"),
                "HWREV" to readLocalProp("ro.boot.hardware.revision"),
                "EGL" to readLocalProp("ro.hardware.egl"),
                "TREBLE" to readLocalProp("ro.treble.enabled"),
                "VNDK" to readLocalProp("ro.vndk.version"),
                "CRYPTO" to readLocalProp("ro.crypto.state"),
            ).filterValues { !it.isNullOrBlank() }.mapValues { it.value!! }
        }

        val lockLabel = when (props["LOCKED"]) {
            "0" -> "Unlocked"
            "1" -> "Locked"
            else -> null
        }

        val elapsedMs = SystemClock.elapsedRealtime()
        val awakeMs = SystemClock.uptimeMillis()

        return DeviceInfo(
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            model = Build.MODEL,
            codename = Build.DEVICE,
            board = Build.BOARD,
            product = Build.PRODUCT,
            hardware = Build.HARDWARE,
            hardwareRevision = props["HWREV"]?.takeIf { it.isNotBlank() },
            socName = socName,
            androidRelease = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            buildId = Build.ID,
            buildDisplay = Build.DISPLAY,
            buildType = Build.TYPE,
            buildTags = Build.TAGS,
            fingerprint = Build.FINGERPRINT,
            bootloader = Build.BOOTLOADER,
            baseband = Build.getRadioVersion()?.takeIf { it.isNotBlank() } ?: "Unknown",
            abiList = Build.SUPPORTED_ABIS.joinToString(", "),
            pageSizeKb = pageSizeKb,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            cpuFeatures = cpuFeatures,
            cpuCaches = cpuCaches,
            gpuDriver = props["EGL"]?.takeIf { it.isNotBlank() },
            vulkanVersion = vulkanVer,
            displaySummary = displaySummary,
            displayModes = displayModes,
            hdrCapabilities = hdrCaps,
            wideColorGamut = wideColor,
            ramTotalMb = ramTotalMb,
            storageTotalGb = storageTotalGb,
            storageUsedGb = storageUsedGb,
            systemTotalGb = systemTotalGb,
            systemUsedGb = systemUsedGb,
            uptimeMs = elapsedMs,
            deepSleepMs = (elapsedMs - awakeMs).coerceAtLeast(0L),
            selinuxMode = props["SELINUX"]?.takeIf { it.isNotBlank() },
            verifiedBootState = props["VBSTATE"]?.takeIf { it.isNotBlank() },
            verityMode = props["VERITY"]?.takeIf { it.isNotBlank() },
            activeSlot = props["SLOT"]?.takeIf { it.isNotBlank() },
            bootloaderLockState = lockLabel,
            trebleEnabled = props["TREBLE"]?.let { it.equals("true", ignoreCase = true) },
            vndkVersion = props["VNDK"]?.takeIf { it.isNotBlank() },
            encryptionState = props["CRYPTO"]?.takeIf { it.isNotBlank() },
            sensors = sensors,
        )
    }

    private fun readStatFsGb(path: String): Pair<Float, Float> = runCatching {
        val stat = StatFs(path)
        val total = stat.totalBytes.toFloat() / (1024f * 1024f * 1024f)
        val avail = stat.availableBytes.toFloat() / (1024f * 1024f * 1024f)
        total to (total - avail).coerceAtLeast(0f)
    }.getOrDefault(0f to 0f)

    private fun parseCpuFeatures(cpuinfo: String): List<String> {
        val line = cpuinfo.lineSequence().firstOrNull {
            it.startsWith("Features", ignoreCase = true) || it.startsWith("flags", ignoreCase = true)
        } ?: return emptyList()
        return line.substringAfter(':', "").trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun sensorTypeLabel(type: Int): String = when (type) {
        Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
        Sensor.TYPE_GYROSCOPE -> "Gyroscope"
        Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
        Sensor.TYPE_PRESSURE -> "Barometer"
        Sensor.TYPE_PROXIMITY -> "Proximity"
        Sensor.TYPE_LIGHT -> "Ambient Light"
        Sensor.TYPE_GRAVITY -> "Gravity"
        Sensor.TYPE_LINEAR_ACCELERATION -> "Linear Accel"
        Sensor.TYPE_ROTATION_VECTOR -> "Rotation"
        Sensor.TYPE_GAME_ROTATION_VECTOR -> "Game Rotation"
        Sensor.TYPE_STEP_COUNTER -> "Step Counter"
        Sensor.TYPE_STEP_DETECTOR -> "Step Detector"
        Sensor.TYPE_SIGNIFICANT_MOTION -> "Significant Motion"
        Sensor.TYPE_AMBIENT_TEMPERATURE -> "Ambient Temp"
        Sensor.TYPE_HINGE_ANGLE -> "Hinge Angle"
        else -> "Sensor"
    }

    private suspend fun detectBatteryHealth(context: Context): BatteryHealthInfo {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val healthInt = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Unknown"
        }
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() } ?: "Li-ion"
        val pluggedInt = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val pluggedType = when (pluggedInt) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC / USB-PD"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "Unplugged"
        }

        var cycleCount: Int? = if (Build.VERSION.SDK_INT >= 34 && intent != null) {
            val c = intent.getIntExtra("android.os.extra.CYCLE_COUNT", -1)
            if (c >= 0) c else null
        } else {
            null
        }

        val paths = listOf(
            "/sys/class/power_supply/battery/cycle_count",
            "/sys/class/power_supply/battery/battery_cycle",
            "/sys/class/power_supply/battery/fg_cycle",
            "/sys/class/power_supply/battery/fg_asoc",
            "/sys/class/power_supply/battery/fg_fullcapnom",
            "/sys/class/power_supply/battery/charge_full_design",
            "/sys/class/power_supply/battery/charge_full",
            "/sys/class/power_supply/battery/health",
            "/sys/class/power_supply/battery/manufacturing_date",
            "/sys/class/power_supply/battery/first_usage_date",
            "/sys/class/power_supply/battery/resistance",
            "/sys/class/power_supply/maxfg/cycle_count",
            "/sys/class/power_supply/maxfg/charge_full_design",
            "/sys/class/power_supply/maxfg/charge_full",
            "/sys/class/power_supply/maxfg/mfg_date",
            "/sys/class/power_supply/maxfg/first_usage_date",
        )
        val map = RootShell.readFiles(paths)

        if (cycleCount == null) {
            cycleCount = map["/sys/class/power_supply/battery/cycle_count"]?.toIntOrNull()?.takeIf { it >= 0 }
                ?: map["/sys/class/power_supply/maxfg/cycle_count"]?.toIntOrNull()?.takeIf { it >= 0 }
                ?: map["/sys/class/power_supply/battery/battery_cycle"]?.toIntOrNull()?.takeIf { it >= 0 }
                ?: map["/sys/class/power_supply/battery/fg_cycle"]?.toIntOrNull()?.takeIf { it >= 0 }
        }

        val rawDesign = map["/sys/class/power_supply/battery/charge_full_design"]?.toLongOrNull()
            ?: map["/sys/class/power_supply/maxfg/charge_full_design"]?.toLongOrNull()
        val rawFull = map["/sys/class/power_supply/battery/charge_full"]?.toLongOrNull()
            ?: map["/sys/class/power_supply/maxfg/charge_full"]?.toLongOrNull()
        val fgFullCapNom = map["/sys/class/power_supply/battery/fg_fullcapnom"]?.toLongOrNull()?.takeIf { it > 0L }
        val fgAsoc = map["/sys/class/power_supply/battery/fg_asoc"]?.toIntOrNull()?.takeIf { it in 1..110 }

        // Samsung sec_battery exposes design capacity in charge_full (µAh) and
        // actual aged capacity in fg_fullcapnom (mAh), with fg_asoc reporting SOH %.
        val designMah = when {
            rawDesign != null -> if (rawDesign > 100_000L) (rawDesign / 1000L).toInt() else rawDesign.toInt()
            fgFullCapNom != null && rawFull != null -> if (rawFull > 100_000L) (rawFull / 1000L).toInt() else rawFull.toInt()
            else -> null
        }
        val fullMah = when {
            rawDesign == null && fgFullCapNom != null ->
                if (fgFullCapNom > 100_000L) (fgFullCapNom / 1000L).toInt() else fgFullCapNom.toInt()
            rawFull != null -> if (rawFull > 100_000L) (rawFull / 1000L).toInt() else rawFull.toInt()
            else -> null
        }
        val healthPct = when {
            rawDesign == null && fgAsoc != null -> fgAsoc
            designMah != null && fullMah != null && designMah > 0 ->
                ((fullMah * 100f) / designMah).toInt().coerceIn(1, 110)
            else -> fgAsoc
        }

        val mfgDate = formatEpochOrDate(
            map["/sys/class/power_supply/battery/manufacturing_date"]
                ?: map["/sys/class/power_supply/maxfg/mfg_date"]
        )
        val firstUsage = formatEpochOrDate(
            map["/sys/class/power_supply/battery/first_usage_date"]
                ?: map["/sys/class/power_supply/maxfg/first_usage_date"]
        )
        val resRaw = map["/sys/class/power_supply/battery/resistance"]?.toLongOrNull()
        val resMohm = resRaw?.let { if (it > 10_000L) (it / 1000L).toInt() else it.toInt() }

        return BatteryHealthInfo(
            cycleCount = cycleCount,
            designCapacityMah = designMah,
            fullCapacityMah = fullMah,
            healthPercent = healthPct,
            healthLabel = map["/sys/class/power_supply/battery/health"]?.takeIf { it.isNotBlank() } ?: healthLabel,
            technology = tech,
            mfgDate = mfgDate,
            firstUsageDate = firstUsage,
            pluggedType = pluggedType,
            resistanceMohm = resMohm,
        )
    }

    private suspend fun detectUfsHealth(
        blockDevice: String?,
        ufsDir: String?,
        storageTotalGb: Float,
        storageUsedGb: Float,
    ): UfsHealthInfo {
        if (!RootShell.isRootAvailable) {
            return UfsHealthInfo(
                blockDevice = blockDevice,
                vendor = null,
                model = null,
                revision = null,
                lifeTimeA = null,
                lifeTimeB = null,
                preEolInfo = null,
                specVersion = null,
                gearInfo = null,
                storageTotalGb = storageTotalGb,
                storageUsedGb = storageUsedGb,
            )
        }

        val dev = blockDevice ?: "sda"
        val paths = mutableListOf(
            "/sys/block/$dev/device/vendor",
            "/sys/block/$dev/device/model",
            "/sys/block/$dev/device/rev",
            "/sys/class/scsi_host/host0/lt",
            "/sys/class/scsi_host/host0/eol",
        )
        if (ufsDir != null) {
            paths += listOf(
                "$ufsDir/health_descriptor/life_time_estimation_a",
                "$ufsDir/device_descriptor/life_time_estimation_a",
                "$ufsDir/health_descriptor/life_time_estimation_b",
                "$ufsDir/device_descriptor/life_time_estimation_b",
                "$ufsDir/health_descriptor/eol_info",
                "$ufsDir/device_descriptor/specification_version",
                "$ufsDir/gear",
                "$ufsDir/cur_gear",
                "$ufsDir/lanes",
            )
        }
        val map = RootShell.readFiles(paths)
        val gear = ufsDir?.let { map["$it/gear"] ?: map["$it/cur_gear"] }?.takeIf { it.isNotBlank() }
        val lanes = ufsDir?.let { map["$it/lanes"] }?.takeIf { it.isNotBlank() }
        val gearInfo = when {
            gear != null && lanes != null -> "HS-G$gear • ${lanes}L"
            gear != null -> "HS-G$gear"
            else -> null
        }

        return UfsHealthInfo(
            blockDevice = blockDevice,
            vendor = map["/sys/block/$dev/device/vendor"]?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { it.isNotBlank() },
            model = map["/sys/block/$dev/device/model"]?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { it.isNotBlank() },
            revision = map["/sys/block/$dev/device/rev"]?.trim()?.takeIf { it.isNotBlank() },
            lifeTimeA = decodeUfsLifeTime(
                ufsDir?.let { map["$it/health_descriptor/life_time_estimation_a"] ?: map["$it/device_descriptor/life_time_estimation_a"] }
                    ?: map["/sys/class/scsi_host/host0/lt"]
            ),
            lifeTimeB = decodeUfsLifeTime(
                ufsDir?.let { map["$it/health_descriptor/life_time_estimation_b"] ?: map["$it/device_descriptor/life_time_estimation_b"] }
            ),
            preEolInfo = decodeUfsPreEol(
                ufsDir?.let { map["$it/health_descriptor/eol_info"] }
                    ?: map["/sys/class/scsi_host/host0/eol"]
            ),
            specVersion = decodeUfsSpec(ufsDir?.let { map["$it/device_descriptor/specification_version"] }),
            gearInfo = gearInfo,
            storageTotalGb = storageTotalGb,
            storageUsedGb = storageUsedGb,
        )
    }

    private suspend fun readLocalProp(key: String): String? =
        RootShell.execLocal("getprop", key).takeIf { it.ok }?.stdout?.trim()?.takeIf { it.isNotBlank() }

    private fun parseKv(raw: String): Map<String, String> =
        raw.lineSequence().mapNotNull { line ->
            val idx = line.indexOf('=')
            if (idx > 0) line.substring(0, idx) to line.substring(idx + 1).trim() else null
        }.toMap()

    private fun parseCompiler(procVersion: String): String? {
        // /proc/version has nested parentheses such as:
        // (aarch64-linux-gcc (GCC) 14.2.0, GNU ld (GNU Binutils) 2.42)
        // Walk balanced top-level groups so inner "(GCC)" does not truncate the match.
        var depth = 0
        var start = -1
        var matched: String? = null
        for (i in procVersion.indices) {
            when (procVersion[i]) {
                '(' -> {
                    if (depth == 0) start = i + 1
                    depth++
                }
                ')' -> {
                    if (depth > 0) {
                        depth--
                        if (depth == 0 && start >= 0) {
                            val group = procVersion.substring(start, i).trim()
                            if (group.contains("gcc", ignoreCase = true) || group.contains("clang", ignoreCase = true)) {
                                matched = group
                                break
                            }
                            start = -1
                        }
                    }
                }
            }
        }
        val raw = matched ?: return null
        val cleaned = raw
            .replace(" (GCC)", "")
            .replace(" (GNU Binutils)", "")
            .replace(", ", " · ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.take(96).ifBlank { null }
    }

    private fun formatEpochOrDate(raw: String?): String? {
        val v = raw?.trim()?.takeIf { it.isNotBlank() && it != "0" } ?: return null
        val secs = v.toLongOrNull() ?: return v
        if (secs in 1_400_000_000L..2_200_000_000L) {
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
            cal.timeInMillis = secs * 1000L
            return String.format(
                "%04d-%02d-%02d",
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH),
            )
        }
        return v
    }

    private fun decodeUfsLifeTime(raw: String?): String? {
        val v = raw?.trim()?.removePrefix("0x")?.removePrefix("0X")?.toIntOrNull(16) ?: return null
        return when (v) {
            0x00 -> "Not defined"
            0x01 -> "0–10% used (Healthy)"
            0x02 -> "10–20% used"
            0x03 -> "20–30% used"
            0x04 -> "30–40% used"
            0x05 -> "40–50% used"
            0x06 -> "50–60% used"
            0x07 -> "60–70% used"
            0x08 -> "70–80% used"
            0x09 -> "80–90% used (Aging)"
            0x0A -> "90–100% used (High wear)"
            0x0B -> "Exceeded max life"
            else -> "0x${v.toString(16)}"
        }
    }

    private fun decodeUfsPreEol(raw: String?): String? {
        val v = raw?.trim()?.removePrefix("0x")?.removePrefix("0X")?.toIntOrNull(16) ?: return null
        return when (v) {
            0x01 -> "Normal (< 80% reserved blocks used)"
            0x02 -> "Warning (80% reserved blocks consumed)"
            0x03 -> "Urgent (90% reserved blocks consumed)"
            else -> "Not defined (0x${v.toString(16)})"
        }
    }

    private fun decodeUfsSpec(raw: String?): String? {
        val v = raw?.trim()?.removePrefix("0x")?.removePrefix("0X")?.toIntOrNull(16) ?: return null
        val major = (v shr 8) and 0xFF
        val minor = (v shr 4) and 0x0F
        return if (major > 0) "UFS $major.$minor" else null
    }
}
