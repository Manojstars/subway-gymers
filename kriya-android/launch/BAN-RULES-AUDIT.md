> **v0.9.0 update (2026-12-24):** this 2026-12-13 audit is superseded where it claims no INTERNET / no AI. Current truth: INTERNET + RECORD_AUDIO declared; Talk with Kriyaba is consent-gated AI chat (mic, report, under-18 block); Premium hidden (`PremiumConfig.ENABLED=false`) with dormant paywall + DEBUG-only preview declared; entitlement mirror off (empty URL/key); backend endpoint is the Tailscale Funnel test URL pending Manu's production domain. See COMMERCIAL-READINESS-2026-12-24.md for the current verdicts.

# Ban-Rules Audit (Standard §a2, R1–R20) — Kriya Breathing

*Audited 13 December 2026 against GO-LIVE-COMPLIANCE-STANDARD §a2.
Evidence commands were run against the shipped source tree
(`app/src/main`).*

| # | Rule | Verdict | Evidence / fix |
|---|---|---|---|
| R1 | No rival-platform mentions | **PASS** | Grep for apple/ios/iphone/app store in strings + listing: no hits. Screenshots will be Android captures only (SCREENSHOT-PLAN). Icon/feature graphic are original artwork, no device frames. |
| R2 | No "beta/demo" wording | **PASS** | Grep for beta/demo in code, strings, listing: no hits. "7-day free trial" is Play billing language for the subscription trial, not app-status wording. Testing happens on Play tracks. |
| R3 | Declare ALL features incl. dormant/flagged | **PASS after fix** | Dormant inventory declared in REVIEWER-ACCESS.md §5: (1) entitlement server mirror — `COTAX_ENTITLEMENT_URL=""`, verifier fails closed without pinned key, no network in build; (2) debug Premium preview — `BuildConfig.DEBUG`-only, release cannot honour; (3) Google sign-in — `google_web_client_id` empty, UI honestly reports not-configured, gates nothing; (4) ContentPack — bundled assets only, refresh path REMOVED (not merely flagged off); (5) Sit Together live room — `ROOM_URL` REMOVED, shared-silence only. No remote config, no cloaking: the reviewed build behaves identically for all users. |
| R4 | No IPv4 literals | **PASS** | Grep for IPv4 patterns in code/res/build files: no hits. The only endpoints are domain names (github.io legal pages, play.google.com). The app declares no INTERNET permission and works fully offline, so IPv6-only networks are a non-issue. |
| R5 | No placeholders | **PASS after fix** | Grep lorem/TODO/FIXME/dummy/XXX/coming-soon: clean. One stale comment ("Deep-link placeholder") fixed — the share link is the live web app URL, with the Play-URL swap documented for the first post-launch update. Legal pages placeholder-free (verified live). |
| R6 | In-App Review API only | **PASS** | The app shows no rating prompts at all (grep clean). If a review ask is ever added, it must use the Play In-App Review API — recorded here as the binding rule. |
| R7 | Per-permission rationales | **PASS after fix** | Table below. POST_NOTIFICATIONS now shows an in-app rationale dialog before the system prompt, at the moment reminders are turned on. No exact alarms (WorkManager + inexact `setAndAllowWhileIdle` fallback). Widget (Glance) needs no permission. |
| R8 | Non-Google login path | **PASS with rationale** | Sign-in is optional and gates nothing — every feature, including Premium purchase/restore, works signed-out; Premium identity is the Play account. Play has no rule requiring a second login method when login is optional and non-gating. If login ever becomes required, an email path must be added first (recorded as a launch gate in REVIEWER-ACCESS). |
| R9 | AI data consent + inventory | **PASS** | Inventory: (1) 285 pre-rendered synthetic voice clips — generated at build time, contain no user data, disclosed as AI-generated in Settings/Terms/listing; (2) Ask-the-KB — on-device TF-IDF retrieval over bundled `kb.json`, composes answers only from retrieved excerpts with citations, no generative model, no network (app has no INTERNET permission); (3) device-TTS fallback — on-device. No user text is sent to any AI API, so no consent flow is triggered; the on-device nature is disclosed in Settings → About. |
| R10 | Not a wrapped website | **PASS** | A4: native Kotlin/Compose, offline-first. |
| R11 | Real screenshots | **PARTIAL** | A7: icon + feature graphic produced from real artwork; screenshot capture plan exact; capture itself needs a device/emulator (none in this build environment). No splash-screen shots planned. |
| R12 | Delete account | **PASS** | A3: in-app delete + live web route. |
| R13 | No dynamic-code feature changes | **PASS** | Mechanism inventory: content ships inside the AAB (`assets/content/*.json`, bundled audio/art). ContentPack loads bundled assets only; the dormant network refresh was removed in this pass. No remote config, no downloaded code, no executable payloads. Any future content channel must be content-only (data/audio), signed, and declared in review notes before enabling. |
| R14 | UGC filter/report/block | **PASS (N-A today, gate stated)** | Sit Together is synchronized silence: no user content is exchanged, so no moderation surface exists. Gate stated in code (`SitTogether.kt`), Terms §8 and review notes: any future live room/chat/shared content ships only with filtering + report + block + published contact. |
| R15 | Reviewer access | **PASS** | A5: licence-tester path + App Access text (REVIEWER-ACCESS.md). |
| R16 | Tracker inventory / AD_ID | **PASS** | SDK inventory: AndroidX (Compose/DataStore/Lifecycle/WorkManager/Glance/Media), Play Billing 7.1.1, Credential Manager + Google ID. No analytics, ads or crash SDKs. `AD_ID` permission absent from manifest and dependencies. Data Safety Variant A reconciles: account data declared (on-device), nothing shared, no fingerprinting (no device identifiers collected; the app has no INTERNET permission). |
| R17 | Real support page + email | **PASS** | Support page live: https://manojstars.github.io/subway-gymers/kriya-breathing/support/ (FAQ + email + SLAs), linked in Settings (Support row → page; Email support row → mailto) and to be entered in the Console listing. Email krishnaformanu@gmail.com — Manu confirms monitoring (open item). Test email: Manu to send one from an external account and confirm receipt (cannot be done by the build agent). |
| R18 | Own brand/icon, collision check | **PASS** | Collision search 13 Dec 2026 (Play): no app named "Kriya Breathing". Nearest: KriyaVerse (com.kriyaverse.app), Kriya Yoga Wellness (TagMango), SwaRaj Kriya — distinct names, icons and trade dress; "Kriya" is a traditional descriptive term. Title "Kriya Breathing: Meditate" is distinctive. Artwork: Kriyaba medallion/temple art generated for this project (originality + generator terms in LICENCE-REGISTER §5); no SRF/YSS/KRI logos, trade dress or endorsement implied; non-affiliation disclaimer in app + Terms §7. |
| R19 | Title ≤30 chars, no stuffing | **PASS** | "Kriya Breathing: Meditate" = 25 chars; short description plain, no pricing/rankings/keyword stuffing. |
| R20 | No fake/incentivised reviews | **PASS** | Attestation: no review gating, incentivisation or chart manipulation anywhere in code or listing (grep clean). No rating prompts ship; any future ask uses In-App Review API only (R6). |

