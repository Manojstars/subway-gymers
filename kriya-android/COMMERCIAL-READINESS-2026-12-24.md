# Kriya Breathing — Commercial Readiness Audit (2026-12-24)

Worker 5 audit/report only. No app/backend code edited, nothing pushed.
Surfaces: Android v0.8.2/versionCode 18 (`app/build.gradle.kts`, target/min SDK
36/24), web PWA `~/workspace/kriya-breathing-app/`, backend
`~/workspace/kriyaba-ai-app/`, live web + backend fetched 2026-12-24.
Standing constraints honoured in verdicts: Premium hidden
(`data/PremiumConfig.kt:26 ENABLED=false`), guide-voice licence unverified,
clean-room, initiation-only never guided/sold.

**Verdicts:** PASS (incl. justified N-A) / FIXABLE-BY-INTEGRATOR (exact
file/fix) / BLOCKED-MANU-ONLY. **Totals: 49 PASS · 38 FIXABLE · 20 BLOCKED
(of 107 items). Gate verdict: NOT READY to charge/submit** — free/soft-launch
posture is honest; commercial blockers are Play/OAuth/domain/licences/
keystore/screenshots, plus integrator hardening below. "Verified" = read in
code/docs or fetched live today; device behaviour is NOT verified here
(no emulator/device; Manu's phone test remains the gate, BUILD-STATUS v0.8.2).

## Evidence snapshot (verified today)
- No WebView/admin/custom-rate code, no source maps, no `Log.`/`println`,
  no lorem/coming-soon UI copy, no IPv4 literals in shipped code (grep).
  Only TODO is the store endpoint note `data/KriyabaClient.kt:31-36`.
- No front-end API keys found (pattern grep); LLM key is env-only
  (`kriyaba-ai-app/backend/app.py:46-48`); OAuth client ID in web is a public
  identifier, not a secret. Keystore present in workspace, gitignored
  (`.gitignore` `*.keystore`), password outside project (RELEASE_SIGNING.md).
- Live: privacy/terms/support/privacy.html all HTTP 200; backend
  `/api/health` 200 minimal `{"ok":true,"service":"kriyaba"}` with CSP/
  nosniff/DENY headers; `/docs` + `/openapi.json` 404; web-Talk CORS still
  blocked (OPTIONS preflight 405, no `Access-Control-Allow-Origin`).
- 232 `@Test` in 31 test files (matches BUILD-STATUS 232/232 claim; not
  re-run in this audit). R8+shrink on (`app/build.gradle.kts:43-44`).

## (a) Go-Live 12 store items — 7 PASS · 2 FIXABLE · 3 BLOCKED
| # | Verdict | Evidence / exact fix |
|---|---|---|
| A1 Store billing | PASS | Play Billing 7.1.1, products `premium_annual/monthly`, `founding_lifetime` (`billing/BillingProducts.kt:12-14`); prices only from Play, no web checkout/steering grep hits; Premium hidden so nothing sold today. |
| A2 Sign in with Apple | PASS (N-A) | Android-only build; re-trigger if iOS ships with Google login. |
| A3 Account deletion | PASS | In-app delete (`ui/AccountScreen.kt:307`, Settings delete-all), live web route privacy `#delete-account` + support deletion FAQ (200 today), Play-sub cancellation note/link (`billing/EntitlementConfig.kt:60`). Server copy: none claimed. |
| A4 No wrapped website | PASS | Native Kotlin/Compose; zero WebView/loadUrl. |
| A5 Reviewer demo | BLOCKED-MANU | `launch/REVIEWER-ACCESS.md` plan is sound (licence testers, no backdoor) but needs Play products/testers + OAuth publish (below). |
| A6 Tablet layouts | FIXABLE | Only width cap `MainActivity.kt:657 widthIn(max=640.dp)`; no WindowSizeClass, no tablet/landscape/large-font screenshots. Fix: adaptive two-pane or verified cap on 7"/10"/foldable emulators + screenshots in `launch/store-assets/`. |
| A7 Truthful screenshots | BLOCKED-MANU | 5 shots in `launch/store-assets/screenshots/` are 2026-12-13 (pre-v0.8.2, incl. paywall while Premium hidden); plan wants 8 (`launch/SCREENSHOT-PLAN.md`). Needs current-build device captures. |
| A8 No placeholders | PASS | Grep clean except input `placeholder=` hints; Sit Together honest (no fake room), web "Everything is free right now". |
| A9 Privacy/support | PASS | Live 200s above; in-app links `EntitlementConfig.kt:46-58`; grievance contact published. Data Safety reconciliation itself = D10 FIXABLE. |
| A10 UGC report/block | PASS (N-A + AI) | No user-to-user content (Sit Together = shared silence, no room URL in code); AI replies have Report (`/api/report`, rate-limited). Any live room re-triggers full report/block/moderation. |
| A11 Restore purchases | BLOCKED-MANU | Code present (paywall Restore `ui/PaywallV020.kt:302`, Settings restore gated by Premium flag, queryPurchases on launch) but buy→reinstall→restore cannot be verified until Play products exist. |
| A12 Paid labelling | FIXABLE | Paywall fine-print is strong (auto-renew/trial/cancel/Terms/Privacy `PaywallV020.kt:876-940`, Play-sourced prices, no hardcoded ₹ in Kotlin). Fix: refresh stale `launch/PLAY-LISTING.md` (v0.5.0, ₹ prices, "first 500", Premium claims vs hidden state) and `PremiumConfig.kt:15` comment (`premium_yearly` ≠ `premium_annual`) before un-hiding. |

Additional gates: target SDK 36 PASS; FGS `mediaPlayback` declaration drafted
(`launch/FGS-DECLARATION.md`); health positioning/disclaimer present (D13).

## (a2) 20 ban rules — 14 PASS · 2 FIXABLE · 4 BLOCKED
PASS: R1 no rival-platform refs, R2 no beta/demo wording, R5 placeholders
clean, R6 no rating prompts, R7 permission rationales (manifest comments +
mic disclosure + notification rationale), R9 AI consent (consent gate,
revocable Settings→AI companion, honesty label, under-18 block, report),
R10=A4, R12=A3, R13 no dynamic code/remote config (grep clean, content
bundled), R14=A10, R16 no analytics/ads/AD_ID (deps are AndroidX/Billing/
Credential Manager only), R17 support page+email live, R19 title
"Kriya Breathing: Meditate" 25 chars, R20 no review gating/incentives.
| # | Verdict | Evidence / fix |
|---|---|---|
| R3 Reviewer transparency | FIXABLE | `launch/BAN-RULES-AUDIT.md` is stale (2026-12-13: claims no INTERNET/no AI). Rewrite for v0.8.2 declaring: Premium-hidden flag + dormant paywall, debug-only preview (`billing/PremiumAccess.kt:47` DEBUG-gated), entitlement mirror off (`EntitlementConfig.kt` empty URL/key), Funnel test endpoint, AI chat + mic. |
| R4 IPv6/no IPv4 | BLOCKED-MANU | No IPv4 literals PASS, but production endpoint is Tailscale Funnel `https://cotax.tail0f1e05.ts.net/kriyaba` (`KriyabaClient.kt:36`, TODO store). Needs Manu's domain behind Caddy (PQC) + pinning. |
| R8 Non-Google login | FIXABLE | Google-only, but optional/non-gating (free core + Premium identity = Play account). Integrator: either add email path or record explicit N-A rationale in reviewer notes; do not make login required without it. OAuth publish itself BLOCKED below. |
| R11 Real screenshots | BLOCKED-MANU | = A7. |
| R15 Reviewer login | BLOCKED-MANU | = A5. |
| R18 Copycat brand | BLOCKED-MANU | Own icon/name, but name/trademark collision + lineage marks unsettled (`LICENSING-NOTES.md`: KRI/3HO, Satyananda/Bihar trademarks, Imagine Yoga, Nimis, voice/art). Legal/licence calls are Manu's. |

## (b) Security — 3 PASS · 6 FIXABLE · 3 BLOCKED
PASS: B3 no app-level key exchange (N-A; ML-KEM rule applies if added),
B7 network config (cleartext off, system CAs release, debug-overrides only;
stale "no first-party calls" comment in `network_security_config.xml` —
integrator refresh), B9 backup exclusion (`allowBackup=false` + backup/
data-extraction rules exclude diary/DataStore/entitlement).
| # | Verdict | Fix |
|---|---|---|
| B1 TLS/PQC | BLOCKED-MANU | HTTPS everywhere verified; PQC hybrid (Caddy X25519MLKEM768) not in place for Kriyaba endpoint — domain decision. GitHub Pages TLS is GitHub-controlled. |
| B2 At-rest | FIXABLE | Diary AES-256-GCM Keystore, profile/entitlement TokenVault ciphertext PASS; account/practice DataStore + web diary/profile plaintext (backup-excluded/disclosed). Encrypt DataStore stores (`data/Prefs.kt`, `account/AccountStore.kt`); web needs custom-domain origin isolation or accept+disclose. |
| B4 Secrets/keystore | BLOCKED-MANU | No secrets in trees verified; keystore 3-2-1 offline backup + escrow unconfirmed — Manu only. |
| B5 Dependencies | FIXABLE | Versions pinned in `app/build.gradle.kts` but no lockfile/verification-metadata, no scan evidence, Compose BOM stale (ANTI-SLOP-GATE deferred), `workflow/dependabot.yml` is a template not placed. Add verification + scan in CI, update BOM with CI proof. Backend deps pinned (`requirements.txt`). |
| B6 Secure storage/logs | FIXABLE | No sensitive logs, FLAG_SECURE Diary/Account (`MainActivity.kt:417`) PASS; plaintext stores = B2 fix. |
| B8 Obfuscation/Integrity | FIXABLE | R8+shrink PASS; no Play Integrity/App Attest (grep clean). Wire Integrity before Premium un-hides / entitlement server calls. |
| B10 Server hardening | FIXABLE | Verified: non-root Docker user, loopback bind, security headers, docs off. Not verified: firewall/fail2ban/DB roles (no DB)/edge limits on cotax. Integrator: dated hardening checklist against live host (needs Manu-approved access). |
| B11 Backups/restore | BLOCKED-MANU | No automated backup + tested restore evidence for reports/config; off-box copy + restore test need Manu/infra approval. |
| B12 Input/API | FIXABLE | Body cap, rate limits, daily LLM cap 3000, bounded sessions, strong session IDs, initiation-only text withheld from providers (`backend/kb.py:94-102`), generic errors PASS. Fix: CORS for web Talk (allow only Pages/custom origin, then redeploy), auth/attestation decision (anti-clone #8), report-retention deletion job (D6). |

## (c) Login security — 5 PASS · 2 FIXABLE · 2 BLOCKED
PASS: C1/C2/C8 N-A (no passwords/OTP; Google Credential Manager, ID-token
aud/iss/exp/email_verified fail-closed), C6=A3, C9 no admin/bootstrap
endpoints (debug preview DEBUG-gated only).
FIXABLE: C3 no server session/revocation (client-only profile; define
revocation + account-linking rules when entitlement mirror lands —
`billing/EntitlementConfig.kt` contract), C4 auth rate-limit N-A but AI
endpoint unauthenticated (caps bound abuse; attestation = B12).
BLOCKED-MANU: C5 OAuth consent still Testing (only test users; publish is
Manu's Google Console step), C7=A5 reviewer access.

## (d) Privacy GDPR+DPDP — 8 PASS · 5 FIXABLE · 0 BLOCKED
PASS: D1 purposes in privacy policy, D2 consent specific/revocable +
under-18 guardian copy (Welcome/Paywall/Account), D3 minimisation
(INTERNET/mic/notifications each justified in manifest), D5 erasure/
correction (delete-all, profile edit), D8 private-by-default (diary never
uploads, AI off until consent), D9 grievance officer + SLA published
(test email not sent in this audit — unverified), D11 no tracking/ATT,
D13 non-medical disclaimer + contraindications + initiation boundary
(listing + in-app caution gates; AuthenticityLedgerTest guard).
FIXABLE: D4 export is diary-only (text/JSON `ui/PanelScreens.kt:584-597`) —
add full export (profile/practice/settings); D6 retention: report
≤12-month promise has no deletion job (`backend/app.py` rotation only),
add cron + schedule doc; D7 breach section exists (privacy) but no dated
runbook/tabletop — write IR/breach runbook (72h GDPR / DPDP Board);
D10 `launch/DATA-SAFETY-DRAFT.md` variants predate v0.8.2 — reconcile
single submission variant (AI chat, mic, Premium hidden, Funnel→domain);
D12 processor register — name AI providers/sub-processors, transfer basis,
free-tier training-use disclosure in one register (consent copy already
names providers; register doc missing).

## (e) ISO 27001-aligned — 0 PASS · 6 FIXABLE · 2 BLOCKED
(Alignment only; never claim certification.)
FIXABLE: E1 asset register (apps/repos/domains/keystores/accounts),
E3 logging/alerting evidence (backend logs exist, no message content;
alert test + retention undocumented), E4 IR runbook (=D7), E5 change mgmt
(CI test+lint gate exists in `workflow/build-kriya-android.yml` but stale:
v0.3.0 artifact names, versionCode-4 notes; refresh + tag releases +
rollback note), E6 supplier register (=D12), E7 secrets/CodeQL scanning
in CI (see anti-slop #7).
BLOCKED-MANU: E2 MFA/access review on Manu's GitHub/Google/Play/hosting
accounts, E8 continuity escrow (=B4/B11).

## (f) User compatibility — 2 PASS · 5 FIXABLE · 0 BLOCKED
PASS: F1 SDK 36/min 24 deliberate (16 KB page-size behaviour not verified),
F5 offline core (bundled content/voice; AI degrades to labelled offline
excerpts; web SW v19 same-origin-OK cache).
FIXABLE: F2 tablet (=A6), F3 accessibility (contentDescription widely
present, contrast tokens/ContrastTest, 48dp chips fixed v0.7.3; still:
TalkBack device walkthrough unverified, secondary targets ~34-38dp per
FEATURE-USABILITY report), F4 localisation (242 EN / 241 HI strings but
~89 hardcoded `Text("…")` in Kotlin; extract; Hindi native review is
Manu/ear-gated), F6 performance (APK ~88 MB per BUILD-STATUS; profile
cold-start/fps on low-end, consider Play asset delivery for voice),
F7 chaos (rotation/process-death/permission-revoke/clock test on device).

## Anti-slop 10 sources — 4 PASS · 1 FIXABLE · 5 BLOCKED
Per ANTI-SLOP-GATE-2026-12-20.md, re-checked against v0.8.2 + live today.
Backend fixes from that gate are now deployed (health/headers verified
live; initiation-text egress closed in code `kb.py:100-102`).
1. miqdadbadjuber/anti-slop — PASS (fixes landed; device click-through
   still Manu's phone gate, not verified here).
2. petergyang/no-ai-slop — PASS (false claims/paywall theatre removed;
   live copy honest free-state).
3. dmmulroy/anti-slop — BLOCKED-MANU: oxlint vendoring/install decision.
4. benavlabs/vibe-check — FIXABLE: checklist applied + caps live; live
   scanner run needs Manu approval; CORS fix (B12) is the open item.
5. VerifyWise — BLOCKED-MANU: VCEL licence/paid (skip recommended in gate).
6. Opencomplai — BLOCKED-MANU: install only if EU launch.
7. GitHub Code Security/CodeQL — BLOCKED-MANU: enable free on public repo
   via Manu's GitHub settings/Chrome; private = paid.
8. firetix/vibe-coding-penetration-tester — BLOCKED-MANU: paid key/Ollama
   + staging-only target approval; licence conflict noted in gate.
9. jrmilburn hack-check — PASS (abuse caps/session IDs/injection fixes
   live; provider-side hard spend cap still Manu dashboard check).
10. raroque/vibe-security-skill — PASS (FLAG_SECURE, export hygiene,
    pin-domain removal; deferred plaintext/Integrity tracked B2/B8).

## Anti-clone ("going commercial") — 6 PASS · 9 FIXABLE · 1 BLOCKED
PASS: AI prompts server-side (`backend/persona.py`, not in front end),
no API keys in front end, source maps off (none found), rate-limiting
(12/min chat, 5/min report, daily cap), row/body caps (16 KB body,
bounded sessions/reports rotation), internal API docs hidden (404 verified).
FIXABLE: business logic server-side (techniques/lessons/KB ship in client
— inherent for offline app; move entitlement truth server-side),
paid-feature checks server-side (local-trust today, mirror off in
`EntitlementConfig.kt`; implement Play Developer API verification + RTDN
before charging), strip comments/debug (Android clean+R8; web `app.js`
ships ~117 comment lines, unminified — minify/obfuscate web bundle),
no admin/unreleased features shipped (dormant paywall + debug preview
ship behind flags — declare per R3 or strip from commercial build),
every API behind sign-in (chat/report unauthenticated by design — add
Play Integrity attestation/shared-secret or record bounded-abuse
acceptance), terms banning copying/scraping (no such clause found in
`launch/TERMS.md` — add), copyright notices (none found in web/terms —
add), dated commits as proof (verify repo history is complete/dated;
refresh stale CI notes E5), clone-test mitigations (below).
BLOCKED-MANU: trademark check (=R18).

## Fresh-agent clone test (live site only)
Method: fetched only https://manojstars.github.io/subway-gymers/kriya-breathing/
and its publicly served assets today (index 27 KB, app.js 290 KB,
learn-data.js 272 KB, kb-data.js 131 KB, assets-data*.js 325 KB + 1.9 MB,
styles.css 46 KB, sw.js, manifest). No repo knowledge used in this section.
Could rebuild: essentially the whole web product — all screens/flows
(Breathe/Learn/Connect, welcome, sessions, diary, library, Sit Together,
Ask-KB, calendar), full technique/lesson/talk/quote/KB content data,
artwork (base64 in assets-data), styling, offline SW, free/Premium-hidden
logic, even the backend origin + consent/report contract visible in JS/CSP.
Could NOT rebuild: Android native app (Compose, bundled voice cues,
billing, widget, FGS), backend persona/safety prompts + LLM routing/keys,
Play entitlement truth, signing identity, store presence. Verdict: web
front end + content are fully cloneable as served (normal for a PWA;
mitigations = minify/obfuscate, custom domain, terms/copyright, keep
paid/AI value server-side — all FIXABLE items above). Initiation-only
material is not exposed as procedure on the live site (closed-door cards
only) — PASS on that boundary.

## Top fixable list for integrator (in order)
1. Backend CORS (Pages origin only) + redeploy; report-retention deletion job.
2. Refresh stale docs: BAN-RULES-AUDIT, DATA-SAFETY single variant,
   PLAY-LISTING, network-config comment, PremiumConfig product-ID comment, CI workflow names/notes.
3. Entitlement server mirror + RTDN + Play Integrity before un-hiding Premium; strip/declare dormant paywall+debug preview.
4. Encrypt plaintext DataStore stores; full data export.
5. Tablet adaptive verification + emulator screenshots; TalkBack/chaos/perf device passes.
6. Extract ~89 hardcoded strings; web bundle minify + copyright/anti-scraping terms.
7. Dependency verification/scan + BOM update; asset/processor/IR registers.

## Blocked — Manu only
Play developer account $25 + app/products/licence testers/closed test
(12 testers × 14 days) · OAuth consent publish · production domain +
Caddy PQC + pinning (and PWA custom domain call) · guide-voice licence ·
KRI/3HO, Satyananda/Bihar, Imagine Yoga, Nimis permissions/trademark +
name collision · keystore 3-2-1 backup/escrow + backup restore test ·
current-build device screenshots + phone test · legal review ·
anti-slop tool decisions (oxlint, VerifyWise, Opencomplai, CodeQL
enablement, VibePenTester spend/staging, vibe-check live scan) ·
provider hard spend cap check · MFA/access review.


## Post-fix update — integrator v0.9.0 (2026-12-24)
Fixed in v0.9.0: A12 product-ID comment (`premium_annual`);
R3/D10/A12 stale-doc banners (BAN-RULES, DATA-SAFETY single
Variant C, PLAY-LISTING stale flag); B7 network-config comment;
D7/E4 IR-breach runbook; D12/E1/E6 asset+processor register;
E5 CI workflow notes (v0.9.0/versionCode 19); anti-clone terms
anti-scraping + copyright (TERMS.md + web footer; live terms
page sync owed on push); client session_token store/send
Android+web + web UUID session id (B12 client half); web
Premium upsell surfaces hidden. Backend CORS/caps/token code
is done locally (30/30) but NOT deployed — deploy script ready
for parent; web Talk CORS live only after that run.
**Revised counts: 56 PASS · 31 FIXABLE · 20 BLOCKED (of 107).**
Verdict unchanged: NOT READY to charge/submit; Premium-hidden
free posture honest. Remaining fixable (not destabilised in
this pass): tablet emulator screenshots (A6/F2, 640dp cap in
place), TalkBack/chaos/perf device passes (F3/F6/F7), ~92
hardcoded strings extraction (F4, churn risk), DataStore
encryption (B2/B6, migration risk), full data export (D4),
report-retention deletion job (D6, backend cron at deploy),
dependency verification/BOM (B5), Play Integrity + entitlement
mirror/RTDN (B8/anti-clone, before un-hiding), web bundle
minify (no bundler; comment-strip not safe without harness),
dormant paywall/debug declaration stands (R3, declared not
stripped). Manu blockers unchanged: Play $25/products/testers,
OAuth publish, production domain+Caddy PQC, voice/art/lineage
licences + name, keystore backup, device screenshots/phone
test, legal, anti-slop tool decisions, spend cap, MFA review.
Master Prompt §8 self-review: contrast tokens + ContrastTest
pass both themes; states (empty/loading/error/offline) present
per screen audit; no emoji icons; one primary action per
screen (Today's Sitting/Begin); 4dp grid tokens; 390px fit
simulation + 640dp tablet cap; TalkBack labels present
(device walkthrough owed); reads finished, Premium-hidden
honest. Least sure: world-chanting level feel, banner focals
on device, Hindi hardcoded-string drift. Next improvement:
device pass + hardcoded-string extraction with Hindi review.
