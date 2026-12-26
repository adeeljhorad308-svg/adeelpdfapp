package com.adeelit.pdf.core.designsystem.component

import com.adeelit.pdf.R

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme

@Composable
fun PageThumbnail(
    pageIndex: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bitmap: ImageBitmap? = null,
    /** Extra clockwise turn (0, 90, 180, 270) shown on the preview. */
    rotationDegrees: Int = 0,
    /** Number shown on the page; defaults to the page's own number. */
    label: Int = pageIndex + 1
) {
    val sideways = rotationDegrees % 180 != 0
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.707f) // A4 ratio
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(BorderStroke(borderWidth, borderColor), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Page $label",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        rotationZ = rotationDegrees.toFloat(),
                        scaleX = if (sideways) 0.707f else 1f,
                        scaleY = if (sideways) 0.707f else 1f
                    )
            )
        } else {
            Text(
                text = "$label",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isSelected) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.primary
            ) {
                androidx.compose.material3.Icon(
                    painter = androidx.compose.ui.res.painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_check),
                    contentDescription = stringResource(R.string.s_selected),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(3.dp)
                        .size(16.dp)
                )
            }
        }

        // Page pill
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp),
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
        ) {
            Text(
                text = "$label",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

/** A page of a PDF file: loads the small preview itself (cached, off the main thread) and shows [PageThumbnail]. */
@Composable
fun PdfPageThumbnail(
    uriString: String,
    pageIndex: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rotationDegrees: Int = 0,
    label: Int = pageIndex + 1
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val initial = androidx.compose.runtime.remember(uriString, pageIndex) {
        com.adeelit.pdf.core.pdf.PdfThumbnailHelper.getMemoryCached(uriString, pageIndex, 110)
    }
    val bitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        initialValue = initial, key1 = uriString, key2 = pageIndex
    ) {
        if (value == null) {
            value = com.adeelit.pdf.core.pdf.PdfThumbnailHelper.getThumbnail(context, uriString, pageIndex = pageIndex, targetWidthDp = 110)
        }
    }
    val image = bitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
    PageThumbnail(
        pageIndex = pageIndex,
        isSelected = isSelected,
        onClick = onClick,
        modifier = modifier,
        bitmap = image,
        rotationDegrees = rotationDegrees,
        label = label
    )
}

@Preview(name = "Light Mode")
@Composable
private fun PageThumbnailPreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        PageThumbnail(pageIndex = 0, isSelected = true, onClick = {})
    }
}
