# Data Safety Draft — Kriya Breathing (Play Console form answers)

Play's Data Safety section declares data the **developer** collects
(shares/transmits off-device). Data that never leaves the device is
not "collected" in Play's sense. Kriya Breathing v0.2.0 is local-only:
no accounts, no analytics, no ads SDKs, no network calls in the app
(the cotax entitlement mirror is off). Two variants below — submit
**Variant A** for the launch build; switch to **Variant B** in the
same release that enables the cotax mirror.

## What the app holds, and where

| Data | Where it lives | Leaves device? |
|---|---|---|
| Spiritual diary entries | On-device DataStore (`kriya_prefs`) | Never |
| Practice log (sessions, minutes, 7-day view) | On-device DataStore | Never |
| Saved routines, Learn progress, preferences | On-device DataStore | Never |
| Presence/Sit Together reminder times | On-device DataStore + local alarms | Never |
| Entitlement cache (premium flag, product id) | On-device SharedPreferences (`entitlement_cache`) | Never (v1) |
| Purchase token (from Play) | Handled by Play Billing on-device (v1) | Only to Google Play's own service |
| Payment details (card/UPI) | Google Play only — the app never sees them | To Google, under Google's policy |

Diary privacy note for the engineering record: the v0.2.0 trust slice
excludes the diary from Android backup and encrypts it at rest
(panel J4). Neither changes Data Safety answers (still on-device),
but both are worth stating in the privacy policy — done.

## Variant A — launch build (local-only, mirror off)

Play Console → App content → Data safety:

1. **Does your app collect or share any of the required user data
   types?** → **No.**
   (Everything user-generated stays on the device. Play Billing
   purchase processing is performed by Google Play; the developer
   receives no personal data from it in this configuration.)
2. **Is all user data encrypted in transit?** → Not applicable /
   the form skips this when nothing is collected. If asked:
   "No data is transmitted."
3. **Do you provide a way for users to request data deletion?** →
   No account exists; deletion = clear app data or uninstall.
   Play's account-deletion requirement applies to apps with
   accounts — Kriya Breathing has none. State in the form's
   free-text (if offered): "No accounts. All data is stored only on
   the device and is deleted by clearing app data or uninstalling."

Resulting store badge: "No data collected · No data shared" — true
for this build, and a genuine trust asset for a diary app. Keep it
that way as long as possible.

## Variant B — only when the cotax entitlement mirror is enabled

Enabling `EntitlementConfig.COTAX_ENTITLEMENT_URL` sends the Play
purchase token to our server for validation. That is data collection:

1. **Collects data?** → Yes.
2. **Data type:** Financial info → **Purchase history**
   (purchase token + product id, used solely to validate Premium).
   - Collected: Yes. Shared: No.
   - Purpose: App functionality (entitlement validation).
   - Optional/required: Required for Premium features; free tier
     works without it.
   - Ephemeral: No (server keeps entitlement state + RTDN log).
3. **Encrypted in transit?** → Yes (HTTPS via Caddy, TLS 1.3
   X25519MLKEM768 hybrid).
4. **Deletion:** purchase-token records deleted on request to the
   support email; on-device data still deleted by uninstall/clear.
   (Server slice must implement the deletion path before Variant B
   is submitted.)
5. Update PRIVACY-POLICY.md §"Premium purchases" in the same release.

## Permissions declared (for the release review, not Data Safety)
- `POST_NOTIFICATIONS` — opt-in presence/Sit Together reminders,
  scheduled locally; no push service, no device token leaves the phone.
- `com.android.vending.BILLING` — Play Billing.
- No INTERNET permission in Variant A. (Variant B adds it.)

## SDK inventory (Data Safety asks implicitly via "third parties")
- Play Billing Library 7.1.1 — Google; processes purchases under
  Google Play's own declarations.
- AndroidX (Compose, DataStore, Lifecycle) — on-device only.
- No analytics, ads, crash-reporting, or social SDKs in v0.2.0.
  (If GlitchTip crash reporting is ever enabled — panel J4 design —
  it is opt-in and self-hosted; revisit this draft then.)

## Accuracy checklist before submitting
- [ ] Build submitted has `COTAX_ENTITLEMENT_URL = ""` (Variant A)
- [ ] Merged manifest has no INTERNET permission (Variant A)
- [ ] No new SDK added since this draft without re-checking it
- [ ] Privacy policy URL live and matching these answers
- [ ] Diary backup-exclusion + encryption actually shipped (trust
      slice) before the privacy policy claims them
