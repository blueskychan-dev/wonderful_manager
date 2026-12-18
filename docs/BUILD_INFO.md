# Wonderful Kernel build info contract

Wonderful Kernel Manager shows a kernel's version, release channel, developer,
and signature status when the build publishes them. To avoid exposing
custom-kernel markers to unprivileged apps, Wonderful Kernel embeds `build_info`
in kernel `.rodata` and exposes it **only** to `UID 0 + CAP_SYS_ADMIN` via
`prctl(0x574E4446, 1, buf, len, 0)` (non-root callers get `-EINVAL` and see zero
`/sys` or `/proc` files).

The app queries sources in this order:

1. Root-only kernel supercall (`libwonderful_ctl.so build-info`)
2. `/data/adb/wonderful/build_info`
3. `/sys/kernel/wonderful/build_info`
4. `/proc/wonderful/build_info`

## Format

One `key=value` per line. `#` starts a comment. Values may be wrapped in double
quotes. Keys are case-insensitive.

```ini
version=2.5.0
channel=experimental    # stable | beta | alpha | experimental | nightly
developer=Phapoom Saksri
github=blueskychan-dev
build_date=2026-12-17 22:08 +0700
commit=da67ebab
variant=KSUN-SUSFS-NM-KVM
device=zumapro
url=https://miyabi.mindhas403.dev/files/
key_id=blueskychan-dev
signature=<base64-der-ecdsa-p256>
```

| Key          | Shown as        | Notes                                               |
|--------------|-----------------|-----------------------------------------------------|
| `version`    | Version         | Leading digits get a `v` prefix                     |
| `channel`    | Channel badge   | `rc` → Beta, `exp`/`testing` → Experimental         |
| `developer`  | Built by        | Falls back to `user@host` from `/proc/version`      |
| `github`     | Profile link    | Also inferred from `developer=Name (handle)`        |
| `build_date` | Build date      | Falls back to uname date                            |
| `commit`     | Commit          | Short git hash                                      |
| `variant`    | Variant         | e.g. `KSUN-SUSFS-NM-KVM`                            |
| `device`     | Target          | e.g. `zumapro`, `crownlte`                          |
| `url`        | Downloads link  | Shown inside the Kernel updater dialog              |
| `key_id`     | Maintainer key  | Matches an entry in `TrustedMaintainers`            |
| `signature`  | Signature badge | Base64 DER `SHA256withECDSA` over canonical payload |

Note: `notes` is ignored in the UI so raw text dumps don't appear on the card;
the Features dialog reads live device and kernel capabilities directly.

## Signing a build

The verified checkmark is shown only when `signature` verifies against a pinned
P-256 (`prime256v1`) public key in `TrustedMaintainers` (`WonderfulBuildInfo.kt`).

Canonical payload = sorted `key=value\n` lines for whichever of these keys are
present: `build_date`, `channel`, `commit`, `developer`, `device`, `github`,
`variant`, `version`.

```bash
# 1. Generate a P-256 keypair once (keep wonderful.key private!)
openssl ecparam -name prime256v1 -genkey -noout -out wonderful.key
openssl pkey -in wonderful.key -pubout -outform DER | base64 -w0

# 2. Paste the Base64 SPKI string into TrustedMaintainers in WonderfulBuildInfo.kt

# 3. Sign a build_info file (appends key_id + signature)
./scripts/sign_build_info.sh wonderful.key blueskychan-dev build_info
```
