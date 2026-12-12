# Closed Test Plan — Kriya Breathing (12 testers × 14 days)

Manu publishes on a **personal** Play developer account (independent;
no organisation account). For personal accounts created after
13 Nov 2023, Play requires a closed test with **at least 12 testers
opted in continuously for 14 days** before production access can be
requested. The 14-day clock is the critical path of the whole launch
— start it the day the first AAB is uploadable, not when everything
feels finished.

## Checklist

### Setup (🔑 MANU-ONLY in Play Console)
- [ ] Create the app in Play Console (name, default language en-IN
      or en-US, free app, declarations)
- [ ] Complete App content preliminaries that gate testing: privacy
      policy URL, Data Safety (Variant A), content rating, target
      audience — drafts in this launch folder
- [ ] Testing → Closed testing → create track (e.g. "Founding
      testers"), upload the signed AAB
- [ ] Create the tester list: a Google Group or email list of ≥15
      addresses (recruit 15–18; expect 2–3 drop-offs, the rule needs
      12 *continuously* opted in)
- [ ] Copy the opt-in URL; send it to testers with the copy below
- [ ] Verify each tester shows "opted in" in the track's tester list
      — the clock only counts opted-in testers

### The 14 days
- [ ] Day 0: opt-in link out; confirm 12+ opted in; note the date —
      earliest production-access application = Day 14
- [ ] Day 0–2: smoke feedback round (installs? first sitting? crash?)
- [ ] Day 7: mid-test nudge + one AAB update if fixes landed (updates
      do not reset the clock; tester continuity does)
- [ ] Day 10: check opt-in count again — replace anyone who dropped
      *before* the count falls below 12
- [ ] Day 14: final feedback round; draft the production-access
      questionnaire answers (below)
- [ ] Apply for production access; expect review questions about how
      testing was run and what changed

### Feedback loop
- [ ] One feedback channel testers actually use: a Google Form or a
      WhatsApp group (form preferred — answers stay structured)
- [ ] Form questions: device/Android version · Did your first sitting
      work end-to-end? · Which technique did you sit with most? ·
      Anything confusing or broken? · Would the free tier alone keep
      you practising? · One thing that would make Premium worth it?
- [ ] Log every crash/ANR from Play Console → Android vitals; fix
      blockers in a track update, note fixes for the questionnaire

## Tester recruitment copy (paste-ready)

### Short (WhatsApp / community post)
> 🙏 I'm launching **Kriya Breathing** — a calm, voice-guided app for
> Kriya Yoga practice: guided pranayama, a silent meditation timer,
> a sequenced Learn path, and weekly group sits. Your daily sitting
> is free forever.
>
> Before it reaches the Play Store, I need 12+ testers for a 14-day
> closed test. It takes 2 minutes to join (tap the link, opt in,
> install) and then just practise as you normally would. Honest
> feedback — especially anything broken or confusing — helps more
> than praise.
>
> Join here: [opt-in URL]
> Thank you for helping this reach fellow seekers. — Manu

### Email / longer post
> Subject: Invitation — test Kriya Breathing before launch
>
> Namaste,
>
> I've built Kriya Breathing, an Android app for Kriya Yoga practice
> in the lineage of Mahavatar Babaji: voice-guided kriyas (Hong-Sau,
> 8 Stroke, Sitali free forever), a Sit in Silence meditation timer,
> a step-by-step Learn curriculum, a private spiritual diary, and
> weekly synchronized group sits.
>
> Google Play asks new developers to run a 14-day closed test with at
> least 12 testers before public launch. I'd be grateful if you'd be
> one of them:
>
> 1. Open this link on your Android phone: [opt-in URL]
> 2. Tap "Become a tester", then install from the Play Store link.
> 3. Practise as you normally would over the next two weeks.
> 4. Tell me what worked, what confused you, and what broke: [form URL]
>
> Your diary and practice data stay only on your phone — the app has
> no accounts and no trackers. Testers will be thanked in the app's
> credits at launch.
>
> With gratitude, Manu

## Production-access questionnaire — draft answers

Play asks (personal accounts) roughly: how you recruited testers,
how they tested, what feedback you received, and what you changed.

- **Recruitment:** "Testers were recruited from my personal network
  and yoga/meditation communities via WhatsApp and email invitations
  with the closed-track opt-in link. 15 testers opted in; 12+
  remained opted in for the full 14 days."
- **Testing conducted:** "Testers installed the closed-track build
  and used the app for daily practice: guided sessions, the silence
  timer, Learn lessons, diary, reminders, and group sits. Feedback
  was collected through a structured form plus Play Console crash
  reports; a mid-test update shipped fixes."
- **Feedback & changes:** *(fill from the real log — keep a running
  list during the 14 days; e.g. "Fixed reminder not surviving
  reboot; clarified first-session instructions; corrected a
  countdown display." Specifics beat generalities.)*
- **Why production:** "The app is feature-complete for v1: free
  daily practice, Premium via Play Billing, privacy policy and Data
  Safety completed, no unresolved crashes in Android vitals."

## Risks & mitigations
- **Tester drop-off below 12** resets continuity → recruit 15–18,
  check the count on days 0, 7, 10.
- **Testers on the same Play account / family sharing confusion** →
  each tester opts in with their own Google account; the install
  must come through the opt-in link.
- **Billing during closed test:** subscriptions can be tested with
  licence testers + test payment methods; real purchases in closed
  tracks are possible but refund them promptly — prefer licence
  testers for purchase-flow validation (see BILLING-INTEGRATION.md).
- **Clock starts late** → upload the first AAB as soon as it
  installs cleanly; polish ships as track updates during the 14 days.
