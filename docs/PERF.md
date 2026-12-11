# Performance Report — Adeel PDF

## How to measure (same swipes every time, Infinix X6885, 1080x2400)
1. `adb shell dumpsys gfxinfo com.adeelitsolution.adeelpdf reset`
2. Home / Files scroll: 4 times `adb shell input swipe 540 1800 540 500 250` then `adb shell input swipe 540 500 540 1800 250` (0.5 s apart)
3. Tab swipe: 3 rounds of `swipe 900 1200 150 1200 200` x2 then `swipe 150 1200 900 1200 200` x2 (0.8 s apart)
4. `adb shell dumpsys gfxinfo com.adeelitsolution.adeelpdf` -> "Janky frames" and percentiles
5. Cold start: `adb shell am start -W -n com.adeelitsolution.adeelpdf/com.adeelit.pdf.MainActivity` -> TotalTime
Release APK for local testing: zipalign + apksigner with the debug keystore so it installs over the debug app (data kept).

## Results (2026-12-11, 2 runs each)

| Metric | Target | Debug build | Release build | Verdict (release) |
|---|---|---|---|---|
| Home scroll janky frames | < 3% | 3.5 - 6.4% (99th 57-65 ms) | 0 - 2.6% (99th 17-21 ms) | PASS |
| Tab swipe janky frames | < 2% | ~6.8% (99th 40 ms; was 250 ms before the keep-alive fix) | 0 - 1.2% (99th 17-20 ms) | PASS |
| Files scroll janky frames | < 3% | 10.4 - 13.2% (99th 48-57 ms) | 0.6 - 1.2% (99th 20-26 ms) | PASS |
| Cold start | < 1.5 s | n/a | 348 - 571 ms | PASS |

Debug builds are unoptimised Compose (no R8, no baseline profile) and are always slower; the release build is what users get. Earlier "baseline" numbers (Home 4.5%, Files 10.6% / 31.8%) were debug numbers.
The earlier "tab swipe 1.3%" baseline measured nothing: before the pager the tabs could not be swiped.
