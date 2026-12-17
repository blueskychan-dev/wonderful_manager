package org.wonderful.kernelmanager.hardware

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.system.Os
import android.view.WindowManager
import org.wonderful.kernelmanager.root.RootShell

enum class SocFamily(val displayName: String) {
    TENSOR_G4("Google Tensor G4 (zumapro)"),
    TENSOR_LEGACY("Google Tensor (gs/zuma)"),
    EXYNOS_9810("Samsung Exynos 9810"),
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
    NONE,
}

data class GpuSpec(
    val backend: GpuBackend,
    val basePath: String,
    val availableFreqsKhz: List<Long>,
    val availableGovernors: List<String>,
    val hasHeadroom: Boolean,
    val hasPowerPolicy: Boolean,
)

enum class VoltageBackend {
    WONDERFUL_TENSOR,   // /sys/kernel/wonderful/volt_margin/*
    EXYNOS_PERCENT,     // /sys/power/percent_margin/*_margin_percent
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
)

data class ChargerSpec(
    val chargerDir: String?,
    val hasBypassCharging: Boolean,
    val hasChargeCurrentLimit: Boolean,
    val hasChargeVoltageLimit: Boolean,
    val hasChargeStopLevel: Boolean,
    val hasChargeStartLevel: Boolean,
    val fallbackCurrentLimitPath: String?,
)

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
)

data class FeatureFlags(
    val kernelRelease: String,
    val rootMethod: RootMethod,
    val rootVersion: String?,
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
)

