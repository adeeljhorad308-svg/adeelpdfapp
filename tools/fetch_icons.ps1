# Downloads Google Material Symbols (Rounded, Apache 2.0) as Android vector drawables.
# Output: app/src/main/res/drawable/ic_sym_<name>.xml (outlined) and ic_sym_<name>_fill.xml (filled).
# Usage:  powershell -File tools/fetch_icons.ps1
# The android:tint attribute is removed so Compose Icon(tint = ...) controls the colour.

$outlined = @(
  "handyman","folder","settings","lock","account_circle","arrow_back","folder_open","error","description",
  "picture_as_pdf","cloud_done","smartphone","visibility","visibility_off","check_circle","share","compress",
  "edit","search","close","chevron_right","chevron_left","rotate_right","rotate_left","merge","call_split",
  "add_photo_alternate","document_scanner","imagesmode","reorder","lock_open","branding_watermark","pin",
  "signature","draw","text_snippet","cloud_sync","select_all","delete","draft","sort","more_vert","find_in_page",
  "info","restore_from_trash","photo_camera","image","arrow_upward","arrow_downward","content_copy","shield",
  "storage","palette","cleaning_services","cloud_upload","history","policy","gavel","mail","dark_mode",
  "light_mode","more_horiz","print","refresh","logout","delete_forever","speed","balance","high_quality",
  "open_in_new","check","keyboard_arrow_up","keyboard_arrow_down","drag_indicator","tune","brightness_auto",
  "fingerprint","cloud_off","apps","swap_horiz","format_size","opacity","vertical_align_bottom",
  "vertical_align_top","align_horizontal_right","splitscreen","last_page","hourglass_top","grid_view",
  "format_list_numbered","password","looks_one","format_quote","flip","add","undo","check_box","check_box_outline_blank"
)
$filled = @("handyman","folder","settings","dark_mode")

$root = Split-Path -Parent $PSScriptRoot
$out  = Join-Path $root "app\src\main\res\drawable"
$base = "https://raw.githubusercontent.com/google/material-design-icons/master/symbols/android"
$missing = @()

function Save-Icon($name, $suffix, $file) {
  $url = "$base/$name/materialsymbolsrounded/${name}_${suffix}24px.xml"
  try {
    $xml = (Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 30).Content
    $xml = [regex]::Replace($xml, '\s*android:tint="[^"]*"', '')
    [System.IO.File]::WriteAllText((Join-Path $out $file), $xml, (New-Object System.Text.UTF8Encoding($false)))
  } catch { $script:missing += "$name$suffix" }
}

foreach ($n in $outlined) { Save-Icon $n ""      "ic_sym_$n.xml" }
foreach ($n in $filled)   { Save-Icon $n "fill1_" "ic_sym_${n}_fill.xml" }

"downloaded: $($outlined.Count + $filled.Count - $missing.Count); missing: " + ($missing -join ", ")
