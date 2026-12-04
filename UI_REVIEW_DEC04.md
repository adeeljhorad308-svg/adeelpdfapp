# UI review from the owner's screenshots (2026-12-04), build d1ba4b8

## Bugs
1. **Bottom navigation highlights the wrong tab**: after going Settings → Back, the Home content shows but the bar still
   highlights "Settings". The selected tab must always follow the visible destination (derive it from
   `navController.currentBackStackEntryAsState()`; Back from a top-level tab returns to Tools and highlights Tools).
2. **Backup never runs** (SyncWorker crash, missing androidx.hilt compiler: see the urgent prompt). Settings stays "Not backed up yet".
3. **"1 pages"**: use plurals (`pluralStringResource`): "1 page", "2 pages", everywhere (Home, Files, Result, viewer).

## Home: Recent Files (unprofessional)
- Cards show a generic PDF icon instead of the first page; names are cut to "Scanned_202…", so all scans look identical;
  two half-width cards leave the row half empty; no "See all".
- Fix: horizontal LazyRow of 120×160 dp cards with a REAL first-page thumbnail (PdfRenderer, cached), the name on 2 lines with
  **middle ellipsis** (keep the start and the end, e.g. "Scanned_2026…_compress.pdf"), "2 pages · 245 KB" below, a "See all"
  text button in the section header → Files tab. Show at most 10.

## Files tab (unprofessional)
- Names end-truncated ("Scanned_20261203_214417…") hide the part that differs ("_compress_…"); the original and the compressed copy look identical.
- No thumbnail, no date; a share icon + ⋮ on every row is cluttered; the phone icon has no meaning to users.
- The filter chip row is cut off at "Re…" (Recently Deleted) and Recently Deleted is not a file type.
- Fix:
  - Row (72 dp): first-page thumbnail 40×52 dp · name (1 line, middle ellipsis) · "Compressed · 2 pages · 245 KB · 3 Dec" ·
    a single ⋮ (Share is inside ⋮ and in multi-select). A small cloud-done icon only when backed up; no phone icon.
  - Chips: All · Scanned · Merged · Compressed · Converted (fit or scroll with an edge fade). "Recently Deleted" moves to a
    trash icon in the top bar.
  - Group by date: Today / Yesterday / Earlier. Sort menu in the top bar (Date, Name, Size).
  - Long-press = multi-select (from the master prompt, requirement G).

## Scan Result screen (too heavy)
- 5 stacked full-width buttons; the location card repeats what the header already says; "Saved!" with an exclamation mark.
- Fix: big first-page preview (tap = open) · name + "2 pages · 462 KB" · one primary "Open" · a row of 3 icon+label actions
  (Share, Compress, Rename) · text button "Scan another". Header "Document saved" + small "Documents/Adeel PDF". Same layout
  for every tool's Result screen.

## Settings
- "Not backed up yet" is in the primary green (looks like success). Use onSurfaceVariant; green only for "Backed up · …".
- Account card chevron opens a dialog; fine for now.

## Privacy & Data screen
- Fine structure. Wording: drop "official" ("your university account"); "signing and editing" only if those tools exist.
