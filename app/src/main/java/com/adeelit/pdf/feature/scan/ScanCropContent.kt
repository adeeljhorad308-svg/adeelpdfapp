package com.adeelit.pdf.feature.scan

import com.adeelit.pdf.R

import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.scan.Corner
import com.adeelit.pdf.core.scan.DocQuad
import kotlinx.coroutines.launch

@Composable
internal fun ScanCropContent(
    session: ScanSessionViewModel,
    state: ScanSessionState,
    modifier: Modifier = Modifier
) {
    val page = state.pages.firstOrNull { it.id == state.cropPageId }
    if (page == null) {
        session.closeCrop()
        return
    }
    val scope = rememberCoroutineScope()
    var quad by remember(page.id) { mutableStateOf(page.quad) }
    val bitmap by produceState<Bitmap?>(initialValue = null, page.id) {
        value = session.loadSource(page)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { AdeelTopBar(title = stringResource(R.string.s_crop), onBackClick = { session.closeCrop() }) },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = Dimens.ScreenPaddingHorizontal)
                    .padding(top = Dimens.SpaceSm, bottom = Dimens.SpaceMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
                    SecondaryButton(
                        text = stringResource(R.string.s_detect_edges),
                        onClick = { scope.launch { session.autoDetect(page.id)?.let { quad = it } } },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = stringResource(R.string.s_full_page),
                        onClick = { quad = DocQuad.FULL },
                        modifier = Modifier.weight(1f)
                    )
                }
                PrimaryButton(
                    text = stringResource(R.string.s_apply),
                    onClick = {
                        session.setQuad(page.id, quad)
                        session.closeCrop()
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(Color(0xFF0B0D0C)),
            contentAlignment = Alignment.Center
        ) {
            val shown = bitmap
            if (shown != null) {
                CropCanvas(bitmap = shown, quad = quad, onQuadChange = { quad = it })
            }
        }
    }
}

@Composable
private fun CropCanvas(bitmap: Bitmap, quad: DocQuad, onQuadChange: (DocQuad) -> Unit) {
    val density = LocalDensity.current
    val handlePx = with(density) { 12.dp.toPx() }
    val grabPx = with(density) { 44.dp.toPx() }
    val aspect = bitmap.width.toFloat() / bitmap.height

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(Dimens.SpaceLg),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.aspectRatio(aspect)) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.s_page_to_crop),
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            var dragged by remember { mutableStateOf(-1) }
            var working by remember { mutableStateOf(quad) }
            working = quad
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val sz = size.toSize()
                                val pts = working.toList().map { Offset(it.x * sz.width, it.y * sz.height) }
                                val nearest = pts.indices.minByOrNull { (pts[it] - start).getDistance() } ?: -1
                                dragged = if (nearest >= 0 && (pts[nearest] - start).getDistance() <= grabPx * 1.6f) nearest else -1
                            },
                            onDragEnd = { dragged = -1 },
                            onDragCancel = { dragged = -1 },
                            onDrag = { change, amount ->
                                if (dragged >= 0) {
                                    change.consume()
                                    val sz = size.toSize()
                                    val list = working.toList().toMutableList()
                                    val c = list[dragged]
                                    list[dragged] = Corner(
                                        (c.x + amount.x / sz.width).coerceIn(0f, 1f),
                                        (c.y + amount.y / sz.height).coerceIn(0f, 1f)
                                    )
                                    working = DocQuad(list[0], list[1], list[2], list[3])
                                    onQuadChange(working)
                                }
                            }
                        )
                    }
            ) {
                val pts = quad.toList().map { Offset(it.x * size.width, it.y * size.height) }
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                    close()
                }
                drawPath(path, Color(0xFF0F9F6E).copy(alpha = 0.18f))
                drawPath(path, Color(0xFF0F9F6E), style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round))
                pts.forEach {
                    drawCircle(Color.White, radius = handlePx, center = it)
                    drawCircle(Color(0xFF0F9F6E), radius = handlePx, center = it, style = Stroke(width = 2.5.dp.toPx()))
                }
            }
        }
    }
}

