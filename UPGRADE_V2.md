ADEEL PDF — UPGRADE V2 (4 PHASES)

You are my senior Android engineer, UI designer and QA engineer. Adeel PDF already exists in this project (built from START_HERE.md, AGENTS.md, docs/BUILD_PLAN.md, PROGRESS.md). Read all four before doing anything. This file is the new plan. It overrides older files wherever they conflict.

############ WHAT IS WRONG TODAY (from my testing on a real phone) ############
1. PDFs the app creates (especially Images to PDF and Scan) are far too large.
2. Compress only saves 1-2 MB, even on big scanned PDFs.
3. Some tools still show "Coming soon" / are not available.
4. There is no Recently Deleted folder; deleted files are gone forever.
5. There is no backup.
6. Urdu language support is not wanted any more.
7. Design looks unfinished:
   - Home: search placeholder wraps to 2 lines; "Scan document" button text wraps to 2 lines; quick-action buttons are thin outlined pills; the privacy card takes prime space every time; tools are a long one-column list that needs lots of scrolling; the Split tool uses a crop icon (wrong meaning); a mint "Ad Banner (Test ID)" box is shown as a fake placeholder.
   - Settings: very large empty space above the "Settings" title; rows have no values, chevrons or switches; Clear cache does not show its size; Save location is not clearly tappable; useful settings are missing.
   - Bottom navigation uses filled icons for unselected items (brand rule: outlined, filled only when selected).

############ HOW WE WORK (follow exactly) ############
1. FIRST, before any code:
   a. Create docs/UPGRADE_PLAN.md = the four phases below with their acceptance checklists.
   b. Update AGENTS.md with every change in section [RULES UPDATE] below.
   c. Add rows "U1"–"U4" to PROGRESS.md (Phase, Status, Finished on, Notes).
   Then start Phase U1.
2. "continue" = re-read AGENTS.md, docs/UPGRADE_PLAN.md and PROGRESS.md; finish the current phase or start the next one.
3. "fix: <problem>" = find the root cause, fix only that, add a test that would have caught it, log it in PROGRESS.md and CHANGELOG.md.
4. "status" = summarize PROGRESS.md in 5 short lines.
5. TEST AND DEBUG DURING THE PHASE, NOT ONLY AT THE END. After every major step:
   - ./gradlew assembleDebug testDebugUnitTest — fix every failure before moving on.
   - If an emulator or phone is connected: ./gradlew connectedDebugAndroidTest. If not, say so in your report.
   - Read Logcat for crashes, ANRs and StrictMode violations while you test; fix them.
6. END OF EVERY PHASE (quality gate — do not skip):
   a. ./gradlew clean assembleDebug testDebugUnitTest lint — zero errors, no new warnings.
   b. ./gradlew assembleRelease (R8 on) must build; run the release build if a device is connected, because R8 breaks things that work in debug.
   c. Run the phase's acceptance checklist yourself and mark each item PASS/FAIL in PROGRESS.md with evidence (test name, numbers or what you saw).
   d. Write a manual test checklist for me in PROGRESS.md (max 10 simple steps).
   e. Update CHANGELOG.md, README.md and any affected docs.
   f. Reply with: what changed, test results, anything still failing, and "Type continue for Phase U<N>". Then STOP.
7. No TODOs, placeholders, fake data, fake success messages or "coming soon" text anywhere. Every button works. Every screen has loading, empty, success and error states.
8. Ask me before adding any dependency that is not already in AGENTS.md; give its license and size impact.
9. Never weaken a test to make it pass. Never delete working features unless this file says so.
10. If something needs me (Google Cloud setup, SHA-1 keys, real ad IDs), write exact click-by-click steps for me, then keep working on everything else.

