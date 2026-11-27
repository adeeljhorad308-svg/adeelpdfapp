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
  - **AGENTS.md**: Updated Section 1 product description regarding file storage and university account sync, and Section 7 type sizes to match `Type.kt`.
- **Device Verification Evidence & Screenshots (`test_evidence/phase1_gemini/`)**:
  - Unit tests passed: `./gradlew :app:assembleDebug :app:testDebugUnitTest` -> `18 passed, 0 skipped, 0 failed`
  - Installed & verified on physical device `1479770573008702` (Infinix X6885, Android 15)
  - `home_light.png` — Verified Home screen top bar directly under status bar, 2-column grid, and tool descriptions.
  - `files_light.png` — Verified Files tab title and list view.
  - `settings_light.png` — Verified Settings screen with tonal sign-in button and hidden backup rows.
- **Git Log**:
  ```
  72c37f5 (HEAD -> main, origin/main) baseline before phase 1 round 2
  ```
- **What is NOT done**:
  - Phase 2: Full-screen auth flow, Credential Manager Google Sign-In, university domain enforcement (`ALLOWED_EMAIL_DOMAIN`), email verification screen, user profile management (sign out confirm, delete account).
  - Phase 3: Firestore security rules, rules unit tests, App Check integration, SyncWorker WorkManager background sync.
  - Phase 4: Instant camera freeze on tap (CameraX live preview bitmap freeze), corner detection quad overlay, per-tool SAF file pickers, real PDF fixture unit tests for tools.
  - Phase 5: Release build performance profiling, Baseline Profile, StrictMode audit, FINAL_REPORT.md table.
