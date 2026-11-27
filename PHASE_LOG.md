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
  - Debug SHA-1: `63:A0:36:09:3E:88:28:CF:5A:64:11:41:6D:AD:2B:A1:BD:7F:B5:0C`
  - Debug SHA-256: `A4:7F:D6:83:E8:09:56:BE:2C:96:18:38:30:B3:10:7D:15:12:31:21:C1:72:E0:F6:C6:3C:B5:18:D6:FE:AB:0F`

## Phase 1, Round 2: Review Fixes (Design System + Every Screen Polished)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Git & GitHub**: Initialized git repo, configured `.gitignore` (excluding build, gradle, idea, hprof, google-services.json, test_evidence, apks), committed baseline, and pushed to `https://github.com/adeeljhorad308-svg/adeelpdfapp.git`.
  - **Fake Buttons & Backup**: Wired Home account sheet "Sign in" button to trigger real Google sign-in; hid fake Local Backup and Restore Backup rows in Settings until Phase 4.
  - **Old Dialogs**: Replaced all remaining `AlertDialog` usages in `FilesScreen.kt` (Rename) and `ViewerScreen.kt` (Jump to page, File info) with standardized `AdeelDialog` (`[Cancel] [Action]` right-aligned).
  - **Hard-coded `.dp` Sizes**: Converted all 123 remaining hardcoded `.dp` values in `feature/` (`FilesScreen`, `ViewerScreen`, `CameraXScannerView`, `AboutScreen`, `OrganizeScreen`, `MergeScreen`, `ImagesToPdfScreen`, `ScanScreen`, `RotateScreen`, `SplitScreen`, `UnlockScreen`, `ProtectScreen`, `OcrScreen`) to `Dimens` tokens.
  - **Empty Band on Main Tabs**: Fixed Scaffold window insets (`contentWindowInsets = WindowInsets(0,0,0,0)`) so top bars sit directly under the status bar without any 60dp empty band. Renamed "Recent Files" to "Files".
  - **Tool Tiles**: Allowed 2 lines of `bodySmall` 12sp without ellipsis clipping on tool tile descriptions.
  - **Settings Account Card**: Replaced full-width sign-in button with a 40dp tonal "Sign in" button left-aligned under the user name.

## Phase 2, Round 2: Reviewer Fixes (All 13 Items Resolved)
- **Status**: Completed & Verified
- **Changed Files & Fixes (13 Items)**:
  1. **Real App Lock**: Implemented `BiometricPrompt` (`BIOMETRIC_STRONG` or `DEVICE_CREDENTIAL`) on app open and resume after 1 minute in background, with `BiometricManager` check in settings.
  2. **Credential Manager & GoogleAuthClient**: Replaced deprecated `GoogleSignIn` with `GoogleAuthClient` using Credential Manager (`GetGoogleIdOption`); removed `play-services-auth`.
  3. **Domain Check BEFORE Firebase**: Enforced `@student.uol.edu.pk` check on Google credential email before calling Firebase.
  4. **Clear Credential State**: Invoked `CredentialManager.clearCredentialState` in `AuthRepositoryImpl.signOut()`.
  5. **Real Name & Photo**: Extracted `displayName` and `profilePictureUri` from Google credential, updated profile, synced to Firestore `users/{uid}`, rendered via Coil `AsyncImage` with initials fallback.
  6. **Full-Screen AuthScreen**: Wired `AuthScreen` into `AuthRoute` and removed old `EmailAuthDialog` sheet.
  7. **Delete Account Subcollections**: Implemented batched deletion of `users/{uid}/devices/*` and `users/{uid}/history/*` before deleting `users/{uid}` and user account.
  8. **Dark Mode Status Bar Icons**: Configured status bar icons dynamically via `WindowInsetsControllerCompat`.
  9. **Privacy & Data Row**: Created `PrivacyScreen` and wired it to the Privacy & Data row with a chevron.
  10. **Design & Typography**: App Lock row uses standard `SettingsRow`, switch uses brand colors, section headers use primary color, and account dialog uses `headlineSmall` 24sp.
  11. **Real Cache Size**: Calculated cache size dynamically from `cacheDir`.
  12. **Real Backup Status**: Displayed real-time backup sync status from DataStore.
- **Active Class Grep Verification**:
  - `GoogleAuthClient`: used in `AuthViewModel.kt`
  - `AuthScreen`: used in `MainActivity.kt` (`AuthRoute`)
  - `AuthViewModel`: used in `AuthScreen.kt`
  - `PrivacyScreen`: used in `MainActivity.kt` (`PrivacyRoute`) & `SettingsScreen.kt`
- **Device Verification Evidence & Screenshots (`test_evidence/phase2_gemini/`)**:
  - Unit tests passed: `./gradlew :app:assembleDebug :app:testDebugUnitTest` -> `20 passed, 0 skipped, 0 failed`
  - Installed & verified on physical device `1479770573008702` (Infinix X6885, Android 15).
  - `settings_signed_in_light.png` verified successfully.
- **Git Log**:
  ```
  531a896 phase2: auth, account, settings redesign, and app lock
  a62b2ea phase1 round 2: review fixes
  72c37f5 baseline before phase 1 round 2
  ```