####################################################
[RULES UPDATE] — apply to AGENTS.md now
####################################################
- REMOVE all Urdu support: values-ur strings, Urdu font files, Urdu font fallback, the language picker, per-app language code, locales_config entry for "ur", Urdu store listing text, and every rule that mentions Urdu or RTL testing. The app is English only. Keep android:supportsRtl="true" (harmless). Keep Roman Urdu words only as hidden search aliases (e.g. "jorna" finds Merge) — never show them in the UI.
- Privacy promise changes to: "Your files stay on your phone. Nothing is uploaded unless you turn on backup to your own Google Drive." Use this exact wording everywhere the old "never leave your phone" text appears.
- Colors (Adeel IT Solution Brand Guidelines V3.0): add Emerald Deep #0B7F58.
  Light theme: primary = #0B7F58 (filled buttons, links, small green text — white text on it passes contrast), onPrimary #FFFFFF; use Emerald #0F9F6E only for icons, large headings, borders, progress, selected states and the logo.
  Dark theme: primary = #0F9F6E with onPrimary = Obsidian #0B0D0C.
  White text on #0F9F6E is FORBIDDEN below 19sp bold (contrast 3.4:1 fails).
- Output size budget (hard rule, checked by tests):
  - Merge, Split, Rotate, Organize, Protect, Unlock, Page Numbers, Watermark, Sign: output size ≤ input size × 1.05 + 50 KB.
  - Images to PDF / Scan, "Balanced" quality (default): average ≤ 400 KB per page for normal phone photos.
  - Content streams are always written compressed: new PDPageContentStream(doc, page, AppendMode.APPEND, true /*compress*/, true). Never pass compress = false.
  - Images are embedded with JPEGFactory.createFromByteArray / createFromStream using bytes from Bitmap.compress(JPEG). Never LosslessFactory for photos (only for small graphics with transparency, like signatures).
- New features: Recently Deleted (trash) and Backup (device + optional Google Drive) — specs in Phase U4.
- Icons: Material Symbols Rounded, imported as vector drawables (Android Studio > New > Vector Asset), outlined when unselected, filled when selected. Do not add material-icons-extended.

####################################################
PHASE U1 — Audit, remove Urdu, fix output size, rebuild Compress
####################################################
STEP 1 — Audit (write results in PROGRESS.md before changing code)
- List every tool in ToolCatalog with: available yes/no, what works, what is missing or broken.
- List every TODO, "coming soon", placeholder, fake ad box, hardcoded string, and failing test.
- Measure baseline output sizes with the size harness (step 3) so we can compare before/after.

STEP 2 — Remove Urdu completely (per RULES UPDATE). App must build and run in English with no leftover Urdu strings, fonts or settings. Remove the Language section from Settings.

STEP 3 — Size test harness (keep it permanently)
- In androidTest, generate realistic fixtures in code (no copyrighted files): (a) a 20-page text-only PDF, (b) a 10-page PDF of photo-like images (gradients + noise, 4000×3000 px, embedded as high-quality JPEG), (c) a 10-page "scanned document" PDF (gray paper texture + black text drawn on bitmaps at 300 DPI), (d) 10 photo-like JPEGs 4000×3000.
- Run every tool on the matching fixtures; record input size, output size, % change and time.
- Write the table to docs/SIZE_REPORT.md and assert the RULES UPDATE size budgets. Tests fail if a budget is broken.

STEP 4 — Fix oversized output (find and fix the real causes; check each):
- Images to PDF and Scan: decode with ImageDecoder/BitmapFactory using inSampleSize so the bitmap is never larger than the target page resolution; respect EXIF rotation; encode JPEG and embed with JPEGFactory.createFromByteArray (no lossless, no PNG, no re-encode inside PDFBox).
  Quality options (shown to the user, default Balanced):
    High = max 2480 px long side (A4 @ 300 DPI), JPEG 85
    Balanced = max 1754 px (A4 @ 150 DPI), JPEG 75
    Small = max 1240 px (A4 @ ~105 DPI), JPEG 60
  Add color mode: Color / Grayscale / Black & white. Black & white = adaptive threshold to 1-bit; embed with CCITTFactory (CCITT G4) if pdfbox-android supports creating it from a Bitmap, otherwise grayscale JPEG 55. Tell me which you used.
