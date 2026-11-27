# ROLE
You are a senior Android engineer (Kotlin, Jetpack Compose, Material 3, Firebase, CameraX, OpenCV)
working in my existing project "Adeel PDF" (namespace com.adeelit.pdf, applicationId
com.adeelitsolution.adeelpdf). A separate reviewer (Claude) inspects and tests your work after
every phase. Your previous FINAL_REPORT.md claimed features that do not exist in the code.
Read CLAUDE_AUDIT.md in the project root first. It lists every problem with file and line.

# HARD RULES
1. Before any change: if there is no git repo, run `git init`, commit everything as
   "baseline before review fixes". Commit after every phase: "phaseN: <summary>".
2. Never fake success. No UI message may say "done/restored/synced" unless the operation
   really finished. Every async action shows a loading state, disables its button while
   running, and shows a friendly error on failure.
3. Never show backend words in the UI: Firebase, Firestore, UID, token, exception text,
   status codes, "Offline Mode", "CameraX". Map errors to friendly messages in one place
   (a `UserMessageMapper`). Log technical details with Timber only.
4. Keep the brand colors exactly (emerald #0B7F58 and the current color tokens). Do not
   redesign; improve icons, sizing, spacing, typography and consistency.
5. Dependencies only via libs.versions.toml, latest STABLE versions, Firebase BoM.
6. No heavy work on the main thread.
7. Do NOT delete working features (the 14 tools, Viewer, Files, intents, OCR).
8. After every phase: `./gradlew :app:assembleDebug :app:testDebugUnitTest` must pass,
   install on my phone, take screenshots (`adb exec-out screencap -p > phaseN_<screen>.png`),
   and append to PHASE_LOG.md: changed files, what you verified ON THE DEVICE with evidence,
   and what is NOT done. Then **STOP and wait** for me to say "approved, continue".
   Do not start the next phase on your own.
9. Delete the `java_pid*.hprof` files in the root and add `*.hprof` to .gitignore.

# CONFIG (fill in)
ALLOWED_EMAIL_DOMAIN = "student.uol.edu.pk"
PRIVACY_POLICY_URL   = "<url>"   (the current https://adeelit.com/privacy-policy does NOT resolve; ask me)
CLOUD_FILE_STORAGE   = "METADATA_ONLY"   (decided by the owner: stay on the free Spark plan)
  Only the file list + settings go to Firestore under users/{uid}. PDF files stay on the phone.
  Do NOT add Cloud Storage for Firebase, Cloud Functions or anything that needs Blaze.
  On a new phone the restored list shows "Not on this phone" for missing files, with "Locate file" (re-link via the picker)
  and "Remove from list". A user can keep a copy of any file in their own Google Drive with "Save to Drive"
  (ACTION_CREATE_DOCUMENT / share sheet, no Drive API).
Put these values in one `AppConfig.kt` object.

# OWNER'S NEW REQUIREMENTS (2026-11-27). These override anything above that conflicts:
A. Scrolling must be smooth on every screen. Measure on a RELEASE build, not debug.
B. Scanner: CamScanner-like instant capture. The user must NOT hold the phone steady for 3-4 s. Today this happens because
   CameraX cannot open (CAMERA permission missing), so the user falls back to the Google ML Kit scanner, which waits for a
   stable frame. Fix: the CameraX scanner with the permission, an instant freeze on tap (show previewView.bitmap at once,
   lock the corners), ZSL / MINIMIZE_LATENCY, and the tap-time frame. Remove the ML Kit button from the main scanner UI.
   Measure tap→freeze (< 150 ms) and show the number in PHASE_LOG.
C. Remove the Home privacy banner ("Your PDFs stay on your phone…"). Put that text in Settings > Privacy instead.
D. The design must look like a professional, published app, not a student project: a consistent 8dp grid, button
   heights 48/56dp, same corner radii, proper top bars with status-bar insets, no oversized headline text, consistent
   icon sizes, aligned cards. Test EVERY button and layout on the phone and screenshot each one.
E. No "Cloud Sync" button or sync wording in Settings. Sync runs automatically in the background
   (WorkManager). Settings shows only a small status line under the account: "Backed up · 2 min ago" or
   "Waiting for internet". No manual sync screens or technical messages.
F. Data lives in BOTH places: locally (Room + files, works offline) AND in the signed-in user's account in Firebase,
   per user (users/{uid}/...). A user who signs in on a new phone sees their data. Guests stay local until they sign in,
   then their data uploads into their account.
G. Files tab = full CRUD on real files, done in place:
   - Create: import PDFs (OpenMultipleDocuments) straight into Files.
   - Read: open, thumbnail, details (pages, size, date, backed-up state).
   - Update: rename renames the REAL file (MediaStore update), not only the DB row; it syncs to the cloud.
   - Delete: moves to Recently Deleted (restore keeps the real URI and page count); "Delete forever" deletes the
     real file AND marks the cloud list entry deleted (tombstone), after a destructive confirm dialog.
   - Multi-select (long-press, then tap to add; "Select all" in the top bar) with a bottom action bar: Share, Merge,
     Compress, Move to Recently Deleted, Save to Drive. Every tool that accepts several files
     must accept the selection directly.
   - Every action: real result + an Undo snackbar where it makes sense.
   Today rename only changes the DB row, delete never deletes the file, restore loses the URI and sets pageCount=1,
   and there is no multi-select (FilesViewModel.kt:106-158).

# DEVICE-CONFIRMED BUGS (see the table in CLAUDE_AUDIT.md + test_evidence/*.png). All must be fixed:
- Scanner camera is black: add `<uses-permission android:name="android.permission.CAMERA"/>` +
  `<uses-feature android:name="android.hardware.camera" android:required="false"/>` and a runtime
  permission request with a rationale and a "permanently denied → Open settings" state. (Phase 4)
- PDF to Images, Watermark, Page Numbers, Sign all fall into the `else` branch and open the Viewer.
  Implement each one OR hide it from the catalog until it exists. No fake tools. (Phase 4)
- The account avatar sheet on Home has no Sign in button (dead end). (Phase 2)
- The top bar on tool screens draws under the status bar: apply WindowInsets.statusBars / use Scaffold insets everywhere. (Phase 1)
- The "Scan Document" hero text is clipped; the "Strong (Smallest Size)" chip wraps onto 3 lines; Files names are truncated
  to 6 characters because of the badge (move the badge below the name). (Phase 1)
- A scanned file shows "0 pages": save the real page count. (Phase 4)
- Compress can make a file bigger: if the output ≥ the input, keep the original and tell the user "Already optimized". (Phase 4)
- Remove the "Need custom software or a POS?" advert row from Settings for the university build. (Phase 1)
- The Privacy Policy link is dead. (Phase 1, use PRIVACY_POLICY_URL)
- The Create Account sheet hides the Sign Up button below the screen (it opens half-expanded). Replace it with full-screen auth screens. (Phase 2)
- Welcome copy is false: "100% On-Device & Private" and "zero shutter delay". Rewrite it truthfully. (Phase 1)

# PHASE 1: DESIGN SYSTEM + EVERY SCREEN POLISHED
**Follow DESIGN_SPEC.md exactly.** It has the measured problems and the target sizes for every screen
(the type scale in Type.kt is 1.4× too big, labelMedium/headline roles are undefined so Roboto leaks in,
AdeelTopBar removes the status-bar insets, and there are 271 hard-coded dp values). Fix the root causes first, then each screen.
1. Design tokens in `core/designsystem`: spacing scale (4, 8, 12, 16, 24, 32 dp),
   corner radius (8 / 12 / 16 / 28), icon sizes (20 / 24 / 40 container 48), min touch 48dp,
   typography roles. Replace hardcoded dp and colors in every screen with tokens.
2. Icons: use Material Symbols Rounded consistently (one style everywhere). Each tool icon
   sits in a 48dp tinted rounded container. Nav bar icons: outlined when unselected, filled when selected.
3. One `AdeelDialog` component used for ALL popups: title, message, optional icon,
   buttons right-aligned: [Cancel (TextButton)] [Confirm (FilledButton)]. Destructive confirm
   uses the error color and a verb label ("Delete", not "OK"). Never a dialog without Cancel,
   except info dialogs with a single "OK". Replace every AlertDialog/ConfirmDialog/PasswordDialog usage.
4. One `AdeelBottomSheet` style (drag handle, 24dp padding, same title style).
5. Snackbars: one style, max one at a time, no duplicate text in the subtitle + snackbar.
6. Loading: real progress only. Remove the fake "85%" in ScanScreen and make its Cancel button work.
7. Empty states, error states and Result screens all use the same components and spacing.
8. Fix wording: "Signed in as Guest (Offline Mode)" → "Guest, files stay on this phone";
   "Local Account (On-Device)" → "Not signed in"; remove "CameraX High Precision".
9. Splash stays on until prefs and auth state load (`setKeepOnScreenCondition`, cap 1200 ms).
   Remove the `onboardingDone initialValue = true` flash. Use a nullable/loading state.
10. Check light + dark and font scale 1.3 on every screen. No clipped text and no overlap.
Acceptance: light + dark screenshots of Splash, Welcome, Home, Files (empty and filled), Settings,
every tool screen, every dialog, every bottom sheet.

# PHASE 2: AUTH DONE PROPERLY (professional login / sign-up)
1. Replace deprecated GoogleSignIn (both places) with ONE `GoogleAuthClient` using Credential
   Manager + `GetGoogleIdOption` (serverClientId = default_web_client_id). Remove play-services-auth
   if unused afterwards.
2. Create `AuthViewModel` with `AuthUiState { idle, loading, error(messageRes), success }`.
   The Welcome screen and the auth sheet observe it. onboardingDone is set ONLY on success or on
   "Continue as guest". The sheet closes ONLY on success. Wrong password → stays open with an error.
3. Full-screen auth flow (not a cramped sheet): Log in / Create account / Forgot password screens
   with email format validation, a password show/hide toggle, a strength hint (min 8, letter + number),
   field-level errors, IME actions (Next / Done), keyboard-safe scrolling, and a loading button.
4. University restriction: only ALLOWED_EMAIL_DOMAIN accounts can sign in or sign up.
   Google: if the email domain is wrong → sign out immediately and show "Please use your
   university account". Email sign-up: validate the domain before calling the backend.
   Email accounts must verify their email: after sign-up show a "Verify your email" screen
   with Resend (60 s cooldown) and "I've verified" (reload user). Until verified, cloud features stay locked.
5. Fix collision handling: email already exists → show "Account exists, log in instead",
   not a second create call. Google collision while a guest → sign in, then merge the guest's Room rows (reassign userId).
6. Settings > Account: avatar, name, email, "Sign in" (opens the auth flow), "Sign out"
   (with a confirm dialog), "Delete account" (destructive dialog → re-auth if required →
   delete ALL Firestore data under users/{uid} including subcollections (batched) → user.delete()).
7. Friendly mapped errors for: no internet, cancelled, wrong password, user not found, too many
   requests, email in use, weak password, wrong domain, config error (log a SHA-1 hint).
Acceptance: video/screenshots of wrong password (stays on screen with an error), right password,
non-university Google account (rejected), university account (works), unverified email (locked),
sign out, delete account (the Firestore user tree is gone).

# PHASE 3: SECURE BACKEND (Firestore + App Check)
1. Replace firestore.rules with validated rules:
   - only `users/{uid}` where request.auth.uid == uid
   - AND `request.auth.token.email_verified == true`
   - AND `request.auth.token.email.matches('.*@' + <domain escaped> + '$')` for history/devices writes
     (anonymous users: no cloud writes at all)
   - `users/{uid}`: only keys displayName, email, provider, createdAt, lastActiveAt, settings; types checked; strings ≤ 200 chars
   - `history/{docId}`: only keys fileName (≤ 255), toolType (≤ 40), pageCount (int 0..5000),
     sizeBytes (int ≥ 0), createdAt, updatedAt (timestamps), deleted (bool)
   - `devices/{id}`: only model, manufacturer, androidVersion, sdkInt, appVersionName, appVersionCode, locale, firstSeenAt, lastSeenAt
   - everything else denied.
   Add Firestore emulator rule tests (`@firebase/rules-unit-testing`) in /firestore-tests for allow and deny cases.
2. Remove `filePath` from cloud data. History doc id = a stable UUID stored in Room (migration 4→5 + migration test).
3. App Check with Play Integrity (debug provider in debug builds). Print the debug token for me
   and tell me where to register it. Tell me when to turn on enforcement.
4. SyncWorker (WorkManager, network constraint, backoff, unique work) replaces manual-only sync:
   triggers on sign-in, after a file is saved, on app start if the last sync was > 6 h ago, and "Sync now".
   Batched writes, last-write-wins on updatedAt, tombstones for deletes. Device doc lastSeenAt at most once per 24 h.
5. AdMob: remove the TEST app id from the release build. Ask me whether to keep ads; if not, remove the ads code.
6. GUESTS (owner decision): guests use the app fully offline. Anonymous users write NOTHING to Firestore (no users/, no devices/).
   Guest usage is measured only through Firebase Analytics (active users, device model, OS, app version: automatic).
   Remove any code path that syncs while `isAnonymous`. Rules deny all anonymous reads/writes.
7. ALLOWED DOMAINS ARE CONFIGURABLE (the owner may open the app to all emails later without a new release):
   - Replace the two hard-coded ALLOWED_EMAIL_DOMAIN constants (AppConfig.kt + AuthRepositoryImpl.kt) with ONE `AllowedDomainsProvider`.
   - Source of truth = Firebase Remote Config key `allowed_email_domains` (comma list, default "student.uol.edu.pk";
     an EMPTY value = any verified email is allowed). Cached with a 1 h minimum fetch interval; the in-app default is used offline.
   - Firestore rules check the same list. Keep the list in ONE place in firestore.rules (a function `isAllowedEmail()`),
     so opening it later is a one-line change + Publish. Document both steps in docs/OPEN_TO_ALL_EMAILS.md.
   - Unit tests: allowed, not allowed, empty list = all allowed, uppercase emails, sub-domains are NOT allowed unless listed.
8. Admin removal: document in docs/ADMIN_GUIDE.md how the owner disables/deletes a user (Console → Authentication → Disable/Delete,
   and Firestore users/{uid}). A disabled user must be signed out on the next app start (handle `FirebaseAuthInvalidUserException`
   → friendly "Your account was disabled. Contact support." + guest mode).
Acceptance: rule tests pass; logged in on the device → the history doc appears without filePath;
a non-university token write is denied (show the test output); a guest produces ZERO Firestore writes (show the logcat);
changing `allowed_email_domains` in Remote Config changes who can sign in without reinstalling (show it).

# PHASE 4: FIX EVERY FUNCTION
1. Picker routing: replace the single `pendingToolTarget` + `GetContent` with per-tool launchers.
   Merge uses `OpenMultipleDocuments(["application/pdf"])` and passes the URIs into MergeViewModel.
   Images→PDF uses `PickMultipleVisualMedia(ImageOnly)` into ImagesToPdfViewModel. Take persistable URI permissions where needed.
2. Backup & Restore made real: Backup = DB checkpoint (`PRAGMA wal_checkpoint(FULL)`) → zip with
   DB + preferences JSON + version → save via `ACTION_CREATE_DOCUMENT` where the user chooses.
   Restore = `ACTION_OPEN_DOCUMENT` → validate the zip (version, entries, size, no path traversal) →
   confirm dialog → close the DB → replace → restart the app process cleanly. Show the real result.
3. Remove or implement the dead Settings row "Camera Scanner Mode" (a real option: Auto / Manual capture).
4. Scanner (required, missing): ImageAnalysis + OpenCvDocumentDetector live quad overlay; instant
   freeze on tap (previewView.bitmap shown immediately, corners locked); ZSL when supported, else
   MINIMIZE_LATENCY with the tap-time frame fallback; crop screen with draggable corners; enhance
   screen per page (Original / Auto / Grayscale / B&W) on a downscaled preview. Report the measured tap→freeze ms.
5. Unit tests for every engine (rotate, merge, split, compress, images→pdf, protect, unlock,
   organize, page-range parser) using small fixture PDFs in src/test/resources. Instrumented
   Compose tests for: auth error stays on screen, merge with 3 files, restore confirm dialog.
Acceptance: each of the 14 tools run on the device with a real file, a screenshot of each result, plus test counts.

# PHASE 5: PERFORMANCE + FINAL QA
1. Release build (minified). Measure cold start (`adb shell am start -W`) and jank
   (`dumpsys gfxinfo <pkg> framestats`) on Home scroll, the tab switch and the Files scroll. Target: cold start < 1.5 s, janky frames < 5%.
2. Baseline Profile module + ProfileInstaller.
2b. The release APK is 150 MB because OpenCV bundles every ABI. Ship an AAB for Play and set
   `ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }` (or ABI splits). Target < 40 MB. Report the size.
   Reviewer baseline (release, Infinix X6885): cold start ~740 ms, Home scroll 0.76% jank, tab switch 2.33%. Do not regress.
3. StrictMode in debug: zero violations during the full test pass.
4. Run the full checklist at the bottom of CLAUDE_AUDIT.md and write FINAL_REPORT.md as a table:
   Feature | Status (Done / Partial / Not done) | Evidence file. Nothing marked Done without evidence.

# PHASE 6: GOOGLE PLAY READINESS (follow docs/PLAY_STORE_PLAN.md)
1. Release signing from a git-ignored keystore.properties; build an AAB (`bundleRelease`); 16 KB page-size aligned native libs
   (check with `zipalign -c -P 16` / the APK Analyzer); targetSdk = the current Play requirement; versionCode/versionName scheme.
2. Add the Play App Signing SHA-1 + SHA-256 to Firebase (I will copy them from Play Console) — Google sign-in fails in
   production without this. Re-download google-services.json.
3. In-app: Settings > About shows version, "Contact support" (email intent to the support address), "Rate the app" (Play In-App
   Review API, never more than once per 30 days, never right after an error), Privacy policy + Terms links that open, and
   "Delete account" (already in Account). Add a public web page for account-deletion requests (Play requires a URL).
4. Permissions: only what is used. CAMERA with a rationale screen. No storage permissions (SAF/Photo Picker only).
   Remove unused permissions. Declare `<uses-feature android:name="android.hardware.camera" android:required="false"/>`.
5. No other brand's logo or name in the app or listing. Never call it the "official University of Lahore app" unless the owner
   gives written permission; use "for UOL students" wording only if approved.
6. Crash-free: Crashlytics on in release; no crash in a full manual pass; ANR-free.
7. Generate the store assets from the REAL app with the brand sheet rules (icon 512, feature graphic 1024×500, 6 phone screenshots,
   one benefit per screenshot, max 6 words) into store/ and fill docs/STORE_LISTING.md (title ≤ 30, short ≤ 80, full ≤ 4000).
8. Fill docs/DATA_SAFETY.md from the real code (what is collected, why, shared or not, encrypted in transit, deletable).
Acceptance: a signed AAB under the size target, the asset files, the three docs filled, and a pre-launch-report-style manual pass.

Start with the git baseline, then Phase 1. Stop after Phase 1 and wait for "approved, continue".
