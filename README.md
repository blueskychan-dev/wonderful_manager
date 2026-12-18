<div align="center">
  <img src="docs/assets/logo.svg" alt="Wonderful Kernel Manager logo" width="96" height="96" />
  <h1>Wonderful Kernel Manager</h1>
  <p>Android kernel manager, hardware telemetry viewer, and AnyKernel3 flasher written in Kotlin and Jetpack Compose.</p>
  <p>
    <a href="https://github.com/wonderful-mobile/wonderful_manager/releases"><img src="https://img.shields.io/badge/version-1.0.0--alpha.3-orange" alt="Version 1.0.0-alpha.3" /></a>
    <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84" alt="Android 10+" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-blue" alt="License GPL-3.0" /></a>
  </p>
</div>

Built primarily for **Wonderful Kernel** on Google Pixel 9 series (`zumapro` / Tensor G4) and Samsung Exynos 9810 (`crownlte`, `star2lte`, `starlte`), and also works on **rooted stock and third-party Android kernels** (Qualcomm Snapdragon / Adreno, MediaTek, and generic ARM64) as well as read-only on non-rooted devices.

> **Pre-1.0 status:** Releases use `1.0.0-alpha.x` (then `1.0.0-beta.x`) until `1.0.0` stabilizes. Existing installs from earlier builds upgrade in place.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/assets/overview-pixel.png" alt="Overview on Pixel 9 Pro XL" width="210" /></td>
    <td align="center"><img src="docs/assets/overview-exynos.png" alt="Overview on Galaxy Note 9" width="210" /></td>
    <td align="center"><img src="docs/assets/tune-compute.png" alt="Compute, profiles, and thermals" width="210" /></td>
    <td align="center"><img src="docs/assets/tune-devfreq.png" alt="SoC devfreq buses" width="210" /></td>
  </tr>
  <tr>
    <td align="center"><sub>Overview (Pixel 9 Pro XL / Tensor G4)</sub></td>
    <td align="center"><sub>Overview (Galaxy Note 9 / Exynos 9810)</sub></td>
    <td align="center"><sub>Compute, Profiles & Thermals</sub></td>
    <td align="center"><sub>SoC Buses & Devfreq</sub></td>
  </tr>
</table>

## Support Matrix

| Area | Wonderful Kernel (Tensor G4 / Exynos 9810) | Rooted Stock / Third-Party Kernel | Non-Rooted |
| --- | --- | --- | --- |
| CPU clusters, governors, `walt` / `schedutil` rate limits, `sched_bore` & Time-in-State | Full | Full | Read-only (where readable) |
| GPU clocks, governor & DVFS | Pixel Mali / Exynos Mali | Adreno KGSL (throttling, boost, `default_pwrlevel`, force clk/bus) & generic devfreq | — |
| SoC devfreq buses (MIF, DSU, INT, LLCC) | Full | Where exposed | — |
| Quick profiles, Per-App Profiles & Quick Settings tiles | Full | Full | — |
| Audited Script Modules (Git/raw URL sync, `.sh`, raw text) & shared JSON profiles | Full | Full | Review only |
| Memory, ZRAM resize/algorithm, MGLRU, I/O, TCP BBR, Wakeup Sources & Kernel Logs | Full | Full | Read-only |
| Charging controls | Hardware bypass, wattage/voltage/stop limits | Writable stock `input_suspend`, `batt_slate_mode`, `charging_enabled`, `constant_charge_current_max` | Telemetry only |
| Voltage margins & live ASV/ECT FV tables | Supercall / Exynos `percent_margin` | Hidden when unsupported | — |
| Kernel identity & P-256 signature verification | Root-only supercall (`docs/BUILD_INFO.md`) | Standard `uname` / `/proc/version` | Standard `uname` |
| Pixel boot-only pKVM (`nVHE`) toggle | Bundled `magiskboot` (Tensor) | Hidden | — |
| AnyKernel3 `.zip` flasher (Active & Inactive A/B After-OTA slot) & Apply on Boot | Full | Full | — |
| Device, battery health, UFS wear & live monitor | Full | Full | Basic Android APIs |

## Key Capabilities

