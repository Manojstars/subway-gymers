#!/usr/bin/env bash
# Decodes the base64-encoded binary assets (artwork, silhouette masks, bell
# sounds) into their real locations under app/src/main/res/.
#
# Why: the GitHub snapshot push used for this project is text-only, so the
# repo carries the binaries as .b64 text under app/artwork-b64/. The CI
# workflow runs this script before Gradle; run it once locally too after a
# fresh clone. The decoded files are build inputs, not source — they are
# excluded from snapshot pushes (see PUSHING.md).
set -euo pipefail
cd "$(dirname "$0")/.."
SRC="app/artwork-b64"
OUT="app/src/main/res"
mkdir -p "$OUT/drawable-nodpi" "$OUT/raw" "$OUT/font" "$OUT/xml" "$OUT/drawable" \
  "$OUT/mipmap-mdpi" "$OUT/mipmap-hdpi" "$OUT/mipmap-xhdpi" "$OUT/mipmap-xxhdpi" "$OUT/mipmap-xxxhdpi"
for f in "$SRC"/*.b64; do
  name="$(basename "$f" .b64)"          # e.g. drawable-nodpi__art_front.webp
  dir="${name%%__*}"; file="${name#*__}"
  if ls "$f".part* >/dev/null 2>&1; then
    cat "$f".part* | base64 -d > "$OUT/$dir/$file"
  else
    base64 -d "$f" > "$OUT/$dir/$file"
  fi
  echo "decoded $OUT/$dir/$file"
done
# Oversized assets ship as <name>.b64.partNN chunks (connector per-file limit);
# reassemble any whose whole .b64 file is absent.
for p in "$SRC"/*.b64.part01; do
  [ -e "$p" ] || continue
  base="${p%.part01}"
  [ -f "$base" ] && continue
  name="$(basename "$base" .b64)"
  dir="${name%%__*}"; file="${name#*__}"
  cat "$base".part* | base64 -d > "$OUT/$dir/$file"
  echo "decoded (parts) $OUT/$dir/$file"
done
# Integrity gate (audit M7): every decoded asset must match the
# committed SHA-256 manifest, or the build fails here rather than
# silently shipping corrupted artwork/audio from a partial push.
# Regenerate after changing any asset:
#   (cd app/src/main/res && sha256sum <files>) — see BUILD-STATUS.md.
MANIFEST="$SRC/checksums.sha256"
if [ ! -f "$MANIFEST" ]; then
  echo "ERROR: $MANIFEST missing — refusing to decode unverified assets" >&2
  exit 1
fi
echo "verifying decoded assets against $MANIFEST"
(cd "$OUT" && sha256sum --check --quiet "$OLDPWD/$MANIFEST") || {
  echo "ERROR: decoded asset checksum mismatch — aborting build" >&2
  exit 1
}
echo "all decoded assets verified"
