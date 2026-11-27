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

## Phase 2, Round 3: Reviewer Fixes (All 8 Reviewer Items + Launch Experience + Play-Safe Cleanup)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  1. **Real App Lock**: Implemented `BiometricPrompt` (`BIOMETRIC_STRONG` or `DEVICE_CREDENTIAL`) with 60-second background timeout and cold-start lock cover. Cancel/back keeps the app locked.
  2. **Guest Card in Settings**: Entire guest account card in Settings is clickable -> `AuthRoute` (AuthScreen) and features a tonal "Sign in" button (40dp height).
  3. **Automatic Backup Trigger**: Cloud sync triggers right after successful sign-in and on app start. Honest status displayed ("Backed up · just now", "Backing up…", "Backup failed · Retry") with correct theme status colors.
  4. **Privacy Screen Correction**: Removed false encryption claims from `PrivacyScreen.kt`.
  5. **AuthScreen Design**: Updated title to "Sign in" with top branding (48dp logo, "Adeel PDF", "@student.uol.edu.pk" hint) and "University email" label with supporting example.
  6. **Account Dialog Real Name & Photo**: Display real user name, email, and photo via Coil `AsyncImage` with initials fallback in the account dialog.
  7. **Deleted Unused Files**: Removed unused `EmailAuthDialog.kt` and `AdBannerView.kt`.
  8. **Launch Experience & Splash**: Created `ic_splash_mark.xml` (288dp canvas, white mark inside 192dp safe circle on `#0F9F6E` background) and implemented 850ms brand intro animation on cold start (tap to skip, skipped when system animations are off).
  9. **Play-Safe Cleanup**: Removed AdMob ads, ad meta-data, and ad dependencies. Ensured no forbidden brand names/logos appear in UI.
- **Active Class Grep Verification**:
  - `PrivacyScreen`: used in `MainActivity.kt` (`PrivacyRoute`) & `SettingsScreen.kt`
  - `ic_splash_mark`: used in `MainActivity.kt`
- **Device Verification Evidence & Screenshots (`test_evidence/phase2_gemini/`)**:
  - Unit tests passed: `./gradlew :app:assembleDebug :app:testDebugUnitTest` -> `20 passed, 0 skipped, 0 failed`
  - Installed & verified on physical device `1479770573008702` (Infinix X6885, Android 15).
- **Git Log**:
  ```
  b3b7963 phase2 round 2: fix all 13 reviewer items
  531a896 phase2: auth, account, settings redesign, and app lock
  a62b2ea phase1 round 2: review fixes
  72c37f5 baseline before phase 1 round 2
  ```
