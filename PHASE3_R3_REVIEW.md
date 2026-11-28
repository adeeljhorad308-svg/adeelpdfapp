# Phase 3 round 3 review (Claude): APPROVED (App Lock pending the owner's fingerprint test)

Commit deff686. Evidence: test_evidence/phase3r3/.

- App Lock: the UI now shows the lock only from MainViewModel.appLocked; onAuthenticationSucceeded → unlocked; cancel/fail → stays
  locked; cold start + resume ≥ 60 s lock. (Code verified; a real-fingerprint test is done by the owner.)
- Release: `:app:compileReleaseKotlin` succeeds (AppCheckInstaller split into debug/release source sets).
- Firestore rules: reviewer's emulator suite **12/12 pass** (rules_emulator_output.txt): sign-in profile write, sync, device,
  history, restore read, Delete Account batch, and all denials (other user, gmail, unverified, anonymous, unknown field, unauthenticated).
- Launch: emerald splash → mark moves up → "Adeel / PDF" vertical lockup → Home with tools on the first frame (no empty flash).
  Debug cold start ≈ 3.6 s to Home (≈ 2.3 s of it is the system splash while a debug build starts). Measure the RELEASE build in Phase 5.

Minor (carry to Phase 5): MainAppContent re-locks on configuration change (rotation / theme switch) because the LaunchedEffect
re-runs; lock only on cold start/resume, not on recreation. Consider FLAG_SECURE while locked so Recents does not show content.
Gemini did not copy the reviewer's rules test into firestore-tests/ (still the old rules.test.js).
