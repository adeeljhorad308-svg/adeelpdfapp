# PLAY STORE UPLOAD GUIDE — Adeel PDF

1. **Google Play Console Setup**:
   - Register Developer Account ($25 one-time fee) under **Adeel IT Solution**.
   - Host `docs/privacy_policy.html` on GitHub Pages.
2. **App Creation**:
   - Title: `Adeel PDF – Offline PDF Toolkit`
   - Default Language: English (with Urdu translation provided in `STORE_LISTING.md`).
3. **App Bundle Generation**:
   - In Android Studio: **Build > Generate Signed Bundle / APK**.
   - Use upload keystore and store passwords securely.
4. **Data Safety Declarations**:
   - Files collected? **No** (all processing on-device).
   - Security practices: Data encrypted in transit / at rest on device.
5. **Release**:
   - Upload signed `.aab` to Internal Testing -> Closed Testing -> Production.
