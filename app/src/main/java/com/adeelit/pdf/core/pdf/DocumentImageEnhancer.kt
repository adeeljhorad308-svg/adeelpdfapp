package com.adeelit.pdf.core.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import timber.log.Timber

enum class EnhancementMode {
    ORIGINAL,
    AUTO_ENHANCE, // Magic Color: CLAHE + White Balance + Shadow Removal
    LIGHTEN,
    GRAYSCALE,
    BLACK_AND_WHITE, // Adaptive Threshold
    SHARPEN
}

object DocumentImageEnhancer {

    suspend fun enhanceImage(
        originalBitmap: Bitmap,
        mode: EnhancementMode,
        brightness: Float = 0f, // -100 to 100
        contrast: Float = 1f   // 0.5 to 2.0
    ): Bitmap = withContext(Dispatchers.Default) {
        if (originalBitmap.isRecycled) return@withContext originalBitmap

        try {
            when (mode) {
                EnhancementMode.ORIGINAL -> {
                    if (brightness == 0f && contrast == 1f) {
                        originalBitmap
                    } else {
                        applyBrightnessContrast(originalBitmap, brightness, contrast)
                    }
                }

                EnhancementMode.AUTO_ENHANCE -> {
                    // Magic Color via OpenCV: CLAHE in LAB color space
                    val srcMat = Mat()
                    Utils.bitmapToMat(originalBitmap, srcMat)

                    val labMat = Mat()
                    Imgproc.cvtColor(srcMat, labMat, Imgproc.COLOR_RGB2Lab)

                    val labChannels = ArrayList<Mat>()
                    Core.split(labMat, labChannels)

                    val clahe = Imgproc.createCLAHE(2.0, Size(8.0, 8.0))
                    clahe.apply(labChannels[0], labChannels[0])

                    Core.merge(labChannels, labMat)
                    val resultMat = Mat()
                    Imgproc.cvtColor(labMat, resultMat, Imgproc.COLOR_Lab2RGB)

                    val enhancedBitmap = Bitmap.createBitmap(originalBitmap.width, originalBitmap.height, Bitmap.Config.ARGB_8888)
                    Utils.matToBitmap(resultMat, enhancedBitmap)

                    if (brightness != 0f || contrast != 1f) {
                        applyBrightnessContrast(enhancedBitmap, brightness, contrast)
                    } else {
                        enhancedBitmap
                    }
                }

                EnhancementMode.LIGHTEN -> {
                    applyBrightnessContrast(originalBitmap, 25f, 1.15f)
                }

                EnhancementMode.GRAYSCALE -> {
                    val srcMat = Mat()
                    Utils.bitmapToMat(originalBitmap, srcMat)

                    val grayMat = Mat()
                    Imgproc.cvtColor(srcMat, grayMat, Imgproc.COLOR_RGBA2GRAY)
                    Imgproc.cvtColor(grayMat, srcMat, Imgproc.COLOR_GRAY2RGBA)

                    val grayBitmap = Bitmap.createBitmap(originalBitmap.width, originalBitmap.height, Bitmap.Config.ARGB_8888)
                    Utils.matToBitmap(srcMat, grayBitmap)
                    applyBrightnessContrast(grayBitmap, brightness, contrast)
                }

                EnhancementMode.BLACK_AND_WHITE -> {
                    // B&W Adaptive Threshold via OpenCV
                    val srcMat = Mat()
                    Utils.bitmapToMat(originalBitmap, srcMat)

                    val grayMat = Mat()
                    Imgproc.cvtColor(srcMat, grayMat, Imgproc.COLOR_RGBA2GRAY)

                    val bwMat = Mat()
                    Imgproc.adaptiveThreshold(
                        grayMat,
                        bwMat,
                        255.0,
                        Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
                        Imgproc.THRESH_BINARY,
                        15,
                        10.0
                    )

                    val rgbaMat = Mat()
                    Imgproc.cvtColor(bwMat, rgbaMat, Imgproc.COLOR_GRAY2RGBA)

                    val bwBitmap = Bitmap.createBitmap(originalBitmap.width, originalBitmap.height, Bitmap.Config.ARGB_8888)
                    Utils.matToBitmap(rgbaMat, bwBitmap)
                    bwBitmap
                }

                EnhancementMode.SHARPEN -> {
                    val srcMat = Mat()
                    Utils.bitmapToMat(originalBitmap, srcMat)

                    val kernel = Mat(3, 3, CvType.CV_32F).apply {
                        put(0, 0,
                            0.0, -1.0, 0.0,
                            -1.0, 5.0, -1.0,
                            0.0, -1.0, 0.0
                        )
                    }

                    val dstMat = Mat()
                    Imgproc.filter2D(srcMat, dstMat, srcMat.depth(), kernel)

                    val sharpBitmap = Bitmap.createBitmap(originalBitmap.width, originalBitmap.height, Bitmap.Config.ARGB_8888)
                    Utils.matToBitmap(dstMat, sharpBitmap)
                    sharpBitmap
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error applying document image enhancement")
            originalBitmap
        }
    }

    private fun applyBrightnessContrast(bitmap: Bitmap, brightness: Float, contrast: Float): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val matrix = ColorMatrix().apply {
            set(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, brightness,
                    0f, contrast, 0f, 0f, brightness,
                    0f, 0f, contrast, 0f, brightness,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return output
    }
}
