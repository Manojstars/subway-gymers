# Release Checklist — Kriya Breathing v0.3.0 → Play Store

Legend: 🔑 = Manu-only (Play Console / account / payment actions no
agent can do). Everything else is parent/agent work. Order matters:
the closed-test clock (CLOSED-TEST-PLAN.md) is the long pole.
*Updated 13 Dec 2026 after the store-readiness fix pass
(`KriyaBreathing-Fix-Report.md`).*

## 1. Build & signing

- [x] Billing dependency + BILLING permission wired; BillingManager
      + PaywallV020 live (Play Billing 7.1.1). Prices come only from
      Play ProductDetails — no fallback prices in the build
- [x] `versionName = "0.3.0"`, `versionCode = 4`, compile/target SDK
      36 (Play's API-36 requirement from 31 Aug 2026). Bump
      versionCode monotonically for every upload; Play rejects
      re-used versionCodes
- [ ] `./gradlew :app:bundleRelease` green in CI; run the AAB
      verification steps in BILLING-INTEGRATION.md §5 (merged
      manifest: no INTERNET, BILLING present, allowBackup=false;
      bundletool install; internal-track install)
- [x] Release build hygiene: R8 minify + shrink resources enabled,
      lint `abortOnError=true`, no debug logging of purchase tokens,
      `allowBackup=false` + backup/transfer exclusions for every
      store (diary, DataStore, entitlement cache, UI prefs,
      reminder mirror, WorkManager DB)

### Play App Signing & keystore backup
- [ ] 🔑 Enrol in **Play App Signing** at first AAB upload (default
      for new apps): Google holds the app signing key; our keystore
      becomes the *upload key* only. Losing the upload key is
      recoverable via Play support; losing an unenrolled signing key
      is fatal — enrolment is the fix for the panel's keystore
      single-point-of-failure finding
- [ ] Upload keystore (`kriya-breathing-release.keystore`, alias
      `kriyabreathing`): back up 3-2-1 — (1) CI secrets (GitHub
      Actions: `KEYSTORE_FILE` base64, `KEYSTORE_PASSWORD`,
      `KEY_ALIAS`, `KEY_PASSWORD` — the build's env contract),
      (2) Manu's offline copy (encrypted drive/USB), (3) one more
      offline copy in a different location. Custody as of 13 Dec
      2026: keystore chmod 600 in the project folder (git-ignored,
      never committed); password file moved OUT of the project to
      `~/.local/share/kriya-breathing/keystore-password.txt`
      (dir 700 / file 600) on the build machine; `tools/sign-apk.sh`
      reads it from there. RELEASE_SIGNING.md holds the full
      procedure (never the passwords)
- [ ] Verify CI produces a signed AAB from secrets alone (clean
      runner, no workspace keystore present)

## 2. Play Console app setup (🔑 MANU-ONLY)

- [ ] Developer account: personal, $25 one-time (done at account
      creation); identity verification completed
- [ ] Create app: name "Kriya Breathing: Meditate", default language,
      free app, contact email (monitored — it is public)
- [ ] Store listing: copy from PLAY-LISTING.md; screenshots +
      feature graphic + icon from SCREENSHOT-PLAN.md
- [ ] Privacy policy URL:
      https://manojstars.github.io/subway-gymers/kriya-breathing/privacy/
      (published by the fix pass; verify HTTP 200 + no placeholders
      before review). Terms URL:
      https://manojstars.github.io/subway-gymers/kriya-breathing/terms/
      🔑 Manu confirms krishnaformanu@gmail.com is monitored for
      Kriya support/grievance mail (one-line change in the two
      pages + EntitlementConfig if not)
- [ ] Data Safety: submit Variant A from DATA-SAFETY-DRAFT.md;
      account-deletion web URL =
      https://manojstars.github.io/subway-gymers/kriya-breathing/privacy/#delete-account
- [ ] App access declaration: "All or some functionality is
      restricted" with the exact instructions in
      REVIEWER-ACCESS.md (licence-tester test purchases; sign-in
      optional, no credentials needed). Add the licence testers
      under Setup → Licence testing BEFORE submitting
- [ ] Foreground-service declaration: paste from
      FGS-DECLARATION.md (mediaPlayback) + record the demo video
      from its script
- [ ] 🔑 Google sign-in: create the OAuth **web** client ID in
      Google Cloud and put it in `R.string.google_web_client_id`
      before any build that claims sign-in works (until then the
      app honestly reports sign-in as not configured)
- [ ] Ads declaration: **No, my app does not contain ads**
- [ ] News app: No · COVID-19 app: No · Government app: No ·
      Financial features: No (subscriptions are Play-processed)
- [ ] Health apps declaration (Play asks since 2024): app category
      Health & Fitness; declare it does not access Health Connect /
      body sensors and makes no medical claims

## 3. Products (🔑 MANU-ONLY — Monetize → Products)

Subscriptions (create base plan first, then the trial offer):

| Product ID | Base plan | Price | Offer |
|---|---|---|---|
| `premium_annual` | `annual`, auto-renewing, 1 year | ₹1,999 (set US $49.99, let Play localise the rest) | `trial-7d`: free trial 7 days, eligibility "new subscribers only", no intro price after trial |
| `premium_monthly` | `monthly`, auto-renewing, 1 month | ₹299 (US $7.99) | none |
| `founding_lifetime` | One-time product (in-app product), non-consumable | ₹4,999 (US $99) | none |

- [ ] Grace period: enable Play's account-hold/grace settings on
      both subscriptions (default grace ≈ 30 days for annual, 7 for
      monthly — accept defaults at launch)
- [ ] Pause: subscriptions are pausable by default in Play (1–3
      months) — confirm "allow pausing" is on; the paywall copy
      promises it
- [ ] Founding cap: calendar a manual check — deactivate
      `founding_lifetime` at 500 sales or 90 days after launch,
      whichever first; announce the retirement in What's New
- [ ] Licence testers: add Manu's + testers' accounts under
      Setup → Licence testing so purchase flows can be tested
      without real charges
- [ ] Regional pricing review: sanity-check Play's auto-conversions
      for US/UK/EU/IN; override outliers rather than accepting a
      ₹1,999→$24.99-style drift

## 4. Content rating & audience (🔑 MANU-ONLY form, draft answers)

IARC questionnaire draft (expected rating: **Everyone / 3+**):

- Violence, sexual content, language, controlled substances,
  gambling: **No** to all
- User-generated content: **No** — the diary is private, on-device,
  never shared or visible to other users; no chat, no uploads
- User interaction / location sharing: **No** (Sit Together is a
  synchronized local timer at fixed times; no chat, video, live
  room or any in-app communication — the earlier live-room copy
  was removed in the fix pass)
- Digital purchases: **Yes** (subscriptions + one-time purchase)
- Miscellaneous: app contains religious/spiritual content presented
  devotionally (answer any religion question factually; it does not
  raise the rating)

Target audience & content:
- Target age: **13+** (13–15, 16–17, 18+ groups). The app is not
  designed for children; do **not** opt into Designed for Families.
- "Appeals to children" questions: No — no child-directed characters,
  language, or marketing. (Kriyaba artwork is devotional art for
  adult practitioners.)
- News/magazine, education claims: none made.

## 5. Testing tracks → production

- [ ] Internal testing track first: Manu + 1–2 devices, full billing
      test matrix (BILLING-INTEGRATION.md §5) green
- [ ] Closed testing track: 12+ testers × 14 days
      (CLOSED-TEST-PLAN.md) — start the clock ASAP
- [ ] Production access application (🔑) with the drafted answers
- [ ] Production release: staged rollout 20% → 50% → 100% over
      several days, watching Android vitals (crash/ANR) and reviews
- [ ] Release notes (What's New): lead with the free sitting, then
      Premium, then fixes. Draft:
      "Your daily sitting is here — free forever. Babaji now
      breathes with you in every guided session. New: Sit Together
      shared-silence sits, Learn Stages 2–4, the full kriya
      library, talks and Hindi voice guidance with Premium, and a
      Founding Lifetime plan for our first 500 members."

## 6. Post-launch operations

- [ ] RTDN + cotax entitlement mirror (server slice) before the
      first renewal cycle matters (~month 2); switch Data Safety to
      Variant B in that release
- [ ] Monthly: review subscription metrics (trial→paid, churn,
      grace recoveries) in Play Console → Monetize → Reports
- [ ] Founding Lifetime counter check weekly until retired
- [ ] Reply to reviews within 48h; never argue theology in review
      replies — thank, clarify the free tier, offer support email
- [x] Hindi voice guidance ships in v0.3.0 (285 bundled clips);
      paywall + listing copy state it plainly. Full Hindi UI
      localisation is staged (Settings/tabs done; remaining strings
      ship-soon) — do not claim a fully Hindi app until extraction
      completes
- [ ] Licence decisions before charging (LICENCE-REGISTER.md):
      Calming Shawl voice redistribution, KRI/3HO permission,
      artwork generator terms — 🔑 Manu decides; device-TTS fallback
      is already in Settings if the voice must change

## Manu-only summary (🔑 — nothing here can be delegated)
1. Play Console account actions: app creation, declarations, forms
2. Product creation + pricing + licence testers
3. Confirm support/grievance inbox (krishnaformanu@gmail.com) is
   monitored for Kriya mail
4. Google Cloud OAuth web client ID for sign-in
5. Play App Signing enrolment + 3-2-1 keystore backup copies
6. Licence decisions (voice, KRI/3HO, artwork) — LICENCE-REGISTER.md
7. Closed-test opt-in distribution to real humans (12 × 14 days)
8. Production access application + rollout decisions
9. Founding Lifetime deactivation at the cap
10. Screenshot capture on a real device/emulator per
    SCREENSHOT-PLAN.md (store assets: icon + feature graphic are
    prepared in `launch/store-assets/`)
