package com.adeelit.pdf.feature.scan

import com.adeelit.pdf.R
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.scan.DocQuad
import com.adeelit.pdf.core.scan.FrameInfo
import com.adeelit.pdf.core.scan.ScanFilter
import com.adeelit.pdf.core.scan.ScanImageProcessor
import com.adeelit.pdf.core.scan.ScanPage
import com.adeelit.pdf.core.scan.ScanQuality
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.ArrayDeque
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max

private fun defaultTitle(): String =
    "Scanned_" + java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())

enum class ScanMode(val label: String) {
    DOCUMENT("Document"),
    BATCH("Batch"),
    ID_CARD("ID card")
}

enum class ScanStage { CAMERA, REVIEW, CROP }

/** What the camera screen tells the user right now. */
enum class CaptureHint { SEARCHING, TOO_DARK, SHOW_FULL_PAGE, MOVE_CLOSER, HOLD_STEADY, READY }

data class ScanSessionState(
    val mode: ScanMode = ScanMode.DOCUMENT,
    /** True: the camera takes the photo by itself. False: manual, you press the shutter and adjust the crop. */
    val autoCapture: Boolean = true,
    /** Camera light (torch). Always off when the scanner opens; never switched on automatically. */
    val torchOn: Boolean = false,
    val liveQuad: DocQuad? = null,
    val hint: CaptureHint = CaptureHint.SEARCHING,
    /** 0..1: how long the page has been held still, towards the automatic shot. */
    val holdProgress: Float = 0f,
    val pages: List<ScanPage> = emptyList(),
    val stage: ScanStage = ScanStage.CAMERA,
    val reviewIndex: Int = 0,
    val cropPageId: String? = null,
    val processing: Boolean = false,
    /** 0 = normal, 1 = front of the ID card is done and the back is next. */
    val idCardStep: Int = 0,
    val renderProgress: Int? = null,
    /** File name of the PDF (without .pdf). The user can rename it before saving. */
    val title: String = defaultTitle(),
    val message: String? = null
)

