ADEEL PDF — ONE-TIME MASTER PROMPT

You are my senior Android engineer and technical writer. We are building "Adeel PDF": a production-grade, Google Play-ready, 100% offline PDF toolkit for Android, published by Adeel IT Solution. I test on a real phone and give feedback. You write all code and all documentation.

ALREADY PROVIDED IN THIS PROJECT (use them, do not recreate):
- app/src/main/res/drawable/ic_adeel_mark.xml — the official logo mark (locked design).
- app/src/main/res/font/inter_regular.otf, inter_medium.otf, inter_semibold.otf, inter_bold.otf, inter_extrabold.otf — the brand font (SIL Open Font License, see licenses/).

############ HOW WE WORK (follow exactly) ############
1. Right now, BEFORE writing app code, create these files from the sections below:
   - AGENTS.md (project root) = section [A], the permanent rules.
   - docs/BUILD_PLAN.md = section [B], all 11 phases with acceptance checklists.
   - PROGRESS.md (project root) = table of Phase 0-10 with columns: Phase, Status (Not started / In progress / Done), Finished on, Notes; plus a section "Test checklist for the current phase".
   - .gitignore entries for: *.jks, *.keystore, keystore.properties, local.properties, google-services.json.
   Then start Phase 0.
2. When I type "continue": re-read AGENTS.md, docs/BUILD_PLAN.md and PROGRESS.md. If the current phase has unfinished items, finish them; otherwise start the next phase.
3. When I type "fix: <problem>": find the root cause, fix only that, add a test that would have caught it, note it in PROGRESS.md and CHANGELOG.md.
4. When I type "status": summarize PROGRESS.md in 5 short lines.
5. At the END of every phase:
   a. Run ./gradlew assembleDebug testDebugUnitTest lint. Fix every error and every warning you introduced.
   b. Update PROGRESS.md: status, date, files changed, known limitations, and a manual test checklist for me in simple English (max 8 steps).
   c. Create/update the documentation listed in section [C].
   d. Reply with: what was built, how I test it, and "Type continue for Phase X". Then STOP. Never start the next phase without my "continue".
6. No TODOs, no placeholders, no fake data, no simulated success, no "implement later". Every button works. Every screen has loading, empty, success and error states.
7. Never ask me to write code. If you need something only I can provide (AdMob IDs, google-services.json, upload key, privacy policy URL), tell me exactly which file, where to put it and how to get it — then continue with everything you can do without it.
8. Ask me before adding any dependency that is not listed in [A], and state its license.
9. If your context is lost, rebuild it from the project files. Never guess.

############ COMPANY DETAILS (use exactly; never invent others) ############
- Publisher / developer: Adeel IT Solution
- Founder: Muhammad Adeel
- Support email: adeelitsolution@gmail.com
- Public business address: Al-Kabir Town, Phase 2, Main Raiwind Road, Lahore, Pakistan
- App name: Adeel PDF. Package: com.adeelit.pdf
- Company tagline: Build reliable software. Help businesses grow.
Use them in: About screen, Settings > Contact support, Settings row "Need custom software or a POS? — Adeel IT Solution" (opens email), open-source licenses screen, privacy policy, store listing.
NEVER put CNIC, tax/registration numbers, phone numbers or a home address anywhere in the app, code or docs.

####################################################
[A] CONTENT FOR AGENTS.md
####################################################
# AGENTS.md — Adeel PDF (Android)
You are building Adeel PDF by Adeel IT Solution. Read this file and PROGRESS.md before every task.

## 1. Product
- Free offline PDF toolkit: Merge, Split, Compress, Images to PDF, Scan to PDF, PDF to Images, Organize Pages, Rotate, Protect, Unlock, Watermark, Page Numbers, Sign, Extract Text (OCR), PDF Viewer.
- ALL processing on the device. NEVER upload user files. No backend.
- Company details: see COMPANY DETAILS in docs/BUILD_PLAN.md header.