- **Low-overhead telemetry:** polls sysfs and `/proc` in a single persistent root shell session without per-node process forks.
- **VM & emulation mode:** disables Android's phantom process killer, raises `vm.max_map_count` to `524288`, enables THP `madvise`, tunes `kvm.halt_poll_ns`, sets fast `500 us` `walt`/`schedutil` up-ramp, and raises Mali or Adreno KGSL GPU floors for `iDroid`, AVF/crosvm, and QEMU.
- **Audited Script Modules & Shared Profiles:** load shell tweak scripts or shared JSON profiles from GitHub/GitLab/raw HTTPS URLs, local files, or raw text. A built-in static security auditor flags destructive disk commands, remote code execution, obfuscation, data access, SELinux/package tampering, and external boot hooks with line numbers, verifies SHA-256 on sync/boot, and always shows source and root warnings before execution.
- **Per-App Profiles & Quick Settings tiles:** automatically switch profiles, `VM & emulation mode`, or bypass charging per foreground app (pausing while the screen is off), plus Quick Settings tiles for Bypass Charging, VM/iDroid Mode, and Profile cycling.
- **Diagnostics & Updater:** live CPU Time-in-State & Deep Sleep breakdown with resettable timer, kernel Wakeup Sources monitor, tabbed `dmesg` / `pstore` / `logcat` viewer, and in-app GitHub Releases + SHA-256 verified JSON kernel manifest updater.
- **Self-contained tooling:** bundles static PIE `libwonderful_ctl.so` (Linux 4.9+ compatible) and arm64 `magiskboot` for AnyKernel3 flashing and boot-only pKVM switching.
- **Signed build metadata:** verifies maintainer ECDSA P-256 signatures from Wonderful Kernel's root-only `prctl` supercall; see [docs/BUILD_INFO.md](docs/BUILD_INFO.md) for the format and signing script.

## Building

Requires JDK 17+ and Android SDK (`compileSdk 34`, `buildTools 34.0.0`).

```bash
# Standard Gradle build
./gradlew assembleRelease

# On NixOS (provides JDK and FHS environment via shell.nix)
nix-shell --run '$WONDERFUL_MGR_FHS -c "./gradlew assembleRelease"'
```

To rebuild the native `libwonderful_ctl.so` helper, see [native/](native/).

## Credits

Created and maintained by **[Phapoom Saksri (@blueskychan-dev)](https://github.com/blueskychan-dev)**.

Related kernel repositories:
- [wonderful-mobile/android_kernel_google_zumapro](https://github.com/wonderful-mobile/android_kernel_google_zumapro) — Wonderful Kernel for Pixel 9 series (`zumapro`)
- [wonderful-mobile/android_kernel_samsung_exynos9810](https://github.com/wonderful-mobile/android_kernel_samsung_exynos9810) — Wonderful Kernel for Galaxy S9 / S9+ / Note 9 (`exynos9810`)
- [wonderful-mobile/android_kernel_samsung_a23xq](https://github.com/wonderful-mobile/android_kernel_samsung_a23xq) — Wonderful Kernel for Galaxy A23 5G (`a23xq`)

Upstream projects and contributors whose work this app integrates with or builds upon:
- **[Sultan Alsawaf (kerneltoast)](https://github.com/kerneltoast/android_kernel_google_tensynos)** — Tensynos kernel optimizations and CASS scheduler
- **[Ante0](https://github.com/Ante0/android_kernel_google_tensynos)** — Android 17 CP4A-LTS tensynos rebase and Pixel tooling
- **[KernelSU-Next (rifsxd)](https://github.com/KernelSU-Next/KernelSU-Next)** — Kernel-based root framework, UAPI, and icons
- **[weishu (tiann)](https://github.com/tiann/iDroid)** — KernelSU and iDroid native iOS compatibility layer
- **[simonpunk](https://gitlab.com/simonpunk/susfs4ksu)** — SUSFS root and mount hiding subsystem
- **[maxsteeel](https://github.com/maxsteeel/nomount)** — NoMount VFS path redirection
- **[ravindu644](https://github.com/ravindu644/Droidspaces-OSS)** — Droidspaces Linux container runtime
- **[Google BBR Team](https://github.com/google/bbr)** — BBRv3 congestion control and TCP PLB
- **[osm0sis](https://github.com/osm0sis/AnyKernel3)** & **[topjohnwu](https://github.com/topjohnwu/Magisk)** — AnyKernel3 installer format and `magiskboot`

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
