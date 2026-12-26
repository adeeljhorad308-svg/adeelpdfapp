# Developer Guide

## Requirements

| Item | Version |
|---|---|
| JDK | 17 or newer (the project targets Java 17) |
| Android SDK | compileSdk 36, platform tools (for `adb`) |
| Gradle | wrapper (`gradlew`), Android Gradle Plugin 8.8.2, Kotlin 2.1.0 |
| Device | Android 8.0+ (API 26+). A real phone is best for the scanner and camera |

Versions live in `gradle/libs.versions.toml`. Rules in `AGENTS.md` still apply: no iText, MuPDF or other AGPL/GPL libraries, no `material-icons-extended`, no `androidx.security-crypto`, no storage permissions, no ads.

## Firebase setup

The app needs a Firebase project for sign-in, backup and crash reports. The config file is secret-ish and is **git-ignored**:

1. In the Firebase console create an Android app with package name `com.adeelitsolution.adeelpdf`.
2. Download `google-services.json` and put it in `app/`. Never commit it (it is in `.gitignore`; the repository is public).
3. Enable sign-in providers: **Google** and **Email/Password**. The Google web client ID (`default_web_client_id`) is generated from `google-services.json` by the Google Services plugin; nothing to paste in `strings.xml`.
4. Add the debug and release SHA-1 and SHA-256 fingerprints to the app. Run `.\scripts\print_sha.ps1` to print them.
5. Remote Config: add `allowed_email_domains` (default `student.uol.edu.pk`).
6. Create a Firestore database (Spark plan) and deploy [`firestore.rules`](../firestore.rules).
7. App Check: release builds install the Play Integrity provider and debug builds the debug provider (`AppCheckInstaller` in the `release` and `debug` source sets). Do not turn on enforcement in the console until Play Integrity is set up for the published app.

Notes: see also [FIREBASE_SETUP_CHECKLIST.md](FIREBASE_SETUP_CHECKLIST.md) and [CLOUD_BACKUP.md](CLOUD_BACKUP.md). `docs/BACKUP_SETUP.md` is an old Google Drive plan and is no longer used.

