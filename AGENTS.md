# AGENTS.md — Adeel PDF (Android)
You are building Adeel PDF by Adeel IT Solution. Read this file and PROGRESS.md before every task.

## 1. Product
- Free offline PDF toolkit: Merge, Split, Compress, Images to PDF, Scan to PDF, PDF to Images, Organize Pages, Rotate, Protect, Unlock, Watermark, Page Numbers, Sign, Extract Text (OCR), PDF Viewer.
- ALL processing on the device. Files stay on the phone. If the user signs in with their university account, only the file list and settings sync to their account.
- Company details: see COMPANY DETAILS in docs/BUILD_PLAN.md header.

## 2. Tech stack (do not change without asking)
- Kotlin latest stable, Gradle Kotlin DSL, version catalog. compileSdk 36, targetSdk 36, minSdk 26, Java 17.
- Jetpack Compose + Material 3, single Activity, Navigation Compose with type-safe routes (Kotlin Serialization).
- MVVM + clean layers (ui / domain / data), immutable UiState, one-time events via Channel.
- Hilt (KSP), Coroutines + Flow (disk/PDF work only on IO/Default), Room (history & trash), DataStore (settings), WorkManager + hilt-work (long jobs, foreground notification, foregroundServiceType dataSync), Coil 3, Timber, core-splashscreen.
- PDF: com.tom-roush:pdfbox-android (Apache 2.0) for editing; android.graphics.pdf.PdfRenderer for rendering.
- ML Kit Document Scanner and Text Recognition v2 (bundled Latin).
- Monetization & Cloud: Google Mobile Ads + UMP, Play Billing, Play In-App Review, Firebase Crashlytics, Google Identity Services for optional Drive backup.
- FORBIDDEN: iText, MuPDF, any AGPL/GPL library, material-icons-extended library (use vector assets), deprecated androidx.security-crypto.
- Every native .so must be 16 KB page-size aligned (Google Play requirement).

## 3. Package structure
com.adeelit.pdf -> core/designsystem, core/common, core/files, core/pdf (one engine per tool), core/work (job runner); data/; domain/; feature/<home, viewer, merge, split, compress, imagestopdf, scan, pdftoimages, organize, rotate, protect, unlock, watermark, pagenumbers, sign, ocr, history, trash, backup, settings, result>. Each feature: XScreen.kt, XViewModel.kt, XUiState.kt, components/. All tools share one interface and one cancellable job runner (progress 0-100, typed result or typed error).