- Scan to PDF: request JPEG pages from ML Kit (RESULT_FORMAT_JPEG) and build the PDF ourselves with the same quality + color options — do not keep ML Kit's own PDF. Default color mode for scans: Grayscale.
- Merge: use PDFMergerUtility with DocumentMergeMode.OPTIMIZE_RESOURCES_MODE if available in our pdfbox-android version; otherwise de-duplicate identical image and font streams by hashing their bytes after merge.
- Watermark, Page Numbers, Sign: compressed content streams; draw the same watermark image as ONE shared XObject reused on every page (never one copy per page).
- All tools: run a shared final "PdfOptimizer.cleanup" step: remove unused page resources, page thumbnails (/Thumb), PieceInfo, embedded JavaScript, duplicate image/font streams (by hash), and apply FlateDecode to any unfiltered stream.

STEP 5 — Rebuild Compress (real, honest results)
- Levels (one-line explanation under each):
    Light — max 200 DPI, JPEG 85 ("Best quality")
    Recommended — max 150 DPI, JPEG 70 (default)
    Strong — max 110 DPI, JPEG 55
    Extreme — renders each page to a JPEG at 100 DPI, quality 50, and rebuilds the PDF. Text becomes an image (not selectable/searchable). Show this warning and ask for confirmation.
- Image engine for Light/Recommended/Strong: walk every page AND every Form XObject recursively; compute each image's effective DPI from its drawn size (CTM); downscale when above target; re-encode as JPEG (including images already JPEG when the result is ≥ 10% smaller); handle images with SMask by compressing the base image and keeping the mask; skip JBIG2/JPX/CCITT safely; process each shared image object only once; recycle every Bitmap.
- Options: "Convert images to grayscale" switch (big saving for scans), "Remove metadata" switch.
- NEW "Target size" mode: user picks Under 200 KB / 500 KB / 1 MB / 2 MB / 5 MB / Custom. Binary-search DPI and quality (max 6 passes) to get under the target with the best possible quality. If impossible without Extreme, say so and offer Extreme. (People need this for job portals and university uploads with size limits.)
- Result screen: "12.4 MB → 2.1 MB · 83% smaller", plus "Preview page 1" before/after side by side so the user can check quality. If saving < 5%: "This PDF is already well optimized (mostly text)" — keep or discard.
- Batch compress keeps working.

U1 ACCEPTANCE (measure and record):
- [ ] No Urdu anywhere; build, lint and all tests green.
- [ ] docs/SIZE_REPORT.md exists with before/after numbers for every tool.
- [ ] Images to PDF, 10 photos, Balanced: ≤ 4 MB total; looks sharp on phone screen at 100% zoom.
- [ ] Merge/Rotate/Split/Organize: output ≤ input × 1.05 + 50 KB.
- [ ] Compress on the photo fixture: Recommended ≥ 50% smaller, Strong ≥ 70%, Extreme ≥ 80%.
- [ ] Compress on the scanned fixture with Grayscale: ≥ 60% smaller.
- [ ] Target size "Under 1 MB" works on the photo fixture.
- [ ] Text-only PDF never gets bigger after Compress.
- [ ] Release build passes the same size tests.

####################################################
PHASE U2 — Design overhaul (design system, Home, Settings, shared screens)
####################################################
Goal: premium, calm, consistent — like a top Google Play utility app. Fix every design problem listed at the top. Use only design-system components.

DESIGN SYSTEM
- Update theme per RULES UPDATE (Emerald Deep primary). Recheck contrast of every text/background pair (AA 4.5:1 normal, 3:1 large).
- Components (create or fix, each with @Preview light + dark + font scale 1.5): AdeelTopBar (small + large collapsing), SearchField (single line, 52dp, radius 28), QuickActionCard, ToolTile, SectionHeader, SettingsGroup, SettingsRow (icon 24dp, title, supporting text or current value, trailing chevron/switch/value; min height 64dp), SegmentedChoice, FileCard, RecentFileCard, PrimaryButton (56dp, full width), SecondaryButton, StickyActionBar, EmptyState, ErrorState, ProgressCard, ConfirmDialog, PasswordField, AdeelSnackbar, BannerAdSlot.
- Text never wraps inside buttons, chips or tiles: maxLines = 1 with ellipsis or shorter labels; tool tile titles max 2 lines.
- Spacing: 16dp screen padding, 24dp between sections, 12dp between cards. Radius: 16 cards, 28 buttons/search, 12 chips.
- Icons per RULES UPDATE. Correct tool icons: Merge = call_merge, Split = call_split, Compress = compress, Rotate = rotate_right, Organize = grid_view, Images to PDF = add_photo_alternate, Scan = document_scanner, PDF to Images = photo_library, Protect = lock, Unlock = lock_open, Watermark = branding_watermark, Page Numbers = format_list_numbered, Sign = signature (or draw), Extract Text = text_snippet, Viewer = picture_as_pdf.
- Motion: 150–250 ms, press scale 0.97, list item fade-in, success check animation; all off when system animations are off.

