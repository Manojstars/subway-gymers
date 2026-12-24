# Asset & processor register — Kriya Breathing (v0.9.0, 2026-12-24)
ISO 27001-aligned (E1/E6) + GDPR/DPDP processor register (D12). Alignment only; no certification claimed.
## Assets
| Asset | Where | Owner / gate |
|---|---|---|
| Android app com.kriyabreathing.app | ~/workspace/kriya-breathing-android, GitHub subway-gymers/kriya-android | Manu; Premium hidden |
| Web PWA | ~/workspace/kriya-breathing-app, GitHub Pages | Manu; custom domain pending |
| Kriyaba backend | ~/workspace/kriyaba-ai-app, cotax Docker (Funnel test URL) | Deploy pending parent script; production domain pending |
| Release keystore | workspace (gitignored), password outside project | 3-2-1 backup/escrow = Manu blocker |
| Voice cues / artwork | bundled res/raw + drawable | Guide-voice licence UNVERIFIED — not sellable as paid premium |
| World-chanting audio | procedural synth, no files | Licence-clean (WORLD-CHANTING-AUDIO-PROVENANCE.md) |
## Processors / sub-processors
| Processor | Data | Basis / note |
|---|---|---|
| Google (Credential Manager, Play Billing) | optional sign-in profile (on-device), purchases via Play | Optional, non-gating; OAuth consent publish = Manu |
| Kriyaba server (cotax) | consented question text, session id/token, reports | Consent-gated, revocable; ≤2h memory; reports ≤12 months |
| Third-party AI providers via FreeLLMAPI | question + KB passages to compose reply | Named in consent copy; free-tier training-use terms = verify before charging |
| GitHub Pages | static web hosting | No user data collected by us there |
No analytics, ads, or tracking SDKs.
