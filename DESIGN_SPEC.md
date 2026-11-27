# Adeel PDF: Design Fix Spec (sizing, spacing, typography)

Reviewer: Claude. Measured on an Infinix X6885 (1080×2400, 420 dpi → 1 dp = 2.625 px).
Screens: `test_evidence/*.png`. Colors stay exactly as they are. This spec fixes size, spacing and consistency only.

## Root causes (why every screen looks "local")

1. **The type scale is inflated** (`core/designsystem/theme/Type.kt`):
   | Role | Now | Material 3 / target |
   |------|-----|---------------------|
   | titleLarge | 28sp Bold | **22sp SemiBold** |
   | titleMedium | 22sp Bold | **16sp SemiBold** |
   | titleSmall | 18sp SemiBold | **14sp Medium** |
   | bodyLarge | 15sp | **16sp** / 24 |
   | labelLarge | 13sp | **14sp Medium** / 20 (button text) |
   So every card title, settings row and top-bar title is 1.4× too big. Buttons use titleSmall (18sp) instead of labelLarge.
2. **Half the type roles are not defined.** headlineLarge/Medium/Small, displayMedium/Small, titleLarge... and **labelMedium**
   (used in HomeScreen.kt:446, 486) fall back to Material defaults in **Roboto**, so screens mix Inter and Roboto.
   Define ALL 15 roles with Inter.
3. **The top bar draws under the status bar.** `AdeelTopBar` sets `windowInsets = WindowInsets(0,0,0,0)`
   (AdeelTopBar.kt:35), and tool screens don't pad the status bar, so the clock overlaps "Merge PDF" / "Compress PDF".
   Use `TopAppBarDefaults.windowInsets` (the default) everywhere.
4. **271 hard-coded `.dp` values across 37 files.** There is no spacing scale, so every screen invents its own gaps.

## Tokens (create `Dimens.kt` and use only these)

```
Space: xs 4 · sm 8 · md 12 · lg 16 · xl 24 · xxl 32
Screen horizontal padding: 16dp. Gap between cards: 12dp. Gap between sections: 24dp.
Radius: small 8 (chips, thumbnails) · medium 12 (cards, fields) · large 16 (sheets top, hero) · full (buttons)
Icon: 20 (inline) · 24 (standard) · container 40 (list rows) / 48 (tool tiles)
Touch target: min 48×48dp
Buttons: height 48dp (standard), 56dp only for the single primary CTA on Welcome/Result; text = labelLarge 14sp Medium
TopBar: 64dp, title = titleLarge 22sp; large titles only on the 3 main tabs (headlineSmall 24sp)
List row: 64dp single-line / 72dp two-line, leading 40dp container
Bottom sheet: drag handle, 24dp side padding, opens FULLY expanded when it has a form (skipPartiallyExpanded = true)
Dialog: 24dp padding, title headlineSmall 24sp, body bodyMedium, buttons right-aligned [Cancel] [Action], 8dp apart
```

## Per-screen fixes (with measurements from the screenshots)

**Home (01_home.png)**
- The header "Adeel PDF" is 34sp, and there are ~50dp of empty space above it. → A 64dp top bar: logo 28dp + "Adeel PDF" titleLarge 22sp, avatar 40dp.
- The "Scan Document" hero: text at ~30sp is clipped at the card bottom. → titleMedium 16sp SemiBold + bodySmall subtitle,
  card height 112dp, icon 28dp in a 48dp circle. Scan and Open PDF the same height, 12dp gap.
- Recent file card: "0 pages" (wrong data); thumbnail missing. → a real first-page thumbnail, 120×160dp card.
- Tool tiles are 134dp tall with 22sp titles. → 2-column grid, tile 112dp: 40dp icon container, title titleSmall 14sp,
  description bodySmall 12sp, max 2 lines, 12dp internal padding.
- Category chips: 48dp tall pill chips. → M3 FilterChip 32dp tall, labelLarge, with an edge fade.
- Remove the privacy banner (owner request).

**Tool screens: Merge / Images→PDF / Compress / Rotate / Split / Protect / Unlock / OCR / Organize (03, 09, 16)**
- The title overlaps the status bar (fix the insets).
- Empty state sits at 45% of the height with a 120dp grey icon. → Center it, icon 64dp tinted primary in a 96dp container, title titleLarge, body bodyMedium, button 48dp, max width 320dp.
- Compress chips: "Strong (Smallest Size)" wraps onto 3 lines. → Use a vertical list of 3 selectable cards (radio + title + one-line description: "Best quality · ~20% smaller" etc.).
- The primary action button sits at the top of an empty screen. → A bottom-anchored action bar (16dp padding + navigation-bar inset) holding the primary button.

