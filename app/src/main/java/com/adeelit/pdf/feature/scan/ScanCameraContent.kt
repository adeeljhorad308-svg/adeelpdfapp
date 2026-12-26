package com.adeelit.pdf.feature.scan

import androidx.compose.ui.res.stringResource
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.scan.ScanCameraController
import kotlinx.coroutines.delay

private val Emerald = Color(0xFF0F9F6E)
private val EmeraldDeep = Color(0xFF0B7F58)
private val CameraBackdrop = Color(0xFF0B0D0C)

@Composable
internal fun ScanCameraContent(
    session: ScanSessionViewModel,
    state: ScanSessionState,
    onClose: () -> Unit,
    onUseGoogleScanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brightnessDesc = stringResource(R.string.a11y_camera_brightness)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val controller = remember { ScanCameraController(context) }
    var cameraError by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var showExposure by remember { mutableStateOf(false) }
    var exposureRange by remember { mutableStateOf<IntRange?>(null) }
    var exposureIndex by remember { mutableStateOf(0f) }

    DisposableEffect(controller) {
        controller.bind(
            owner = lifecycleOwner,
            onFrame = session::onFrame,
            torchOn = state.torchOn,
            onError = { cameraError = true }
        )
        onDispose { controller.release() }
    }

    LaunchedEffect(controller) {
        session.captureRequests.collect {
            try {
                val shot = controller.capture()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                session.onCaptured(shot.jpeg, shot.rotationDegrees)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                session.onCaptureFailed()
            }
        }
    }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(900)
            focusPoint = null
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { uris: List<Uri> ->
        session.importImages(uris)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CameraBackdrop)
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CameraTopBar(
                state = state,
                menuOpen = menuOpen,
                onMenuToggle = { menuOpen = it },
                onClose = onClose,
                showExposure = showExposure,
                onLight = { controller.setTorch(session.toggleTorch()) },
                onExposure = {
                    exposureRange = controller.exposureRange()
                    showExposure = !showExposure
                },
                onAuto = session::toggleAutoCapture,
                onUseGoogleScanner = { menuOpen = false; onUseGoogleScanner() }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(Dimens.RadiusMedium))
                        .pointerInput(controller) {
                            detectTapGestures { offset ->
                                focusPoint = offset
                                controller.focusAt(offset.x, offset.y)
                            }
                        }
                ) {
                    AndroidView(factory = { controller.previewView }, modifier = Modifier.fillMaxSize())
                    QuadOverlay(state = state, modifier = Modifier.fillMaxSize())
                    focusPoint?.let { FocusRing(it) }
                    HintBubble(state = state, modifier = Modifier.align(Alignment.BottomCenter))
                    val range = exposureRange
                    if (showExposure) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(Dimens.SpaceMd)
                                .clip(RoundedCornerShape(Dimens.RadiusPill))
                                .background(Color(0xB3000000))
                                .padding(horizontal = Dimens.SpaceLg),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.s_brightness), color = Color.White, fontSize = 12.sp)
                            if (range != null) {
                                Slider(
                                    value = exposureIndex,
                                    onValueChange = {
                                        exposureIndex = it
                                        controller.setExposure(it.toInt())
                                    },
                                    valueRange = range.first.toFloat()..range.last.toFloat(),
                                    colors = SliderDefaults.colors(thumbColor = Emerald, activeTrackColor = Emerald),
                                    modifier = Modifier
                                        .width(200.dp)
                                        .semantics { contentDescription = brightnessDesc }
                                )
                            } else {
                                Text("  Not supported on this camera", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                    if (state.processing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x66000000)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                }
                if (cameraError) {
                    Text(
                        text = stringResource(R.string.s_the_camera_could_not_be_started_close_ot),
                        color = Color.White,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(Dimens.SpaceXl)
                    )
                }
            }

            AutoManualToggle(autoCapture = state.autoCapture, onChange = { if (it != state.autoCapture) session.toggleAutoCapture() })
            ModeSelector(state = state, onSelect = session::setMode)

            CameraBottomBar(
                state = state,
                onImport = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onShutter = session::onShutterPressed,
                onOpenPages = { session.showReview() }
            )
        }
    }
}

