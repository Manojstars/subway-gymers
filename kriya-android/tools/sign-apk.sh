#!/usr/bin/env bash
# Signs an unsigned release APK with the Kriya Breathing release keystore.
# Usage: tools/sign-apk.sh <unsigned.apk> <output.apk>
set -euo pipefail
cd "$(dirname "$0")/.."
IN="${1:?usage: sign-apk.sh <unsigned.apk> <output.apk>}"
OUT="${2:?usage: sign-apk.sh <unsigned.apk> <output.apk>}"
export JAVA_HOME="${JAVA_HOME:-$HOME/workspace/android-toolchain/jdk}"
BT="$HOME/workspace/android-toolchain/sdk/build-tools/36.0.0"
# Password lives OUTSIDE the project folder (never beside the keystore,
# never in git). Override with KRIYA_KEYSTORE_PASSWORD_FILE if needed.
PW_FILE="${KRIYA_KEYSTORE_PASSWORD_FILE:-$HOME/.local/share/kriya-breathing/keystore-password.txt}"
PW="$(cat "$PW_FILE")"
TMP="$(mktemp -d)"
"$BT/zipalign" -f -p 4 "$IN" "$TMP/aligned.apk"
"$BT/apksigner" sign \
  --ks kriya-breathing-release.keystore \
  --ks-pass "pass:$PW" --key-pass "pass:$PW" \
  --out "$OUT" "$TMP/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT"
"$BT/aapt" dump badging "$OUT" | head -4
rm -rf "$TMP"
echo "Signed: $OUT"
