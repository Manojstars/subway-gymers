# Release Checklist — Kriya Breathing v0.2.0 → Play Store

Legend: 🔑 = Manu-only (Play Console / account / payment actions no
agent can do). Everything else is parent/agent work. Order matters:
the closed-test clock (CLOSED-TEST-PLAN.md) is the long pole.

## 1. Build & signing

- [ ] Parent: add Billing dependency + BILLING permission
      (BILLING-INTEGRATION.md §1), wire BillingManager + PaywallV020
- [ ] `versionName = "0.2.0"`; `versionCode` strategy: monotonic —
      CI sets it from the GitHub Actions run number (e.g.
      `versionCode = 2000 + runNumber`) or a manually bumped integer.
      Play rejects re-used versionCodes; never ship two AABs with the
      same code
- [ ] `./gradlew :app:bundleRelease` green; run the AAB verification
      steps in BILLING-INTEGRATION.md §5 (merged manifest, bundletool
      install, internal-track install)
- [ ] Release build hygiene: R8 minify + shrink resources enabled and
      smoke-tested (engineering slice), no debug logging of purchase
      tokens, `allowBackup` excludes the diary (trust slice)

### Play App Signing & keystore backup
- [ ] 🔑 Enrol in **Play App Signing** at first AAB upload (default
      for new apps): Google holds the app signing key; our keystore
      becomes the *upload key* only. Losing the upload key is
      recoverable via Play support; losing an unenrolled signing key
      is fatal — enrolment is the fix for the panel's keystore
      single-point-of-failure finding
- [ ] Upload keystore (`kriya-breathing-release.keystore` + passwords):
      back up 3-2-1 — (1) CI secrets (GitHub Actions:
      `KEYSTORE_FILE` base64, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
      `KEY_PASSWORD` — already the build's env contract), (2) Manu's
      offline copy (encrypted drive/USB), (3) one more offline copy
      in a different location. Record alias + creation date in the
      repo's RELEASE_SIGNING.md (never the passwords)
- [ ] Verify CI produces a signed AAB from secrets alone (clean
      runner, no workspace keystore present)

## 2. Play Console app setup (🔑 MANU-ONLY)

- [ ] Developer account: personal, $25 one-time (done at account
      creation); identity verification completed
- [ ] Create app: name "Kriya Breathing: Meditate", default language,
      free app, contact email (monitored — it is public)
- [ ] Store listing: copy from PLAY-LISTING.md; screenshots +
      feature graphic + icon from SCREENSHOT-PLAN.md
- [ ] Privacy policy URL: live page from `launch/privacy/index.html`
      (web slice publishes; Manu fills the 🔑 placeholders — effective
      date, developer name, support email). URL must be live before
      review
- [ ] Data Safety: submit Variant A from DATA-SAFETY-DRAFT.md
- [ ] App access declaration: "All functionality is available without
      special access" — no login exists. Add reviewer note: "Premium
      features unlock via Google Play subscriptions; the free tier is
      fully usable without purchase. Licence-tester account available
      on request." (Play reviewers do test IAP; make it easy.)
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
  synchronized local timer + link-out; no in-app communication)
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
      "Your daily sitting is here — free forever. New: Sit Together
      weekly sits, Learn Stages 2–4 and the full kriya library with
      Premium, and a Founding Lifetime plan for our first 500
      members."

## 6. Post-launch operations

- [ ] RTDN + cotax entitlement mirror (server slice) before the
      first renewal cycle matters (~month 2); switch Data Safety to
      Variant B in that release
- [ ] Monthly: review subscription metrics (trial→paid, churn,
      grace recoveries) in Play Console → Monetize → Reports
- [ ] Founding Lifetime counter check weekly until retired
- [ ] Reply to reviews within 48h; never argue theology in review
      replies — thank, clarify the free tier, offer support email
- [ ] Hindi pack release: update listing keywords + paywall copy in
      the same release (copy already says "included as it rolls out")

## Manu-only summary (🔑 — nothing here can be delegated)
1. Play Console account actions: app creation, declarations, forms
2. Product creation + pricing + licence testers
3. Privacy placeholders (support email, developer name, date)
4. Closed-test opt-in distribution to real humans
5. Production access application + rollout decisions
6. Founding Lifetime deactivation at the cap
