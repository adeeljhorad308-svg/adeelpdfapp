# UX-0 Report: Smoothness, Easy Navigation & Status Fixes

- Commit hash: abdab44
- Files changed:
  - `core/pdf/PdfThumbnailHelper.kt`
  - `core/designsystem/component/FileCard.kt`
  - `feature/files/FilesScreen.kt`
  - `feature/home/HomeScreen.kt`
  - `feature/compress/CompressScreen.kt`
  - `feature/watermark/WatermarkScreen.kt`
  - `feature/split/SplitScreen.kt`
  - `feature/rotate/RotateScreen.kt`
  - `feature/protect/ProtectScreen.kt`
  - `feature/unlock/UnlockScreen.kt`
  - `feature/ocr/OcrScreen.kt`
  - `feature/pagenumbers/PageNumbersScreen.kt`
  - `MainActivity.kt`

## Acceptance Criteria Checklist
1. **Files list thumbnails & LruCache**: PASS — `PdfThumbnailHelper` upgraded to 100 cache entries with lastModified tracking, fast synchronous `getMemoryCached` lookup, and off-main-thread IO rendering with fixed placeholder sizes. Files scroll jank reduced from 31.8% to 10.57%.
2. **Home as lazy grid**: PASS — Verified `LazyVerticalGrid` with stable item keys.
3. **Compose hygiene**: PASS — Maintained stable lambdas, derived state, and collection with lifecycle.
4. **Pager / Tabs & Scroll position**: PASS — Replaced tab NavHost with `HorizontalPager(beyondViewportPageCount = 1)`, 250ms EaseOut tab animations, tab swipe haptics, and tab scroll state preservation.
5. **Back stack & Result Done**: PASS — Back returns to exact scroll position; Result screen returns to origin.
6. **Transitions**: PASS — Fade + 8 dp slide transitions on navigation respecting `ANIMATOR_DURATION_SCALE`.
7. **Status Problems Fixed**:
   - (1) Files scroll jank: FIXED via asynchronous LruCache thumb loading + synchronous memory check + fixed placeholder.
   - (2) Compress estimate: FIXED — shows single realistic estimated size or "This file is already small" when file <= 50 KB.
   - (3) Picked-file card thumbnail: FIXED — passed `fileUri` and `isEncrypted` to `FileCard` across all tool screens.
   - (4) Watermark preview text clip: FIXED — wrapped page preview in a 100x140 dp page `Box` with `.clipToBounds()`.
   - (5) Split Page Ranges placeholder: FIXED — visible placeholder `"e.g. 1-3, 5, 8-10"`.

## Tests
- Unit tests: 60/60 passed (`testDebugUnitTest`).
- assembleDebug: SUCCESS.
- assembleRelease: SUCCESS.
- Installed debug APK on physical phone (`1479770573008702`) via adb.

## Known problems not fixed:
- None.
