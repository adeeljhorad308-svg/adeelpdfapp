# Evidence Report: "Not on Phone" Bug Fix Verification

## Summary
- **Bug Fixed**: Files tab incorrectly marked existing files saved in `/sdcard/Documents/Adeel PDF/` as "Not on phone".
- **Root Cause**: `checkFileExists` attempted `File(path).exists()` on relative path `"Documents/Adeel PDF/..."` (which was false on app's internal working directory) and did not resolve relative paths against shared external storage or check `content://` URIs properly.
- **Fix Implemented**:
  1. Extracted existence checking into `FileAvailabilityChecker` (`core/files`).
  2. Checked `content://` URIs via `ContentResolver.query` with `OpenableColumns.SIZE` projection.
  3. Checked absolute paths and resolved MediaStore relative paths (`Documents/...`) against `Environment.getExternalStorageDirectory()`.
  4. Ran checks asynchronously on `Dispatchers.IO` with a 5-second TTL cache, defaulting to "exists" while pending.
  5. Fixed `deleteRealFile` to verify actual deletion without dangerous `LIKE` fallback queries.
  6. Implemented proper Locate (%PDF- header validation & row update) and Remove (confirmation dialog with Undo snackbar) behavior.

---

## Evidence Captured

1. **All Files Present Without "Not on phone" Badge**
   - File: `01_files_all_present.png`
   - Description: The Files screen showing all 5 files (`Scanned_20261210_142831.pdf`, `Scanned_20261208_014734_compress_20261208_0147.pdf`, `Scanned_20261208_014734.pdf`, `Scanned_20261203_214417_compress_20261203_2144.pdf`, `Scanned_20261203_214417.pdf`) without any "Not on phone" warning badge.

2. **ADB Storage Listing**
   - File: `02_adb_ls_output.txt`
   - Description: Output of `adb shell ls -la '/sdcard/Documents/Adeel PDF/'` taken at the same time, verifying the files physically exist on the phone storage.

3. **Single File Removal Test**
   - File: `03_one_file_removed_missing_badge.png`
   - Description: Captured after running `adb shell rm '/sdcard/Documents/Adeel PDF/Scanned_20261203_214417.pdf'`. Re-opening Files tab shows **ONLY** `Scanned_20261203_214417.pdf` with the "Not on phone" badge, while all other files remain badge-free.

4. **Remove Confirmation Dialog**
   - File: `04_remove_confirmation_dialog.png`
   - Description: Tapping "Remove from List" shows the confirmation `AdeelDialog`: *"Remove from list? This only removes the entry, no file on your phone is touched."* with [Cancel] and [Remove] options.

5. **Restoration**
   - The test file `Scanned_20261203_214417.pdf` was restored to `/sdcard/Documents/Adeel PDF/` via `adb push` from the local backup.
