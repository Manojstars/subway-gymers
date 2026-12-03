# Kriya Breathing — Android

Native Android app (Kotlin + Jetpack Compose), package
`com.kriyabreathing.app`. The serious, subscription-grade sibling of the
Kriya Breathing web app: sessions are built on the premium golden Babaji
artwork — not flat illustration — and guidance is voice-first.

## Guiding Module v2

- **Living premium figure** (`ui/FillFigure.kt`): the approved photoreal
  artwork with a true gold fill — a liquid-gold gradient clipped by the
  figure's own silhouette mask (generated per artwork in
  `res/drawable-nodpi/mask_*.png`), rising on the inhale, draining on the
  exhale; breathing scale 1.00→1.03; aura + crown glow follow the fill;
  canvas particles are born at the navel/heart/crown anchors
  (`data/Techniques.kt: anchorsFor`).
- **Voice-first guidance** (`voice/KriyaVoice.kt`): Android TTS (en-IN
  preferred, slow rate) speaks phase cues, counts the 8 strokes aloud,
  calls SAT/NAAM, chants the Antar Naad mantra; singing-bowl bells and
  breath sounds on the media stream. Every session is followable with
  eyes closed.
- **In-scene instruments** (`ui/Instruments.kt`): 8-stroke staircase with
  orb + crown hairline, segmented tracks, Sitali count ring, One-Minute
  triple-arc, Breath of Fire navel ripples + cycle counter, Sat Kriya
  SAT/NAAM chips + pendulum, Hong-Sau tide line, Antar Naad hand-journey.
- **Content** is encoded once, in `session/Programs.kt`, straight from
  `KRIYA-RESEARCH.md` — 8 guided techniques, caution gates (Breath of
  Fire, Sat Kriya), mandatory Sat Kriya rest, Hong-Sau 3-tap calibration,
  and the 5 teacher-taught entries as info-only screens.
- **Session engine** (`session/SessionEngine.kt`) is UI-independent
  (StateFlow out, commands in) so it can move into a foreground service
  for background audio later without redesign.
- **Premium-ready**: free set = Eight Stroke Breath, Sitali, Hong-Sau;
  everything else routes to the Premium paywall screen. Billing
  (RevenueCat / Play Billing) drops into `data/PremiumGate.kt` later —
  no payment integration in v0.1.0.

## Building

CI builds on every push (see the workflow at the subway-gymers repo
root). Binary assets travel as base64 (`app/artwork-b64/`) because the
push route is text-only; `tools/decode-assets.sh` restores them before
Gradle runs. Signing: `RELEASE_SIGNING.md`.
