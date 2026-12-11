# Firebase Console audit (adeelpdf) — 2026-12-10
Read-only inspection via the built-in browser. Nothing was changed or published.

| Area | Found | Status |
|---|---|---|
| Android app | com.adeelitsolution.adeelpdf, App ID 1:800601483540:android:87cc0520ae46abf76eba01 | OK |
| SHA-1 | 63:a0:36:09:3e:88:28:cf:5a:64:11:41:6d:ad:2b:a1:bd:7f:b5:0c (this PC's debug key) | OK, matches |
| SHA-256 | a4:7f:d6:83:e8:09:56:be:2c:96:18:38:30:b3:10:7d:15:12:31:21:c1:72:e0:f6:c6:3c:b5:18:d6:fe:ab:0f (debug) | OK, matches |
| Release / Play App Signing SHA | not registered | TODO before release |
| Auth providers | Google = Enabled, Anonymous = Enabled, Email/Password = NOT enabled | Email sign-up will fail until enabled |
| Auth users | 17: 15 anonymous, 1 university (70144738@student.uol.edu.pk), 1 gmail (owner) | Anonymous accounts pile up |
| Firestore data | users/{uid} for the university user with devices + history; provider field = "firebase" | Works (provider value is cosmetic) |
| Firestore RULES | PUBLISHED = old Nov 27 rules: any signed-in user (incl. anonymous) may read/write /users/{own uid}/** | NOT the strict rules (verified email, allowed domain, field whitelist) |
| Remote Config | not created (app uses its default student.uol.edu.pk) | Optional |
| App Check | landing page "Get started", no provider/enforcement | OK for now, do not enforce yet |
| Database | asia-south1, Spark plan | OK |

## Update: strict rules PUBLISHED (2026-12-10, on the owner's explicit request)
Contents = repo firestore.rules (4305 chars, verified identical in the editor before Publish). After publishing, the phone signed in with the university account: "Backed up · Just now", SyncWorker SUCCESS, 0 PERMISSION_DENIED lines in logcat.

## Update 2: data verified under the strict rules
- users/{uid}: displayName, email, photoUrl, isAnonymous=false, lastLogin 7:22 PM (written AFTER the rules), lastActiveAt, provider="firebase".
- history: 5 docs (= the 5 files in the Files tab). Sample: fileName, toolType=scan, pageCount=1, sizeBytes=465979, deleted=false, createdAt, updatedAt (just written). Only file METADATA is stored, no PDF content.
- devices: 3 docs (one per app install / data clear; stale ones accumulate).
- Anonymous provider must STAY ENABLED: the app calls signInAnonymously() for guest mode and after sign-out (MainViewModel:64, AuthRepositoryImpl several paths). Disabling it breaks guest/sign-out flows until the code is changed.
- Email/Password: code exists (createUserWithEmailAndPassword + sendEmailVerification) but the provider is disabled in the console, so that path fails.

## Update 3: Email/Password provider ENABLED (2026-12-10, owner's request)
Providers now: Email/Password, Google, Anonymous = all Enabled. Email link (passwordless) left OFF. Note: Firestore rules still accept only verified @student.uol.edu.pk emails, so a non-university email can sign up in Auth but cannot read/write any data. The app should reject non-university emails in the sign-up form before calling Firebase.

## Owner actions (items 1 is done)
1. Publish firestore.rules from the repo (Firestore > Rules > paste > Publish). Owner approval required.
2. Enable Email/Password only if email sign-up is wanted; otherwise remove that path from the app.
3. Decide on Anonymous provider: guests are offline-only, so Anonymous can be DISABLED (15 junk users already).
4. After the release keystore exists: add its SHA-1/SHA-256 and the Play App Signing SHA-1/SHA-256, re-download google-services.json.
