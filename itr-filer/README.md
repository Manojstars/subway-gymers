# ITRTAX.AI — ITR Filer (static demo)

A static, restyled copy of the **itr-filer** demo dashboard from the open-source
[abhiemj/Skills](https://github.com/abhiemj/Skills) repository (the "Atlas AI"
Claude Code skill for Indian ITR-1/ITR-2 filing).

**Live:** https://manojstars.github.io/itr-filer/

## What this is

The original skill serves `ui/dashboard.html` from a local Python server
(`scripts/dashboard.py`) backed by live work files. This copy freezes the
skill's built-in **sample-data demo** (`tests/make_demo.py`) into static files
so it can be hosted on GitHub Pages:

- `index.html` — the dashboard, restyled with a dark "deep navy + gold"
  premium theme (layout, steps, wording and demo flow unchanged).
- `state.json` — the exact `/api/state` payload the dashboard renders
  (sample profile: salary ₹15,00,000, AY 2026-27, ITR-1, new regime).
- `screens.js` — the 15 official ITR-1 user-manual portal frames from
  `tests/demo-assets/portal/`, embedded as JPEG data URIs.

Press **● Live demo** on the page to replay the full run: documents being
read, the Form 16 vs AIS vs 26AS mismatch check, old vs new regime
calculation, the portal steps, and the hand-off screen where ITRTAX.AI stops
and the user submits.

## Credit & disclaimer

All instructional content, demo data and portal frames come from the original
project by **abhiemj** — see https://github.com/abhiemj/Skills/tree/main/itr-filer
(portal frames: official ITR-1 user manual, incometax.gov.in).
This is a preparation/demo assistant, **not tax advice** and not a substitute
for a chartered accountant. Sample data only; nothing here is a real return.
