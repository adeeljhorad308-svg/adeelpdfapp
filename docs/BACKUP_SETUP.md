> **Superseded.** The app does not back up to Google Drive. It backs up only the file list and a few settings to Cloud Firestore for signed-in university students. See [CLOUD_BACKUP.md](CLOUD_BACKUP.md). The package name below is also outdated (the real one is `com.adeelitsolution.adeelpdf`). This file is kept only for history.

# ADEEL PDF — GOOGLE DRIVE BACKUP SETUP GUIDE

This guide explains how to configure Google Cloud Console and Google Drive API for optional encrypted Drive backup.

## Step 1: Create Google Cloud Project
1. Go to [Google Cloud Console](https://console.cloud.google.com/).
2. Click **Create Project**, set Name: `Adeel PDF Backup`, and click **Create**.

## Step 2: Enable Google Drive API
1. In Cloud Console navigation menu, go to **APIs & Services > Library**.
2. Search for `Google Drive API` and click **Enable**.

## Step 3: Configure OAuth Consent Screen
1. Go to **APIs & Services > OAuth consent screen**.
2. Choose **External** user type and click **Create**.
3. Fill App Information:
   - App Name: `Adeel PDF`
   - User Support Email: `adeelitsolution@gmail.com`
   - Developer Contact Email: `adeelitsolution@gmail.com`
4. In **Scopes**, add scope:
   - `https://www.googleapis.com/auth/drive.appdata` (App-private hidden app folder)
5. Save and continue.

## Step 4: Create Android OAuth Client IDs
Go to **APIs & Services > Credentials > Create Credentials > OAuth client ID**:
- Package Name: `com.adeelit.pdf`
- SHA-1 Fingerprint:
  1. **Debug SHA-1**: `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey`
  2. **Release Upload Key SHA-1**: from your `keystore.properties`
  3. **Play App Signing SHA-1**: from Play Console > **App Integrity > App Signing**

---
*Your files stay on your phone. Nothing is uploaded unless you turn on backup to your own Google Drive.*
