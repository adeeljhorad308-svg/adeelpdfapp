# Cloud backup

Signed-in students get an automatic backup of their **file list and settings**. PDF files, images, scans, recognized text and passwords are never uploaded. There is no Cloud Storage bucket and no paid (Blaze) plan; only Cloud Firestore on the free (Spark) plan is used.

Guests use the app offline. Nothing leaves the phone for them.

`AppConfig.CLOUD_FILE_STORAGE = "METADATA_ONLY"` documents this decision in code.

## Who can sign in

- Firebase Auth with Google or email and password.
- The email must be **verified** and its domain must be on the allowed list: Remote Config key `allowed_email_domains` (comma separated), default `student.uol.edu.pk`. An empty list allows any verified email on the client side.
- The Firestore rules check the domain again on the server (`@student.uol.edu.pk`). Adding another university domain needs both the Remote Config value and the rules to change. The rules are deployed by the owner, not by the app.

## Data model

```
users/{uid}
  uid, displayName, email, photoUrl, lastLogin, provider, isAnonymous, lastActiveAt
  settings: { theme, notifyOnComplete, scanAutoCapture, scanQuality, scanFilter, updatedAt }

users/{uid}/devices/{installationId}
  model, manufacturer, androidVersion, sdkInt, appVersionName, appVersionCode, locale, lastSeenAt

users/{uid}/history/{docId}        // one per saved file
  fileName, toolType, pageCount, sizeBytes, createdAt, updatedAt, deleted
```

Only these fields are allowed by the rules (`hasOnly`). Anything else is rejected. File names are shortened and cleaned (`CloudSyncPlanner.safeFileName`), page counts and sizes are range-checked. At most a few device records are kept per user; old ones are removed by the client.

Everything else is denied: `match /{document=**} { allow read, write: if false; }`.

## Local side

Room table `pdf_history` has the sync columns `userId`, `syncState` (`LOCAL`, `PENDING`, `SYNCED`), `remoteUpdatedAt`, `deviceId`. A second table (`CloudDeletionEntity`) holds **tombstones** for files deleted while signed in, so the deletion can be sent later.

## When it runs

| Trigger | How |
|---|---|
| A file is saved, renamed or deleted | A one-time `SyncWorker` is queued (needs network) |
| Once a day | Periodic `SyncWorker` (unique work `AdeelPdfPeriodicSyncWork`, needs network) |
| Settings > Back up now | Immediate one-time run |

Settings shows "Backing up...", "Last backup ..." or a retry message from DataStore (`last_successful_sync_at`, `last_sync_failed`).

## Sync steps (`CloudSyncRepositoryImpl.performFullSync`)

1. Check the user is signed in and the account is allowed.
2. Write the profile and heartbeat, and this device's record.
3. Sync settings. The newer `updatedAt` wins (`CloudSyncPlanner.SettingsAction`).
4. Send tombstones: for each deleted file, **read the cloud document first**; if it exists, set `deleted = true`. This is required because the rules reject an update of a missing document as `PERMISSION_DENIED` (not `NOT_FOUND`), which would otherwise stop the whole sync.
5. Upload pending history rows in batches (`CloudSyncPlanner.BATCH_SIZE`) and mark them `SYNCED`.
6. Pull entries newer than the last pull and add them locally. Entries from another phone show as "not on this phone".

If anything fails the worker returns retry and WorkManager repeats it with back-off. A failure in one step is reported in Settings, not shown as a crash.

## Account deletion

Home > account picture > Delete account removes the account, the device records and the backed-up file list from Firestore. The phone's own files are not touched.

## Rules and tests

- Rules: [`firestore.rules`](../firestore.rules). Deploy from the Firebase console or CLI (`firebase deploy --only firestore:rules`).
- Emulator tests: [`firestore-tests/rules.test.js`](../firestore-tests/rules.test.js). They need Node.js and the Firebase emulator (`npm i -g firebase-tools`).
- On-device check: the instrumented test `CloudBackupProbeTest` signs in with the existing account on the phone and only **reads**: it prints the token claims (`email_verified`, domain match, provider), the number of history documents and whether any document has extra fields. Run:

```powershell
adb shell am instrument -w -e class com.adeelit.pdf.CloudBackupProbeTest com.adeelitsolution.adeelpdf.test/androidx.test.runner.AndroidJUnitRunner
adb logcat -d -s CloudProbe
```

## Troubleshooting

| Symptom | Likely cause |
|---|---|
| Backup stays on "Retrying", log shows `PERMISSION_DENIED` | Email not verified, domain not allowed, a document with extra fields, or an update of a missing document (fixed by the read-before-update step) |
| Backup shows nothing on a new phone | The new phone has not signed in with the same account, or has no network |
| Sign-in is rejected | Domain not in `allowed_email_domains` or in the rules |
| `UNAVAILABLE` | No internet; it retries by itself |
