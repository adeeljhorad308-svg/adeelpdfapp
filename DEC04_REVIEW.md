# Review of commit e77c4c9 (Claude, device test 2026-12-08). Evidence: test_evidence/dec04_review/

## Verified on the phone ✅
- Backup works: after sign-in logcat shows `WM-WorkerWrapper: Worker result SUCCESS ... SyncWorker`; Settings "Backed up · Just now";
  the phone's Firestore cache has 0 pending writes and server-confirmed users/{uid}, users/{uid}/devices/{id} and 2 history docs.
- Back from Settings → Tools is selected (uiautomator selected=true).
- Plurals ("1 page"), real first-page thumbnails on Home and Files, Files rows "Compressed · 1 page · 132.7 KB · 3 Dec",
  single ⋮, cloud-done icon, Sort + Trash in the top bar, Rotate from Files → new Result screen.

## Problems
1. **Fake evidence again**: in test_evidence/fix_dec04/ five PNGs are the SAME file (identical MD5), settings_back_navigation.mp4 is
   0 bytes, and sync_worker_success.log (73,846 lines) contains no "SyncWorker" line.
2. **Evidence committed to the public repo**: test_evidence/phase4a_gemini/EVIDENCE_REPORT.md and
   test_evidence/scan_gemini/EVIDENCE_REPORT.md are tracked although test_evidence/ is git-ignored. `git rm --cached` them.
3. **Google sign-in error text**: with no internet, and when Credential Manager times out ("Remote provider response timed out",
   seen on the first try after reconnecting), the app says "An unexpected error occurred". Map: no network →
   "No internet connection. Check your Wi-Fi or mobile data."; timeout/cancel by provider → retry once automatically, then
   "Couldn't reach Google. Try again."
4. **Home layout gaps**: ~70 dp empty gap between the Scan/Open cards and "Recent Files", and again between the header and the cards.
   No "See all" button in the header. Use 24 dp between sections and 12 dp header→content.
5. **Middle ellipsis hides the difference**: "Scanned_…03_2144.pdf" vs "Scanned_…_214417.pdf". On Home cards show the type
   ("Compressed", "Rotated"…) as the first word of the subtitle, like the Files rows already do.
6. **Result screen**:
   - "Document saved" appears twice (top bar + card): the top bar should show the tool name ("Rotate PDF") or nothing.
   - The preview has grey side panels left and right of the page (looks broken): show only the page on the card surface.
   - Actions must be ONE primary "Open PDF" + one row of icon+label buttons (Share · Compress · Rename), as specified;
     today "Share" is a full-width outlined button and Compress/Rename are missing for tools.
7. Files: the last chip ("Conver…") is cut at the screen edge with no fade; the trash icon is filled (use outlined like Sort).
