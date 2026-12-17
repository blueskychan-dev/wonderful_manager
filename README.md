# Wonderful Manager

Kernel manager built in Kotlin + Jetpack Compose (Material 3 / Material You) for Wonderful Kernel on Google Pixel 9 series (`zumapro` / Tensor G4) and Samsung Exynos 9810 (`crownlte`, `star2lte`, `starlte`), with generic Android fallback.

## Features

- **Overview**: live CPU cluster and GPU frequency bars, RAM/ZRAM/battery telemetry, KernelSU-Next / SUSFS / Droidspaces / MGLRU / BBRv3 detection, and one-tap profiles (`Balanced`, `Battery`, `Performance`, `Gaming`).
- **Compute**: per-cluster CPU min/max frequency, governor, `schedutil` rate limit, power-efficient workqueues, and Pixel/Exynos Mali GPU frequency, governor, and capacity headroom.
- **Voltage (UV / ECT Inspector)**: per-domain ACPM voltage margin sliders in `6.25 mV` steps (`-100 mV` to `+50 mV`) for `/sys/kernel/wonderful/volt_margin/*` (Pixel Tensor G4) and `/sys/power/percent_margin/*` (Exynos 9810), plus a live ECT / SRAM FV table inspector (`/sys/kernel/wonderful/fv_tables/*`).
- **Power**: hardware bypass charging (`/sys/devices/platform/google,charger/bypass_charging`), charge stop/start level limits, thermal zones, and BCL mitigation counters.
- **System & Apply on Boot**: live ZRAM compression algorithm switching (`lz4` / `zstd` / `lzo-rle`), MGLRU, `vm.swappiness`, I/O scheduler & read-ahead, TCP congestion (`bbr` / `cubic`) & default qdisc (`fq` / `fq_codel`), and Android 14–17 compliant Apply on Boot with a separate boot-loop guard for voltage margins.

## Building

```bash
# On NixOS (auto-provides JDK 17 and FHS libs):
nix-shell --run '$WONDERFUL_MGR_FHS -c "./gradlew assembleDebug"'

# Or on any system with JDK 17 and ANDROID_HOME set:
./gradlew assembleDebug
```