@HiltViewModel
class ScanSessionViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val processor: ScanImageProcessor,
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private val sessionDir = File(context.cacheDir, "work/scan_session_${System.currentTimeMillis()}").apply { mkdirs() }

    private val _state = MutableStateFlow(ScanSessionState())
    val state: StateFlow<ScanSessionState> = _state.asStateFlow()

    private val _captureRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Emits when the camera should take a photo now. */
    val captureRequests: SharedFlow<Unit> = _captureRequests.asSharedFlow()

    private var previousQuad: DocQuad? = null
    private var anchor: DocQuad? = null
    private var stableSince = 0L
    private var badFrames = 0
    private var missingFrames = 0
    private var jumpFrames = 0
    private var hintCandidate: CaptureHint? = null
    private var hintCandidateFrames = 0
    private var shownHint = CaptureHint.SEARCHING
    private val sharpnessWindow = ArrayDeque<Pair<Long, Float>>()
    private var lastCaptureAt = 0L
    @Volatile private var needNewScene = false
    private var lastCapturedQuad: DocQuad? = null
    @Volatile private var manualPending = false
    @Volatile private var capturing = false
    private var idFront: ScanPage? = null
    private var saveJob: Job? = null
    private var defaultFilter = ScanFilter.ENHANCED

    init {
        viewModelScope.launch {
            val auto = preferences.scanAutoCapture.first()
            defaultFilter = runCatching { ScanFilter.valueOf(preferences.scanDefaultFilter.first()) }.getOrDefault(ScanFilter.ENHANCED)
            _state.update { it.copy(autoCapture = auto) }
        }
    }

    /** Called for every analysed camera frame (background thread). */
    fun onFrame(info: FrameInfo) {
        val current = _state.value
        if (current.stage != ScanStage.CAMERA) return

        // Only a confident outline counts as a document. Dim blobs, lamps and walls do not.
        // Hysteresis: a bit harder to start showing an outline than to keep it, so it does not blink.
        val threshold = if (previousQuad != null) KEEP_CONFIDENCE else SHOW_CONFIDENCE
        val outlineShown = info.quad != null && info.confidence >= threshold && info.area >= MIN_SHOW_AREA
        val reliable = outlineShown && info.confidence >= CAPTURE_CONFIDENCE && info.area >= MIN_CAPTURE_AREA
        val detected = if (outlineShown) info.quad else null

        val shown: DocQuad? = if (detected != null) {
            missingFrames = 0
            val p = previousQuad
            when {
                p == null -> detected
                // A sudden big jump is usually a wrong guess: only follow it if it repeats.
                detected.maxShift(p) > JUMP_SHIFT -> {
                    jumpFrames++
                    if (jumpFrames >= JUMP_CONFIRM_FRAMES) {
                        jumpFrames = 0
                        detected
                    } else {
                        p
                    }
                }
                else -> {
                    jumpFrames = 0
                    p.lerp(detected, SMOOTHING)
                }
            }
        } else {
            jumpFrames = 0
            missingFrames++
            if (missingFrames >= MISSING_KEEP_FRAMES) null else previousQuad
        }

        previousQuad = shown
        val now = info.timestampMs

        // "Held still" is judged over time, not frame by frame: the page has to stay inside a small
        // window for a moment. A hand always wobbles a little and one bad frame must not start over.
        val good = reliable && info.complete && detected != null
        if (good) {
            badFrames = 0
            val a = anchor
            if (a == null || detected == null || detected.maxShift(a) > STEADY_RADIUS) {
                anchor = detected
                stableSince = now
            } else {
                anchor = a.lerp(detected, 0.2f)
            }
        } else if (++badFrames > BAD_FRAMES_ALLOWED) {
            anchor = null
            stableSince = now
        }
        val holdMs = if (anchor != null && good) now - stableSince else 0L

        sharpnessWindow.addLast(now to info.sharpness)
        while (sharpnessWindow.isNotEmpty() && now - sharpnessWindow.first().first > SHARPNESS_WINDOW_MS) sharpnessWindow.removeFirst()
        val best = sharpnessWindow.maxOfOrNull { it.second } ?: 0f
        // The page is in focus when this frame is nearly as sharp as the best one of the last moments.
        val sharpOk = info.sharpness >= MIN_SHARPNESS && info.sharpness >= SHARP_FRACTION * best

        val lastQuad = lastCapturedQuad
        if (needNewScene && (shown == null || (lastQuad != null && shown.maxShift(lastQuad) > 0.12f))) {
            needNewScene = false
        }

        val hint = when {
            !outlineShown && info.brightness < DARK_LEVEL -> CaptureHint.TOO_DARK
            !outlineShown -> CaptureHint.SEARCHING
            !info.complete -> CaptureHint.SHOW_FULL_PAGE
            !reliable -> CaptureHint.MOVE_CLOSER
            holdMs >= HOLD_MS && sharpOk -> CaptureHint.READY
            else -> CaptureHint.HOLD_STEADY
        }
        // Text hints must not flicker: a new hint has to stay for a few frames before it is shown.
        if (hint != shownHint) {
            if (hint == hintCandidate) hintCandidateFrames++ else { hintCandidate = hint; hintCandidateFrames = 1 }
            if (hintCandidateFrames >= HINT_CONFIRM_FRAMES) {
                shownHint = hint
                hintCandidate = null
                hintCandidateFrames = 0
            }
        } else {
            hintCandidate = null
            hintCandidateFrames = 0
        }
        val progress = (holdMs.toFloat() / HOLD_MS).coerceIn(0f, 1f)
        _state.update { it.copy(liveQuad = shown, hint = shownHint, holdProgress = progress) }

        if (capturing) return

        if (manualPending && (holdMs >= MANUAL_HOLD_MS || info.motion < MOTION_STEADY) && info.sharpness >= MIN_SHARPNESS) {
            manualPending = false
            fire(now)
            return
        }
        // Normally wait until the picture is sharp; if the page has been still for a long time, shoot anyway.
        val readyToShoot = good && !needNewScene && info.motion < MOTION_LIMIT &&
            ((holdMs >= HOLD_MS && sharpOk) || (holdMs >= HOLD_MAX_MS && info.sharpness >= MIN_SHARPNESS))
        if (current.autoCapture && readyToShoot && now - lastCaptureAt > 1500) {
            fire(now)
        }
    }
    private fun fire(now: Long) {
        capturing = true
        lastCaptureAt = now
        _captureRequests.tryEmit(Unit)
    }

    /** Shutter button: waits (briefly) until the phone is still and in focus, then captures. */
    fun onShutterPressed() {
        if (capturing || manualPending) return
        if (_state.value.pages.size >= MAX_PAGES) {
            _state.update { it.copy(message = "You can scan up to $MAX_PAGES pages at a time.") }
            return
        }
        manualPending = true
        viewModelScope.launch {
            delay(900)
            if (manualPending && !capturing) {
                manualPending = false
                fire(System.currentTimeMillis())
            }
        }
    }

    fun onCaptureFailed() {
        capturing = false
        manualPending = false
        _state.update { it.copy(processing = false, message = context.getString(R.string.vm_photo_take_failed)) }
    }

    fun onCaptured(jpeg: ByteArray, rotationDegrees: Int) {
        _state.update { it.copy(processing = true) }
        val fallbackQuad = _state.value.liveQuad
        viewModelScope.launch {
            try {
                val id = UUID.randomUUID().toString()
                val captured = processor.saveCapture(jpeg, rotationDegrees, File(sessionDir, "src_$id.jpg"), hint = fallbackQuad)
                val quad = captured.quad ?: DocQuad.INSET
                // Nothing trustworthy found: let the person place the corners instead of cutting blindly.
                val needsCrop = captured.quad == null || (!captured.sure && fallbackQuad == null)
                lastCapturedQuad = quad
                needNewScene = true
                addCapturedPage(
                    ScanPage(
                        id = id,
                        sourceFile = captured.file,
                        quad = quad,
                        filter = if (_state.value.mode == ScanMode.ID_CARD) ScanFilter.ORIGINAL else defaultFilter,
                        looksBlurry = captured.looksBlurry
                    ),
                    needsCrop = needsCrop
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(message = context.getString(R.string.vm_photo_process_failed)) }
            } finally {
                capturing = false
                _state.update { it.copy(processing = false) }
            }
        }
    }

    private suspend fun addCapturedPage(page: ScanPage, needsCrop: Boolean = false) {
        when (_state.value.mode) {
            ScanMode.DOCUMENT -> _state.update {
                val pages = it.pages + page
                if (it.autoCapture && !needsCrop) {
                    it.copy(pages = pages, stage = ScanStage.REVIEW, reviewIndex = pages.lastIndex)
                } else {
                    // Manual mode: go straight to the crop editor so the corners can be set by hand.
                    it.copy(
                        pages = pages,
                        stage = ScanStage.CROP,
                        cropPageId = page.id,
                        reviewIndex = pages.lastIndex,
                        message = if (needsCrop && it.autoCapture) context.getString(R.string.vm_edges_not_found) else it.message
                    )
                }
            }
            ScanMode.BATCH -> _state.update { it.copy(pages = it.pages + page) }
            ScanMode.ID_CARD -> {
                val front = idFront
                if (front == null) {
                    idFront = page
                    _state.update { it.copy(idCardStep = 1) }
                } else {
                    val frontBitmap = processor.render(front, 1500)
                    val backBitmap = processor.render(page, 1500)
                    val outFile = File(sessionDir, "id_${UUID.randomUUID()}.jpg")
                    processor.composeIdCard(frontBitmap, backBitmap, outFile)
                    frontBitmap.recycle()
                    backBitmap.recycle()
                    idFront = null
                    val combined = ScanPage(UUID.randomUUID().toString(), outFile, DocQuad.FULL, ScanFilter.ORIGINAL)
                    _state.update {
                        val pages = it.pages + combined
                        it.copy(pages = pages, stage = ScanStage.REVIEW, reviewIndex = pages.lastIndex, idCardStep = 0)
                    }
                }
            }
        }
    }

    fun importImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _state.update { it.copy(processing = true) }
        viewModelScope.launch {
            var firstNew = -1
            var failed = 0
            var skipped = 0
            for (uri in uris) {
                if (_state.value.pages.size >= MAX_PAGES) {
                    skipped++
                    continue
                }
                try {
                    val id = UUID.randomUUID().toString()
                    val captured = processor.importImage(uri, File(sessionDir, "src_$id.jpg"))
                    val page = ScanPage(id, captured.file, captured.quad ?: DocQuad.INSET, defaultFilter, looksBlurry = false)
                    _state.update {
                        if (firstNew < 0) firstNew = it.pages.size
                        it.copy(pages = it.pages + page)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failed++
                }
            }
            _state.update {
                it.copy(
                    processing = false,
                    stage = if (firstNew >= 0) ScanStage.REVIEW else it.stage,
                    reviewIndex = if (firstNew >= 0) firstNew else it.reviewIndex,
                    message = when {
                        skipped > 0 -> "Only the first $MAX_PAGES pages were added."
                        failed > 0 -> "$failed image(s) could not be opened."
                        else -> null
                    }
                )
            }
        }
    }

    fun setMode(mode: ScanMode) {
        idFront = null
        needNewScene = false
        _state.update { it.copy(mode = mode, idCardStep = 0) }
    }

    fun toggleAutoCapture() {
        val next = !_state.value.autoCapture
        _state.update { it.copy(autoCapture = next) }
        viewModelScope.launch { preferences.setScanAutoCapture(next) }
    }

    fun toggleTorch(): Boolean {
        val next = !_state.value.torchOn
        _state.update { it.copy(torchOn = next) }
        return next
    }

    // ---- Review and edit ----

    fun showReview(index: Int = max(0, _state.value.pages.lastIndex)) =
        _state.update { it.copy(stage = ScanStage.REVIEW, reviewIndex = index.coerceIn(0, max(0, it.pages.lastIndex))) }

    fun backToCamera() {
        previousQuad = null
        anchor = null
        needNewScene = true
        _state.update { it.copy(stage = ScanStage.CAMERA) }
    }

    fun setTitle(title: String) = _state.update { it.copy(title = title) }

    /** Throws the page away and returns to the camera to shoot it again. */
    fun retake(id: String) {
        deletePage(id)
        backToCamera()
    }

    fun setReviewIndex(index: Int) = _state.update { it.copy(reviewIndex = index) }

    private fun updatePage(id: String, change: (ScanPage) -> ScanPage) =
        _state.update { s -> s.copy(pages = s.pages.map { if (it.id == id) change(it) else it }) }

    fun setFilter(id: String, filter: ScanFilter) = updatePage(id) { it.copy(filter = filter) }

    fun setAdjust(id: String, brightness: Int, contrast: Int) =
        updatePage(id) { it.copy(brightness = brightness.coerceIn(-50, 50), contrast = contrast.coerceIn(-50, 50)) }

    fun applyFilterToAll(page: ScanPage) =
        _state.update { s ->
            s.copy(pages = s.pages.map { it.copy(filter = page.filter, brightness = page.brightness, contrast = page.contrast) })
        }

    fun rotate(id: String) = updatePage(id) { it.copy(rotation = (it.rotation + 90) % 360) }

    fun setQuad(id: String, quad: DocQuad) = updatePage(id) { it.copy(quad = quad) }

    fun openCrop(id: String) = _state.update { it.copy(stage = ScanStage.CROP, cropPageId = id) }

    fun closeCrop() = _state.update { it.copy(stage = ScanStage.REVIEW, cropPageId = null) }

    suspend fun autoDetect(id: String): DocQuad? {
        val page = _state.value.pages.firstOrNull { it.id == id } ?: return null
        return processor.detect(page.sourceFile)
    }

    fun deletePage(id: String) {
        _state.update { s ->
            val pages = s.pages.filterNot { it.id == id }
            if (pages.isEmpty()) {
                s.copy(pages = pages, stage = ScanStage.CAMERA, reviewIndex = 0)
            } else {
                s.copy(pages = pages, reviewIndex = s.reviewIndex.coerceIn(0, pages.lastIndex))
            }
        }
        if (_state.value.stage == ScanStage.CAMERA) backToCamera()
    }

    suspend fun renderPreview(page: ScanPage) = processor.render(page, PREVIEW_EDGE)

    /** Small picture of [page] used in the filter carousel. */
    suspend fun renderThumbnail(page: ScanPage) = processor.render(page, THUMB_EDGE)

    fun loadSource(page: ScanPage) = processor.decodeFile(page.sourceFile, 1400)

    // ---- Save ----

    /** Renders every page to a size-budgeted JPEG and hands the files to [onDone]. */
    fun renderAllPages(onDone: (List<File>, String) -> Unit) {
        saveJob?.cancel()
        val pages = _state.value.pages
        if (pages.isEmpty()) return
        saveJob = viewModelScope.launch {
            _state.update { it.copy(renderProgress = 0) }
            try {
                val quality = ScanQuality.fromName(preferences.scanQuality.first())
                val outputs = ArrayList<File>(pages.size)
                pages.forEachIndexed { index, page ->
                    val out = File(sessionDir, "out_${index}_${page.id}.jpg")
                    processor.renderToFile(page, out, quality, pages.size)
                    outputs += out
                    _state.update { it.copy(renderProgress = ((index + 1) * 100) / pages.size) }
                }
                _state.update { it.copy(renderProgress = null) }
                onDone(outputs, _state.value.title)
            } catch (e: CancellationException) {
                _state.update { it.copy(renderProgress = null) }
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(renderProgress = null, message = context.getString(R.string.vm_pages_prepare_failed)) }
            }
        }
    }

    fun cancelRender() {
        saveJob?.cancel()
        _state.update { it.copy(renderProgress = null) }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    /** Starts a fresh scan ("Scan another"). */
    fun reset() {
        saveJob?.cancel()
        idFront = null
        previousQuad = null
        anchor = null
        needNewScene = false
        capturing = false
        manualPending = false
        sessionDir.listFiles()?.forEach { it.deleteRecursively() }
        _state.update { ScanSessionState(mode = it.mode, autoCapture = it.autoCapture, title = defaultTitle()) }
    }

    override fun onCleared() {
        saveJob?.cancel()
        sessionDir.deleteRecursively()
        super.onCleared()
    }

    private companion object {
        const val PREVIEW_EDGE = 1100
        const val THUMB_EDGE = 220
        const val MAX_PAGES = 200
        const val STEADY_RADIUS = 0.035f
        const val BAD_FRAMES_ALLOWED = 2
        const val HOLD_MS = 650L
        const val HOLD_MAX_MS = 1800L
        const val MANUAL_HOLD_MS = 250L
        const val SHARPNESS_WINDOW_MS = 2000L
        const val SHARP_FRACTION = 0.55f
        const val MOTION_STEADY = 7.0f
        const val MOTION_LIMIT = 16.0f
        const val SHOW_CONFIDENCE = 0.6f
        const val KEEP_CONFIDENCE = 0.45f
        const val SMOOTHING = 0.3f
        const val JUMP_SHIFT = 0.12f
        const val JUMP_CONFIRM_FRAMES = 3
        const val MISSING_KEEP_FRAMES = 6
        const val HINT_CONFIRM_FRAMES = 4
        const val CAPTURE_CONFIDENCE = 0.72f
        const val MIN_SHOW_AREA = 0.15f
        const val MIN_CAPTURE_AREA = 0.30f
        const val MIN_SHARPNESS = 2f
        const val DARK_LEVEL = 55f
    }
}
