# Babaji Guidance

A serene single-page web app where Mahavatar Babaji is always present and
*gives guidance* — as if the Master himself is speaking to the visitor.

**Live:** https://manojstars.github.io/subway-gymers/babaji-guidance/

## The Teachings (featured)

The home page leads with **Babaji Teaches — Deep Talks on Kriya**: long-form
spoken teachings (700–1,400 words, ≈5–10 minutes each) drawn from the Kriya
Knowledge Base (`~/workspace/kriya-knowledge-base/`), voiced per
`BABAJI-MASTER-PROMPT.md` / `BABAJI-PERSONA-SOURCE.md`. Doctrine is spoken as
the tradition's teaching; initiation-only techniques are spoken *about*,
never procedurally taught. Each talk opens on its own screen with the full
text and a **Listen** experience built for long form: Web Speech TTS speaks
paragraph by paragraph at the calm rate (0.82×), highlighting the current
paragraph, with play / pause / resume / stop and a progress bar. Wave 1
sample batch: *What Kriya Is*, *Prana and the Spine* (Foundations), and
*The Master Who Watches Over Kriya* (Meeting the Master).

## Experience

- **Babaji at the centre** — original golden artwork of the Master in lotus
  posture on a pure white background, gently "breathing" at the top of the page.
- **Today's Guidance** — on load, one guidance is shown, seeded by the IST
  calendar date: the same guidance all day, changing at midnight IST.
- **Receive Babaji's Guidance** — a button draws a fresh guidance, revealed
  gradually like spoken words, with a soft bell (Web Audio) on open.
- **Let Babaji Speak** — Web Speech text-to-speech reads the guidance aloud at
  a slow, calm rate (0.82×) with a low pitch; tap again to stop.
- **The Guidance Library** — every guidance, filterable by category
  (Peace, Courage, Love, Meditation, Surrender, Strength, Gratitude). Tapping
  any entry brings it into the speaking card above.

All guidance texts are **original writing in the spirit of Babaji's teachings**
— the footer says so plainly; the app never claims the Master literally
authored them.

## Files

| File | Purpose |
|---|---|
| `index.html` | Page, styles, layout (no build step) |
| `app.js` | Views/tabs, daily-seed logic, reveal animation, bell, speech, library, teachings player |
| `talks-data.js` | The Teachings: `window.TALKS_DATA` + `window.TALKS_VERSION` — `{id, series, title, minutes, script[]}` |
| `guidance-data.js` | The library: `window.GUIDANCE_DATA` + `window.GUIDANCE_VERSION` |
| `assets-data.js` | Hero artwork as a data URI (the push route is text-only) |
| `assets/babaji-hero.webp` | Source hero image (local reference; not served) |
| `tools/add_guidance.py` | Automation hook — appends a guidance, bumps version |

## Data schema

```json
{ "id": 33, "category": "Peace", "text": "…2–5 sentences…", "dateAdded": "2026-12-05" }
```

`guidance-data.js` is data only — app code never changes when the library grows.

## Automation — the daily guidance job

The app is built to be fed by a scheduled job (e.g. a Muse cron) that grows
the library by one guidance a day:

1. **Generate** — the job writes one new original guidance in Babaji's voice
   (rotating through the seven categories), as JSON:
   `{"category": "Courage", "text": "…"}`.
2. **Append** — run the hook (it validates category/length, rejects duplicates,
   assigns the next id and today's IST date, and bumps `GUIDANCE_VERSION`):

   ```bash
   python3 tools/add_guidance.py --file /path/to/new_guidance.json
   # or:  python3 tools/add_guidance.py --category Peace --text "…"
   # or:  cat new_guidance.json | python3 tools/add_guidance.py --stdin
   ```

3. **Push** — snapshot-push the app folder to `Manojstars/subway-gymers` under
   `babaji-guidance/` via the GitHub connector (`github push-files`), which is
   how this app is published. The new guidance then appears in the library and
   enters the daily rotation automatically — no other step is needed.

Because the daily guidance is seeded by date, a growing library changes what
visitors receive without any code or config change.
