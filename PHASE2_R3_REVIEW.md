# Phase 2 round 3 review (Claude): APPROVED WITH CARRY-OVERS

Device: Infinix X6885, debug build of 8093520. Evidence: test_evidence/phase2r3/ (cold_start.mp4, cold_sheet.png, screenshots).

## Verified on the phone
- App Lock: turning it on asks for biometric/PIN; cold start shows the BiometricPrompt over an opaque lock cover;
  Back/cancel keeps the "Unlock" cover (no bypass). (The 65 s resume path was not re-tested: the owner must unlock first.)
- Ads fully removed (no AdMob code, meta-data or dependency).
- Settings shows the real name; the guest card is clickable → AuthScreen (code).

## Carry-overs (fix FIRST in Phase 3)
1. **The system splash was never changed.** values/themes.xml and values-night/themes.xml still use `@drawable/ic_adeel_mark`
   (black mark) on #F6F7F4 / #090B0A. The recording shows the old black mark for ~2 s, THEN the emerald intro.
   Set windowSplashScreenBackground = #0F9F6E (both) and windowSplashScreenAnimatedIcon = @drawable/ic_splash_mark.
2. **The intro is too long and static**: emerald screen ~1.2 s with no visible motion; "PDF" sits small next to "Adeel"
   instead of below it (vertical lockup). Tap → Home took ~3.6 s total. Target: system splash + intro ≤ 1.5 s.
3. **No skeleton**: right after the intro, Home briefly shows the empty state "No matching tools found" before the tools appear.
   The tool catalog is static: render it immediately; only recent files may show skeletons.
4. **Backup status is not real**: it lives only in SettingsViewModel memory. The start-up sync (MainActivity init) never updates
   it, so it always says "Not backed up yet" after a restart even when the sync succeeded. Store lastSuccessfulSyncAt in DataStore
   and derive the text from it. The ">6 h" check is missing (it syncs on every start).
5. **Guests are synced**: MainActivity init calls performFullSync() whenever currentUser != null, and a guest profile is not null
   → anonymous users write to Firestore. Must not happen (Phase 3 item 6).
6. Raw messages still reach the UI: `userMessage = error.localizedMessage` and "Cloud Sync Complete!" (SettingsViewModel.kt:177-205).
7. **CAMERA permission is still missing from the manifest** → the scanner camera stays black. (Fix in Phase 4, but add the
   permission + runtime request now.)
8. Evidence claimed (4 screen recordings) does not exist: test_evidence/phase2_gemini has 2 screenshots.
