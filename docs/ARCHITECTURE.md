# Architecture

Adeel PDF is a single-Activity Compose app with MVVM and three layers: `ui` (feature packages), `domain` and `data`. All PDF work is done by small engine classes that run in a cancellable job runner.

```mermaid
graph TD
    UI[Feature screen - Compose] --> VM[Hilt ViewModel - immutable UiState]
    VM --> Runner[PdfJobRunner]
    Runner --> Engine[PdfEngine per tool]
    Engine --> PDFBox[PDFBox-Android / PdfRenderer / ML Kit]
    Runner --> Saver[OutputSaver - MediaStore]
    Runner --> Room[(Room - history, trash)]
    VM --> Prefs[(DataStore - settings)]
    Room --> Sync[SyncWorker + CloudSyncRepository]
    Sync --> FS[(Firestore - file list only)]
```

## Packages

| Package | Contents |
|---|---|
| `core/designsystem` | Theme (colors, type, spacing, motion) and shared components: `AdeelTopBar`, `ToolTile`, `PrimaryButton`, `FileCard`, `ProcessingScreen`, `ResultScreen`, `PasswordField`, dialogs, sheets and more |
| `core/common` | `AppConfig`, `PasswordVault`, file-name helpers, user-message mapping, in-app review helper |
| `core/files` | `OutputSaver` (MediaStore save), `ShareHelper` (FileProvider), `FileNameGenerator`, `PrintHelper`, availability checks |
| `core/pdf` | Page-range parsing, renderer manager, thumbnails, text search, and `engine/` with one engine per tool plus `params/` and `docx/` (Word writer) |
| `core/scan` | In-app scanner: camera controller, document detector, frame analyzer, image enhancer, PDF writer |
| `core/security` | `KeystoreHelper` (AES-GCM key in Android Keystore, used for saved signatures) |
| `core/work` | `PdfJobRunner`, `PdfJobWorker`, `JobNotifier`, `SyncWorker`, `AutoBackupScheduler` |
| `data` | Room database (`pdf_history`, trash, cloud deletions), repositories, `UserPreferencesRepository`, auth and cloud sync |
| `domain` | `ToolType`, `ToolCatalog`, `AppError`, job models, repository interfaces |
| `feature/<name>` | `XScreen.kt`, `XViewModel.kt`, `XUiState.kt` per screen group |
| `navigation` | `NavRoutes.kt`: `@Serializable` route objects and data classes |

Features: about, auth, compress, files (with trash), home, imagesepdf, merge, ocr, onboarding, organize, pagenumbers, pdftoimages, pdftoword, protect, rotate, scan, settings, sign, split, unlock, viewer, watermark.

## How a tool runs

1. **Select.** The user picks a PDF with the Storage Access Framework, or photos with the Photo Picker. The app never asks for storage permissions. Files can also arrive from other apps through VIEW, SEND and SEND_MULTIPLE intent filters.
2. **Copy.** The input is checked (type, `%PDF` header, not empty) and copied to `cacheDir/work/<jobId>/`.
3. **Process.** `PdfJobRunner` calls the tool's `PdfEngine<P>.process(params, onProgress)` on an IO dispatcher. Progress is 0 to 100 with a message. The job can be cancelled and survives rotation and backgrounding. Long jobs show a foreground notification.
4. **Save.** The output goes to `Documents/Adeel PDF/` through MediaStore (API 29+). On API 26-28 the user picks a folder once and it is remembered. The original file is never overwritten. Names follow `<original>_<tool>_<yyyyMMdd_HHmm>.pdf` with a collision suffix.
5. **Record.** A row is written to the `pdf_history` table. If the user is signed in, it is marked for backup.
6. **Result.** The result screen offers Open, Share (FileProvider URI), Save as, Rename, "continue with this file" and Home. The work folder is deleted after success, failure or cancel, and anything older than 24 hours is cleaned at app start.

```kotlin
interface PdfEngine<P> {
    suspend fun process(params: P, onProgress: (percent: Int, message: String) -> Unit): File
}
```

## Engines