HOME (exact layout, top to bottom)
1. Small pinned top bar: logo 28dp + "Adeel PDF".
2. SearchField, placeholder "Search tools" (one line). Typing filters tools instantly; no-result state with "Show all tools".
3. Two equal QuickActionCards, 88dp tall, side by side: "Open PDF" (filled Emerald Deep, white icon + label) and "Scan" (Mint tonal, dark text). One-line labels.
4. Privacy note: only until dismissed — compact one-line card with shield icon, the new privacy sentence and an X. After dismiss, never show again (DataStore).
5. "Recent" — horizontal row of RecentFileCards (first-page thumbnail, name 1 line, time) + "See all" → Files tab. Hidden when empty.
6. "Popular" — 2×2 large tiles: Merge, Compress, Images to PDF, Sign.
7. "All tools" — category sections (Organize, Optimize, Convert, Edit, Security) in a grid: GridCells.Adaptive(104dp) → 3 columns on phones, more on tablets. ToolTile = 48dp Mint rounded square with Emerald icon, title below (max 2 lines). Long-press shows the tool description in a tooltip/bottom sheet.
8. BannerAdSlot at the bottom above the navigation bar: real AdMob adaptive banner with Google TEST ad unit IDs. It takes space only after an ad loads; on failure or after "Remove ads" it takes 0 height. Delete the fake mint "Ad Banner (Test ID)" box everywhere.

