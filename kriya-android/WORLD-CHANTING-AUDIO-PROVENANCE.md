# World-chanting audio provenance (v0.9.0, Worker 1)

Manu's direction: "make it feel as the world itself is chanting
the babaji's breathing." The sound is **procedurally synthesised
in code at runtime on both platforms**. There are no audio files,
no recordings, no sampled or cloned voices, and no third-party
audio of any kind in this feature. Nothing here touches the
guide voice (whose commercial licence is still unverified) —
the chant sits beneath it and ducks under every voice cue.

## What is generated, and how

| Layer | Synthesis (own code) | Behaviour |
|---|---|---|
| Distant Om-like chant swell | Sine partials at 136.1 Hz × (1, 2, 3, 4), gains (1, 0.42, 0.20, 0.09), each a ±0.15% detuned chorus pair with a 0.07 Hz detune LFO. 136.1 Hz is a plain frequency choice (the commonly cited Om drone pitch); no recording or performance is reproduced. | Gain follows the breath clock: swells on inhale, rests through holds, resolves on exhale (`WorldChanting.chantSwell` / web `worldChantSwell`). |
| Nature bed | Deterministic LCG white noise through a one-pole low-pass (soft air/water), 0.05 Hz swell LFO. No field recording. | Very low under the chant; same master gain. |
| Temple bell | Inharmonic sine partials 660 Hz × (1, 2.76, 5.4), gains (1, 0.32, 0.10), exponential decay (~2.5 s ring). The ratios are standard bell-synthesis constants, written from scratch. | Only at hold transitions (`WorldChanting.shouldBell`): entering a hold, exhale after a full hold, inhale after an empty hold. Never on direct in↔out flips, staircase strokes or pulse cycles. |

## Implementations

- **Android**: `ui/WorldChantingAudio.kt` — one streaming
  `AudioTrack` (22.05 kHz mono PCM16, `USAGE_MEDIA` /
  `CONTENT_TYPE_MUSIC`) fed by a daemon synth thread. Targets
  are volatile writes from the session clock; gains are
  one-pole smoothed per sample (no clicks). Registered with
  `ActiveSessionRegistry` so task removal, End, pause, mute
  and toggle-off all silence it; it never outlives the session
  and takes no wake lock.
- **Web**: `app.js` `WorldChant` — WebAudio oscillators +
  generated noise buffer through a low-pass, one master gain.
  Created/resumed only on the Begin-practice user gesture
  (autoplay policy); ramped to silence on pause, mute,
  toggle-off, tab-hidden auto-pause and session end.

## Levels and ducking (gentle by construction)

- Master gain ceiling `WorldChanting.MAX_GAIN = 0.20` at level
  1.0; default level 0.55. Practitioner controls: on/off,
  level slider, hard mute (also silences the ambience bed).
- Voice ducking multiplies the chant by 0.25 while a cue
  speaks (Android: cue effect; web: `Voice.say` window).
- Reduced motion: chant holds one steady level (no swell);
  the environment is still. Mute/off are absolute zero —
  unit-tested (`WorldChantingTest`).

## Explicitly not used

- No copied chanting, Om recordings, temple recordings or
  nature recordings from any source.
- No voice synthesis, voice cloning or guide-voice material.
- The pre-existing bundled ambience loops (tanpura / temple
  bells / rain, `res/raw/amb_*`) are untouched by this change;
  their provenance is not re-verified here and remains
  whatever the licence register already records. World
  chanting is the licence-clean default layer; the integrator
  may retire the loops once Manu hears the synth.
- Initiation-only techniques gain no audio guidance from this
  layer: it follows the breath clock of whatever session is
  already running and adds no technique content.
