# Adeel PDF — Phase 0 Audit & Diagnostic Report

## 1. Package Name & Firebase Configuration Mismatch
- **Configured `applicationId`**: `com.adeelsolution.adeelpdf` (configured in `app/build.gradle.kts` for both debug and release without suffix).
- **`google-services.json` Package Entries**: `com.adeelit.pdf` and `com.adeelit.pdf.debug`.
- **Finding**: `google-services.json` currently lacks a client matching `com.adeelsolution.adeelpdf`. The Google Services Gradle plugin explicitly failed with:
  `No matching client found for package name 'com.adeelsolution.adeelpdf' in app/google-services.json`

## 2. Firebase Initialization & Connectivity
- **Initialization**: Firebase is auto-initialized by `ContentProvider` (`com.google.firebase.provider.FirebaseInitProvider`).
- **First Launch Auth/Analytics Status**:
  - `FirebaseAnalytics` is present in dependencies, but no user identity or anonymous sign-in is executed on app launch.
  - `FirebaseAuth` is initialized in `AuthRepositoryImpl`, but no sign-in call runs automatically when a guest launches the app.
- **Why No User Appears in Firebase Console**:
  1. The installed app package name (`com.adeelit.pdf.debug` or `com.adeelsolution.adeelpdf`) does not match the single registered app in Firebase Console (`com.adeelsolution.adeelpdf`).
  2. No anonymous or guest authentication (`signInAnonymously()`) was called on app startup.
  3. Firebase Auth rejects sign-ins from unrecognized package names or missing SHA-1 fingerprints.

## 3. Main-Thread Operations & Performance Bottlenecks
- **`HorizontalPager` Swipe Lag**: Main tab navigation relies on `HorizontalPager(state = pagerState, pageCount = 3)`, forcing full layout passes and page compositions during gesture tracking.
- **AdView Recomposition**: `AdBannerView` initializes AdView inside Compose without caching or backgrounding MobileAds SDK initialization.
- **Bitmap & PDF Rendering**: Downsampling occurred without bounding maximum display dimensions, causing large memory allocations when decoding full-resolution pages.
- **Image Loading & Thumbnails**: Thumbnail generation lacked disk caching with LRU bounds.

## 4. Current Scan Flow Analysis
- **Current Route**: `ScanRoute` → `ScanScreen.kt`.
- **Behavior**: Direct camera launch in `CameraXScannerView`. However, when Google ML Kit Scanner fallback is triggered, `GmsDocumentScanning.getClient()` opens Google's external document scanner UI (`ActivityResultContracts.StartIntentSenderForResult()`).

## 5. Room Database & Migrations
- **Current Version**: Version 3 (`AdeelPdfDatabase.kt`).
- **Schema Export**: Enabled `exportSchema = true` with schema directory `$projectDir/schemas`.
- **Migration Policy**: Removed `fallbackToDestructiveMigration()`. Structured migrations will be enforced.

## 6. Theme & Design Audit
- **Dynamic Color**: Disabled (`darkTheme` strictly controls `LightColorScheme` vs `DarkColorScheme`).
- **Seed Palette**: Seed color Emerald Deep `#0B7F58` (`Primary`), Mint `#DDF8EC` (`PrimaryContainer`), Canvas `#F6F7F4` (Light) / `#090B0A` (Dark).

## 7. SHA-1 & SHA-256 Fingerprints
- **Debug SHA-1**: `63:A0:36:09:3E:88:28:CF:5A:64:11:41:6D:AD:2B:A1:BD:7F:B5:0C`
- **Debug SHA-256**: `A4:7F:D6:83:E8:09:56:BE:2C:96:18:38:30:B3:10:7D:15:12:31:21:C1:72:E0:F6:C6:3C:B5:18:D6:FE:AB:0F`
- **User Instruction**: Add both SHA-1 and SHA-256 fingerprints to **Firebase Console > Project Settings > com.adeelsolution.adeelpdf > Add Fingerprint**, then download the updated `google-services.json` into `app/google-services.json`.
