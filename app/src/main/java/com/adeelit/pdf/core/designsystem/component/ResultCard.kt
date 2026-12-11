package com.adeelit.pdf.core.designsystem.component

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.formatMiddleEllipsis
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.designsystem.theme.StatusSuccess
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper

@Composable
fun ResultCard(
    fileName: String,
    fileSizeText: String,
    pageCount: Int,
    fileUri: String? = null,
    onClickPreview: () -> Unit = {},
    modifier: Modifier = Modifier,
    summaryText: String? = null,
    isAlreadyOptimized: Boolean = false
) {
    val context = LocalContext.current
    val isText = fileName.endsWith(".txt", ignoreCase = true)
    val isImage = fileName.endsWith(".jpg", ignoreCase = true) || fileName.endsWith(".png", ignoreCase = true) || fileName.endsWith(".jpeg", ignoreCase = true)

    val thumbnailBitmap by produceState<Bitmap?>(initialValue = null, key1 = fileUri) {
        if (!fileUri.isNullOrEmpty() && !isText && !isImage) {
            value = PdfThumbnailHelper.getThumbnail(context, fileUri, pageIndex = 0, targetWidthDp = 240)
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(Dimens.SpaceLg)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = StatusSuccess,
                    modifier = Modifier.size(28.dp)
                )

                Spacer(modifier = Modifier.width(Dimens.SpaceMd))

                Column {
                    val headerTitle = if (isAlreadyOptimized) "Already optimized" else "Saved"
                    val subTitle = if (isAlreadyOptimized) "This file is already as small as it can get" else (summaryText ?: "Saved in Documents/Adeel PDF/")
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceLg))

            // First-page preview on clean card surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(Dimens.RadiusMedium))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(onClick = onClickPreview),
                contentAlignment = Alignment.Center
            ) {
                if (isImage && !fileUri.isNullOrEmpty()) {
                    AsyncImage(
                        model = fileUri,
                        contentDescription = fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (isText) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                } else {
                    val bitmap = thumbnailBitmap
                    if (bitmap != null && !bitmap.isRecycled) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = fileName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceMd))

            Text(
                text = formatMiddleEllipsis(fileName, 28),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val detailsStr = if (isText) {
                fileSizeText
            } else if (isImage) {
                "Image · $fileSizeText"
            } else {
                val pagesText = pluralStringResource(R.plurals.page_count_plural, pageCount, pageCount)
                "$pagesText · $fileSizeText"
            }
            Text(
                text = detailsStr,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
