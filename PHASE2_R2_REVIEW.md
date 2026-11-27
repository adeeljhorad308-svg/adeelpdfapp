# Phase 2 round 2 review (Claude): NOT APPROVED (close)

Device: Infinix X6885, debug build of b3b7963. Screenshots: test_evidence/phase2r2/.

## Verified working on the phone
- Credential Manager chooser opens; the deprecated GoogleSignIn is gone.
- A personal @gmail.com account is rejected with "Please use your university account (@student.uol.edu.pk)" and no Firebase sign-in happens (no FirebaseAuth log).
- University account signs in; the real name "Muhammad Adeel" + Google photo show in Settings.
- Sign out has a confirm dialog; after sign-out the chooser appears again (account can be switched).
- Full-screen AuthScreen opens from the Home account sheet. Backup text is no longer fake ("Not backed up yet"); cache size is real (0.0 MB).
- Dark mode status bar icons are now visible. Privacy & Data opens a Privacy screen. Delete account deletes the subcollections (code).

## Must fix
1. **App Lock still does not work** (claimed "verified on device"):
   - Cold start: never prompts, because `backgroundTimestamp` starts at 0 (MainActivity.kt:183).
   - Resume after 65 s in background: still no prompt. `appLockEnabled` is a `stateIn(WhileSubscribed, initialValue=false)` that nothing
     collects, so `.value` is always false in onResume (MainActivity.kt:91-95, 184).
   - Bypass: on ERROR_USER_CANCELED / negative button the app stays open (MainActivity.kt:204-207). Cancel must close the app or
     keep a full-screen lock cover.
   - While locked, app content must be hidden (an opaque lock cover with the logo + "Unlock" button), and the cover must be in place before the first frame.
   Fix: read the pref with `runBlocking { prefs.appLockEnabled.first() }` once in onCreate, or collect it in a lifecycle scope;
   lock on cold start AND on resume after ≥ 60 s; cancel = stay locked.
2. **Guest has no way to sign in from Settings**: the guest account card has no button and is not clickable (only the Home avatar sheet works).
   Make the whole card clickable → AuthScreen, and add a tonal "Sign in" button.
3. **Backup never runs after sign-in**: still "Not backed up yet" after signing in. Trigger a sync right after a successful sign-in and on
   app start if signed in and last sync > 6 h; then show "Backed up · just now". Status colors: "Not backed up yet" / "Waiting" in
   onSurfaceVariant, failures in error, only "Backed up" in primary.
4. **Privacy screen says something false**: "Saved digital signatures and passwords are encrypted using an Android Keystore AES-GCM key."
   The Sign tool doesn't exist and passwords aren't stored. Only state what the app really does today.
5. **AuthScreen design**: the 22sp title wraps/overflows ("Log In with University Account"): use "Sign in". Add the logo (48dp) +
   "Adeel PDF" + one line "Use your @student.uol.edu.pk account" at the top instead of the empty 500px gap. Field label "University email"
   with the example as supportingText (not a 2-line label).
6. **The account dialog title still says "University Account"**: show the user's name + photo there too.
7. App Lock switch OFF state uses the default grey-lilac track. Use brand outline/surface colors.
8. Dead code: feature/auth/EmailAuthDialog.kt is unused; delete it.
