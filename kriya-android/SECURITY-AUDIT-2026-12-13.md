# Kriya Breathing — Security + Go-Live Compliance Audit

**Date:** 13 December 2026 · **Auditor:** Muse (read-only audit; no code modified)
**Scope:** Android v0.3.0 on disk (`versionCode 4`, `com.kriyabreathing.app`, compile/target SDK 36) + web PWA mirror, audited against `~/workspace/your_files/store-readiness/GO-LIVE-COMPLIANCE-STANDARD.md` (sections a–f).
**Method:** source review with file:line evidence, merged-manifest inspection of the release build on disk, live fetch of the privacy/terms URLs (both HTTP 200, fetched 13 Dec 2026), content-pack SHA-256 verification (all 7 files verify), secrets scan of source + release APK strings (no keys/tokens found), launch-doc reconciliation.
**Context:** the 13 Dec store-readiness fix pass (`KriyaBreathing-Fix-Report.md`) had already closed the earlier audit's 4 FAILs; this audit verifies the current code independently and looks for what remains.

---

## Verdict: NOT READY today — READY AFTER MUST-FIXES

The app is in unusually good shape for a pre-submission build: native, offline-first, no trackers, diary genuinely encrypted and backup-excluded, honest billing states, live privacy/terms, account deletion built. **No Critical security hole was found.** But it must not be submitted yet:

- **2 High code findings** make the paywall's claims untrue today (Hindi voice unreachable; talks sold as Premium but free) — Play metadata-accuracy rejection risk (A12).
- **Google sign-in will fail for every real user and reviewer** until the OAuth consent screen leaves Testing status.
- **The Calming Shawl voice licence is unverified** for commercial redistribution — blocks selling (and arguably shipping) Premium with bundled clips.
- **All Play Console steps remain** (products, licence testers, FGS declaration, Data Safety submission, Play App Signing enrolment, keystore 3-2-1 backup, screenshots, 12×14 closed test) — A1/A5/A7/A11 cannot pass until they exist.
- **Live CI is not the prepared CI** (test/lint gates and SDK-36 steps exist only in `workflow/build-kriya-android.yml`, not yet applied to `.github/workflows/`).

Minimum fix list is in §4. Everything else is Medium/Low hardening with dates.

---

## 1. Findings (severity-ranked)

### HIGH

**H1 — Paywall sells Hindi voice guidance that no user can reach (A12 FAIL)**
`Prefs.setLanguage()` (`data/Prefs.kt:321`) is defined but never called anywhere in `app/src/main/java` — there is no language toggle in the Android UI. Yet Hindi is sold as a Premium feature: paywall feature list (`ui/PaywallV020.kt`, "Hindi voice guidance, included"), Terms §3, listing copy, and `PremiumAccess.PremiumFeature.HINDI_VOICE_PACK` (`billing/PremiumAccess.kt:93`). 285 Hindi clips are bundled but unreachable. Selling a feature that cannot be used is a Play metadata-accuracy / deceptive-claims rejection risk.
**Fix:** add the language toggle (Settings → Language: English/हिन्दी), gate it per the paywall claim (or make Hindi free and remove it from Premium copy everywhere — paywall, Terms §3, listing). Add a UI test that Hindi selection changes cue language.

**H2 — Full talks library is free while sold as Premium (A12 FAIL, revenue leak)**
Every talk `LibraryEntry` is created without `premium = true` (`data/Library.kt:110–120`, default false), `LibraryAction.TalkAction` routes straight to `Screen.TalkDetail` with no gate (`MainActivity.kt:308`), and `TalkScreen` (`ui/PanelScreens.kt:1254`) has no premium check. Meanwhile the paywall and Terms §3 sell "talks with transcripts" / `FULL_TALKS_LIBRARY` as Premium. (Learn Stages 2–4 *are* gated correctly, `MainActivity.kt:904`.)
**Fix:** decide the truth — either gate talks (entry `premium=true` for non-free talks + gate in `openLibraryEntry`/`TalkScreen`, keeping e.g. the 3 Stage-1 talks free to match "Learn Stage 1 free"), or remove talks from Premium claims in paywall/Terms/listing. Reconcile `PremiumAccess.PremiumFeature` (currently dead code — `featureRequiresPremium` has no callers) with the actual gates.