## Build and run

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug              # to a connected device
.\gradlew.bat testDebugUnitTest         # JVM unit tests
.\gradlew.bat lint
.\gradlew.bat assembleRelease           # needs keystore.properties, else unsigned
```

The debug APK is written to `app/build/outputs/apk/debug/`.

### Building outside OneDrive

If the repository is inside a OneDrive folder, Gradle can fail because OneDrive locks files in `build/`. Either move the project out of OneDrive, or send the build output to another folder with an init script and pass it with `-I`:

```groovy
// offbuild.gradle  (keep it outside the repository)
allprojects { layout.buildDirectory.set(file("C:/adeel_build/" + project.name)) }
```

```powershell
.\gradlew.bat -I C:\path\to\offbuild.gradle assembleDebug
```

The APK is then in `C:\adeel_build\app\outputs\apk\debug\`.

## Tests

| Kind | Location | Run |
|---|---|---|
| Unit tests (JUnit, MockK, Turbine, Truth) | `app/src/test` | `testDebugUnitTest` |
| Instrumented tests | `app/src/androidTest` | `connectedDebugAndroidTest` |
| Firestore rules tests | `firestore-tests/rules.test.js` | needs Node and the Firebase emulator |

What the unit tests cover: page-range parsing and selection, file naming and availability, scanner detection and enhancement, Word writer (paragraphs, tables, figures), cloud sync planning, trash deletion, tool catalog, error mapping, app lock state, navigation routes, and view-model logic.

Instrumented tests include: running every tool on real PDFs (`AllToolsRealPdfTest`), compression accuracy, the scan pipeline, database migrations (`MigrationTest`), app lock UI, viewer scrolling and the read-only cloud probe (`CloudBackupProbeTest`).

Run one instrumented class on a connected phone:

```powershell
adb shell am instrument -w -e class com.adeelit.pdf.AllToolsRealPdfTest com.adeelitsolution.adeelpdf.test/androidx.test.runner.AndroidJUnitRunner
```

Before a release also check: light and dark theme, a 500-page PDF on a low-memory device (no out-of-memory), a password-protected PDF with right and wrong passwords, a zero-byte file, and a non-PDF renamed to `.pdf`. The output size rule in [ARCHITECTURE.md](ARCHITECTURE.md#output-size-rule) must hold.

## Adding a new tool

1. **Type and catalog.** Add a value to `ToolType` and an entry to `ToolCatalog` (title, subtitle, icon, category, search keywords). `ToolCatalogTest` checks the catalog.
2. **Params and engine.** Add `core/pdf/params/XParams.kt` and `core/pdf/engine/XEngine.kt` implementing `PdfEngine<XParams>`. Open documents with `MemoryUsageSetting.setupTempFileOnly()` and close them with `use {}`. Report progress 0 to 100. Throw an `AppError` for known failures.
3. **Runner.** Register the engine in `PdfJobRunner` so it runs as a cancellable job and writes the result through `OutputSaver`.
4. **Screen.** Add `feature/x/XScreen.kt`, `XViewModel.kt`, `XUiState.kt`. Use only components from `core/designsystem`. UI state is immutable; one-time events go through a `Channel`.
5. **Navigation.** Add a `@Serializable` route to `navigation/NavRoutes.kt` and a destination in the nav graph. Update `NavRoutesTest`.
6. **Text and icon.** Strings go in `strings.xml` (English only, with plurals). Use a vector drawable named `ic_sym_*`.
7. **Tests.** Add a unit test for the engine and view model, and cover the tool in `AllToolsRealPdfTest`.

## Code rules (short)

- No `!!`, no `GlobalScope`, no blocking the main thread. Disk and PDF work only on IO or Default dispatchers.
- Never log passwords, file names, paths or content. Timber is debug only.
- Never put passwords in Intents, navigation arguments or WorkManager data. Use `PasswordVault`.
- Never overwrite the user's original file. Never request `READ/WRITE_EXTERNAL_STORAGE` or `MANAGE_EXTERNAL_STORAGE`.
- Content streams are written compressed. Photos are encoded as JPEG, never lossless.
- All components are `exported=false` except `MainActivity`. No cleartext traffic.
- Brand: no gradients, glass effects or extra accent colors. White text on `#0F9F6E` is not allowed below 19 sp bold. Touch targets are 48 dp.

The complete list is in `AGENTS.md`.

## Release

1. Create `keystore.properties` in the repository root (git-ignored) with `storeFile`, `storePassword`, `keyAlias`, `keyPassword`. If it is missing the release build is unsigned and a warning is printed. See [RELEASE_SIGNING.md](RELEASE_SIGNING.md).
2. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
3. Build `assembleRelease` (or a bundle). R8 full mode and resource shrinking are on; the keep rules for PDFBox-Android are in `proguard-rules.pro`. **Always test the release build** on a device, because PDFBox uses reflection.
4. Every native library must be 16 KB page-size aligned.
5. Update [DATA_SAFETY.md](DATA_SAFETY.md) if the app collects anything new, and keep it equal to the in-app text (`LegalContent.kt`) and [PRIVACY_POLICY.md](PRIVACY_POLICY.md).
6. Go through [RELEASE_CHECKLIST.md](RELEASE_CHECKLIST.md) and [PLAY_STORE_UPLOAD.md](PLAY_STORE_UPLOAD.md).

## Repository hygiene

The repository is public. Never commit `google-services.json`, keystores, `keystore.properties`, test evidence or Firebase console audits (all are in `.gitignore`). Commit messages describe the change in one line plus a short body.

## Troubleshooting

| Problem | Fix |
|---|---|
| Build fails with a missing `google-services.json` | Add your own Firebase config to `app/` |
| Build fails on locked files inside OneDrive | Build outside OneDrive (above) |
| `adb devices` shows nothing | `adb kill-server` then `adb start-server`, check the USB mode and that debugging is allowed |
| Backup says "Retrying" | See the troubleshooting table in [CLOUD_BACKUP.md](CLOUD_BACKUP.md) |
| Release build crashes but debug works | Missing R8 keep rule (PDFBox, FontBox reflection) |
