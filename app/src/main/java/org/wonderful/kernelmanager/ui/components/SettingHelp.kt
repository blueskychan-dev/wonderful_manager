package org.wonderful.kernelmanager.ui.components

data class SettingTip(
    val title: String,
    val description: String,
    val caution: String? = null,
)

object SettingTips {
    val profiles = SettingTip(
        title = "Tuning Profiles",
        description = "Sets CPU/GPU clock bounds, schedutil rates, bus floors, thermal mode, and TCP congestion together. Voltage margins are not changed.",
        caution = "Gaming & VM relaxes skin throttling and raises minimum clocks, increasing heat and battery use.",
    )

    val thermalControl = SettingTip(
        title = "Thermal Throttling",
        description = "Adjusts thermal throttling while keeping Pixel's thermal HAL running (so Camera and Face Unlock stay working). Relaxed turns on the game skin profile; Bypass Soft zeroes soft cooling caps. On Exynos, adjusts TMU/IPA passive trips.",
        caution = "Use Bypass Soft only for short benchmarks or with a cooler. Hardware emergency trips stay active, and mode resets to Stock on reboot.",
    )

    val kernelFeatures = SettingTip(
        title = "Kernel Features",
        description = "Lists root managers and kernel features actually detected on this device.",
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
        title = "GPU Frequency & DVFS",
        description = "Tunes GPU min/max clocks and governor across Qualcomm Adreno (KGSL devfreq, throttling, boost), Pixel/Exynos Mali (DVFS poll period, shader power-off timeout), and generic devfreq GPUs.",
        caution = "Locking high minimum clocks continuously increases SoC heat and battery drain.",
    )

    val voltageMargins = SettingTip(
        title = "ACPM Voltage Margins & ASV FV Tables",
        description = "Applies per-domain voltage offsets in 6.25 mV steps on unlocked Exynos/dev-fused Tensor ACPM firmware, and reads live factory ASV / ECT frequency-voltage tables via Wonderful Kernel's root-only supercall. On production Tensor G4 silicon, ACPM firmware rejects margin writes (rej-margin-cmd) and write-protects APM SRAM, so FV tables remain read-only.",
        caution = "On devices where ACPM accepts voltage writes (such as Exynos 9810), aggressive undervolting can cause freezes or reboots. Step down slowly (-12.5 mV at a time) and stress-test before enabling Apply UV on Boot.",
    )

    val odpmRails = SettingTip(
        title = "Hardware Power Rails (ODPM)",
        description = "Reads Tensor's on-device PMIC energy accumulators (s2mpg14/s2mpg15 IIO sensors) to measure real-time milliwatts on CPU Prime/Mid/Little, Mali GPU, DDR+MIF memory, TPU, Display, Modem, and Wi-Fi rails. Great for verifying real power savings from undervolting.",
    )

    val bypassCharging = SettingTip(
        title = "Bypass Charging",
        description = "Sets charging current to 0 mA so USB power runs the phone directly without charging the battery. Lowers heat while plugged in.",
        caution = "Turn off when you want to charge normally. Staying at one charge level for days can slightly drift battery percentage readings.",
    )

    val chargeStopLevel = SettingTip(
        title = "Charge Stop Level",
        description = "Stops charging at the selected percentage (50–100%) and resumes 5% below it.",
        caution = "Requires charger sysfs support. Set back to 100% when you need full capacity.",
    )

    val chargePowerLimit = SettingTip(
        title = "Charging Speed Limit",
        description = "Caps charging current on buck and USB-PD PPS direct charge. Lower wattage reduces heat and battery wear.",
        caution = "Cannot exceed what the charger or thermal daemon allows. 0 restores stock speed.",
    )

    val chargeVoltageLimit = SettingTip(
        title = "Max Charge Voltage (mV)",
        description = "Caps the battery float voltage below stock (~4450 mV) to reduce wear.",
        caution = "Below 4000 mV reduces usable capacity until reset to Stock (0).",
    )

    val batteryHealth = SettingTip(
        title = "Battery Health Telemetry",
        description = "Reads fuel-gauge cycle count, factory design capacity vs. current full-charge capacity, manufacturing date, and internal resistance directly from power_supply / maxfg sysfs.",
    )

    val ufsHealth = SettingTip(
        title = "UFS Storage Health",
        description = "Queries the UFS controller health descriptor: Life Time Estimation A/B (flash NAND wear in 10% buckets) and Pre-EOL Info (remaining reserved spare blocks).",
        caution = "Pre-EOL 'Warning' or 'Urgent' indicates the flash chip is running low on spare blocks. Back up important data promptly.",
    )

    val bclCounters = SettingTip(
        title = "BCL Mitigation Counters",
        description = "Tracks Battery Current Limiter hardware events (vdroop, batoilo, and CPU/GPU/TPU over-current protection trips) that briefly throttle clocks to prevent brownouts.",
    )

    val zramAlgo = SettingTip(
        title = "ZRAM Compression Algorithm",
        description = "Changes how swapped memory pages are compressed in RAM. lz4/lzo-rle are fastest with lowest CPU overhead; zstd achieves higher compression ratios so more apps stay resident in memory.",
        caution = "Switching algorithms performs a live swapoff, reset, and swapon. It briefly pauses while swapped pages are moved back to RAM, so avoid switching when free RAM is critically low.",
    )

    val mglru = SettingTip(
        title = "Multi-Gen LRU (MGLRU)",
        description = "Tracks memory page generations for reclaim, reducing app reloads and kswapd stutter under memory pressure.",
        caution = "Recommended ON (7).",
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
        caution = "Never blindly apply voltage margins exported from another device or even another unit of the same model, as silicon voltage tolerances vary per chip.",
    )

    val kernelFlasher = SettingTip(
        title = "AnyKernel3 Kernel Flasher (A/B & After OTA)",
        description = "Flashes standard AnyKernel3 (.zip) kernel packages directly from Android using root without custom recovery. On A/B devices you can target either the active slot or the inactive slot right after an OTA finishes installing (before rebooting) to keep Wonderful Kernel and built-in root without a PC or fastboot. On Pixel 9 series with Wonderful Kernel, only boot and vendor_kernel_boot are patched so dm-verity and user data stay intact.",
        caution = "Always verify the archive matches your device codename and the target slot's Android/vendor version, and back up the target slot's boot partitions first.",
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
        description = "Optimizes Android & kernel runtime for tiann/iDroid and AVF/KVM/QEMU VMs: disables the phantom process killer (essential for 150+ iDroid child processes), raises vm.max_map_count to 524,288, enables THP madvise (2 MB hugepages), raises the GPU frequency floor (Mali DVFS 8 ms poll / 467 MHz on Pixel, or Adreno KGSL floor + throttling off on Snapdragon), sets 500 us walt/schedutil ramp, and sets kvm.halt_poll_ns to 500 us.",
        caution = "Disabling power-efficient workqueues and holding a higher GPU floor uses more idle power when not actively running iDroid or VMs. Toggle it off for daily standby battery life.",
    )

    val vmEmulationBoost = SettingTip(
        title = "VM & emulation mode (KVM)",
        description = "Optimizes Android & kernel runtime for KVM/QEMU virtual machines, chroots, and containers: disables Android's phantom process killer, raises vm.max_map_count to 524,288, enables THP madvise (2 MB hugepages for guest RAM), sets 500 us walt/schedutil up-ramp, raises the GPU floor, and sets kvm.halt_poll_ns to 500 us for low vCPU wakeup latency.",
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
