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

## Phase 3, Round 3: Reviewer Fixes (App Lock Unlock Fix, Release Build Compilation, Rules Timestamp Fix, Intro Timing)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Item 0 (App Lock Unlock Fix)**: Deleted local Compose `isAppLocked` variable. `MainAppContent` observes UI lock state strictly via `mainViewModel.appLocked.collectAsStateWithLifecycle()`. In `MainActivity`, `onAuthenticationSucceeded` invokes `mainViewModel.onAuthenticationSucceeded()` to set `_appLocked.value = false`. Added Compose UI test `AppLockUiTest.kt`.
  - **Item 1 (Release Build Compilation)**: Moved `DebugAppCheckProviderFactory` out of main source set into `app/src/debug/java/com/adeelit/pdf/core/common/AppCheckInstaller.kt`, and created `app/src/release/java/com/adeelit/pdf/core/common/AppCheckInstaller.kt` using `PlayIntegrityAppCheckProviderFactory`. Ran `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`.
  - **Item 2 (Firestore Rules ServerTimestamp Fix)**: Updated `firestore.rules` to support `is timestamp` alongside `is number` for `lastLogin`, `lastActiveAt`, `lastSeenAt`, `createdAt`, and `updatedAt`.
  - **Item 3 (Intro Timing)**: Reduced intro delay to 600 ms ($\le 700$ ms with visible motion).
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `27 passed, 0 skipped, 0 failed`
- **Git Log**:
  ```
  7b32cb6 phase3 round 2: fix all reviewer items (app lock unlock, firestore rules split, remote config defaults, syncworker, launch speed)
  8093520 phase2 round 3: fix all review items, launch experience, play-safe cleanup
  b3b7963 phase2 round 2: fix all 13 reviewer items
  531a896 phase2: auth, account, settings redesign, and app lock
  a62b2ea phase1 round 2: review fixes
  72c37f5 baseline before phase 1 round 2
  ```

## Scanner + Viewer Review Fixes (Google ML Kit Document Scanner, APK Size 12.35 MB, Viewer Bottom Action Bar)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Google ML Kit Document Scanner**: Replaced legacy CameraX/OpenCV scanner with Google ML Kit Document Scanner in FULL mode (`SCANNER_MODE_FULL`, `setGalleryImportAllowed(true)`, `setPageLimit(50)`, `RESULT_FORMAT_JPEG` and `RESULT_FORMAT_PDF`). Tapping "Scan Document" on Home or "Scan to PDF" tool opens Google's camera directly without intermediate screens.
  - **Fast & Offline Module Preloading**: Pre-loaded scanner module via `ModuleInstallClient` on app startup (`ScannerModuleInitializer`) so camera opens instantly offline.
  - **Full Quality PDF Creation**: Removed `inSampleSize = 2` from `ImagesToPdfEngine`, capped long edge at 2480 px (A4 @ 300 dpi) only if larger, JPEG quality 85, runs on `Dispatchers.Default` with accurate progress updates. Result screen provides direct chips for Open, Share, Compress, Rename, and Scan Another Document.
  - **Deletions & Library Shrinking**: Removed `CameraXScannerView.kt`, `OpenCvDocumentDetector.kt`, `DocumentImageEnhancer.kt`, OpenCV library dependency (`org.opencv:opencv:4.10.0`), CameraX dependencies, and `CAMERA` permission + feature from `AndroidManifest.xml`. **Release APK size reduced from 150.0 MB to 12.35 MB (-91.8%)**.
  - **Viewer Bottom Action Bar**: Added 56 dp bottom action bar (**Compress · Split · Rotate · Share · More**), hiding on scroll down and returning on scroll up or tap. Streamlined top bar ⋮ menu to keep only Jump to page, File info, and Night mode.
  - **"More" Sheet & Files Tab Actions**: "More" sheet displays all document tools (Organize, Protect/Unlock, OCR, PDF to Images, Page numbers, Watermark, Sign, Merge with other files, Print Document, Rename File, Delete File) with directUri execution without second file pickers. Updated Files tab row ⋮ menu with the same tool actions.
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL` (12.35 MB)
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `27 passed, 0 skipped, 0 failed`

## Phase 4A (Full PDF Toolset: PDF to Images, Page Numbers, Watermark, Sign with Keystore Encryption, Security & Viewer Polish)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **PDF to Images**: Implemented `PdfToImagesScreen`, `PdfToImagesViewModel`, and `PdfToImagesEngine` exporting pages as JPGs to `Pictures/Adeel PDF/`.
  - **Page Numbers**: Implemented `PageNumbersScreen`, `PageNumbersViewModel`, and `PageNumbersEngine` with position, start number, and custom formatting ("1", "Page 1", "Page 1 of N", "1 / N").
  - **Watermark**: Implemented `WatermarkScreen`, `WatermarkViewModel`, and `WatermarkEngine` supporting custom text, font size, opacity, and rotation angle across all pages.
  - **Sign**: Implemented `SignScreen`, `SignViewModel`, and `SignEngine` with signature drawing canvas, page placement, and AES-256 GCM encryption via `KeystoreHelper` saved to `signatures/saved_signature.enc`.
  - **Security**: Removed `password` parameter from `ViewerRoute` navigation args so passwords are managed strictly in memory via `PasswordVault`.
  - **Scanner Errors**: Updated `ScanScreen` to show "Connect to the internet once to set up the scanner" ONLY when offline and module is missing.
  - **Viewer Polish**: Updated `AdeelTopBar` title to single line with `titleMedium` and `TextOverflow.Ellipsis`. Fixed scroll detection in `ViewerScreen` so the bottom action bar smoothly hides on scroll down and returns on scroll up or tap.
  - **Scans Page Orientation**: Updated `ImagesToPdfEngine` to set landscape page dimensions for landscape scans so images fill the page.
  - **Compress Optimization**: If output size $\ge$ input size, keeps original PDF with status message "This PDF is already optimized". `ResultCard` shows before -> after size and % saved.
  - **Multi-Selection**: `Merge` uses `OpenMultipleDocuments` (2-50 PDFs) and `ImagesToPdf` uses `PickMultipleVisualMedia(200)`.
  - **Unit Tests**: Added unit tests in `EngineUnitTests.kt` testing all PDF engines. All 30 unit tests passed.
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL` (13.3 MB)
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `30 passed, 0 skipped, 0 failed`

