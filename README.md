# Adeel PDF — 100% Offline PDF Toolkit

Adeel PDF is a production-grade, Google Play-ready, 100% offline PDF toolkit for Android, published by **Adeel IT Solution**. All file processing takes place entirely on your device. Your files never leave your phone.

---

## Features
- **Rotate PDF**: Rotate pages 90°, 180°, or 270°.
- **Merge PDF**: Combine up to 50 PDF files into one.
- **Split PDF**: Extract page ranges or split into individual pages.
- **Compress PDF**: Reduce file size with smart image re-encoding.
- **Images to PDF**: Convert photos (JPG, PNG, HEIC) into PDF.
- **Scan to PDF**: On-device document scanner powered by ML Kit.
- **PDF to Images**: Extract pages as high quality images.
- **Organize Pages**: Reorder, rotate, duplicate, or delete pages with drag & drop.
- **Protect & Unlock**: Encrypt PDFs with AES-256 passwords or remove protection.
- **Watermark & Page Numbers**: Add custom text/image watermarks or customizable page numbering.
- **Sign PDF**: Draw, type, or import encrypted signatures.
- **Extract Text (OCR)**: On-device text recognition for scanned documents.
- **PDF Viewer**: Smooth rendering, zoom, and text search.

---

## Tech Stack
- **Kotlin** (latest stable), **Gradle Kotlin DSL**, Version Catalog.
- **Jetpack Compose**, Material 3, Navigation Compose with type-safe routes.
- **Hilt** (KSP), Coroutines + Flow, Room, DataStore, WorkManager.
- **PDF Engine**: `pdfbox-android` (Apache 2.0) & `android.graphics.pdf.PdfRenderer`.
- **Image & ML**: Coil 3, ML Kit Document Scanner & Text Recognition v2.

---

## Company Details
- **Developer**: Adeel IT Solution
- **Founder**: Muhammad Adeel
- **Email**: adeelitsolution@gmail.com
- **Address**: Al-Kabir Town, Phase 2, Main Raiwind Road, Lahore, Pakistan
- **Tagline**: Build reliable software. Help businesses grow.

---

## Building and Running
1. Open project in **Android Studio (2024.2+)**.
2. Sync Gradle files (`./gradlew sync`).
3. Run `./gradlew assembleDebug` to build the debug APK.
4. Run unit tests via `./gradlew testDebugUnitTest`.
