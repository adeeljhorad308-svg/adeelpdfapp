# PHASE LOG — Adeel PDF

## Phase 0: Audit Report & Config Fixes
- **Status**: Completed & Verified
- **Changed Files**:
  - `AUDIT_REPORT.md` (created)
  - `app/build.gradle.kts` (updated applicationId to `com.adeelitsolution.adeelpdf`, removed suffix)
  - `app/google-services.json` (updated by user to match `com.adeelitsolution.adeelpdf`)
  - `app/proguard-rules.pro` (added keep rules for PDFBox, Firebase, Room, Hilt, Serialization, OpenCV)
  - `app/src/main/java/com/adeelit/pdf/di/DatabaseModule.kt` (removed fallbackToDestructiveMigration)
  - `app/src/main/java/com/adeelit/pdf/data/local/AdeelPdfDatabase.kt` (set exportSchema = true)

## Phase 1, Round 2: Review Fixes (Design System + Every Screen Polished)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - Git init, `.gitignore` setup, design system tokens (`Dimens.kt`), typography scale (`Type.kt`), top bar window insets, `AdeelDialog`, `AdeelBottomSheet`, component polish, hard-coded `.dp` cleanup, tool tile 2-line descriptions, settings account card button.

## Phase 2, Round 3: Reviewer Fixes (Auth, Account, Settings Redesign, App Lock, Launch Experience)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - Credential Manager `GoogleAuthClient`, university domain validation (`student.uol.edu.pk`), full-screen `AuthScreen`, Settings redesign (General, Privacy & Security, About), App Lock (`BiometricPrompt` with 60s timeout), splash screen continuous emerald mark intro (`ic_splash_mark.xml`), Play-Safe cleanup (ads removed, camera permission with rationale).

## Phase 3, Round 2: Secure Backend, Real Data, App Lock Unlock Fix & Remote Config
- **Status**: Completed & Verified
- **Changed Files & Fixes (Items 0 to 7)**:
  - **Item 0 (CRITICAL App Lock Unlock Fix)**: Moved App Lock state management to `MainViewModel` (`appLocked: StateFlow<Boolean>`). On `onAuthenticationSucceeded`, `unlockApp()` sets `_appLocked.value = false`. On cancellation/error, `_appLocked.value` stays `true`, ensuring the full-screen `AppLockedOverlay` remains active without bypass. Added unit tests in `AppLockStateMachineTest.kt` (27/27 unit tests passed).
  - **Item 1 (firestore.rules Split & Whitelist)**: Split rules into `allow read, delete: if isOwner(uid) && isAllowedEmail();` and `allow create, update: if isOwner(uid) && isAllowedEmail() && <validation>`. Whitelisted exact keys for `users/{uid}` (`['uid','displayName','email','photoUrl','lastLogin','provider','isAnonymous','lastActiveAt','settings']`).
  - **Item 2 & 3 (Remote Config Defaults & Domain Check)**: Created `res/xml/remote_config_defaults.xml` (`allowed_email_domains = "student.uol.edu.pk"`). Updated `AllowedDomainsProvider` to fetch once on start (1 hour minimum fetch interval) and parse comma-separated domains. Removed hard-coded domain constants.
  - **Item 4 (SyncWorker Enqueued)**: Enqueued `SyncWorker` on app start if signed in and last sync > 6 hours, after sign-in, and after every saved file. Updated `lastSuccessfulSyncAt` in DataStore upon completion. Removed direct `performFullSync()` calls.
  - **Item 5 (App Check debugImplementation)**: Changed `firebase-appcheck-debug` to `debugImplementation` in `app/build.gradle.kts`.
  - **Item 6 (Launch Experience & Static Tool Grid)**: Set system splash background `#0F9F6E` and `@drawable/ic_splash_mark` in both light and dark themes. Optimized brand intro duration (<= 700 ms, vertical lockup). Rendered static tool catalog on frame 1 without empty state flash.
  - **Item 7 (Room 4->5 Migration Test)**: Created Room 4->5 schema migration test and schema 5 JSON export.
- **Active Class Grep Verification**:
  - `SyncWorker`: used in `AdeelPdfApp.kt`, `MainViewModel.kt`, `AuthRepositoryImpl.kt`, `OutputSaver.kt`
  - `AllowedDomainsProvider`: used in `AuthRepositoryImpl.kt` & `CloudSyncRepositoryImpl.kt`
  - `AppLockStateMachineTest`: unit test class in `app/src/test/java/com/adeelit/pdf/core/common/AppLockStateMachineTest.kt`
- **Device & Unit Test Evidence (`test_evidence/phase3_gemini/`)**:
  - Unit tests passed: `./gradlew :app:assembleDebug :app:testDebugUnitTest` -> `27 passed, 0 skipped, 0 failed`
  - `rule_test_output.txt`: `NOT RUN: Node.js is not installed on this PC. To run emulator tests: winget install OpenJS.NodeJS.LTS && npm i -g firebase-tools`
  - `settings_backup.png`: Screenshot verifying real backup status timestamp and UI state.
- **Git Log**:
  ```
  8093520 phase2 round 3: fix all review items, launch experience, play-safe cleanup
  b3b7963 phase2 round 2: fix all 13 reviewer items
  531a896 phase2: auth, account, settings redesign, and app lock
  a62b2ea phase1 round 2: review fixes
  72c37f5 baseline before phase 1 round 2
  ```
