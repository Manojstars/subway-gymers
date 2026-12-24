# Incident response & breach runbook — Kriya Breathing (v0.9.0, 2026-12-24)
D7/E4. Owner: Manoj Ramamurthy (grievance contact in privacy policy).
1. Detect: backend health probe failure, provider alerts, user report, host notice. Preserve logs (no message content logged by design); note time (IST) + scope.
2. Contain: stop kriyaba container / revoke provider key / rotate KRIYABA_SESSION_SECRET; app degrades to labelled offline excerpts, practice unaffected.
3. Assess: what data (question text in ≤2h memory, reports file, on-device diary never uploads), how many users, ongoing or stopped.
4. Notify: GDPR 72h to supervisory authority if personal-data breach risk; India DPDP Board + affected users as required; Play policy notice if store data involved. Plain language: what, when, what we did, what user should do.
5. Recover: restore from snapshot (deploy-to-cotax.sh backup), verify health/CORS/boundary probes, rotate secrets, dated post-mortem in this folder.
Report-retention: reports.jsonl rotation 10MB exists; ≤12-month deletion job still owed (backend cron, parent deploy) — tracked in readiness report D6.
