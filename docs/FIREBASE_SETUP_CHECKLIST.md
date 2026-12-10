# Firebase Setup Checklist

## 1. Authentication
- Enabled Providers in Firebase Console:
  - **Email/Password**: Email link / password verification enabled.
  - **Google**: Web Client ID configured in `strings.xml`.
  - **Anonymous**: Guest mode support.

## 2. Remote Config
- Key: `allowed_email_domains`
- Default Value: `student.uol.edu.pk`
- Behavior: Restricts sign-in / sign-up to specified domains. If empty, allows any verified email.

## 3. Firestore Security Rules
- `users/{uid}`: Read/Write by owner (`request.auth.uid == uid`).
- `users/{uid}/devices/{id}`: Read/Write/Delete by owner. Max 5 device documents maintained by client app.
- `users/{uid}/history/{docId}`: Read/Write/Delete by owner.

## 4. SHA Fingerprints
- Run `.\scripts\print_sha.ps1` to obtain Debug and Release SHA-1 & SHA-256 fingerprints.
- Register all fingerprints under Firebase Console -> Project Settings -> Your Android App.
