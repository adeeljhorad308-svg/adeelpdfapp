# Phase 1 review (Claude): NOT APPROVED, fix these first

Tested on an Infinix X6885 with a fresh debug build. Build + 18 unit tests pass. Screenshots: test_evidence/phase1/.

## Good (keep it)
- Type.kt now defines all 15 roles in Inter; the top bar respects the status bar (Merge title at y=157px, no overlap).
- "Scan Document" no longer clipped; privacy banner gone from Home; POS advert gone; Compress has cards.
- The Files empty state uses a document icon + "Import PDF". The Account sheet now has buttons.

## Must fix before Phase 2

1. **Git + push (the owner wants it, to the PUBLIC repo https://github.com/adeeljhorad308-svg/adeelpdfapp.git).**
   Git is not installed on this PC yet; if `git --version` fails, STOP and ask the owner to run `winget install --id Git.Git -e`.
   - `git init -b main`, then a .gitignore that MUST contain: `build/`, `.gradle/`, `.idea/`, `.kotlin/`, `local.properties`,
     `*.hprof`, `*.jks`, `*.keystore`, `keystore.properties`, `app/google-services.json`, `test_evidence/`, `phase*_*.png`,
     `*.apk`, `*.aab`. (test_evidence has screenshots showing the owner's personal email addresses: never commit it.)
   - Run `git status` and check that none of those files is staged before committing.
   - Commit "baseline after phase 1".
   - `git remote add origin https://github.com/adeeljhorad308-svg/adeelpdfapp.git` and `git push -u origin main`.
     If the push asks for a GitHub sign-in, STOP and tell me; I will sign in myself.
   - From now on: commit after every fix round/phase and push. Show `git log --oneline -5` in PHASE_LOG.md.
2. **Fake buttons still exist** (HARD RULE 2):
   - The Home account sheet "Sign in" only closes the sheet (HomeScreen.kt:408-411, the comment "Handled in main nav / settings").
     It must open the sign-in flow (for now: the same Google sign-in Settings uses; Phase 2 will replace both).
   - Settings > Restore Backup still shows "Backup restored successfully" instantly with no file (tested again).
     Until Phase 4 implements real restore, HIDE the Restore row. Hide Local Backup too until it saves a real file
     the user can reach.
3. **Not all dialogs are unified**: `AlertDialog(` is still used in FilesScreen.kt:362 (Rename) and ViewerScreen.kt:326, 359.
   Move all of them to AdeelDialog.
4. **Hard-coded sizes remain**: 123 `.dp` literals in feature/ (Files 19, Viewer 14, CameraXScannerView 22, About 10,
   Organize 7, Merge 6, ImagesToPdf 6, Scan 8, Rotate/Split/Unlock/Protect/OCR 3 each). Replace them with Dimens tokens.
   Only Home and Settings were converted.
5. **The large-title gap on the 3 main tabs**: "Adeel PDF" / "Recent Files" / "Settings" start ~60 dp below the status bar
   (y=265px) with an empty band above. Use one 64 dp top bar (titleLarge 22sp, or headlineSmall 24sp for tab titles)
   directly under the status bar. Rename "Recent Files" → "Files".
6. **Tool tile descriptions are cut to 1 line** ("Rotate PDF pages left, rig…"). Allow 2 lines (bodySmall 12sp) or shorten
   the text to ≤ 28 characters. Never an ellipsis on a tile description.
7. **Settings account card**: "Sign in with Google" is still a full-width 48 dp pill. Per DESIGN_SPEC: a tonal "Sign in"
   button (40 dp), left-aligned under the name. The Privacy card text is bodyLarge with a 3-line paragraph: use bodyMedium.
8. **The acceptance screenshots are incomplete.** Required: light + dark + font scale 1.3 for Splash, Welcome, Home, Files
   (empty + with files), Settings (top + bottom), every tool screen (Merge, Split, Rotate, Compress, Protect, Unlock, OCR,
   Organize, Images→PDF, Scan, Viewer, Result), every dialog (rename, delete, password, clear cache) and every sheet.
   You sent 5 light screenshots. Put them in `test_evidence/phase1_gemini/` with clear names.
9. **Update AGENTS.md** so it no longer contradicts the owner's decisions:
   - §1 "Nothing is uploaded…" → "Files stay on the phone. If the user signs in with their university account, only the
     file list and settings sync to their Firebase account."
   - §7 Type: replace the Title1/2/3 list with the Material role mapping now in Type.kt (titleLarge 22 / titleMedium 16 /
     titleSmall 14 / bodyLarge 16 / labelLarge 14) so future work doesn't re-inflate the fonts.
   - Note: material-icons-extended is still a dependency although §2 forbids it. Either remove it (vector assets)
     or update the rule. Ask the owner which one.

Then build, install, retake the screenshots, update PHASE_LOG.md ("Phase 1, round 2") and STOP for review.
