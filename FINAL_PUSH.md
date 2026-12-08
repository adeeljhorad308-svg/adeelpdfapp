# FINAL PUSH: everything still open (reviewer list, 2026-12-08, build 85f0403)

Verified on the phone and DONE: sign-in + university domain, App Lock, Firestore rules (12/12 emulator), backup (SyncWorker SUCCESS,
device + history in Firebase), Google scanner (offline, sharp, 12 MB APK), Home / Files / Result design, viewer action bar.

## A. BLOCKING BUG found in this round
- **Home → Merge PDF crashes the app.** Logcat: `kotlinx.serialization.SerializationException: Serializer for class 'Companion' is not found`
  at MainActivity.kt:483 (`navController.navigate(MergeRoute)`). MergeRoute became `data class MergeRoute(val initialUri: String? = null)`,
  so the call must be `navigate(MergeRoute())`. Check EVERY `navigate(...)` call in the project for the same mistake (ImagesToPdfRoute, ScanRoute etc. are `object`s:
  those are fine) and add an instrumented/unit test that navigates to every route from Home.

## B. Tools: prove each one works on the phone (reviewer's script could not drive pickers reliably)
Write an instrumented test or a documented manual script, run it on the phone, and give REAL results (screenshots from adb) for each:
Merge (3 PDFs, reorder), Split, Rotate, Compress (shows before -> after and %; "already optimized" if not smaller), Images to PDF (multi-select),
PDF to Images, Organize, Protect (set password, then open it: password prompt appears), Unlock, Watermark, Page Numbers, Sign (draw + place),
OCR, Scan -> Result. For every tool: loading state, Cancel works, friendly error text, correct page count saved, file opens in the viewer.
Fix whatever fails. "Protect" from Home opened the viewer instead of Protect in the reviewer's run: verify the Home -> tool routing for all 14 tiles.

## C. Result screen (small)
Action buttons now fit; keep it. Add the same Result screen to Merge / Split / Compress / Images / PDF to Images (verify, one component).

## D. Files tab (master requirement G, not finished)
Multi-select (long-press, "Select all", bottom bar: Share, Merge, Compress, Move to Trash, Save to Drive). Rename must rename the REAL file
(MediaStore) not only the DB row; Recently Deleted: Restore keeps the real URI and page count; "Delete forever" deletes the real file and
marks the cloud entry deleted (tombstone). Import PDFs (OpenMultipleDocuments) into Files. Undo snackbar for delete.

## E. Backup & Restore made real (Settings rows were hidden until real)
Settings > Backup: "Export backup" (ACTION_CREATE_DOCUMENT: zip of Room DB after wal_checkpoint + prefs JSON + version) and "Restore backup"
(ACTION_OPEN_DOCUMENT, validate zip, confirm dialog, replace DB, restart). Show real success/failure. Unit test the zip validation (path traversal).

## F. Cloud restore on a new phone
When signed in on a device with an empty history, restore users/{uid}/history into Room; files not on this phone show
"Not on this phone" with "Locate file" and "Remove from list". Test with a second install (pm clear) and show it works.

## G. Remote Config + admin (Phase 3 leftovers)
`allowed_email_domains` already has defaults; verify end to end: change the value in the Console -> after the next app start a different domain
can/cannot sign in (document the result). A disabled user gets "Your account was disabled. Contact support." (test by disabling a test user in Console or simulate FirebaseAuthInvalidUserException in a unit test).

## H. Phase 5: performance + release
Release build measurements (cold start, Home scroll, tab switch, Files scroll; targets < 1.5 s, jank < 5 %), Baseline Profile + ProfileInstaller,
StrictMode zero violations in debug, `./gradlew :app:bundleRelease` (AAB) size, ABI filters; fix the launch time (debug tap -> Home was ~3.6 s;
release must be < 1.5 s). Run the checklist in CLAUDE_AUDIT.md.

## I. Phase 6: Play Store readiness (docs/PLAY_STORE_PLAN.md)
Signed AAB with git-ignored keystore.properties (document how the owner creates the keystore; Gemini must not create or print passwords),
16 KB page-size check, Settings > About: Contact support (email intent with app + Android version), Rate the app (Play In-App Review: after the 3rd successful tool
use, max once per 30 days, never after an error), Privacy policy + Terms links that really open (host from docs/privacy_policy.html: GitHub Pages instructions),
a public "Delete my account" request page text, store assets (icon 512, feature graphic 1024x500, 6 screenshots, one benefit each, max 6 words) in store/,
docs/STORE_LISTING.md and docs/DATA_SAFETY.md filled from the real code. No University of Lahore name or logo anywhere.

## J. Cleanup
Remove unused code (grep each class), delete `*.hprof`, keep test_evidence/ git-ignored, update README + PHASE_LOG.md, final FINAL_REPORT.md table
(Feature | Done / Partial / Not done | Evidence file). Nothing marked Done without real evidence.
