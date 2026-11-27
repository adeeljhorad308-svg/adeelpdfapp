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

## Phase 1 (Review Fixes): Design System + Every Screen Polished
- **Status**: Completed & Verified
- **Changed Files**:
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/theme/Dimens.kt` (tokens for 4/8/12/16/24/32 spacing scale, 8/12/16/24/28 corner radii, icon sizes 20/24/28/32/40/48/64/96, button heights 48/56, list heights 64/72)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/theme/Type.kt` (defined ALL 15 Material 3 typography roles using `InterFontFamily` with scaled sizes: titleLarge 22sp, titleMedium 16sp, titleSmall 14sp, bodyLarge 16sp, labelLarge 14sp, etc.)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/component/AdeelTopBar.kt` (fixed status-bar insets via `TopAppBarDefaults.windowInsets` and set title style to `titleLarge` 22sp)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/component/AdeelDialog.kt` (standard popup dialog component with right-aligned `[Cancel] [Confirm]` buttons and `isDestructive` styling)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/component/ConfirmDialog.kt` (refactored to delegate to `AdeelDialog`)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/component/PasswordDialog.kt` (refactored to delegate to `AdeelDialog`)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/component/AdeelBottomSheet.kt` (standardized bottom sheet style with 24dp side padding and drag handle)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/component/PrimaryButton.kt` & `SecondaryButton.kt` (enforced 48dp min height, labelLarge text style, 28dp pill radius)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/component/EmptyState.kt` & `ErrorState.kt` (64dp tinted primary icon in 96dp container, titleLarge, bodyMedium, max width 320dp)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/component/ResultScreen.kt` & `ResultCard.kt` (tool name title, success header with icon, before/after size & % saved support)
  - `app/src/main/java/com/adeelit/pdf/core/designsystem/component/FileCard.kt` (moved status badge from title row to line 2 with small icon so file names get full line width without heavy truncation)
  - `app/src/main/java/com/adeelit/pdf/feature/home/HomeScreen.kt` (fixed Scan hero card text clipping, 112dp hero card heights, removed Home privacy banner, M3 filter chips, 2-column grid tiles 112dp height, quick Account sheet)
  - `app/src/main/java/com/adeelit/pdf/feature/settings/SettingsScreen.kt` (removed POS advert row, removed "CameraX High Precision", added Privacy section text, updated account status text to "Guest, files stay on this phone", handled links safely)
  - `app/src/main/java/com/adeelit/pdf/feature/onboarding/WelcomeScreen.kt` (fixed false copy to "On-Device PDF Toolkit" and "Fast Document Scanner", 56dp hero button height)
  - `app/src/main/java/com/adeelit/pdf/feature/compress/CompressScreen.kt` (replaced 3-line wrapping chips with a vertical list of 3 selectable cards for Recommended/Light/Strong compression)
  - `app/src/main/java/com/adeelit/pdf/feature/scan/ScanViewModel.kt` & `ScanScreen.kt` (replaced fake 85% with real progress reporting and wired cancel button)
  - `app/src/main/java/com/adeelit/pdf/MainActivity.kt` & `MainViewModel.kt` (fixed fresh install flash by keeping splash on screen until prefs load via `onboardingDone: StateFlow<Boolean?>`, added outlined/filled icon pairs for bottom nav bar)
- **Device Verification Evidence**:
  - Unit tests passed: `./gradlew :app:assembleDebug :app:testDebugUnitTest` -> `18 passed, 0 skipped, 0 failed`
  - Installed & verified on physical device `1479770573008702` (Infinix X6885, Android 15)
  - `phase1_home.png` — Verified Home screen layout with 2-column grid, no text clipping on "Scan Document", logo, search field, category chips, and outlined/filled bottom nav icons.
  - `phase1_files.png` — Verified Files screen with 40x52dp thumbnails and full line width for file names.
  - `phase1_settings.png` — Verified Settings screen with Account status "Guest, files stay on this phone", Backup & Data, Privacy & Storage text, Appearance, Storage, About & Support, Legal (no POS advert, no fake sync buttons).
  - `phase1_account_sheet.png` — Verified quick Account bottom sheet with avatar, user status, and action buttons.
  - `phase1_compress.png` — Verified Compress PDF screen with vertical selectable cards (Recommended / Light / Strong).
- **What is NOT done**:
  - Phase 2: Full-screen auth flow, Credential Manager Google Sign-In, university domain enforcement (`ALLOWED_EMAIL_DOMAIN`), email verification screen, user profile management (sign out confirm, delete account).
  - Phase 3: Firestore security rules, rules unit tests, App Check integration, SyncWorker WorkManager background sync.
  - Phase 4: Instant camera freeze on tap (CameraX live preview bitmap freeze), corner detection quad overlay, per-tool SAF file pickers, real PDF fixture unit tests for tools.
  - Phase 5: Release build performance profiling, Baseline Profile, StrictMode audit, FINAL_REPORT.md table.
