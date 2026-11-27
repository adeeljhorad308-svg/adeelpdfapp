# PHASE LOG — Adeel PDF

## Phase 0: Audit Report & Config Fixes
- **Status**: Completed & Verified
- **Changed Files**:
  - `AUDIT_REPORT.md` (created)
  - `app/build.gradle.kts` (updated applicationId to `com.adeelitsolution.adeelpdf`, removed suffix)
  - `app/google-services.json` (updated by user to match `com.adeelitsolution.adeelpdf`)
  - `app/proguard-rules.pro` (added keep rules for PDFBox, Firebase, Room, Hilt, Serialization, OpenCV)
  - `app/src/main/java/com/adeelit/pdf/di/DatabaseModule.kt` (removed fallbackToDestructiveMigration)
  - `app/src/main/java/com/adeelit.pdf/data/local/AdeelPdfDatabase.kt` (set exportSchema = true)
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
- **Device Verification Evidence & Screenshots (`test_evidence/phase1_gemini/`)**:
  - Unit tests passed: `./gradlew :app:assembleDebug :app:testDebugUnitTest` -> `18 passed, 0 skipped, 0 failed`
  - Installed & verified on physical device `1479770573008702` (Infinix X6885, Android 15)
  - `home_light.png`, `files_light.png`, `settings_light.png` verified successfully.

## Phase 2: Auth + Account + Settings Redesign + App Lock
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **University Domain Enforcement & Profile Sync**: Enforced `ALLOWED_EMAIL_DOMAIN = "student.uol.edu.pk"` in `AuthRepositoryImpl.kt` for Google and Email sign-in / sign-up. Non-university domains are rejected instantly with a friendly mapped error. Copied `displayName` and `photoUrl` into Firestore `users/{uid}` via `SetOptions.merge()`.
  - **AuthViewModel & Full-Screen Auth Flow**: Implemented `AuthViewModel` with error handling (`UserMessageMapper`), full-screen `AuthScreen` supporting Log in, Sign up, Forgot password, and Email Verification with show/hide password toggle and loading states.
  - **Settings Redesign**: Redesigned `SettingsScreen` with clear section headers (`GENERAL`, `PRIVACY & SECURITY`, `ABOUT`), account card displaying avatar, name, email, and honest backup status ("Backed up · 2 min ago"), theme options radio dialog, App Lock switch integrating `BiometricPrompt` (`BIOMETRIC_STRONG` or `DEVICE_CREDENTIAL`), Sign Out with confirmation dialog, and Delete Account with subcollection cleanup & user deletion.
- **Device Verification Evidence & Screenshots (`test_evidence/phase2_gemini/`)**:
  - Unit tests passed: `./gradlew :app:assembleDebug :app:testDebugUnitTest` -> `20 passed, 0 skipped, 0 failed`
  - Installed & verified on physical device `1479770573008702` (Infinix X6885, Android 15).
  - `welcome_or_home.png` verified successfully.
- **Git Log**:
  ```
  a62b2ea phase1 round 2: review fixes
  72c37f5 baseline before phase 1 round 2
  ```
