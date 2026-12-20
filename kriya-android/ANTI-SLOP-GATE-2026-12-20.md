# Anti-slop + security pass gate — Kriya Breathing v0.7.3

Audit + fix date: 2026-12-20. Manu's order: "run the app against them and
update it" (the 10 AI-slop/security sources, standing rule 2026-12-19).
Surfaces: Android `~/workspace/kriya-breathing-android/` (v0.7.2 → v0.7.3,
versionCode 13), web PWA `~/workspace/kriya-breathing-app/`, Kriyaba backend
`~/workspace/kriyaba-ai-app/` (in-repo fixes only — **not deployed to cotax**;
deploy needs Manu/parent approval). Method: each source fetched/read at
current HEAD; every applicable check applied locally by inspection/grep/
contrast reasoning. No live probing, no installs, no spend.

**Gate verdict: FAIL → fixable, HIGH items fixed in v0.7.3 (backend fixes
await deploy).** Classic copy slop was near-zero; the real failures were
false/stale claims, web paywall theatre, and AI-endpoint abuse surface.
Remaining blockers are Manu decisions (below), not silent skips.

---

## Per-tool verdicts

### 1. miqdadbadjuber/anti-slop — FAIL (narrow) → fixed items below
40-rule UI/copy filter (MIT, free). PASS: no fake stats/testimonials, honest
states, no emoji icons, buzzword scan ~0, reduced-motion + stop controls,
both themes, contrast tokens + ContrastTest on Android. FAIL→FIXED: dead
Sitali 108 chip (now selectable), filter chips 40dp → 48dp, 10sp text → 11sp,
web white-on-gold contrast (~2:1) → dark-on-gold, web tap targets
40/34px → 48/44px, web 10–11px labels → 11–12px, placeholder copy removed.
NOT VERIFIED: R-35 device click-through (Manu phone test is the gate);
radiance/glow dose is identity — reason recorded here: breath-driven light
is the product's core guidance metaphor, one focal element per screen.

### 2. petergyang/no-ai-slop — PASS after fixes
Prose skill (MIT, free). Buzzword/banned-word scan clean in UI copy.
FIXED false claims (the real slop): Settings "Everything lives only on this
phone" (now carves out consent-gated Kriyaba), consent copy now names
third-party AI providers + 2-hour server memory, web privacy page rewritten
to match reality (microphone, AI egress, reports, plain browser storage),
web paywall "Most loved / first 500 / ₹ pricing / notify-me email" theatre
replaced with honest "Everything is free right now" (Premium hidden,
matching Android). Kriyaba devotional voice deliberately not flattened.

### 3. dmmulroy/anti-slop — BLOCKED (install decision) / manual principles pass
Vendored Oxlint plugin, 18 generic + 5 Effect rules; maintainer now prefers
`cloudflare/oxlint-config`. PWA is vanilla JS (type rules no-op). Manual
check: no Reflect, no module mocking, boundary parsing improved (web ID-token
claims now validated). **Manu decision: vendor oxlint vs cloudflare config
vs manual-only, ideally with a TS-migration call. Not installed.**

### 4. benavlabs/vibe-check — FAIL (AI endpoint) → fixed in-repo
17-category checklist applied; scanner NOT run (live probing needs Manu
approval; free/read-only when approved). FAIL→FIXED (backend, undeployed):
no daily/global LLM cap → env-tunable daily ceiling (default 3000) +
per-IP 30/min → 12/min; report endpoint separate 5/min bucket + 10MB
rotation; unbounded sessions/IP buckets → bounded with eviction;
client-chosen session IDs → only ≥32-char unguessable IDs honoured;
no body-size limit → 16KB cap; whitespace message reaching LLM → 422;
no security headers → nosniff/DENY/no-referrer/CSP middleware; health
endpoint leaked config → minimal; `__main__` 0.0.0.0 → loopback default;
Docker root → non-root user. Web: CSP + referrer meta added (GitHub Pages
cannot set real headers — host constraint), SW now caches same-origin OK
responses only, cache v14. PASS: no secrets anywhere, no SQLi/SSRF/uploads,
CORS absent-by-default on backend, generic errors, docs endpoints off.
N/A: RLS, CSRF (no cookies), password hashing, payment webhooks (Premium
hidden; Play RTDN verification required when it un-hides).

### 5. VerifyWise — BLOCKED (licence/paid) / checklist extracted
AI-governance platform, VCEL 1.2: org use = 60-day eval then paid licence
(price unpublished); self-host heavy; evals need model+judge keys. Not run.
Extracted practice now recorded: AI inventory = FreeLLMAPI routes
(qwen3.8-flash → claude-haiku-4-5 → deepseek-v4-flash), consent gate,
honesty label, per-reply report, under-18 block, safety traps. **Manu
decision: licence clarification/paid vs skip-platform (recommended: skip,
keep checklist + a manual eval set before Premium launch).**

### 6. Opencomplai — BLOCKED (install) / low applicability
EU AI Act CI gate, AGPL CLI free, `pip install` not run. Art. 50
transparency effectively satisfied (AI labelled, never claims to be
Babaji). **Manu decision: install only if EU launch is planned.**

### 7. GitHub Code Security (CodeQL) — BLOCKED (enablement/paid)
Free on public repos; private = ~$30/committer/mo. Kotlin/JS/Python all
covered. Manual SAST-equivalent pass done (injection/XSS/traversal/
deserialization clean; web innerHTML sinks escape user/AI data, catalogue
data is bundled-trusted). **Manu decision: enable free CodeQL + secret
scanning on the public repo (settings toggle/workflow via his Chrome);
paid vs skip for any private repo.**

