package org.wonderful.kernelmanager.hardware

import android.os.Build
import org.wonderful.kernelmanager.root.RootShell

enum class SocFamily(val displayName: String) {
    TENSOR_G4("Google Tensor G4 (zumapro)"),
    TENSOR_LEGACY("Google Tensor (gs/zuma)"),
    EXYNOS_9810("Samsung Exynos 9810"),
    GENERIC("Generic ARM64"),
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
    val hasChargeStopLevel: Boolean,
    val hasChargeStartLevel: Boolean,
)

data class FeatureFlags(
    val kernelRelease: String,
    val hasKernelSu: Boolean,
    val ksuVersion: String?,
    val hasSusfs: Boolean,
    val susfsVersion: String?,
    val droidspacesReady: Boolean,
    val hasMglru: Boolean,
    val hasBbr: Boolean,
    val hasZramWriteback: Boolean,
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
    val bclDir: String?,
    val hasExynosHotplug: Boolean,
    val hasExynosCstate: Boolean,
    val hasPowerEfficientWq: Boolean,
    val features: FeatureFlags,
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

    suspend fun detect(): HardwareProfile {
        val board = Build.BOARD.lowercase()
        val device = Build.DEVICE.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val unameR = RootShell.exec("uname -r").stdout.trim().ifEmpty { System.getProperty("os.version") ?: "unknown" }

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
        val bclDir = detectBclDir()
        val hasExynosHotplug = RootShell.exists("/sys/power/cpuhotplug/enabled")
        val hasExynosCstate = RootShell.exists("/sys/power/cstate_control")
        val hasWq = RootShell.exists("/sys/module/workqueue/parameters/power_efficient")
        val features = detectFeatures(unameR)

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
            bclDir = bclDir,
            hasExynosHotplug = hasExynosHotplug,
            hasExynosCstate = hasExynosCstate,
            hasPowerEfficientWq = hasWq,
            features = features,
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
        // Pixel Mali (zumapro: 1f000000.mali, zuma/gs201: 28000000.mali or *.mali)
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
        if (!RootShell.exists(dir)) {
            return ChargerSpec(null, false, false, false)
        }
        return ChargerSpec(
            chargerDir = dir,
            hasBypassCharging = RootShell.exists("$dir/bypass_charging"),
            hasChargeStopLevel = RootShell.exists("$dir/charge_stop_level"),
            hasChargeStartLevel = RootShell.exists("$dir/charge_start_level"),
        )
    }

    private suspend fun detectBlockDevice(): String? {
        for (dev in listOf("sda", "mmcblk0", "nvme0n1")) {
            if (RootShell.exists("/sys/block/$dev/queue/scheduler")) {
                return dev
            }
        }
        return null
    }

    private suspend fun detectBclDir(): String? {
        val res = RootShell.exec("ls -d /sys/devices/virtual/mitigation/bcl /sys/devices/platform/*.mitigation 2>/dev/null | head -n 1")
        val path = res.stdout.trim()
        return path.ifEmpty { null }
    }

    private suspend fun detectFeatures(kernelRelease: String): FeatureFlags {
        val probe = RootShell.exec(
            """
            KSU=$(/data/adb/ksud -V 2>/dev/null || su -V 2>/dev/null || true)
            SUSFS=$(/data/adb/ksu/bin/ksu_susfs show version 2>/dev/null || true)
            DS=0
            [ -e /proc/self/ns/pid ] && [ -e /proc/sys/kernel/msgmni ] && [ -e /proc/self/ns/ipc ] && DS=1
            MGLRU=0
            [ -e /sys/kernel/mm/lru_gen/enabled ] && MGLRU=1
            BBR=0
            grep -qw bbr /proc/sys/net/ipv4/tcp_available_congestion_control 2>/dev/null && BBR=1
            ZWB=0
            [ -e /sys/block/zram0/writeback_limit ] && ZWB=1
            printf 'KSU=%s\nSUSFS=%s\nDS=%s\nMGLRU=%s\nBBR=%s\nZWB=%s\n' "${'$'}KSU" "${'$'}SUSFS" "${'$'}DS" "${'$'}MGLRU" "${'$'}BBR" "${'$'}ZWB"
            """.trimIndent()
        ).stdout

        val kv = probe.lineSequence()
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx > 0) line.substring(0, idx) to line.substring(idx + 1).trim() else null
            }.toMap()

        val ksuVer = kv["KSU"]?.takeIf { it.isNotBlank() }
        val susVer = kv["SUSFS"]?.takeIf { it.isNotBlank() }

        return FeatureFlags(
            kernelRelease = kernelRelease,
            hasKernelSu = ksuVer != null || RootShell.exists("/data/adb/ksud"),
            ksuVersion = ksuVer,
            hasSusfs = susVer != null || RootShell.exists("/data/adb/ksu/bin/ksu_susfs"),
            susfsVersion = susVer,
            droidspacesReady = kv["DS"] == "1",
            hasMglru = kv["MGLRU"] == "1",
            hasBbr = kv["BBR"] == "1",
            hasZramWriteback = kv["ZWB"] == "1",
        )
    }
}
