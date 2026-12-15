package com.adeelit.pdf

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import org.junit.Test

/** Dev tool: pulls still frames out of a screen recording so they can be inspected on the PC. Not a real test. */
class VideoFramesDump {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun dump() {
        val dir = File(context.getExternalFilesDir(null), "vid")
        val video = File(dir, "in.mp4")
        if (!video.exists()) return
        val r = MediaMetadataRetriever()
        r.setDataSource(video.absolutePath)
        val durationMs = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
        val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
        val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
        val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
        Log.i("VIDFRAMES", "duration=${durationMs}ms size=${w}x$h rotation=$rot")
        val stepMs = (System.getProperty("vidstep") ?: "500").toLong()
        var t = 0L
        var i = 0
        while (t < durationMs) {
            val frame = r.getFrameAtTime(t * 1000, MediaMetadataRetriever.OPTION_CLOSEST) ?: run { t += stepMs; return@run null }
            if (frame != null) {
                val scale = 540f / maxOf(frame.width, frame.height).coerceAtLeast(1)
                val small = if (scale < 1f) Bitmap.createScaledBitmap(frame, (frame.width * scale).toInt(), (frame.height * scale).toInt(), true) else frame
                FileOutputStream(File(dir, "f%03d_%05d.jpg".format(i, t))).use { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                i++
                t += stepMs
            }
        }
        r.release()
        Log.i("VIDFRAMES", "frames=$i")
    }
}
