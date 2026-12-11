# Adeel PDF icon system (spec)

## Why
AGENTS.md section 7: icons must be Material Symbols Rounded as vector drawables, outlined when unselected, filled when selected; material-icons-extended is FORBIDDEN. Today the app imports androidx material icons in about 30 files (143 imports, dependency in app/build.gradle.kts) and uses filled default-style icons. Several metaphors are wrong and many places have no icon at all.

## Source (free, Apache 2.0)
Official Android vector drawables: https://github.com/google/material-design-icons/tree/master/symbols/android
Raw URL pattern:
- outlined: https://raw.githubusercontent.com/google/material-design-icons/master/symbols/android/<name>/materialsymbolsrounded/<name>_24px.xml
- filled:   https://raw.githubusercontent.com/google/material-design-icons/master/symbols/android/<name>/materialsymbolsrounded/<name>_fill1_24px.xml
Verified: both URLs return HTTP 200 for rotate_right. A name that returns 404 does not exist: pick the nearest valid name and note it in the report.

## Implementation rules
1. A script tools/fetch_icons.ps1 (committed) reads docs/ICON_SPEC.md names (or an array inside the script), downloads each file, and saves it as app/src/main/res/drawable/ic_sym_<name>.xml (outlined) and ic_sym_<name>_fill.xml (filled; only for icons that have a selected state). Keep the vector as downloaded (viewport 960, autoMirrored true) but remove the android:tint attribute so the Compose Icon tint controls the colour.
2. One wrapper in core/designsystem: `AdeelIcon(@DrawableRes id, contentDescription, size = IconSize.Md, tint = LocalContentColor.current)`. Sizes: Sm 18 dp (inside chips, text rows), Md 24 dp (default), Lg 32 dp (tool tiles), Xl 48 dp (empty states, inside a 96 dp tinted circle). Touch targets stay 48 dp.
3. Decorative icons next to a text label use contentDescription = null; icon-only buttons need a real contentDescription and a tooltip.
4. Colours: Emerald (primary) for active/selected, OnSurfaceVariant for inactive, status colours (Success, Warning, Error, Info) only for status icons. No new accent colours, no gradients.
5. After every usage is migrated, REMOVE `compose.material.icons.extended` from app/build.gradle.kts and libs.versions.toml, then assembleRelease must still build. Report APK size before and after (R8 should keep it equal or smaller).
6. Add "Icons: Google Material Symbols, Apache License 2.0" to the licenses/about screen.
7. Add @Preview (light and dark) of a gallery composable that shows every ic_sym icon with its name, to catch wrong or missing icons visually.

## Tool icons (fix wrong metaphors in ToolCatalog)
| Tool | Now | Use (outlined / filled) | Note |
|---|---|---|---|
| Rotate | RotateRight | rotate_right | |
| Merge | MergeType | merge | |
| Split | CallSplit | call_split | |
| Compress | Compress | compress | |
| Images to PDF | Collections | add_photo_alternate | distinct from PDF to Images |
| Scan to PDF / Scan Document | QrCodeScanner (WRONG, looks like a QR scanner) | document_scanner | one single Scan entry on Home |
| PDF to Images | CropOriginal | imagesmode | |
| Organize | Reorder | reorder | |
| Protect | Lock | lock | |
| Unlock | LockOpen | lock_open | |
| Watermark | BrandingWatermark | branding_watermark | |
| Page Numbers | FormatListNumbered | pin | pin shows a number badge, clearer than a list |
| Sign | Draw | signature | |
| Extract Text (OCR) | ShortText (two lines, unclear) | text_snippet | |
| PDF Viewer / Open PDF | PictureAsPdf | folder_open (Open PDF) | |

## Where icons are MISSING today (add them)
| Screen | Add |
|---|---|
| Rotate | chips: rotate_left, rotate_right, and "180" with `flip`; page chips with `select_all`, `filter_1`..: keep text, icon Sm |
| Split | mode chips: `call_split` (Custom), `splitscreen` (Every N), `format_list_numbered` for ranges field |
| Compress | each quality card gets a leading icon: `speed` (Small file), `balance` (Balanced), `high_quality` (Best quality) |
| Protect | password field leading `lock`; permission rows leading `print` and `content_copy`; strength hint with `shield` |
| Watermark | slider labels get `opacity`, `format_size`, `rotate_right`; text field leading `branding_watermark` |
| Page Numbers | position chips with `align_vertical_bottom`, `align_horizontal_right`, `align_vertical_top`; format chips leading `pin` |
| Sign | "Draw new" `draw`, "Your signature" `signature`, page choice `description`, `select_all`, `last_page` |
| OCR | `text_snippet` in the hint; result Copy `content_copy`, Share `share` (already) |
| Result screen | Open button leading `open_in_new`; Done `check`; Rename `edit`; Compress chip `compress`; saved-location line `folder`; status `check_circle` |
| Processing | step icon changes with the stage (`hourglass_top`, `check_circle`), Cancel `close` |
| Files | header: `folder_open` (open file), `sort`, `delete`, all with tooltip labels; filter chips: All `apps`, Scanned `document_scanner`, Merged `merge`, Compressed `compress`, Converted `swap_horiz`; row type icons: pdf `picture_as_pdf`, locked `lock`, text `text_snippet`, image `image`; row menu: `share`, `edit`, `info`, `delete`; not on phone `cloud_off`; synced `cloud_done`; sync/backup state `cloud_upload` |
| Viewer | toolbar: back `arrow_back`, night `dark_mode` / `light_mode` (filled when on), search `search`, more `more_vert`; overflow items: `format_list_numbered` Jump to page, `info` File info, `grid_view` Pages; bottom bar: compress, `call_split`, `rotate_right`, `share`, `more_horiz` |
| Home | bottom nav: Tools `handyman`, Files `folder`, Settings `settings` (outlined when unselected, filled when selected); search `search`, clear `close`; scan hero `document_scanner`; open hero `folder_open`; group titles get a small Sm icon |
| Settings | Theme `palette` and dialog options `brightness_auto`, `light_mode`, `dark_mode`; Recently Deleted `delete`; Save location `folder`; Clear cache `cleaning_services`; Export `cloud_upload`; Restore `history`; App Lock `fingerprint`; Privacy `shield`; Policy `policy`; Terms `gavel`; About `info`; Support `mail` |
| Account sheet | Sign out `logout`; Delete account `delete_forever` (error colour) |
| Auth | email field `mail`, password `lock`, show/hide `visibility`/`visibility_off`; Google button uses the official multicolour G (not a Material Symbol) |
| Dialogs/Snackbars | success `check_circle`, warning `warning`, error `error`, info `info` as leading icons |
| Empty states | big Xl icon in a 96 dp tinted circle, using the icon of that tool (Files empty `folder_open`, no recent files `history`) |
| Drag handles / reorder | `drag_indicator`; Move up `keyboard_arrow_up`, Move down `keyboard_arrow_down` |

## Acceptance (Claude checks on the phone)
- No tool uses a QR icon; Scan has one entry; every chip and option row listed above has an icon; icons are Rounded style (soft terminals), consistent 24 dp, optical alignment with text.
- Selected bottom-nav item is filled, others outlined.
- Build has no material-icons-extended dependency; assembleRelease OK; APK size reported.
- Gallery preview shows no blank or placeholder icon.