data class DeviceInfo(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val codename: String,
    val board: String,
    val product: String,
    val hardware: String,
    val socName: String,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildDisplay: String,
    val fingerprint: String,
    val bootloader: String,
    val baseband: String,
    val abiList: String,
    val cpuCores: Int,
    val displaySummary: String,
    val ramTotalMb: Long,
    val storageTotalGb: Float,
    val storageUsedGb: Float,
    val uptimeMs: Long,
    val selinuxMode: String?,
    val verifiedBootState: String?,
    val verityMode: String?,
    val activeSlot: String?,
    val bootloaderLockState: String?,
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
    val leds: List<LedSpec>,
    val hasExynosHotplug: Boolean,
    val hasExynosCstate: Boolean,
    val hasPowerEfficientWq: Boolean,
    val features: FeatureFlags,
    val deviceInfo: DeviceInfo,
    val batteryHealth: BatteryHealthInfo,
    val ufsHealth: UfsHealthInfo,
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

    private val exynosDomainMeta = listOf(
        Triple("big", "CPU Big (M3)", "big_margin_percent"),
        Triple("lit", "CPU Little (A55)", "lit_margin_percent"),
        Triple("g3d", "GPU (Mali-G72)", "g3d_margin_percent"),
        Triple("mif", "Memory (MIF)", "mif_margin_percent"),
        Triple("int", "Interconnect (INT)", "int_margin_percent"),
    )

    suspend fun detect(context: Context): HardwareProfile {
        val board = Build.BOARD.lowercase()
        val device = Build.DEVICE.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val uts = runCatching { Os.uname() }.getOrNull()
        val unameR = uts?.release?.takeIf { it.isNotBlank() }
            ?: RootShell.execLocal("uname", "-r").stdout.trim()
            .ifEmpty { System.getProperty("os.version") ?: "unknown" }

        val soc = when {
            device in setOf("komodo", "caiman", "tokay", "comet", "tegu") ||
                board.contains("zumapro") || board.contains("caimito") -> SocFamily.TENSOR_G4
            hardware.contains("gs101") || hardware.contains("gs201") ||
                hardware.contains("zuma") || board.contains("shusky") || board.contains("pantah") -> SocFamily.TENSOR_LEGACY
            hardware.contains("9810") || device in setOf("crownlte", "star2lte", "starlte") -> SocFamily.EXYNOS_9810
            else -> SocFamily.GENERIC
        }

        val clusters = detectClusters(soc)
        val gpu = detectGpu()
        val voltage = detectVoltage()
        val charger = detectCharger()
        val blockDev = detectBlockDevice()
        val ufsDir = detectUfsDir()
        val bclDir = detectBclDir()
        val leds = detectLeds()
        val hasExynosHotplug = RootShell.exists("/sys/power/cpuhotplug/enabled")
        val hasExynosCstate = RootShell.exists("/sys/power/cstate_control")
        val hasWq = RootShell.exists("/sys/module/workqueue/parameters/power_efficient")
        val features = detectFeatures(unameR, uts?.version, uts?.machine, voltage.backend == VoltageBackend.WONDERFUL_TENSOR)
        val deviceInfo = detectDeviceInfo(context, soc)
        val batteryHealth = detectBatteryHealth(context)
        val ufsHealth = detectUfsHealth(blockDev, deviceInfo.storageTotalGb, deviceInfo.storageUsedGb)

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
            leds = leds,
            hasExynosHotplug = hasExynosHotplug,
            hasExynosCstate = hasExynosCstate,
            hasPowerEfficientWq = hasWq,
            features = features,
            deviceInfo = deviceInfo,
            batteryHealth = batteryHealth,
            ufsHealth = ufsHealth,
        )
    }

    private suspend fun detectClusters(soc: SocFamily): List<CpuClusterSpec> {
        val entries = RootShell.listDir("/sys/devices/system/cpu/cpufreq")
            .filter { it.startsWith("policy") }
            .sortedBy { it.removePrefix("policy").toIntOrNull() ?: 99 }

        val specs = mutableListOf<CpuClusterSpec>()
        for ((index, entry) in entries.withIndex()) {
            val id = entry.removePrefix("policy").toIntOrNull() ?: index
            val base = "/sys/devices/system/cpu/cpufreq/$entry"
            val values = RootShell.readFiles(
                listOf(
                    "$base/affected_cpus",
                    "$base/scaling_available_frequencies",
                    "$base/scaling_available_governors",
                )
            )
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
                    else -> "Policy $id"
                }
            }
            specs += CpuClusterSpec(
                policyId = id,
                label = label,
                basePath = base,
                affectedCpus = affected,
                availableFreqsKhz = freqs,
                availableGovernors = govs,
            )
        }
        return specs
    }

    private suspend fun detectGpu(): GpuSpec {
        if (!RootShell.isRootAvailable) {
            return GpuSpec(GpuBackend.NONE, "", emptyList(), emptyList(), hasHeadroom = false, hasPowerPolicy = false)
        }
        val candidates = RootShell.exec(
            "ls -d /sys/devices/platform/*.mali /sys/devices/platform/17500000.mali /sys/devices/platform/13900000.mali 2>/dev/null | head -n 4"
        ).stdout.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()

        for (dir in candidates) {
            if (RootShell.exists("$dir/scaling_max_freq") && RootShell.exists("$dir/available_frequencies")) {
                val files = RootShell.readFiles(
                    listOf(
                        "$dir/available_frequencies",
                        "$dir/available_governors",
                    )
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
                    hasHeadroom = RootShell.exists("$dir/capacity_headroom"),
                    hasPowerPolicy = RootShell.exists("$dir/power_policy"),
                )
            }
            if (RootShell.exists("$dir/max_clock") && RootShell.exists("$dir/dvfs_table")) {
                val files = RootShell.readFiles(
                    listOf("$dir/dvfs_table", "$dir/dvfs_governor")
                )
                val freqs = files["$dir/dvfs_table"]
                    ?.split(Regex("\\s+"))
                    ?.mapNotNull { it.toLongOrNull() }
                    ?.sorted()
                    ?: emptyList()
                val govs = listOf("Default", "Interactive", "Static", "Booster")
                return GpuSpec(
                    backend = GpuBackend.EXYNOS_MALI,
                    basePath = dir,
                    availableFreqsKhz = freqs,
                    availableGovernors = govs,
                    hasHeadroom = false,
                    hasPowerPolicy = RootShell.exists("$dir/power_policy"),
                )
            }
        }
        return GpuSpec(GpuBackend.NONE, "", emptyList(), emptyList(), hasHeadroom = false, hasPowerPolicy = false)
    }

    private suspend fun detectVoltage(): VoltageSpec {
        val wonderfulDir = "/sys/kernel/wonderful/volt_margin"
        if (RootShell.exists(wonderfulDir)) {
            val present = RootShell.listDir(wonderfulDir).toSet()
            val fvDir = "/sys/kernel/wonderful/fv_tables"
            val hasFv = RootShell.exists(fvDir)
            val domains = pixelDomainMeta.filter { it.first in present }.map { (id, label, group) ->
                VoltageDomainSpec(
                    id = id,
                    label = label,
                    group = group,
                    marginPath = "$wonderfulDir/$id",
                    fvTablePath = if (hasFv) "$fvDir/$id" else null,
                )
            }
            return VoltageSpec(
                backend = VoltageBackend.WONDERFUL_TENSOR,
                stepUv = 6250,
                minUv = -100000,
                maxUv = 50000,
                domains = domains,
            )
        }

        val exynosDir = "/sys/power/percent_margin"
        if (RootShell.exists(exynosDir)) {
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

    private suspend fun detectCharger(): ChargerSpec {
        val dir = "/sys/devices/platform/google,charger"
        val fallbackLimit = listOf(
            "/sys/class/power_supply/battery/constant_charge_current_max",
            "/sys/class/power_supply/main-charger/constant_charge_current_max",
        ).firstOrNull { RootShell.exists(it) }

        if (!RootShell.exists(dir)) {
            return ChargerSpec(
                chargerDir = null,
                hasBypassCharging = false,
                hasChargeCurrentLimit = false,
                hasChargeVoltageLimit = false,
                hasChargeStopLevel = false,
                hasChargeStartLevel = false,
                fallbackCurrentLimitPath = fallbackLimit,
            )
        }
        return ChargerSpec(
            chargerDir = dir,
            hasBypassCharging = RootShell.exists("$dir/bypass_charging"),
            hasChargeCurrentLimit = RootShell.exists("$dir/charge_current_limit_ma"),
            hasChargeVoltageLimit = RootShell.exists("$dir/charge_voltage_limit_mv"),
            hasChargeStopLevel = RootShell.exists("$dir/charge_stop_level"),
            hasChargeStartLevel = RootShell.exists("$dir/charge_start_level"),
            fallbackCurrentLimitPath = fallbackLimit,
        )
    }

    private suspend fun detectBlockDevice(): String? {
        for (dev in listOf("sda", "mmcblk0", "nvme0n1")) {
            if (RootShell.exists("/sys/block/$dev/queue/scheduler") || RootShell.exists("/sys/block/$dev/size")) {
                return dev
            }
        }
        return null
    }

    private suspend fun detectBclDir(): String? {
        if (!RootShell.isRootAvailable) return null
        val res = RootShell.exec("ls -d /sys/devices/virtual/mitigation/bcl /sys/devices/platform/*.mitigation 2>/dev/null | head -n 1")
        val path = res.stdout.trim()
        return path.ifEmpty { null }
    }

    private suspend fun detectUfsDir(): String? {
        if (!RootShell.isRootAvailable) return null
        val res = RootShell.exec("ls -d /sys/devices/platform/*.ufs /sys/devices/platform/soc/*.ufshc 2>/dev/null | head -n 1")
        val path = res.stdout.trim()
        return path.ifEmpty { null }
    }

    private suspend fun detectLeds(): List<LedSpec> {
        val entries = RootShell.listDir("/sys/class/leds")
            .filter { name ->
                val low = name.lowercase()
                // Skip primary display backlight so users do not accidentally blank the screen
                !low.contains("lcd") && !low.contains("backlight") && !low.contains("panel")
            }
            .sorted()
            .take(10)
        if (entries.isEmpty()) return emptyList()

        val maxPaths = entries.map { "/sys/class/leds/$it/max_brightness" }
        val maxMap = RootShell.readFiles(maxPaths)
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
                hasTrigger = RootShell.exists("$base/trigger"),
            )
        }
        return out
    }

    private suspend fun detectFeatures(
        kernelRelease: String,
        utsVersion: String?,
        utsMachine: String?,
        hasWonderfulSysfs: Boolean,
    ): FeatureFlags {
        val procVersion = RootShell.readFile("/proc/version")
            ?: "Linux version $kernelRelease (${utsVersion.orEmpty()})"
        val cmdline = RootShell.readFile("/proc/cmdline")

        val kv = if (RootShell.isRootAvailable) {
            val probe = RootShell.exec(
                """
                SU_V=$(su -v 2>/dev/null || true)
                KSUD_V=$(/data/adb/ksud -V 2>/dev/null || true)
                MAGISK_V=$(magisk -v 2>/dev/null || true)
                APD_V=$(/data/adb/apd -V 2>/dev/null || true)
                SUSFS=$(/data/adb/ksu/bin/ksu_susfs show version 2>/dev/null || true)
                NM_V=$(/data/adb/modules/nomount/bin/nm version 2>/dev/null || true)
                CFG=""
                if [ -r /proc/config.gz ]; then
                  CFG=$(gzip -dc /proc/config.gz 2>/dev/null | grep -E '^CONFIG_(KSU|KSU_SUSFS|NOMOUNT|INTEGRATE_MODULES|LTO_GCC|SCHED_CASS|LRU_GEN|TCP_CONG_BBR|ZRAM_GS_WRITEBACK|USER_NS|PID_NS|SYSVIPC)=' || true)
                fi
                has_cfg() { printf '%s\n' "${'$'}CFG" | grep -q "^${'$'}1=y"; }
                CFG_KSU=0; has_cfg CONFIG_KSU && CFG_KSU=1
                CFG_SUSFS=0; has_cfg CONFIG_KSU_SUSFS && CFG_SUSFS=1
                CFG_NM=0; has_cfg CONFIG_NOMOUNT && CFG_NM=1
                CFG_INTMOD=0; has_cfg CONFIG_INTEGRATE_MODULES && CFG_INTMOD=1
                CFG_LTO=0; has_cfg CONFIG_LTO_GCC && CFG_LTO=1
                CFG_CASS=0; has_cfg CONFIG_SCHED_CASS && CFG_CASS=1
                DS=0
                [ -e /proc/self/ns/pid ] && [ -e /proc/sys/kernel/msgmni ] && [ -e /proc/self/ns/ipc ] && DS=1
                MGLRU=0
                [ -e /sys/kernel/mm/lru_gen/enabled ] && MGLRU=1
                BBR=0
                grep -qw bbr /proc/sys/net/ipv4/tcp_available_congestion_control 2>/dev/null && BBR=1
                PLB=0
                [ -e /proc/sys/net/ipv4/tcp_plb_enabled ] && PLB=1
                ZWB=0
                [ -e /sys/block/zram0/writeback_limit ] && ZWB=1
                HAS_KSUD=0; [ -e /data/adb/ksud ] && HAS_KSUD=1
                HAS_MAGISK=0; [ -d /data/adb/magisk ] && HAS_MAGISK=1
                HAS_APATCH=0; [ -e /data/adb/apd ] && HAS_APATCH=1
                printf 'SU_V=%s\nKSUD_V=%s\nMAGISK_V=%s\nAPD_V=%s\nSUSFS=%s\nNM_V=%s\n' "${'$'}SU_V" "${'$'}KSUD_V" "${'$'}MAGISK_V" "${'$'}APD_V" "${'$'}SUSFS" "${'$'}NM_V"
                printf 'CFG_KSU=%s\nCFG_SUSFS=%s\nCFG_NM=%s\nCFG_INTMOD=%s\nCFG_LTO=%s\nCFG_CASS=%s\n' "${'$'}CFG_KSU" "${'$'}CFG_SUSFS" "${'$'}CFG_NM" "${'$'}CFG_INTMOD" "${'$'}CFG_LTO" "${'$'}CFG_CASS"
                printf 'DS=%s\nMGLRU=%s\nBBR=%s\nPLB=%s\nZWB=%s\nHAS_KSUD=%s\nHAS_MAGISK=%s\nHAS_APATCH=%s\n' "${'$'}DS" "${'$'}MGLRU" "${'$'}BBR" "${'$'}PLB" "${'$'}ZWB" "${'$'}HAS_KSUD" "${'$'}HAS_MAGISK" "${'$'}HAS_APATCH"
                """.trimIndent()
            ).stdout
            probe.lineSequence().mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx > 0) line.substring(0, idx) to line.substring(idx + 1).trim() else null
            }.toMap()
        } else {
            // Non-root readable checks
            val mglru = RootShell.exists("/sys/kernel/mm/lru_gen/enabled")
            val bbr = RootShell.readFile("/proc/sys/net/ipv4/tcp_available_congestion_control")
                ?.split(Regex("\\s+"))?.contains("bbr") == true
            val plb = RootShell.exists("/proc/sys/net/ipv4/tcp_plb_enabled")
            mapOf(
                "MGLRU" to if (mglru) "1" else "0",
                "BBR" to if (bbr) "1" else "0",
                "PLB" to if (plb) "1" else "0",
            )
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

        val isWonderful = hasWonderfulSysfs || kernelRelease.contains("Wonderful", ignoreCase = true)
        val compiler = parseCompiler(procVersion)
        val buildDate = utsVersion?.replace(Regex("^#\\d+\\s+(SMP\\s+)?(PREEMPT\\s+)?"), "")?.trim()
            ?.takeIf { it.isNotBlank() }

        val buildDetails = KernelBuildDetails(
            release = kernelRelease,
            fullVersionString = procVersion,
            compiler = compiler,
            buildDate = buildDate,
            arch = utsMachine ?: Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64",
            isWonderfulKernel = isWonderful,
            hasIntegratedModules = kv["CFG_INTMOD"] == "1" || isWonderful,
            hasGccLto = kv["CFG_LTO"] == "1" || (compiler?.contains("gcc", ignoreCase = true) == true && isWonderful),
            hasCassScheduler = kv["CFG_CASS"] == "1" || isWonderful,
            hasTcpPlb = kv["PLB"] == "1",
            cmdline = cmdline,
        )

        return FeatureFlags(
            kernelRelease = kernelRelease,
            rootMethod = rootMethod,
            rootVersion = rootVersion,
            hasKernelSu = hasKsu,
            ksuVersion = ksudV ?: if (hasKsu && isWonderful) "v3.4.2" else null,
            hasSusfs = susVer != null || kv["CFG_SUSFS"] == "1",
            susfsVersion = susVer ?: if (kv["CFG_SUSFS"] == "1") "v2.4.0" else null,
            hasNoMount = nmVer != null || kv["CFG_NM"] == "1",
            noMountVersion = nmVer ?: if (kv["CFG_NM"] == "1") "v23" else null,
            droidspacesReady = kv["DS"] == "1",
            hasMglru = kv["MGLRU"] == "1",
            hasBbr = kv["BBR"] == "1",
            hasZramWriteback = kv["ZWB"] == "1",
            build = buildDetails,
        )
    }

    private suspend fun detectDeviceInfo(context: Context, soc: SocFamily): DeviceInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val ramTotalMb = memInfo.totalMem / (1024L * 1024L)

        val (storageTotalGb, storageUsedGb) = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.toFloat() / (1024f * 1024f * 1024f)
            val avail = stat.availableBytes.toFloat() / (1024f * 1024f * 1024f)
            total to (total - avail).coerceAtLeast(0f)
        }.getOrDefault(0f to 0f)

        val displaySummary = runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            val dm = context.resources.displayMetrics
            @Suppress("DEPRECATION")
            val refresh = wm?.defaultDisplay?.refreshRate?.toInt() ?: 60
            val w = if (Build.VERSION.SDK_INT >= 30 && wm != null) wm.currentWindowMetrics.bounds.width() else dm.widthPixels
            val h = if (Build.VERSION.SDK_INT >= 30 && wm != null) wm.currentWindowMetrics.bounds.height() else dm.heightPixels
            "${w}x${h} @ ${refresh}Hz (${dm.densityDpi} dpi)"
        }.getOrDefault("--")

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
                printf 'SELINUX=%s\n' "$(getenforce 2>/dev/null || true)"
                printf 'VBSTATE=%s\n' "$(getprop ro.boot.verifiedbootstate 2>/dev/null || true)"
                printf 'VERITY=%s\n' "$(getprop ro.boot.veritymode 2>/dev/null || true)"
                printf 'SLOT=%s\n' "$(getprop ro.boot.slot_suffix 2>/dev/null || true)"
                printf 'LOCKED=%s\n' "$(getprop ro.boot.flash.locked 2>/dev/null || true)"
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
            ).filterValues { !it.isNullOrBlank() }.mapValues { it.value!! }
        }

        val lockLabel = when (props["LOCKED"]) {
            "0" -> "Unlocked"
            "1" -> "Locked"
            else -> null
        }

        return DeviceInfo(
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            model = Build.MODEL,
            codename = Build.DEVICE,
            board = Build.BOARD,
            product = Build.PRODUCT,
            hardware = Build.HARDWARE,
            socName = socName,
            androidRelease = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            buildDisplay = Build.DISPLAY,
            fingerprint = Build.FINGERPRINT,
            bootloader = Build.BOOTLOADER,
            baseband = Build.getRadioVersion()?.takeIf { it.isNotBlank() } ?: "Unknown",
            abiList = Build.SUPPORTED_ABIS.joinToString(", "),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            displaySummary = displaySummary,
            ramTotalMb = ramTotalMb,
            storageTotalGb = storageTotalGb,
            storageUsedGb = storageUsedGb,
            uptimeMs = SystemClock.elapsedRealtime(),
            selinuxMode = props["SELINUX"]?.takeIf { it.isNotBlank() },
            verifiedBootState = props["VBSTATE"]?.takeIf { it.isNotBlank() },
            verityMode = props["VERITY"]?.takeIf { it.isNotBlank() },
            activeSlot = props["SLOT"]?.takeIf { it.isNotBlank() },
            bootloaderLockState = lockLabel,
        )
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

        // Android 14+ (API 34) exposes cycle count directly via BatteryManager.EXTRA_CYCLE_COUNT
        var cycleCount: Int? = if (Build.VERSION.SDK_INT >= 34 && intent != null) {
            val c = intent.getIntExtra("android.os.extra.CYCLE_COUNT", -1)
            if (c >= 0) c else null
        } else {
            null
        }

        val paths = listOf(
            "/sys/class/power_supply/battery/cycle_count",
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
            cycleCount = map["/sys/class/power_supply/battery/cycle_count"]?.toIntOrNull()
                ?: map["/sys/class/power_supply/maxfg/cycle_count"]?.toIntOrNull()
        }

        val rawDesign = map["/sys/class/power_supply/battery/charge_full_design"]?.toLongOrNull()
            ?: map["/sys/class/power_supply/maxfg/charge_full_design"]?.toLongOrNull()
        val rawFull = map["/sys/class/power_supply/battery/charge_full"]?.toLongOrNull()
            ?: map["/sys/class/power_supply/maxfg/charge_full"]?.toLongOrNull()

        val designMah = rawDesign?.let { if (it > 100_000L) (it / 1000L).toInt() else it.toInt() }
        val fullMah = rawFull?.let { if (it > 100_000L) (it / 1000L).toInt() else it.toInt() }
        val healthPct = if (designMah != null && fullMah != null && designMah > 0) {
            ((fullMah * 100f) / designMah).toInt().coerceIn(1, 110)
        } else {
            null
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

        val out = RootShell.exec(
            """
            DEV="${blockDevice ?: "sda"}"
            printf 'VENDOR=%s\n' "$(cat /sys/block/${'$'}DEV/device/vendor 2>/dev/null | tr -s ' ')"
            printf 'MODEL=%s\n' "$(cat /sys/block/${'$'}DEV/device/model 2>/dev/null | tr -s ' ')"
            printf 'REV=%s\n' "$(cat /sys/block/${'$'}DEV/device/rev 2>/dev/null | tr -s ' ')"
            UFS_DIR=$(ls -d /sys/devices/platform/*.ufs /sys/devices/platform/soc/*.ufshc /sys/bus/platform/drivers/ufshcd-pltfrm/*.ufs 2>/dev/null | head -n 1)
            if [ -n "${'$'}UFS_DIR" ]; then
              HDIR="${'$'}UFS_DIR/health_descriptor"
              printf 'LTA=%s\n' "$(cat ${'$'}HDIR/life_time_estimation_a ${'$'}UFS_DIR/device_descriptor/life_time_estimation_a 2>/dev/null | head -n 1)"
              printf 'LTB=%s\n' "$(cat ${'$'}HDIR/life_time_estimation_b ${'$'}UFS_DIR/device_descriptor/life_time_estimation_b 2>/dev/null | head -n 1)"
              printf 'EOL=%s\n' "$(cat ${'$'}HDIR/eol_info 2>/dev/null | head -n 1)"
              printf 'SPEC=%s\n' "$(cat ${'$'}UFS_DIR/device_descriptor/specification_version 2>/dev/null | head -n 1)"
              GEAR=$(cat ${'$'}UFS_DIR/gear ${'$'}UFS_DIR/cur_gear 2>/dev/null | head -n 1)
              LANES=$(cat ${'$'}UFS_DIR/lanes 2>/dev/null | head -n 1)
              printf 'GEAR=%s\nLANES=%s\n' "${'$'}GEAR" "${'$'}LANES"
            fi
            """.trimIndent()
        ).stdout

        val kv = parseKv(out)
        val gear = kv["GEAR"]?.takeIf { it.isNotBlank() }
        val lanes = kv["LANES"]?.takeIf { it.isNotBlank() }
        val gearInfo = when {
            gear != null && lanes != null -> "HS-G$gear • ${lanes}L"
            gear != null -> "HS-G$gear"
            else -> null
        }

        return UfsHealthInfo(
            blockDevice = blockDevice,
            vendor = kv["VENDOR"]?.trim()?.takeIf { it.isNotBlank() },
            model = kv["MODEL"]?.trim()?.takeIf { it.isNotBlank() },
            revision = kv["REV"]?.trim()?.takeIf { it.isNotBlank() },
            lifeTimeA = decodeUfsLifeTime(kv["LTA"]),
            lifeTimeB = decodeUfsLifeTime(kv["LTB"]),
            preEolInfo = decodeUfsPreEol(kv["EOL"]),
            specVersion = decodeUfsSpec(kv["SPEC"]),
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
        val m = Regex("\\(([^)]*(?:gcc|clang|GCC|Clang)[^)]*)\\)").find(procVersion)
        return m?.groupValues?.getOrNull(1)?.trim()?.take(80)
    }

    private fun formatEpochOrDate(raw: String?): String? {
        val v = raw?.trim()?.takeIf { it.isNotBlank() && it != "0" } ?: return null
        val secs = v.toLongOrNull() ?: return v
        // Google Pixel battery sysfs exposes epoch seconds (e.g. 1720000000)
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
