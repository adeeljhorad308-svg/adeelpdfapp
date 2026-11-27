package com.adeelit.pdf.core.pdf

import android.graphics.Bitmap
import android.graphics.PointF
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import timber.log.Timber

data class DocumentQuad(
    val topLeft: PointF,
    val topRight: PointF,
    val bottomRight: PointF,
    val bottomLeft: PointF
)

object OpenCvDocumentDetector {

    init {
        try {
            if (!OpenCVLoader.initLocal()) {
                Timber.w("OpenCVLoader local init failed, attempting static init")
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to initialize OpenCVLoader")
        }
    }

    suspend fun detectDocumentQuad(bitmap: Bitmap): DocumentQuad? = withContext(Dispatchers.Default) {
        if (bitmap.isRecycled) return@withContext null

        try {
            val srcMat = Mat()
            Utils.bitmapToMat(bitmap, srcMat)

            val width = srcMat.width()
            val height = srcMat.height()

            // Downscale for fast analysis (~640px)
            val scale = 640.0 / width.coerceAtLeast(height)
            val smallMat = Mat()
            Imgproc.resize(srcMat, smallMat, Size(width * scale, height * scale))

            val grayMat = Mat()
            Imgproc.cvtColor(smallMat, grayMat, Imgproc.COLOR_RGBA2GRAY)

            val blurMat = Mat()
            Imgproc.GaussianBlur(grayMat, blurMat, Size(5.0, 5.0), 0.0)

            val cannyMat = Mat()
            Imgproc.Canny(blurMat, cannyMat, 75.0, 200.0)

            val contours = ArrayList<MatOfPoint>()
            val hierarchy = Mat()
            Imgproc.findContours(cannyMat, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)

            var maxArea = 0.0
            var bestQuad: DocumentQuad? = null

            for (contour in contours) {
                val contour2f = MatOfPoint2f(*contour.toArray())
                val approx2f = MatOfPoint2f()
                val perimeter = Imgproc.arcLength(contour2f, true)
                Imgproc.approxPolyDP(contour2f, approx2f, 0.02 * perimeter, true)

                if (approx2f.rows() == 4) {
                    val area = Imgproc.contourArea(approx2f)
                    if (area > maxArea && area > (smallMat.width() * smallMat.height() * 0.10)) {
                        maxArea = area
                        val pts = approx2f.toArray()
                        // Sort points: topLeft, topRight, bottomRight, bottomLeft
                        val sortedPts = sortQuadPoints(pts, smallMat.width().toDouble(), smallMat.height().toDouble())
                        bestQuad = DocumentQuad(
                            topLeft = PointF((sortedPts[0].x / scale).toFloat(), (sortedPts[0].y / scale).toFloat()),
                            topRight = PointF((sortedPts[1].x / scale).toFloat(), (sortedPts[1].y / scale).toFloat()),
                            bottomRight = PointF((sortedPts[2].x / scale).toFloat(), (sortedPts[2].y / scale).toFloat()),
                            bottomLeft = PointF((sortedPts[3].x / scale).toFloat(), (sortedPts[3].y / scale).toFloat())
                        )
                    }
                }
            }

            bestQuad
        } catch (e: Exception) {
            Timber.e(e, "Error detecting document quad with OpenCV")
            null
        }
    }

    suspend fun perspectiveWarp(bitmap: Bitmap, quad: DocumentQuad): Bitmap = withContext(Dispatchers.Default) {
        try {
            val srcMat = Mat()
            Utils.bitmapToMat(bitmap, srcMat)

            val srcPts = MatOfPoint2f(
                Point(quad.topLeft.x.toDouble(), quad.topLeft.y.toDouble()),
                Point(quad.topRight.x.toDouble(), quad.topRight.y.toDouble()),
                Point(quad.bottomRight.x.toDouble(), quad.bottomRight.y.toDouble()),
                Point(quad.bottomLeft.x.toDouble(), quad.bottomLeft.y.toDouble())
            )

            // Compute warp destination dimensions
            val topWidth = Math.hypot((quad.topRight.x - quad.topLeft.x).toDouble(), (quad.topRight.y - quad.topLeft.y).toDouble())
            val bottomWidth = Math.hypot((quad.bottomRight.x - quad.bottomLeft.x).toDouble(), (quad.bottomRight.y - quad.bottomLeft.y).toDouble())
            val maxWidth = Math.max(topWidth, bottomWidth).toInt().coerceAtLeast(100)

            val leftHeight = Math.hypot((quad.bottomLeft.x - quad.topLeft.x).toDouble(), (quad.bottomLeft.y - quad.topLeft.y).toDouble())
            val rightHeight = Math.hypot((quad.bottomRight.x - quad.topRight.x).toDouble(), (quad.bottomRight.y - quad.topRight.y).toDouble())
            val maxHeight = Math.max(leftHeight, rightHeight).toInt().coerceAtLeast(100)

            val dstPts = MatOfPoint2f(
                Point(0.0, 0.0),
                Point(maxWidth.toDouble() - 1, 0.0),
                Point(maxWidth.toDouble() - 1, maxHeight.toDouble() - 1),
                Point(0.0, maxHeight.toDouble() - 1)
            )

            val transform = Imgproc.getPerspectiveTransform(srcPts, dstPts)
            val dstMat = Mat(maxHeight, maxWidth, CvType.CV_8UC4)
            Imgproc.warpPerspective(srcMat, dstMat, transform, Size(maxWidth.toDouble(), maxHeight.toDouble()))

            val resultBitmap = Bitmap.createBitmap(maxWidth, maxHeight, Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(dstMat, resultBitmap)
            resultBitmap
        } catch (e: Exception) {
            Timber.e(e, "Error performing perspective warp")
            bitmap
        }
    }

    private fun sortQuadPoints(pts: Array<Point>, width: Double, height: Double): Array<Point> {
        val sorted = Array(4) { Point(0.0, 0.0) }
        val sumList = pts.map { it.x + it.y }
        val diffList = pts.map { it.y - it.x }

        sorted[0] = pts[sumList.indexOfMin()] // Top-left has min sum
        sorted[2] = pts[sumList.indexOfMax()] // Bottom-right has max sum
        sorted[1] = pts[diffList.indexOfMin()] // Top-right has min diff
        sorted[3] = pts[diffList.indexOfMax()] // Bottom-left has max diff
        return sorted
    }

    private fun List<Double>.indexOfMin(): Int = this.indexOf(this.minOrNull())
    private fun List<Double>.indexOfMax(): Int = this.indexOf(this.maxOrNull())
}
