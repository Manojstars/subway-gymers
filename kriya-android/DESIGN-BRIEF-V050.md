# Design Brief — v0.5.0 Navigation + Onboarding Redesign

## 1. Design brief
- **Product in one sentence:** Kriya Breathing is a voice-first Kriya practice companion where Babaji breathes with you — now greeted by name, and organised into three calm sections: **Breathe, Learn, Connect**.
- **Single primary action per screen:** Welcome → "Sign in with Google" (or continue without); Name → "Continue"; Age → "Continue"; Intention → "Begin"; Breathe → "Begin today's sit"; Learn → "Continue the path"; Connect → "Sit together" (next group sit).
- **Emotional tone:** a temple doorway, not a form. Warm, unhurried, personal — Kriyaba asks your name before anything else.
- **Palette direction:** unchanged v0.4.0 token family (temple cream/gold OKLCH, light+dark). Welcome flow uses the Dark Temple variant (deep brown ground, gold medallion) so the first-run feels like entering; the three sections keep the cream day variant. One token family, two moods — as established.
- **Reference products admired:** Headspace (one-question-per-screen onboarding, warm personalisation), Insight Timer (gentle community framing without noise), Apple Fitness+ (clear 3-part IA, profile chip in header).
- **Must NOT look like:** a sign-up form wall; a settings questionnaire; a gamified streak app; a tab bar with 5 competing destinations.
- **Audience/devices:** Indian + global practitioners on mid-range Android; large-type friendly; one-hand use.

## 2. Visual system
Existing KriyaColors/KriyaFonts/Tokens unchanged. New elements reuse: Medallion (breathing), GoldPrimaryButton, cards (RadiusCard), FilterChip-style selectors, 4dp spacing grid. Profile chip = 36dp circle, gold ring, initial letter in display serif.

## 3. Screen states
- Welcome: signed-out / signing-in (progress) / signed-in (name prefilled) / sign-in failed (honest retry + continue-without) / offline (continue-without emphasised).
- Name: empty (Continue disabled + "Prefer not to say"), prefilled from Google, edited.
- Age: no selection (Continue disabled), band selected, Under-18 → guardian notice state, Prefer-not-to-say.
- Intention: skippable; selection optional.
- Breathe/Learn/Connect: existing empty states preserved (no diary entries, no routines, no lessons completed).
- Under-18 restricted: account + Premium surfaces show the guardian-consent notice instead of purchase/sign-in actions.

## 4. Interaction & motion
Step transitions: 200ms fade/slide (existing tokens); progress dots as in v0.4.0 onboarding; breathing medallion respects reduced-motion (existing BreathingFigure fallback). Back returns to previous step; system back on step 1 exits flow only via "Continue without account" honesty (flow is skippable end-to-end, never a wall).

## 5. Hierarchy
One primary (gold) action per welcome step; "Continue without account" / "Prefer not to say" / "Skip" are quiet text actions. Three tabs only; Settings/Profile behind the header chip, never a fourth tab.

## 6. Feature depth / failure paths
- Google sign-in fails/cancelled → stay on Welcome with honest message + continue-without path (no dead end).
- Name left blank → "Prefer not to say" path stores no name; greetings fall back gracefully.
- Under 18 → DPDP: no account, no Premium purchase, no data beyond local prefs; free practice fully available; copy explains guardian consent route honestly (no fake consent form).
- Migration (v0.4.x users): profile flow shown once, prefilled from Google profile if signed in; practice history untouched.
- Profile editable in Settings → Profile; deleted with account deletion / delete-all-data.

## 7. Copy voice
Short, warm, active. "What shall Kriyaba call you?" not "Enter display name". Age asked as a band, explained in one line: "We ask for a range, never your birth date."

## 8. Self-review
Contrast: existing verified tokens. No emoji icons (KriyaIcons line set; add Breathe/Connect icons in same style). 390px + tablet width cap (640dp) preserved. TalkBack labels on chip, steps, tabs.
