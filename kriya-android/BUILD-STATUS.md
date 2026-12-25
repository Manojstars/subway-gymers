# Build status — current: v0.9.1 (versionCode 20), 25 Dec 2026

**v0.9.1 — UI smoothing, eye candy, smoothest transitions (Manu
2026-12-25).** Single motion system Android+web: durations
150/220/300ms (+120 reduced), emphasized/decelerate/standard
easings, press/indicator/node springs, stagger 24ms cap 8.
Android: AnimatedContent screen transitions (tab fade-through +
slide by order, push/pop shared-axis X + scale, session/complete
ceremony, loading→welcome→app fade), animated bottom-nav
indicator/icon/label, press scale 0.97 + ripple on cards/CTAs/
chips, Learn node pulse + path draw-in + animated progress,
session chrome tokenized, Talk per-sentence streaming reveal +
thinking shimmer, list stagger (diary/calendar/library/connect/
home), temple-glow gradient mesh, glass panels, home hero
parallax, theme light/dark crossfade, welcome dots/steps.
Reduced-motion override now actually read (Prefs) — reduced =
120ms fade only, no press/stagger/parallax/pulse/shimmer.
Web: motion tokens, direction-aware view transitions (View
Transitions API + class fallback, interruptible), nav sliding
pill, press/ripple/chip-pop, stagger, Learn rail draw + node
pulse, Talk sentence reveal + shimmer, glass + gradient-mesh,
parallax, theme crossfade, hidden-tab animation pause,
comprehensive reduced-motion gate, SW kriya-breathing-v22.
Initiation-only gains no animation either platform; world-
chanting + breathing tempos unchanged; Premium hidden.
Verification: 254/254 unit tests (10 new MotionTest; JUnitCore
manual route), lintRelease 0 errors (106 warnings),
assembleRelease green. Signed APK v0.9.1 (versionCode 20,
88,375,650 bytes, SHA-256
756605074c35cd0398132790ae71ad95ae8263fb3088e8813c9e7b223e94ea59,
cert a1214b61… same key — installs over v0.9.0).
Web: node --check 9/9 clean; no rendered runtime test (no
headless browser on VM) — Manu phone check for feel.
Push lists: Android push-list-v091-a01.txt (17 files, 593 KB),
web push-list-v091-01.txt (4 files, 390 KB). Not pushed.
Owed: Manu phone test (transition feel, VT+stagger layering),
backend deploy (parent, SSH), Play/OAuth/domain/licence blockers.

# Build status — current: v0.9.0 (versionCode 19), 24 Dec 2026

**v0.9.0 — world chanting + integrator commercial pass.**
World chanting (procedural synth, no audio files/recordings;
WORLD-CHANTING-AUDIO-PROVENANCE.md): default ON gentle, EN/HI
controls, reduced-motion steady, holds freeze, voice ducking,
Android+web. Client session_token handling (store/send from
chat + stream done + report, non-breaking; web UUID session id
fixes web memory) — backend hardening itself is LOCAL only,
deploy pending parent running
~/workspace/kriyaba-ai-app/deploy-to-cotax.sh (CORS for web Talk
goes live only after that). Integrator fixes: web Premium
upsell surfaces hidden (footer/settings; #/premium stays honest
free-state), PremiumConfig product-ID comment, network-config
comment, TERMS anti-scraping/copyright + web footer copyright,
stale BAN-RULES/DATA-SAFETY/PLAY-LISTING banners, asset/processor
register + IR/breach runbook, CI notes refreshed. Premium still
hidden, voice licence still unverified — NOT READY to charge/
submit (COMMERCIAL-READINESS-2026-12-24.md post-fix update).
Verification: 244/244 unit tests (JUnitCore manual route;
Gradle test executor loopback hang reproduced and killed),
lintRelease 0 errors (135 warnings), assembleRelease green.
Signed APK v0.9.0 (versionCode 19, 88,359,266 bytes, SHA-256
e454f8c0494a8def3b5cafa7ee4570f7e40f9e6d58883badd87a7013798ce637,
cert a1214b61… same key — installs over v0.8.2).
Web: node --check all JS clean, SW kriya-breathing-v21.
Owed: Manu phone test (world chanting feel/levels, framing),
backend deploy (parent), Play/OAuth/domain/licence blockers.

# Build status — current: v0.8.2 (versionCode 18), 21 Dec 2026

