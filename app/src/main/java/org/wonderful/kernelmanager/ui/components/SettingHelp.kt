package org.wonderful.kernelmanager.ui.components

data class SettingTip(
    val title: String,
    val description: String,
    val caution: String? = null,
)

object SettingTips {
    val profiles = SettingTip(
        title = "Tuning Profiles",
        description = "Applies a coordinated preset across CPU frequency floors/ceilings, schedutil ramp rates, Mali GPU DVFS, MIF/DSU bus floors, Pixel thermal throttling mode, workqueues, MGLRU, and BBRv3. Profiles do not touch voltage margins.",
        caution = "Gaming & VM relaxes thermal-hal skin throttling and raises CPU/GPU/MIF/DSU floors, increasing heat and battery drain during light usage.",
    )

    val thermalControl = SettingTip(
        title = "Thermal Throttling Control",
        description = "Controls thermal throttling without ever leaving Pixel's thermal HAL offline (keeping Camera, Face Unlock, and Power HAL healthy). On Pixel, Relaxed enables Google's built-in game skin profile (disables 37–43°C CPU skin throttling while keeping 45°C SoC/GPU and charger limits), and Bypass Soft sets vendor.disable.thermalhal.control=1 to zero soft cooling caps. On Exynos, adjusts TMU/IPA passive control trips and sustainable power.",
        caution = "Bypass Soft Throttling is intended for short benchmarks or use with an active phone cooler — the device will get hot under sustained load. Hardware 115°C emergency trips are never disabled, and thermal mode always resets to Stock automatically on reboot.",
    )

    val kernelFeatures = SettingTip(
        title = "Kernel Features & Root Stack",
        description = "Shows detected root manager (KernelSU-Next, KernelSU, Magisk, APatch) and built-in kernel subsystems: SUSFS (kernel-level hiding), NoMount (mountless VFS redirection), Droidspaces (Linux containers), MGLRU, BBRv3, CASS scheduler, and GCC LTO.",
    )

    val cpuClusters = SettingTip(
        title = "CPU Clusters & Frequencies",
        description = "Controls the minimum and maximum allowed frequency (DVFS bounds) and scaling governor for each CPU cluster. Raising min freq reduces ramp latency; lowering max freq reduces peak power and thermals.",
        caution = "Setting min frequency too high prevents deep idle power states and accelerates battery drain. Locking the 'performance' governor keeps cores at max clock continuously.",
    )

    val schedutilRateLimit = SettingTip(
        title = "schedutil Rate Limit",
        description = "Minimum interval (in microseconds) between frequency changes driven by the scheduler. Lower values (500–1000 us) react faster to bursts; higher values (4000–10000 us) smooth out jitter and save power.",
        caution = "Very low rate limits can cause rapid voltage/frequency thrashing under noisy workloads, increasing power consumption with little real speedup.",
    )

    val powerEfficientWq = SettingTip(
        title = "Power-Efficient Workqueues",
        description = "Allows the kernel to route unbound background workqueues onto already-awake CPU cores instead of waking deep-idle cores. Reduces idle drain on big.LITTLE / tri-cluster SoCs.",
        caution = "Usually safe to keep enabled. Disable only if you are benchmarking strict per-core latency.",
    )

    val gpuControl = SettingTip(
        title = "GPU Frequency, DVFS & Shader Wake",
        description = "Tunes Mali GPU clocks, governor, DVFS poll period (lower = faster ramp, 8-10 ms for 120 Hz), and MCU shader power-off timeout (higher keeps shader cores warm across frame gaps). Note: capacity_headroom is managed by Pixel PowerHAL/ADPF and may reset during active sessions.",
        caution = "Locking high minimum clocks continuously increases SoC heat and battery drain.",
    )

    val voltageMargins = SettingTip(
        title = "ACPM Voltage Margins & ASV FV Tables",
        description = "Applies per-domain voltage offsets in 6.25 mV steps on unlocked Exynos/dev-fused Tensor ACPM firmware, and reads live factory ASV / ECT frequency-voltage tables via Wonderful Kernel's root-only supercall. On production Tensor G4 silicon, ACPM firmware rejects margin writes (rej-margin-cmd) and write-protects APM SRAM, so FV tables remain read-only.",
        caution = "On devices where ACPM accepts voltage writes (such as Exynos 9810), aggressive undervolting can cause freezes or reboots — step down slowly (-12.5 mV at a time) and stress-test before enabling Apply UV on Boot.",
    )