### 8. firetix/vibe-coding-penetration-tester — BLOCKED (key/install/live)
LLM black-box web pentester; needs pip + Playwright + paid OpenAI/Anthropic
key or Ollama; licence conflict (Apache-2.0 metadata vs GPL-3.0 README);
no Android coverage. Not run. **Manu decision: approve spend/Ollama +
staging-only target. Never point at production cotax (quota burn).**

### 9. jrmilburn gist "Vibe Coded App Hack Check" — FAIL (AI abuse) → fixed
15-attack prompt applied in full. VULNERABLE→FIXED: #14 AI-endpoint
hammering (caps above; provider-side hard spend cap still CAN'T TELL from
code — dashboard check for Manu), #5 prompt injection partial (KB context
now delimited as reference-not-instructions; **INITIATION-ONLY chunk text
no longer sent to providers** — title + boundary marker only), #2 session
ID guessing (above). SAFE: #1 stored XSS (escaping verified), #4 no keys
in APK/PWA, #13 no .env in trees, #10 server validation, #12 no uploads.
N/A: #3 admin, #6 self-admin, #7/#8 payments (Premium hidden), #11 login
codes, #15 direct DB. #9 race: daily counter is single-process in-memory
(uvicorn workers=1) — revisit if scaled.

### 10. raroque/vibe-security-skill — FAIL (same core) → fixed
9-category checklist applied manually (MIT; install optional). Same fixes
as 4/9. Android specifics: FLAG_SECURE added on Diary + Account screens
(audit L2 closed), diary JSON export no longer a predictable lingering
plaintext file (stale exports cleared, one-off name), placeholder pinning
domain removed from network config (pin real host when it exists).
Remaining: account/practice plaintext DataStore (backup-excluded; encrypt
for consistency — medium, deferred), no Play Integrity (Premium hidden).

---

## Ranked findings + disposition

### HIGH — fixed in v0.7.3 (backend pending deploy)
- H1 Backend unauthenticated + no global cap + shared-proxy rate limit +
  report disk-fill + unbounded state + guessable sessions. Fixed above.
  Auth itself NOT added: free-cap remains client-side; daily ceiling bounds
  worst-case quota. **Manu decision: shared-secret/app attestation before
  Premium un-hides, or accept bounded abuse (as with Nakshatra 2026-12-19).**
- H2 False claims: web privacy pre-AI (microphone/AI/reports), Settings
  "everything on this phone", consent omitting providers/2h memory. Fixed.
- H3 Web paywall theatre (fake social proof, prices with no checkout,
  notify-email contradiction, free-list vs gate mismatch). Fixed: honest
  free notice, matching Android Premium-hidden.
- H4 INITIATION-ONLY KB text egress to third-party providers. Fixed:
  marker-only context. (Deploy pending — live backend still sends it
  until cotax deploy is approved. This is the most urgent deploy item.)
- H5 Production endpoint is Tailscale Funnel test infra (TODO in
  KriyabaClient), no pinning. NOT fixed — needs Manu's production domain
  behind Caddy (PQC TLS) before Play submission. Recorded, not hidden.
- H6 Voice/artwork licence unverified (Calming Shawl, generator terms).
  NOT fixed — Manu decision (confirm / re-voice / device-TTS). Premium
  hidden removes selling, not shipping exposure.

### MEDIUM — fixed
Web ID-token claim validation (aud/iss/exp/email_verified) + avatar host
allowlist; web CSP/referrer; SW same-origin-OK-only + v14; web contrast +
tap targets + label sizes; Android chips 48dp, FLAG_SECURE, diary-export
hygiene, dead chip enabled, 10sp→11sp, placeholder pin domain removed;
backend headers/body cap/health/Docker non-root/loopback.

### MEDIUM — deferred with reason
- Account/practice plaintext DataStore (backup-excluded; Keystore-encrypt
  next pass). Web diary plaintext browser storage (now honestly disclosed;
  origin isolation needs custom domain — Manu decision). 94 hardcoded
  Android strings (Hindi drift risk; extraction pass). Compose BOM
  2024.10.01 stale + no Gradle lockfile/verification (dependency scan
  evidence still owed; update needs network/CI verification). CI workflow
  artifact names still v0.3.0 (Chrome edit). Identity drift in shipped
  artwork (panel 5.2 ceiling — commission decision already with Manu).

### LOW
11sp labels remain in places; web innerHTML catalogue interpolation relies
on bundled-data trust; report retention ≤12-month promise has no deletion
job yet (rotation bounds size; add cron at deploy); daily-cap counter
resets on restart.

## Passed clean (evidence)
No secrets/keys/tokens in any tree; LLM key env-only; Android zero
Log/println, no WebView, cleartext off, system CAs in release,
allowBackup=false + exclusions, diary AES-256-GCM Keystore, entitlement
Keystore-encrypted fail-closed, ID-token claims validated (Android + now
web), deep links catalogue-validated/clamped, exported surface minimal;
backend safety pre/post filters, generic errors, no message-content
logging; copy buzzword/emoji/TODO scan clean except the recorded
endpoint TODO; medical disclaimer + contraindications present.

## Blockers needing Manu
1. **Deploy backend fixes to cotax** (H1/H4 live until then) — approval.
2. Backend auth model before Premium un-hides (H1) or accept bounded abuse.
3. Production domain behind Caddy for Kriyaba endpoint (H5) + pinning.
4. Voice/artwork licence decision (H6).
5. Tool decisions: oxlint vendoring (3), VerifyWise licence/skip (5),
   Opencomplai install if EU (6), CodeQL enable free on public repo (7),
   VibePenTester spend + staging (8), vibe-check live scanner run (4).
6. Provider-side hard spend cap check on FreeLLMAPI dashboard (gist #14).
7. Custom domain for PWA origin isolation (web storage) — or accept.
8. Manu phone test of v0.7.3 (R-35 click-through).
