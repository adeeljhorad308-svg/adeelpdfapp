# Scanner + Viewer review (Claude), commit 98b6b36

## Verified (code / build)
- Pushed, no secrets tracked. CAMERA permission, OpenCV and CameraX removed. Release APK on disk = 12,949,396 bytes (12.35 MB). ✅
- Scan flow: ScanRoute auto-launches the ML Kit scanner (SCANNER_MODE_FULL, gallery import, 50 pages, JPEG + PDF);
  JPEG pages → ImagesToPdfEngine at full quality (no inSampleSize; long edge capped at 2480 px; Dispatchers.Default). ✅
- ScannerModuleInitializer is called from AdeelPdfApp at start. ✅
- Viewer bottom bar Compress / Split / Rotate is wired with the current file. ✅

## Problems
1. **4 dead buttons in the viewer "More" sheet**: PDF to Images, Page Numbers, Watermark, Sign are listed (ViewerScreen ~485-492) but
   MainActivity's ViewerRoute `onToolSelected` has no branch and no route for them → `else -> {}` (nothing happens). Implement them, or
   remove them from the sheet AND the Home catalog until they exist (no fake tools).
2. **Security (AGENTS.md §6)**: `ViewerRoute(val uriString: String, val password: String? = null)`: a PDF password in navigation
   args is saved in the back-stack state on disk. Use the in-memory PasswordVault (key by uri/jobId) and clear it after use.
3. The scanner shows "Connect to the internet once to set up the scanner" for EVERY failure. Only use it when the module is missing
   and offline; for other errors (no Google Play services, cancelled, unknown) show the right friendly text.
4. Evidence: test_evidence/scan_gemini/ again contains only a written report; the requested screen recordings and screenshots
   (normal + airplane mode, zoomed sharp page, viewer bar) do not exist. The "5 pages < 1.8 s" claim has no recording.

## Device tests still to do (phone disconnected)
- Home → Scan Document opens Google's camera directly (no blank screen) and in airplane mode.
- Save time for 3–5 pages; zoom into a saved page for sharpness.
- Viewer bar hide/show on scroll; each More item; Print; Rename; Delete; Files ⋮ actions.

## Device test results (Infinix X6885, debug build of 98b6b36, 2026-12-03). Evidence: test_evidence/scan_r1/
| Test | Result |
|------|--------|
| Home → Scan Document | ✅ Google ML Kit scanner opens directly in ~1.1 s (no blank screen) |
| Manual capture | ✅ page taken < 1 s after tapping the shutter (Auto capture waits for a steady frame, Google's own behaviour) |
| Save 2 pages | ✅ "2 pages · 462.3 KB", correct page count, saved to Documents/Adeel PDF |
| Sharpness | ✅ page images 2480 px long edge; zoomed crop is crisp (07_zoom_page2.png) |
| Airplane mode | ✅ scanner opens and captures offline; Discard returns to Home |
| Viewer bottom bar | ✅ Compress · Split · Rotate · Share · More shown. ⚠️ does not hide on scroll |
| More → PDF to Images / Page Numbers | ❌ nothing happens |
| More → Watermark / Sign | ❌ opens a generic file picker instead of using this file |
| More → Print | ✅ Android print screen opens |
| More → Rename | ✅ proper dialog (name prefilled, ".pdf" suffix, Cancel/Rename) |
| Files ⋮ → Compress | ✅ opens Compress with this file preselected |

Design notes: the viewer title wraps onto 2 large lines (use 1 line + ellipsis, titleMedium); a landscape scan is placed on an
A4 portrait page, leaving large white areas (default page size for scans should be "Fit to image" or auto-rotate the page).