**Result screen (17_compress_result.png)**
- The top bar says "Adeel PDF" instead of the tool name; "File Processed Successfully!" is 30sp.
- → Title = tool name; a success header with an icon 48dp and headlineSmall "PDF compressed"; show **before → after size and % saved**;
  buttons: Primary "Open", Tonal "Share", Text "Done" in one row/stack of 48dp with 12dp gaps.

**Files (18_files.png)**
- Names cut to 6 characters ("Assign…") because the "On this device" badge sits on the name row.
- → Row: thumbnail 40×52dp, name titleSmall (1 line, ellipsis), second line "4 pages · 1.0 MB · 27 Nov" bodySmall, status as
  a small icon (cloud-done / phone) not a text pill; a trailing overflow menu only (Share moves into the menu + multi-select bar).
- Big "Recent Files" header → "Files" as headlineSmall in the top bar with Search + Sort + Select actions.

**Settings (19, 24)**
- The "Account", "Backup & Sync" section headers are ~22sp and row titles ~22sp. → Section header labelLarge 14sp in the primary color, 24dp top / 8dp bottom; row title bodyLarge 16sp, subtitle bodyMedium 14sp; rows 72dp.
- "Sign in with Google" is a full-width 48dp pill inside the account card. → Account card: avatar 48dp, name titleMedium, status line bodySmall, a tonal button "Sign in" 40dp.
- Theme chips are cut off by the bottom nav (no bottom padding). → Content bottom padding = nav bar height + 16dp.
- Remove: Cloud Sync row, Scanner "CameraX High Precision", the POS advert, the Diagnostics row (release builds).

**Welcome (28)**: good structure. Button heights are 56dp OK; text 22sp → 16sp labelLarge-bold. Fix the false copy. The feature list icon containers are 48dp, OK.

**Email sheet (29, 31)**: the sheet opens half-expanded, so the Sign Up button is hidden. → A full-screen auth screen (see the prompt, Phase 2).

**Account sheet (02)**: "Guest User" is 34sp, there is no action. → An avatar, name titleMedium, buttons "Sign in" (primary) / "Settings" (text).

**Bottom navigation**: OK size; use outlined/filled icon pairs; label labelMedium (12sp, defined in Inter).

## Acceptance

Gemini posts before/after screenshots of every screen above in light and dark, plus one at font scale 1.3,
and `grep -c "\.dp" ` per file must drop (only Dimens tokens remain in feature code).

## Settings redesign (reviewer, after signing in with a real university Google account on the phone)

Problems seen (test_evidence/phase1r2/settings_signed_in.png):
- The name shows "Adeel PDF User" and a generic icon, although the Google account has a real name and photo.
- "Sign Out" is a full-width 48dp outlined button at the top of the screen: the most prominent control on the page is a
  rarely used, semi-destructive action. There is no backup status line (requirement E).
- Section headers ("Account", "Privacy & Storage", "Appearance", "Storage & Naming") are plain 17sp black text: they
  compete with the content. "Privacy & Storage" is a paragraph-card, a different component from every other row.
  "Storage & Naming" has nothing about naming.
- Theme takes a whole 130dp card (icon + title + 3 large chips) for one setting.

Target (like Google Files / Drive settings):
```
Settings (top bar)

[Account card, 88dp]  (photo 48dp) Muhammad Adeel            >
                      70144738@student.uol.edu.pk
                      ✓ Backed up · 2 min ago      (or "Waiting for internet" / "Not backed up yet")
   → tapping the card opens Account screen: name, email, backup status, Sign out, Delete account

GENERAL                         (labelLarge 14sp, primary color, 24dp top / 8dp bottom, aligned with row text)
  Theme              System default      → dialog with 3 radio options
  Save location      Documents/Adeel PDF
  Clear cache        12.4 MB             → confirm dialog

PRIVACY & SECURITY
  App lock           Off  [switch]       → fingerprint / device PIN when the app opens (BiometricPrompt, DEVICE_CREDENTIAL)
  Privacy            How your data is handled   → screen with the privacy text
  Privacy policy / Terms of service

ABOUT
  About Adeel PDF    Version 1.1.0
  Contact support
```
- Every row is ONE component: 56dp (1 line) / 72dp (2 lines), leading icon 24dp in the same column, title bodyLarge,
  value/summary bodyMedium onSurfaceVariant, trailing value or switch right-aligned. No paragraph cards, no chip groups.
- Guest state: account card shows "Sign in with your university account" + a tonal "Sign in" button; nothing else changes.
- Sign out: inside the Account screen, a confirm dialog "Sign out? Your files stay on this phone." [Cancel] [Sign out].
