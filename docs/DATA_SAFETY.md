# Data Safety & Privacy — Adeel PDF

Use this file to answer the Google Play "Data safety" form. It must always match `LegalContent.kt` (in-app text), `PRIVACY_POLICY.md` and the real behaviour of the app.

## Summary
- **Documents:** processed on the device only. PDFs, images, scans and recognised text are never uploaded.
- **Ads:** none. **Data sold:** never.
- **Encryption in transit:** yes (no cleartext traffic allowed).
- **Deletion:** in-app "Delete account" removes the account, device records and backed-up file list from Firestore. A contact email is given for other requests.

## Data types (Play Console answers)
| Data type | Collected | Shared | Purpose | Optional |
|---|---|---|---|---|
| Name, email address | Yes, only if the user signs in with a university account | No | Account management | Yes (guest mode available) |
| User IDs (Firebase UID, app-instance ID) | Yes | No | Account management, analytics, diagnostics | Partly |
| App activity (screens/features used) | Yes (Firebase Analytics) | No | Analytics | No |
| Crash logs, diagnostics, device model / OS / app version | Yes (Crashlytics, device record on backup) | No | App functionality, analytics | No |
| Files and docs (file *names*, page count, size, date of processed files) | Yes, only if signed in (cloud backup of the file list) | No | App functionality (restore history) | Yes |
| Photos / videos, audio, contacts, location, financial info | No | — | — | — |

"Shared" is "No" because Google acts as a service provider (Firebase) processing data on our behalf.

## Permissions
- `INTERNET`, `ACCESS_NETWORK_STATE`: sign-in, optional backup, crash reports, one-time scanner module download.
- `POST_NOTIFICATIONS` (optional, runtime): "your file is ready" alerts when a task finishes while the app is in the background. User can switch off in Settings > Task alerts.
- CAMERA: used only while the Scan screen is open to photograph documents. Pictures are processed on the device and never uploaded. Camera hardware is optional (equired=false). No storage, location or contacts permission; files go through system pickers and MediaStore.

## Security
- Saved signatures: AES-GCM key in the Android Keystore.
- PDF passwords: in memory only, never stored, logged, or put in Intents / navigation args / WorkManager data.
- App Lock uses the Android biometric / screen-lock prompt (the app never sees biometric data).
- Backup rules exclude cache, work files, trash and signatures. All components are non-exported except MainActivity and the launcher entry points.
- Cloud backup (signed-in university accounts only, automatic): file name, tool, page count, size and dates of processed files, plus theme, task-alert and scanner settings. No PDF content, no passwords. Deleting a file marks its backup entry as deleted. Guests: nothing leaves the phone. There is no backup file export or import.

## Publisher
Adeel IT Solution (Founder: Muhammad Adeel), Al-Kabir Town, Phase 2, Main Raiwind Road, Lahore, Pakistan. adeelitsolution@gmail.com
