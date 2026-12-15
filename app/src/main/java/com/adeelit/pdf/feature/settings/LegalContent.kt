package com.adeelit.pdf.feature.settings

/**
 * In-app legal documents. The text mirrors docs/PRIVACY_POLICY.md and docs/TERMS_OF_SERVICE.md and
 * must be kept in sync with what the app actually does (see docs/DATA_SAFETY.md).
 */
data class LegalSection(
    val heading: String,
    val paragraphs: List<String> = emptyList(),
    val bullets: List<String> = emptyList()
)

data class LegalDocument(
    val id: String,
    val title: String,
    val updated: String,
    val intro: String,
    val sections: List<LegalSection>
)

object LegalContent {
    const val PRIVACY = "privacy"
    const val TERMS = "terms"
    const val PERMISSIONS = "permissions"
    const val LICENSES = "licenses"

    private const val UPDATED = "Last updated: 16 December 2026"
    private const val CONTACT = "adeelitsolution@gmail.com"

    fun byId(id: String): LegalDocument = when (id) {
        TERMS -> terms
        PERMISSIONS -> permissions
        LICENSES -> licenses
        else -> privacy
    }

    val privacy = LegalDocument(
        id = PRIVACY,
        title = "Privacy Policy",
        updated = UPDATED,
        intro = "Adeel PDF is a PDF toolkit made by Adeel IT Solution. This policy explains what " +
            "information the app handles, why, and the choices you have. In short: your documents are " +
            "processed on your phone and are never uploaded to us.",
        sections = listOf(
            LegalSection(
                heading = "1. Who we are",
                paragraphs = listOf(
                    "Adeel PDF is published by Adeel IT Solution (founder: Muhammad Adeel), Al-Kabir Town, " +
                        "Phase 2, Main Raiwind Road, Lahore, Pakistan. You can contact us at $CONTACT."
                )
            ),
            LegalSection(
                heading = "2. Your documents stay on your phone",
                paragraphs = listOf(
                    "Every tool in the app, including Merge, Split, Compress, Rotate, Organize, Protect, " +
                        "Unlock, Watermark, Page Numbers, Sign, Images to PDF, Scan, PDF to Images, " +
                        "PDF to Word and Extract Text, runs entirely on your device. Your PDFs, images, " +
                        "scans and the text recognised from them are not sent to our servers or to any third party.",
                    "Files you create are saved in the Documents/Adeel PDF folder on your phone. Temporary " +
                        "working copies are deleted when a task ends and any leftovers are removed automatically " +
                        "after 24 hours."
                )
            ),
            LegalSection(
                heading = "3. Information we handle",
                bullets = listOf(
                    "On your device only: your processed-file history (file name, tool used, page count, size, date), " +
                        "app settings, and saved signatures. Saved signatures are encrypted with a key held in the " +
                        "Android Keystore.",
                    "Passwords you type to open or protect a PDF are used only for that task, kept in memory, and " +
                        "never stored, logged or sent anywhere.",
                    "If you sign in with your university account: your name, email address, sign-in method, and " +
                        "the time you were last active.",
                    "If you sign in, backup is automatic: the list of your processed files, limited to file name, tool used, " +
                        "page count, size and date, plus a few settings (theme, task alerts and scanner choices). " +
                        "File names can reveal information, so avoid putting sensitive details in file names if you use " +
                        "cloud backup. The files themselves are never uploaded.",
                    "Basic device details linked to your account when you back up (device model, Android version, " +
                        "app version, language). We keep at most five devices per account.",
                    "Diagnostics: anonymous crash reports and usage statistics (such as which screens are opened) " +
                        "collected by Google Firebase Crashlytics and Firebase Analytics, together with an " +
                        "app-instance identifier. These never include your documents."
                )
            ),
            LegalSection(
                heading = "4. How we use it",
                bullets = listOf(
                    "To provide the app and its tools.",
                    "To back up your file list and restore it when you sign in on another phone.",
                    "To limit sign-in to eligible university accounts and to protect the service from abuse.",
                    "To find and fix crashes and to improve the app."
                ),
                paragraphs = listOf(
                    "We use information only for the purposes below. We do not sell it, we do not show advertising, " +
                        "and we do not use your data for ad profiling."
                )
            ),
            LegalSection(
                heading = "5. Service providers",
                paragraphs = listOf(
                    "Account, backup and diagnostics features are provided by Google (Firebase Authentication, " +
                        "Cloud Firestore, Remote Config, App Check with Play Integrity, Crashlytics and Analytics). " +
                        "Google processes this data on our behalf under its own terms and privacy policy. " +
                        "Text recognition models and the optional Google document scanner are supplied by Google Play services " +
                        "and ML Kit and run on your device; the scanner module may be downloaded once over the internet."
                )
            ),
            LegalSection(
                heading = "6. Your choices and rights",
                bullets = listOf(
                    "Use the app as a guest: nothing is stored in the cloud.",
                    "Sign out at any time from Settings.",
                    "Delete your account from Settings: this removes your account, device records and backed-up " +
                        "file list from our cloud database. Files on your phone are not touched.",
                    "Back up your file list on demand with Back up now. Deleting a file from the app also removes its " +
                        "entry from your backup.",
                    "Clear temporary files or empty Recently Deleted whenever you like.",
                    "Switch notifications off in Settings, and withdraw the notification permission in Android settings.",
                    "Ask us for access to, correction of, or deletion of your data by writing to $CONTACT."
                )
            ),
            LegalSection(
                heading = "7. Security",
                paragraphs = listOf(
                    "Network traffic is encrypted. Cloud access is restricted to your own signed-in account. " +
                        "App Lock can require your fingerprint, face or screen lock before the app opens. " +
                        "No system is perfectly secure, so keep your phone locked and your account password private."
                )
            ),
            LegalSection(
                heading = "8. Data retention",
                paragraphs = listOf(
                    "Local data stays until you delete it or uninstall the app. Cloud data stays until you delete " +
                        "your account. Crash and analytics data is retained by Firebase for its standard retention period."
                )
            ),
            LegalSection(
                heading = "9. Children",
                paragraphs = listOf(
                    "Adeel PDF is not directed to children under 13 and we do not knowingly collect their personal information."
                )
            ),
            LegalSection(
                heading = "10. Changes",
                paragraphs = listOf(
                    "If we change this policy we will update the date above and, for significant changes, tell you in the app."
                )
            ),
            LegalSection(
                heading = "11. Contact",
                paragraphs = listOf("Questions or requests: $CONTACT.")
            )
        )
    )

