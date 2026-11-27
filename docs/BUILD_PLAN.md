# COMPANY DETAILS
- Publisher / developer: Adeel IT Solution
- Founder: Muhammad Adeel
- Support email: adeelitsolution@gmail.com
- Public business address: Al-Kabir Town, Phase 2, Main Raiwind Road, Lahore, Pakistan
- App name: Adeel PDF. Package: com.adeelit.pdf
- Company tagline: Build reliable software. Help businesses grow.

---

# BUILD PLAN — Adeel PDF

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