@Composable
private fun CameraTopBar(
    state: ScanSessionState,
    menuOpen: Boolean,
    showExposure: Boolean,
    onMenuToggle: (Boolean) -> Unit,
    onClose: () -> Unit,
    onLight: () -> Unit,
    onExposure: () -> Unit,
    onAuto: () -> Unit,
    onUseGoogleScanner: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.TopBarHeight)
            .padding(horizontal = Dimens.SpaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(painterResource(R.drawable.ic_sym_close), contentDescription = stringResource(R.string.s_close_scanner), tint = Color.White)
        }
        Spacer(Modifier.weight(1f))
        ChipButton(
            iconRes = if (state.torchOn) R.drawable.ic_sym_flash_on else R.drawable.ic_sym_flash_off,
            label = if (state.torchOn) "Light on" else "Light off",
            description = if (state.torchOn) "Turn the camera light off" else "Turn the camera light on",
            selected = state.torchOn,
            onClick = onLight
        )
        Spacer(Modifier.width(Dimens.SpaceXs))
        ChipButton(
            iconRes = R.drawable.ic_sym_tune,
            label = stringResource(R.string.s_exposure),
            description = "Adjust camera brightness",
            selected = showExposure,
            onClick = onExposure
        )

        Box {
            IconButton(onClick = { onMenuToggle(true) }) {
                Icon(painterResource(R.drawable.ic_sym_more_vert), contentDescription = stringResource(R.string.s_more_options), tint = Color.White)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenuToggle(false) }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.s_use_google_scanner)) }, onClick = onUseGoogleScanner)
            }
        }
    }
}

@Composable
private fun ChipButton(iconRes: Int, label: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(Dimens.MinTouchTarget)
            .clip(RoundedCornerShape(Dimens.RadiusPill))
            .background(if (selected) EmeraldDeep else Color(0x33FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.SpaceMd)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = Color.White, modifier = Modifier.size(Dimens.IconInline))
        Spacer(Modifier.width(Dimens.SpaceXs))
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
@Composable
private fun QuadOverlay(state: ScanSessionState, modifier: Modifier = Modifier) {
    val target = state.liveQuad
    val ready = state.hint == CaptureHint.READY
    // Remember the last outline so it can fade out instead of vanishing, and glide between frames.
    var lastQuad by remember { mutableStateOf<com.adeelit.pdf.core.scan.DocQuad?>(null) }
    if (target != null) lastQuad = target
    val quad = lastQuad
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (target != null) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "outlineAlpha"
    )
    val spec = androidx.compose.animation.core.tween<Float>(140, easing = androidx.compose.animation.core.LinearEasing)
    val corners = quad?.toList().orEmpty()
    val animated = List(4) { i ->
        val c = corners.getOrNull(i)
        val x by androidx.compose.animation.core.animateFloatAsState(c?.x ?: 0f, spec, label = "cx$i")
        val y by androidx.compose.animation.core.animateFloatAsState(c?.y ?: 0f, spec, label = "cy$i")
        Offset(x, y)
    }
    Canvas(modifier = modifier) {
        if (quad == null || alpha <= 0.01f) return@Canvas
        val points = animated.map { Offset(it.x * size.width, it.y * size.height) }
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
            close()
        }
        val color = (if (ready) Emerald else Color.White).copy(alpha = alpha)
        drawPath(path, color.copy(alpha = alpha * (if (ready) 0.28f else 0.14f)))
        drawPath(path, color, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
        points.forEach { drawCircle(color, radius = 6.dp.toPx(), center = it) }
    }
}

@Composable
private fun FocusRing(center: Offset) {
    val density = LocalDensity.current
    val scale = remember { Animatable(1.4f) }
    LaunchedEffect(center) { scale.animateTo(1f, androidx.compose.animation.core.tween(220)) }
    val sizeDp = 64.dp
    val half = with(density) { (sizeDp / 2).toPx() }
    Box(
        modifier = Modifier
            .offset { androidx.compose.ui.unit.IntOffset((center.x - half).toInt(), (center.y - half).toInt()) }
            .size(sizeDp)
            .graphicsLayer(scaleX = scale.value, scaleY = scale.value)
            .border(BorderStroke(2.dp, Emerald), CircleShape)
    )
}