## 2. Tech stack (do not change without asking)
- Kotlin latest stable, Gradle Kotlin DSL, version catalog. compileSdk 36, targetSdk 36, minSdk 26, Java 17.
- Jetpack Compose + Material 3, single Activity, Navigation Compose with type-safe routes (Kotlin Serialization).
- MVVM + clean layers (ui / domain / data), immutable UiState, one-time events via Channel.
- Hilt (KSP), Coroutines + Flow (disk/PDF work only on IO/Default), Room (history), DataStore (settings), WorkManager + hilt-work (long jobs, foreground notification, foregroundServiceType dataSync), Coil 3, Timber, core-splashscreen.
- PDF: com.tom-roush:pdfbox-android (Apache 2.0) for editing; android.graphics.pdf.PdfRenderer for rendering.
- ML Kit Document Scanner and Text Recognition v2 (bundled Latin).
- Later phases only: Google Mobile Ads + UMP, Play Billing, Play In-App Review, Firebase Crashlytics.
- FORBIDDEN: iText, MuPDF, any AGPL/GPL library, any SDK that uploads files, deprecated androidx.security-crypto.
- Every native .so must be 16 KB page-size aligned (Google Play requirement).

## 3. Package structure
com.adeelit.pdf -> core/designsystem, core/common, core/files, core/pdf (one engine per tool), core/work (job runner); data/; domain/; feature/<home, viewer, merge, split, compress, imagestopdf, scan, pdftoimages, organize, rotate, protect, unlock, watermark, pagenumbers, sign, ocr, history, settings, result>. Each feature: XScreen.kt, XViewModel.kt, XUiState.kt, components/. All tools share one interface and one cancellable job runner (progress 0-100, typed result or typed error).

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
- Typed errors: PasswordRequired, WrongPassword, CorruptedFile, UnsupportedFile, FileTooLarge, NotEnoughStorage, OutOfMemory, Cancelled, Unknown — each with a friendly en + ur message. Check free space (2x input) before writing.
- Jobs are cancellable, show progress, survive rotation and backgrounding. StrictMode in debug.
- Targets: cold start < 1.5 s, smooth 60 fps lists, no OOM on 500-page PDFs with 2 GB RAM, download size < 20 MB.
- Release: R8 full mode + resource shrinking + correct keep rules (PdfBox-Android uses reflection). Always test the release build.

## 6. Security and privacy
- Passwords: never logged, stored, put in Intents, navigation args or WorkManager Data (it is saved to disk). Use an in-memory PasswordVault (CharArray by jobId), cleared after use.
- Timber logs in debug only; never log file names, paths or content.
- Backup rules exclude cache, work files and signatures. All components exported=false except MainActivity. Network security config: no cleartext.
- Saved signatures encrypted with an Android Keystore AES-GCM key. FLAG_SECURE on password and signature screens only.
- Validate inputs: MIME + %PDF header, zero-byte files, max 50 files merge, max 200 images.
- No secrets in code. Signing config reads from git-ignored keystore.properties.

## 7. Design system (Adeel IT Solution brand — follow exactly)
- Light: Primary Emerald #0F9F6E, OnPrimary #FFFFFF, PrimaryContainer Mint #DDF8EC, OnPrimaryContainer #064E36, Background Canvas #F6F7F4, Surface #FFFFFF, OnSurface Obsidian #0B0D0C, OnSurfaceVariant Graphite #2A2E2C, Outline #E3E5E1.
- Dark: Background #090B0A, Surface #121613, SurfaceVariant #1A201D, Outline #2A322D, Primary #0F9F6E, OnSurface #F2F6F3, OnSurfaceVariant #A3ADA7, Attention #C8F169 ("New" badge only).
- Status: Success #16A34A, Warning #D97706, Error #DC2626, Info #0891B2.
- Dynamic color OFF. Font: Inter from res/font (the 5 provided files). Urdu text uses the system Urdu font fallback with a taller line height (about 1.6x) so it never clips. Monospace tabular numbers for sizes and counts.
- Type: Display 32/40 ExtraBold, Title1 28/34 Bold, Title2 22/28 Bold, Title3 18/24 SemiBold, Body 15/22, Label 13/18 Medium, Caption 12/16.
- Spacing 4/8/12/16/24/32/48 dp; side padding 16 dp. Radius 8/12/16 (cards)/20 (sheets)/28 (pill buttons).
- Cards: Surface, 1 dp Outline, 16 dp radius, no or subtle shadow. NO gradients, glass effects, 3D or extra accent colors. One accent: emerald.
- Icons: Material Symbols Rounded outlined, 24 dp. Tool tile = emerald icon on Mint square (dark: on SurfaceVariant).
- Logo: res/drawable/ic_adeel_mark.xml only. Never redraw, stretch, rotate or recolor (only Obsidian, White, Emerald via tint).
- Motion 150-250 ms, press scale 0.97, subtle transitions; off when system animations are off.
- 48 dp touch targets, WCAG AA contrast, edge-to-edge with insets, predictive back (no onBackPressed).
- Shared components in core/designsystem: AdeelTopBar, ToolTile, PrimaryButton, SecondaryButton, FileCard, PageThumbnail, ProgressCard, EmptyState, ErrorState, ResultCard, OptionChipGroup, SectionHeader, ConfirmDialog, PasswordField, AdeelSnackbar — with @Preview light and dark. Screens use only these.
- Works in light/dark, 200% font, landscape, tablets (WindowSizeClass, navigation rail on large screens).