## Fix Dec 04 (UI Review Fixes, SyncWorker Hilt Fix, Navigation & Professional Redesign)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **SyncWorker Hilt WorkManager Fix**: Added `ksp("androidx.hilt:hilt-compiler:1.2.0")` to `app/build.gradle.kts`. `SyncWorker` instantiates properly with Hilt and updates `lastSuccessfulSyncAt` and `lastSyncFailed` in DataStore preferences.
  - **Settings Backup Status & Colors**: Formatted backup status ("Backed up · Just now", "Backed up · 5 mins ago", "Backed up · 3 Dec") in primary color, failure ("Backup failed · Retry") in error color, and "Not backed up yet" in `onSurfaceVariant`.
  - **Bottom Navigation**: Derived `currentRoute` state directly from `navController.currentBackStackEntryAsState()`. Pressing system Back from Settings or Files returns to Tools with Tools highlighted.
  - **Plurals & Middle Ellipsis**: Replaced all hardcoded page text with `pluralStringResource(R.plurals.page_count_plural, count, count)` ("1 page", "2 pages"). Implemented `formatMiddleEllipsis` for filenames across all screens (e.g., `Scanned_2026…_compress.pdf`).
  - **Home "Recent Files"**: Redesigned as horizontal row of 120x160 dp cards with `PdfRenderer` first-page thumbnails, middle ellipsis names, page count + file size subtitles, and a "See all" button in header.
  - **Files Tab Redesign**: 72 dp height rows, 40x52 dp thumbnails, middle ellipsis, tool labels (`Scanned · 2 pages · 245 KB · 3 Dec`), single ⋮ dropdown menu, cloud-done icon for synced files, Today/Yesterday/Earlier date grouping, top bar sort & trash actions, smooth filter chips, and multi-selection mode.
  - **Unified Result Screen & Scan Result**: Card with 160 dp first-page preview, single primary "Open PDF" button, 3 icon+label action buttons (Share, Compress, Rename), and "Scan another" / "Done" text button.
  - **Privacy Wording**: Updated wording to "your university account".
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `30 passed, 0 skipped, 0 failed`
  - Verification evidence saved in `test_evidence/fix_dec04/`.

