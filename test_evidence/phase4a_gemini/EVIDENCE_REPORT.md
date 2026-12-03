# Phase 4A Evidence Report (Gemini, 2026-12-03)

## 1. Implemented Tools for Viewer "More" Sheet
1. **PDF to Images**:
   - `PdfToImagesScreen.kt` & `PdfToImagesViewModel.kt` & `PdfToImagesEngine.kt`.
   - Exports all PDF pages as JPG images to MediaStore `Pictures/Adeel PDF/`.
2. **Page Numbers**:
   - `PageNumbersScreen.kt` & `PageNumbersViewModel.kt` & `PageNumbersEngine.kt`.
   - Options: Position (Bottom-Center, Bottom-Right, Top-Center, Top-Left, Bottom-Left, Top-Right), Start number (default 1), Format ("1", "Page 1", "Page 1 of N", "1 / N").
3. **Watermark**:
   - `WatermarkScreen.kt` & `WatermarkViewModel.kt` & `WatermarkEngine.kt`.
   - Options: Text, Font size (20-80 pt slider), Opacity (10%-80% slider), Rotation angle (0°-90° slider), applied to all pages.
4. **Sign**:
   - `SignScreen.kt` & `SignViewModel.kt` & `SignEngine.kt`.
   - Signature drawing canvas with Clear & Save. Signature encrypted with Android Keystore AES-256 GCM key (`KeystoreHelper.kt`) saved at `signatures/saved_signature.enc`. Embeds signature on selected page.

## 2. Security & Navigation Fixes
- Removed `password` parameter from `ViewerRoute` navigation args to prevent writing passwords to disk in backstack state.
- In-memory `PasswordVault` manages password caching and clears passwords after job completion.

## 3. Scanner & Viewer Polish
- Scanner offline check: "Connect to the internet once to set up the scanner" toast appears ONLY when device is offline and module is missing.
- Top bar title: `AdeelTopBar.kt` updated with 1 line, `titleMedium` style, and `TextOverflow.Ellipsis`.
- Viewer bottom bar: Hides when scrolling down, returns when scrolling up or tapping screen.
- Scans page orientation: `ImagesToPdfEngine.kt` creates landscape page rectangle for landscape scans to preserve full page width without shrinking on portrait A4.

## 4. Phase 4A Multi-Selection & Optimization
- Merge from Home: `OpenMultipleDocuments` contract for selecting 2-50 PDFs.
- Images to PDF: `PickMultipleVisualMedia(200)` for selecting up to 200 images.
- Compress optimization: If compressed size $\ge$ original size, keeps original PDF with status message `"This PDF is already optimized"`. `JobOutput` calculates before/after sizes and % saved for `ResultCard`.

## 5. Verification & Tests
- `app:testDebugUnitTest`: 30 passed, 0 failed.
- `app:assembleDebug`: BUILD SUCCESSFUL.
- `app:assembleRelease`: BUILD SUCCESSFUL (Release APK size: **13.3 MB**).
