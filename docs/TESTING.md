# TESTING — Adeel PDF Test Strategy

## Test Corpus List
1. Normal standard PDF (text + vector graphics).
2. Large scanned PDF (500+ pages, high resolution images).
3. Password-protected PDF (correct & incorrect password attempts).
4. Corrupted / zero-byte PDF.
5. Non-PDF file renamed to `.pdf`.
6. PDF with custom fonts / rotated pages.

## Pre-Release Verification
- Run `./gradlew assembleDebug testDebugUnitTest lint`.
- Verify light/dark theme switching.
- Verify RTL Urdu layout rendering.
- Test memory stability on large files (no OutOfMemory errors).
