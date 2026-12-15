package com.adeelit.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/** Draws the scan widget at a 2x1 size so its look can be checked without placing it on the home screen. */
@RunWith(AndroidJUnit4::class)
class ScanWidgetRenderTest {
    @Test
    fun renderWidget() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val density = context.resources.displayMetrics.density
        val out = File(context.getExternalFilesDir(null), "scanpipe").apply { mkdirs() }
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val parent = FrameLayout(context)
            val view = RemoteViews(context.packageName, R.layout.widget_scan).apply(context, parent)
            val w = (146 * density).toInt()
            val h = (73 * density).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, w, h)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bmp))
            FileOutputStream(File(out, "widget.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}