## 4. Files and storage
- Pick PDFs with Storage Access Framework; images with Photo Picker. NEVER request READ/WRITE_EXTERNAL_STORAGE or MANAGE_EXTERNAL_STORAGE.
- Copy inputs to cacheDir/work/<jobId>/; process there; delete the folder after success, failure or cancel; delete cache older than 24 h on app start.
- Save output via MediaStore to Documents/Adeel PDF/ (API 29+); on API 26-28 ask once for a folder with OpenDocumentTree and persist it. "Save as" via CreateDocument. NEVER overwrite the original.
- Name: <original>_<tool>_<yyyyMMdd_HHmm>.pdf with collision suffix.
- Share only via FileProvider content URIs with FLAG_GRANT_READ_URI_PERMISSION.
- MainActivity intent filters: VIEW, SEND, SEND_MULTIPLE for application/pdf and image/*.

## 5. Reliability and performance
- PDFBoxResourceLoader.init in Application. Open PDFs with MemoryUsageSetting.setupTempFileOnly(); close every PDDocument with use {}.
- Thumbnails small (~200 px), background, LruCache, cancel off-screen work. PdfRenderer: one per file, guarded by a Mutex.
- Output size budget (hard rule):
  - Merge, Split, Rotate, Organize, Protect, Unlock, Page Numbers, Watermark, Sign: output size ≤ input size × 1.05 + 50 KB.
  - Images to PDF / Scan, "Balanced" quality (default): average ≤ 400 KB per page for normal phone photos.
  - Content streams are always written compressed: `new PDPageContentStream(doc, page, AppendMode.APPEND, true /*compress*/, true)`.
  - Images embedded with `JPEGFactory.createFromByteArray` / `createFromStream` using bytes from `Bitmap.compress(JPEG)`. Never `LosslessFactory` for photos.
- Typed errors: PasswordRequired, WrongPassword, CorruptedFile, UnsupportedFile, FileTooLarge, NotEnoughStorage, OutOfMemory, Cancelled, Unknown — each with a friendly English message. Check free space (2x input) before writing.
- Jobs are cancellable, show progress, survive rotation and backgrounding. StrictMode in debug.
- Targets: cold start < 1.5 s, smooth 60 fps lists, no OOM on 500-page PDFs with 2 GB RAM, download size < 20 MB.
- Release: R8 full mode + resource shrinking + correct keep rules (PdfBox-Android uses reflection). Always test the release build.

## 6. Security and privacy
- Passwords: never logged, stored, put in Intents, navigation args or WorkManager Data (it is saved to disk). Use an in-memory PasswordVault (CharArray by jobId), cleared after use.
- Timber logs in debug only; never log file names, paths or content.
- Backup rules exclude cache, work files, trash files and signatures. All components exported=false except MainActivity. Network security config: no cleartext.
- Saved signatures encrypted with an Android Keystore AES-GCM key. FLAG_SECURE on password and signature screens only.
- Validate inputs: MIME + %PDF header, zero-byte files, max 50 files merge, max 200 images.
- No secrets in code. Signing config reads from git-ignored keystore.properties.

## 7. Design system (Adeel IT Solution Brand Guidelines V3.0)
- Light: Primary Emerald Deep #0B7F58 (filled buttons, links, small text), OnPrimary #FFFFFF, PrimaryContainer Mint #DDF8EC, OnPrimaryContainer #064E36, Background Canvas #F6F7F4, Surface #FFFFFF, OnSurface Obsidian #0B0D0C, OnSurfaceVariant Graphite #2A2E2C, Outline #E3E5E1. Use Emerald #0F9F6E only for icons, large headings, borders, progress, selected states, and logo.
- Dark: Background #090B0A, Surface #121613, SurfaceVariant #1A201D, Outline #2A322D, Primary #0F9F6E, OnPrimary Obsidian #0B0D0C, OnSurface #F2F6F3, OnSurfaceVariant #A3ADA7, Attention #C8F169 ("New" badge only).
- White text on #0F9F6E is FORBIDDEN below 19sp bold (contrast fails).
- Status: Success #16A34A, Warning #D97706, Error #DC2626, Info #0891B2.
- Dynamic color OFF. Font: Inter from res/font. Monospace tabular numbers for sizes and counts.
- English only. Keep Roman Urdu words as hidden search aliases (e.g. "jorna" finds Merge) — never show them in the UI.
- Type: headlineSmall 24/32 SemiBold, titleLarge 22/28 SemiBold, titleMedium 16/24 SemiBold, titleSmall 14/20 Medium, bodyLarge 16/24, bodyMedium 14/20, labelLarge 14/20 Medium, labelMedium 12/16 Medium.
- Spacing 4/8/12/16/24/32/48 dp; side padding 16 dp. Radius 8/12/16 (cards)/20 (sheets)/28 (pill buttons).
- Cards: Surface, 1 dp Outline, 16 dp radius, no or subtle shadow. NO gradients, glass effects, 3D or extra accent colors.
- Icons: Material Symbols Rounded, vector drawables, outlined when unselected, filled when selected.
- Logo: res/drawable/ic_adeel_mark.xml only. Never redraw, stretch, rotate or recolor (only Obsidian, White, Emerald via tint).
- Motion 150-250 ms, press scale 0.97, subtle transitions; off when system animations are off.
- 48 dp touch targets, WCAG AA contrast, edge-to-edge with insets, predictive back (no onBackPressed).
- Shared components in core/designsystem: AdeelTopBar, ToolTile, PrimaryButton, SecondaryButton, FileCard, RecentFileCard, PageThumbnail, ProgressCard, EmptyState, ErrorState, ResultCard, OptionChipGroup, SectionHeader, SettingsGroup, SettingsRow, ConfirmDialog, PasswordField, AdeelSnackbar, BannerAdSlot — with @Preview light and dark. Screens use only these.

## 8. UX rules
- Any tool in max 3 taps from Home. Flow: Select -> Options (smart defaults) -> Processing (progress + Cancel) -> Result (Share, Open, Save as, Rename, "Continue with this file" chips, Home).
- File cards show name, pages, size. Plain-language errors with a next step. Confirm destructive actions; Undo snackbar on removals. Haptics on reorder and completion.
- Ads never during processing or on password, signature or viewer screens. Adaptive banner ONLY at bottom of Home and Result screen.
- All text in English (strings.xml), plurals.
- Accessibility: contentDescription everywhere, headings, TalkBack order, announce progress, Move up/down actions for reorder.

## 9. Code quality
- No !!, no GlobalScope, no blocking main thread. Small composables. Unit tests for every engine, use case and ViewModel (JUnit, MockK, Turbine, Truth); Compose UI tests for main flows.
