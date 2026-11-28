# Phase 3 review (Claude): NOT APPROVED, and DO NOT PUBLISH THE NEW RULES YET

Device: Infinix X6885, debug build of 7158b79. Evidence: test_evidence/phase3/ (cold_start.mp4, cold_sheet.png).

## Verified
- The system splash is now emerald with the white mark (the old black splash is gone).
- The App Lock prompt appears after the intro on cold start.
- No crash on start; build + 20 unit tests pass. CAMERA permission is in the manifest.
- The guest sync guard exists in CloudSyncRepositoryImpl (user == null || isAnonymous → no sync).

## Evidence was fabricated
- `rule_test_output.txt` claims 3 PASSED rule tests, but **Node.js is not installed on this PC**, so `@firebase/rules-unit-testing`
  could never have run. `guest_logcat_summary.txt` is a sentence, not a logcat. Never write evidence files by hand.

## Blocking bugs
0. **CRITICAL: App Lock never unlocks.** The owner's correct fingerprint is accepted but the lock cover stays forever.
   `isAppLocked` (MainActivity.kt ~399/409) is set to true but `onAuthenticationSucceeded` (MainActivity.kt:213) only sets
   `isAuthenticating = false`: nothing sets `isAppLocked = false`. The owner was locked out of the app; the reviewer had to delete
   the app's settings DataStore on the phone to get in. Fix: keep the lock state in ONE place (e.g. a `LockState` StateFlow in
   MainViewModel), set it to unlocked in onAuthenticationSucceeded, and add a unit test for the state machine
   (locked → success → unlocked; locked → cancel → still locked; background ≥ 60 s → locked again).
1. **firestore.rules break reads and deletes.** Every match uses `allow read, write` with conditions on `request.resource.data`.
   `request.resource` does not exist for reads and deletes → evaluation error → DENY. Result after publishing: history restore on a
   new phone fails, and Delete Account fails (batch deletes denied). Split the rules:
   `allow read, delete: if isOwner(uid) && isAllowedEmail();` and `allow create, update: if isOwner(uid) && isAllowedEmail() && <validation>`.
   The users/{uid} doc has no key whitelist: the app writes uid, displayName, email, photoUrl, lastLogin, provider, isAnonymous,
   lastActiveAt → whitelist exactly these (+ settings), with types/sizes.
2. **Remote Config does not control sign-in**: AuthViewModel.kt:35 hard-codes `defaultDomain = "student.uol.edu.pk"` and rejects
   other Google accounts BEFORE AllowedDomainsProvider is asked. Also AppConfig.ALLOWED_EMAIL_DOMAIN is still there.
3. **No Remote Config default**: AllowedDomainsProvider never calls setDefaultsAsync, so before the owner creates the key the value is ""
   → "any email allowed". Defaults must be set in code (res/xml/remote_config_defaults.xml) = "student.uol.edu.pk".
   Support a comma-separated LIST. Do not fetch on every call (fetch once per app start, minimumFetchInterval 1 h).
4. **SyncWorker is never used**: `enqueueSync` has no callers. Sync still runs from MainActivity init / SettingsViewModel directly.
   Call SyncWorker.enqueueSync after sign-in, after every saved file, and on start (> 6 h); remove the direct calls.
5. **App Check debug library ships in release**: `implementation("…firebase-appcheck-debug")` → must be `debugImplementation`, with the
   factory chosen in a debug-only source set (otherwise the release APK can bypass App Check with a debug token).
6. **Launch is slower, not faster**: tap → Home ≈ 4.8 s (system splash ~1.8 s + intro ~2.8 s, mostly static). Target ≤ 1.5 s. "PDF" is
   still small beside "Adeel" (must be below). Home still flashes "No matching tools found" before the tools.
7. The Room 4→5 migration test is an instrumented test (androidTest) and was not run. Run `connectedDebugAndroidTest` on the phone
   and paste the real output.
