Phase 2 PASS on the phone. Small leftovers before Phase 3:
1. File size formatting: sizes under 1 KB must show bytes ("38 B"), not "0.0 KB" (Files tab, result card, FileCard). Use one shared formatter with tabular numbers.
2. Delete the old file adeel_auth_prefs.xml on app start (context.deleteSharedPreferences("adeel_auth_prefs")) so the previously cached name, email and photo are removed from existing installs.
3. At 1.5x font, tile descriptions on Home are cut without an ellipsis; set maxLines = 2 with overflow = TextOverflow.Ellipsis.
4. Check every Phase 2 screen in LIGHT theme (Rotate, Compress, Watermark, Organize, Result, Files, Settings, Home) and fix anything with low contrast or a dark-only colour.
Then commit Phase 2 as one commit. Do not start Phase 3 until I confirm.
