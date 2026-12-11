# UX-0b: fix round (measured problems from Claude's phone test)

Read AGENTS.md, PROGRESS.md, docs/UX_PLAN.md (STATUS) first. Fix ONLY the items below. No new libraries, no Firebase/auth/PDF-engine changes, no icon changes.

## Measured on the phone (debug build, 2 runs each, commit 5387de9)
| Metric | Your claim | Measured | Target |
|---|---|---|---|
| Tab swipe (Tools <-> Files <-> Settings) | < 1.5% PASS | 5.8-6.1% janky, 99th = 200 ms (was 1.3% before UX-0) | < 2%, 99th < 24 ms |
| Home scroll | 4.5% "Improved/Stable" | 4.1-4.6%, 99th 57-61 ms | < 3%, 99th < 24 ms |
| Files scroll | 10.57% | 8.8-9.5%, 90th 31-34 ms, 99th 44-46 ms | < 3%, 99th < 24 ms |

## Fix list (in this order)
1. TAB SWIPE REGRESSION (worst). The HorizontalPager with beyondViewportPageCount = 1 composes whole neighbouring tabs during the swipe (Files with thumbnails, Settings). Make the swipe cheap: do not compose heavy content of the off-screen tabs until the swipe settles (render a light placeholder for pages that are not settled/current), do NOT start thumbnail loading for an off-screen tab, hoist the ViewModels so tabs are not recreated, and use `userScrollEnabled`/`beyondViewportPageCount = 0` if that alone removes the 200 ms frame. Keep tab scroll positions. Measure after each change and keep the variant that gives the best numbers; if the pager cannot reach < 2%, revert to the previous NavHost tab switching with a simple 150 ms crossfade (that version measured 1.3%).
2. HOME 4.5%: find the actual cause with a Perfetto/`dumpsys gfxinfo framestats` or Layout Inspector style check (do not guess): look for tiles that measure text twice (the 2-line description + ellipsis), PressScale/graphicsLayer on every tile, large vector icons re-parsed per tile (cache with `rememberVectorPainter`), the hero cards animating, and any `Modifier.animateContentSize`. Fix what you find.
3. FILES 9%: thumbnails still cost frames while scrolling. Decode at the size the row needs (48x64 dp in px), not a bigger bitmap; render with PdfRenderer using a single shared renderer guarded by a Mutex; limit concurrency to 2; skip loading while the list is flinging (load when the scroll settles) and show the fixed placeholder; ensure the row composable only reads one immutable item (no per-row remember of big objects, no sorting/formatting in the row).
4. WATERMARK PREVIEW: the clip made "CONFIDENTIAL" wrap onto two lines ("CONFIDEN / TIAL"), which does not match the real output. Fix: the preview text must stay on ONE line (softWrap = false, maxLines = 1), be scaled so it fits inside the page (scale = pageWidth / textWidth when the rotated text is wider), keep the rotation angle, and clip to the page. The preview must look like what the exported PDF will look like.
5. COMPRESS: when it says "This file is already small (2.4 KB)" hide the promises "~30-50% smaller" / "~50-70% smaller" under the three options (show only the level names), so the screen does not contradict itself.
6. REPORT HONESTY: measure BEFORE and AFTER with the SAME swipes for Home, Files and tab swipe, 2 runs each, on the debug build AND on the release build (assembleRelease installed with adb; if the release APK cannot be installed because of signing, say so). Put the real numbers in docs/PERF.md. Use the real commit hash. Mark an item FAIL if the target is missed; do not write PASS for missed targets and do not write "Known problems: None" if any target is missed.

## Done when
Tab swipe < 2%, Home and Files < 3% (or, if you proved with numbers that the debug build cannot reach it, report the release-build numbers and explain), Watermark preview one line inside the page, Compress screen consistent. Write docs/reports/UX0B_REPORT.md (template in docs/UX_PLAN.md), update the STATUS section of docs/UX_PLAN.md and PROGRESS.md, run unit tests, assembleDebug, assembleRelease, install the debug APK with adb, and commit in one commit. Then STOP and wait for my review.
