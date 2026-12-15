package com.adeelit.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.adeelit.pdf.core.scan.DocumentDetector
import com.adeelit.pdf.core.scan.ScanImageProcessor
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Looks at real photos the developer pushed to files/real: dumps small grey copies and runs the scanner on them. */
@RunWith(AndroidJUnit4::class)
class RealPhotoDump {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun lumaOf(bmp: Bitmap, w: Int, h: Int): ByteArray {
        val small = Bitmap.createScaledBitmap(bmp, w, h, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        small.recycle()
        return ByteArray(w * h) { (((px[it] shr 16) and 0xFF) * 0.299f + ((px[it] shr 8) and 0xFF) * 0.587f + (px[it] and 0xFF) * 0.114f).toInt().toByte() }
    }

    @Test
    fun dump() = runBlocking {
        val dir = File(context.getExternalFilesDir(null), "real")
        val processor = ScanImageProcessor(context)
        for (f in dir.listFiles { x -> x.extension == "jpg" }.orEmpty()) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            val bmp = BitmapFactory.decodeFile(f.absolutePath, opts) ?: continue
            val ratio = bmp.width.toFloat() / bmp.height
            // upright photos only (portrait); the real photos here are already upright
            val h150 = 200
            val w150 = (200 * ratio).toInt()
            File(dir, f.nameWithoutExtension + ".l$w150" + "x$h150").writeBytes(lumaOf(bmp, w150, h150))
            val h220 = 293
            val w220 = (293 * ratio).toInt()
            File(dir, f.nameWithoutExtension + ".l$w220" + "x$h220").writeBytes(lumaOf(bmp, w220, h220))
            // Exactly what the capture path analyses (the processor's own decode and luma copy).
            val big = processor.decodeFile(f, ScanImageProcessor.SOURCE_MAX_EDGE)
            if (big != null) {
                val (lum, cw, ch) = processor.lumaOf(big, 220)
                File(dir, f.nameWithoutExtension + ".cap$cw" + "x$ch").writeBytes(lum)
                val d2 = DocumentDetector.detectDetailed(lum, cw, ch)
                Log.i("REALPHOTO", "${f.name} CAPTURE-SIZE ${cw}x$ch conf=${d2?.confidence} quad=${d2?.quad}")
                big.recycle()
            }
            val live = DocumentDetector.detectDetailed(lumaOf(bmp, w150, h150), w150, h150)
            Log.i("REALPHOTO", "${f.name} live=${live?.quad} conf=${live?.confidence} area=${live?.areaFraction} complete=${live?.complete}")
            val cap = processor.importImage(Uri.fromFile(f), File(dir, f.nameWithoutExtension + "_src.jpg"))
            Log.i("REALPHOTO", "${f.name} capture sure=${cap.sure} quad=${cap.quad}")
            bmp.recycle()
        }
    }
}