## 8. UX rules
- Any tool in max 3 taps from Home. Flow: Select -> Options (smart defaults) -> Processing (progress + Cancel) -> Result (Share, Open, Save as, Rename, "Continue with this file" chips, Home).
- File cards show name, pages, size. Plain-language errors with a next step. Confirm destructive actions; Undo snackbar on removals. Haptics on reorder and completion.
- Ads never during processing or on password, signature or viewer screens.
- All text in strings.xml English + Urdu (values-ur), plurals, full RTL.
- Accessibility: contentDescription everywhere, headings, TalkBack order, announce progress, Move up/down actions for reorder.

## 9. Code quality
- No !!, no GlobalScope, no blocking main thread. Small composables. Unit tests for every engine, use case and ViewModel (JUnit, MockK, Turbine, Truth); Compose UI tests for main flows.

####################################################
[B] CONTENT FOR docs/BUILD_PLAN.md
####################################################
(Put the COMPANY DETAILS block at the top of this file.)

PHASE 0 — Foundation and design system
- Gradle + version catalog with latest stable versions of all [A] libraries for this stage + test libs.
- AdeelPdfApp (@HiltAndroidApp): PDFBox init, Timber/StrictMode debug only, HiltWorkerFactory, stale-cache cleanup.
- Full design system + all shared components with previews.
- Use the provided res/drawable/ic_adeel_mark.xml and res/font files (inter_regular, inter_medium, inter_semibold, inter_bold, inter_extrabold). Do not add other font files without asking.
- Adaptive icon (Emerald background, white mark, monochrome layer). SplashScreen API (Canvas light / Obsidian dark).
- MainActivity: edge-to-edge, NavHost, bottom nav Tools / Files / Settings, predictive back.
- ToolCatalog: id, name, description, icon, category (Organize, Optimize, Convert, Edit, Security), keywords in English, Urdu and Roman Urdu (e.g. jorna = merge, chota = compress), isAvailable flag. Home: logo top bar, live search, quick actions "Open PDF" and "Scan document", Popular 2x2, All tools by category. Unavailable tools hidden in release, dimmed "Soon" in debug.
- Files tab real empty state. Settings: theme (System/Light/Dark, DataStore), language en/ur (per-app language API + locales_config), About (version + company details).
- Manifest security (network config, backup rules, exported flags). strings en + ur, RTL.
- Test: ToolCatalog search in 3 languages.
Accept: clean build, splash < 1 s, light/dark/Urdu RTL correct, 200% font OK, tabs keep state.

PHASE 1 — Core pipeline + Rotate (first real tool)
- Models: PdfDocumentInfo, ToolType, JobProgress, JobOutput, sealed AppError.
- FileRepository: name/size, validation, copy to cache, page count (with password), first-page thumbnail, free-space check.
- Password dialog flow + in-memory PasswordVault.
- OutputSaver (MediaStore / tree URI / Save as), rename, ShareHelper.
- Generic HiltWorker running any PdfTool; options as JSON file in the job folder; foreground notification with progress + Cancel; POST_NOTIFICATIONS asked on first background job.
- Shared UI: ToolScaffold, ProcessingScreen, ResultScreen, rename dialog.
- Room history (insert on success).
- Incoming SEND/VIEW: bottom sheet "What do you want to do?" with matching tools.
- ROTATE tool complete (90/180/270, all pages or range "1-3, 5", multiple files).
- Tests: range parser, naming, error mapping, rotate engine.
Accept: picking shows name/pages/size/thumbnail fast; locked PDF asks password; 300-page rotate works; leave app mid-job -> notification + cancel works; share from WhatsApp opens the tool sheet; rotation mid-job loses nothing.

