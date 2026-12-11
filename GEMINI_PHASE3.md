Phase 2 is APPROVED (verified on the phone, light + dark + 1.5x font). Start PHASE 3 (pro design polish). Work in TWO parts and stop after each for my phone test. Do NOT add new libraries (no Paparazzi/Roborazzi) and do not touch Firebase rules, App Check or auth code.

FIRST, repo hygiene (5 minutes):
- implementation_plan.artifact.md was committed by mistake and the repo is public. Add *.artifact.md and .artifacts/ to .gitignore and run git rm --cached on it. Commit as its own small commit.

PART 3A (do this first, then stop and report):
1. MOTION TOKENS: durations 150/200/250 ms with EaseOut in one object in core/designsystem; press scale 0.97 on every tappable card, tile and button; haptics on reorder, success and destructive confirm; every animation must be disabled when the system animator duration scale is 0 (read Settings.Global.ANIMATOR_DURATION_SCALE). Screen transitions: fade + 8 dp slide.
2. FILE CARD on every tool screen: show the first-page thumbnail (48x64 dp, PageThumbnail, cached, background) instead of the generic PDF icon; password-protected files show a lock icon overlay and no thumbnail attempt.
3. LIVE PREVIEWS: Rotate (a page preview that rotates when the angle chip changes), Watermark (text drawn over a page preview with the opacity, size and angle sliders), Page Numbers (position and format preview), Compress (an estimated size range before running, and before/after sizes on the result). Split: helper text "Example: 1-3, 5, 8-10 (this PDF has N pages)", inline validation, and chips "Every page", "Odd", "Even".
4. PROCESSING SCREEN: step text, percent with tabular numbers, Cancel with a confirm dialog, indeterminate-to-determinate transition, job keeps running on rotation and backgrounding, TalkBack announces every 25 percent, and a 200 ms completion check animation with a success haptic.
5. SIGN placement: the placement step only has This page / All pages / Last page and always centres the signature. Add a page preview where the signature can be dragged and pinch-resized, and apply the chosen position and size in SignEngine (convert preview coordinates to PDF page coordinates correctly, including rotated pages). Add a unit test for the coordinate conversion.

PART 3B (only after I confirm 3A on the phone):
6. SKELETONS: flat SurfaceVariant placeholder blocks (no gradients, no shimmer) for thumbnails and file lists while loading, fade-in when ready.
7. VIEWER: page-grid sheet of thumbnails for quick jump; the "1 / 5" pill hides after 1.5 s; remember the last page per file; label the moon (night reading) icon with a tooltip and contentDescription.
8. APP ICON: the launcher icon looks almost identical to my other app "Adeel POS" (green A). Use the brand mark (ic_adeel_mark.xml, not redrawn, only tinted Obsidian/White/Emerald) inside a white page shape with a folded corner so it reads as a document app. Keep the monochrome themed icon. Show me the result before finalising.
9. RESPONSIVE: Home grid with GridCells.Adaptive(minSize = 160.dp); landscape and tablet layouts with a maximum content width; test 1.0x and 1.5x font and 200 percent display size in light and dark.
10. A11Y: contentDescription on every icon button, heading semantics, TalkBack order, 48 dp touch targets, AA contrast for emerald on dark, reduce-motion respected.
11. @Preview light + dark for every shared component in core/designsystem.

RULES
- Reuse the shared design-system components; no new colours, gradients or shadows; Inter font; tabular numbers for sizes, counts and percentages.
- Every item must be visible in the diff. Do not mark an item done if it is not in the diff.
- Memory safety: thumbnails about 200 px, LruCache, cancel off-screen work, one PdfRenderer per file guarded by a Mutex.
- After each part: ./gradlew :app:testDebugUnitTest, assembleDebug, assembleRelease, install the DEBUG APK with adb, and report PASS/FAIL per item with what you saw on the phone (light, dark, 1.5x font). Update PROGRESS.md and commit each part separately. Do not commit google-services.json, keystores or test_evidence.
