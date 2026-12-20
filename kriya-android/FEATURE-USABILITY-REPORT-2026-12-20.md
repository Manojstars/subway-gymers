# Kriya Breathing — Full Feature Test + Usability Report (2026-12-20)

Manu's order: "do a test on all features - and come up with report on how easy users can use the features and many."
Surfaces: Android v0.7.3 (versionCode 13), web PWA, Kriyaba backend (live pilot = OLD unfixed build; gate fixes undeployed, SSH blocked).
Method honesty: no emulator/device in this environment. Statuses: EXECUTED (ran today) / CODE-TRACED (path read end-to-end) / NEEDS-DEVICE (Manu's phone is the proof). Nothing was fixed, pushed, or deployed in this pass.

## Executive summary

- **Feature count: 47 user-facing features** inventoried (Android 33 feature areas + web-only deltas; content: 24 guided techniques + Sit in Silence, 9 initiation-only info entries, 28 lessons / 4 stages, 11 study talks, 1 Kriya Talk, 40 quotes, 117 Sacred Calendar events, 70 Satsang Library entries, 51 Ask-KB excerpts, 483 voice cues incl. 285 Hindi, 2 curated routines + builder, 5 shortcuts, 29 routes).
- **Tests executed today: Android 176/176 unit tests PASS** (26 classes, JUnitCore on v0.7.3 release classes), lint 0 errors (83 warnings, release report). Web: node --check 8/8, data/static harness 14/14; stale 3-Dec jsdom harness 20 pass / 10 fail (un-triaged). Backend live probes (2 requests): health 200 (verbose = old version proof), chat 200 in 6.3s, no security headers (old version proof).
- **Overall ease score: 7.4 / 10.** Core loop (Today's Sitting → session → completion) scores 8–8.5. Losses are at the edges: welcome gates the first breath, Hindi wayfinding buried, invisible Settings entry, Sit Together inert off-hours, Learn Continue opens a sheet.
- **Real defects found: 2 code defects** (Hindi lesson Listen dead code; Hindi daily quote never surfaces) + web gaps (no Talk with Kriyaba on web; premium gate before safety caution; privacy-page inconsistencies) + known blockers (backend deploy, OAuth Testing, voice/art licence).

## 1. Feature inventory + test results

### Android — Global / first run
| Feature | Entry | Status |
|---|---|---|
| Welcome flow (Google/continue → name → age band → under-18 DPDP → intention → welcome) | Fresh launch | CODE-TRACED + logic EXECUTED (ProfileLogicTest 16) / render NEEDS-DEVICE |
| Google sign-in (optional forever, fail-closed token checks) | Welcome 1 tap | Logic EXECUTED (AccountStateTest 15) / NEEDS-DEVICE; **blocked for public — OAuth consent in Testing** |
| Profile edit (encrypted, under-18 signs out) | Header chip 1 tap | CODE-TRACED / NEEDS-DEVICE |
| Nav Breathe/Learn/Connect + chip + scene theme toggle | 1 tap | CODE-TRACED / NEEDS-DEVICE |
| Session player (pause/end, sound panel voice+ambience sliders, haptics, 3-way panel exit) | Detail→Begin | Logic EXECUTED (Panel 4, EngineStop 6, BreathMotion 11, Radiance 5) / audio NEEDS-DEVICE |
| Swipe-away stop | Recents swipe | Registry EXECUTED / NEEDS-DEVICE |
| Completion chain (reflect→diary, rest, tomorrow-arm, share card) | Session end | CODE-TRACED / NEEDS-DEVICE |
| Settings (language EN/हिन्दी, voice, AI consent, export/delete, links, classic medallion) | Chip 1 tap | CODE-TRACED / NEEDS-DEVICE |
| Account + in-app deletion | Settings 2 taps | Reducer EXECUTED / NEEDS-DEVICE |
| Paywall-hidden state (all gates open, no upsell) | Absence | EXECUTED (PremiumConfigTest 10) |
| Hindi voice (285 recorded cues + TTS fallback) | Settings | CODE-TRACED / ear NEEDS-DEVICE |
| Widget (quote, Sit now, next-sit) | Home screen | CODE-TRACED / NEEDS-DEVICE |
| Deep links (9 actions, validated) | External | EXECUTED (5 tests) |
| Presence reminders + win-back + Sunday introspection | Connect 2 taps | Logic EXECUTED / delivery NEEDS-DEVICE |

### Android — Breathe
| Feature | Status |
|---|---|
| Greeting + Today's Sitting + quote + adaptive plan + Today's Kriya Talk card | CODE-TRACED / NEEDS-DEVICE |
| Sit-now shelf (24) + 4 shelves (Foundations 6, Energizing 5, Deepening 11, Stillness 2) + 9 info entries | CODE-TRACED / NEEDS-DEVICE |
| Technique detail (minutes, Short/Std/Long, posture, per-technique options, 8 caution gates) | Programs EXECUTED (7) / NEEDS-DEVICE |
| Sit in Silence (5–60 min, ambience beds) | CODE-TRACED / NEEDS-DEVICE |
| Routines (2 curated 23-min + builder + chained run) | CODE-TRACED / NEEDS-DEVICE |
| 40-Day Sankalpa | CODE-TRACED / NEEDS-DEVICE |
| Adaptive plan (7-day, fade-to-silence) | CODE-TRACED (no unit test) / NEEDS-DEVICE |

### Android — Learn
| Feature | Status |
|---|---|
| S-curve roadmap (28 lessons + practice/talk/Kriyaba nodes, unlock+grandfathering, TalkBack order) | EXECUTED (LearnPath 9 + Layout 5) / render NEEDS-DEVICE |
| Lesson Read/Listen/Practise/Reflect | CODE-TRACED — **Hindi Listen defect** |
| Talk detail (11 talks, transcript, 3 free/8 flagged, open while hidden) | Gate EXECUTED (2) / NEEDS-DEVICE |
| Kriya Talk (1 talk "Yaad", dual voice, captions EN/HI/OFF, heard≥90%) | EXECUTED (10) / NEEDS-DEVICE |
| Talk with Kriyaba (consent, mic+barge-in, SSE spoken, report, honesty, under-18 block, offline fallback) | EXECUTED w/ fake transport (Client 12 + Stream 9) / mic+live NEEDS-DEVICE |
| Ask KB (51 cited excerpts, closed-door) | CODE-TRACED / NEEDS-DEVICE |
| Sacred Calendar (117 events; counts independently recomputed ✓) | CODE-TRACED / NEEDS-DEVICE |
| Posture classes (24) | CODE-TRACED / NEEDS-DEVICE |

### Android — Connect
| Feature | Status |
|---|---|
| Sit Together (Sun 06:30 + Wed 19:30 IST, countdown, reminder) | Schedule EXECUTED (4) / NEEDS-DEVICE |
| Satsang Library (70 entries, search + 6 chips + length) | Card logic EXECUTED (5) / NEEDS-DEVICE |
| Diary + Reflect (AES-256-GCM, FLAG_SECURE, export/delete) | Crypto/export EXECUTED (6+4) / NEEDS-DEVICE |
| Your Journey stats (7-day avg, weekly) | Math EXECUTED (7) / NEEDS-DEVICE |
| Share today's blessing | CODE-TRACED / NEEDS-DEVICE |

### Web PWA
Welcome/profile, 3-tab nav (18 views, legacy hashes remapped), 25 techniques + 5 info, session player (rig, device-TTS cues), Silence, routines, Learn 28, talks/library 11 (TTS transcripts), Sit Together (SIT_ROOM_URL=null honest placeholder), diary (localStorage, disclosed), stats/Sankalpa, settings, Hindi partial (lesson listen scripts + cue substitution; chrome/talks English), Google GIS (claims validated), honest free copy, SW v14 offline, calendar/Ask-KB/posture, account deletion. **Absent on web: Talk with Kriyaba AI chat** (no UI/endpoint; CSP would block it) — biggest parity gap.
Executed: node --check 8/8; data harness 14/14 (4 stages/28 lessons/11 talks/40 quotes/51 KB/117 events/3 tabs/SW assets). Stale jsdom harness 20/10 — failures un-triaged (some stale expectations; Antar-hands/voice-cue/chrome-fade may be real regressions).

### Kriyaba backend (live = OLD build)
Probes (2 requests, 20 Dec ~15:27 IST): GET health 200/1.93s verbose payload (config leak = old proof); POST chat 200/6.26s sensible reply, model qwen3-8-flash; headers: no security headers (old proof). Live-exposed until deploy: initiation-only KB text sent to providers (H4), no daily cap, weak session IDs, no body cap, root Docker, 0.0.0.0 bind. Fixed code in repo, undeployed (SSH Deny).

## 2. Usability scores (1–10)

D=Discoverability T=Taps C=Copy E=Error/empty A=Accessibility

| Feature | D | T | C | E | A | Overall |
|---|---|---|---|---|---|---|
| Welcome flow | 8 | 4 | 9 | 6 | 6 | 6.5 |
| Breathe home / Today's Sitting | 9 | 10 | 9 | 7 | 7 | **8.5** |
| Technique shelves + detail | 7 | 6 | 7 | 6 | 6 | 6.5 |
| Session player | 8 | 9 | 8 | 8 | 8 | 8.0 |
| Sit in Silence | 7 | 8 | 9 | 7 | 7 | 7.5 |
| Learn roadmap | 8 | 6 | 8 | 7 | 8 | 7.5 |
| Lesson screen | 7 | 6 | 8 | 8 | 7 | 7.0 |
| Kriya Talk | 8 | 9 | 9 | 7 | 8 | 8.0 |
| Talk with Kriyaba | 5 | 6 | 9 | 9 | 7 | 7.0 |
| Connect / Sit Together | 8 | 5 | 8 | 5 | 7 | 6.5 |
| Satsang Library | 7 | 8 | 8 | 9 | 7 | 7.5 |
| Diary / Journey | 7 | 7 | 9 | 9 | 6 | 7.5 |
| Settings / Profile | 4 | 5 | 8 | 7 | 7 | 6.0 |
| Paywall-hidden state | 10 | 10 | 9 | 8 | 8 | **9.0** |

Accessibility: contrast engineered (documented ratios ≥4.5:1 text, OnGold 6.86–8.31:1); primary targets generous (54dp CTA, 58dp pause, 64dp+ nodes). Weak: secondary text links ~34–38dp (profile chip, quiet chips, diary Export, session End), unmerged card semantics, ~91 hardcoded English strings vs 167 localized (Hindi UI drift).

**Top 5 easiest wins (protect):** Today's Sitting 1-tap; Premium-hidden zero-upsell; Today's Kriya Talk 1-tap Hindi-default; Kriyaba fallbacks never dead-end; completion+diary warmth.
**Buried/never found:** Ask KB + Sacred Calendar quiet chips, posture classes, Talk-with-Kriyaba doorway, Sankalpa/Routines/Plan below duplicated shelves, diary Export JSON, AI-consent revoke, presence reminders (HH:mm fields), header moon toggle (session scene only — will read as broken dark mode).
**Dead ends:** Sit Together off-hours inert CTA; initiation entries no next step; disabled welcome Continue unexplained; Google sign-in primary while account does ~nothing today.

## 3. Persona walkthroughs

**(a) Stressed beginner, calm in 60s (first install):** Continue without account → prefer-not-to-say → age band (greyed Continue, unexplained — abandon moment) → Calm mind → Enter Breathe → Begin my first sit. **8 taps, ~45–75s — borderline; all pre-sit time is admin.** Tapping gold Google button instead: +30–60s, goal missed. Returning: 1 tap, ~3s. Excellent once sitting.
**(b) Serious Kriya student:** welcome (Learn the path) → Learn tab → Continue opens sheet (confusion) → Begin lesson → Listen → Practise → Reflect → complete ≈16 taps/lesson; first reading ~90s. Talk via Breathe card = 1 tap (~30s); all-talks shelf hides behind 12sp link; path talk nodes locked until predecessors done. Well served on depth/honesty; sheet-tap tax irritates.
**(c) Hindi-speaking elder 55+:** welcome entirely English (needs help/guesswork) ~7 taps → Hindi voice requires name-chip (38dp, no gear — most elders never try) + long scroll past About/Profile/Account → हिन्दी → back → sit. **≈12 taps + 2 scrolls, 3–6 min with help, likely never alone.** Payoff real (Hindi voice, Kriya Talk Hindi default) but menus/safety copy stay English. Sit Together off-hours reads as broken; 4s chrome fade + tiny End risky. **Verdict: Hindi voice ready, Hindi wayfinding not — हिन्दी chip on welcome is the highest-leverage fix.**

## 4. Ranked friction fixes (effort vs impact)

| # | Fix | Effort | Impact |
|---|---|---|---|
| 1 | हिन्दी/English choice on welcome step 0 (+ session panel); localize hardcoded welcome/Breathe/Connect strings | S chip / M full | High — unlocks elder persona |
| 2 | "Breathe first, tell Kriyaba later" escape on welcome; age skippable | M | High — 60s-to-calm |
| 3 | Settings gear + 48dp chip; reorder Settings (Practice/Language first) | S | High |
| 4 | Learn Continue goes straight in (sheet only locked/completed) | S | Medium — saves 1 tap × every step |
| 5 | Session chrome: no auto-hide when paused/55+; End = 48dp button; first-session hint | S | Medium |
| 6 | Wire Hindi lesson Listen (listenFor) + Hindi quote surfaces — real defects | S | Medium |
| 7 | Web: safety caution before premium/free gate; fix FREE_TECHS vs FREE_TECH_IDS mismatch | S | Medium |
| 8 | Sit Together off-hours: show next sit + reminder as primary action, not inert text | S | Medium |
| 9 | De-duplicate Breathe shelves (sit-now vs category repeats) | M | Medium (Manu's "too much information") |
| 10 | Web Talk-with-Kriyaba parity (UI + CSP + backend origin) | L | Medium (parity) |
| 11 | Refresh stale web harness; triage 10 failures | S | Medium (regression safety) |
| 12 | Privacy page corrections (Premium tense, GIS load, stored profile, working contact) | S | Medium (trust/compliance) |

**Manu-side blockers unchanged:** backend cotax deploy (SSH Deny→Ask), OAuth consent publish, production Caddy domain, voice/artwork licence, Sit Together room link, artwork ceiling (panel 5.2), v0.7.3 phone click-through (all NEEDS-DEVICE items above).

**Overall ease: 7.4/10** — protect the core loop; four of the top five fixes are small.

## v0.7.4 fix status (2026-12-20)
FIXED: #1 हिन्दी chip welcome (+session panel; full hardcoded-string
localization deferred), #2 Breathe-first escape + skippable age,
#3 settings gear/48dp/reorder, #4 Learn Continue straight in,
#5 session chrome (paused/55+ no auto-hide, 48dp End, first hint),
#6 Hindi Listen + Hindi quote wired, #7 web caution-before-gate +
free-list unified, #8 Sit Together reminder-primary + honest copy,
#9 shelf de-duplication, #12 privacy corrections. Kriya Talk series
copy honest. Web welcome mirrors #1/#2; SW v15.
DEFERRED: #10 web Talk-with-Kriyaba parity (L), #11 stale harness
refresh (20/10 → 23/7 after caution fix; remaining 7 pre-existing).
190/190 tests, lint 0 errors, signed v0.7.4 APK delivered to parent.
