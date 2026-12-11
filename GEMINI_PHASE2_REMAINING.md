Phase 2 progress check on the phone. VERIFIED OK: PDF to Images (5 pages = 5 files), Images to PDF thumbnail/plural, Home hero and tiles, distinct icons, Organize compact rows with thumbnails, auth persistence, "Already optimized" wording.

STILL OPEN (nothing in the diff for these, do them now):
1. OptionChipGroup.kt: still a plain Row. On Rotate the "Custom Range" chip is crushed into a vertical column of letters. Use FlowRow (or horizontal scroll with minimum chip width and maxLines = 1) so every chip stays on one line and wraps to the next row when needed. Check Rotate, Split, Watermark, Page Numbers at 1.0x and 1.5x font.
2. Pin the primary button to the bottom on Rotate, Split, Compress, Protect, Watermark, Page Numbers (Compress currently floats in the middle). Content scrolls above it; use navigationBarsPadding and imePadding; the button must never cover the last option.
3. Slider and switch inactive colors: define outlineVariant and surfaceContainer in both schemes in Theme.kt and use them in AdeelSlider and AdeelSwitch (Watermark, Protect, Settings, App Lock). No hardcoded colors per screen.
4. Settings: add an 8 dp gap between the section headers (GENERAL, BACKUP & RESTORE, PRIVACY & SECURITY) and the cards below.
5. Result screen: remove the "Compress" chip when the finished tool is Compress (filter the current tool from "Continue with this file"); remove the empty band under "Done"; for "Already optimized" show only one line (title "Already optimized", subtitle "This file is already as small as it can get").
6. Files tab: the .txt row shows "0.0 KB" (read the real size), and exported image rows should use a Coil thumbnail of the first image instead of the generic icon.
7. Remove the plain SharedPreferences auth cache (adeel_auth_prefs: name, email, photo). Firebase's own session already persists the login; keep only FirebaseAuth as the source of truth.
8. Images to PDF row: hide the second line (picker id like 55811.png) unless it is a real file name.

Do not start Phase 3. After the build, install the DEBUG APK with adb and report PASS/FAIL per item with evidence for light, dark and 1.5x font.
