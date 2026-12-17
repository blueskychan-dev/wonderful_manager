# Wonderful Kernel build info contract

Wonderful Kernel Manager shows a kernel's version, release channel and developer
when the build publishes them. To avoid exposing custom-kernel markers to
unprivileged apps (anti-cheat / Play Integrity / root detectors), Wonderful
Kernel embeds `build_info` in kernel `.rodata` and exposes it **only** to
`UID 0 + CAP_SYS_ADMIN` via the `prctl(0x574E4446, 1, buf, len, 0)` supercall
(non-root callers get standard `-EINVAL` and see zero `/sys` or `/proc` files).

The app queries sources in this order and uses the first that succeeds:

1. **Root-only kernel supercall** (`prctl(0x574E4446, WONDERFUL_CMD_BUILD_INFO, ...)` via `libwonderful_ctl.so`)
2. `/data/adb/wonderful/build_info` (root-only fallback written by a module/flasher)
3. `/sys/kernel/wonderful/build_info` (legacy fallback)
4. `/proc/wonderful/build_info` (legacy fallback)

## Format

One `key=value` per line. `#` starts a comment. Values may be wrapped in double
quotes. Keys are case-insensitive. Unknown keys still show up in the app's
Device › Kernel build card.

```ini
version=2.3.0
channel=stable          # stable | beta | alpha | experimental | nightly
developer=mindhas403
build_date=2026-12-17 14:20 +07
commit=5d38f90d
variant=KSUN-SUSFS-NM-KVM
device=zumapro
notes=First KVM-enabled build.
url=https://miyabi.mindhas403.dev/files/
```

| Key          | Shown as        | Notes                                        |
|--------------|-----------------|----------------------------------------------|
| `version`    | Version         | A leading digit gets a `v` prefix in the UI  |
| `channel`    | Channel badge   | `rc` → Beta, `exp`/`testing` → Experimental  |
| `developer`  | Built by        | Falls back to `user@host` from /proc/version |
| `build_date` | Build date      | Free-form; falls back to the uname date      |
| `commit`     | Commit          |                                              |
| `variant`    | Variant         |                                              |
| `device`     | Target          |                                              |
| `notes`      | Paragraph text  |                                              |
| `url`        | (reserved)      |                                              |

The file should be world-readable (0444) so the app can read it without root.
The `/data/adb` path needs root.
