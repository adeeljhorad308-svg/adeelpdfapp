package com.adeelit.pdf.feature.scan

import android.content.Context
import com.adeelit.pdf.core.scan.Corner
import com.adeelit.pdf.core.scan.DocQuad
import com.adeelit.pdf.core.scan.FrameInfo
import com.adeelit.pdf.core.scan.ScanImageProcessor
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ScanSessionOutlineTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): ScanSessionViewModel {
        val context = mockk<Context>(relaxed = true)
        every { context.cacheDir } returns File(System.getProperty("java.io.tmpdir"), "scan_vm_test").apply { mkdirs() }
        val prefs = mockk<UserPreferencesRepository>(relaxed = true)
        every { prefs.scanAutoCapture } returns flowOf(true)
        every { prefs.scanDefaultFilter } returns flowOf("ENHANCED")
        return ScanSessionViewModel(context, mockk<ScanImageProcessor>(relaxed = true), prefs)
    }

    private fun quad(shift: Float = 0f) = DocQuad(
        Corner(0.15f + shift, 0.2f), Corner(0.85f + shift, 0.2f), Corner(0.85f + shift, 0.8f), Corner(0.15f + shift, 0.8f)
    )

    private fun frame(q: DocQuad?, confidence: Float = 0.9f, t: Long) = FrameInfo(
        quad = q, sharpness = 40f, motion = 0f, confidence = confidence, area = 0.4f,
        complete = true, brightness = 150f, timestampMs = t
    )

    @Test
    fun outlineGlidesInsteadOfJumping() {
        val vm = viewModel()
        var t = 0L
        repeat(6) { vm.onFrame(frame(quad(), t = t)); t += 100 }
        val before = vm.state.value.liveQuad!!
        vm.onFrame(frame(quad(0.04f), t = t)) // a small wobble
        val after = vm.state.value.liveQuad!!
        assertThat(after.maxShift(before) < 0.02f).isTrue()
    }

    @Test
    fun oneWildFrameIsIgnoredButARepeatedMoveIsFollowed() {
        val vm = viewModel()
        var t = 0L
        repeat(6) { vm.onFrame(frame(quad(), t = t)); t += 100 }
        val steady = vm.state.value.liveQuad!!
        vm.onFrame(frame(quad(0.3f), t = t)); t += 100
        assertThat(vm.state.value.liveQuad!!.maxShift(steady) < 0.01f).isTrue()
        repeat(3) { vm.onFrame(frame(quad(0.3f), t = t)); t += 100 }
        assertThat(vm.state.value.liveQuad!!.maxShift(steady) > 0.1f).isTrue()
    }

    @Test
    fun noDocumentNeverCapturesAndShowsNoOutline() = runTest(dispatcher) {
        val vm = viewModel()
        val requests = ArrayList<Unit>()
        val job = launch { vm.captureRequests.collect { requests += it } }
        var t = 0L
        repeat(150) {
            vm.onFrame(frame(quad(), confidence = 0.2f, t = t)) // weak guesses such as a lamp or a wall
            t += 100
        }
        assertThat(vm.state.value.liveQuad).isNull()
        assertThat(requests).isEmpty()
        job.cancel()
    }

    @Test
    fun aSteadySheetIsCapturedOnce() = runTest(dispatcher) {
        val vm = viewModel()
        val requests = ArrayList<Unit>()
        val job = launch { vm.captureRequests.collect { requests += it } }
        var t = 0L
        repeat(40) { vm.onFrame(frame(quad(), t = t)); t += 100 }
        assertThat(requests).hasSize(1)
        job.cancel()
    }

    /** Frames from a hand-held phone: every corner wobbles, one frame in seven is lost, focus and blur vary. */
    private fun handHeldFrames(count: Int, seed: Long, sharpBase: Float = 30f): List<FrameInfo> {
        val rnd = java.util.Random(seed)
        return (0 until count).map { i ->
            fun j() = (rnd.nextFloat() - 0.5f) * 0.024f
            val q = DocQuad(
                Corner(0.15f + j(), 0.2f + j()), Corner(0.85f + j(), 0.2f + j()),
                Corner(0.85f + j(), 0.8f + j()), Corner(0.15f + j(), 0.8f + j())
            )
            val lost = i % 7 == 3
            FrameInfo(
                quad = q, sharpness = sharpBase * (0.35f + 0.65f * rnd.nextFloat()), motion = 3f + rnd.nextFloat() * 6f,
                confidence = if (lost) 0.3f else 0.85f, area = 0.4f, complete = true, brightness = 150f,
                timestampMs = i * 125L
            )
        }
    }

    @Test
    fun aShakyHandStillGetsTheShotWithinAFewSeconds() = runTest(dispatcher) {
        for (seed in 1L..20L) {
            val vm = viewModel()
            val requests = ArrayList<Unit>()
            val job = launch { vm.captureRequests.collect { requests += it } }
            handHeldFrames(count = 32, seed = seed).forEach { vm.onFrame(it) } // 4 seconds at 8 frames a second
            assertThat(requests.size).isAtLeast(1)
            job.cancel()
        }
    }

    @Test
    fun aBlankMarginPageWithLowDetailIsStillCaptured() = runTest(dispatcher) {
        val vm = viewModel()
        val requests = ArrayList<Unit>()
        val job = launch { vm.captureRequests.collect { requests += it } }
        handHeldFrames(count = 32, seed = 5, sharpBase = 3f).forEach { vm.onFrame(it) }
        assertThat(requests.size).isAtLeast(1)
        job.cancel()
    }

    @Test
    fun panningAcrossTheDeskDoesNotShoot() = runTest(dispatcher) {
        val vm = viewModel()
        val requests = ArrayList<Unit>()
        val job = launch { vm.captureRequests.collect { requests += it } }
        for (i in 0 until 40) {
            // the page keeps sliding sideways: 4% of the frame per frame
            val shift = ((i % 10) * 0.04f) - 0.2f
            vm.onFrame(frame(quad(shift), t = i * 125L))
        }
        assertThat(requests).isEmpty()
        job.cancel()
    }
}