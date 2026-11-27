# ADEEL PDF — UPGRADE V2 PLAN (4 PHASES)

## Phase U1 — Audit, remove Urdu, fix output size, rebuild Compress
- **STEP 1**: Audit existing tools, TODOs, placeholders, and measure baseline output sizes.
- **STEP 2**: Remove Urdu completely (language picker, values-ur strings, font fallback).
- **STEP 3**: Implement permanent size test harness in `androidTest`.
- **STEP 4**: Fix oversized output (Images to PDF, Scan, Merge, Watermark, Page Numbers, Sign, shared `PdfOptimizer.cleanup`).
- **STEP 5**: Rebuild Compress engine (Light, Recommended, Strong, Extreme, Target size mode, side-by-side preview).

### Phase U1 Acceptance Checklist:
- [ ] No Urdu anywhere; build, lint, and all tests green.
- [ ] `docs/SIZE_REPORT.md` exists with before/after numbers for every tool.
- [ ] Images to PDF (10 photos, Balanced) ≤ 4 MB total; looks sharp at 100% zoom.
- [ ] Merge/Rotate/Split/Organize: output ≤ input × 1.05 + 50 KB.
- [ ] Compress on photo fixture: Recommended ≥ 50% smaller, Strong ≥ 70%, Extreme ≥ 80%.
- [ ] Compress on scanned fixture with Grayscale: ≥ 60% smaller.
- [ ] Target size "Under 1 MB" works on photo fixture.
- [ ] Text-only PDF never gets bigger after Compress.
- [ ] Release build passes the same size tests.

---

## Phase U2 — Design Overhaul
- Update theme per Brand Guidelines V3.0 (Emerald Deep `#0B7F58` primary).
- Update and standardize all design system components with `@Preview` (Light, Dark, Font Scale 1.5).
- Restyle Home screen (search field, 2 quick action cards, dismissible privacy card, recent row, popular 2x2, all tools 3-column grid, real AdMob test banner).
- Restyle Settings screen (collapsing top app bar, categorized SettingsGroup cards, current values shown, real clear cache size).
- Restyle Files tab & Shared Tool Flow screens.

### Phase U2 Acceptance Checklist:
- [ ] No text wraps inside buttons, chips, search field, or quick actions on 360dp-wide phone at font scale 1.0.
- [ ] Home shows: 1-line search, 2 equal quick actions, dismissible privacy note, Recent row, Popular 2x2, All tools grid, real test banner.
- [ ] No fake ad placeholder anywhere.
- [ ] Settings has no large empty top space; every row shows current value; Clear cache shows real size.
- [ ] Tool icons match their semantic meaning.
- [ ] Compose UI tests for Home search, theme switch, settings persistence.
- [ ] Accessibility Scanner clean on main screens.

---

## Phase U3 — Complete All Tools
- Complete every tool in ToolCatalog (Merge, Split, Compress, Images to PDF, Scan to PDF, PDF to Images, Organize Pages, Rotate, Protect, Unlock, Watermark, Page Numbers, Sign, Extract Text, Viewer).
- Remove all "coming soon" / "Soon" text and placeholders.
- Add engine unit tests and size tests for each tool.

### Phase U3 Acceptance Checklist:
- [ ] Every tool works end-to-end on debug and release builds.
- [ ] `grep` finds no "coming soon", "Soon", "TODO", "not implemented" in app code or strings.
- [ ] Each tool has engine tests; all green.
- [ ] Each tool passes its size budget in `docs/SIZE_REPORT.md`.
- [ ] Locked, corrupted, and huge inputs show friendly errors, never crash.

---

## Phase U4 — Recently Deleted, Backup & Final QA
- Implement Recently Deleted (trash) with 30-day auto-delete worker and undo snackbar.
- Implement Device Auto Backup config and optional end-to-end encrypted Google Drive backup (`drive.appdata` scope, PBKDF2 + AES-256-GCM).
- Full QA: regression testing, offline mode, rotation during jobs, low storage, R8 release build verification, bumping version to 1.1.0.

### Phase U4 Acceptance Checklist:
- [ ] Delete -> Recently deleted -> Restore returns file; Undo snackbar works; auto-delete job removes expired items.
- [ ] Android auto-backup config excludes trash and signatures; verified with `bmgr`.
- [ ] Drive backup: turn on, back up now, restore with correct password works; wrong password fails safely; Wi-Fi only respected.
- [ ] Without internet, every non-backup feature works offline.
- [ ] Debug and release: all tests, size budgets, and lint green.
- [ ] Privacy policy, store listing, and Data safety documentation updated.
