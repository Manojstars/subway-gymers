# Kriya Breathing

A golden, cream-and-gold guided breathing app for Kriya techniques — built as a
single installable **PWA** (one codebase for Android, iOS and Web).

**Live:** https://manojstars.github.io/subway-gymers/kriya-breathing/

## What's inside

- **8 guided practices**, each with its own animated visual guide synced to the
  real breath pattern (timings from `KRIYA-RESEARCH.md`):
  Sitali · Segmented Breath 4:4 · 8 Stroke Breath · Antar Naad · Sat Kriya ·
  One-Minute Breath · Breath of Fire (caution-gated) · Hong-Sau (calibrates to
  your own natural breath).
- **5 "Learn from a teacher" entries** (Aum, Kriya Pranayama, Mahamudra, Navi
  Kriya, Jyoti Mudra) — initiation-only techniques of the Yogananda path,
  presented respectfully as information, never as guided steps.
- Caution gates, full-moon banner for Antar Naad, offline support after first
  load, and a practice journey kept privately on-device (IndexedDB).

## The interactive upgrade (U1–U7)

Sessions are no longer photographs with effects pasted over them. **Kriyaba is
now a rigged vector figure** (`rig.js`) who demonstrates each practice:

- **Living fill** — one eased breath clock drives a liquid-gold fill that rises
  inside his torso on the inhale and drains on the exhale (the reels' core
  visual), plus body-registered glow points at navel, heart and crown.
- **Real poses** — Sat Kriya is taught by a kneeling Rock Pose figure with arms
  overhead, navel flaring on SAT and fingertip light on NAAM; Antar Naad's
  hands physically travel navel → lotus-at-brow.
- **Instruments inside the scene** — the 8-stroke staircase floats above
  Kriyaba with a travelling orb playhead and a hairline to his crown; Sitali and
  One-Minute rings encircle him; Breath of Fire ripples leave his navel.
- **Particles with a source** — a canvas pool emits gold motes from the body
  itself: rising on the inhale, dispersing on the exhale, shedding from the
  crown near full fill.
- **Voice guidance** — spoken phase cues via the Web Speech API (device voice),
  so the practices work eyes-closed; bells remain underneath. A recorded voice
  track is a planned later step.
- **Immersive chrome** — session controls auto-fade; a gold hairline is the
  only progress mark. Locking the screen pauses the practice instead of
  silently completing it.
- Custom SVG icon set, self-hosted Poppins, `prefers-reduced-motion` support.

Photographic artwork remains where portraits belong: the Home hero, detail
banners and the completion medallion. Artwork is embedded as base64 in
`assets-data.js` (the push pipeline for this repo is text-only); sources live
in `assets-src/`. PNG app icons (`icon-192.png`, `icon-512.png`,
`apple-touch-icon.png`) are generated in the source tree but cannot ride the
text-only push yet — the manifest keeps the SVG icon until a binary-capable
publish route is used.

## Run locally

```bash
cd kriya-breathing-app
python3 -m http.server 8765
# open http://localhost:8765
```

Static files only — no build step. The teacher is **Kriyaba** (golden Babaji),
from the canonical artwork approved 2026-12-04.

## Going native later

This PWA is the single codebase. When store listings are wanted, wrap it with
**Capacitor** (`npx @capacitor/cli init`) to produce Android (Play Store) and
iOS (App Store) builds from these same files — no rewrite needed. Native is
also the route for background audio, haptics and push at full quality; the
visual upgrade did not require it.