@Composable
private fun HintBubble(state: ScanSessionState, modifier: Modifier = Modifier) {
    val text = when (state.hint) {
        CaptureHint.TOO_DARK -> "It is dark. Turn on the light or add more light."
        CaptureHint.SHOW_FULL_PAGE -> "Fit the whole page inside the screen."
        CaptureHint.MOVE_CLOSER -> "Move closer so the page fills the screen."
        CaptureHint.HOLD_STEADY -> "Hold steady..."
        CaptureHint.READY -> if (state.autoCapture) "Capturing..." else "Ready. Tap the shutter."
        CaptureHint.SEARCHING -> when {
            state.mode == ScanMode.ID_CARD && state.idCardStep == 0 -> "Place the FRONT of the card inside the frame."
            state.mode == ScanMode.ID_CARD -> "Now place the BACK of the card."
            state.autoCapture -> "Point at a document. It is captured automatically."
            else -> "Point at a document and tap the shutter."
        }
    }
    Box(
        modifier = modifier
            .padding(Dimens.SpaceMd)
            .clip(RoundedCornerShape(Dimens.RadiusPill))
            .background(Color(0xB3000000))
            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = text, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
            // Shows the automatic shot coming: it fills while the page is held still.
            if (state.autoCapture && state.hint == CaptureHint.HOLD_STEADY) {
                Spacer(Modifier.height(Dimens.SpaceXs))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { state.holdProgress },
                    modifier = Modifier.width(120.dp).height(3.dp),
                    color = Emerald,
                    trackColor = Color(0x44FFFFFF)
                )
            }
        }
    }
}

@Composable
private fun ModeSelector(state: ScanSessionState, onSelect: (ScanMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.SpaceSm),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScanMode.entries.forEach { mode ->
            val selected = mode == state.mode
            Box(
                modifier = Modifier
                    .padding(horizontal = Dimens.SpaceXs)
                    .height(Dimens.MinTouchTarget)
                    .clip(RoundedCornerShape(Dimens.RadiusPill))
                    .background(if (selected) EmeraldDeep else Color.Transparent)
                    .clickable { onSelect(mode) }
                    .padding(horizontal = Dimens.SpaceLg)
                    .semantics { contentDescription = "${mode.label} mode" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.label,
                    color = if (selected) Color.White else Color(0xCCFFFFFF),
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun CameraBottomBar(
    state: ScanSessionState,
    onImport: () -> Unit,
    onShutter: () -> Unit,
    onOpenPages: () -> Unit
) {
    val takePhotoDesc = stringResource(R.string.a11y_take_photo)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.SpaceXl)
            .padding(bottom = Dimens.SpaceLg, top = Dimens.SpaceXs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .width(72.dp)
                .clickable(onClick = onImport),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(Dimens.IconContainerTool)
                    .clip(RoundedCornerShape(Dimens.RadiusMedium))
                    .background(Color(0x33FFFFFF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_sym_add_photo_alternate), contentDescription = stringResource(R.string.s_import_images_from_gallery), tint = Color.White)
            }
            Text(stringResource(R.string.s_import), color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = Dimens.SpaceXs))
        }

        Box(
            modifier = Modifier
                .size(80.dp)
                .border(BorderStroke(4.dp, Color.White), CircleShape)
                .padding(7.dp)
                .clip(CircleShape)
                .background(if (state.processing) Color(0xFF8A8F8C) else Color.White)
                .clickable(enabled = !state.processing, onClick = onShutter)
                .semantics { contentDescription = takePhotoDesc }
        )

        Box(modifier = Modifier.width(72.dp), contentAlignment = Alignment.Center) {
            if (state.pages.isNotEmpty()) {
                Column(
                    modifier = Modifier.clickable(onClick = onOpenPages),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(Dimens.IconContainerTool)
                            .clip(RoundedCornerShape(Dimens.RadiusMedium))
                            .background(EmeraldDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.pages.size.toString(),
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (state.pages.size == 1) "Page" else "Pages",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = Dimens.SpaceXs)
                    )
                }
            }
        }
    }
}

/** Clear choice between automatic capture and taking every photo yourself. */
@Composable
private fun AutoManualToggle(autoCapture: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Dimens.SpaceSm),
        horizontalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(Dimens.RadiusPill))
                .background(Color(0x33FFFFFF))
                .padding(3.dp)
        ) {
            listOf(true to "Auto capture", false to "Manual").forEach { (value, label) ->
                val selected = autoCapture == value
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(Dimens.RadiusPill))
                        .background(if (selected) EmeraldDeep else Color.Transparent)
                        .clickable { onChange(value) }
                        .padding(horizontal = Dimens.SpaceLg)
                        .semantics { contentDescription = if (value) "Auto capture mode" else "Manual capture mode" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}