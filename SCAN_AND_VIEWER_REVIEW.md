# Scanner + Open PDF review (Claude, device test on 2026-11-28, build deff686)

Evidence: test_evidence/scan/.

## Scanner: what the reviewer saw
- "Scan Document" opens the custom CameraX screen. The camera now works (permission fixed).
- **All three top buttons are dead**: Close (X), the ML Kit scanner icon and Flash do nothing when tapped (no activity start in
  logcat, nothing on screen). Only the system Back key leaves the screen. The camera preview is probably drawn above/over the
  controls or eats the touches.
- **Blurry scans, root cause in code**: `ImagesToPdfEngine` decodes every page with `inSampleSize = 2` (half width, half height = 1/4
  of the pixels) before putting it in the PDF, after the camera image was already JPEG-compressed once (92) and enhanced on the full
  bitmap. Text becomes soft. The CameraX capture uses CAPTURE_MODE_MINIMIZE_LATENCY.
- The owner's experience: the earlier Google (ML Kit) scanner gave better, sharper results; the custom camera shakes and needs care.

## Decision (owner + reviewer): use Google's ML Kit Document Scanner as THE scanner
Why: Google's scanner already does live edge detection, auto-crop, perspective fix, enhance filters and (in FULL mode) shadow,
stain and finger removal; it needs **no CAMERA permission** (Play Store friendlier) and lets us **remove OpenCV**, which is why the
release APK is 150 MB.
- "Scan Document" (Home hero card) and the "Scan to PDF" tool open the ML Kit scanner DIRECTLY (no intermediate screen).
- Options: SCANNER_MODE_FULL, setGalleryImportAllowed(true), setPageLimit(50), RESULT_FORMAT_JPEG **and** RESULT_FORMAT_PDF.
- First open must be fast: at app start (after the first frame, background) check/install the scanner module with
  ModuleInstallClient so the first tap does not wait for a download; show a small "Preparing scanner…" only if it is still installing.
- Build our own PDF from the JPEG pages at FULL quality: no inSampleSize; cap the long edge at 2480 px (A4 at 300 dpi) only if larger;
  JPEG quality from the setting (Balanced 85 default, High 92); page size A4 / Fit; work on Dispatchers.Default with real progress.
  Target: 5 pages saved in < 2 s on this phone. Page count saved correctly.
- After saving → Result screen (Open, Share, Compress, Rename chips).
- OFFLINE: after the scanner module is on the phone, ML Kit scans fully offline. Download/install the module silently in the
  background at app start (needs internet once), so Scan always opens Google's camera directly. No extra "Take photo" screen.
  Only if the module is truly missing with no internet: a short snackbar "Connect to the internet once to set up the scanner".
- Delete the CameraX scanner, OpenCvDocumentDetector, DocumentImageEnhancer (unless used elsewhere), the OpenCV dependency and the
  CAMERA permission + its rationale screens. Report the new release APK size.

## Open PDF: what the reviewer saw
- Open PDF → Viewer. The tools for the file exist but are hidden two levels deep: ⋮ → Tools → bottom sheet
  (Rotate, Compress, Split, Protect, OCR). Most users will never find them.

## Fix: make every action one tap away
- Viewer gets a bottom action bar (56 dp, icons + labels): **Compress · Split · Rotate · Share · More**.
  "More" opens a sheet with ALL tools that accept this file (Organize, Protect/Unlock (whichever applies), OCR, PDF to Images,
  Page numbers, Watermark, Sign, Merge with other files, Print, Rename, Delete).
- Tools started from the viewer receive the file directly (no second file picker).
- Home "Open PDF": after picking, open the Viewer with that bar. Files tab rows get the same actions in their ⋮ menu.
- Hide the bar while scrolling down, show it on scroll up / tap; respect the navigation-bar inset.
