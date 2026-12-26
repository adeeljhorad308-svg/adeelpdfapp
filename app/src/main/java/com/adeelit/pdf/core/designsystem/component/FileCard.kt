package com.adeelit.pdf.core.designsystem.component
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper

@Composable
fun FileCard(
    fileName: String,
    pageCount: Int,
    fileSizeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fileUri: String? = null,
    isEncrypted: Boolean = false,
    badgeText: String? = null,
    actions: @Composable (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isText = fileName.endsWith(".txt", ignoreCase = true)
    val isImage = fileName.endsWith(".jpg", ignoreCase = true) || fileName.endsWith(".png", ignoreCase = true) || fileName.endsWith(".jpeg", ignoreCase = true)

    val initialBitmap = remember(fileUri, isEncrypted) {
        if (!fileUri.isNullOrEmpty() && !isText && !isImage && !isEncrypted) {
            PdfThumbnailHelper.getMemoryCached(fileUri, 0, 80)
        } else null
    }

    val pdfBitmap by produceState<Bitmap?>(initialValue = initialBitmap, key1 = fileUri, key2 = isEncrypted) {
        if (value == null && !fileUri.isNullOrEmpty() && !isText && !isImage && !isEncrypted) {
            value = PdfThumbnailHelper.getThumbnail(context, fileUri, pageIndex = 0, targetWidthDp = 80)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .pressScale()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(Dimens.SpaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 64.dp)
                    .clip(RoundedCornerShape(Dimens.RadiusSmall))
                    .background(Color.White)
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(Dimens.RadiusSmall)),
                contentAlignment = Alignment.Center
            ) {
                if (isEncrypted) {
                    Icon(
                        painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_lock),
                        contentDescription = stringResource(R.string.s_protected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                } else if (isImage && !fileUri.isNullOrEmpty()) {
                    AsyncImage(
                        model = fileUri,
                        contentDescription = fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (isText) {
                    Icon(
                        painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_description),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    val bitmap = pdfBitmap
                    if (bitmap != null && !bitmap.isRecycled) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = fileName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_picture_as_pdf),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.IconStandard)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(Dimens.SpaceMd))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = com.adeelit.pdf.core.common.cleanDisplayName(fileName),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(Dimens.SpaceXs))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val detailsText = if (isText) {
                        fileSizeText
                    } else if (isImage) {
                        "Image · $fileSizeText"
                    } else if (pageCount > 0) {
                        val pagesStr = pluralStringResource(R.plurals.page_count_plural, pageCount, pageCount)
                        "$pagesStr · $fileSizeText"
                    } else {
                        fileSizeText
                    }
                    Text(
                        text = detailsText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (badgeText != null) {
                        Spacer(modifier = Modifier.width(Dimens.SpaceSm))
                        val isCloud = badgeText == "Backed up"
                        Icon(
                            painter = painterResource(id = if (isCloud) com.adeelit.pdf.R.drawable.ic_sym_cloud_done else com.adeelit.pdf.R.drawable.ic_sym_smartphone),
                            contentDescription = badgeText,
                            tint = if (isCloud) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (actions != null) {
                Spacer(modifier = Modifier.width(Dimens.SpaceSm))
                actions()
            }
        }
    }
}

@Preview(name = "Light Mode")
@Composable
private fun FileCardPreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        FileCard(
            fileName = "Annual_Report_2025.pdf",
            pageCount = 12,
            fileSizeText = "2.4 MB",
            badgeText = "Backed up",
            onClick = {}
        )
    }
}

@Preview(name = "Dark Mode")
@Composable
private fun FileCardPreviewDark() {
    AdeelPdfTheme(darkTheme = true) {
        FileCard(
            fileName = "Invoice_ADEEL_9821.pdf",
            pageCount = 2,
            fileSizeText = "450 KB",
            badgeText = "On this device",
            onClick = {}
        )
    }
}