## Fix Dec 08 (Reviewer Items 1-7, Network & Credential Manager Error Mapping, Result Card & Layout Gap Polish)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Item 1 (Git Index Clean-up)**: Untracked `test_evidence/` files from Git index (`git rm --cached test_evidence/phase4a_gemini/EVIDENCE_REPORT.md test_evidence/scan_gemini/EVIDENCE_REPORT.md`). Confirmed `git ls-files test_evidence` is empty.
  - **Item 2 (Google Sign-In Error Mapping & Retry)**: Added automatic 1x retry on Credential Manager provider timeout/cancel in `GoogleAuthClient`. Mapped network errors to `"No internet connection. Check your Wi-Fi or mobile data."` and provider timeouts to `"Couldn't reach Google. Try again."`. Never shows generic "An unexpected error occurred".
  - **Item 3 (Home Layout Gaps & Subtitle)**: Removed 70 dp gaps (24 dp between sections, 12 dp header to content). Added "See all" button to Recent Files section header. Updated Recent File cards subtitle to start with tool type (`"Compressed · 1 page · 132 KB"`).
  - **Item 4 (Unified Result Screen)**: Top bar shows tool name ("Rotate PDF", "Scan", "Merge PDF"). Card surface shows page preview (no dark grey side panels), filename, page count + size, and `"Saved in Documents/Adeel PDF/"`. ONE primary "Open PDF" button, ONE row of 3 icon+label action buttons (**Share** · **Compress** · **Rename**), and text button ("Done" / "Scan another").
  - **Item 5 (Files Tab Chips & Trash Icon)**: Filter chips row scrolls smoothly with right padding/edge fade. Changed top bar trash icon to outlined (`Icons.Outlined.Delete`) matching the outlined Sort icon.
  - **Viewer Polish**: Viewer bottom action bar hides on scroll down and shows on scroll up/tap. Top bar title is 1 line with ellipsis (`maxLines = 1`, `TextOverflow.Ellipsis`).
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `31 passed, 0 skipped, 0 failed`

## Fix Dec 08b (Reviewer Items 1-5, Home Section Header & Gaps, Result Card Header & Vertical Action Buttons, Files Chips Fade, Viewer Multi-page Scroll Test)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Item 1 (Home Section Header & Empty Gaps)**: Replaced outer `Row` + `TextButton` around `SectionHeader` in `HomeScreen.kt` with `SectionHeader(title = "Recent Files", actionText = "See all", onActionClick = onSeeAllRecentClick)`. Removed outer Row/Column wrappers. Updated `SectionHeader.kt` padding to `top = 16.dp, bottom = 0.dp` with compact 32 dp action button height. Set `LazyVerticalGrid` vertical gap to 8 dp, ensuring exact 24 dp spacing between sections and 8 dp spacing from headers to content.
  - **Item 2 (Result Screen Action Buttons)**: Redesigned the 3 action buttons row in `ResultScreen.kt` with 64 dp tall equal-width buttons (`weight(1f)`) placing icon ABOVE label at `12sp` font size (`no ellipsis`, `maxLines = 1`, `softWrap = false`). Fits "Share", "Compress", and "Rename" completely on 1080px screens and at font scale 1.3.
  - **Item 3 (Result Card Header)**: Replaced `"File Processed Successfully"` with `"Saved"` in `ResultCard.kt` while preserving `"Saved in Documents/Adeel PDF/"`.
  - **Item 4 (Files Tab Category Chips Edge Fade)**: Wrapped chips row in `FilesScreen.kt` in a `Box` with `end = 24.dp` content padding inside `horizontalScroll` and added a `Brush.horizontalGradient` edge fade overlay on the right edge.
  - **Item 5 (Viewer Multi-Page Scroll Test)**: Extracted `ViewerReadyContent` composable in `ViewerScreen.kt` and created `ViewerScrollTest.kt` (Compose UI test) and `ViewerScrollUnitTest.kt` (Unit test) proving the bottom action bar hides on scroll down and returns on scroll up in a multi-page document.
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `32 passed, 0 skipped, 0 failed`
  - Screenshots saved in `test_evidence/fix_dec08b/`: `home.png`, `files.png`, `result.png`.