SETTINGS (exact structure)
- Large collapsing top app bar "Settings" (no big empty space).
- Groups (SettingsGroup cards with inset dividers):
  Appearance: Theme — SegmentedChoice System / Light / Dark.
  Defaults: Compression level (current value shown), Image quality for PDFs (High/Balanced/Small), Default page size (A4/Letter/Fit image), File name pattern (shows live example), Save location (shows folder, tap to change, "Reset to default"), Open file after saving (switch).
  Storage: Clear cache (shows size, e.g. "Clear cache · 24 MB", confirm dialog, snackbar result), Recently deleted (shows "3 files · 8.2 MB" → opens trash; built in U4 — in U2 add the row only if you build U4's screen now, otherwise add it in U4), Auto-delete trash after (7 / 30 days / Never; added in U4).
  Backup: added in U4.
  Privacy & ads: Privacy policy (Custom Tab), How we handle your files (in-app page using the new privacy sentence), Ad privacy choices (UMP, only when required), Send crash reports (switch, default on), Remove ads / Restore purchase.
  Support: Rate Adeel PDF, Share app, Contact support (adeelitsolution@gmail.com), "Need custom software or a POS? — Adeel IT Solution".
  About: Version, Open-source licenses, "Made by Adeel IT Solution, Lahore".
- Every setting saves instantly and survives restart.

FILES TAB
- Top bar with search; filter chips by tool; list grouped Today / Yesterday / Earlier; FileCard with thumbnail, name, tool, size, time; overflow menu (Open, Share, Rename, Open with, Delete → moves to Recently deleted in U4); multi-select with bulk Share/Delete; good empty state.

SHARED TOOL FLOW SCREENS
- Restyle Select, Options, Processing and Result screens with the new components: options in clear cards, StickyActionBar with a full-width PrimaryButton whose label is specific ("Compress 1 PDF"), Result screen with big success state, size info, Share (primary) / Open / Save as / Rename, and "Continue with this file" chips.
- Check every screen in light and dark, font scale 1.0 and 1.5, small phone (360×640dp) and tablet.

U2 ACCEPTANCE:
- [ ] No text wraps inside buttons, chips, search field or quick actions on a 360dp-wide phone at font scale 1.0.
- [ ] Home shows: one-line search, two equal quick-action cards, dismissible privacy note, Recent row, Popular 2×2, All tools grid, real test banner (or nothing).
- [ ] No fake ad placeholder anywhere.
- [ ] Settings has no large empty top space; every row shows its current value; Clear cache shows real size.
- [ ] All tool icons match their meaning.
- [ ] Compose UI tests for Home search, theme switch, settings persistence.
- [ ] Accessibility Scanner: no serious issues on Home, Settings, Files, one tool, Result.

####################################################
PHASE U3 — Finish every remaining tool (no more "coming soon")
####################################################
- Using the U1 audit list, build EVERY tool that is missing, partial or marked unavailable, on the U2 design. Target set (all must work fully): Merge, Split, Compress, Images to PDF, Scan to PDF, PDF to Images, Organize Pages, Rotate, Protect, Unlock, Watermark, Page Numbers, Sign, Extract Text (OCR), PDF Viewer. Follow the detailed specs in docs/BUILD_PLAN.md for each tool.
- Delete the "isAvailable"/"Soon" concept entirely when done — every tool in the catalog is live.
- Every new tool: uses the shared job runner (progress + cancel + background notification), password flow for locked PDFs, typed errors with friendly messages, output naming rules, size budget from RULES UPDATE, history entry, and the shared Result screen.
- Build one tool at a time. After each tool: unit tests for its engine (success + failure + edge cases: locked file, corrupted file, 0-byte file, 300-page file), assembleDebug, run it on the device/emulator, fix, then move to the next tool. Record each tool as DONE in PROGRESS.md.
- Add the tool to the size harness.

U3 ACCEPTANCE:
- [ ] Every tool works end to end on debug and release builds.
- [ ] grep finds no "coming soon", "Soon", "TODO", "not implemented" in app code or strings.
- [ ] Each tool has engine tests; all green.
- [ ] Each tool passes its size budget in docs/SIZE_REPORT.md.
- [ ] Locked, corrupted and huge inputs show friendly errors, never crash.

####################################################
PHASE U4 — Recently Deleted, Backup, final QA
####################################################
RECENTLY DELETED (trash)
- Deleting a file from inside the app (Files tab, Result screen, multi-select) moves it to Recently Deleted instead of deleting it.
- Implementation: copy the file into app-private storage filesDir/trash/<uuid>.pdf, save metadata in Room (TrashItem: id, displayName, originalRelativePath, mimeType, sizeBytes, deletedAt, expiresAt), then delete the original (MediaStore delete for files the app created; for other files use the system delete request — the user confirms). Snackbar "Moved to Recently deleted · Undo".
- Recently Deleted screen (from Files tab top row "Recently deleted · 3" and from Settings > Storage): list with name, size, "Deletes in 12 days"; tap = preview; actions Restore (back to its original folder, name collision → suffix) and Delete permanently (confirm); multi-select bulk restore/delete; "Empty trash" (confirm); total size shown; empty state.
- Auto-delete after 30 days by default (setting: 7 / 30 days / Never), done by a daily WorkManager job.
- Show a clear note on the screen: "Items here are deleted when you uninstall the app."
- Trash files are excluded from all backups.

BACKUP — two layers, device is always the default
Layer 1 — Device + Android Auto Backup (free, automatic, no sign-in, ON by default):
- Configure dataExtractionRules (Android 12+) and fullBackupContent (older) to back up only: DataStore settings and the Room history/trash-metadata database. Exclude cache, work files, trash files, signatures and anything Keystore-encrypted (Keystore keys are not restored on a new phone). Keep total well under Android's 25 MB auto-backup limit.
- Settings > Backup shows: "Device backup: On — settings and history are backed up by Android automatically."

Layer 2 — Google Drive backup (optional, OFF by default, uses the user's own free 15 GB):
- Scope: https://www.googleapis.com/auth/drive.appdata ONLY (hidden app folder, non-sensitive scope — no restricted-scope verification). Authorization with Google Identity Services AuthorizationClient (play-services-auth). Drive REST v3 calls over HTTPS with the access token (resumable upload, list, download, delete) — no google-api-services-drive library.
- Turning it on: explain screen ("Your backup goes to a hidden folder in YOUR Google Drive. Only Adeel PDF can read it. It is encrypted with a backup password that only you know.") → choose Google account → create backup password (min 8 chars, confirm, strength meter, warning: "If you forget this password, your backup cannot be restored").
- Encryption: end-to-end. AES-256-GCM; key from the password with PBKDF2-HMAC-SHA256 (600,000 iterations, 16-byte random salt stored in the backup header). Never upload or store the password. Store the derived key wrapped by an Android Keystore key so scheduled backups run without asking again.
- What is backed up: settings, history, saved signatures (decrypted locally, then re-encrypted with the backup key), and — only if the "Include my PDFs" switch is on (shows total size) — the PDFs the app created in Documents/Adeel PDF.
- Settings > Backup rows: Google Drive backup (switch + account email), Last backup (date/time + size), Back up now, Frequency (Daily / Weekly / Manual), Wi-Fi only (switch, default on), Include my PDFs (switch), Restore from Drive, Change backup password, Turn off and delete cloud backup (confirm).
- Scheduled backups: WorkManager periodic job with constraints (network, Wi-Fi only if set, battery not low); keep the last 3 backups, delete older ones. If authorization needs the user again, show a notification "Tap to reconnect Google Drive backup".
- Restore: list backups (date, size, device), choose, enter password, download with progress, verify GCM tag, then restore settings + history + signatures; restored PDFs go to Documents/Adeel PDF/Restored/. Wrong password → clear error, nothing changed.
- Works on a fresh install (new phone) with the same Google account + password.
- If no internet or Drive fails: friendly error, retry, and the app keeps working fully offline.
- Write docs/BACKUP_SETUP.md for me: exact click-by-click steps to create the Google Cloud project, enable the Drive API, configure the OAuth consent screen (app name, support email adeelitsolution@gmail.com, privacy policy URL, scope drive.appdata), create Android OAuth client IDs for the DEBUG SHA-1, the RELEASE upload-key SHA-1 AND the Play App Signing SHA-1 (from Play Console > App integrity). Explain that missing the Play App Signing SHA-1 makes backup fail only after publishing.
- Update docs/PRIVACY_POLICY.md, docs/privacy_policy.html and docs/STORE_LISTING.md with the new privacy sentence and the optional encrypted Drive backup. Add a section to docs/PLAY_STORE_UPLOAD.md telling me exactly how the Data safety answers change because of optional Drive backup.

FINAL QA (whole app)
- Run the complete test suite, the size harness and lint on debug AND release.
- Regression test every tool, Files, Recently deleted, Settings, Backup (backup + restore on the same device; if possible restore after uninstall/reinstall).
- Test: airplane mode (everything except Drive backup works), rotation during jobs, app killed during a job, low storage, 500-page PDF, locked/corrupted/0-byte files, dark mode, font scale 1.5, small phone and tablet.
- Fix everything found. Then produce docs/RELEASE_CHECKLIST.md results and bump versionCode +1, versionName 1.1.0.

U4 ACCEPTANCE:
- [ ] Delete → Recently deleted → Restore returns the file to its folder; Undo snackbar works; auto-delete job removes expired items.
- [ ] Android auto backup config excludes trash and signatures; verified with `adb shell bmgr` backup/restore test (document the commands you used).
- [ ] Drive backup: turn on, back up now, restore with correct password works; wrong password fails safely; Wi-Fi-only respected; turn off deletes cloud backup.
- [ ] Without internet, every non-backup feature works.
- [ ] Debug and release: all tests, size budgets and lint green.
- [ ] Privacy policy, store listing and Data safety notes updated.

START NOW: create docs/UPGRADE_PLAN.md, update AGENTS.md and PROGRESS.md, then do Phase U1 completely, run the quality gate, report, and STOP.