    val odpmRails = SettingTip(
        title = "Hardware Power Rails (ODPM)",
        description = "Reads Tensor's on-device PMIC energy accumulators (s2mpg14/s2mpg15 IIO sensors) to measure real-time milliwatts on CPU Prime/Mid/Little, Mali GPU, DDR+MIF memory, TPU, Display, Modem, and Wi-Fi rails. Great for verifying real power savings from undervolting.",
    )

    val bypassCharging = SettingTip(
        title = "Hardware Bypass Charging",
        description = "Votes 0 mA charging current on Google's charger votable so USB power runs the phone directly without charging the battery cell. Dramatically reduces battery heat and wear while gaming plugged in.",
        caution = "Remember to disable this when you want your phone to actually charge. Leaving the battery parked at one level for many days can slightly drift fuel-gauge estimation until a normal charge cycle.",
    )

    val chargeStopLevel = SettingTip(
        title = "Charge Stop Level",
        description = "Stops battery charging once the state of charge reaches the configured percentage (50–100%) and resumes 5% below it. Capping daily charging at 80–85% significantly slows lithium-ion capacity degradation.",
        caution = "Requires Google charger sysfs support. Reset to 100% before long trips when you need full runtime.",
    )

    val chargePowerLimit = SettingTip(
        title = "Charging Speed / Wattage Limit",
        description = "Caps battery charging current on both buck (MSC_FCC) and USB-PD PPS direct charge (DC_FCC) votables. Lowering charge speed (e.g. 10–15 W overnight) keeps the battery dramatically cooler and reduces cell aging.",
        caution = "Setting a limit cannot exceed what your USB-PD/PPS charger or thermal daemon negotiates; 0 / Stock restores factory maximum speed (~37 W on Pixel 9 Pro XL).",
    )

    val chargeVoltageLimit = SettingTip(
        title = "Max Charge Voltage Ceiling (mV)",
        description = "Caps the battery cell float voltage (MSC_FV) below stock (~4450 mV). Charging to 4150–4250 mV drastically reduces high-voltage cathode stress.",
        caution = "Setting voltage below 4000 mV will significantly reduce usable battery capacity until reset to Stock (0).",
    )

    val batteryHealth = SettingTip(
        title = "Battery Health Telemetry",
        description = "Reads fuel-gauge cycle count, factory design capacity vs. current full-charge capacity, manufacturing date, and internal resistance directly from power_supply / maxfg sysfs.",
    )

    val ufsHealth = SettingTip(
        title = "UFS Storage Health",
        description = "Queries the UFS controller health descriptor: Life Time Estimation A/B (flash NAND wear in 10% buckets) and Pre-EOL Info (remaining reserved spare blocks).",
        caution = "Pre-EOL 'Warning' or 'Urgent' indicates the flash chip is running low on spare blocks — back up important data promptly.",
    )

    val bclCounters = SettingTip(
        title = "BCL Mitigation Counters",
        description = "Tracks Battery Current Limiter hardware events (vdroop, batoilo, and CPU/GPU/TPU over-current protection trips) that briefly throttle clocks to prevent brownouts.",
    )

    val zramAlgo = SettingTip(
        title = "ZRAM Compression Algorithm",
        description = "Changes how swapped memory pages are compressed in RAM. lz4/lzo-rle are fastest with lowest CPU overhead; zstd achieves higher compression ratios so more apps stay resident in memory.",
        caution = "Switching algorithms performs a live swapoff, reset, and swapon. Briefly pauses while swapped pages are moved back to RAM — avoid switching when free RAM is critically low.",
    )

    val mglru = SettingTip(
        title = "Multi-Gen LRU (MGLRU)",
        description = "Google's modern page-reclaim framework that tracks memory generations more accurately than classic active/inactive LRU lists, cutting app reloads and kswapd stutter under heavy multitasking.",
        caution = "Recommended ON (value 7). Disabling MGLRU reverts to legacy LRU reclaim which can increase UI jank under memory pressure.",
    )

    val swappiness = SettingTip(
        title = "vm.swappiness",
        description = "Controls how aggressively the kernel moves anonymous memory pages into ZRAM versus evicting file-backed page cache. Android devices with ZRAM typically perform best between 60 and 160.",
        caution = "Setting swappiness to 0 can cause premature LMKD app kills because ZRAM goes unused until memory is nearly exhausted.",
    )

    val ioScheduler = SettingTip(
        title = "Block I/O Scheduler & Read-Ahead",
        description = "Selects the request scheduling algorithm for UFS storage (e.g. kyber for low-latency flash I/O, mq-deadline for fair ordering, none for minimal overhead) and sequential read-ahead buffer size.",
        caution = "Very large read-ahead values (1024–2048 KB) can waste I/O bandwidth on random small reads like SQLite databases and app launches. 128–256 KB is ideal for UFS.",
    )

