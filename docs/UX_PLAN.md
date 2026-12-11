# UX Simplification Plan (Adeel PDF)

Owner goal: a normal user finishes any tool in 3 taps with zero decisions. Source of truth for tasks: GEMINI_UX_REDESIGN.md (repo root). Design tokens and rules: AGENTS.md section 7 and 8.

## How we work (one part = one fresh Gemini chat)
1. Owner opens a NEW Gemini chat for each part and pastes the START prompt from this file (below).
2. Gemini reads AGENTS.md, PROGRESS.md, docs/UX_PLAN.md and ONLY its part of GEMINI_UX_REDESIGN.md.
3. Gemini builds, installs the debug APK, then writes docs/reports/UX<N>_REPORT.md (template below) and commits code + report in one commit.
4. Owner tells Claude "UX<N> done". Claude reads the report file and the git diff by itself, tests on the phone, then writes a verdict. Owner does not need to paste reports.

## Parts and acceptance criteria
| Part | Scope | Done when (Claude checks on phone) |
|---|---|---|
| UX-0 | Smoothness and easy navigation (Files list jank, Home grid, tabs, back stack, transitions). Baseline: Home scroll 4.5% janky, Files scroll 10.6% janky, tab swipe 1.3% | Same adb swipes: Home and Files under 3% janky, 99th percentile under 24 ms; back returns to the same scroll position; docs/PERF.md has before/after numbers |
| UX-I | Icon system per docs/ICON_SPEC.md: Material Symbols Rounded drawables, AdeelIcon wrapper, fix wrong metaphors (QR icon on Scan), add all missing icons, remove material-icons-extended | No androidx.compose.material.icons imports left; gradle has no icons-extended; assembleRelease OK with APK size reported; selected bottom-nav filled, others outlined; every chip/option/menu in the spec has its icon; icon gallery preview shows no blank icon |
| UX-1 | Home (no duplicates, Recent files row, grouped tools, no chips), file-first flow (tool opens picker directly, recent file opens action sheet), search fix, empty states | Search finds every tool by its full name; Home has no duplicate tools; recent file sheet works; no empty "Select a PDF" screens |
| UX-2a | Rotate, Split, Merge, Compress, Organize | Rotate = two buttons + live preview; Split by tapping pages; Compress shows estimated sizes; Organize is a 3-column grid |
| UX-2b | Protect, Unlock, Watermark, Page Numbers, Sign, OCR, Images to PDF, PDF to Images | Live previews for Watermark, Page Numbers, Sign (drag and resize); plain-language text; pinned primary button naming the result |
| UX-3 | Files, Viewer, Settings | Clean names and real thumbnails in Files; page-grid sheet in Viewer; Privacy grouped in Settings |

## Regression list (Claude re-runs after every part)
Rotate, Merge, Split, Compress, Organize, Protect, Unlock, Watermark, Page Numbers, Sign (signature fully visible), OCR (.txt 38 B), Images to PDF, PDF to Images (5 pages = 5 files), sign-in persists after force-stop. Light, dark and 1.5x font.

## Report template (Gemini writes docs/reports/UX<N>_REPORT.md)
- Commit hash:
- Files changed (list):
- Per item: PASS / FAIL / NOT DONE + one line of evidence (what you saw on the phone)
- Tests: unit tests count passed/failed; assembleDebug; assembleRelease
- Known problems you did not fix:
- Things you changed that were not asked for:

## START prompt (paste into a new Gemini chat; replace N and the part name)
Read AGENTS.md, PROGRESS.md and docs/UX_PLAN.md first. Your task is ONLY part UX-N from GEMINI_UX_REDESIGN.md (do not start other parts, do not touch Firebase, auth or PDF engines, add no libraries). Plan first in 10 lines, then implement. When finished: run unit tests, assembleDebug, assembleRelease, install the debug APK on the phone with adb, write docs/reports/UXN_REPORT.md using the template in docs/UX_PLAN.md, update PROGRESS.md, and commit everything in one commit. Do not mark an item PASS unless it is in the diff and you saw it on the phone.
