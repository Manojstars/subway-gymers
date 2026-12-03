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
- Soft Web-Audio phase chimes, pause/resume, session timers, caution gates,
  full-moon banner for Antar Naad, offline support after first load.

## Run locally

```bash
cd kriya-breathing-app
python3 -m http.server 8765
# open http://localhost:8765
```

Static files only — no build step. Artwork is embedded as base64 in
`assets-data.js` (generated illustrations, consistent figure) so the whole app
is self-contained and cacheable.

## Going native later

This PWA is the single codebase. When store listings are wanted, wrap it with
**Capacitor** (`npx @capacitor/cli init`) to produce Android (Play Store) and
iOS (App Store) builds from these same files — no rewrite needed.
