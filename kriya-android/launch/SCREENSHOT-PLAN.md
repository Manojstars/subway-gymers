# Screenshot Plan — Kriya Breathing Play listing

Play allows 2–8 phone screenshots. We ship 8: the first three carry
the conversion (most users never swipe past them), so they show the
free daily sitting, the living session, and the silence timer.

## The 8 shots

| # | Screen | Caption (≤40 chars, overlaid or in Play's caption slot) | Seed state |
|---|---|---|---|
| 1 | Home — Today's Sitting hero + daily quote | "Your daily sitting — free forever" | Quote visible; Today's Sitting CTA; Kriyaba medallion as medallion (not cropped banner) |
| 2 | Guided session mid-breath (Hong-Sau, Dark Temple) | "Babaji breathes with you" | v0.3.0 breathing figure mid-inhale (chest risen, glow at peak), instruction line synced; chrome auto-faded |
| 3 | Sit in Silence timer, running | "Sit in Silence, 5–60 minutes" | 20:00 counting, bowl start rung, Kriyaba holding the screen |
| 4 | Learn — Stage 1 lesson (Read → Listen → Practise → Reflect) | "Learn the path, lesson by lesson" | Lesson open mid-read; Stage 1 marked free |
| 5 | Satsang Library with filters | "Every kriya, one library" | Category + duration filters visible; Premium chips on depth items |
| 6 | Diary + 7-day average | "A diary that never leaves your phone" | Sample entries (fictional, written for the shot — never real user text); gentle average line |
| 7 | Sit Together countdown | "Sit together, wherever you are" | Next Sunday 06:30 / Wednesday 19:30 IST shared-silence sit counting down; reminder toggle visible; no "join room" language (there is no live room) |
| 8 | Paywall (PaywallV020) | "Premium adds depth — never dignity" | Annual selected, 7-day trial line, Founding Lifetime strip; shoot on the internal track with a licence-tester account after products are Active so prices are Play-real. Never use the debug Premium preview for store shots — it unlocks features but cannot produce Play prices |

Shot order rationale: 1–3 prove the free promise, 4–5 prove depth,
6 proves privacy, 7 proves community, 8 converts. If Play's
preview-video slot is used later, cut shots 1→2→3 as a 20-second
loop.

## Sizes & formats (Play requirements)
- **Phone:** 1080×2400 px (9:20) recommended; Play accepts 320–3840 px
  per side, aspect between 16:9 and 9:16. PNG or JPEG, ≤8 MB each.
  Shoot all 8 at 1080×2400 for consistency.
- **7-inch tablet (optional, recommended):** 1200×1920 or the tablet's
  native; reuse shots 1, 2, 4, 8 minimum.
- **10-inch tablet (optional):** 1600×2560; same 4 shots.
- **Feature graphic (required):** 1024×500 px — Kriyaba medallion
  centred-left on deep temple background, "Kriya Breathing" wordmark,
  tagline "Your daily sitting, free forever." No screenshot UI in it.
- **App icon:** 512×512 px PNG (32-bit, alpha) — the medallion face
  on cream/gold; must match the launcher icon.

## Capture method
1. Use a physical phone or emulator at 1080×2400, font scale 1.0,
   battery/time clean. Emulator demo mode:
   `adb shell settings put global sysui_demo_allowed 1` then
   `adb shell am broadcast -a com.android.systemui.demo -e command enter`,
   `-e command clock -e hhmm 0941`, `-e command battery -e level 100 -e plugged false`,
   `-e command notifications -e visible false`. On a physical phone:
   Do Not Disturb on, clock left as-is.
2. Seed: complete onboarding (goal → sit-time → taster), log 3 sample
   sittings across days for the 7-day view, write 2 fictional diary
   entries, open one Learn lesson. Seed on a throwaway install, then
   "Delete all my data" is NOT needed afterwards — the seed data is
   the shot content; uninstall after capture.
3. Capture with `adb exec-out screencap -p > shot-N.png` — never
   photograph the screen. For shot 2, start the Hong-Sau session,
   wait for the second inhale peak, capture within the 4-second
   inhale so the figure is visibly risen.
4. Tablet sets: 7" (1200×1920) and 10" (1600×2560) — capture shots
   1, 2, 4, 8 in portrait AND one landscape of shot 2 (the app is
   landscape-safe with a 640dp content cap; the landscape shot
   proves it). Play requires tablet screenshots only if the app is
   declared tablet-optimised; we ship them to support the large-
   screen declaration honestly.
5. Captions: burn the caption into a top band in the app's cream/gold
   style (serif display, gold rule) so it survives Play's cropping;
   keep text inside the centre 80% width.
6. Alt text (Play supports per-screenshot alt text — fill it):
   1. "Home screen with today's sitting and the daily quote."
   2. "Guided Hong-Sau session: Babaji's golden figure breathes in
      time with the guidance."
   3. "Sit in Silence meditation timer counting down from 20 minutes."
   4. "A Learn Stage 1 lesson with Read, Listen, Practise and
      Reflect steps."
   5. "The kriya library with category and duration filters."
   6. "The private diary and gentle 7-day practice view."
   7. "Sit Together countdown to the next shared-silence sitting."
   8. "Premium plans with prices, trial terms and the free tier
      explained."

## Guardrails
- No medical claims in captions ("reduces anxiety" is out;
  "breathe, sit, be still" is in).
- No fake social proof (no invented ratings, user counts, or
  testimonials in the graphics).
- Shot 8 must show Play-real prices; if products are not yet live,
  shoot it last and swap it in before production submission.
- Diary shot uses invented entries only; check the frame for any
  personal notification before capture (Do Not Disturb on).