**H3 — Google sign-in is in OAuth "Testing" status: every non-test user is blocked (A5/A8 risk)**
The Web client ID is now filled (`res/values/strings.xml:54`) and Credential Manager sign-in is wired (`account/GoogleSignInManager.kt`), but the Google Cloud consent screen (project `kriya-breathing`) is External/**Testing** with one test user. Any other Google account — including Play reviewers and closed-test testers — gets a blocked/"app not verified" flow, which reads as broken functionality. Scopes are basic only (openid/email/profile), so publishing needs no Google verification review.
**Fix (Manu, ~5 min in Cloud Console):** publish the consent screen to Production before the closed test; add closed-test tester emails as test users in the interim. Update `launch/RELEASE-CHECKLIST.md` (its OAuth item is stale — the ID exists).

**H4 — Guided-voice licence unverified for commercial redistribution (standard §e/D12 gate)**
`launch/LICENCE-REGISTER.md §1`: the Calming Shawl clips (Muse platform voice `avocado_v2:vd3_qvd_04433`, 285 clips bundled and sold inside Premium) have **no verified commercial-redistribution licence**. The device-TTS fallback exists (`Prefs.voiceSource`), but the shipped default is the recorded clips, including in the free tier.
**Fix (Manu decision):** confirm redistribution rights with Meta/Muse support in writing, re-voice with a commercially licensed provider, or ship with device-TTS as the voice until licensed. Do not charge for Premium containing unlicensed clips.

**H5 — Play Console prerequisites do not exist yet (A1/A5/A11 unverifiable → submission impossible)**
Products `premium_annual`/`premium_monthly`/`founding_lifetime` are not created (paywall correctly shows the honest Unavailable state), no licence testers, FGS declaration not submitted, Data Safety form not submitted, Play App Signing not enrolled, no screenshots captured (A7), closed test not started. Code-side billing is sound (Play-sourced prices only, acknowledge-never-consume, restore on paywall + Settings), but none of it can be verified end-to-end until Console exists.
**Fix (Manu):** execute `launch/RELEASE-CHECKLIST.md` §2–5 and `launch/REVIEWER-ACCESS.md` steps 1–4; capture screenshots per `launch/SCREENSHOT-PLAN.md`; start the 12-tester × 14-day closed test (the long pole).

**H6 — Live CI ≠ prepared CI; v0.3.0 has no verified CI build**
The prepared workflow (`workflow/build-kriya-android.yml`) has SDK-36 setup, unit-test + lint gates and secrets-based signing, but the live `.github/workflows/build-kriya-android.yml` is still the v0.1.0-era file (per BUILD-STATUS: it publishes to the `kriya-android-v0.1.0` tag). The v0.3.0 code on disk (targetSdk 36) has a local release build but no CI run; the live workflow may fail on SDK 36 or silently skip the test/lint gates.
**Fix:** apply the prepared workflow via Manu's Chrome (connector cannot push workflow files), push v0.3.0, confirm a green run with test+lint gates before the closed test.

### MEDIUM

**M1 — Merged manifest contains INTERNET; Data Safety draft claims it doesn't (A9/D10)**
The release merged manifest (`app/build/intermediates/merged_manifest/release/.../AndroidManifest.xml`) includes `INTERNET` and `ACCESS_NETWORK_STATE` (pulled in by `credentials-play-services-auth`/Play services libs), while `launch/DATA-SAFETY-DRAFT.md` states "No INTERNET permission in Variant A" and its checklist item "Merged manifest has no INTERNET permission" is still unchecked. The permission alone is not data collection, but the declaration pack must not contradict the shipped binary; reviewers and Play's own checks read the merged manifest.
**Fix:** either strip the permissions (`tools:node="remove"` — then re-test Google sign-in and billing on a real device, since Credential Manager may need them on some OEM builds) or correct the draft/privacy wording to "the app itself sends no data; Google sign-in and Play Billing use Google's services." Verify on the final AAB.

**M2 — No `networkSecurityConfig` (B7 partial)**
`AndroidManifest.xml` sets `usesCleartextTraffic="false"` (good) but declares no `networkSecurityConfig`, so release builds still trust user-installed CAs by default for any future network code. Today the app makes no first-party network calls (content packs are bundled-only, `data/ContentPack.kt:36–45`; cotax mirror off, `billing/EntitlementConfig.kt:29`), so exposure is latent, not live.
**Fix:** add a network security config (cleartext off, system CAs only in release) now, before the mirror ever ships; add certificate pinning for the cotax endpoint when it lands.

**M3 — ID-token handling trusts an unverified payload and never expires (C3/C5 partial)**
`GoogleSignInManager.decodeProfile` (`account/GoogleSignInManager.kt:86–95`) Base64-decodes the JWT payload with no signature, `aud`, `iss`, `exp` or `email_verified` check (`account/AccountState.kt` `IdTokenProfileParser` checks only `sub`/`email` presence). This is honestly labelled display-only and `EntitlementIdentity.serverVerified` is never faked — good. But the resulting profile persists forever (`signedInAtMillis` is stored, never revalidated): a revoked/changed Google account still shows as signed in, and the profile is the Premium-restore identity label. On a rooted/compromised device the profile is trivially forgeable (impact today: cosmetic identity + wrong restore label; impact grows the day the cotax mirror trusts `sub`).
**Fix:** validate `aud == web client ID`, `iss`, `exp`, `email_verified` at parse time; revalidate or expire the local profile (e.g. silent re-auth on launch when stale); when the mirror ships, verify server-side before `sub` keys any entitlement (already the documented seam — keep it that way).

**M4 — Entitlement is a plaintext boolean a rooted device can flip; no Play Integrity (B8 partial)**
`EntitlementCache` stores `is_premium` in plain SharedPreferences (`billing/EntitlementManager.kt:40–110`) and `PremiumAccess.isPremium` trusts it synchronously. The server token, by contrast, is properly Keystore-encrypted (`TokenVault`, AES-256-GCM) and the token verifier fails closed without a pinned key (`EntitlementManager.kt:156–168`) — excellent. But with the mirror off, Premium integrity rests on Play's on-device purchase query plus a flippable cache; there is no Play Integrity check anywhere (no dependency in `app/build.gradle.kts`).
**Fix:** acceptable for launch (Play re-derives truth on every `start()`), but record it as a known local-trust limitation; add Play Integrity + server validation (the planned cotax mirror) before Premium revenue matters. Never let the cache alone grant Premium after a Play query returns no purchases (verify `refreshFromPurchases` overwrites — it does).

**M5 — Keystore custody: single copy in the workspace, 3-2-1 backup not done (B4/E8 FAIL until Manu acts)**
`kriya-breathing-release.keystore` sits in the project folder (git-ignored, chmod 600; password correctly moved to `~/.local/share/kriya-breathing/`, dir 700/file 600). But there is exactly one copy of each on one machine, Play App Signing is not enrolled, and CI secrets are not set. Losing this machine before enrolment ends updateability forever.
**Fix (Manu):** enrol in Play App Signing at first AAB upload; make the 3-2-1 backups in `RELEASE_SIGNING.md` (CI secrets + two offline copies) this week, not at launch.

**M6 — Paywall fine print still says "Kriya Breathing has no accounts" (A12 accuracy)**
`PaywallV020.kt` FinePrint (~line 752) predates v0.3.0's optional Google account and contradicts the privacy policy and Account screen. Minor, but Play reviewers do read fine print against the Data Safety form.
**Fix:** reword to "…has no required accounts and no ads — sign-in is optional and your diary stays on this device."

**M7 — Base64 asset pipeline has no integrity check (B5/supply-chain)**
511 `.b64` assets are decoded in CI by `tools/decode-assets.sh` with no checksum verification (grep: no sha256/md5 in the script). Git's object hashes protect the repo copy, but a corrupted/partial push decodes silently into wrong artwork/audio. (Contrast: content packs *do* verify SHA-256 against their manifest — independently re-verified in this audit, all 7 files match.)
**Fix:** add a `checksums.sha256` manifest for `app/artwork-b64/` verified in `decode-assets.sh` (fail the build on mismatch); longer-term, move binaries to Git LFS or a dedicated assets repo (panel J4 debt).

**M8 — No dependency vulnerability scan has been run (B5)**
Dependencies are pinned and reasonably current (Billing 7.1.1, Compose BOM 2024.10.01, core-ktx 1.15.0, credentials 1.3.0, AGP 8.9.3, Kotlin 2.0.21), and `workflow/dependabot.yml` is prepared — but no OWASP/Dependabot scan evidence exists, and Dependabot is not live (same workflow-file constraint as H6). No known-critical CVE was spotted by version inspection, but the standard requires a scan report at release.
**Fix:** run a dependency scan (OWASP dependency-check or GitHub Dependabot once live) and file the report with the release; schedule monthly updates.

**M9 — Tablet/large-screen evidence missing (A6/F2 partial)**
Layout is capped at 640dp and centred (`MainActivity.kt:428`), portrait lock removed, containers use `heightIn` — a reasonable minimum. But there is no WindowSizeClass two-pane layout and, critically, no tablet/foldable screenshot evidence at all (fix report records this as "PASS-minimum"; the standard's Verify step requires screenshots).
**Fix:** capture 7"/10"/foldable screenshots (incl. landscape + 1.3× font) during the A7 screenshot session; schedule two-pane Learn/Library as the first post-launch improvement.

### LOW

**L1 — Account profile + practice data in plaintext DataStore (B2/B6 partial).** Diary and server token are Keystore-encrypted; the Google profile (`account/AccountStore.kt`) and practice log (`data/Prefs.kt`) are plaintext DataStore. Both are backup/transfer-excluded (`res/xml/data_extraction_rules.xml`, `backup_rules.xml` — verified, `allowBackup="false"`), so exposure is limited to a rooted/unlocked device. Encrypt the account store with the same Keystore pattern for consistency.

**L2 — No FLAG_SECURE / tapjacking protection on diary & account screens (B6).** No `FLAG_SECURE` anywhere in `app/src/main/java`. Diary reflections and the account screen can appear in recents screenshots. Add `FLAG_SECURE` on Diary/Account (or a user toggle), matching the Focus Time precedent.

**L3 — Entitlement expiry uses wall clock (F7).** Server-token expiry/max-age checks use `System.currentTimeMillis()` (`EntitlementManager.kt:54,143`); a user can extend an offline token by moving the clock. Mirror is off, so no live impact; use elapsed-realtime anchoring when the mirror ships. (Session timing correctly uses `System.nanoTime()` monotonic clock, `session/SessionEngine.kt:181–214` — PASS.)

**L4 — Web PWA diary is plaintext browser storage (D-parity).** Web diary lives in localStorage/IndexedDB unencrypted (`kriya-breathing-app/app.js:175–178`, `:2227+`); `privacy.html:148` discloses browser storage honestly, but the same page's Android section (`privacy.html:64–65`) says "encrypted at rest," which a web user could misread as covering the PWA. Add one clarifying line to the web section. (Web XSS posture is fine: `esc()` at `app.js:165` used for diary/user content; GIS script is Google's official client; ID token display-only, same caveat as M3.)

**L5 — Data Safety Variant A over-declares account data (D10).** Play defines "collected" as transmitted off-device; the profile never leaves the device, so declaring Email/Name/User IDs as collected is conservative but may confuse the "encrypted in transit" answers. Keep the conservative declaration (safer than under-declaring) but make the form answers internally consistent, and re-check the avatar-URL treatment (a URL is not a photo; do not declare Photos).

**L6 — Stale docs.** `RELEASE-CHECKLIST.md` still lists OAuth client creation as pending (done 13 Dec); `DATA-SAFETY-DRAFT.md` checklist still shows the client-ID item open. Update both so the next auditor isn't misled.

**L7 — No incident-response/breach runbook document (D7/E4).** The privacy policy promises notification "as required by law" and a 7-day acknowledgement, but no internal runbook (detect→assess→notify, named owner, contacts) exists in the repo. With zero server-held user data, real-world risk is minimal today; write the one-page runbook before the cotax mirror creates server data.

**L8 — Children/age posture is policy-only (D9).** Target 13+ is stated in the policy and listing plan; there is no in-app age gate (not required for a non-Families 13+ app) and no data is collected from anyone, so DPDP children's-data risk is negligible. Ensure the Play target-audience form matches (13+, not Designed for Families).

**Positives worth recording (verified, not assumed):** zero `Log.`/`println` in release source; no WebView or JS bridges anywhere; exported components are only MainActivity (launcher), BootReceiver (protected system broadcasts), and the widget receiver, with deep-link extras validated against the shipped catalogue and minutes clamped 1–120 (`platform/DeepLinks.kt`, unit-tested); FileProvider scoped to `cache/share-cards/`; diary AES-256-GCM with 12-byte random IV, 128-bit tag, Keystore-held 256-bit key (`data/DiaryCrypto.kt`, `data/AndroidDiaryStore.kt`); legacy plaintext diary migration erases the old key; session WakeLock is timeout-capped (`SessionForegroundService.kt:286`); R8 + shrinkResources on with sane keep rules; debug Premium preview is genuinely release-inert (`BuildConfig.DEBUG` gate, `PremiumAccess.kt:39–52`, toggle rendered only in debug, `SettingsScreen.kt:297`); content-pack loader fails closed to bundled content on any hash mismatch; no analytics/ads/crash SDKs; monotonic session timing; caution gates + contraindications per technique (pregnancy/BP/glaucoma) and an in-app medical disclaimer (`strings.xml:47`).

---

## 2. Compliance checklist (Go-Live Standard a–f)

### (a) Store policy — 12 rejection items

| # | Item | Verdict | Evidence / gap |
|---|---|---|---|
| A1 | Store billing only | **FAIL (Console)** | Code PASS: Play Billing 7.1.1 only, Play-sourced prices, no web checkout/steering anywhere (grep clean). Products not created → paywall Unavailable; cannot pass until H5 done. |
| A2 | Sign in with Apple | **N-A** | Android-only; no iOS build exists. Re-triggers if iOS ships with Google login. |
| A3 | Account deletion | **PASS** | In-app: Settings→Account→"Delete account & all my data" (`AccountScreen.kt:265`, `MainActivity.kt:973–1000`) erases profile + all local data + cancels reminders; confirm dialog directs subscription cancellation to Play (correct for Play-managed subs). Web route live: privacy page `#delete-account` section (fetched 200). No server data exists to retain. Console URL entry remains (H5). |
| A4 | No wrapped website | **PASS** | Native Kotlin/Compose; zero WebView usage. |
| A5 | Reviewer demo access | **FAIL (Console)** | Path designed correctly (licence-tester test purchases, no backdoor; `launch/REVIEWER-ACCESS.md` has paste-ready App Access text). Testers/products not set up; OAuth Testing status blocks reviewer sign-in (H3). |
| A6 | Tablet layouts | **FAIL (evidence)** | 640dp cap + landscape-safe scrolling (`MainActivity.kt:428`); no tablet screenshots, no two-pane. M9. |
| A7 | Truthful screenshots | **FAIL (not captured)** | Icon + feature graphic ready in `launch/store-assets/`; zero screenshots captured; capture plan exists (`SCREENSHOT-PLAN.md`). Nothing fabricated — correct, but incomplete. |
| A8 | No coming-soon/placeholders | **PASS** | Dead paywall deleted; Sit Together live-room copy removed (no `ROOM_URL` in code); no TODO/placeholder UI strings found; Unavailable billing state is a real retryable state, not a teaser. Debug preview is debug-only. |
| A9 | Privacy + support links | **PASS*** | Privacy + Terms live (200, fetched 13 Dec, placeholder-free, Hindi summaries, grievance officer + SLA). In-app links in Settings + paywall. *Support inbox monitoring confirmation is Manu's open item; M1 wording reconciliation needed. |
| A10 | UGC report/block | **N-A (justified)** | No user-to-user surface: diary is private/on-device, Sit Together is a synchronised local timer with no content exchange, share cards are user-initiated outbound images of app content. Adding any live room re-triggers A10. |
| A11 | Restore purchases | **PASS (code) / unverified E2E** | Restore on paywall (`PaywallV020.kt:241`) + Settings; auto-restore on `BillingManager.start()`; lifetime acknowledged, never consumed. Buy→reinstall→restore test awaits licence testers (H5). |
| A12 | Paid features labelled | **FAIL** | Prices/trial/auto-renew/Terms/Privacy fine print are exemplary — but Hindi is sold and unreachable (H1), talks are sold and free (H2), fine print says "no accounts" (M6). Fix all three, then PASS. |

Additional gates: target SDK 36 ✓ · AAB builds ✓ · Play App Signing enrolment ✗ (H5) · FGS declaration prepared, not submitted ✗ (H5) · Health declaration pending Console (copy is compliant: non-medical positioning, contraindications) · Ads: none ✓ · Name/package collision: "Kriya Breathing" family checked free in Dec research; Play title "Kriya Breathing: Meditate" planned — final Console check at app creation.

### (b) Security

| # | Item | Verdict | Evidence / gap |
|---|---|---|---|
| B1 | Encryption in transit / PQC | **N-A now, PASS-ready** | No first-party network traffic exists (mirror off, content bundled). Config mandates Caddy PQC TLS when enabled (`EntitlementConfig.kt:20–28`). Google Billing/Credential traffic is Google's TLS. |
| B2 | Encryption at rest | **PASS (diary/token) / partial** | Diary AES-256-GCM Keystore (`AndroidDiaryStore.kt`); server token Keystore ciphertext (`TokenVault`). Profile/practice DataStore plaintext (L1). No server DB yet. |
| B3 | App-level crypto | **N-A** | No app-level key exchange; ES256 is signature verification, not key exchange. No home-grown crypto (standard JCA AES-GCM/ECDSA). |
| B4 | Secrets handling | **FAIL (backup)** | No secrets in repo/APK (scanned); keystore git-ignored, password outside project (600/700). 3-2-1 backup + Play App Signing not done (M5). |
| B5 | Dependency scanning | **FAIL (no scan evidence)** | Pinned, current versions; Dependabot prepared but not live; no scan report (M8). |
| B6 | Secure on-device storage | **PASS-partial** | Tokens never stored (ID token discarded; server token encrypted); zero sensitive logging. No FLAG_SECURE (L2); profile plaintext (L1). |
| B7 | Network security config | **FAIL-partial** | `usesCleartextTraffic=false` ✓; no `networkSecurityConfig` (user CAs trusted by default) (M2). No WebViews to harden. |
| B8 | Obfuscation & tamper resistance | **PASS-partial** | R8 minify+shrink on (`app/build.gradle.kts`), keep rules sane. No Play Integrity (M4). |
| B9 | Backup exclusion | **PASS** | `allowBackup=false` + extraction/backup rules exclude DataStore, diary, entitlement cache, UI prefs, reminder mirror, WorkManager DB from cloud backup **and** device transfer (both XML files read). "Never leaves your phone" is literally true. |
| B10 | Server hardening | **N-A** | No server component in Variant A. Re-audit when cotax mirror ships. |
| B11 | Backups + restore test | **FAIL (keystore)** | No user-data server to back up; the critical backup is the signing keystore (M5). |
| B12 | Input & API security | **PASS (client side)** | Deep-link extras validated/clamped + unit-tested; FileProvider scoped; no API surface yet. Server-side N-A until mirror. |

### (c) Login security

| # | Item | Verdict | Evidence / gap |
|---|---|---|---|
| C1 | Password hashing | **N-A** | No passwords exist; Google-only auth. |
| C2 | OTP/2FA | **N-A** | No email/password accounts; Google handles auth assurance. |
| C3 | Session management | **PASS-partial** | No tokens stored; sign-out clears profile + Credential Manager state. Local profile never expires/revalidates (M3). |
| C4 | Rate limiting/lockout | **N-A** | No auth endpoints; Google-side throttling applies. |
| C5 | OAuth correctness | **PASS-partial** | Credential Manager + official Google ID library; correct Web-client-ID pattern. Payload claims unverified (M3); consent screen in Testing (H3). |
| C6 | Account deletion | **PASS** | See A3. |
| C7 | Reviewer access | **FAIL (Console)** | See A5. |
| C8 | Account recovery | **N-A** | No app passwords to recover; Google account recovery is Google's. |
| C9 | Privilege separation | **N-A** | No admin/user account tiers; no bootstrap endpoints. |

### (d) Privacy & law (GDPR + DPDP)

| # | Item | Verdict | Evidence / gap |
|---|---|---|---|
| D1 | Lawful basis & purpose | **PASS** | Data inventory in `DATA-SAFETY-DRAFT.md` + policy "Purpose and lawful basis" section; everything on-device for service provision. |
| D2 | Consent quality | **PASS** | Sign-in optional with plain-language copy; notifications opt-in; caution acknowledgements recorded per technique (`Prefs.cautionDone`). No sensitive permissions (no Usage Access/Accessibility/health data). |
| D3 | Data minimisation | **PASS** | No INTERNET needed by app logic (but see M1 — merged manifest carries it via libs); no analytics/ads SDKs; permissions each justified in the draft. |
| D4 | Access & portability | **PASS** | Diary export txt/JSON via share sheet (`DiaryExport`, Settings + Diary screen). |
| D5 | Erasure & correction | **PASS** | Per-entry delete, delete-all diary, delete-all data, account deletion; correction by edit/delete (no server record). |
| D6 | Retention | **PASS** | "Until you delete it" + disclosed 200-entry diary cap (matches `DiaryStore.MAX_ENTRIES`); no server retention exists. |
| D7 | Breach notification | **FAIL-partial** | Policy commits to lawful notification; no internal runbook (L7). Low real risk with no server data. |
| D8 | Privacy by design | **PASS** | Private-by-default everywhere; this audit + fix pass are the design-stage review; no dark patterns found (paywall is notably honest). |
| D9 | DPDP specifics | **PASS*** | Grievance officer named (Manoj Ramamurthy, Bengaluru) + SLA in policy; Hindi summary present. *Inbox-monitoring confirmation open (Manu). Children: 13+, no collection (L8). |
| D10 | Store declarations accuracy | **FAIL-partial** | Draft is thorough but contradicts merged manifest on INTERNET (M1) and needs the A12 fixes (H1/H2) to stay truthful. Not yet submitted. |
| D11 | Tracking/ATT | **PASS** | No tracking SDKs, no advertising ID, no fingerprinting. (Android-only; ATT N-A.) |
| D12 | Processors & transfers | **PASS-partial** | Processor register = Google Play + Google sign-in only, disclosed. Voice-provider licence unresolved (H4) is the open processor/licence item. |
| D13 | Health & sensitive content | **PASS** | Non-medical disclaimer in-app (`strings.xml:47`), Terms §5, listing; per-technique contraindications + caution gates; initiation boundary enforced in code (closed-door lessons info-only) and Terms §6; no diagnosis/treatment claims found. |

### (e) ISO 27001-aligned controls

| # | Item | Verdict | Evidence / gap |
|---|---|---|---|
| E1 | Asset inventory | **PASS-partial** | Docs cover repos/keystore/launch assets (`RELEASE_SIGNING.md`, licence register); no single asset register document. |
| E2 | Access control | **PASS-partial** | GitHub/Cloud access is Manu's accounts; CI secrets model prepared. MFA/access-review evidence not recorded. |
| E3 | Logging & monitoring | **N-A now** | No production service to monitor in Variant A. Revisit with mirror. |
| E4 | Incident response | **FAIL** | No IR runbook (L7). Blocks scale, not a free launch. |
| E5 | Change management | **PASS-partial** | Git + CI + tagged releases in place; live CI is stale (H6) and v0.3.0 not yet pushed/tagged. |
| E6 | Supplier review | **PASS-partial** | Licence register reviews voice/KRI/SRF/fonts; Google is the only runtime supplier. |
| E7 | Secure development | **PASS-partial** | This standard applied; tests (12 test files incl. crypto, token-guard, deep-link, contrast) + lint gate prepared. Secrets scanning in CI absent (M8). |
| E8 | Business continuity | **FAIL** | Keystore escrow/backup incomplete (M5). |

### (f) User compatibility

| # | Item | Verdict | Evidence / gap |
|---|---|---|---|
| F1 | OS version support | **PASS** | target/compile SDK 36, minSdk 24 (deliberate); edge-to-edge/configChanges handled. Live CI must be updated to build it (H6). |
| F2 | Device & tablet layouts | **FAIL (evidence)** | 640dp centred column; no tablet screenshots (M9). |
| F3 | Accessibility | **PASS-minimum** | 100 contentDescriptions, live regions + state descriptions, computed AA contrast (ContrastTest), ≥48dp targets on primary actions, audio-first eyes-closed flows with haptics. No TalkBack walkthrough record yet — do one during closed test. |
| F4 | Localisation readiness | **FAIL-partial** | Settings/tab strings externalised EN+HI; ~97 hardcoded strings remain (fix report, honest); Hindi voice unreachable (H1); Hindi text not native-reviewed (disclosed). |
| F5 | Offline behaviour | **PASS** | Fully offline by design; billing degrades to honest Unavailable+Retry; content packs fall back to bundled content. |
| F6 | Performance budgets | **PASS-partial** | Bundled content, IO-dispatched pack load, no polling loops found; APK 81MB (voice-heavy) — AAB delivery mitigates. No low-end device profile recorded. |
| F7 | Input & state robustness | **PASS** | Monotonic session clock; pause-shift handling; FGS survives lock/switch; WorkManager + boot receiver; process-death-safe DataStore. Entitlement wall-clock caveat (L3). |

---

## 3. What "security auditing" had already been done before this audit

For the record (Manu asked): yes — a store-rejection audit + fix pass ran on 13 Dec (`App-Store-Rejection-Audit.md`, `KriyaBreathing-Fix-Report.md`) and closed 4 FAILs (billing honesty, account deletion, reviewer path, privacy links, contrast, token-vault encryption, deep-link validation, backup truth). This audit independently re-verified those fixes in code and found them genuinely in place. The remaining gaps above are what that pass could not close (Console steps, licences, screenshots) plus three new code-level findings (H1, H2, M1) and the OAuth Testing status (H3).

## 4. Minimum fix list to reach READY

**Code (agent, one pass):**
1. Hindi toggle wired + gated (or Hindi removed from Premium claims) — H1.
2. Talks gating reconciled with paywall/Terms claims; dead `PremiumFeature` enum wired or deleted — H2.
3. Paywall fine-print "no accounts" corrected — M6.
4. `networkSecurityConfig` added (system CAs only in release) — M2.
5. ID-token claim validation (`aud`/`iss`/`exp`/`email_verified`) + stale-profile revalidation — M3.
6. INTERNET permission: strip-and-retest or correct all declarations — M1.
7. b64 checksum manifest verified in CI decode — M7.
8. FLAG_SECURE on Diary/Account; encrypt account store — L1/L2 (same pass, cheap).

**Manu (Console/accounts, ~half a day + closed-test clock):**
9. Publish OAuth consent screen to Production — H3.
10. Voice licence decision (confirm / re-voice / device-TTS launch) — H4. KRI path decision (apply / trim / accept risk) — licence register §2.
11. Play Console: app creation, products, licence testers, App Access text, FGS declaration + video, Data Safety Variant A (post-M1 wording), Health declaration, target audience 13+ — H5.
12. Play App Signing enrolment + keystore 3-2-1 backup + CI secrets — M5.
13. Apply prepared CI workflow in Chrome; green v0.3.0 CI run with test/lint gates — H6.
14. Screenshots (phone + tablet sets) from the internal-track build — A7/M9.
15. Confirm support/grievance inbox monitoring — A9.
16. Closed test 12 testers × 14 days, then production application.

**Post-launch hardening (dated, non-blocking for a free-tier launch):** Play Integrity + cotax mirror with server-side token verification (M4), dependency-scan cadence (M8), IR/breach runbook (L7), two-pane tablet layouts (M9), full Hindi UI string extraction + native review (F4), TalkBack walkthrough record (F3).

**Gate sign-off:** sections (a)–(d) contain FAILs today (A1/A5/A6/A7/A12, B4/B5/B7, D7/D10) → **submission blocked** until §4 items 1–16 land. No finding requires redesigning anything; the app's privacy architecture is its strongest asset and every fix above is incremental.