    val tcpCongestion = SettingTip(
        title = "TCP Congestion Control & Qdisc",
        description = "Selects the kernel TCP congestion algorithm (BBRv3 estimates bottleneck bandwidth and RTT to reduce bufferbloat and improve throughput on cellular/Wi-Fi) and packet queuing discipline.",
        caution = "BBRv3 relies on Fair Queuing ('fq') pacing for optimal results. Switching default qdisc away from 'fq' while using BBR degrades latency.",
    )

    val applyOnBoot = SettingTip(
        title = "Apply on Boot & UV Boot-Loop Guard",
        description = "Automatically reapplies your saved kernel tweaks after Android finishes booting (after the configured delay). Voltage margins are kept behind a separate switch with a crash-detection guard.",
        caution = "If the device crashes or reboots while applying UV margins, the guard trips automatically and skips UV on the next boot so you cannot soft-brick your phone.",
    )

    val profileBackup = SettingTip(
        title = "Profile Import / Export",
        description = "Exports your current tuning profile, saved sysfs tweaks, voltage margins, and boot preferences to a portable JSON file via Android's document picker, or imports one back.",
        caution = "Never blindly apply voltage margins exported from another device or even another unit of the same model — silicon voltage tolerances vary per chip.",
    )

    val kernelFlasher = SettingTip(
        title = "AnyKernel3 Kernel Flasher",
        description = "Flashes standard AnyKernel3 (.zip) kernel packages directly from Android using root without needing custom recovery. On Pixel 9 series with Wonderful Kernel, only boot and vendor_kernel_boot are patched so dm-verity and user data remain untouched.",
        caution = "Always verify the archive matches your exact device codename and Android version before flashing, and use 'Backup Boot Partitions' first so you can restore via fastboot if a kernel fails to boot.",
    )

    val liveGraphs = SettingTip(
        title = "Live Usage Graphs",
        description = "Real-time rolling sparkline charts sampled every 1.5 seconds showing overall CPU utilization %, GPU utilization %, RAM usage %, and block storage I/O throughput (MB/s).",
    )

    val zramSize = SettingTip(
        title = "ZRAM Disk Size",
        description = "Changes the virtual compressed swap capacity of /dev/block/zram0. Larger ZRAM lets Android hold more cached background apps before LMKD terminates them.",
        caution = "Resizing ZRAM performs a live swapoff/reset/swapon cycle. Do not shrink ZRAM dramatically while free physical RAM is low.",
    )

    val vmTuning = SettingTip(
        title = "Virtual Memory & Dirty Cache",
        description = "Tunes Linux VM reclaim and writeback behavior: vfs_cache_pressure balances dentry/inode cache vs page cache, dirty_ratio/dirty_background_ratio set when modified pages flush to flash, and page-cluster controls swap read-ahead (0 is best for ZRAM).",
        caution = "Very high dirty_ratio (> 40%) risks losing more unsaved data on a sudden power loss; very low values cause excessive flash writes.",
    )

    val thp = SettingTip(
        title = "Transparent Hugepages (THP)",
        description = "Allows the kernel to back large memory mappings with 2 MB hugepages instead of 4 KB pages, reducing TLB misses for large allocations. 'madvise' enables THP only when apps request it.",
        caution = "'always' can increase memory footprint and compaction latency on mobile devices. 'madvise' or 'never' is safest for Android.",
    )

    val blockQueueFlags = SettingTip(
        title = "Block Queue & UFS Power Flags",
        description = "Fine-tunes the storage queue: disabling iostats and add_random trims minor per-I/O CPU overhead; rq_affinity pins I/O completions to the submitting CPU (2 = strict); nr_requests sets queue depth; UFS clock scaling adjusts link frequency dynamically.",
        caution = "Disabling UFS clock scaling or gating keeps the storage link at higher power states and increases battery drain.",
    )

    val tcpAdvanced = SettingTip(
        title = "TCP ECN, PLB & Fast Open",
        description = "TCP ECN lets routers signal congestion before dropping packets (2 = passive/safe). TCP PLB (Protective Load Balancing) shifts flows across paths on high ECN/retransmit events. TCP Fast Open (3 = client+server) trims handshake RTT on supported servers.",
        caution = "Setting TCP ECN to 1 (force) can break broken middleboxes on some public Wi-Fi networks; 2 (passive) or 0 is safer.",
    )

