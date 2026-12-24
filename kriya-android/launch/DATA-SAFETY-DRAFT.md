> **v0.9.0 single submission variant (2026-12-24):** use Variant C (AI chat) — consent-gated question text to Kriyaba server + third-party AI providers, mic via device speech service (audio not stored/transmitted by us), Premium hidden so financial rows N/A, diary/profile on-device only, endpoint = Funnel test URL until production domain. Variants A/B below are history; do not submit them.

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

## v0.6.0 note — Kriya Talk + optional AI companion

Recorded Kriya Talks are bundled audio/captions and stay offline.
**Talk with Kriyaba** adds an optional, consent-gated AI chat. No
question is transmitted before the user agrees on the in-app
consent card, and consent can be withdrawn in Settings → AI
companion (after withdrawal the screen answers only from the
on-device library). For a submitted build containing AI chat, use
**Variant C** below; it supersedes Variant A's "no first-party
network calls" position for this feature only. The store build must
use the production domain endpoint behind Caddy (Go-Live R4); the
Tailscale Funnel URL is a test endpoint only.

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
| Entitlement cache (premium flag, product id) | On-device SharedPreferences (`entitlement_cache`) | Never (v1) — **N/A while Premium is hidden (v0.7.1, `PremiumConfig.ENABLED=false`): billing never connects, no purchase is possible, financial-data rows do not apply. Restore this row when the flag flips back.** |
| Purchase token (from Play) | Play Billing on-device; if ever cached, only as AES-256-GCM Keystore ciphertext (`TokenVault`) | Only to Google Play's own service — **N/A while Premium is hidden (v0.7.1)** |
| Payment details (card/UPI) | Google Play only — the app never sees them | To Google, under Google's policy — **N/A while Premium is hidden (v0.7.1)** |
| Google account profile (sub, email, name, avatar URL) — only if user signs in | On-device DataStore (`kriya_account`) | Never (v1; sign-in itself is handled by Google Credential Manager) |
| Kriyaba consent flag + daily free-question counter | On-device DataStore (`kriya_prefs`) | Never |
| Talk with Kriyaba question text (typed, or recognised from voice by the device speech service) — only after explicit consent | Sent to our Kriyaba server; relevant question + knowledge-base passages forwarded to AI model providers via FreeLLMAPI for reply generation | Yes, only when the user asks with consent on; conversation context in server memory ≤2 h, transcripts not stored in a database |
| Microphone audio (voice questions) | Processed by the device's speech-recognition service to produce text; the app itself never records, stores, or transmits audio | No — not collected by us (see Variant C v0.7.0 addendum) |
| Temporary Kriyaba session identifier | Random UUID generated per app session in memory | Yes, to our server with the question; not a persistent device/account ID |
| Reported AI reply (reply text + reason + optional note + 8-char session prefix) — only if user taps Report | Append-only safety-review file on our server (`reports.jsonl`) | Yes, only on explicit report; no name/email/account identity attached; deleted when no longer needed, ≤12 months |
| Kriya Talk recorded audio + captions | Bundled in the app (`res/raw`, caption timings in code) | Never |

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

## Variant C — v0.6.0 AI chat build (use when Talk with Kriyaba ships)

Start from Variant A for account data, then add:

**v0.7.0 addendum (voice questions + real-time streaming).**
Replies now stream sentence-by-sentence over the same HTTPS
endpoint; the data types below are unchanged. Voice questions add
the microphone (see Permissions): audio is recognised by the
device's speech service and is **not collected by us** — no audio
is recorded, stored, or transmitted by the app; only the
recognised text enters the "Other in-app messages" type below,
under the same consent rules as typed text. In the Play form:
**Audio → Voice or sound recordings: NOT collected** (the app
never captures audio; the device speech service is a platform
service under the device provider's own declarations — note this
precisely in the review notes, with the in-app prominent
disclosure shown before first microphone use).

