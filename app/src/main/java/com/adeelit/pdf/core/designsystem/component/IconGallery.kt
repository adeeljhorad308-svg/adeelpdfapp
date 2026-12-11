package com.adeelit.pdf.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme

/** Sizes for the Adeel PDF icon system (Material Symbols Rounded, see docs/ICON_SPEC.md). */
object IconSize {
    val Sm = 18.dp   // inside chips and text rows
    val Md = 24.dp   // default
    val Lg = 32.dp   // tool tiles
    val Xl = 48.dp   // empty states (inside a 96 dp tinted circle)
}

/** Single entry point for drawable icons so size and tint stay consistent. */
@Composable
fun AdeelIcon(
    @DrawableRes id: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = IconSize.Md,
    tint: androidx.compose.ui.graphics.Color = androidx.compose.material3.LocalContentColor.current
) {
    Icon(
        painter = painterResource(id = id),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint
    )
}

private val galleryIcons: List<Pair<String, Int>> = listOf(
    "handyman" to R.drawable.ic_sym_handyman, "handyman_fill" to R.drawable.ic_sym_handyman_fill,
    "folder" to R.drawable.ic_sym_folder, "folder_fill" to R.drawable.ic_sym_folder_fill,
    "settings" to R.drawable.ic_sym_settings, "settings_fill" to R.drawable.ic_sym_settings_fill,
    "rotate_right" to R.drawable.ic_sym_rotate_right, "rotate_left" to R.drawable.ic_sym_rotate_left,
    "merge" to R.drawable.ic_sym_merge, "call_split" to R.drawable.ic_sym_call_split,
    "compress" to R.drawable.ic_sym_compress, "add_photo_alternate" to R.drawable.ic_sym_add_photo_alternate,
    "document_scanner" to R.drawable.ic_sym_document_scanner, "imagesmode" to R.drawable.ic_sym_imagesmode,
    "reorder" to R.drawable.ic_sym_reorder, "lock" to R.drawable.ic_sym_lock,
    "lock_open" to R.drawable.ic_sym_lock_open, "branding_watermark" to R.drawable.ic_sym_branding_watermark,
    "pin" to R.drawable.ic_sym_pin, "signature" to R.drawable.ic_sym_signature,
    "draw" to R.drawable.ic_sym_draw, "text_snippet" to R.drawable.ic_sym_text_snippet,
    "folder_open" to R.drawable.ic_sym_folder_open, "picture_as_pdf" to R.drawable.ic_sym_picture_as_pdf,
    "share" to R.drawable.ic_sym_share, "edit" to R.drawable.ic_sym_edit,
    "delete" to R.drawable.ic_sym_delete, "info" to R.drawable.ic_sym_info,
    "search" to R.drawable.ic_sym_search, "close" to R.drawable.ic_sym_close,
    "check_circle" to R.drawable.ic_sym_check_circle, "open_in_new" to R.drawable.ic_sym_open_in_new,
    "logout" to R.drawable.ic_sym_logout, "delete_forever" to R.drawable.ic_sym_delete_forever,
    "speed" to R.drawable.ic_sym_speed, "balance" to R.drawable.ic_sym_balance,
    "high_quality" to R.drawable.ic_sym_high_quality, "flip" to R.drawable.ic_sym_flip,
    "dark_mode" to R.drawable.ic_sym_dark_mode, "more_vert" to R.drawable.ic_sym_more_vert,
    "cloud_done" to R.drawable.ic_sym_cloud_done, "cloud_off" to R.drawable.ic_sym_cloud_off
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconGallery() {
    Surface(color = MaterialTheme.colorScheme.background) {
        FlowRow(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            galleryIcons.forEach { (name, res) ->
                Column(
                    modifier = Modifier.width(72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AdeelIcon(id = res, contentDescription = null, size = IconSize.Lg, tint = MaterialTheme.colorScheme.primary)
                    Text(text = name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@Preview(name = "Icon gallery light", widthDp = 420, heightDp = 700)
@Composable
private fun IconGalleryLight() { AdeelPdfTheme(darkTheme = false) { IconGallery() } }

@Preview(name = "Icon gallery dark", widthDp = 420, heightDp = 700)
@Composable
private fun IconGalleryDark() { AdeelPdfTheme(darkTheme = true) { IconGallery() } }