    val terms = LegalDocument(
        id = TERMS,
        title = "Terms of Service",
        updated = UPDATED,
        intro = "These terms govern your use of Adeel PDF. By using the app you agree to them. " +
            "If you do not agree, please do not use the app.",
        sections = listOf(
            LegalSection(
                heading = "1. The service",
                paragraphs = listOf(
                    "Adeel PDF is a set of tools for viewing, editing, converting and scanning PDF files on your " +
                        "own device. Some features, such as sign-in and cloud backup of your file list, need an " +
                        "internet connection and are optional."
                )
            ),
            LegalSection(
                heading = "2. Eligibility and accounts",
                paragraphs = listOf(
                    "You may use the app as a guest. Cloud backup is available to eligible university accounts. " +
                        "You are responsible for keeping your account credentials secure and for activity under your account. " +
                        "Do not share your account or try to access another person's data."
                )
            ),
            LegalSection(
                heading = "3. Your content",
                paragraphs = listOf(
                    "You keep all rights to your documents. We do not receive your files, so we cannot access, " +
                        "review or recover them. You are responsible for having the right to process the files you use, " +
                        "and for keeping your own copies. The app never overwrites your original file."
                )
            ),
            LegalSection(
                heading = "4. Acceptable use",
                bullets = listOf(
                    "Do not use the app for anything unlawful, or to infringe other people's rights.",
                    "Do not use the Unlock tool on documents you are not entitled to open.",
                    "Do not try to disrupt, reverse engineer or misuse the app or its backend services, " +
                        "except where the law allows it."
                )
            ),
            LegalSection(
                heading = "5. Signatures and conversions",
                paragraphs = listOf(
                    "The Sign tool places an image of your signature on a page. It is not a certified digital signature " +
                        "and may not meet legal requirements for every document. Converted files (for example PDF to Word) " +
                        "are produced automatically and layout, fonts or formatting may differ from the original. " +
                        "Please check important documents before relying on them. Text recognition can contain errors."
                )
            ),
            LegalSection(
                heading = "6. Availability and updates",
                paragraphs = listOf(
                    "We may update, change or discontinue features. We aim to keep the app reliable but do not guarantee " +
                        "uninterrupted or error-free operation."
                )
            ),
            LegalSection(
                heading = "7. Disclaimer and liability",
                paragraphs = listOf(
                    "The app is provided \"as is\" without warranties of any kind, to the extent permitted by law. " +
                        "To the extent permitted by law, Adeel IT Solution is not liable for indirect or consequential " +
                        "loss, or for loss of files or data. Please keep backups of important documents. " +
                        "Nothing in these terms limits rights you have under mandatory consumer law."
                )
            ),
            LegalSection(
                heading = "8. Intellectual property",
                paragraphs = listOf(
                    "The app, its design, name and logo belong to Adeel IT Solution. Open-source components are used under " +
                        "their own licenses. You receive a personal, non-exclusive, non-transferable right to use the app."
                )
            ),
            LegalSection(
                heading = "9. Ending use",
                paragraphs = listOf(
                    "You can stop using the app and delete your account at any time. We may suspend access if these " +
                        "terms are broken or to protect the service."
                )
            ),
            LegalSection(
                heading = "10. Changes and governing law",
                paragraphs = listOf(
                    "We may update these terms and will change the date above when we do; continuing to use the app " +
                        "means you accept the updated terms. These terms are governed by the laws of Pakistan, " +
                        "without affecting your mandatory consumer rights in your country."
                )
            ),
            LegalSection(
                heading = "11. Contact",
                paragraphs = listOf("Adeel IT Solution, Lahore, Pakistan. $CONTACT.")
            )
        )
    )

