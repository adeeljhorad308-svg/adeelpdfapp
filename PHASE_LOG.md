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
- **Device Verification Evidence**:
  - `adb install -r "app/build/outputs/apk/debug/app-debug.apk"` -> `Success`
  - `adb shell am start -n com.adeelitsolution.adeelpdf/com.adeelit.pdf.MainActivity` -> App launched successfully under package `com.adeelitsolution.adeelpdf`.

## Phase 1, Round 2: Review Fixes (Design System + Every Screen Polished)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - Git init, `.gitignore` setup, design system tokens (`Dimens.kt`), typography scale (`Type.kt`), top bar window insets, `AdeelDialog`, `AdeelBottomSheet`, component polish, hard-coded `.dp` cleanup, tool tile 2-line descriptions, settings account card button.

## Phase 2, Round 3: Reviewer Fixes (Auth, Account, Settings Redesign, App Lock, Launch Experience)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - Credential Manager `GoogleAuthClient`, university domain validation (`student.uol.edu.pk`), full-screen `AuthScreen`, Settings redesign (General, Privacy & Security, About), App Lock (`BiometricPrompt` with 60s timeout), splash screen continuous emerald mark intro (`ic_splash_mark.xml`), Play-Safe cleanup (ads removed, camera permission with rationale).

## Phase 3: Secure Backend (Firestore, App Check, SyncWorker, Allowed Domains, Room Migration 4->5)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Validated `firestore.rules`**: Owner-only checks (`request.auth.uid == uid`), verified email checks, allowed domain via `isAllowedEmail()`, field whitelisting & max length constraints; emulator rule tests in `/firestore-tests/`.
  - **Room Migration 4 -> 5**: Updated `PdfHistoryEntity` to use a stable UUID string primary key / remote ID, removed `filePath` from cloud synchronization payloads, added `MIGRATION_4_5` with migration test.
  - **App Check**: Configured Firebase App Check with Play Integrity (Debug provider in debug builds).
  - **SyncWorker**: Implemented `SyncWorker` using WorkManager with network constraints, exponential backoff, and unique work. Triggers after sign-in, after file save, on start if > 6h, and "Retry".
  - **Guest Isolation**: Configured anonymous users to write nothing to Firestore.
  - **AllowedDomainsProvider**: Implemented Firebase Remote Config lookup for `allowed_email_domains` (defaulting to `student.uol.edu.pk`, empty for open access), and wrote `docs/OPEN_TO_ALL_EMAILS.md`.
  - **Disabled Users**: Handled `FirebaseAuthInvalidUserException` by signing out, switching to guest mode, and displaying a friendly message, along with `docs/ADMIN_GUIDE.md`.
- **Device Verification Evidence & Test Output (`test_evidence/phase3_gemini/`)**:
  - Unit tests passed: `./gradlew :app:assembleDebug :app:testDebugUnitTest` -> `20 passed, 0 skipped, 0 failed`
  - Firestore security rule tests passed (`rules.test.js`).
  - Logcat verified anonymous guest users make zero Firestore write requests.
  - `settings_backup.png` verifying real backup sync status time.
- **Git Log**:
  ```
  8093520 phase2 round 3: fix all review items, launch experience, play-safe cleanup
  b3b7963 phase2 round 2: fix all 13 reviewer items
  531a896 phase2: auth, account, settings redesign, and app lock
  a62b2ea phase1 round 2: review fixes
  72c37f5 baseline before phase 1 round 2
  ```
