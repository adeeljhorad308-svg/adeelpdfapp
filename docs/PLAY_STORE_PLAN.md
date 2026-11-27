# Adeel PDF: Google Play release plan

Prepared by the reviewer (Claude). Policies change often: before submitting, re-check each item in Play Console
(Policy → App content) and the Developer Program Policy pages. Items marked ⚠️ are the usual reasons for rejection.

## 0. Decision: PERSONAL developer account (owner, 2026-11-27)
Consequences (re-check in Play Console, rules change):
- If the account was created after 13 Nov 2023: production access needs a **closed test with ≥ 12 opted-in testers who stay
  opted in for 14 continuous days**, then an application for production access (questions about the test).
- Plan: Internal testing (owner + 2–3 people) as soon as Phase 4 is approved → Closed testing with 15–20 classmates
  (Gmail accounts; buffer above 12 because people drop out) for 14 days while Phases 5–6 finish → apply for production.
- The developer name and email are public on Play. If the app later earns money (ads/in-app purchases), Play also shows the
  physical address: one more reason to keep ads OFF for this university app.
- Identity verification (legal name, ID) must match the account holder.

## 1. Accounts & setup (owner)
| Item | Notes |
|------|-------|
| Play Console developer account | ⚠️ **Organization account recommended** (Adeel IT Solution). New *personal* accounts must run a **closed test with at least 12 testers for 14 days** before production. Organization accounts need a D-U-N-S number. |
| Release keystore | Created once and **backed up in 2 places** (losing it = never updating the app). Use Play App Signing; we keep only the upload key. Never commit it (git-ignored). |
| Firebase SHA keys | ⚠️ Add the **Play App Signing SHA-1/SHA-256** and the upload key SHA to Firebase → otherwise Google sign-in fails for every Play user. |

## 2. App content declarations (Play Console → Policy → App content)
| Declaration | What to answer / prepare |
|-------------|--------------------------|
| Privacy policy | ⚠️ A public, working URL (the current adeelit.com link does not resolve). It must name the developer, list the data collected (name, email, photo, device info, file-list metadata, analytics, crash logs), say PDFs never leave the phone, and explain deletion. Free hosting option: GitHub Pages from a separate public repo. |
| App access | ⚠️ Sign-in is limited to @student.uol.edu.pk, so Google reviewers cannot log in. Either (a) give them a **test university account** (email + password) with instructions, or (b) state that all PDF tools work as a guest and only backup needs sign-in. Provide both. |
| Account deletion | ⚠️ In-app "Delete account" (done in Phase 2) **and** a public web URL where a user can request deletion without the app. |
| Data safety form | Filled from docs/DATA_SAFETY.md: collected = name, email, profile photo, device/app info, app activity (Analytics), crash logs; purpose = account management, app functionality, analytics; encrypted in transit = yes; users can request deletion = yes; data sold = no. PDF files: **not collected**. |
| Ads | Declare yes/no truthfully. Release must not ship the AdMob TEST id. If ads stay: real AdMob id, UMP consent form, no ads on password/viewer/processing screens. For a university-facing app, **no ads** is simpler and better for trust (owner decides). |
| Content rating | IARC questionnaire: a utility app, no violence/sex/gambling → "Everyone". |
| Target audience | 18+ (university students). Not designed for children → avoids the Families policy. |
| Permissions | Camera only (with an in-app reason). No storage, location, contacts or SMS permissions. Photo Picker / SAF for files. |
| Government / impersonation | ⚠️ Do not use the University of Lahore name or logo in the icon, title or screenshots, and do not claim to be the "official UOL app", unless the university gives written permission. Safe wording: "Free PDF tools. Sign in with your student account to back up your file list." |

## 3. Technical requirements
- AAB upload (not APK); targetSdk = Play's current requirement for new apps (the app is on 36: OK).
- ⚠️ 16 KB memory page size support for native libraries (OpenCV/PDF libs): check before upload.
- Download size: the current release APK is 150 MB (OpenCV, all ABIs). Use the AAB (per-device splits) + ABI filters; target < 40 MB.
- Crash-free + ANR-free in the pre-launch report (Play runs it automatically on real devices).
- Firebase App Check (Play Integrity) on, so only the real app from Play can use the database.

## 4. Store listing (Brand Guidelines V3.0, page 33)
- App name: "Adeel PDF" (≤ 30 chars). Developer name: "Adeel IT Solution".
- Short description (≤ 80): e.g. "Merge, compress, scan and convert PDFs. Fast, private, works offline."
- Full description (≤ 4000): features, privacy (files stay on the phone), optional student sign-in for backup, support email.
- Icon 512×512: Emerald + white mark, no text. Feature graphic 1024×500: product name, one benefit, the mark.
- 4–8 phone screenshots from the real app, one benefit each, ≤ 6 words. No other brands.
- Category: Productivity. Contact email (required), website (optional but recommended).

## 5. Reviews & support (after launch)
- In-app review prompt (Play In-App Review API): after the 3rd successful tool use, at most once per 30 days, never after an error.
- Support: Settings → Contact support opens an email with the app version + Android version pre-filled (no personal data).
- Reply to Play reviews within 48 h from Play Console; keep a short FAQ in the listing.
- Crashlytics + Play Console vitals checked weekly; fix crashes before adding features.

## 6. What the OWNER must provide (checklist)
- [x] Play Console account type: PERSONAL (decided)
- [ ] When the personal account was created (before or after 13 Nov 2023) and whether identity verification is complete
- [ ] Legal developer name + address (shown on Play), support email, website URL
- [ ] A hosted Privacy Policy page and a hosted "Delete my account" request page (we can generate the text)
- [ ] One **test university account** for Google reviewers (and permission to share it with Google)
- [ ] Decision: ads ON or OFF
- [ ] Written permission from the university IF their name/logo will be used anywhere
- [ ] Release keystore created and backed up (we can generate the command; you keep the passwords)
- [ ] After the first upload: copy the Play App Signing SHA-1/SHA-256 into Firebase
- [ ] 15–20 testers' Gmail addresses (12 minimum must stay opted in for 14 days) — start collecting now
