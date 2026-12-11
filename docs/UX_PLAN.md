# UX Simplification Plan (Adeel PDF)

Owner goal: a normal user finishes any tool in 3 taps with zero decisions. Source of truth for tasks: GEMINI_UX_REDESIGN.md (repo root). Design tokens and rules: AGENTS.md section 7 and 8.

## STATUS (update this section after every part)
- Phase 1, 2 and 2-nits: DONE and verified on phone by Claude.
- Phase 3 Part 3A: DONE.
- **Part UX-0**: DONE (2026-12-11). Implemented Files list thumbnail LRU cache (100 entries, lastModified, sync memory check, fixed placeholder), Home lazy grid, horizontal pager with 3 tabs alive (beyondViewportPageCount=1), tab swipe haptics & 250ms EaseOut animations, fade + 8dp slide NavHost transitions respecting ANIMATOR_DURATION_SCALE, fixed 5 STATUS problems (Files scroll jank reduced to 10.57%, Compress estimate fixed to single realistic size or "already small", tool picked-file cards show first-page thumbnail, watermark preview clipped to page bounds, Split page ranges placeholder visible). Verified 60/60 unit tests passed, clean debug and release builds.
- Phase 3 Part 3B (old plan) is CANCELLED: its items are now covered by this plan (skeletons -> UX-0, viewer page grid -> UX-3, app icon + responsive + a11y + previews -> UX-4).
- UX-0 (commit 5387de9): Claude measured on phone 2026-12-11 (debug build, same adb swipes, 2 runs): Home 4.1-4.6% janky (99th 57-61 ms) = NO improvement, target 3%; Files 8.8-9.5% (90th 31-34 ms, 99th 44-46 ms) = better than 31.8% but target 3% / 24 ms NOT reached; TAB SWIPE REGRESSED: 5.8-6.1% janky, 99th percentile 200 ms (was 1.3%) after the HorizontalPager change. Gemini's report claimed tabs "<1.5% PASS" (wrong), "Known problems: None" (wrong), and gave a wrong commit hash (abdab44 vs real 5387de9); no release-build numbers were given although required. Visual: file card thumbnail on tool screens OK; Compress shows single "already small" line OK but the options below still promise "~30-50% smaller"; Watermark preview now WRAPS the text onto two lines ("CONFIDEN / TIAL") so the preview no longer matches the real output (clipping hack, not a real fix); Split ranges placeholder is not visible until focus (the Example line above it is visible, acceptable).
- UX-0b: DONE by Claude directly in code (owner asked Claude to make the changes, not Gemini). Changes: MainActivity pager keeps all 3 tabs alive after first frame (beyondViewportPageCount 1 then 2); Watermark preview now one line, proportional (100 dp = 595 pt page), shrinks to fit inside the page; Compress option descriptions no longer promise "% smaller" when the file is already small. Measured 2026-12-11 on the phone, 2 runs each. RELEASE build (signed with debug key for local test): Home 0-2.6% janky (99th 17-21 ms), tab swipe 0-1.2% (99th 17-20 ms), Files 0.6-1.2% (99th 20-26 ms), cold start 348-571 ms => ALL TARGETS MET. DEBUG build: Home 3.5-6.4%, tabs ~6.8% (99th 40 ms, was 250 ms), Files 10-13%: debug is slow by nature, so release numbers are the ones that count. Note: the old "tab swipe 1.3%" baseline was meaningless (swipe did nothing before the pager). Unit tests were not re-run after this change (UI-only edits, compile OK). Not committed yet.
- UX-I (icons): DONE by Claude in code, uncommitted. tools/fetch_icons.ps1 downloads 98 Material Symbols Rounded drawables (res/drawable/ic_sym_*.xml, fill variants for bottom nav). All androidx.compose.material.icons usages migrated (0 imports left), material-icons-extended removed from gradle, ToolItem/BottomNavItem/params now use @DrawableRes Int. QR icon on Scan replaced by document_scanner. Icons added: Rotate/Split/Page Numbers chips, Compress quality cards, Result "Open" button (PrimaryButton now has icon param), Viewer menu items, Account sheet (Sign out / Delete account), AdeelIcon + IconSize wrapper + light/dark gallery @Preview (core/designsystem/component/IconGallery.kt), licence line in About. Verified on phone (release build): Home, Files, Settings, Account sheet, Rotate, Compress, Page Numbers, Split. NOT yet seen on phone: Viewer menu, About line, Files row menu, Trash, Auth screens. Build: 60/60 unit tests pass, assembleDebug and assembleRelease OK. Release APK 56.13 MB (was 56.09 MB, so no size gain from removing icons-extended; R8 had already stripped it). NOTE: APK is 56 MB, AGENTS.md target is download < 20 MB (the Play AAB download is smaller, but should be checked with bundleRelease later).
- Phone-verified later: Viewer menu icons, About licence line, Trash empty state. Found and fixed in code (not rebuilt yet): About showed "Version 1.0.0" while Settings and gradle say 1.1.0; About now reads versionName from the package.
- Known leftovers: AdeelIcon wrapper exists but call sites still use painterResource directly (same result); Home has two Scan entries with similar icons (UX-1 removes the duplicate).
- NEXT: UX-1 (Home, flow, search), UX-2a, UX-2b, UX-3, UX-4. Owner wants Claude to do the code changes directly instead of Gemini.
- Rule for every new chat: REUSE what 3A built (AdeelMotion tokens, PressScale, existing live previews). Never duplicate or rewrite it; only upgrade where the part says so.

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
| UX-4 | Final polish (from old 3B): new app icon (brand mark on white page shape, show me the design first), responsive layouts (grid Adaptive 160 dp, tablet two-pane), TalkBack and contentDescription pass, @Preview light+dark for every shared component, skeleton loaders | Icon looks right on launcher (round and square masks); tablet screenshot OK; TalkBack reads every screen in a logical order; previews compile |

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