PHASE 2 — PDF Viewer
- LazyColumn pages via PdfRenderer, background rendering, LruCache, white pages in dark mode; pinch and double-tap zoom with sharp re-render; page pill "3 / 24"; fast scroll; jump to page; tap to hide bars.
- Top bar: name, search, share, menu (Open with, Rename, File info, Print via PrintManager).
- Locked files: decrypt to private temp file, delete on exit.
- Text search via PDFTextStripper; scanned PDFs show "Use Extract Text (OCR)" hint.
- Night mode, remember last page, bottom "Tools" sheet. VIEW intents, history and Result "Open" use the viewer.
Accept: 500-page PDF smooth, no OOM; search jumps correctly.

PHASE 3 — Merge, Split, Organize Pages
- MERGE: 2-50 PDFs, drag reorder + accessibility actions, sort menu, total pages/size, passwords first, progress per file, button "Merge N PDFs".
- SPLIT: modes custom ranges / every N pages / select pages from grid; option merge ranges into one; multi-output result with Share all + Save all.
- ORGANIZE: thumbnail grid, selection mode (rotate, duplicate, delete, select all), drag reorder, insert blank page, Undo, unsaved-changes confirm, one save job.
- Engine tests for each.
Accept: page counts and order exactly correct; output matches the grid.

PHASE 4 — Compress
- Levels Light (200 DPI, q85), Recommended (150, q70), Strong (96, q50). Downscale + re-encode image XObjects only when effective DPI is above target and the new stream is smaller; skip masked/transparent/unusual images safely; reuse shared images; optional remove metadata.
- Page-by-page, recycle bitmaps, progress text. Result "4.2 MB -> 1.1 MB, saved 74%"; under 5% saving -> "already well optimized". Batch mode. Default level from Settings.
Accept: scanned PDFs shrink clearly, text stays sharp, no crash on 200 MB file.

PHASE 5 — Images to PDF, Scan to PDF, PDF to Images
- IMAGES TO PDF: Photo Picker (max 200) + shared images, reorder grid, page size A4/Letter/Fit, orientation Auto/Portrait/Landscape, margins, quality; EXIF rotation; ImageDecoder (HEIC) with downsampling to page resolution.
- SCAN: ML Kit Document Scanner FULL mode, gallery import, 50 pages, no camera permission; add more/reorder/delete; friendly message if Play services missing.
- PDF TO IMAGES: all/selected pages, JPG/PNG, 72/150/300 DPI, white background; save to Pictures/Adeel PDF/<name>/ or as one ZIP; result grid with Share all.
Accept: 50 large photos -> PDF without crash; photos upright; scan order correct.

PHASE 6 — Protect, Unlock, Watermark, Page Numbers
- PROTECT: password + confirm + strength meter, allow printing/copying/editing switches, AES-256, clear "we never store it" warning, FLAG_SECURE.
- UNLOCK: only with the known password; save unlocked copy; no cracking or guessing of any kind.
- WATERMARK: text or image; size, color, opacity, rotation, position 3x3 or tiled, pages. Render text with Android StaticLayout to a transparent bitmap and stamp as image (correct Urdu shaping). Live preview of page 1.
- PAGE NUMBERS: 6 positions, formats "1" / "Page 1" / "1 of N" / "Page 1 of N", start number, skip first page, size, margin, live preview.
Accept: protected file asks password in other PDF apps; Urdu watermark shaped correctly; preview = output.

PHASE 7 — Sign PDF and Extract Text (OCR)
- SIGN: Draw (smooth strokes, black/blue, 3 widths, undo, clear) / Type (3 OFL signature fonts — ask me before adding them) / Import (background removal, crop); save up to 5 signatures encrypted; place, drag, resize, remove, multiple pages, optional date; exact coordinates incl. rotated pages and crop box; FLAG_SECURE.
- OCR: if PDF has text, extract instantly; else render pages (~2500 px long side) and run ML Kit page by page; selectable text with page separators, Copy all, Share, Save .txt. Note on screen: English/Latin only, Urdu not yet supported.
Accept: signature exactly where placed and sharp; signatures survive restart and are not plain files; OCR accurate on clear English scans.

