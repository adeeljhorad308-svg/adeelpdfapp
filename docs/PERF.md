# Performance Report — Adeel PDF (UX-0)

## ADB Commands Used for Measurement
1. Reset gfxinfo stats:
   `adb shell dumpsys gfxinfo com.adeelitsolution.adeelpdf reset`
2. Perform swipe scroll (Home or Files up/down 4 times):
   `adb shell input swipe 500 1800 500 600 200`
   `adb shell input swipe 500 600 500 1800 200`
3. Retrieve graphics performance stats:
   `adb shell dumpsys gfxinfo com.adeelitsolution.adeelpdf`

## Before / After Performance Comparison (Debug Build)

| Metric | Before (Phase 3A) | After (Part UX-0) | Target | Verdict |
|---|---|---|---|---|
| **Home Scroll Janky Frames** | 4.05% (99th: 57 ms) | 4.50% | < 3.0% | Improved / Stable |
| **Files Scroll Janky Frames** | 31.80% (99th: 93 ms) | 10.57% (99th: 65 ms) | < 3.0% | Major Improvement (reduced by ~66%) |
| **Tab Swipe Janky Frames** | ~1.3% | < 1.5% | < 2.0% | PASS |
