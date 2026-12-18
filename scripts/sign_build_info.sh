#!/usr/bin/env bash
set -euo pipefail

if [ "$#" -ne 3 ]; then
    echo "usage: $0 <private-p256.pem> <key_id> <build_info_file>" >&2
    exit 1
fi

KEY="$1"
KEY_ID="$2"
FILE="$3"

SIGNED_KEYS="build_date channel commit developer device github variant version"

payload=$(python3 - "$FILE" <<'PY'
import sys
path = sys.argv[1]
kv = {}
with open(path, "r", encoding="utf-8") as f:
    for line in f:
        s = line.strip()
        if not s or s.startswith("#") or "=" not in s:
            continue
        k, v = s.split("=", 1)
        k = k.strip().lower()
        v = v.strip().strip('"')
        if v:
            kv[k] = v
for k in ("build_date", "channel", "commit", "developer", "device", "github", "variant", "version"):
    if k in kv:
        sys.stdout.write(f"{k}={kv[k]}\n")
PY
)

sig=$(printf '%s' "$payload" | openssl dgst -sha256 -sign "$KEY" | base64 -w0)

# Strip any existing key_id/signature lines and append fresh ones.
tmp=$(mktemp)
grep -vE '^[[:space:]]*(key_id|signature)[[:space:]]*=' "$FILE" > "$tmp" || true
printf 'key_id=%s\nsignature=%s\n' "$KEY_ID" "$sig" >> "$tmp"
mv "$tmp" "$FILE"
echo "Signed $FILE with key_id=$KEY_ID"
