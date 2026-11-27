# Adeel PDF — Complete Tech Stack, Architecture & Implementation Report

> [!NOTE]
> This comprehensive technical report documents the complete technology stack, clean architecture patterns, third-party library integrations, storage pipelines, and active module states for **Adeel PDF** by Adeel IT Solution.

---

## 1. Core Technology Stack & Architecture

- **Language & Build System:** Kotlin (latest stable), Gradle Kotlin DSL (`build.gradle.kts`), Version Catalogs (`libs.versions.toml`), `compileSdk 36`, `targetSdk 36`, `minSdk 26`, Java 17.
- **UI Toolkit:** Jetpack Compose + Material 3 (Emerald Deep theme `#0B7F58`, custom design system components).
- **Architecture Pattern:** MVVM (Model-View-ViewModel) with Clean Architecture layering:
  - `ui / feature/*` (Composable screens, ViewModels, UI states)
  - `domain/*` (Use cases, domain models, tool catalogs)
  - `data/*` (Room database DAOs, entities, repositories)
  - `core/*` (PDF engines, work manager job runner, design system, file storage helpers)
- **Dependency Injection:** Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`, KSP).
- **Asynchronous Processing:** Kotlin Coroutines & Flows (`StateFlow`, `SharedFlow`, `Dispatchers.IO`).
- **Navigation:** Navigation Compose with type-safe routes (`kotlinx.serialization`).

---

## 2. Third-Party Libraries & Dependencies

| Library / Component | Version / Artifact | Purpose |
|---|---|---|
| **PDFBox-Android** | `com.tom-roush:pdfbox-android:2.0.27.0` | On-device PDF editing, merging, splitting, compressing, rotating, watermarking, signing, and text extraction. |
| **Android PdfRenderer** | `android.graphics.pdf.PdfRenderer` | High-performance hardware-accelerated PDF page rendering & bitmap thumbnail generation. |
| **ML Kit Document Scanner** | `com.google.android.gms:play-services-mlkit-document-scanner:16.0.0-beta1` | CamScanner-like camera document scanning, edge detection, cropping, and instant PDF generation (`SCANNER_MODE_BASE_WITH_FILTER`). |
| **ML Kit Text Recognition v2** | Bundled Latin model | On-device Optical Character Recognition (OCR) for extracting text from scanned or image-based PDFs. |
| **Coil 3** | `io.coil-kt.coil3:coil-compose` | Asynchronous image loading and thumbnail caching. |
| **Google Mobile Ads (AdMob)** | `com.google.android.gms:play-services-ads:23.6.0` | Adaptive banner ads (`AdView`) integrated at the bottom of Home and Result screens. |
| **Room Database** | `androidx.room:room-runtime:2.6.1` (v3 schema) | Local persistence for Recent History (`PdfHistoryDao`) and Recently Deleted Trash (`TrashDao`). |
| **DataStore Preferences** | `androidx.datastore:datastore-preferences:1.1.2` | App theme, language, and user preference persistence. |
| **WorkManager + Hilt** | `androidx.work:work-runtime-ktx:2.10.0` | Long-running background job execution with foreground notification support. |
| **Core SplashScreen** | `androidx.core:core-splashscreen:1.0.1` | Native Android splash screen API integration. |

---

## 3. File Storage & Sharing Pipeline

- **Picker & Access:** Storage Access Framework (`ActivityResultContracts.GetContent()`) and Photo Picker. Zero external storage permissions requested (`READ/WRITE_EXTERNAL_STORAGE` strictly avoided).
- **Caching & Processing:** Inputs copied to `cacheDir/work/<jobId>/` during processing; cleaned up automatically. Stale cache older than 24 hours cleared on app start.
- **Export to MediaStore:** Saved via `OutputSaver` directly into `Documents/Adeel PDF/` on Android 10+ (API 29+) and legacy public storage on API 26-28.
- **File Sharing:** Secure sharing via `FileProvider` (`${applicationId}.fileprovider`) with `FLAG_GRANT_READ_URI_PERMISSION`, `ClipData.newRawUri(...)`, and explicit `context.grantUriPermission(...)` to ensure WhatsApp and external apps receive valid, uncorrupted PDF streams.
- **Incoming Intents:** `MainActivity` handles `ACTION_VIEW`, `ACTION_SEND`, and `ACTION_SEND_MULTIPLE` intents from File Managers, Downloads, and WhatsApp, opening incoming PDFs instantly in `ViewerScreen`.

---

## 4. Complete Feature & Tool Matrix (14 Tools + Viewer)

1. **Merge PDF:** Combines up to 50 PDF files with drag-and-drop reordering.
2. **Split PDF:** Custom page ranges (`1-3, 5, 8-10`) or extract all pages.
3. **Compress PDF:** Light, Recommended, and Strong compression levels with `PdfOptimizer.cleanup`.
4. **Images to PDF:** Converts up to 200 images with quality presets.
5. **Scan to PDF:** ML Kit Document Scanner (`SCANNER_MODE_BASE_WITH_FILTER`) with edge detection and instant PDF generation.
6. **PDF to Images:** Converts PDF pages into standalone image files.
7. **Organize Pages:** Grid view to reorder, rotate individual pages, or delete unwanted pages.
8. **Rotate PDF:** Batch rotation across specified page ranges.
9. **Protect PDF:** AES encryption with user/owner passwords.
10. **Unlock PDF:** Password removal from encrypted PDFs.
11. **Watermark PDF:** Text/image watermarks with custom opacity, position, and rotation.
12. **Page Numbers:** Custom page numbering with position, format, and font size options.
13. **Sign PDF:** Cryptographically secure signature placement using encrypted Android Keystore AES-GCM key.
14. **Extract Text (OCR):** On-device text extraction via ML Kit.
15. **PDF Viewer:** Smooth page rendering, pinch-to-zoom, text search, night mode, jump-to-page, file info sheet.

---

## 5. Current System & Operational Status

- **Database Version:** Room DB version 3 (`AdeelPdfDatabase`) with `.fallbackToDestructiveMigration()`.
- **UI Layout:** Responsive 2-column `LazyVerticalGrid` tool catalog on `HomeScreen` with category filter chips and `HorizontalPager` for smooth 3-tab swiping (Tools, Files, Settings).
- **Files Management:** Full CRUD support (Search, Filter, Rename, Soft Delete to Trash with 5-second Undo Snackbar, File Info Bottom Sheet, and Trash Restore).
- **AdMob Ads:** Integrated live test ad adaptive banners (`AdView`) with proper lifecycle disposal (`adView.destroy()`).
- **Unit Tests:** 18 / 18 unit tests passing successfully (`0 failed`).
- **Release Build:** Clean debug and release APK generation (`app:assembleDebug`, `app:assembleRelease`).