**v0.8.2 — slower breathing + Babaji image fit (Manu 2026-12-21:
"the overall breathing could be more slower and most of the places
babaji's photo is not matching actual the html/css grid make it fit").**
Tempo: idle/home 12s cycle partial crossfade; settle 4/4→5/6;
Sitali/Sitkari 4/4→5.5/5.5 coherent; Long Deep 4/6→5/6; Hong-Sau
uncalibrated fallback 5.5s→11s cycle (calibrated still user's rhythm);
Eight Stroke 0.9→1.25s/stroke + 6s exhale; Segmented 1.15→1.5s/stroke;
Chakra steps 5/4/3→6/5/4; Om Japa 8→10s/centre; Breath of Fire/Ego
ramp 15s@60%→15s@80%→target; Sat Kriya 0.5→0.65→0.8/s; smootherstep
crossfade, softer glow/scale/springs/motes. Named ratios unchanged
(Come Back 5-5-5, One-Minute, Hong-Sau prep 8-8-8; no box/4-7-8 in app).
Fit: root cause square 1200x1200 renders centre-cropped in wide
banners (heads cut) + anchors ~0.15 low. New ImageFit focal-crop math
+ measured focal per Artwork; no FillBounds anywhere. Scene banners
focal-biased crop; detail/info/caution/paywall pose = full-pose Fit
over dimmed focal backdrop; session figure Fit + fit-in-box; Talk
closeup Fit; anchors re-measured (hero crown .14→.05, nose .30→.17,
heart .52→.37). Web mirror: home 11→12s, settle 5→10s cycle,
Sitali/Sitkari 4/4→5/5, staircase slower, pump 60→100% 15s ramp,
Sat Kriya ease-in; CSS grid fit — ellipse-radius bug on Sit Together/
welcome fixed, fixed heights→aspect-ratio cells (16/9 banners, 4/3
detail), session figure contain on temple ground, focal points per
placement, SW kriya-breathing-v19. No headless browser on VM: web
verified by exact object-fit math simulation (fit-check-v082/),
node --check clean, jsdom harness 23/7 unchanged pre-existing.
Verification: 232/232 unit tests (8 new SlowTempoFitTest),
lintRelease 0 errors, clean assembleRelease green. Signed APK
v0.8.2 (versionCode 18, 88,342,882 bytes, SHA-256
41d5e81a852a6ec6801664a27fdad1de14a19f757bf772e9a5a18ace2c9c3697,
cert a1214b61… same key — installs over v0.8.1).
Push lists: Android push-list-v082-a01.txt (28 files, 1.21MB) +
push-list-v082-all.txt; web push-list-v082-01.txt. Not pushed.
Owed: Manu phone visual test (framing, banner focals, ramp feel).

# Build status — current: v0.8.1 (versionCode 17), 21 Dec 2026

**v0.8.1 — Talk upgrade (Manu 2026-12-21: "update talk for kriya app").**
Talk with Kriyaba: talk-first greeting on the close-up stage —
name-aware (profile first name), time-of-day, one gentle question,
spoken + shown, re-greets on a pre-question language switch.
Voice loop: sentence-streaming TTS kept; Stop always visible
(silences speech + cancels an in-flight question); mic stays live
while Kriyaba thinks/speaks (barge-in interrupts); mic/status
hints for every state EN/HI. Suggestion chips grounded in
today's technique + current Learn stage/lesson + a breathing
question (empty state and follow-up row); initiation-only titles
fall back to generic chips, no medical claims (TalkLogic, tested).
Language follows the user: Devanagari↔Latin detection switches
recognition, greeting, chips and localized UI strings mid-talk
(locale override, no recreate) plus explicit English/हिन्दी toggle;
reply voice already follows Devanagari. Honest states: offline
answers labelled "Offline excerpt — not live Kriyaba", slow reply
(>12 s) names the exits, partial stream (client `partial` flag)
shows "reply stopped partway" + Continue, cap/footer copy never
mentions Premium while Premium is hidden. Under-18 block hardened
(holds even if consent predates the under-18 declaration);
consent + report flow unchanged. Kriya Talk player: seek slider,
−10s/+10s, speed 0.75×/1×/1.25×/1.5×, tappable transcript with
current-line highlight, "The first Kriya Talk" honesty line kept.
Web parity: Talk with Kriyaba view (#/learn/kriyaba) with consent,
under-18 block, greeting/chips, SSE sentence TTS, mic, stop,
report, offline-excerpt fallback; CSP connect-src now allows the
backend origin; privacy page corrected; SW kriya-breathing-v18.
**Web live chat is CORS-blocked until the backend adds CORS**
(verified 2026-12-21: OPTIONS preflight → 405, no
Access-Control-Allow-Origin) — questions honestly fall back to
labelled offline excerpts and live chat starts working with no
web change once CORS lands with the backend deploy.
Verification: 224/224 unit tests (19 new TalkLogicTest + 1 stream
partial test; clean Gradle home), lintRelease 0 errors,
assembleRelease green. Signed APK v0.8.1 (versionCode 17,
88,342,882 bytes, SHA-256
d7ecd11c8df49146c86c527ec9d632bb5ec56d358eb1bccab6a713707dd3877c,
cert a1214b61… same key — installs over v0.8.0).
Push lists: Android push-list-v081-a01.txt + push-list-v081-all.txt,
web push-list-v081-01.txt. Not pushed (parent handles).
Owed: phone test (greeting voice, barge-in, language switch,
player seek/speed), backend CORS + deploy (separate task).

# Build status — current: v0.7.5 (versionCode 15), 20 Dec 2026

**v0.7.5 — authenticity ledger + deep-research fixes (Manu: "fix it").**
Copy corrected: Shambhavi blink rule (HYP 4.36 states it; softening named),
Sitali/Sitkari "cooling sensation" (not temperature), Antar Naad lotus
journey = full-moon form / everyday still, Om Japa "as described by Nimis",
Breath of Fire never "oxygenates the brain" + full contraindications,
fast breathing never sold as calming (Android + web + KB + Learn).
Provenance: 9 unlinked techniques linked to KB excerpts with citations;
Sit in Silence labelled unstructured (tier E), Long Deep cited to 3HO/KRI;
every technique now carries lineage + evidenceTier (A–E) in
techniques.json + TechniqueProvenance, shown on the detail screen.
Retention gated: One-Minute Breath + Eight Stroke (book named:
Praana, Praanee, Praanayam, KRI 2006) join the caution gate.
Satyananda series shows Kundalini Tantra's "not a practice book / not
for self-teaching" line; Come Back + Antar Naad credited "as taught by
Imagine Yoga Academy"; Segmented cites the KRI manual, advanced ratios
still withheld. Ego Eradicator gets its own ultra-realistic 60°-V
thumbs-up artwork (Artwork.EGOERADICATOR + mask + anchors; b64 +
checksums refreshed, decode verified). New Babaji logo installed:
launcher densities + adaptive foreground, store icon-512, feature
graphic, web favicon/PWA icons. Positioning honesty line on Breathe
home + web manifest: publicly taught practices from several lineages,
not a Kriya Yoga curriculum. LICENSING-NOTES.md flags KRI/Satyananda
trademark + permission checks before charging (Premium stays hidden).
Hong-Sau finger marker: taught in Learn, not voice-cued — figure hands
stay still (documented in pattern copy). Web mirrored + SW v16.
196/196 unit tests pass (6 new AuthenticityLedgerTest; JUnitCore),
lintRelease 0 errors, assembleRelease green, signed same key
(cert a1214b61…), APK your_files/kriya-breathing/KriyaBreathing-v0.7.5.apk.

# Build status — current: v0.7.3 (versionCode 13), 20 Dec 2026

**v0.7.3 — anti-slop + security pass gate (Manu's order 2026-12-20).**
Ran all 10 gate sources; evidence + per-tool verdicts + blockers in
`ANTI-SLOP-GATE-2026-12-20.md`. Fixed: false claims (Settings data copy,
Kriyaba consent now names third-party AI providers + 2h server memory,
web privacy rewritten, web paywall theatre replaced with honest free
notice), FLAG_SECURE on Diary/Account, diary-export cache hygiene,
48dp chips, Sitali 108 enabled, 10sp→11sp, placeholder pin domain
removed; web ID-token claim validation + avatar allowlist, CSP/referrer
meta, SW same-origin-OK-only cache v14, dark-on-gold contrast, tap
targets/label sizes. Backend fixes in `~/workspace/kriyaba-ai-app/`
(daily LLM cap, rate limits, report rotation, bounded state, session-id
hardening, body cap, security headers, INITIATION-ONLY text no longer
sent to providers, non-root Docker) — **not deployed to cotax yet**;
deploy + auth/domain/licence/tool decisions are Manu's (gate doc).
176/176 unit tests pass (JUnitCore; Gradle test executor loopback crash
is the known sandbox quirk — CI runs the standard task), lintRelease
0 errors, assembleRelease green, signed same key (cert a1214b61…).

# Build status — current: v0.7.2 (versionCode 12), 16 Dec 2026

**v0.7.2 — Learn roadmap bottom-to-top (Manu's direction).**
"Learn module from bottom, the roadmap goes from bottom to top":
header fixed at the top; the S-curve path renders in reverse so
START rests at the bottom and progression climbs upward through
the stages (stage milestones below their nodes, completed trail
gold below the current node, locked steps taupe above, posture &
preparation at the base). Entry anchors the current node in the
lower third of the viewport; Continue scrolls to and opens it.
Logical order, unlock/completion rules, grandfathering and
TalkBack traversal (START first, via traversalIndex) unchanged;
Premium stays hidden (flag untouched). Layout math extracted to
`LearnPathLayout` with unit tests (monotonic ascending rows,
reversed-index round-trip, lower-third anchor). Report:
`your_files/kriya-breathing/V072-ROADMAP-BOTTOM-UP-REPORT.md`.

# Build status — previous: v0.7.1 (versionCode 11), 16 Dec 2026

**v0.7.1 — Premium hidden + session polish (Manu's decisions).**
Premium hidden behind `PremiumConfig.ENABLED=false` (Manu
2026-12-16: "Hide Premium until Play products are ready, then
bring it back"): every gate open (techniques, talks, Learn
stages, Hindi voice, unlimited Kriyaba questions), no purchase
surface anywhere (paywall route unreachable, badges/Restore/
upsell copy gone, billing inert — no Play connection), neutral
account/settings/welcome copy; flip the one flag when Play
products exist to restore v0.7.0 behaviour exactly. Session
polish from Manu's Hong-Sau test: scene theme toggle moved to
the top bar (and top-right on Breathe/Learn/Connect headers);
sound/ambience panel exits cleanly (visible X, tap-outside,
Back closes panel first, End hidden while open — session keeps
running). Golden Babaji radiance: Manu's 1080×1350 artwork
(art_kriyaba_golden, already bundled full-res) is now the
session figure for front-facing techniques with breath-driven
radiance emanating outward (inhale gathers at the heart, exhale
rays/motes flow beyond the medallion; figure never painted
over; reduced-motion static). Privacy policy now states the
current version offers no purchases; Data Safety financial
rows marked N/A while hidden. 171 unit tests green (19 new:
PremiumConfig 10, RadianceLogic 5, SessionPanelLogic 4),
lintRelease clean. Report:
`your_files/kriya-breathing/V071-HIDE-PREMIUM-REPORT.md`.

# Build status — previous: v0.7.0 (versionCode 10), 15 Dec 2026

**v0.7.0 — Learn roadmap + dual voice + voice-first Kriyaba.**
Learn is now a Duolingo-style winding path (nodes: lessons,
practices, talks, Kriya Talk woven after the lineage lesson, Talk
with Kriyaba doorway; progressive unlock with grandfathering;
practice nodes complete on session end, lessons on read-to-end,
talks on listen-to-end/marked, Kriya Talk at ≥90%). Kriya Talk
dual voice: Hindi = Cautious Harbor (62 s), English = Solemn
Pillar (70 s); toggle switches voice+captions, mid-talk switch
lands on the same line index; choice persisted, Hindi default.
Talk with Kriyaba is voice-first: real-time SSE streaming
(sentences spoken as they arrive, one retry before fallback),
mic input via device SpeechRecognizer with prominent disclosure
+ RECORD_AUDIO, barge-in, collapsible transcript. **Critical fix:**
INTERNET permission restored (earlier builds removed it, so the
AI companion could never reach the server — Manu's 17:43 library
fallback root cause). Privacy policy + Data Safety updated for
the microphone. 152 unit tests green (JUnitCore; VM executor
loopback crash — CI runs the standard task), lintRelease clean.
Report: `goals/kriya-breathing-app/files/kriya-breathing/V070-ROADMAP-VOICE-REPORT.md`.

# Build status — previous: v0.6.1 (versionCode 9), 15 Dec 2026

**v0.6.1 — Library + Premium density fixes (Manu's phone test).**
FlowRow chips everywhere (no more squeezed letter-column chips),
equal-height shelf cards with per-technique artwork treatments
(tradition art + accent + instrument glyph), ratio pills, Library
length filter behind one disclosure chip, calmer Premium screen
(5 short benefit lines, Free-forever pills, 4-line disclosures with
full terms behind "Subscription terms", collapsed pause card) and a
10 s time-boxed Play-connecting state with retry + Restore always
reachable. Talk 1 audio unchanged. 130 unit tests green (107 via
Gradle + 23 via JUnitCore; executor loopback crash is a VM quirk —
CI runs the standard task). Fix report:
`your_files/kriya-breathing/V061-LIBRARY-FIX-REPORT.md`.
**v0.7.0 queue:** Learn → Duolingo-style path/roadmap; Kriya Talk
dual-voice (EN/HI) deep empathetic renders with voice-switching
language toggle.

# Build status — previous: v0.6.0 (versionCode 8), 15 Dec 2026

**v0.6.0 — Kriya Talk.** Manu's order 2026-12-15: "Wire Kriyaba into
the Kriya Breathing app as the Kriya Talk category."

- **Talk with Kriyaba** (Learn → Kriya Talk): consent-gated AI
  companion (R9 — no network before consent; revocable in
  Settings → AI companion, which returns to on-device AskKb library
  answers with citations). Golden Babaji stage (native Compose:
  breathing light cycle, speaking aura, motes, blessing bloom),
  chat transcript, text input (no mic in this build), replies
  spoken via KriyaVoice sentence TTS (v0.4.1 swipe-away stop
  applies), honesty label always visible, per-reply Listen +
  "Report this reply" (Play AI policy → backend `/api/report`,
  append-only, no identity). Free: 5 AI questions/day; Premium
  unlimited; library answers never counted. Under-18 profiles:
  AI chat blocked, library + talks remain.
- **Today's Kriya Talk**: Talk 1 "Yaad — Do You Remember Me?"
  (74 s, bundled Magnus Hindi audio + synced EN/HI captions from
  the sample script, frame-verified timings), native player with
  blessing bloom on the sadhana line, post-talk reflection → diary,
  "Sit with this" → Hong-Sau. First-3-talks-free gate implemented
  (only Talk 1 ships; no "coming soon" copy).
- Entries: Breathe "Today's Kriya Talk" card + Learn "Kriya Talk"
  section. IA map updated (KriyaTalkShelf/TalkWithKriyaba/
  KriyaTalkPlayer → Learn).
- Backend: `/api/report` added + deployed on cotax (reports in
  `/opt/kriyaba/reports/reports.jsonl`); chat contract re-verified
  live (normal, initiation trap, report). Test endpoint is the
  Funnel URL in `KriyabaConfig.BASE_URL`; **store gate R4**: swap
  to the production domain behind Caddy before submission.
- Compliance docs updated: privacy policy AI section (MD + HTML),
  Data Safety Variant C, reviewer AI declaration (R3).
- Tests: 125/125 unit tests pass locally (107 + 18 new:
  KriyabaClientTest, KriyaTalksTest). Local Gradle test executor
  crashes in this sandbox (worker loopback), so tests were run
  via a manual JUnitCore JavaExec on the same classpath; CI runs
  the standard test task.

Historical log below is unchanged.

---

# Build status — v0.3.0 (versionCode 4), 13 Dec 2026

Store-readiness fix pass complete (see
`~/workspace/your_files/store-readiness/KriyaBreathing-Fix-Report.md`):
SDK 36, AGP 8.9.3, Play-only paywall prices, live Privacy/Terms,
Settings/About + data rights, contrast/tablet fixes, security
hardening, licence register. Keystore password moved out of the
project folder to `~/.local/share/kriya-breathing/` (see
RELEASE_SIGNING.md). Historical log below is unchanged.

---

# Build status — v0.1.0 (2026-12-04)

## Done

- Full native Android project written (Kotlin + Jetpack Compose,
  package `com.kriyabreathing.app`, versionName 0.1.0 / versionCode 1).
- Release keystore generated and stored in this folder
  (`kriya-breathing-release.keystore` + `.keystore-password.txt`) —
  **Manu: back both up; losing them ends updateability.**
- Project pushed to **Manojstars/subway-gymers** under `kriya-android/`
  — commit `e179e6cdb674ea536b547369ae62d97e239ed26b`, read-back verified.
  (Repo creation for a dedicated `Manojstars/KriyaBreathing` was attempted
  first: the Muse GitHub App cannot create repos — 403, verified nothing
  was created.)
- Binary assets (artwork, silhouette masks, bell sounds) travel as base64
  in `app/artwork-b64/`; CI decodes them with `tools/decode-assets.sh`.

## Workflow file — ADDED 2026-12-04 via Manu's Chrome / his GitHub

The CI workflow file could not be pushed by the Muse GitHub App
(Workflows permission, 403), so on 2026-12-04 Manu said "use this
browser and use my git" and it was created in his own Chrome, signed
in as Manojstars: `.github/workflows/build-kriya-android.yml` committed
to main, commit `dfd17af`, 1:45 AM IST.

That triggered **Build Kriya Breathing Android run #1**:
https://github.com/Manojstars/subway-gymers/actions/runs/47194023575
— FAILED in 2m 40s (checked live 2026-12-04 ~01:58 IST). All setup
steps passed (JDK, SDK 35, Gradle, decode-assets); the compile step
failed at `FillFigure.kt:147` — the mask `Image(...)` call passes a
`blendMode` argument that Compose's `Image` composable does not accept,
so no overload matches. No artifact, no release, no APK yet.
Fix: move the DstIn blend onto a graphicsLayer / DrawScope drawImage
for the mask, push, and a new build triggers automatically.

## Fix PUSHED 2026-12-05 — build run #2 FAILED (08:30 IST)

Manu approved "Fix and push now" (2026-12-04 22:51 IST, tapped again
2026-12-05 08:29 IST after a restart killed the first approval wait).
The prepared patch was applied locally and pushed as a single file:
commit `4179ffbdbe973fe8688702d4d541e97be8aecca2` on main, read-back
verified (BitmapPainter import present, old Image blendMode gone,
drawImage DstIn present). That triggered **Build Kriya Breathing
Android run #2** — https://github.com/Manojstars/subway-gymers/actions/runs/47470668643

**Outcome (checked 2026-12-05 ~09:20 IST via GitHub API + failure
email 08:30 IST): FAILED in 53s.** All setup steps passed (checkout,
JDK, SDK 35, Gradle, decode-assets); the **Build release APK step
failed after 29s** (exit code 1). The fix did NOT resolve the build —
it fails at the same step, faster than run #1 (2m 40s). The exact
Gradle error is only in the job log (API returns 403 without repo
admin rights; annotations say only "Process completed with exit
code 1" plus Node.js 20 / setup-java v4 deprecation warnings).
Next: open the run log in Manu's Chrome (he owns the repo) to read
the actual error — it may be a new compile error surfacing now that
FillFigure.kt:147 is fixed, not the same one. On green, sign the
unsigned APK with `tools/sign-apk.sh` and deliver
`KriyaBreathing-v0.1.0.apk`.

**Exact error (read from the job log in Manu's Chrome, 2026-12-06):**
`FillFigure.kt:154:71 Cannot access 'val image: ImageBitmap': it is
private in 'androidx/compose/ui/graphics/painter/BitmapPainter'.`
Fix #2 PREPARED in `FILLFIGURE-FIX2-PATCH.md`: load the mask via the
composable `imageResource()` API, same Canvas drawImage DstIn.
Awaiting Manu's yes to apply + push.

## Fix #2 PUSHED 2026-12-06 — build run #3 FAILED (16:29 IST)

Manu approved "Apply fix #2 and push now" (2026-12-06). Applied locally
and pushed as a single file: commit `87f4a0d2d408a91e1bf73bdacf06e91abeb2dc19`
on main, read-back verified (`imageResource(artwork.maskRes)` present,
BitmapPainter import gone). That triggered **Build Kriya Breathing
Android run #3** — GitHub failure email 2026-12-06 10:59:22 UTC:
**FAILED in 1 minute 5 seconds** at the "Build release APK" step,
3 annotations. The exact Gradle error is only in the job log (the
email gives no error text) — read it in Manu's Chrome, as for run #2.
Fix #2 did NOT resolve the build; this is the third consecutive
failure at the same step (run #1 2m 40s, run #2 53s, run #3 1m 5s).
No APK yet. Next: read run #3's log, fix the new error it names,
push, and run #4 verifies.

## After the build

Download `KriyaBreathing-v0.1.0-unsigned.apk` from the release, then:

```bash
tools/sign-apk.sh KriyaBreathing-v0.1.0-unsigned.apk KriyaBreathing-v0.1.0.apk
```

(zipalign + apksigner sign + verify + aapt badging, using the local
toolchain in `~/workspace/android-toolchain/`.) That signed file is the
deliverable APK.

## Kriyaba face replaced + fix #3 — 2026-12-11 (LOCAL, push pending)

Manu chose "Replace Kriyaba's face with this in the app" for his uploaded
sepia-gold Babaji medallion image (414x414, golden ring on black);
canonical copy saved to
`~/workspace/your_files/kriya-breathing/artwork/kriyaba-medallion-face.png`.
This supersedes the fusion-hero face for the main figure; Sat Kriya and
Antar Naad pose artwork are unchanged.

Android changes (local + staging in `~/workspace/kriya-android-push/`):
- `art_front.webp` and `art_calm.webp` both replaced with the medallion
  (upscaled 414 -> 1000x1000 Lanczos + mild sharpening; art_calm replaced
  too, else the old face would still show on Info screens), re-encoded
  to `app/artwork-b64/drawable-nodpi__art_front.webp.b64` and
  `...__art_calm.webp.b64` (single-line base64, round-trip verified).
- New `mask_front.png` (1000x1000, white RGB + alpha silhouette, same
  format as before): hand-traced figure polygon (hair/head/shoulders/
  arms/hands/cloth-crossed-legs, arm-torso glow gaps subtracted,
  softened edge). Verified by compositing the FillFigure gold gradient
  clipped by the mask at fill=0.65 — gold stays inside the figure, the
  ring/disc background is not filled. Re-encoded to
  `drawable-nodpi__mask_front.png.b64`.
- `ui/FillFigure.kt`: FRONT aspect 1000/1244 -> 1f (square medallion).
- `data/Techniques.kt`: FRONT anchors re-measured on the medallion —
  crown 0.50/0.100, heart 0.50/0.480, navel 0.50/0.635,
  fillBase 0.930, fillTop 0.380.
- `ui/HomeScreens.kt`: wide banners showing the medallion (home hero,
  Info, Paywall, and Detail when artwork is FRONT) now use
  `alignment = Alignment.TopCenter` so Crop never cuts through the
  face; circle usages (technique rows, completion) needed no change.
- Web PWA (`~/workspace/kriya-breathing-app/`, staging
  `~/workspace/kriya-breathing-push/kriya-breathing/`): KB_CALM /
  KB_GOLDEN (760x760 webp) and KB_EMBLEM (384x384 jpeg) in
  `assets-data.js` regenerated from the medallion; satkriya/moon/banner
  byte-identical; `styles.css` hero/info object-position -> center 12%,
  emblems -> center; `sw.js` cache bumped v5 -> v6.

Fix #3 (same bundle): run #3 (commit `87f4a0d`) failed at
compileReleaseKotlin with the sole error `FillFigure.kt:152:34 — None
of the following candidates is applicable: fun
ImageBitmap.Companion.imageResource(res: Resources, id: Int) /
fun ImageBitmap.Companion.imageResource(id: Int)` — the composable
imageResource() in fix #2 does not resolve in this Compose version.
Fix #3 replaces it with a BitmapFactory decode
(`BitmapFactory.decodeResource(... )?.asImageBitmap()` inside
`remember(artwork.maskRes)`, LocalContext), applied locally and in
staging. **Not compile-verified** — the GitHub Actions build (run #4)
is the verifier, same as previous fixes.

Push pending parent approval (nothing pushed in this change).
Softness note: the 414px source will look soft at full-screen session
size and in the 300dp home hero on large phones; it is sharp at
emblem/row/completion sizes.

## Build run #4 FAILED — 2026-12-11

The medallion-face + fix #3 bundle was pushed as commit `049cf4b`
(2026-12-11 12:24 IST). GitHub failure email 2026-12-11 12:25 IST:
**Build Kriya Breathing Android run failed in 1 minute 3 seconds**,
3 annotations, no APK. This is the fourth consecutive build failure;
the exact Gradle error is only in the job log (read it in Manu's
Chrome, as for runs #2–#3). The web PWA with the new face is live;
the Android app with the new face is NOT built yet. Next: read the
run #4 log, fix the named error, push, run #5 verifies.

## 2026-12-12 — Panel features + Manu overrides implemented; local build GREEN; signed APK ready; push pending

- Run #4 error (read in Manu's Chrome): `HomeScreens.kt:100:37 No parameter with name 'isPlaying' found.` Investigation: no `isPlaying` exists anywhere in local `app/src` or in repo files at `049cf4b` (all 12 Kotlin files read remotely; repo code search 0 hits); FillFigure's parameter is `running`. The relayed error does not match any code in the tree — local compilation (below) is the ground truth and it passes.
- Local build achieved 2026-12-12 after sandbox network workarounds (IPv4-stack daemon fix, local Maven mirror because Java TLS to dl.google.com is reset by the egress proxy; caches moved off the 512M /tmp tmpfs). `gradle :app:assembleRelease` = **BUILD SUCCESSFUL**. Two real compile errors found and fixed: `LibraryAction.SilenceTheme` name clash with `SilenceTheme` data class → renamed sealed subclass to `SilenceSit` (Library.kt + MainActivity.kt). Also pinned `buildToolsVersion = "35.0.0"` in app/build.gradle.kts (AGP default 34.0.0 absent locally; CI runner has 35.0.0).
- Signed APK: `~/workspace/your_files/kriya-breathing/KriyaBreathing-v0.1.0.apk` (17.5 MB, com.kriyabreathing.app v0.1.0/code 1, signer CN=Kriya Breathing, apksigner verified). CI run #5 on push remains the independent verifier.
- Panel features implemented (Android + web mirror): Sit in Silence timer; darshan invocation + dedication closing on every session; Short/Standard/Long scaling; Morning/Evening + user-saved Sadhana routines with chained sessions; daily Kriyaba quote (40, from Babaji Guidance bank); 7-day average + weekly bars + gentle trend (no streaks); spiritual diary with Reflect prompt; opt-in presence reminders (Android notifications, POST_NOTIFICATIONS); Learn Stage 1 "Foundations" (7 lessons, Read→Listen→Practise→Reflect) + 3 Teachings talks with transcripts; posture & preparation cards; Calming Shawl voice pre-rendered for all 138 cues (8.6 MB, bundled as b64; TTS fallback only).
- Manu overrides: Satsang Library (data-driven catalogue, category + duration filters + search, every entry opens a real session/talk/routine/posture class) and Sit Together (Sun 06:30 + Wed 19:30 IST, countdown, synchronized shared silence aligned to wall clock, 10-min reminder; `ROOM_URL`/`SIT_ROOM_URL` null with honest copy until Manu supplies a real room link + host).
- Push pending (parent handles approval): Android 158 files, web 8 files. Lists: `~/workspace/kriya-android-push/push-list-2026-12-12.txt`, `~/workspace/kriya-breathing-push/push-list-2026-12-12.txt`. Staging mirrors verified byte-identical to project files.

## 2026-12-12 — v0.2.0 Product Panel 10x implemented locally; release GREEN; push pending

- Scope implemented per `PRODUCT-PANEL-10X-VERDICT.md` in Android
  (`versionName 0.2.0`, `versionCode 2`) with web PWA mirror where
  feasible. Nothing pushed and nothing committed in this pass; parent
  handles approval/push.
- Trust: diary encrypted at rest (AES-256-GCM, AndroidKeystore) in
  `noBackupFilesDir`, excluded by backup/data-extraction rules with
  legacy plaintext migration; session foreground service
  (`mediaPlayback`) + MediaSession + audio focus + pause/end
  notification; WorkManager reminders/win-back/Sunday introspection +
  `BOOT_COMPLETED` receiver; R8 + `shrinkResources`; TalkBack semantics
  on the session screen; 5 unit-test files.
- Experience/growth: OFL serif + humanist fonts, OKLCH light/dark
  tokens, Dark Temple session scene, Liquid Gold 2.0, darshan and
  completion ceremonies, breath haptics, ambient beds with ducking and
  Voice/Ambience sliders, bottom nav Home·Library·Learn·Diary, Library
  shelves, Learn path map, custom line icons, medallion-as-medallion
  Home; 3-screen onboarding, contextual Today's Sitting, completion
  chain, darshan share cards + deep links, 3-day lapse win-back,
  Glance widget + app shortcuts, 40-Day Sankalpa Offering, local-only
  funnel counters + Your Journey stats.
- Content: versioned JSON packs in `app/src/main/assets/content/`
  (mirrored in `content-export/`): 28 lessons (Stages 1–4), 24 guided
  sessions from PUBLIC-DETAILED KB entries, 11 talks, 117 Sacred
  Calendar events for 2026–2027, 51 cited KB excerpts. Access audit:
  guided 24/24 PUBLIC-DETAILED; lessons 21 PUBLIC-DETAILED / 5
  PUBLIC-DESCRIBED / 2 INITIATION-ONLY closed-door (info-only, never
  procedural). Adaptive Sadhana Plan with guided-to-silent fade,
  Reflection Companion, Ask the KB with citations, honest no-coverage
  and closed-door handling. Cotax refresh URL is a placeholder
  constant (`https://cotax-content.example.com/kriya`) with a Caddy
  PQC-TLS note; bundled packs are the offline fallback.
- Voice: Calming Shawl (`avocado_v2:vd3_qvd_04433`, speed 90).
  English bundled clips 198 (88 Stroke/number cues above 8 unused by
  current programs and intentionally not rendered); Hindi bundled
  clips 285/286 applicable (1 not applicable); 8 new talks bundled as
  `talk_<id>.mp3` narration, 3 original talks remain TTS. Hindi text
  is faithful but not native-editor reviewed.
- Monetization: Play Billing 7 code for `premium_annual`,
  `premium_monthly`, `founding_lifetime`; annual-first paywall
  (₹1,999/yr hero, ₹299/mo anchor, Founding Lifetime ₹4,999 strip,
  "your daily sitting stays free"); entitlement manager with local
  cache + Restore Purchases; honest pre-launch degradation until Play
  products exist. Grace/hold/pause remain server truths until the
  cotax entitlement mirror + RTDN land. Launch package in `launch/`
  (listing/ASO, Data Safety draft, privacy policy + HTML, screenshot
  plan, closed-test plan, billing integration notes).
- Web mirror reconciled to Android content on 2026-12-12:
  `learn-data.js` regenerated (28 lessons, 40 quotes, 11 talks,
  Hindi for all quotes/lessons), `kb-data.js` regenerated (51
  excerpts, 117 dated calendar events), technique wave aligned to
  the Android PUBLIC-DETAILED set (Nabhi/Sodarshan/Nadi/Kapalabhati/
  Pawan/Nada/Shabda/Bhramari/Ujjayi guided entries removed; Sushumna
  Darshan, Prana Ahuti, Swaroopa Darshan, Golden Egg, Utthan, Om
  Japa, Vipareeta Karani, Sitkari, Meditation Basics added), free set
  aligned to Eight-Stroke + Sitali + Hong-Sau + Long Deep (safe
  alternative), closed-door lessons free/info-only, Ask KB
  closed-door procedural guard added, SW cache `kriya-breathing-v10`.
  Node syntax checks pass for all web JS; referenced technique/lesson
  IDs validated with zero bad refs. Web talks listen via browser TTS
  (Android carries the bundled narration); web diary stays local-only
  with export/delete and no web encryption.
- Verification (local, sandbox workarounds as above):
  `:app:compileDebugKotlin` BUILD SUCCESSFUL;
  `:app:testDebugUnitTest` BUILD SUCCESSFUL — 29 tests, 0 failures
  (DayLogMath 7, DiaryCrypto 6, SitTogether 4, RetentionLogic 5,
  Programs 7);
  `:app:assembleRelease :app:bundleRelease` BUILD SUCCESSFUL in
  7m 16s (R8 + shrinkResources on).
- Signed APK: `~/workspace/your_files/kriya-breathing/KriyaBreathing-v0.2.0.apk`
  (81,261,861 bytes; SHA-256
  `f49328249eb7db19767bb107cb085d9ed2dbc309ecf87772158170fc68882a66`;
  package `com.kriyabreathing.app`, versionCode 2, versionName 0.2.0;
  apksigner verify OK, v2+v3 schemes; zipalign OK; signer
  CN=Kriya Breathing). AAB:
  `app/build/outputs/bundle/release/app-release.aab` (71,087,929
  bytes; SHA-256
  `308a5f4c6ff27cc9e42cfceb30bf5842c418a8715b15043e2e2a6cb5c828eac2`).
  The 78 MB APK size is dominated by bundled Hindi/English voice and
  talk narration; Play delivery should use the AAB.
- Staging synced byte-identical (620 Android files, 18 web files;
  zero mismatches). Push lists: Android
  `~/workspace/kriya-android-push/push-list-v020-all.txt` (461 files:
  99 source/content/docs in `push-list-v020-a01..a04.txt`, 362 b64
  assets in `push-list-v020-b01..b15.txt`, each ≤25 files); web
  `~/workspace/kriya-breathing-push/push-list-v020-all.txt` (10
  files). `workflow/build-kriya-android.yml` is included as a
  reference copy under `kriya-android/workflow/`; the live
  `.github/workflows/` change (test gate + AAB/APK steps) must be
  applied via Manu's Chrome because the connector cannot push
  workflow files.
- Known deferrals/caveats: Play products, closed test (12 testers ×
  14 days), Play App Signing enrollment, keystore offline backup,
  privacy URL hosting + placeholder completion, real cotax content
  endpoint, Sit Together live room link + host, Hindi native review,
  panchang verification of approximate lunar dates, and Manu's phone
  tap-test all remain Manu/parent steps. v0.1.0 Google backups may
  already contain plaintext diary; Keystore invalidation reads the
  diary empty by design.

## v0.2.0 CI verified — 2026-12-12 late
- All v0.2.0 pushes landed (source a01–a04, assets b02–b14, then chunked fix pushes: 8 oversized talk .b64 files >2.9MB split into .partNN chunks + decode-assets.sh reassembly; b01 re-pushed in byte-chunks; web 10 files).
- CI run #67 GREEN (3m21s, commit 7dc0f17) — first success since #11; runs #12–#66 failed only on partial-push states (e.g. PanelSoundManager not yet pushed).
- CI published the v0.2.0-built APK (77.4MB) onto the kriya-android-v0.1.0 release asset (workflow still targets that tag; asset name still says v0.1.0). Renaming the workflow release tag to kriya-android-v0.2.0 requires the Chrome workflow edit (prepared copy: kriya-android/workflow/build-kriya-android.yml).
- Signed v0.2.0 APK delivered to Manu in chat; phone test pending.

## v0.3.0 — "Babaji breathes with you" + Google account + audit fixes — 2026-12-13

### Breathing figure (Manu's direction: Babaji breathes and guides)
- New `session/BreathMotion.kt`: maps the session phase clock to a
  breathing state (fullness, airflow, amplitude, kind). Guided BREATH
  steps lerp fillFrom→fillTo (ease-in-out inhale, ease-out exhale);
  holds rest full/empty with a tiny settle; PULSE techniques
  (Kapalabhati/Breath of Fire, Sat Kriya) run exhale-first quick
  cycles at reduced amplitude; stillness/mantra/calibration use a
  natural 5.5s-in/5.5s-out loop. Eight Stroke accumulates eight
  small rises into one long exhale.
- `SessionEngine` now publishes breath fields on the same clock as
  cues/haptics. New `ui/BreathingFigure.kt` replaces `FillFigure`:
  the medallion Babaji himself expands (chest/shoulders rise, slight
  upward drift), chest glow brightens on inhale, golden motes stream
  toward the nose anchor on inhale and drift down on exhale, aura
  blooms phase-locked; the rising gold fill is demoted to a faint
  spine whisper at peak only. Warm gold grade; face unaltered.
  Reduced-motion falls back to gentle aura pulse. Pose artwork
  (Sat Kriya, Antar Naad) breathes the same way via nose anchors.
- Medallions idle-breathe subtly (Home hero, technique detail,
  completion, onboarding, silence setup). Copy updated: "Babaji
  breathes with you."
- Web PWA mirrors this: rig breath transform + air particles driven
  by the web phase clock, Silence screen 11s breathing loop, idle
  emblem breathing; SW cache `kriya-breathing-v11`.
- Tests: `BreathMotionTest` (11) covers Eight Stroke accumulation,
  holds, pulse direction, natural loop, range checks.

### Google Sign-In (optional account)
- Android Credential Manager `GetGoogleIdOption` with Web client ID
  `631250408398-9lek27c3dl4p9no506d4k7btn5geel62.apps.googleusercontent.com`
  (project kriya-breathing 631250408398; consent External/**Testing**
  — only test users can sign in until Manu publishes it).
- Account is optional forever; free core never gated. Profile stored
  locally (DataStore); entitlement-identity seam keyed by Google
  `sub`, `serverVerified=false` (no backend yet; cotax mirror later
  must verify server-side before trusting it).
- ID-token validation fails closed: aud, iss, exp, email_verified
  checked client-side; stale profile silently re-authenticates on
  launch or signs out locally. Raw token never stored.
- In-app account deletion (Go-Live A3): sign out + clear account +
  clear all local data + cancel reminders; Play subscription
  cancellation note + Manage-subscriptions link. Privacy policy and
  Data Safety draft updated (diary never uploaded/synced).
- Web PWA: GIS sign-in with the same client ID; account card in
  Journey; delete clears all `kb-` storage + IndexedDB.
- Tests: `AccountStateTest` (state transitions, token validation).

### Security audit fixes (SECURITY-AUDIT-2026-12-13.md)
1. H1 Hindi reachable: Settings "Guide voice language" EN/हिन्दी
   wired to `Prefs.setLanguage`; Hindi plays only with Premium.
2. H2 Talks gating: 3 original Teachings talks free, 8 narrated
   Premium — library flags, open-action gate, and TalkDetail render
   gate all enforce it; paywall copy matches exactly.
   (`TalksGateTest` added.)
3. M1 Data Safety truth: INTERNET + ACCESS_NETWORK_STATE declared
   (merged via Play-services libs); no first-party data sent.
4. M2 `network_security_config.xml`: cleartext off, system CAs;
   pinning-ready structure for the future cotax host.
5. M3 ID-token validation (above).
6. M4 Entitlement cache encrypted (TokenVault AES-256-GCM), fails
   closed to FREE; legacy plaintext keys cleared on first read.
7. M7 `app/artwork-b64/checksums.sha256` (511 assets);
   `tools/decode-assets.sh` fails the build on mismatch.
- Deferred (Manu/parent): publish OAuth consent screen, voice
  licence decision, Play Console products/testers/declarations,
  CI workflow Chrome edit, keystore 3-2-1 backup, dependency scan,
  tablet screenshots, FLAG_SECURE on Diary/Account (audit L1/L2).

### Build environment notes (2026-12-13)
- AGP 8.9.3 + Gradle 8.11.1 (`~/workspace/android-toolchain/gradle-8.11.1`);
  offline resolution via local Maven mirror
  (`~/workspace/android-toolchain/local-maven`) + init script;
  `JAVA_TOOL_OPTIONS="-Djava.net.preferIPv4Stack=true"` required for
  the daemon handshake. versionCode 4 (store-readiness pass),
  versionName 0.3.0.
- Staging: `~/workspace/kriya-android-push/push-list-v030-*.txt`
  (a01–a04 sources, b01 checksums; talk .b64 parts unchanged from
  v0.2.0) and `~/workspace/kriya-breathing-push/push-list-v030-01.txt`
  (6 web files). `FillFigure.kt` ships as a tombstone stub
  (push tooling cannot delete; delete in a follow-up commit).

### v0.3.0 build verification — 2026-12-13 (final)
- Unit tests: **78/78 PASS** (13 classes: AccountState 15,
  BreathMotion 11, Programs 7, DayLogMath 7, DiaryCrypto 6,
  ContentPack 5, DeepLinkValidation 5, RetentionLogic 5,
  DiaryExport 4, SitTogether 4, TokenVerifierGuard 4, Contrast 3,
  TalksGate 2). Two initial failures (ContentPackTest.manifestParses,
  DiaryExportTest.jsonExportRoundTrips) were the android.jar org.json
  stub shadowing the real test dependency; fixed by classpath reorder
  in `app/build.gradle.kts` testOptions + unchained JSONObject puts in
  DiaryExport.
- `:app:assembleRelease` BUILD SUCCESSFUL (R8 + shrink; 13m18s).
- Signed APK: `~/workspace/your_files/kriya-breathing/KriyaBreathing-v0.3.0.apk`
  (81,377,694 bytes; SHA-256
  `3fb9ec7731961fba5867a1b3697f0d90a97e730212ccf74e6c793087ab264a96`;
  versionCode 4, versionName 0.3.0, targetSdk 36; apksigner verify OK,
  signer CN=Kriya Breathing, cert SHA-256
  a1214b61ce72cf3f65bd0204a67f52bf18d3800ad5dbb7e6ee74286396e9e586).
- Build ran in an isolated copy (`~/workspace/kriya-build-v030/`,
  source-identical to the project) because a parallel builder's
  fetch loop in the original directory was SIGTERM-ing JVMs; the
  signed APK is built from the same source as the project tree.
- Staging re-synced byte-identical after final fixes; push lists
  regenerated: `push-list-v030-a01..a06.txt` (132 files) +
  `push-list-v030-b01.txt` (checksums), 133 total, verified 0
  mismatches against the project.

### v0.4.0 — Graphics overhaul + commercialization (2026-12-13)

Manu's verdict: Babaji pictures "still way too AI slop graphics…
2019 graphics"; "remove all the AI slop… make it more
commercialized… we have to be guys who will actually able to sell
this."

**Slop audit** (`SLOP-AUDIT-V040.md`): every visual asset viewed and
scored. Pre-overhaul: medallion/front/calm 3/10, Sat Kriya 3/10,
Antar Naad 3/10, store icon 3/10, feature graphic 4/10, masks
2–4/10. Cross-cutting: identity drift (≥4 different Babajis),
plastic gold, malformed hands/feet, 414px softness, unfaithful
masks.

**Generation route closed:** text-to-image generation of new Babaji
portraiture was refused by the media tool (2026-12-13); per the
refusal's standing instruction it was not retried or routed around.
Pivot: restoration-and-recomposition pipeline
(`artwork-v040/build_artwork.py`) — the most natural existing
source (fusion hero) segmented and recomposed as a 1600px temple
medallion with a code-drawn lotus halo; poses re-treated as
antique-brass duotones on temple grounds (moon disc for Antar
Naad); faithful silhouette masks regenerated; anchors re-measured
(FRONT crown 0.157, nose 0.251, heart 0.497/0.470, navel 0.624,
fillBase 0.860); Manu's uploaded medallion restored as
`art_classic` and surfaced in Settings ("The classic medallion").

**Slop panel (5 judges × 3 rounds):**
- Round 1: J1 3.5, J2 3.8, J3 3.0, J4 4.5, J5 4.5 → **avg 3.86**
- Round 2 (lotus halo, calm/peak split, icon crop, seamless
  frames): J1 5.0, J2 4.5, J3 5.0, J4 4.9, J5 4.9 → **avg 4.86**
- Round 3 (full-figure icon, feature text clear, tofu fixed,
  library hands uncropped, Antar Naad tabs removed): J1 5.6,
  J3 5.0, J5 5.0 → **avg 5.2**. Judges converged on legitimizing
  the gold backdrop sheet as a deliberate prabhavali arch —
  applied (pointed aureole arch + gold border, sheet darkened
  inside it, left tab removed) plus paywall text-overflow fix;
  final verification judge scores in the delivery report.
- Honest ceiling: the panel's ≥9 target was NOT reached. The
  restoration ceiling is the source material itself — identity
  drift between the photoreal hero and the two illustrated poses,
  and source-level hand/face detail, cannot be fixed without
  regeneration (refused) or commissioned artwork. Three attempts
  to excise the gold backdrop sheet behind the hero each damaged
  hair/shoulders worse (documented in the pipeline). Recommended
  next step: commission one consistent photoreal master set, or
  Manu-approved generation route.

**Commercialization:** temple-door paywall (arched `art_peak` hero,
benefit art strip, explicit trial terms; prices remain
Play-sourced only); final 512 icon + 1024×500 feature graphic;
5 screenshot marketing frames from real artwork/copy (no emulator
available — device captures still required at submission);
onboarding trust line + larger medallion; adaptive launcher icon
from new art + legacy mipmaps; temple-dark splash (values-v31);
widget medallion; share-card ring aligned; listing final pass
(benefit-led short description, v0.4.0 what's-new).

**CI fix (runs #68–#86):** workflow Gradle pin fixed to 8.11.1 by
parent; run #86's 49/49 test failures root-caused to the org.json
classpath-sort hack snapshotting the test classpath at
configuration time (app classes missing on clean builds). Fixed
with execution-time reorder (`doFirst`) in `app/build.gradle.kts`;
`gradle/wrapper/gradle-wrapper.properties` added (8.11.1).
Verified clean-environment: 78/78 PASS.

**Build verification:**
- Unit tests **78/78 PASS**, `lintRelease` clean,
  `:app:assembleRelease` BUILD SUCCESSFUL.
- Signed APK: `~/workspace/your_files/kriya-breathing/KriyaBreathing-v0.4.0.apk`
  (83,082,139 bytes; SHA-256
  `632a3d5abd69aa21e3b80fc949f6a5d8cddf809ae602929991a0cab3ddb6014a`;
  versionCode 5, versionName 0.4.0, targetSdk 36; apksigner OK,
  cert SHA-256 a1214b61… same key as v0.2.0/v0.3.0 — installs as
  update).
- Note: the shared local Gradle home
  (`~/workspace/android-toolchain/gradle-home`) has a corrupted
  worker cache (test executors die with resultProcessor NPE);
  builds used the clean `~/workspace/kriya-clean-ci/.guh` home.
  CI (fresh env) is unaffected.
- Web mirror: new portrait in assets-data.js, icons refreshed,
  SW cache `kriya-breathing-v12`.
- Staging synced; push lists `push-list-v040-a01..a03.txt`
  (33 files) + web `push-list-v040-01.txt`; notes in
  `PUSH-NOTES-v040.md`. Store-asset PNGs stay local for Play
  Console. Not pushed (parent handles).

## v0.4.1 (2026-12-13) — task-removal stop fix (Manu: "once the app is removed from the background it should also stop")

**Root cause:** `SessionForegroundService` returned `START_STICKY`
with no `onTaskRemoved` and no `stopWithTask`, so swiping the app
from recents kept the process alive under the foreground service;
`SessionEngine` runs on its own coroutine scope and `KriyaVoice`
plays through the application context, so the session kept speaking
headlessly and the service would resurrect after a kill.

**Fix:**
- Manifest: `android:stopWithTask="true"` on the session service.
- Service: `onTaskRemoved` → `ActiveSessionRegistry.terminateAll()`
  + full stop (WakeLock, audio focus, MediaSession STOPPED/inactive,
  notification removed); `START_NOT_STICKY` everywhere; null/unknown
  intents with no live session stop the service; MediaSession
  play/pause guarded when no session is live.
- New `platform/ActiveSessionRegistry` (pure Kotlin): engine, guide
  voice and ambience register stoppers; termination runs each once,
  exception-safe, idempotent.
- MainActivity: registers engine/voice stoppers; composition
  disposal now stops engine + service before voice shutdown;
  `onDestroy` with `isFinishing` terminates everything.
- SessionScreen: ambience registers a stopper and stops outright
  when the session is not running (previously only paused).
- `KriyaVoice`: SoundPool stream ids tracked so `stopSpeaking()`
  cuts bells/breath sounds mid-ring; implements new `VoiceOutput`
  interface.
- `SessionEngine`: depends on `VoiceOutput`, injectable dispatcher;
  `stop()` clears skip flags and is documented terminal/idempotent.
- Resurrection audit: WorkManager workers + BootReceiver +
  AlarmManager fallback only post opt-in reminder notifications;
  no receiver/worker/widget starts a session or service. No
  `START_STICKY`/`START_REDELIVER_INTENT` remains.
- Tests: `ActiveSessionRegistryTest` (4) + `SessionEngineStopTest`
  (6) — stop idempotency, silence-after-stop, task-removal path.
- versionCode 6 / versionName 0.4.1.

**Stop behaviour:** back-out of session / End → engine, voice,
bells, ambience, service, notification, WakeLock all stop. Home
button / screen off → session continues (foreground service, by
design) with Pause/End in the notification. Swipe from recents →
everything stops terminally, nothing restarts. Force-stop →
process killed by Android; service does not resurrect.

## v0.5.0 — Navigation + onboarding redesign (2026-12-14)

Manu's direction: before choosing what to do, the app asks who you
are — after optional Google login, "what shall we call you", your
age, stored — then loads into three sections: Breathe, Learn,
Connect. Design brief: `DESIGN-BRIEF-V050.md`.

**Welcome flow** (`ui/WelcomeFlow.kt`, replaces the v0.2.0
choice-first onboarding; `Onboarding.kt` tombstoned): breathing
medallion → Sign in with Google (primary) / Continue without
account (honest: practice fully free either way) → "What shall
Kriyaba call you?" (prefilled from Google, editable, Prefer-not-
to-say path) → age **band** picker (Under 18 / 18–24 … 65+ /
Prefer not to say; "a range, never your birth date") → Under-18
DPDP notice step → "What brings you to Kriya?" (Calm mind /
Deeper meditation / Learn the path / Daily discipline, skippable)
→ "Welcome, {name}" → Breathe.

**Profile** (`data/Profile.kt`, `Prefs.profile`): name, age band,
intention, Google sub seam; stored as TokenVault ciphertext
(AES-256-GCM) in DataStore; editable in Settings → Profile;
erased by account deletion / delete-all-data. Returning users
skip the flow; v0.4.x users see it once as migration (prefilled
from Google profile; practice history untouched).
Personalization: time-of-day greeting with name; Today's Sitting
fallback + Breathe shelf order follow intention; 55+ and under-18
profiles get gentler defaults (Energizing last, caution practices
last, shorter default sits).

**Age/DPDP handling:** under-18 band → account sign-in and
Premium purchase closed with guardian-consent copy (welcome,
Account screen, paywall all show the notice; signing in then
declaring under-18 signs the device out); free practice fully
available; nothing stored beyond local preferences. No fake
consent flow. Privacy policy + Data Safety draft updated.

**Three-section IA** (bottom nav: Breathe · Learn · Connect;
Settings/Profile via header name chip on every section):
- Breathe: greeting + Today's Sitting, quote, adaptive plan,
  techniques by shelf (Foundations / Energizing / Deepening /
  Stillness, intention-ordered), Sit in Silence, Sadhana
  routines, 40-Day Sankalpa, initiation-only info entries.
- Learn: path Stages 1–4, Teachings talks, Ask the KB, Sacred
  Calendar, Posture & preparation classes.
- Connect (new `ui/ConnectScreens.kt`): Sit Together (next-sit
  countdown), Satsang Library, Spiritual Diary + Reflect,
  Your Journey (7-day average + weekly view), presence
  reminders, share today's blessing.
- Global: session player, completion chain, paywall, settings,
  account — reachable from all sections. Deep links remapped
  (old actions still land correctly; new open_breathe/learn/
  connect), widget → Breathe, shortcuts gain Learn + Connect.
  `IaMap` + `IaMappingTest` assert every route is mapped —
  nothing from v0.4.0 was dropped.

**Verification:** unit tests **107/107 PASS** (19 new:
ProfileLogicTest 16 — codec, migration decisions, age gate,
greeting, ordering; IaMappingTest 3), `lintRelease` clean (Hindi
translations added for new strings), `:app:assembleRelease`
BUILD SUCCESSFUL. Clean-environment run (fresh Gradle home; the
sandbox's local-maven mirror init script only substitutes for
blocked network — the v0.4.0 classpath fix lives in
build.gradle.kts, so CI behaviour is proven). Signed APK:
`~/workspace/your_files/kriya-breathing/KriyaBreathing-v0.5.0.apk`
(83,102,619 bytes; SHA-256
`c31d2d42c52e1fcec763734b66930a04799aa7803e25f2a588f6884df4e39089`;
versionCode 7, versionName 0.5.0 — code 7 because v0.4.1 took 6;
targetSdk 36; apksigner OK, cert a1214b61… same key — installs
as update).

**Web mirror:** same welcome flow (localStorage profile) +
Breathe/Learn/Connect nav + hash routes (old hashes remapped);
SW cache `kriya-breathing-v13`; node --check clean; 75-check
logic harness green. Push list `push-list-v050-01.txt`.

**Staging:** Android `push-list-v050-a01.txt` (26 files),
notes in `PUSH-NOTES-v050.md`. Not pushed (parent handles).
Manu-side items unchanged: phone test, OAuth publish, Play
Console, voice licence, keystore backup, artwork decision.

## v0.7.4 (2026-12-20) — friction fixes from usability report
Manu approved fixing the top friction list from FEATURE-USABILITY-REPORT-2026-12-20.md.
- Welcome: हिन्दी/English chips on step 0 (locale applied via attachBaseContext,
  values-hi surfaces on English-locale phones; bundle language split disabled);
  "Breathe first, tell Kriyaba later" escape → deferred profile + immediate
  3-min Hong-Sau; age skippable with why-line; disabled Continue explains itself.
- Settings gear (48dp) in all section headers; Settings reordered
  (Practice/Language → Profile → AI → data → Account → About).
- Learn Continue goes straight into lesson (sheet only locked/completed).
- Session chrome: no auto-hide when paused or 55+; End = 48dp button;
  one-time first-session hint.
- Defects fixed: Hindi lesson Listen speaks the 28 Hindi scripts; Hindi daily
  quote surfaces (Breathe/Connect/completion/Stats/widget/share).
- Sit Together off-hours primary = reminder; "room is open" overclaim removed.
- Breathe shelves de-duplicated (sit-now = curated 6; categories list each once).
- Kriya Talk copy honest ("The first Kriya Talk", roster=1).
- Web: caution before gate, FREE_TECH_IDS unified, privacy corrections
  (Premium tense, GIS disclosure, contact), Sit Together honesty, welcome
  हिन्दी chip + Breathe-first + age skip, SW kriya-breathing-v15.
Verification: 190/190 unit tests (14 new FrictionFixesTest), lintRelease
0 errors, assembleRelease green. Signed APK v0.7.4 (versionCode 14,
85,986,372 bytes, SHA-256
9776b116b29f6c83ab0dc340f3ec356f9dd707cfd84259fd46c4994d42758e11,
cert a1214b61… same key). Phone test owed: language-chip recreate,
header width narrow phone, hint placement, Breathe-first chain.
Deferred: full Hindi UI localization of ~91 hardcoded strings; web
Talk-with-Kriyaba parity (L); stale web harness refresh.

## v0.8.0 (2026-12-21) — visual upgrade (Manu approved 2026-12-21 00:04 IST)
Ultra-realistic 3D Babaji master set implemented Android + web.
- 21 new renders processed to 1200x1200 WebP q80 (1,860,542 B total):
  hero, inhale/exhale crossfade pair, closeup, cave, spine, 12 poses
  (Sat Kriya, Antar Naad, Kirtan, Nadi, Bhramari, Sitali, Sitkari,
  Shambhavi, Trataka, Vipareeta, palms-up, Energization), 3 scenes
  (Sit Together, diary, Learn). b64 + checksums 524->545, decode verified.
- Session figure: phase-driven inhale<->exhale crossfade (alpha=eased
  BreathMotion fullness, scale 1.0->1.02, glow follows fullness, holds
  freeze exactly with glow pulse); pose techniques show pose render with
  gentle scale/glow; reduced-motion = still image. TechniqueVisual map:
  every guided technique mapped F1 slow/F2 stillness/F3 staircase/F4 pump;
  restricted info entries = still cave emblem only, never animated.
  BreathMotion: F3 stepped easing (plateau), F2 micro swing, holds exact
  freeze; BoF equal in/out (default 1/s beginner, classic 2/s selectable),
  Sat Kriya 0.8/s. Bhramari/Nadi poses registered unmapped (no such
  technique in app) rather than inventing sessions.
- Screens: welcome=cave, Breathe home=idle breathing figure, detail=pose,
  Learn/talks=learn scene, Sit Together=circle scene, diary=lake scene,
  Talk with Kriyaba=closeup, paywall hero=hero (Premium still hidden).
- Web mirror: assets-data-2.js (21 embedded), session crossfade figure,
  scene banners, SW kriya-breathing-v17; node --check clean, jsdom verify
  pass, stale harness 23/7 unchanged.
Verification: 204/204 unit tests (8 new VisualUpgradeTest; gradle test
executor needs -Djava.net.preferIPv4Stack=true in sandbox), lintRelease
0 errors, assembleRelease green (clean build). Signed APK v0.8.0
(versionCode 16, 88,322,402 bytes, +1,864,877 vs v0.7.5, SHA-256
912791aba4fb8526dfc40ffc58e1ec2da295f30e7dac36465923cdb46672cfe4,
cert a1214b61… same key).
Push lists: Android push-list-v080-a*.txt (includes v0.7.5 files — that
push was interrupted/unconfirmed, union included), web
push-list-v080-01/02.txt. Not pushed (parent handles).
Owed: phone visual test (figure framing/anchors are centred estimates,
Antar Naad/Nadi/Shambhavi renders accepted as-is), backend deploy SSH flip.
