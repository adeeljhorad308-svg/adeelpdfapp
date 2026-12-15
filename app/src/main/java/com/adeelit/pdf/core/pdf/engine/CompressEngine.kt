package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import com.adeelit.pdf.core.pdf.PdfOptimizer
import com.adeelit.pdf.core.pdf.params.CompressParams
import com.adeelit.pdf.core.pdf.params.CompressionLevel
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

/** What a PDF contains that compression can act on, and what each level would save (measured, not guessed). */
data class CompressAnalysis(
    val fileSize: Long,
    val imageCount: Int,
    val imageBytes: Long,
    /** Estimated output size per level. */
    val estimatedSize: Map<CompressionLevel, Long>
) {
    /** True when images are too small a part of the file for compression to matter (a text PDF). */
    val mostlyText: Boolean get() = fileSize <= 0 || imageBytes < fileSize * 0.15
}

@Singleton
class CompressEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<CompressParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    private fun open(file: File, password: String?): PDDocument = try {
        if (!password.isNullOrEmpty()) {
            PDDocument.load(file, password, MemoryUsageSetting.setupTempFileOnly())
        } else {
            PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly())
        }
    } catch (e: InvalidPasswordException) {
        if (password.isNullOrEmpty()) throw AppError.PasswordRequired else throw AppError.WrongPassword
    } catch (e: Exception) {
        Timber.e(e, "Error loading document for compression")
        throw AppError.CorruptedFile
    }

    override suspend fun process(
        params: CompressParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!params.inputFile.exists() || params.inputFile.length() == 0L) throw AppError.CorruptedFile
        val doc = open(params.inputFile, params.password)
        try {
            val totalPages = doc.numberOfPages
            if (totalPages <= 0) throw AppError.CorruptedFile

            // One image used on many pages is converted once.
            val done = HashMap<Any, PDImageXObject?>()
            for (i in 0 until totalPages) {
                if (!currentCoroutineContext().isActive) throw AppError.Cancelled
                val page = doc.getPage(i)
                val pageLongEdgeIn = max(page.mediaBox.width, page.mediaBox.height) / 72f
                recompressResources(doc, page.resources, pageLongEdgeIn, params.level, done, 0)
                onProgress(((i + 1) * 100) / totalPages, "Compressing page ${i + 1} of $totalPages")
            }

            PdfOptimizer.cleanup(doc)
            params.outputFile.parentFile?.mkdirs()
            // PDFBox cannot re-save an encrypted document; the user supplied the password, so the output is saved unprotected.
            if (doc.isEncrypted) doc.isAllSecurityToBeRemoved = true
            doc.save(params.outputFile)
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error during PDF compression")
            throw AppError.Unknown(e)
        } finally {
            try {
                doc.close()
            } catch (e: Exception) {
                Timber.w(e, "Error closing document after compression")
            }
        }
    }

    private fun recompressResources(
        doc: PDDocument,
        resources: PDResources?,
        pageLongEdgeIn: Float,
        level: CompressionLevel,
        done: MutableMap<Any, PDImageXObject?>,
        depth: Int
    ) {
        if (resources == null) return
        for (name in resources.xObjectNames.toList()) {
            try {
                val xo = resources.getXObject(name)
                when {
                    xo is PDImageXObject -> {
                        val key: Any = xo.cosObject
                        val replacement = if (done.containsKey(key)) done[key] else recompressImage(doc, xo, pageLongEdgeIn, level).also { done[key] = it }
                        if (replacement != null) resources.put(name, replacement)
                    }
                    xo is PDFormXObject && depth < 2 -> recompressResources(doc, xo.resources, pageLongEdgeIn, level, done, depth + 1)
                }
            } catch (e: Exception) {
                Timber.w(e, "Could not compress an image on a page")
            } catch (e: OutOfMemoryError) {
                Timber.w("Skipped an image that is too large to process")
            }
        }
    }

    /** The smaller replacement for [image], or null when it should stay as it is. */
    private fun recompressImage(doc: PDDocument, image: PDImageXObject, pageLongEdgeIn: Float, level: CompressionLevel): PDImageXObject? {
        if (image.isStencil || image.softMask != null || image.mask != null) return null
        val originalBytes = image.stream.length.toLong()
        val bitmap = image.image ?: return null
        try {
            val bytes = encode(bitmap, pageLongEdgeIn, level)
            // Only keep a result that is clearly smaller; otherwise the image was already efficient.
            if (bytes.size >= originalBytes * KEEP_RATIO) return null
            return JPEGFactory.createFromStream(doc, ByteArrayInputStream(bytes))
        } finally {
            bitmap.recycle()
        }
    }

    /** JPEG bytes of [bitmap] scaled down so it is no sharper than [level] needs on a page of the given size. */
    private fun encode(bitmap: Bitmap, pageLongEdgeIn: Float, level: CompressionLevel): ByteArray {
        val maxEdge = (pageLongEdgeIn * level.dpi).roundToInt().coerceAtLeast(MIN_EDGE)
        val edge = max(bitmap.width, bitmap.height)
        val scaled = if (edge > maxEdge) {
            val k = maxEdge / edge.toFloat()
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * k).roundToInt().coerceAtLeast(1), (bitmap.height * k).roundToInt().coerceAtLeast(1), true)
        } else bitmap
        try {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, (level.quality * 100).toInt(), out)
            return out.toByteArray()
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    /**
     * Measures what each level would do: the images are read once, the biggest few are really re-encoded at
     * every level, and the saving found on them is applied to all image bytes.
     */
    suspend fun analyze(file: File, password: String?): CompressAnalysis = withContext(Dispatchers.IO) {
        val total = file.length()
        val doc = open(file, password)
        try {
            class Found(val image: PDImageXObject, val bytes: Long, val pageLongEdgeIn: Float)

            val seen = HashSet<Any>()
            val found = ArrayList<Found>()
            fun walk(res: PDResources?, longEdge: Float, depth: Int) {
                if (res == null) return
                for (name in res.xObjectNames.toList()) {
                    try {
                        val xo = res.getXObject(name)
                        if (xo is PDImageXObject && seen.add(xo.cosObject)) {
                            if (!xo.isStencil && xo.softMask == null && xo.mask == null) found += Found(xo, xo.stream.length.toLong(), longEdge)
                        } else if (xo is PDFormXObject && depth < 2) walk(xo.resources, longEdge, depth + 1)
                    } catch (e: Exception) {
                        Timber.w(e, "Could not read an image while analysing")
                    }
                }
            }
            for (i in 0 until doc.numberOfPages) {
                if (!currentCoroutineContext().isActive) throw AppError.Cancelled
                val page = doc.getPage(i)
                walk(page.resources, max(page.mediaBox.width, page.mediaBox.height) / 72f, 0)
            }
            val imageBytes = found.sumOf { it.bytes }
            val sample = found.sortedByDescending { it.bytes }.take(SAMPLE_IMAGES)
            val sampleBytes = sample.sumOf { it.bytes }.coerceAtLeast(1L)
            val estimates = HashMap<CompressionLevel, Long>()
            val levels = listOf(CompressionLevel.LIGHT, CompressionLevel.RECOMMENDED, CompressionLevel.STRONG)
            val newSampleBytes = LongArray(levels.size)
            for (s in sample) {
                val bmp = try { s.image.image } catch (e: Exception) { null } catch (e: OutOfMemoryError) { null }
                if (bmp == null) {
                    for (k in levels.indices) newSampleBytes[k] += s.bytes
                    continue
                }
                try {
                    for ((k, lv) in levels.withIndex()) {
                        val n = encode(bmp, s.pageLongEdgeIn, lv).size.toLong()
                        newSampleBytes[k] += if (n < s.bytes * KEEP_RATIO) n else s.bytes
                    }
                } finally {
                    bmp.recycle()
                }
            }
            for ((k, lv) in levels.withIndex()) {
                val ratio = newSampleBytes[k].toDouble() / sampleBytes
                val newImages = (imageBytes * ratio).toLong()
                estimates[lv] = (total - imageBytes + newImages).coerceIn(1L, total)
            }
            estimates[CompressionLevel.EXTREME] = estimates.getValue(CompressionLevel.STRONG)
            CompressAnalysis(total, found.size, imageBytes, estimates)
        } finally {
            try { doc.close() } catch (e: Exception) { Timber.w(e, "Error closing document after analysis") }
        }
    }

    private companion object {
        const val KEEP_RATIO = 0.9
        const val MIN_EDGE = 600
        const val SAMPLE_IMAGES = 6
    }
}