| Tool | Engine notes |
|---|---|
| Merge, Split, Rotate, Organize | PDFBox page operations. Split modes: custom ranges, every N pages, select pages. Rotate: 90, 180 or 270, for all, even, odd or custom pages |
| Compress | Re-encodes images at a chosen DPI and JPEG quality. Levels: Light, Recommended, Strong (and Extreme, which rasterizes pages). The estimated size shown before saving is measured, not guessed |
| Images to PDF | JPEG-encoded images in a PDF, in the chosen order, up to 200 images |
| PDF to Images | Renders pages with `PdfRenderer` and saves them as pictures |
| Protect, Unlock | PDFBox encryption with a 256-bit key. Passwords stay in memory only |
| Watermark, Page Numbers, Sign | Content streams are appended compressed. Page numbers: six positions, four formats, start number. Saved signatures are encrypted with the Keystore key |
| Extract Text (OCR) | ML Kit text recognition (bundled Latin), on the device |
| PDF to Word | Builds a `.docx` with `docx/DocxWriter`: paragraphs, ruled tables, formatting, and figures kept as pictures |
| Scan to PDF | Own camera scanner (below). The ML Kit document scanner is available as "Use Google scanner instead" |
| Viewer | `PdfRenderer`, one per file guarded by a mutex, thumbnails cached in an `LruCache` |

### Output size rule

Merge, Split, Rotate, Organize, Protect, Unlock, Page Numbers, Watermark and Sign must not make a file larger than input x 1.05 + 50 KB. Scans in the default "Balanced" quality average at most 400 KB per page. Photos use JPEG, never lossless.

## Scanner

`core/scan` is a camera pipeline built on CameraX:

1. `ScanCameraController` shows the preview and takes the photo.
2. `FrameAnalyzer` and `DocumentDetector` find the page edges in live frames. When the page is steady the photo is taken by itself (Auto capture), or the user taps the shutter (Manual).
3. `ScanImageProcessor` and `ImageEnhancer` flatten the page and apply a filter: Original, Magic, Lighten, Grayscale or Black and White.
4. `ScanPdfWriter` writes the pages to one PDF. Quality presets are sized by `ScanQuality`.

The review screen lets the user retake, rotate, crop (drag corners, "Detect edges", "Full page"), adjust and add pages, up to 200. Modes: Document, Batch and ID card. Defaults (auto capture, quality, filter) are saved in DataStore and synced for signed-in users.

## Storage and data

| Store | What | Where |
|---|---|---|
| Room (version 7) | `pdf_history` (saved files), trash entries, cloud deletion tombstones | `AdeelPdfDatabase`, migrations 3 to 7 |
| DataStore | Theme, app lock, task alerts, scan defaults, sync bookkeeping | `UserPreferencesRepository` |
| MediaStore | The PDFs themselves | `Documents/Adeel PDF/` |
| Keystore | AES-GCM key for saved signatures | `KeystoreHelper` |
| Memory only | PDF passwords | `PasswordVault` (CharArray by job id, cleared after use) |

Trash: deleting a file moves it to Recently Deleted. After 30 days the entry always leaves the trash. Backup rules exclude cache, work files, trash and signatures.

## Errors

All tools return a typed result or an `AppError`: `PasswordRequired`, `WrongPassword`, `CorruptedFile`, `UnsupportedFile`, `FileTooLarge`, `NotEnoughStorage`, `OutOfMemory`, `Cancelled`, `Unknown`. Each maps to a plain English message with a next step through `UserMessageMapper`. Raw exception text is never shown, because it can contain paths. Free space (2x input) is checked before writing.

## Accounts and backup

Sign-in uses Firebase Auth with Google. The sign-in is accepted only when the email is verified and its domain is on the allowed list (Remote Config key `allowed_email_domains`, default `student.uol.edu.pk`). Guests skip sign-in and nothing leaves the phone. The backup design is in [CLOUD_BACKUP.md](CLOUD_BACKUP.md).

## Design system

Adeel IT Solution brand guidelines V3.0. Emerald Deep `#0B7F58` for filled buttons and links, Mint `#DDF8EC` containers, Canvas `#F6F7F4` background in light; Obsidian dark surfaces with Emerald `#0F9F6E` in dark. Dynamic color is off. Inter font. Cards have a 1 dp outline and a 16 dp radius, with no gradients. Icons are Material Symbols Rounded vector drawables (`ic_sym_*`). The logo is `ic_adeel_mark.xml` only. Screens use only components from `core/designsystem`.

## Security

- Components are not exported, except `MainActivity`.
- Cleartext network traffic is blocked.
- `FLAG_SECURE` is set only on password and signature screens.
- Logs (Timber) are debug only and never include file names, paths or content.
- R8 full mode and resource shrinking are on for release, with keep rules for PDFBox-Android (it uses reflection).
- No ads on any screen.
