# Resonara — clean-room replica: build notes

Built 2026-12-04 as a static, no-build-step site in this folder
(`index.html`, `styles.css`, `app.js`). All UI copy was written for this
replica; only factual labels (frequency names/values, tone, ambience,
journey and chakra names/durations from the spec) match the original.
No original source code, text or assets were copied, and there are no
external dependencies or CDN links — it works from a subpath such as
`manojstars.github.io/subway-gymers/resonara/` because all references
are relative.

## Verified
- `node --check app.js` — passes.
- Served locally with `python3 -m http.server`: `/index.html`,
  `/styles.css`, `/app.js` all return 200, both at root and under the
  `/resonara-app/` subpath.
- Grep checks pass for all spec content: 22 frequencies
  (136.1–1212 Hz incl. 10 angel numbers), 18 ambiences, 10 journeys,
  6 tones, 7 chakras, 4 built-in presets, 6 breathing patterns.
- Everything is unlocked: UNLOCK / ENTER PASSWORD open a modal saying
  this full-studio copy has no paywall.

## How it works
- Tones and ambience are synthesised live with WebAudio — no audio
  files. Each tone builds a different oscillator recipe; each ambience
  is filtered white/pink/brown noise (plus drones, choir oscillators,
  chirps, crackle, drips or rumble where appropriate) with its own
  volume, and layers can mix.
- Frequency changes glide/rebuild the tone; session and sleep timers
  count down and stop playback; journeys step through their frequency
  sequence in real time and end themselves; the breathing guide
  animates an orb and counts each phase; fullscreen visuals overlay
  mirrors frequency, breathing and timer.
- Presets save to `localStorage` (`resonara-presets-v1`); "Share
  current mix" encodes the state in a `#mix=` URL hash and copies the
  link, and that hash is restored on load. Listening streak is kept in
  `localStorage` (`resonara-days`).

## Limits
- Journey and timer durations are real-time (e.g. the sleep journey
  really runs 7 hours); there is no accelerated/demo mode.
- Ambience and bowl/drum/chime sounds are procedural approximations,
  not recordings — character is suggestive rather than realistic.
- Binaural pulse is a simple right-channel offset tone; the frequency
  sweep is a gentle ±4% drift, not a programmed sweep curve.
- Audio requires a user gesture (browser autoplay policy): press Play
  or toggle an ambience first.
- Not tested in a real browser's audio output from the build VM —
  page/JS serving and syntax were verified, sound itself was not
  listened to.