1. **Collects data?** → Yes.
2. **Messages → Other in-app messages** (the typed question; a
   reported reply when the user reports it):
   - Collected: Yes, transmitted off-device only after the user
     turns on AI consent and asks a question (or explicitly
     reports a reply).
   - Shared: AI model providers receive the question plus
     retrieved knowledge-base passages solely to generate the
     reply. Treat them as processors in the privacy policy; in
     the Play form, mark **Shared = Yes** for this type unless
     the providers' terms/contracts clearly meet Play's
     service-provider exception at submission time. Do not submit
     a "no data shared" badge for the AI build without that check.
   - Purpose: App functionality (AI companion replies).
   - Optional/required: Optional — practice, library answers and
     recorded talks work without AI consent; under-18 profiles
     cannot use AI chat.
   - Ephemeral: question/reply processing is ephemeral (server
     memory ≤2 h, no transcript database). A user-submitted
     report is stored for safety review (see next item).
3. **App activity → Other user-generated content** (report reason
   and optional note):
   - Collected: Yes, only when the user taps "Report this reply".
   - Shared: No (stored only in our server's safety-review file).
   - Purpose: Fraud prevention, security and compliance; App
     functionality.
   - Optional/required: Optional.
   - Ephemeral: No (retained for review; deleted when no longer
     needed and no later than 12 months).
4. **Device or other IDs → Other IDs** (temporary random session
   identifier):
   - Collected: Yes, sent to our server with AI questions; an
     8-character prefix is stored with a report.
   - Shared: No persistent identifier is shared; it is not a
     device ID, advertising ID, or account ID.
   - Purpose: App functionality (conversation continuity and
     abuse rate-limiting).
   - Optional/required: Optional with AI chat.
   - Ephemeral: Yes for chat sessions (≤2 h server memory); the
     report prefix follows report retention.
5. **Encrypted in transit?** → Yes. HTTPS/TLS to the production
   domain endpoint behind Caddy (TLS 1.3, X25519MLKEM768 hybrid).
   The Funnel test URL must be swapped before submission (R4).
6. **Deletion:** turning AI consent off stops all future sends.
   Transcripts are not stored after the short in-memory session,
   so there is no transcript copy to delete. Reports carry no
   account identity; deletion requests go to
   krishnaformanu@gmail.com (include approximate date/reason so
   the report can be located). On-device account/data deletion
   remains as in Variant A.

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
- `INTERNET` + `ACCESS_NETWORK_STATE` — declared by the app
  itself since v0.7.0 (earlier builds removed INTERNET, which
  silently broke the AI companion — fixed; do not claim "no
  INTERNET permission"). First-party HTTPS calls go only to the
  Kriyaba server, only after explicit AI consent, for chat
  questions (typed or voice-recognised text) and user-submitted
  reply reports. Google sign-in and Play Billing use the same
  permission through Google's libraries.
- `RECORD_AUDIO` (v0.7.0) — optional voice questions in Talk
  with Kriyaba. Runtime permission, requested only after an
  in-app prominent disclosure. Audio is recognised by the
  device's speech service (on-device recognizer preferred); the
  app never records, stores, or transmits audio. Microphone
  feature declared `required=false`. No location, contacts,
  camera, or storage permissions.

## SDK inventory (Data Safety asks implicitly via "third parties")
- Play Billing Library 7.1.1 — Google; processes purchases under
  Google Play's own declarations.
- AndroidX (Compose, DataStore, Lifecycle) — on-device only.
- AndroidX Credential Manager + Google ID (v0.3.0) — Google;
  "Sign in with Google" only, user-initiated. No analytics, ads,
  or crash-reporting SDKs.
- Talk with Kriyaba (v0.6.0) adds **no third-party SDK**: the app
  uses platform `HttpURLConnection` to our own server. Server-side
  AI model providers reached through FreeLLMAPI are processors for
  reply generation (see Variant C), not embedded SDKs.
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
- [x] v0.6.0 AI chat re-checked 15 Dec 2026: no new SDK; consent
      gate blocks network before consent (unit-tested); report
      endpoint stores reply text + reason only, no identity
      (live-verified on the test backend)
- [ ] Production AI endpoint swapped from the Funnel test URL to
      the domain behind Caddy before submission (R4)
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
