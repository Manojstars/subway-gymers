# Foreground Service Declaration — Kriya Breathing

*Prepared 13 December 2026 for Play Console → App content →
Foreground service permissions. The app declares one foreground
service type: `mediaPlayback`.*

## What the service does

`SessionForegroundService` (foreground service type
`mediaPlayback`, started with
`ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK`) runs
**only while a guided sitting is in progress**. It:

- plays the bundled guided-voice clips and temple ambience for the
  sitting (audio the user explicitly started);
- keeps the session timer and phase guidance running when the
  screen locks or the user switches apps mid-sitting;
- shows a persistent notification with the session state and
  Pause / Resume / End controls;
- stops itself when the sitting ends, is ended by the user, or the
  app's session completes.

The service never starts on its own: it starts from the user's tap
on "Begin sitting" (or a saved routine / deep link the user opened)
and ends with the session. No microphone, camera, location or
network use is involved; all audio is bundled in the app.

## Console declaration text (paste-ready)

**Foreground service type:** Media playback

**Describe the use case:**
> Kriya Breathing is a guided meditation app. When the user starts a
> sitting, the app plays bundled spoken guidance and ambient audio
> for the length of the sitting (typically 5–30 minutes). The
> mediaPlayback foreground service keeps that user-started audio
> playing and the session timer running while the screen is locked,
> which is the normal way the app is used (eyes closed, phone set
> aside). A persistent notification shows the session state with
> Pause and End controls. The service stops when the sitting ends
> or the user ends it. The service is never started in the
> background without the user's explicit action.

**Why a foreground service is required:**
> Without it, Android would stop the guidance audio and session
> timer when the screen locks, ending the meditation mid-sitting.
> A foreground service with a user-visible notification is the
> platform-recommended mechanism for user-started media playback
> that must continue with the screen off.

**User impact if denied:**
> Guided sittings would stop when the screen locks, making the
> core feature of the app unusable.

## Demo video script (30–45 seconds, screen recording)

1. (0–5s) Open Kriya Breathing → Home. Tap a guided technique
   (e.g. Hong-Sau) → session setup.
2. (5–10s) Tap "Begin sitting". Guidance voice starts; the
   breathing figure animates. Show the session notification in the
   shade: "Sitting in progress" with Pause / End.
3. (10–20s) Lock the screen. Voice guidance continues. Wake the
   screen to the lock screen: media controls visible; tap Pause →
   audio pauses; tap Resume → audio resumes.
4. (20–30s) Unlock → return to the app: session still running with
   correct elapsed time. Tap End → completion screen; notification
   disappears (service stopped).
5. (30–40s) Optional: start Sit in Silence (timer only) → lock
   screen → gentle end bell plays at completion.

Record at 1080p, real device, no edits that skip the lock-screen
segment — the lock-screen continuation is the point of the
declaration.

## Related declarations checklist

- **Exact alarms:** not used. Reminders use WorkManager, with an
  inexact `setAndAllowWhileIdle` fallback; `SCHEDULE_EXACT_ALARM`
  is not declared and no exact-alarm API is called.
- **Wake lock:** `WAKE_LOCK` is held only during an active sitting
  (partial wake lock with a maximum-session timeout, released on
  pause/end) so guidance audio is not cut by CPU sleep mid-session.
- **Notifications:** `POST_NOTIFICATIONS` requested at runtime for
  reminders + session notification (Android 13+); app remains fully
  usable if denied (sessions still run; reminders simply don't
  post). Request is contextual (first reminder enable / first
  session), with rationale copy.
- **Data safety:** no data collected or shared (see
  `DATA-SAFETY-DRAFT.md`).
- **Health apps declaration:** the app is a wellness/meditation
  app, not a medical device; it makes no diagnosis/treatment
  claims and carries a health disclaimer in-app and in the Terms.
