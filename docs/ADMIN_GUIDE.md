# Adeel PDF Administration Guide

## Account Management & Disabled Users
- If a user account is disabled or blocked in Firebase Authentication, the app handles `FirebaseAuthInvalidUserException`.
- When detected during sign-in or sync, the app automatically signs out the user, falls back to guest mode, and displays: "Your account was disabled. Contact support."
- Admins can manage users via the Firebase Console -> Authentication -> Users tab (Disable user, Reset password, Delete account).
