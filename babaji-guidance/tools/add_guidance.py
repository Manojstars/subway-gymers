#!/usr/bin/env python3
"""Append a new guidance to the Babaji Guidance library.

Usage:
    python3 tools/add_guidance.py --category Peace --text "Be still..."
    python3 tools/add_guidance.py --file new_guidance.json   # {"category": "...", "text": "..."}
    echo '{"category":"Love","text":"..."}' | python3 tools/add_guidance.py --stdin

What it does:
  * Validates the category against the allowed set and the text length.
  * Assigns the next sequential id and today's date (Asia/Kolkata) as dateAdded.
  * Appends the entry to guidance-data.js (window.GUIDANCE_DATA) and bumps
    window.GUIDANCE_VERSION by 1.
  * Prints the new entry as JSON on stdout (handy for job logs).

The data file stays plain JSON-in-JS, so no app code ever changes when the
library grows. Run from the app root (or pass --data /path/to/guidance-data.js).
"""

import argparse
import json
import re
import sys
from datetime import datetime
from pathlib import Path
from zoneinfo import ZoneInfo

CATEGORIES = ["Peace", "Courage", "Love", "Meditation", "Surrender", "Strength", "Gratitude"]
MIN_LEN, MAX_LEN = 60, 600  # a guidance is 2-5 serene sentences

VERSION_RE = re.compile(r"window\.GUIDANCE_VERSION\s*=\s*(\d+)\s*;")
ARRAY_RE = re.compile(r"window\.GUIDANCE_DATA\s*=\s*(\[.*\])\s*;\s*$", re.DOTALL)


def load_data(path: Path):
    raw = path.read_text(encoding="utf-8")
    vm = VERSION_RE.search(raw)
    am = ARRAY_RE.search(raw)
    if not vm or not am:
        sys.exit(f"error: {path} does not look like a guidance-data.js file")
    return raw, int(vm.group(1)), json.loads(am.group(1))


def main() -> int:
    ap = argparse.ArgumentParser(description="Append a guidance to guidance-data.js")
    ap.add_argument("--category")
    ap.add_argument("--text")
    ap.add_argument("--file", help="JSON file with {category, text}")
    ap.add_argument("--stdin", action="store_true", help="read {category, text} JSON from stdin")
    ap.add_argument("--data", default=str(Path(__file__).resolve().parent.parent / "guidance-data.js"),
                    help="path to guidance-data.js")
    args = ap.parse_args()

    if args.file:
        payload = json.loads(Path(args.file).read_text(encoding="utf-8"))
    elif args.stdin:
        payload = json.loads(sys.stdin.read())
    elif args.category and args.text:
        payload = {"category": args.category, "text": args.text}
    else:
        ap.error("provide --category + --text, or --file, or --stdin")

    category = str(payload.get("category", "")).strip()
    text = " ".join(str(payload.get("text", "")).split())  # normalise whitespace
    if category not in CATEGORIES:
        sys.exit(f"error: category must be one of {CATEGORIES}, got {category!r}")
    if not (MIN_LEN <= len(text) <= MAX_LEN):
        sys.exit(f"error: text must be {MIN_LEN}-{MAX_LEN} characters, got {len(text)}")

    path = Path(args.data)
    raw, version, entries = load_data(path)
    if any(e["text"].lower() == text.lower() for e in entries):
        sys.exit("error: this guidance text already exists in the library")

    entry = {
        "id": max((e["id"] for e in entries), default=0) + 1,
        "category": category,
        "text": text,
        "dateAdded": datetime.now(ZoneInfo("Asia/Kolkata")).strftime("%Y-%m-%d"),
    }
    entries.append(entry)

    header = raw[: raw.index("window.GUIDANCE_VERSION")]
    body = ",\n".join(
        "  " + json.dumps(e, ensure_ascii=False) for e in entries
    )
    new_raw = (
        f"{header}window.GUIDANCE_VERSION = {version + 1};\n"
        f"window.GUIDANCE_DATA = [\n{body}\n];\n"
    )
    path.write_text(new_raw, encoding="utf-8")
    print(json.dumps({"added": entry, "version": version + 1, "total": len(entries)}, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