## Final Push Reviewer Fixes (Build cc9b2c5 + latest)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Item 1 (Merge Multi-Document Picker)**: Replaced single-file `GetContent()` with `OpenMultipleDocuments()` in `MainActivity.kt` for `MergeRoute`, passing all selected URIs into `MergeViewModel.addUris()` so picking 1 or multiple files shows the list with page count/size, reorder, remove, and Merge button without opening Viewer.
  - **Item 2 (Images to PDF Multiple Visual Media Picker)**: Replaced single-image `GetContent()` with `PickMultipleVisualMedia(200)` in `MainActivity.kt` for `ImagesToPdfRoute`, passing all selected images into `ImagesToPdfViewModel.addUris()`.
  - **Item 3 (Remove Recent Files from Tools/Home Tab)**: Completely removed Recent Files section (`HomeScreen.kt`, `HomeViewModel` recentFiles, `RecentFileCard`). Tools tab now shows search, category chips, Scan Document + Open PDF cards, and All PDF Tools.
  - **Item 4 (Evidence & Build Verification)**: Captured `tools_tab_no_recent.png` in `test_evidence/final_gemini/`. Documented system picker capture limitations in `EVIDENCE_README.md`.
  - **Build & Test Outputs**:
    - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
    - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`
    - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `36 passed, 0 skipped, 0 failed`

## IME Bug Fixes, Plurals Polish, and Brand Theme Polish (Dec 2026)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Item 1 (Keyboard & IME Bug Fixes)**: Updated all 13 screens and dialogs with text fields (`AuthScreen`, `PageNumbersScreen`, `WatermarkScreen`, `SignScreen`, `ProtectScreen`, `UnlockScreen`, `SplitScreen`, `RotateScreen`, `PasswordDialog`, Rename dialogs in Files/Viewer/Result, `SearchField` in Home/Files, and `ViewerScreen` search & jump to page dialog) with `verticalScroll(rememberScrollState())`, `Modifier.imePadding()`, `navigationBarsPadding()`, `BringIntoViewRequester` for focused fields, and proper `KeyboardOptions` (`ImeAction.Next`, `ImeAction.Done`, `ImeAction.Search`) and `KeyboardActions`. Removed empty top gap on `AuthScreen`.
  - **Item 2 (Plurals Polish)**: Replaced hardcoded `"$pageCount pages"` with `pluralStringResource(R.plurals.page_count_plural, pageCount, pageCount)` in `FileCard.kt`, `WatermarkScreen.kt`, `OrganizeScreen.kt`, `PdfToImagesScreen.kt`, and `FilesScreen.kt`.
  - **Item 3 (Brand Theme Polish)**: Created shared `AdeelSlider` and `AdeelSwitch` components in `core/designsystem/component/` using brand emerald (`primary` for active track/thumb, `outlineVariant` for inactive track) and applied them across Watermark, Protect, Settings, and other components.
  - **Item 4 (Evidence & Testing)**: Captured IME review evidence screencaps in `test_evidence/ime_gemini/`. Added Compose UI test `AuthKeyboardImeTest.kt`. `./gradlew assembleDebug testDebugUnitTest assembleRelease` all pass successfully.

## Trash Safety Bug, Professional Trash Redesign & Confirm Everywhere (Dec 2026)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Trash Real File Deletion & URI Fix**: Updated `TrashEntity` and Room migration (v5 to v6) to store `fileUri` and `pageCount`. Fixed permanent deletion (`permanentlyDeleteTrash`, `permanentlyDeleteSelectedTrash`, `emptyTrash`, 30-day auto-purge) to delete the real file via `ContentResolver` (`contentResolver.delete(uri, null, null)`), MediaStore, and File path fallback. If real file deletion fails, it logs with `Timber` and surfaces `"Couldn't delete the file"`, preventing removal of the trash row.
  - **Restore & Page Count**: Restoring from trash now correctly keeps the real URI (`fileUri`) and real page count (`pageCount`), removing the hardcoded `pageCount = 1`.
  - **Professional Trash Redesign & Confirm Everywhere**: Redesigned Recently Deleted into `TrashScreen.kt` with top bar, `⋮` menu, info line, 72 dp rows, 40x52 dp thumbnails, and labelled actions. Secured all destructive actions with `AdeelDialog`.
  - **Evidence**: Verified with unit test `TrashDeletionTest.kt`. Captured REAL adb screencaps and `ls` outputs in `test_evidence/trash_gemini2/`.
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `37 passed, 0 skipped, 0 failed`

## Home Avatar, Account Sheet, & Hero Cards Polish (Dec 2026)
- **Status**: Completed & Verified
- **Changed Files & Fixes**:
  - **Home Avatar**: Created shared `AccountAvatar.kt` component supporting Coil `AsyncImage` for Google photos with circular 40dp styling & 1dp outline, initials fallback on mint circle, and guest person icon. Used across Home, Home Account Sheet, and Settings. Updates live on sign-in / sign-out.
  - **Home Account Sheet**: Redesigned signed-in state to show 88dp profile photo, name, email, backup status line (`"Backed up · just now"`), and account actions ("Sign out" with confirmation dialog, "Delete account" with destructive re-auth dialog, and "Close"). Guests keep the single "Sign in" button.
  - **Home Hero**: Restored "Scan Document" as the primary hero card: filled emerald container (`primary`) with white text and camera icon on a white 20% circle, while "Open PDF" stays the tonal mint secondary card (`primaryContainer`), same height (104dp).
  - **Proof**: Captured real adb screencaps in `test_evidence/avatar_gemini/`.
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `37 passed, 0 skipped, 0 failed`

## Files Tab "Not on Phone" Bug Fix & Locate/Remove Polish (Dec 2026)
- **Status**: Completed & Verified
- **Root Cause & Fixes**:
  - **File Availability Checker**: Extracted existence checks into `@Singleton` `FileAvailabilityChecker` (`core/files`). Correctly checks `content://` URIs via `ContentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)`, absolute paths (`/storage/...`, `/sdcard/...`), and MediaStore relative paths (`Documents/Adeel PDF/...`) resolved against `Environment.getExternalStorageDirectory()`. Never treats relative paths as internal Files.
  - **Async Non-Blocking & TTL Caching**: Computed availability on `Dispatchers.IO` with a 5-second TTL cache (`ConcurrentHashMap`). Defaulted to "exists" while pending or unknown, setting `isMissingOnPhone = true` only when positively determined missing. Re-checks on screen resume (`ON_RESUME`) and after Locate/Remove/Restore/Delete/Rename operations.
  - **Hard-Fixed Real File Deletion (`deleteRealFile`)**: Removed unsafe `LIKE "%displayName"` fallback query. Required content delete `rows > 0` or verified file absence via `FileAvailabilityChecker`. Returns `false` and surfaces `"Couldn't delete the file"` when file remains on disk/MediaStore, keeping the Trash row.
  - **File Rename & Relocate Polish**: `renameFile` updates MediaStore URI display name or absolute file path. `relocateFile` validates `%PDF-` header from `ContentResolver` stream, updates `fileUri`, `filePath`, `fileSize`, `pageCount` of the existing `PdfHistoryEntity` (preventing duplicates), and refreshes availability.
  - **Locate & Remove Confirmation**: Tapping missing item or selecting "Remove from List" presents an `AdeelDialog` confirmation (*"Remove from list? This only removes the entry, no file on your phone is touched."*) with an Undo snackbar option.
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `44 passed, 0 skipped, 0 failed`
- **Proof**: Unit tests in `FileAvailabilityCheckerTest.kt` and `TrashDeletionTest.kt`. Real adb evidence saved in `test_evidence/notonphone_gemini/`.

