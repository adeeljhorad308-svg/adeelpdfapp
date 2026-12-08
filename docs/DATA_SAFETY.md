# Data Safety & Privacy — Adeel PDF

Adeel PDF is an offline-first PDF toolkit developed by Adeel IT Solution.

## Data Collection & Sharing Summary
- **Data Collection:** None (all PDF processing, editing, and storage happen strictly on the local device via Storage Access Framework).
- **Data Sharing:** No data is shared with third parties.
- **Optional Account Sync:** If a user chooses to sign in with their university account (Google Identity Services / Firebase Auth), only user display name, email, and file history metadata (file names, page counts, timestamps) are synced to secure Firestore collections associated with the user UID for multi-device synchronization. No raw PDF file contents or passwords are ever uploaded or transmitted.
- **Security:** Saved signatures and passwords are encrypted using Android Keystore AES-GCM keys.
- **Deletion:** Users can delete their account and associated cloud history directly from Settings at any time.
