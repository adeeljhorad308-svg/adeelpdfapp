# Adeel PDF — Play Store Data Safety & Privacy Policy Notes

## 1. Collected Data Summary for Play Console
- **Device & App Identifiers**: Device model, manufacturer, Android OS version, SDK level, app version code/name, Firebase Installation ID (device registration).
- **User Account Info (Optional)**: Display Name and Email Address (collected ONLY if user signs in with Google or Email; NOT collected for guest users).
- **PDF Document Metadata**: File name, page count, file size, creation timestamp, tool used (e.g. scan, merge). **NO PDF binary files or page content are ever collected, uploaded, or transmitted.**
- **Crash & Analytics Data**: App crash logs via Firebase Crashlytics, feature usage counters (e.g. `scan_completed`, `tool_used`).

## 2. Data Usage & Security
- All PDF file processing occurs strictly **on-device**.
- Cloud Sync backs up document metadata to Firebase Firestore under user-isolated rules (`users/{uid}`).
- Users can delete their account and associated metadata directly inside the app settings (**In-App Account Deletion**).

## 3. Privacy Policy URL Constant
- Configured in `com.adeelit.pdf.core.common.Constants.PRIVACY_POLICY_URL`: `https://adeelit.com/privacy-policy`
