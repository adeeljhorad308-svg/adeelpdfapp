# Review of c548e29 (Claude, real phone test 2026-12-08). Evidence: test_evidence/dec08_review/

## Verified on the phone ✅
- No evidence files tracked in git (git ls-files test_evidence = 0). Honest "NOT CAPTURED" note.
- Offline sign-in error now reads "No internet connection. Check your Wi-Fi or mobile data."
- Files tab: Today / Earlier groups, real thumbnails, "Rotated · 1 page · 341.6 KB · 8 Dec", single ⋮, cloud ✓, Sort + outlined trash.
- Result screen: top bar = tool name ("Rotate"), page preview without grey panels, ONE primary "Open PDF", a row Share · Compress · Rename, "Done".
- Viewer bar tools (Compress/Split/Rotate) open the tool with the file preselected (Rotate verified).

## Still wrong ❌
1. **Home still has ~200 px empty gaps** (below the Scan/Open cards and below the "Recent Files" header) and **"See all" is not on screen**
   (not in the accessibility tree at all). Cause (HomeScreen.kt ~329-342): `SectionHeader` is a `Row(fillMaxWidth)` placed INSIDE another
   `Row(fillMaxWidth, SpaceBetween)` next to the TextButton → the header takes the full width and pushes "See all" off screen.
   Fix: use `SectionHeader(title = "Recent Files", actionText = "See all", onActionClick = onSeeAllRecentClick)` (it already supports it),
   remove the extra Row and the `Arrangement.spacedBy` Column, and find the source of the empty band (LazyVerticalGrid
   `verticalArrangement`/`contentPadding`, a leftover `Spacer`, or an item with a fixed min height).
2. **Result buttons are truncated**: "Compr" and "Renam" (three equal buttons with icon + text don't fit). Use icon above label
   (vertical stack, 64 dp tall, label 12 sp, no wrapping), or equal-width text buttons without icon, or an icon-only row with labels below.
3. The Result card header still says "File Processed Successfully" (long) while the top bar says the tool; use "Saved" + the folder line.
4. The Files "Converted" chip is still cut at the screen edge with no visible fade (it scrolls, but it looks cut). Add end padding and a
   gradient fade (or use FlowRow/2 lines).
5. The viewer "hide bar on scroll" could not be tested (test file has 1 page): add a unit/UI test with a multi-page fixture.
