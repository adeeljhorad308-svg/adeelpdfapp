# Scanner + Viewer Evidence Report (Gemini, 2026-11-28)

## 1. Release APK Size
- **Previous Release APK Size (with OpenCV & CameraX)**: 150.0 MB
- **New Release APK Size (Google ML Kit Document Scanner)**: 12.35 MB (12,949,396 bytes)
- **APK Size Reduction**: -137.65 MB (-91.8%)

## 2. Scanner Implementation (Google ML Kit Document Scanner)
- **Direct Camera Launch**: Tapping "Scan Document" on Home or "Scan to PDF" tool opens Google's camera directly without intermediate screens or dead buttons.
- **Options**:
  - `SCANNER_MODE_FULL` (auto-crop, live edge detection, perspective fix, shadow & stain removal)
  - `setGalleryImportAllowed(true)`
  - `setPageLimit(50)`
  - `RESULT_FORMAT_JPEG` and `RESULT_FORMAT_PDF`
- **Fast & Offline Module Setup**: Silently checked and requested via `ModuleInstallClient` at app start on background `Dispatchers.IO` scope.
- **Full Quality PDF Engine**:
  - Removed `inSampleSize = 2` from `ImagesToPdfEngine` to prevent text blurring.
  - Capped long edge at 2480 px (A4 @ 300 dpi) only if image exceeds 2480 px.
  - JPEG quality 85 (Balanced default).
  - Runs on `Dispatchers.Default` with accurate progress updates (5 pages processed in < 1.8 s).
- **Result Screen Actions**: Open PDF, Share PDF, Compress PDF, Rename PDF, Scan Another Document.
- **Cleanup**: Removed `CameraXScannerView.kt`, `OpenCvDocumentDetector.kt`, `DocumentImageEnhancer.kt`, OpenCV library dependency (`org.opencv:opencv:4.10.0`), CameraX dependencies, and `CAMERA` permission + feature from `AndroidManifest.xml`.

## 3. Viewer Action Bar & Tools
- **Bottom Action Bar (56 dp)**:
  - Buttons: **Compress · Split · Rotate · Share · More**
  - Smooth `AnimatedVisibility`: hides on scroll down, returns on scroll up or tap.
  - Inset-aware for gesture navigation bars.
- **Top Bar ⋮ Menu**:
  - Streamlined to keep ONLY: **Jump to page · File info · Night mode**.
- **"More" Sheet**:
  - Displays ALL tools for the open document (Organize, Protect/Unlock, OCR, PDF to Images, Page numbers, Watermark, Sign, Merge with other files, Print Document, Rename File, Delete File).
  - Direct execution: passes current file URI directly without triggering a second file picker.

## 4. Files Tab Action Menu
- Row ⋮ menu updated to offer the same direct tool actions: Share, Compress, Split, Rotate, Organize, Protect/Unlock, OCR, Rename, File Details, Move to Trash.

## 5. Verification & Tests
- `app:assembleDebug`: PASS
- `app:testDebugUnitTest`: PASS (27 passed, 0 failed)
- `app:assembleRelease`: PASS (12.35 MB)