## R7 permission rationale table

| Permission | Why (user-visible) | Request moment | Play declaration |
|---|---|---|---|
| POST_NOTIFICATIONS | Reminders the user turns on + sitting controls (pause/end) while screen locked | In-app rationale dialog → system prompt, when reminders are enabled | Notifications rationale in listing/Data Safety; FGS declaration covers session notification |
| FOREGROUND_SERVICE + FOREGROUND_SERVICE_MEDIA_PLAYBACK | Keep user-started guidance audio + timer running with screen locked | Starts only from "Begin sitting"; persistent notification with Pause/End | FGS declaration (FGS-DECLARATION.md) + demo video |
| WAKE_LOCK | Prevent CPU sleep cutting guidance mid-sitting | Held only during an active sitting, timeout-capped, released on pause/end | Documented in FGS declaration |
| RECEIVE_BOOT_COMPLETED | Reschedule local reminders after reboot | Silent; no prompt (normal permission) | Data Safety notes |
| VIBRATE | Gentle session cues | Silent; no prompt | — |
| com.android.vending.BILLING | Play Billing purchases | Play purchase sheet | Billing declarations |
| (none) Exact alarms | Not used — WorkManager + inexact alarms | — | `SCHEDULE_EXACT_ALARM` not declared |
| (none) Widget | Glance AppWidget shows today's sitting; deep-links into the app | User adds widget from launcher | No permission needed |

## Attestations

- **R20:** no fake, incentivised or gated reviews; no chart
  manipulation. Signed into the audit record 13 Dec 2026.
- **R3:** the dormant-feature inventory in REVIEWER-ACCESS.md §5 is
  complete as of this build; anything added later gets declared
  before release.
