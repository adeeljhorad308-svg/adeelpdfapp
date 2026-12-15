package com.adeelit.pdf.core.work

import android.content.Context
import android.net.Uri
import com.adeelit.pdf.core.common.PasswordVault
import com.adeelit.pdf.core.files.FileNameGenerator
import com.adeelit.pdf.core.files.OutputSaver
import com.adeelit.pdf.core.pdf.engine.CompressEngine
import com.adeelit.pdf.core.pdf.engine.ImagesToPdfEngine
import com.adeelit.pdf.core.pdf.engine.MergeEngine
import com.adeelit.pdf.core.pdf.engine.OcrEngine
import com.adeelit.pdf.core.pdf.engine.OrganizeEngine
import com.adeelit.pdf.core.pdf.engine.PdfToImagesEngine
import com.adeelit.pdf.core.pdf.engine.PdfToWordEngine
import com.adeelit.pdf.core.pdf.params.PdfToWordParams
import com.adeelit.pdf.core.pdf.engine.ProtectEngine
import com.adeelit.pdf.core.pdf.engine.RotateEngine
import com.adeelit.pdf.core.pdf.engine.SplitEngine
import com.adeelit.pdf.core.pdf.engine.UnlockEngine
import com.adeelit.pdf.core.pdf.params.CompressParams
import com.adeelit.pdf.core.pdf.params.CompressionLevel
import com.adeelit.pdf.core.pdf.params.ImagesToPdfParams
import com.adeelit.pdf.core.pdf.params.MergeParams
import com.adeelit.pdf.core.pdf.params.OcrParams
import com.adeelit.pdf.core.pdf.params.OrganizeParams
import com.adeelit.pdf.core.pdf.params.PdfToImagesParams
import com.adeelit.pdf.core.pdf.params.ProtectParams
import com.adeelit.pdf.core.pdf.params.RotateParams
import com.adeelit.pdf.core.pdf.params.RotationAngle
import com.adeelit.pdf.core.pdf.params.RotationTargetPages
import com.adeelit.pdf.core.pdf.params.SplitMode
import com.adeelit.pdf.core.pdf.params.SplitParams
import com.adeelit.pdf.core.pdf.params.UnlockParams
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.data.repository.FileRepository
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo
import com.adeelit.pdf.domain.model.ToolType
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.adeelit.pdf.core.pdf.engine.PageNumbersEngine
import com.adeelit.pdf.core.pdf.engine.WatermarkEngine
import com.adeelit.pdf.core.pdf.engine.SignEngine
import com.adeelit.pdf.core.pdf.params.PageNumberFormat
import com.adeelit.pdf.core.pdf.params.PageNumberPosition
import com.adeelit.pdf.core.pdf.params.PageNumbersParams
import com.adeelit.pdf.core.pdf.params.WatermarkParams
import com.adeelit.pdf.core.pdf.params.SignParams
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PdfJobRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val rotateEngine: RotateEngine,
    private val mergeEngine: MergeEngine,
    private val splitEngine: SplitEngine,
    private val compressEngine: CompressEngine,
    private val imagesToPdfEngine: ImagesToPdfEngine,
    private val protectEngine: ProtectEngine,
    private val unlockEngine: UnlockEngine,
    private val ocrEngine: OcrEngine,
    private val pdfToWordEngine: PdfToWordEngine,
    private val organizeEngine: OrganizeEngine,
    private val pdfToImagesEngine: PdfToImagesEngine,
    private val pageNumbersEngine: PageNumbersEngine,
    private val watermarkEngine: WatermarkEngine,
    private val signEngine: SignEngine,
    private val outputSaver: OutputSaver,
    private val pdfHistoryDao: PdfHistoryDao,
    private val jobNotifier: JobNotifier
) {

    suspend fun runRotateJob(
        docInfo: PdfDocumentInfo,
        angle: RotationAngle,
        targetPages: RotationTargetPages,
        customPages: String,
        password: String? = null,
        pageRotations: Map<Int, Int>? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()

        if (password != null) {
            PasswordVault.setPassword(jobId, password)
        }

        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)

            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "rotated.pdf")

            val activePassword = password ?: PasswordVault.getPassword(jobId)

            val params = RotateParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                angle = angle,
                targetPages = targetPages,
                customPages = customPages,
                password = activePassword,
                pageRotations = pageRotations
            )

            rotateEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val outputPageCount = try {
                PDDocument.load(outputFile).use { doc -> doc.numberOfPages }
            } catch (e: Exception) {
                docInfo.pageCount
            }

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.ROTATE)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.ROTATE,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = outputPageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.ROTATE.code,
                    pageCount = outputPageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing rotate job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }

    suspend fun runMergeJob(
        uris: List<Uri>,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        try {
            var totalSize = 0L
            val inputFiles = mutableListOf<File>()

            for ((index, uri) in uris.withIndex()) {
                val copied = fileRepository.copyToCache(uri, jobId, index)
                totalSize += copied.length()
                inputFiles.add(copied)
            }

            fileRepository.checkFreeStorage(totalSize)

            val outputFile = File(jobDir, "merged.pdf")
            val params = MergeParams(
                jobId = jobId,
                inputFiles = inputFiles,
                outputFile = outputFile
            )

            mergeEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val outputPageCount = try {
                PDDocument.load(outputFile).use { doc -> doc.numberOfPages }
            } catch (e: Exception) {
                0
            }

            val targetFileName = FileNameGenerator.generateName("merged_document.pdf", ToolType.MERGE)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.MERGE,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = outputPageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.MERGE.code,
                    pageCount = outputPageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing merge job")
            throw AppError.Unknown(e)
        } finally {
            jobDir.deleteRecursively()
        }
    }

    suspend fun runSplitJob(
        docInfo: PdfDocumentInfo,
        mode: SplitMode,
        customRanges: String,
        pagesPerSplit: Int,
        selectedPageIndices: Set<Int>,
        password: String? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        if (password != null) {
            PasswordVault.setPassword(jobId, password)
        }

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputSubDir = File(jobDir, "split_output")

            val activePassword = password ?: PasswordVault.getPassword(jobId)

            val params = SplitParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputDir = outputSubDir,
                mode = mode,
                customRanges = customRanges,
                pagesPerSplit = pagesPerSplit,
                selectedPageIndices = selectedPageIndices,
                password = activePassword
            )

            val resultFile = splitEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val outputPageCount = try {
                PDDocument.load(resultFile).use { doc -> doc.numberOfPages }
            } catch (e: Exception) {
                1
            }

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.SPLIT)
            val savedUri = outputSaver.saveToDocuments(resultFile, targetFileName)
            val outputSize = resultFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.SPLIT,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = outputPageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.SPLIT.code,
                    pageCount = outputPageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing split job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }

    /** Measures what each compression level would save for this file (nothing is saved or shown to the user). */
    suspend fun analyzeCompress(docInfo: PdfDocumentInfo, password: String?): com.adeelit.pdf.core.pdf.engine.CompressAnalysis = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()
        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val input = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            compressEngine.analyze(input, password)
        } finally {
            jobDir.deleteRecursively()
        }
    }
    suspend fun runCompressJob(
        docInfo: PdfDocumentInfo,
        level: CompressionLevel,
        password: String? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        if (password != null) {
            PasswordVault.setPassword(jobId, password)
        }

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "compressed.pdf")

            val activePassword = password ?: PasswordVault.getPassword(jobId)

            val params = CompressParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                level = level,
                password = activePassword
            )

            compressEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val originalSize = inputCopiedFile.length()
            val compressedSize = outputFile.length()

            val finalFileToSave = if (compressedSize < originalSize) {
                outputFile
            } else {
                inputCopiedFile
            }

            val outputPageCount = try {
                PDDocument.load(finalFileToSave).use { doc -> doc.numberOfPages }
            } catch (e: Exception) {
                docInfo.pageCount
            }

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.COMPRESS)
            val savedUri = outputSaver.saveToDocuments(finalFileToSave, targetFileName)
            val outputSize = finalFileToSave.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.COMPRESS,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = outputPageCount,
                fileSize = outputSize,
                originalFileSize = originalSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.COMPRESS.code,
                    pageCount = outputPageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing compress job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }

    suspend fun runImagesToPdfJob(
        uris: List<Uri>,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        try {
            var totalSize = 0L
            val imageFiles = mutableListOf<File>()

            for ((index, uri) in uris.withIndex()) {
                val tempFile = File(jobDir, "img_$index.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                }
                totalSize += tempFile.length()
                imageFiles.add(tempFile)
            }

            fileRepository.checkFreeStorage(totalSize)

            val outputFile = File(jobDir, "images_to_pdf.pdf")
            val params = ImagesToPdfParams(
                jobId = jobId,
                imageFiles = imageFiles,
                outputFile = outputFile
            )

            imagesToPdfEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val outputPageCount = try {
                PDDocument.load(outputFile).use { doc -> doc.numberOfPages }
            } catch (e: Exception) {
                uris.size
            }

            val targetFileName = FileNameGenerator.generateName("images_document.pdf", ToolType.IMAGES_TO_PDF)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.IMAGES_TO_PDF,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = outputPageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.IMAGES_TO_PDF.code,
                    pageCount = outputPageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing images to pdf job")
            throw AppError.Unknown(e)
        } finally {
            jobDir.deleteRecursively()
        }
    }

    suspend fun runProtectJob(
        docInfo: PdfDocumentInfo,
        ownerPassword: String,
        userPassword: String,
        allowPrinting: Boolean,
        allowExtraction: Boolean,
        password: String? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        if (password != null) {
            PasswordVault.setPassword(jobId, password)
        }

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "protected.pdf")

            val activePassword = password ?: PasswordVault.getPassword(jobId)

            val params = ProtectParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                ownerPassword = ownerPassword,
                userPassword = userPassword,
                allowPrinting = allowPrinting,
                allowExtraction = allowExtraction,
                password = activePassword
            )

            protectEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val outputPageCount = docInfo.pageCount

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.PROTECT)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.PROTECT,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = outputPageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.PROTECT.code,
                    pageCount = outputPageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing protect job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }

    suspend fun runUnlockJob(
        docInfo: PdfDocumentInfo,
        password: String,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "unlocked.pdf")

            val params = UnlockParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                password = password
            )

            unlockEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val outputPageCount = try {
                PDDocument.load(outputFile).use { doc -> doc.numberOfPages }
            } catch (e: Exception) {
                docInfo.pageCount
            }

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.UNLOCK)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.UNLOCK,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = outputPageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.UNLOCK.code,
                    pageCount = outputPageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing unlock job")
            throw AppError.Unknown(e)
        } finally {
            jobDir.deleteRecursively()
        }
    }

    suspend fun runOcrJob(
        docInfo: PdfDocumentInfo,
        password: String? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        if (password != null) {
            PasswordVault.setPassword(jobId, password)
        }

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "extracted_text.txt")

            val activePassword = password ?: PasswordVault.getPassword(jobId)

            val params = OcrParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                password = activePassword
            )

            ocrEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.OCR).replace(".pdf", ".txt")
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.OCR,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = docInfo.pageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.OCR.code,
                    pageCount = docInfo.pageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing OCR job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }

    /** Converts the PDF to an editable Word (.docx) file saved in Documents/Adeel PDF. */
    suspend fun runPdfToWordJob(
        docInfo: PdfDocumentInfo,
        password: String? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        if (password != null) {
            PasswordVault.setPassword(jobId, password)
        }

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "converted.docx")

            val activePassword = password ?: PasswordVault.getPassword(jobId)

            val params = PdfToWordParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                password = activePassword
            )

            pdfToWordEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.PDF_TO_WORD)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.PDF_TO_WORD,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = docInfo.pageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.PDF_TO_WORD.code,
                    pageCount = docInfo.pageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing PDF to Word job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }

    suspend fun runOrganizeJob(
        docInfo: PdfDocumentInfo,
        pageOrder: List<Int>,
        rotations: Map<Int, Int>,
        password: String? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        if (password != null) {
            PasswordVault.setPassword(jobId, password)
        }

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "organized.pdf")

            val activePassword = password ?: PasswordVault.getPassword(jobId)

            val params = OrganizeParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                pageOrder = pageOrder,
                rotations = rotations,
                password = activePassword
            )

            organizeEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val outputPageCount = pageOrder.size
            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.ORGANIZE)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.ORGANIZE,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = outputPageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.ORGANIZE.code,
                    pageCount = outputPageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing organize job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }

    suspend fun runPdfToImagesJob(
        docInfo: PdfDocumentInfo,
        password: String? = null,
        selectedPages: Set<Int>? = null,
        quality: Int = 85,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputSubDir = File(jobDir, "pdf_to_images_output")

            val params = PdfToImagesParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputDir = outputSubDir,
                quality = quality,
                password = password,
                originalFileName = docInfo.fileName,
                selectedPages = selectedPages
            )

            pdfToImagesEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val imageFiles = outputSubDir.listFiles()?.filter { it.isFile && it.exists() }?.sortedBy { it.name } ?: emptyList()
            if (imageFiles.isEmpty()) throw AppError.CorruptedFile

            val savedUris = outputSaver.saveToPictures(imageFiles, "Adeel PDF")
            val totalSize = imageFiles.sumOf { it.length() }
            val firstUri = savedUris.firstOrNull() ?: Uri.fromFile(imageFiles.first())
            val targetFileName = "${docInfo.fileName.substringBeforeLast(".")} (${imageFiles.size} pages)"

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.PDF_TO_IMAGES,
                outputUri = firstUri,
                outputUris = savedUris,
                localFilePath = firstUri.toString(),
                outputFileName = targetFileName,
                pageCount = docInfo.pageCount,
                fileSize = totalSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = firstUri.toString(),
                    fileUri = firstUri.toString(),
                    toolTypeCode = ToolType.PDF_TO_IMAGES.code,
                    pageCount = docInfo.pageCount,
                    fileSize = totalSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing pdf to images job")
            throw AppError.Unknown(e)
        } finally {
            jobDir.deleteRecursively()
        }
    }

    suspend fun runPageNumbersJob(
        docInfo: PdfDocumentInfo,
        position: PageNumberPosition,
        startNumber: Int,
        format: PageNumberFormat,
        password: String? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        if (password != null) PasswordVault.setPassword(jobId, password)

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "pagenumbers.pdf")

            val params = PageNumbersParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                position = position,
                startNumber = startNumber,
                format = format,
                password = password
            )

            pageNumbersEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.PAGE_NUMBERS)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.PAGE_NUMBERS,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = docInfo.pageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.PAGE_NUMBERS.code,
                    pageCount = docInfo.pageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing page numbers job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }

    suspend fun runWatermarkJob(
        docInfo: PdfDocumentInfo,
        text: String,
        fontSize: Float,
        opacity: Float,
        rotationAngleDegrees: Float,
        password: String? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        if (password != null) PasswordVault.setPassword(jobId, password)

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "watermark.pdf")

            val params = WatermarkParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                text = text,
                fontSize = fontSize,
                opacity = opacity,
                rotationAngleDegrees = rotationAngleDegrees,
                password = password
            )

            watermarkEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.WATERMARK)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.WATERMARK,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = docInfo.pageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.WATERMARK.code,
                    pageCount = docInfo.pageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing watermark job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }

    suspend fun runSignJob(
        docInfo: PdfDocumentInfo,
        signatureBitmap: android.graphics.Bitmap,
        targetPageIndex: Int,
        normX: Float,
        normY: Float,
        normWidth: Float,
        normHeight: Float,
        repeatMode: String = "SINGLE",
        password: String? = null,
        onProgress: (percent: Int, message: String) -> Unit
    ): JobOutput = withContext(Dispatchers.IO) {
        val jobId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        val jobDir = File(context.cacheDir, "work/$jobId")
        jobDir.mkdirs()

        if (password != null) PasswordVault.setPassword(jobId, password)

        try {
            fileRepository.checkFreeStorage(docInfo.fileSize)
            val inputCopiedFile = fileRepository.copyToCache(docInfo.uri, jobId, 0)
            val outputFile = File(jobDir, "signed.pdf")

            val params = com.adeelit.pdf.core.pdf.params.SignParams(
                jobId = jobId,
                inputFile = inputCopiedFile,
                outputFile = outputFile,
                signatureBitmap = signatureBitmap,
                targetPageIndex = targetPageIndex,
                normX = normX,
                normY = normY,
                normWidth = normWidth,
                normHeight = normHeight,
                repeatMode = repeatMode,
                password = password
            )

            signEngine.process(params) { percent, msg ->
                onProgress(percent, msg)
            }

            val targetFileName = FileNameGenerator.generateName(docInfo.fileName, ToolType.SIGN)
            val savedUri = outputSaver.saveToDocuments(outputFile, targetFileName)
            val outputSize = outputFile.length()

            val jobOutput = JobOutput(
                jobId = jobId,
                toolType = ToolType.SIGN,
                outputUri = savedUri,
                localFilePath = savedUri.toString(),
                outputFileName = targetFileName,
                pageCount = docInfo.pageCount,
                fileSize = outputSize,
                executionTimeMs = System.currentTimeMillis() - startTime
            )

            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = targetFileName,
                    filePath = savedUri.toString(),
                    fileUri = savedUri.toString(),
                    toolTypeCode = ToolType.SIGN.code,
                    pageCount = docInfo.pageCount,
                    fileSize = outputSize
                )
            )

            jobNotifier.notifyCompleted(jobOutput)

            jobOutput
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error executing sign job")
            throw AppError.Unknown(e)
        } finally {
            PasswordVault.clearPassword(jobId)
            jobDir.deleteRecursively()
        }
    }
}
