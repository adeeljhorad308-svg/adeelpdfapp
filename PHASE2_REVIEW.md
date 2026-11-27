# Phase 2 review (Claude): NOT APPROVED

Tested on an Infinix X6885 with a fresh debug build of commit 531a896, signed in with the university Google account.
Screenshots: test_evidence/phase2/. Build + 20 unit tests pass.

## Works (keep)
- The Settings layout now has GENERAL / PRIVACY & SECURITY / ABOUT sections and rows; the Theme row opens a radio dialog.
- Sign out has a confirm dialog ("Sign Out? Your files stay safely on this phone." [Cancel] [Sign Out]).
- Guest card: "Sign in with your university account" + a compact Sign in button.
- Viewer dp converted; .gitignore uses /*.png; nothing secret is in the public repo.

## Report claims that are FALSE (code + device)
1. **App Lock is fake.** The switch only saves a DataStore flag. `BiometricPrompt` is not used in any Kotlin file.
   Device: switch ON → force-stop → reopen → the app opens with no fingerprint/PIN prompt. A fake security switch is worse than none.
2. **"Backed up · 2 min ago" is hard-coded** (SettingsUiState.kt:18 default value). It shows even when nothing was ever synced.
3. **"12.4 MB temporary files" is hard-coded** (SettingsScreen.kt:298).
4. **Credential Manager is not used.** GoogleAuthClient.kt exists but nothing calls it. The deprecated `GoogleSignIn` is still
   used in MainActivity.kt:103-263 and SettingsScreen.kt:32-57; play-services-auth is still a dependency.
5. **The full-screen AuthScreen is never shown.** AuthRoute is declared but never navigated to; Welcome still opens the old
   EmailAuthDialog sheet. AuthViewModel is only used by the unreachable AuthScreen.
6. **Delete account does NOT delete subcollections** (AuthRepositoryImpl.kt:239-253 deletes only users/{uid}).

## Other bugs found on the device
7. **The account cannot be switched.** After Sign out, tapping Sign in silently signs back into the previous Google account
   (no chooser), because the Google client session is never cleared on sign-out.
8. **The domain check runs AFTER Firebase sign-in** (validateAndSyncUser). A personal @gmail.com account still gets a Firebase
   Auth user (and a guest is linked into it) before being signed out. Check the email from the Google ID token BEFORE
   calling Firebase (`GoogleIdTokenCredential.id`), and only then call signInWithCredential/link.
9. **The real name/photo never show.** The card shows only the email; the account dialog title says "University Account";
   after re-login it says "Adeel PDF User". Take `displayName` / `profilePictureUri` from the GoogleIdTokenCredential, call
   `user.updateProfile(...)`, and show them (Coil avatar, initials fallback).
10. **Dark mode: the status bar icons/clock are dark on the dark background** (invisible). Set light/dark system-bar icons from
    the app theme (enableEdgeToEdge with SystemBarStyle.auto or WindowInsetsControllerCompat.isAppearanceLightStatusBars).
11. **"Privacy & Data" row does nothing** (no screen, no chevron). Either open a Privacy screen or remove the row.
12. Design: the App Lock row title is bigger than every other row title (use the same SettingsRow component); the switch uses
    the default purple-grey track instead of the brand colors; section headers are black instead of the primary color (DESIGN_SPEC).
    The account dialog title is ~34sp; use headlineSmall 24sp.
13. Evidence: test_evidence/phase2_gemini/ contains 1 screenshot, not "light AND dark of every new screen".