    val permissions = LegalDocument(
        id = PERMISSIONS,
        title = "App permissions",
        updated = UPDATED,
        intro = "Adeel PDF asks for as few permissions as possible. This is everything it uses and why.",
        sections = listOf(
            LegalSection(
                heading = "Files and photos",
                paragraphs = listOf(
                    "No storage permission is requested. You choose each PDF with the Android file picker and each " +
                        "image with the Android photo picker, so the app only sees what you select. Results are saved " +
                        "to Documents/Adeel PDF using Android's standard media storage."
                )
            ),
            LegalSection(
                heading = "Camera (Scan)",
                paragraphs = listOf(
                    "The Scan tool uses your camera to photograph documents. The camera is used only while the scanner screen is " +
                        "open. Edge detection, straightening and clean-up happen on your phone, and the pictures are never uploaded. " +
                        "If you decline the permission, you can still scan with the Google Play services document scanner, " +
                        "or import pictures from your gallery."
                )
            ),
            LegalSection(
                heading = "Notifications (optional)",
                paragraphs = listOf(
                    "If you allow it, the app tells you when a task has finished while you were away. You can turn this " +
                        "off in Settings > Notifications or in Android settings."
                )
            ),
            LegalSection(
                heading = "Internet",
                paragraphs = listOf(
                    "Used for sign-in, optional cloud backup of your file list, crash reports, and to download the " +
                        "scanner module once. PDF processing never needs the internet."
                )
            ),
            LegalSection(
                heading = "Biometrics / screen lock (optional)",
                paragraphs = listOf(
                    "Used only if you turn on App Lock. Android performs the check; the app never receives your " +
                        "fingerprint, face data or PIN."
                )
            )
        )
    )

    val licenses = LegalDocument(
        id = LICENSES,
        title = "Open-source licenses",
        updated = UPDATED,
        intro = "Adeel PDF is built with the open-source software below. We are grateful to the people who made it. " +
            "Each project is used under the license named next to it; the full license texts are available from the " +
            "project pages.",
        sections = listOf(
            LegalSection(
                heading = "PDF and documents",
                bullets = listOf(
                    "PdfBox-Android (Tom Roush), Apache License 2.0. Reads and edits PDF files.",
                    "Android PdfRenderer (Android Open Source Project), Apache License 2.0. Shows PDF pages."
                )
            ),
            LegalSection(
                heading = "Google libraries",
                bullets = listOf(
                    "Jetpack Compose, Material 3, Navigation, Lifecycle, Room, DataStore, WorkManager, CameraX and " +
                        "Core (Android Open Source Project), Apache License 2.0.",
                    "Dagger Hilt (Google), Apache License 2.0.",
                    "Firebase and Google Play services, including ML Kit text recognition and the document scanner, " +
                        "under the Google APIs Terms of Service and the Firebase terms."
                )
            ),
            LegalSection(
                heading = "Other libraries",
                bullets = listOf(
                    "Kotlin, Kotlin Coroutines and Kotlin Serialization (JetBrains), Apache License 2.0.",
                    "Coil (Coil Contributors), Apache License 2.0. Loads pictures.",
                    "OkHttp and Okio (Square), Apache License 2.0.",
                    "Timber (Jake Wharton), Apache License 2.0."
                )
            ),
            LegalSection(
                heading = "Fonts and icons",
                bullets = listOf(
                    "Inter typeface (Rasmus Andersson), SIL Open Font License 1.1.",
                    "Material Symbols (Google), Apache License 2.0."
                )
            )
        )
    )
}
