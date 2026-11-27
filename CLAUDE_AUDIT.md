# Adeel PDF: Independent Audit (Claude, reviewer)

Date: 2026-11-27
Method: code inspection of `app/src/main`, debug build + unit tests (BUILD SUCCESSFUL),
and a device test on an Infinix X6885 (Android 15) running the installed build v1.1.0.
Screenshots are in `test_evidence/` (named NN_*.png).

## Device test results (2026-11-27)

| Test | Result | Evidence |
|------|--------|----------|
| Home screen | FAIL (design): "Scan Document" text is clipped at the bottom of the card; a recent scan shows "0 pages" | 01_home.png |
| Account avatar sheet | FAIL: shows only "Guest User / Signed in as Guest (Offline Mode)". No Sign in button, a dead end | 02_account_tap.png |
| Merge PDF | FAIL: picker is single-select; picking a file opens the **Viewer** instead of merging | 04-07_merge*.png |
| Images to PDF | FAIL: picker is single-select; result = "Cannot open PDF / Unsupported file format" | 10-12_img*.png |
| Scan to PDF | FAIL: camera preview is **black**. `CAMERA` permission is not declared in the manifest and never requested; logcat: `cannot open camera "0" without camera permission` | 13_scan_open.png |
| PDF to Images | FAIL: opens the Viewer only. Code shows the same for Watermark, Page Numbers and Sign (`MainActivity.kt:388`, the `else` branch) | 14-15_pdf2img*.png |
| Compress (Strong) | PASS: 1.7 MB → 1.0 MB. Design: the top bar overlaps the status bar (no insets); the chip "Strong (Smallest Size)" wraps onto 3 lines. Older files on the phone show compress making a file BIGGER (16.9 → 17.4 MB) | 16-17_compress*.png |
| Files tab | PARTIAL: names truncated to "Assign…"/"Scanne…" because the badge takes the width; no date, no thumbnail | 18_files.png |
| Restore Backup | FAIL (fake): tapping it instantly shows "Backup restored successfully" with no file chosen | 20_restore_tap.png |
| Local Backup | FAIL: "Backup created successfully (0 KB)"; the zip is 431 bytes in private `cache/backups`; the WAL is not included | 21_backup_tap.png |
| Google sign-in | FAIL (security): the chooser offers personal @gmail.com accounts; no student.uol.edu.pk restriction. (No account was selected during the test) | 22_google_signin.png |
| Scanner Mode row | FAIL: tapping it does nothing | — |
| Privacy Policy | FAIL: https://adeelit.com/privacy-policy → `ERR_NAME_NOT_RESOLVED` | 25_privacy.png |
| Settings content | FAIL (for university use): "Need custom software or a POS?" advert row; "Diagnostics (Debug Only)" shows the raw account id | 24_settings_bottom.png |
| Cold start (debug) | 1801 ms (`am start -W`) | — |
| Scroll jank (debug) | 7.15% janky frames, p90 27 ms | — |
| **Release build (R8, signed with the debug key)** | Cold start **758 / 712 / 760 ms**. Home scroll **0.76%** janky (p90 14 ms), tab switch **2.33%** (p90 15 ms), Settings scroll **1.69%**. → The lag the owner feels is mostly the DEBUG build. Judge speed only on release builds. | — |
| Release APK size | **150 MB**: OpenCV ships native libs for every ABI. Fix: ABI splits or an Android App Bundle (AAB) for Play, `abiFilters "arm64-v8a","armeabi-v7a"` for direct installs; target < 40 MB | app/build/outputs/apk/release |
| Fresh install (data cleared with the owner's OK) | PASS: Welcome appears, no Home flash seen. Cold start 1926 ms (debug). Copy is misleading: "100% On-Device & Private" (the app syncs to the cloud) and "zero shutter delay" (the camera does not work) | 26-28_*.png |
| Email sheet, Log In with empty fields | PASS: "Please enter email and password" | 30_login_empty.png |
| Email sheet, Create Account | FAIL: the **Sign Up button is off-screen** until the user drags the sheet up; with all fields empty, the error wrongly says "Password must be at least 8 characters"; no email format check; no show/hide password | 31-33_signup*.png |
| Continue as guest | PASS: lands on Home | 34_after_guest.png |
| Wrong password → rejected? | NOT RUN on the device: Claude does not type passwords into a live account backend. The code shows the sheet closes and `onboardingDone=true` is set whatever the result (`MainActivity.kt:154-158, 277-280`). The owner can confirm in 30 seconds: Welcome → email → any email + wrong password → the app opens Home anyway | — |

Verdict: **not ready for university or production use.** Gemini's FINAL_REPORT says
"all phases complete and verified". The code shows several features were never built,
and some are fake: the UI shows a success message without doing the work.

---

## P0: Fake or broken (must fix first)

| # | Problem | Where | What the user sees |
|---|---------|-------|--------------------|
| 1 | Login result is ignored. Email sign-in / sign-up / Google results are never checked, `onboardingDone=true` is set even on failure, and the dialog closes immediately. | `MainActivity.kt:140-159`, `:277-284`, Google errors swallowed at `:258` | Wrong password still lets you in ("login karo to direct ho jata"). No error, no loading spinner. |
| 2 | Restore Backup is fake. It only shows "Backup restored successfully" and does nothing. | `SettingsViewModel.kt:150-162` | User thinks data was restored. |
| 3 | Local Backup writes the zip into `cacheDir`, which the user cannot reach, and clear-cache or Android can delete it. The DB is copied without a WAL checkpoint, so the copy can be corrupt. Restore never reads the DB. | `GoogleDriveBackupManager.kt:28, 50-57, 64-86` | "Backup created" but no usable file. |
| 4 | Merge PDF is broken. The picker sets `pendingToolTarget="merge"`, but the result handler has no `"merge"` branch, so it falls to `else` and opens the Viewer. `GetContent` also allows only one file. | `MainActivity.kt:301-336`, `:472-474` | Merge cannot get 2+ files. |
| 5 | Images to PDF is broken the same way. The image goes to `ViewerRoute`. | `MainActivity.kt:537-540` | Picked images open in the PDF viewer, which fails. |
| 6 | The "Camera Scanner Mode" row does nothing. | `SettingsScreen.kt:259-264` | Dead button. |
| 7 | There is no Delete Account button and no Email login in Settings, although the report says both exist. `deleteAccount()` exists but nothing calls it. | `SettingsScreen.kt`, `AuthRepositoryImpl.kt:206` | Google Play requires in-app account deletion. |
| 8 | The scanner has no live edge detection (no `ImageAnalysis`), no instant freeze, no crop screen, and no ZSL. `OpenCvDocumentDetector` is never called from the camera. | `CameraXScannerView.kt:105, 375` | The same "photo moves after tap" problem remains. |
| 9 | Sign-up collision handling calls `createUserWithEmailAndPassword` again, which fails the same way. | `AuthRepositoryImpl.kt:143-146` | Confusing failure when the email already exists. |

## P1: Security (needed before university use)

1. **Firestore rules have no validation.** Any signed-in user, including anonymous, can write any field of any size into their own tree, which costs money and quota. Add field whitelists, type and size checks, and deny anonymous writes to `history`.
2. **No university domain restriction.** Anyone with any Google account can sign in. Needed:
   - client: Google sign-in with `hostedDomain` + check the email domain after sign-in;
   - server: Firestore rule `request.auth.token.email.matches('.*@<domain>$') && request.auth.token.email_verified == true`.
   Do not rely on the client check alone.
3. **No App Check.** Anyone can call your Firestore with your API key. Add Play Integrity App Check and turn on enforcement.
4. **Email verification is never enforced.** An unverified email user gets full access.
5. **Sync uploads `filePath`.** That is a local device path and leaks folder names. It also uses the Room `id` as the Firestore doc id, so two devices overwrite each other's records. Use a UUID.
6. **`deleteAccount` deletes only `users/{uid}`.** The `devices` and `history` subcollections stay behind, which is a data-retention problem.
7. Deprecated `GoogleSignIn` (play-services-auth) is used in two places, duplicated. Migrate to Credential Manager, which is already a dependency.
8. **AdMob uses the Google TEST app id** (`AndroidManifest.xml:35`). For university use, decide: remove ads, or use the real id.
9. Raw Firebase error text is shown to users (`"Sign-In Failed: ${error.localizedMessage}"`), so backend details leak into the UI.
10. Six `java_pid*.hprof` heap dumps sit in the project root. Delete them and add `*.hprof` to `.gitignore`.
11. The project has no git repository. Every Gemini change is unrecoverable. `git init` before any more work.

## P2: UX / design

- `onboardingDone` starts as `true` (`MainActivity.kt:117`), so on a fresh install the Home screen flashes before Welcome. Use a loading state instead (keep the splash on until prefs load).
- No loading state on any auth action; buttons can be double-tapped.
- Password fields have no show/hide toggle. There is no email format validation. The sign-up error says "Password must be at least 8 characters" even when the name is empty.
- Home says "Signed in as Guest (Offline Mode)" (`HomeScreen.kt:400`), and Settings says "Local Account (On-Device)": technical wording.
- Sync messages appear in English as both snackbar and subtitle (duplicated). There is no "last synced" time format and no automatic sync (no WorkManager SyncWorker exists).
- ScanScreen's ProcessingScreen shows a fake fixed `85%` and a cancel button that does nothing (`ScanScreen.kt:105-111`).
- Dialogs: check every ConfirmDialog for a consistent button order (Cancel left / text button, confirm right / filled), destructive actions in the error color, and no dialog without a Cancel.

## What is OK

- Theme colors (emerald), the NavigationBar crossfade (the pager is removed), the Room migration with exported schema, PDF engines run on IO, R8 minify is on in release, and the user-scoped Firestore paths.

---

## Device test checklist (to run when the phone is connected)

Fresh install → splash → welcome → guest → each of the 14 tools with a real PDF
(rotate, merge 3 files, split, compress, images→PDF, scan 5 pages, protect, unlock,
OCR, organize, viewer search) → Files search/sort/rename/delete/undo/trash →
email sign-up (wrong password, existing email, unverified) → Google sign-in
(university account and a non-university account) → sync → second device restore →
sign out → delete account → backup → restore → airplane mode → rotation →
process death (`adb shell am kill`) → release build cold start + `gfxinfo`.
