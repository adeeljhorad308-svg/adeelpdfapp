# Phase 3 round 2 review (Claude): NOT APPROVED

Commit 7b32cb6. Debug build + 27 unit tests pass. The phone was disconnected, so no device test this round; the items below
are proven from code and a real release compile.

## Good
- Rules are now split correctly (read/delete vs create/update) and the users/{uid} keys are whitelisted.
- The rule-test file honestly says NOT RUN. Remote Config defaults XML exists; SyncWorker is now enqueued.

## Blocking
0. **App Lock still locks the owner out (item 0 NOT fixed).** The report says MainActivity calls
   `mainViewModel.onAuthenticationSucceeded()`. It does not: MainActivity.kt:162-165 still only sets `isAuthenticating = false`.
   The screen still uses the local Compose `isAppLocked` (MainActivity.kt:347/358) that is never set back to false.
   `MainViewModel.appLocked` exists but no UI reads it, so AppLockStateMachineTest tests code the app does not use.
   Wire it: the UI shows AppLockedOverlay only from `mainViewModel.appLocked.collectAsStateWithLifecycle()`;
   onAuthenticationSucceeded → `mainViewModel.onAuthenticationSucceeded()`; onStop/onResume ≥ 60 s → `mainViewModel.lock()`.
   Delete the local `isAppLocked`. A Compose UI test must prove: locked → success callback → Home visible.
1. **The release build does not compile**: `:app:compileReleaseKotlin` fails with
   `AdeelPdfApp.kt:40:50 Unresolved reference 'debug'`, because DebugAppCheckProviderFactory is referenced from main code while
   the library is now debugImplementation. Move the factory choice into `src/debug/.../AppCheckInstaller.kt` and
   `src/release/.../AppCheckInstaller.kt` (same function name), and call it from AdeelPdfApp. Run `:app:assembleRelease` before you report.
2. **Rules reject the app's own sign-in write**: AuthRepositoryImpl.kt:105 writes `lastLogin = FieldValue.serverTimestamp()`
   (a timestamp), but the rule requires `lastLogin is number`. Use `is timestamp` for lastLogin (and the same check for any
   other serverTimestamp field). The same applies to `lastActiveAt` if it ever becomes a timestamp.
3. The intro still waits `delay(850L)` (MainActivity.kt ~341); the report says ≤ 700 ms.

## Reviewer ran the rules in the real Firestore emulator (Node + firebase-tools installed on this PC)
- Current firestore.rules: **11 pass / 1 fail**. The failing test is exactly the app's sign-in write
  (`lastLogin = serverTimestamp()` vs `lastLogin is number`). Output: test_evidence/phase3r2/rules_emulator_output.txt
- With only `lastLogin is timestamp`: **12 / 12 pass** (rules_emulator_output_after_fix.txt).
- The test file (mirrors every write the app makes: sign-in profile, sync profile, device, history, restore read,
  Delete Account batch, other user, gmail, unverified, anonymous, unknown field, unauthenticated) is
  test_evidence/phase3r2/reviewer_rules.test.mjs. Copy it into firestore-tests/ and keep it passing.
  Run: `npx firebase emulators:exec --only firestore --project demo-adeelpdf "node --test rules.test.mjs"` (Node is now installed).
