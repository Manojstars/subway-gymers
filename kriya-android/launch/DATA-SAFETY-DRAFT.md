# Data Safety Draft — Kriya Breathing (Play Console form answers)

Play's Data Safety section declares data the **developer** collects
(shares/transmits off-device). Data that never leaves the device is
not "collected" in Play's sense. Kriya Breathing v0.3.0 adds an
**optional** Google account (never required to practise): sign-in
data (Google account ID, email, name, avatar URL) is stored only
on-device today; there is no account server and the diary is never
uploaded. No analytics, no ads SDKs; the cotax entitlement mirror
is still off. Submit **Variant A** for the launch build; switch to
**Variant B** in the same release that enables the cotax mirror.

## v0.5.0 note — practitioner profile

The welcome flow collects, **on-device only**: preferred name,
age band (range, never date of birth), and practice intention.
Stored encrypted (AES-256-GCM), never transmitted, never shared,
excluded from backup. Play Data Safety: still "no data collected"
in Play's sense (nothing leaves the device); declare the local
profile under personal info only if Play's form requires local-only
storage disclosure at submission time. Under-18 band: account and
purchases disabled without parent/guardian consent (DPDP).

## What the app holds, and where

| Data | Where it lives | Leaves device? |
|---|---|---|
| Spiritual diary entries | On-device encrypted file (`diary.enc` in `noBackupFilesDir`, AES-256-GCM, Keystore key) | Never |
| Practice log (sessions, minutes, 7-day view) | On-device DataStore (`kriya_prefs`) | Never |
| Saved routines, Learn progress, preferences | On-device DataStore (`kriya_prefs`) | Never |
| Presence/Sit Together reminder times | On-device DataStore + local alarms/WorkManager | Never |
| Entitlement cache (premium flag, product id) | On-device SharedPreferences (`entitlement_cache`) | Never (v1) |
| Purchase token (from Play) | Play Billing on-device; if ever cached, only as AES-256-GCM Keystore ciphertext (`TokenVault`) | Only to Google Play's own service |
| Payment details (card/UPI) | Google Play only — the app never sees them | To Google, under Google's policy |
| Google account profile (sub, email, name, avatar URL) — only if user signs in | On-device DataStore (`kriya_account`) | Never (v1; sign-in itself is handled by Google Credential Manager) |

Backup truth (verified 13 Dec 2026): `allowBackup=false`, and both
`backup_rules.xml` and `data_extraction_rules.xml` exclude
`datastore/` (covers `kriya_prefs` + `kriya_account`), `diary.enc`,
`no_backup/`, `entitlement_cache.xml`, `kriya_ui_v020.xml`,
`presence_mirror.xml` and the WorkManager DB from cloud backup AND
device transfer. "Never leaves your phone" is literally true,
including through Google Auto Backup. Premium restores via Play,
so restore is unharmed.

## Variant A — launch build (local-only, mirror off)

Play Console → App content → Data safety:

1. **Does your app collect or share any of the required user data
   types?** → **Yes** (because the app offers account creation via
   Google sign-in, declare the account data even though it is stored
   only on-device in v1):
   - **Personal info → Email address**: collected (from Google
     sign-in), not shared. Purpose: App functionality (account
     management / Premium restore identity). Optional: Yes — the
     app works fully without an account.
   - **Personal info → Name**: same as above.
   - **Personal info → User IDs**: Google account ID (`sub`), same
     as above.
   - Everything user-generated (diary, practice log) stays on the
     device and is not collected. Play Billing purchase processing
     is performed by Google Play; the developer receives no payment
     data in this configuration.
2. **Is all user data encrypted in transit?** → Not applicable /
   the form skips this when nothing is collected. If asked:
   "No data is transmitted."
3. **Do you provide a way for users to request data deletion?** →
   **Yes.** The app offers optional account creation, so Play's
   account-deletion requirement applies:
   - **In-app:** Settings → Account → "Delete account & all my
     data" erases the account and all local data immediately.
   - **Web URL (enter in Play Console):** the privacy policy page's
     "Deleting your account and data" section
     (https://manojstars.github.io/subway-gymers/kriya-breathing/privacy/#delete-account).
   - Subscriptions are Play-managed; the deletion flow directs
     users to Google Play → Payments & subscriptions to cancel.
   - No server-side account data exists in v1, so nothing is
     retained after deletion.

Resulting store badge will show the declared personal-info types
with "No data shared". The diary remains uncollected — keep it
that way permanently.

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
- `POST_NOTIFICATIONS` — opt-in presence/Sit Together reminders +
  session notification; scheduled locally, no push service, no
  device token leaves the phone.
- `RECEIVE_BOOT_COMPLETED` — reschedule local reminders after reboot.
- `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` —
  guided-session audio/timer while screen locked (see
  `FGS-DECLARATION.md`).
- `WAKE_LOCK` — held only during an active sitting (timeout-capped).
- `VIBRATE` — gentle session cues.
- `com.android.vending.BILLING` — Play Billing.
- `INTERNET` + `ACCESS_NETWORK_STATE` — present in the **merged**
  manifest, contributed by Google's Play-services libraries
  (Credential Manager sign-in, Play Billing). The app itself makes
  no first-party network calls in Variant A: the only network use
  is Google's own sign-in and billing flows, under Google's
  declarations. Declared truthfully here (audit M1) — do not claim
  "no INTERNET permission" for this build. No location, contacts,
  camera, microphone or storage permissions.

## SDK inventory (Data Safety asks implicitly via "third parties")
- Play Billing Library 7.1.1 — Google; processes purchases under
  Google Play's own declarations.
- AndroidX (Compose, DataStore, Lifecycle) — on-device only.
- AndroidX Credential Manager + Google ID (v0.3.0) — Google;
  "Sign in with Google" only, user-initiated. No analytics, ads,
  or crash-reporting SDKs.
  (If GlitchTip crash reporting is ever enabled — panel J4 design —
  it is opt-in and self-hosted; revisit this draft then.)

## Accuracy checklist before submitting
- [x] Build submitted has `COTAX_ENTITLEMENT_URL = ""` (Variant A)
      — verified in code 13 Dec 2026; token verifier fails closed
      if a mirror URL is ever set without a pinned public key
- [x] Merged manifest permissions reconciled (audit M1, 13 Dec
      2026): INTERNET + ACCESS_NETWORK_STATE arrive via Google
      Play-services libs for sign-in/billing; the app sends no
      first-party data. Re-verify on the final AAB.
- [ ] No new SDK added since this draft without re-checking it
- [ ] Privacy policy URL live and matching these answers
      (publish step in this fix pass; re-verify HTTP 200)
- [x] Diary backup-exclusion + encryption shipped before the
      privacy policy claims them (v0.2.0 trust slice; exclusions
      extended to all stores 13 Dec 2026)
- [ ] Account deletion verified end-to-end on a test account
      (Go-Live A3) and the web deletion URL live in Play Console
- [ ] `google_web_client_id` filled with the real web client ID
      before any build that claims sign-in works (Manu: Google
      Cloud OAuth web client; until then the app honestly shows
      sign-in as not configured)
