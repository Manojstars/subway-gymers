# Reviewer Access — Kriya Breathing (Play Console)

*Prepared 13 December 2026. Everything in this file is a Manu
Console step; the app-side work is already done. There is **no**
hidden unlock in the production build — reviewers reach Premium the
same way users do, through Google Play, using licence-tester test
purchases. A debug-only Premium preview exists in debug builds
(Settings → "Reviewer preview (debug only)") and cannot be enabled
in release builds (`BuildConfig.DEBUG` gate in `PremiumAccess`).*

## Why licence testers (not a backdoor)

Play policy requires paid features to be reviewable. The compliant
path is: create the products, add licence testers, and let
reviewers make **test purchases** (no real money moves). A hardcoded
reviewer code or secret unlock in production would itself be a
policy risk (deceptive behaviour / billing bypass) and is
deliberately not present.

## Step 1 — Create the products (Console → Monetise → Products)

Subscriptions:
- `premium_annual` — ₹1,999/year (US $49.99). Base plan: annual,
  auto-renewing. Offer: `trial-7d` — 7-day free trial, **new
  subscribers only** eligibility.
- `premium_monthly` — ₹299/month (US $7.99). Base plan: monthly,
  auto-renewing. No trial (trial is annual-only, matching in-app
  copy).

In-app product (non-consumable):
- `founding_lifetime` — ₹4,999 (US $99). Deactivate after 500 sales
  or 90 days post-launch (in-app copy promises this cap; Console has
  no automatic counter — check sales weekly and deactivate).

Reserved for later (do not create yet): `patron_monthly`,
`gift_annual`.

## Step 2 — Add licence testers

Play Console → Setup → **Licence testing** → add the Google
accounts that will test purchases (Manu's own test account + any
reviewer-support account). Licence testers:
- see "This is a test order" and are not charged;
- can buy subscriptions with accelerated renewal cycles;
- must install from a test track (internal/closed) or the same
  signing key.

Also add the same accounts under Testing → Internal testing →
Testers, and roll the release AAB to the internal track first.

## Step 3 — App Access declaration (Console → App content → App access)

Select: **"All or some functionality is restricted"** and add these
instructions verbatim:

> Kriya Breathing's free practice (Sit in Silence timer, Hong-Sau,
> 8 Stroke, Sitali, diary, Learn Stage 1) is fully usable without
> payment and without sign-in. Google sign-in is optional (Settings
> → Account) and is never required to practise or to review the
> app; it only labels whose Premium to restore. Account deletion
> is in Settings → Account → "Delete account & all my data".
>
> Premium features (Learn Stages 2–4, full kriya library, talks,
> Hindi voice, Sacred Calendar) are unlocked through Google Play
> Billing. To review Premium without being charged:
> 1. Use a Google account added as a licence tester for this app
>    (licence testers make test purchases; no real payment occurs).
> 2. Open the app → tap any Premium item or the Premium tab.
> 3. Choose Annual (includes a 7-day free trial for new
>    subscribers), Monthly, or Founding Lifetime, and complete the
>    Play purchase sheet. The sheet will state it is a test order.
> 4. Premium unlocks immediately. "Restore purchases" is available
>    on the Premium screen and in Settings → Premium.
>
> No credentials are needed: sign-in is optional and no feature is
> gated behind it. A reviewer who cannot use a licence-tester
> account can still review the complete free app; Premium screens
> show live Play prices and the trial terms before any payment
> step.

## Step 4 — Internal test checklist (before closed test)

1. Install internal-track build on a clean device (no prior
   purchase on the account).
2. Premium tab shows Play prices (₹1,999/yr etc.), not fallback
   text. If it shows "Premium plans could not be loaded", products
   are not yet active for that account/track — wait for propagation
   (can take hours) and re-check product status = Active.
3. Buy Annual with licence tester → trial starts → Premium unlocks
   (Learn 2–4, talks, Hindi voice selectable).
4. Cancel in Play → Subscriptions → Premium stays until period end.
5. Reinstall → Restore purchases → Premium returns.
6. Buy Founding Lifetime on a second test account → Premium active,
   no renewal.
7. Airplane mode → app fully usable; Premium state from cache;
   paywall shows the honest "could not be loaded" state with Retry.
8. Settings → Privacy Policy / Terms open the live pages (HTTP 200).
9. Diary: write entry → export txt/JSON via share sheet → delete
   all → confirm empty.
10. Session: start sitting → lock screen → notification controls
    (pause/end) work → end → completion + diary prompt.

## 5. Dormant / build-flagged feature declarations (R3 — no cloaking)

Paste into the App Access instructions or review notes so nothing
in the build is undeclared:

> For full transparency, the submitted build contains these
> inactive seams, none of which change behaviour for any user:
> 1. An entitlement-server client whose endpoint constant is empty
>    in this build; the token verifier fails closed without a
>    pinned key. The app declares no INTERNET permission and makes
>    no network calls.
> 2. A Premium preview toggle that exists only in debug builds
>    (compile-time `BuildConfig.DEBUG` gate); release builds
>    cannot enable it.
> 3. Optional Google sign-in whose OAuth client ID is not yet
>    configured; the UI states this honestly and no feature is
>    gated behind sign-in. (Manu: once the client ID is set, this
>    line is removed and sign-in works as described in the
>    Privacy Policy.)
> 4. Bundled content packs (JSON/audio inside the AAB). There is
>    no content download, remote config or dynamic code in this
>    build.
> 5. Sit Together is synchronized silence at fixed times — no
>    chat, video or live room exists in this build.
>
> AI inventory (R9): the guided voice is pre-rendered synthetic
> speech bundled in the app; "Ask the Knowledge Base" is on-device
> retrieval over bundled texts with citations. No user data is
> sent to any AI service.
>
> Permissions (R7): notifications are requested only when the user
> turns reminders on, after an in-app rationale; the
> mediaPlayback foreground service runs only during a
> user-started sitting. Exact alarms are not used.

## Notes for the review team (optional, Console → Release notes)

> First release. The app is offline-first with no ads or trackers;
> Google sign-in is optional and practice data never leaves the
> device (see Privacy Policy). Premium is sold only through Google
> Play Billing.
> Licence testers can review Premium via test purchases — see App
> Access instructions. The guided voice is AI-generated and is
> disclosed in Settings → About and in the Terms.
