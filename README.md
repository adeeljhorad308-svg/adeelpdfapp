# Adeel PDF

A free PDF toolkit for Android that works on the phone itself. Sixteen tools (merge, split, compress, scan, sign, convert and more) with no ads and no subscription. PDF files are never uploaded anywhere.

Published by **Adeel IT Solution**. Package: `com.adeelitsolution.adeelpdf` (namespace `com.adeelit.pdf`), version 1.1.0 (code 2), Android 8.0+ (minSdk 26, target 36).

## What it does

| Group | Tools |
|---|---|
| Edit pages | Merge PDF, Split PDF, Rotate PDF, Organize Pages |
| Convert | Scan to PDF, Images to PDF, PDF to Images, PDF to Word, Extract Text (OCR) |
| Protect and sign | Protect PDF, Unlock PDF, Sign PDF, Watermark PDF |
| Improve | Compress PDF, Page Numbers |
| Read | PDF Viewer (zoom, text search, jump to page) |

Around the tools: a **Files** tab (everything the app saved, with filters), **Recently Deleted** (trash, 30 days), an optional app lock, light and dark theme, and a scan shortcut widget.

A step-by-step description of every tool is in the [User Guide](docs/USER_GUIDE.md).

## Privacy in one paragraph

All PDF work runs on the device. Guests use every tool fully offline and nothing leaves the phone. Students who sign in with a university account (default domain `student.uol.edu.pk`) get an automatic backup of the **file list and a few settings** to Cloud Firestore: file name, tool, page count, size and dates. PDF contents, images and passwords are never uploaded. Details: [Cloud backup](docs/CLOUD_BACKUP.md), [Data safety](docs/DATA_SAFETY.md), [Privacy policy](docs/PRIVACY_POLICY.md).

## Quick start

Requirements: JDK 17 or newer, Android SDK 36, an Android device or emulator (API 26+).

```powershell
.\gradlew.bat assembleDebug          # debug APK
.\gradlew.bat testDebugUnitTest      # unit tests
.\gradlew.bat connectedDebugAndroidTest   # instrumented tests (device needed)
```

The app also needs a Firebase `google-services.json` in `app/` for sign-in and backup. It is **not** in the repository. Without it the build fails; see [Developer Guide](docs/DEVELOPER_GUIDE.md#firebase-setup).

If the project sits in a OneDrive folder, plain Gradle can fail on file locks. See [Building outside OneDrive](docs/DEVELOPER_GUIDE.md#building-outside-onedrive).

## Project layout

```
app/src/main/java/com/adeelit/pdf/
  core/        designsystem, common, files, pdf (one engine per tool), scan, security, work (job runner)
  data/        Room database, repositories, DataStore preferences, cloud sync
  domain/      models (ToolType, ToolCatalog, AppError) and repository interfaces
  feature/     one package per screen group: home, files, settings, scan, merge, split, ...
  navigation/  type-safe routes
  di/          Hilt modules
  widget/      scan shortcut widget
app/src/test/          unit tests (JVM)
app/src/androidTest/   instrumented tests (device)
docs/                  project documentation
firestore.rules        Firestore security rules (deployed by the owner)
firestore-tests/       rules tests
```

More detail: [Architecture](docs/ARCHITECTURE.md).

## Documentation index

| Document | For |
|---|---|
| [User Guide](docs/USER_GUIDE.md) | Using every tool, files, trash, backup, settings |
| [Architecture](docs/ARCHITECTURE.md) | Layers, job pipeline, scanner, storage, errors |
| [Developer Guide](docs/DEVELOPER_GUIDE.md) | Build, test, add a tool, release, rules |
| [Cloud backup](docs/CLOUD_BACKUP.md) | What is stored, sync algorithm, Firestore rules |
| [Data safety](docs/DATA_SAFETY.md) | Play Console data safety answers, permissions |
| [Privacy policy](docs/PRIVACY_POLICY.md), [Terms](docs/TERMS_OF_SERVICE.md) | Legal text shown in the app |
| [Release checklist](docs/RELEASE_CHECKLIST.md), [Release signing](docs/RELEASE_SIGNING.md) | Shipping a build |

`AGENTS.md` holds the engineering rules the code follows. `PROGRESS.md` and `CHANGELOG.md` record history.

## Technology

Kotlin 2.1, Jetpack Compose with Material 3, Navigation Compose (type-safe routes), Hilt, Coroutines and Flow, Room, DataStore, WorkManager, Coil 3, CameraX, PDFBox-Android (Apache 2.0) for editing, `PdfRenderer` for display, ML Kit text recognition and the optional ML Kit document scanner, Firebase Auth, Firestore, Crashlytics and Analytics. Versions are in `gradle/libs.versions.toml`.

## Publisher

Adeel IT Solution. Founder: Muhammad Adeel. adeelitsolution@gmail.com. Al-Kabir Town, Phase 2, Main Raiwind Road, Lahore, Pakistan.