## Email Sign-Up Guard, Real Provider Mapping, Device Trim & Login Hardening (Dec 2026)
- **Status**: Completed & Verified
- **Fixes & Enhancements**:
  - **Email Sign-Up Guard**: Implemented inline validation before calling Firebase. Rejects non-university emails (`@student.uol.edu.pk`) with inline error `"Use your university email (…@student.uol.edu.pk)"` and zero network calls made.
  - **Real Provider Mapping**: `AuthRepositoryImpl.getRealProvider` accurately maps provider ID to `"google.com"` or `"password"` (from `user.providerData`) and saves it in `users/{uid}.provider`. Displayed in Settings account details.
  - **Devices Cleanup**: `CloudSyncRepositoryImpl` registers device metadata under `users/{uid}/devices/{installationId}` and trims oldest records so at most 5 device documents remain per user.
  - **Login Hardening**: Configured `signingConfigs.release` reading git-ignored `keystore.properties` (with clean unsigned fallback warning). Added `scripts/print_sha.ps1`, `docs/RELEASE_SIGNING.md`, `docs/FIREBASE_SETUP_CHECKLIST.md`, and mapped `DEVELOPER_ERROR` (code 10) in `UserMessageMapper` to `"Sign-in isn't set up for this app version. Contact support."`.
  - **Tests**: Added unit tests for domain validator (`AllowedDomainsProviderTest`), provider mapping (`ProviderMappingTest`), and device trim logic (`DeviceTrimTest`).
- **Build & Test Outputs**:
  - Debug Build: `./gradlew :app:assembleDebug` -> `BUILD SUCCESSFUL`
  - Release Build: `./gradlew :app:assembleRelease` -> `BUILD SUCCESSFUL`
  - Unit Tests: `./gradlew :app:testDebugUnitTest` -> `55 passed, 0 skipped, 0 failed`
- **Proof**: Real adb evidence saved in `test_evidence/email_gemini/`.
