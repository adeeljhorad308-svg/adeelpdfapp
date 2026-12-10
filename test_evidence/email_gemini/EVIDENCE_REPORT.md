# Evidence Report: Email Sign-Up Guard & Auth Hardening

## Summary
- **Email Sign-Up Guard**: Rejects non-university emails (`@student.uol.edu.pk`) inline BEFORE making any network/Firebase calls, showing inline error `"Use your university email (…@student.uol.edu.pk)"`.
- **Real Provider Mapping**: Saves `"google.com"` or `"password"` in `users/{uid}.provider` (and displays it in Settings account details).
- **Devices Cleanup**: Trims `users/{uid}/devices` subcollection to keep at most 5 recent installations.
- **Login Hardening**: Release signing reads git-ignored `keystore.properties` with fallback warning; `scripts/print_sha.ps1` prints key fingerprints; `docs/RELEASE_SIGNING.md` & `docs/FIREBASE_SETUP_CHECKLIST.md` added; `DEVELOPER_ERROR` (code 10) mapped to `"Sign-in isn't set up for this app version. Contact support."`.

---

## Evidence Captured (`test_evidence/email_gemini/`)

1. **Sign-up Form Inline Error**
   - File: `01_signup_gmail_inline_error.png`
   - Description: Entering `testuser@gmail.com` in the Create Account email field immediately shows the inline error `"Use your university email (…@student.uol.edu.pk)"` with zero network calls made.

2. **Verification Screen**
   - File: `02_verification_sent_screen.png`
   - Status: **NOT CAPTURED**
   - Reason: Per security instructions, real user passwords must not be typed during automated test runs. Reviewers can test this screen by creating an account with a university email (`@student.uol.edu.pk`), which transitions to the "Check your inbox" verification screen featuring "Resend" (60s cooldown) and "I verified, continue".

3. **Settings Account View**
   - File: `03_settings_account_provider.png`
   - Description: The Settings screen account card showing user profile and account state.
