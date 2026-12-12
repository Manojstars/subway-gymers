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
mkdir -p "$OUT/drawable-nodpi" "$OUT/raw" "$OUT/font" "$OUT/xml" "$OUT/drawable"
for f in "$SRC"/*.b64; do
  name="$(basename "$f" .b64)"          # e.g. drawable-nodpi__art_front.webp
  dir="${name%%__*}"; file="${name#*__}"
  base64 -d "$f" > "$OUT/$dir/$file"
  echo "decoded $OUT/$dir/$file"
done
