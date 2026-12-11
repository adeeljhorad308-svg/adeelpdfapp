# Implementation Plan - Phase 1: Tool Bug Fixes & Polish

This plan addresses the Phase 1 bug fixes requested by the reviewer: Sign clipping, OCR ML Kit fallback & `.txt` naming, PDF to Images multi-page Pictures/Adeel PDF export, Unlock dialog & spinner fixes, Images to PDF file name display, output extension naming bug family (`.txt.pdf` / `.jpg.pdf`), and auth persistence.

## User Review Required

> [!IMPORTANT]
> Please review the proposed changes for Phase 1 below. Once approved, we will execute Phase 1 and test them on the phone before moving to Phase 2/3.

## Proposed Changes

### Core Engines & Output Naming
#### [MODIFY] [OutputSaver.kt](file:///C:/Users/user/OneDrive/Desktop/pdf%20app/app/src/main/java/com/adeelit/pdf/core/files/OutputSaver.kt)
- Fix output filename generator/saver to respect the target file extension (e.g., `.txt`, `.jpg`, `.zip`) rather than forcing `.pdf` (fixing `.txt.pdf` and `.jpg.pdf`).

#### [MODIFY] [SignEngine.kt](file:///C:/Users/user/OneDrive/Desktop/pdf%20app/app/src/main/java/com/adeelit/pdf/core/pdf/engine/SignEngine.kt)
- Adjust signature drawing matrix, scaling, and bounding box calculations to prevent clipping at bottom and right.

#### [MODIFY] [OcrEngine.kt](file:///C:/Users/user/OneDrive/Desktop/pdf%20app/app/src/main/java/com/adeelit/pdf/core/pdf/engine/OcrEngine.kt)
- Integrate ML Kit Text Recognition v2 (bundled Latin) over `PdfRenderer` page bitmaps when the PDF text layer is empty.
- Ensure output is saved as `.txt` with friendly message when no text is found, avoiding 1-byte outputs and `.txt.pdf` naming.

#### [MODIFY] [PdfToImagesEngine.kt](file:///C:/Users/user/OneDrive/Desktop/pdf%20app/app/src/main/java/com/adeelit/pdf/core/pdf/engine/PdfToImagesEngine.kt)
- Render all pages to bitmaps and write one JPEG per page to `Pictures/Adeel PDF/` via MediaStore with `.jpg` extension (or ZIP when multi-page).

#### [MODIFY] [UnlockViewModel.kt](file:///C:/Users/user/OneDrive/Desktop/pdf%20app/app/src/main/java/com/adeelit/pdf/feature/unlock/UnlockViewModel.kt) & [UnlockScreen.kt](file:///C:/Users/user/OneDrive/Desktop/pdf%20app/app/src/main/java/com/adeelit/pdf/feature/unlock/UnlockScreen.kt)
- Fix wrong password dialog path endless spinner, fix repeating sentence in dialog, ensure dialog title is "Enter password", and fix card showing "Protected PDF - 0 B".

#### [MODIFY] [ImagesToPdfScreen.kt](file:///C:/Users/user/OneDrive/Desktop/pdf%20app/app/src/main/java/com/adeelit/pdf/feature/imagesepdf/ImagesToPdfScreen.kt) & ViewModels
- Fix image selection rows showing numeric IDs (`56543`) instead of actual file names.

#### [MODIFY] [AuthRepositoryImpl.kt](file:///C:/Users/user/OneDrive/Desktop/pdf%20app/app/src/main/java/com/adeelit/pdf/data/repository/AuthRepositoryImpl.kt)
- Ensure sign-in state and user profile persist correctly across process death / force-stop.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:testDebugUnitTest` to ensure all unit tests pass.

### Manual Verification
- Deploy debug build to Infinix X6885 (`./gradlew :app:assembleDebug`) and test Sign, OCR, PDF to Images, Unlock, and Images to PDF via UI.