    val ledsControl = SettingTip(
        title = "Hardware LEDs & Torch",
        description = "Directly controls exposed /sys/class/leds hardware channels (such as camera torch LEDs, indicator LEDs, and hardware triggers). Primary display backlight is excluded for safety.",
        caution = "Running high-power camera flash/torch LEDs at max brightness for extended periods generates significant heat.",
    )

    val selinuxControl = SettingTip(
        title = "SELinux Enforcement Mode",
        description = "Shows or switches the kernel SELinux enforcement state between Enforcing (blocks unauthorized access) and Permissive (logs denials without blocking).",
        caution = "Always keep SELinux in Enforcing mode for daily use and Play Integrity. Permissive mode is strictly for debugging.",
    )

    val idroidBoost = SettingTip(
        title = "VM & emulation mode",
        description = "Optimizes Android & kernel runtime for tiann/iDroid and AVF/KVM/QEMU VMs: disables the phantom process killer (essential for 150+ iDroid child processes), raises vm.max_map_count to 524,288, enables THP madvise (2 MB hugepages for crosvm/QEMU), tunes persistent Mali-G715 DVFS (8 ms poll, 4 ms shader wake, 467 MHz floor — cuts worst-case iDroid frame spikes ~42-55%), sets 500 us schedutil ramp, and sets kvm.halt_poll_ns to 500 us.",
        caution = "Disabling power-efficient workqueues and keeping a 467 MHz GPU floor uses more idle power when not actively running iDroid or VMs. Toggle it off for daily standby battery life.",
    )

    val vmEmulationBoost = SettingTip(
        title = "VM & emulation mode (KVM)",
        description = "Optimizes Android & kernel runtime for KVM/QEMU virtual machines, chroots, and containers: disables Android's phantom process killer, raises vm.max_map_count to 524,288, enables THP madvise (2 MB hugepages for guest RAM), sets 500 us schedutil up-ramp, raises the Mali GPU floor, and sets kvm.halt_poll_ns to 500 us for low vCPU wakeup latency.",
        caution = "Disabling power-efficient workqueues and raising the GPU floor uses slightly more idle power when not running VMs or heavy emulation. Toggle it off for standby battery life.",
    )

    val displayPanel = SettingTip(
        title = "Display & panel controls",
        description = "Controls hardware display features exposed by the panel driver (such as High Brightness Mode, OLED Automatic Current Limit power saving, minimum LTPO refresh rate floor, and smooth dimming) plus Android refresh rate and animation scale overrides.",
        caution = "Forcing High Brightness Mode indoors heats up the OLED panel and accelerates burn-in. Leave HBM on Off unless outdoors.",
    )

    val ksm = SettingTip(
        title = "Kernel Samepage Merging (KSM)",
        description = "Scans memory for identical pages (common in VMs, containers, and multiple browser tabs) and merges them copy-on-write to save physical RAM.",
        caution = "Scanning too many pages or too frequently wakes CPU cores in the background. Keep sleep_millisecs >= 200 ms on battery.",
    )

    val uclamp = SettingTip(
        title = "Scheduler utilization clamping (UCLAMP)",
        description = "Sets global minimum/maximum CPU capacity hints (0–1024) for tasks. Raising uclamp_min makes UI animations feel snappier at the cost of higher idle power; lowering uclamp_max caps peak boost.",
        caution = "Keep uclamp_min at 0 and uclamp_max at 1024 for normal daily battery life.",
    )

    val devfreqBuses = SettingTip(
        title = "SoC buses & devfreq",
        description = "Dynamic frequency scaling domains for memory bus (MIF), SoC interconnect (INT), display pipeline (DISP), Edge TPU, and caches. Raising min frequency reduces latency spikes during heavy gaming or camera use.",
        caution = "Locking memory or interconnect buses high increases idle battery drain and SoC heat.",
    )

    val kernelMisc = SettingTip(
        title = "Kernel misc & wakelocks",
        description = "Additional kernel switches: Dynamic FSync defers flush calls while screen is on, printk controls kernel log verbosity, entropy thresholds tune the RNG pool, and wakeup toggles suppress noisy kernel wakelocks.",
        caution = "Disabling FSync risks filesystem corruption on sudden reboot or kernel panic. Only disable wakelocks you recognize.",
    )

    val processMonitor = SettingTip(
        title = "Process watcher & RAM cleaner",
        description = "Live per-process CPU, memory (RSS), storage I/O (read/write KB/s), and Pixel Mali GPU usage (per UID). Only samples while this screen is open so it uses zero background battery.",
    )
}
