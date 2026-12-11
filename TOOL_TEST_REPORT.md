# Adeel PDF - Real-device tool test (Infinix X6885, 2026-12-10)

Method: real PDFs/images pushed to phone, each tool run through the UI, output pulled by adb and parsed (page count, page labels, rotation, encryption, size).

| Tool | Result | Evidence |
|---|---|---|
| Rotate | PASS | 5pp -> /Rotate 90 on pages 1,3,5 only (Odd Pages), 2.5 KB |
| Merge | PASS | 2 files, Move up reorder worked, 10 pages, rotations preserved, 6.0 KB |
| Split | PASS | "1-2,4-5" -> pages FIVE1,2,4,5 (page 3 absent), 2.1 KB |
| Compress | PASS | image PDF 61.9 KB -> 35.7 KB (42% smaller), Strong level |
| Organize | PASS | order 2,1,3,4,5 + page 3 rotated 90, verified in file |
| Page Numbers | PASS | "Page 1 of 5" top centre, visible in viewer (text is very small - nit) |
| Watermark | PASS | diagonal CONFIDENTIAL on all pages (sits above centre - nit) |
| Protect | PASS | AES-256 (V5/R6), /Encrypt present, text not readable in file |
| Unlock | PASS (with UX bugs) | correct password -> 5pp, no /Encrypt, 2.5 KB |
| Sign | FAIL (bug) | signature is CLIPPED in the PDF (bottom and right part missing) |
| Extract Text (OCR) | FAIL (bug) | output is 1 byte (newline); no ML Kit Text Recognition in code, only PDFBox text-layer; file saved as `.txt.pdf` |
| Images to PDF | PASS | 3 JPEGs -> 3 pages, 3x DCTDecode, 64.5 KB (<400 KB/page) |
| PDF to Images | FAIL (bug) | claims 5 pages "Saved to Pictures/Adeel PDF/", but only ONE JPEG written, into Documents/Adeel PDF as `*.jpg.pdf`; Pictures/Adeel PDF does not exist |

## Bugs for Gemini
1. Sign: signature image cropped when applied (see test_evidence/tools/sign_05_viewer.png).
2. OCR: add ML Kit Text Recognition v2 (bundled Latin) over PdfRenderer page bitmaps when the text layer is empty; empty result must show a friendly message, not a 1-byte file; output must be `.txt` (not `.txt.pdf`).
3. PDF to Images: write one JPEG per page to Pictures/Adeel PDF via MediaStore (or a ZIP), correct extension, correct result card.
4. Unlock: wrong password in the *dialog* path leaves an endless spinner; dialog repeats the same sentence three times; file card shows "Protected PDF - 0 B"; the dialog title should be "Enter password".
5. Images to PDF: rows show numeric ids (56543) instead of file names.
6. Output naming bug family: `.txt.pdf` / `.jpg.pdf` - extension is appended even for non-PDF outputs.

## Design review (screens in test_evidence/design/)
1. BUG Rotate: "Custom Range" chip is crushed into a vertical column (Cu-st-o-m-Ra-ng-e) because the 4 chips are in one Row. Use FlowRow / wrap (check Split, Page Numbers, Watermark chip rows too).
2. Slider/Switch inactive colours are default M3 lavender-grey (Watermark sliders, App Lock switch): off-brand. Set inactive track/thumb from Outline/SurfaceVariant tokens.
3. Organize Pages rows: ~190 px tall with only "Page N" text; no thumbnails -> wasted space. Use ~72 dp rows with a 56 dp thumbnail.
4. Result screen: big empty band above/below thumbnail; "Compress" chip is shown on a Compress result (hide the chip for the tool just used); "already optimized" case should say "No size reduction" rather than "Saved".
5. Settings: section headers (GENERAL...) sit almost touching the card below, 8 dp gap needed.
6. Option screens (Rotate, Split, Compress, Protect, Watermark): content ends at ~60% height, rest empty. Pin the primary button to bottom (like Organize does) for consistency.
7. Files: OCR/JPG outputs show a generic green doc tile (no thumbnail) and a 0.0 KB row for the empty OCR file.
8. Settings shows "Guest User" now (earlier session was university account): verify sign-in persists across force-stop.
9. Unlock dialog: title/label/message all repeat the same sentence; card shows "Protected PDF 0 B".