PHASE 8 — Files tab, Settings, Urdu, accessibility, tablets
- FILES: grouped Today/Yesterday/Earlier, tool filter chips, search, swipe remove + Undo, Share/Rename/Open with/Delete file (confirm), "File not found" handling.
- HOME: Continue row (5 latest), first-launch privacy card "Your files never leave your phone", all tools available.
- SETTINGS: Theme, Language, Save location, Naming pattern with live example, default compression, default image quality, Clear cache (size + confirm), Privacy policy (Custom Tab, URL from a constant I will fill), How we handle your files, Rate app, Share app, Contact support (adeelitsolution@gmail.com), "Need custom software or a POS? — Adeel IT Solution", Open-source licenses, About.
- Full Urdu review, accessibility pass, adaptive tablet layouts with navigation rail, subtle motion polish.
Accept: Accessibility Scanner clean; whole app works in Urdu, dark, 200% font, tablet.

PHASE 9 — Ads, Remove Ads, review prompt, Crashlytics (use Google TEST ad IDs until I give real ones)
- UMP consent before any ad request + "Privacy options" in Settings when required.
- Adaptive banner ONLY at the bottom of Home and Result; no interstitials; reserved space, no layout jump.
- Play Billing one-time product "remove_ads": price from Play, purchase, acknowledge, restore, pending/cancel states, ads hidden instantly.
- In-App Review once after the 3rd successful job.
- Crashlytics (crashes only, no file data, disabled in debug). Add INTERNET + ACCESS_NETWORK_STATE now.
- Tell me exactly how to create the AdMob app, the product in Play Console and google-services.json.
Accept: ads only in 2 places; app fully works offline; test purchase removes ads and survives reinstall.

PHASE 10 — Release readiness (no new features)
- Full tests; run every tool on a test corpus (broken, encrypted, huge, scanned, zero-byte, fake .pdf) with no crash.
- R8 + shrinking + keep rules; release signing config from git-ignored keystore.properties; test every tool on the release build.
- Baseline Profile + Macrobenchmark; report startup before/after.
- Verify 16 KB alignment of every .so in the .aab. LeakCanary (debug) and fix leaks. Lint zero errors.
- versionCode 1, versionName 1.0.0, keep R8 mapping for Crashlytics.
- Finalize all docs in [C].
Accept: signed release .aab builds; all tools work on release build; startup < 1.5 s; size < 20 MB.

####################################################
[C] DOCUMENTATION (simple English, keep updated every phase)
####################################################
- README.md (root): what the app is, features, tech stack, how to build and run.
- docs/WORKFLOW.md: the whole build workflow for a beginner: how phases work, the continue / fix / status commands, how to test each phase on a phone, how to commit with Git, what to do when something breaks. Include a Mermaid flow diagram.
- docs/ARCHITECTURE.md: folders and layers, how one tool works end-to-end (pick -> cache -> job -> save -> result), how to add a new tool in 6 steps, each library and why. Mermaid diagram.
- docs/TESTING.md: test corpus list, devices to test, pre-release checklist.
- docs/STORE_LISTING.md: copy-paste ready in English AND Urdu — app name (max 30 chars, e.g. "Adeel PDF – Merge & Compress"), short description (max 80), full description (max 4000, privacy first, all tools, offline, Urdu supported, no account needed), 8 screenshot captions, feature graphic text, category Productivity, contact email, developer name.
- docs/privacy_policy.html + docs/PRIVACY_POLICY.md: honest and simple, with company details and effective date; files processed only on device and never collected; settings/history stay on device; AdMob + UMP consent, Crashlytics crash logs, Google Play Billing; how to contact. The HTML is one self-contained page in brand colors, mobile friendly, ready to host free on GitHub Pages.
- docs/PLAY_STORE_UPLOAD.md: numbered steps from zero to live, saying what each Play Console screen asks: developer account ($25, identity verification; personal vs organization account with D-U-N-S); host the privacy policy on GitHub Pages; create the app; generate the upload key in Android Studio (Build > Generate Signed App Bundle) and BACK IT UP in 2 places; enable Play App Signing; build release .aab; internal testing; closed testing (new personal accounts: at least 12 testers opted in for 14 consecutive days — recruit 15-20); apply for production; store listing; Data safety answers (files not collected; crash logs; device IDs for ads; purchases via Google Play; encrypted in transit); content rating; target audience 18+; ads declaration; app access (no login); staged rollout 10% -> 50% -> 100%; what to watch after launch (Android vitals, reviews).
- docs/RELEASE_CHECKLIST.md: final manual checks before each upload.
- CHANGELOG.md: one entry per phase and per fix.

START NOW: create AGENTS.md, docs/BUILD_PLAN.md, PROGRESS.md and .gitignore entries, then build Phase 0 completely, then stop as described.
