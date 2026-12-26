package com.adeelit.pdf.feature.scan

import com.adeelit.pdf.R
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.files.OutputSaver
import com.adeelit.pdf.core.work.SyncWorker
import com.adeelit.pdf.core.pdf.engine.ImagesToPdfEngine
import com.adeelit.pdf.core.scan.ScanPdfWriter
import com.adeelit.pdf.core.pdf.params.ImagesToPdfParams
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class ScanUiState(
    val isSaving: Boolean = false,
    val saveProgressPercent: Int = 0,
    val savedPdfUri: Uri? = null,
    val fileName: String = "",
    val fileSizeText: String = "",
    val fileSizeBytes: Long = 0L,
    val pageCount: Int = 0,
    val savedFolderText: String = "Documents/Adeel PDF/",
    val errorMessage: String? = null
)

@HiltViewModel
class ScanViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val imagesToPdfEngine: ImagesToPdfEngine,
    private val scanPdfWriter: ScanPdfWriter,
    private val outputSaver: OutputSaver,
    private val pdfHistoryDao: PdfHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun createMultiPagePdfFromScan(imageUris: List<Uri>) {
        if (imageUris.isEmpty()) return

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSaving = true,
                saveProgressPercent = 5,
                errorMessage = null
            )
            try {
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val targetFileName = "Scanned_$timeStamp.pdf"

                val tempDir = File(context.cacheDir, "work/scans").apply { mkdirs() }
                val tempPdfFile = File(tempDir, targetFileName)

                val totalCount = imageUris.size
                val imageFiles = withContext(Dispatchers.IO) {
                    imageUris.mapIndexed { index, uri ->
                        val file = File(tempDir, "page_${index}_${System.currentTimeMillis()}.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(file).use { output ->
                                input.copyTo(output)
                            }
                        }
                        val pct = ((index + 1) * 30) / totalCount
                        _uiState.value = _uiState.value.copy(saveProgressPercent = 5 + pct)
                        file
                    }
                }

                val params = ImagesToPdfParams(
                    jobId = "scan_${System.currentTimeMillis()}",
                    imageFiles = imageFiles,
                    outputFile = tempPdfFile,
                    quality = 85
                )

                val generatedPdfFile = imagesToPdfEngine.process(params) { percent, _ ->
                    val pct = 35 + ((percent * 55) / 100)
                    _uiState.value = _uiState.value.copy(saveProgressPercent = pct)
                }

                val pageCount = imageUris.size
                val fileSize = generatedPdfFile.length()
                val formattedSize = formatFileSize(fileSize)

                _uiState.value = _uiState.value.copy(saveProgressPercent = 92)

                val savedMediaStoreUri = outputSaver.saveToDocuments(generatedPdfFile, targetFileName)

                pdfHistoryDao.insertHistory(
                    PdfHistoryEntity(
                        fileName = targetFileName,
                        filePath = "Documents/Adeel PDF/$targetFileName",
                        fileUri = savedMediaStoreUri.toString(),
                        toolTypeCode = "scan",
                        pageCount = pageCount,
                        fileSize = fileSize,
                        timestamp = System.currentTimeMillis()
                    )
                )
                SyncWorker.enqueueSync(context)

                _uiState.value = ScanUiState(
                    isSaving = false,
                    saveProgressPercent = 100,
                    savedPdfUri = savedMediaStoreUri,
                    fileName = targetFileName,
                    fileSizeText = formattedSize,
                    fileSizeBytes = fileSize,
                    pageCount = pageCount,
                    savedFolderText = "Documents/Adeel PDF/$targetFileName"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    errorMessage = e.localizedMessage ?: context.getString(R.string.vm_scan_save_failed)
                )
            }
        }
    }

    /**
     * Saves pages that the scanner already sized and compressed. The JPEGs go into the PDF
     * as they are, so quality is not lost twice and the size stays inside the budget.
     */
    fun createPdfFromPreparedPages(pageFiles: List<File>, title: String) {
        if (pageFiles.isEmpty()) return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, saveProgressPercent = 5, errorMessage = null)
            try {
                val targetFileName = safePdfName(title)
                val tempDir = File(context.cacheDir, "work/scans").apply { mkdirs() }
                val generated = scanPdfWriter.write(pageFiles, File(tempDir, targetFileName)) { percent ->
                    _uiState.value = _uiState.value.copy(saveProgressPercent = 5 + (percent * 85) / 100)
                }
                val fileSize = generated.length()
                _uiState.value = _uiState.value.copy(saveProgressPercent = 93)
                val savedUri = outputSaver.saveToDocuments(generated, targetFileName)
                pdfHistoryDao.insertHistory(
                    PdfHistoryEntity(
                        fileName = targetFileName,
                        filePath = "Documents/Adeel PDF/$targetFileName",
                        fileUri = savedUri.toString(),
                        toolTypeCode = "scan",
                        pageCount = pageFiles.size,
                        fileSize = fileSize,
                        timestamp = System.currentTimeMillis()
                    )
                )
                SyncWorker.enqueueSync(context)
                withContext(Dispatchers.IO) { generated.delete() }
                _uiState.value = ScanUiState(
                    isSaving = false,
                    saveProgressPercent = 100,
                    savedPdfUri = savedUri,
                    fileName = targetFileName,
                    fileSizeText = formatFileSize(fileSize),
                    fileSizeBytes = fileSize,
                    pageCount = pageFiles.size,
                    savedFolderText = "Documents/Adeel PDF/$targetFileName"
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                _uiState.value = _uiState.value.copy(isSaving = false)
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    errorMessage = e.localizedMessage ?: context.getString(R.string.vm_scan_save_failed)
                )
            }
        }
    }
    /** Makes a safe "<name>.pdf" from what the user typed. */
    private fun safePdfName(title: String): String {
        val cleaned = title.trim().replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "_").trim('.', ' ').take(80)
        val base = if (cleaned.isEmpty()) "Scanned_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) else cleaned
        return if (base.endsWith(".pdf", ignoreCase = true)) base else "$base.pdf"
    }

    fun processAndSaveScan(tempPdfUri: Uri, pageCount: Int) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSaving = true,
                saveProgressPercent = 20,
                errorMessage = null
            )
            try {
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val targetFileName = "Scanned_$timeStamp.pdf"

                val tempDir = File(context.cacheDir, "work/scans").apply { mkdirs() }
                val tempFile = File(tempDir, targetFileName)

                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(tempPdfUri)?.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }

                _uiState.value = _uiState.value.copy(saveProgressPercent = 60)

                val fileSize = tempFile.length()
                val formattedSize = formatFileSize(fileSize)

                val savedMediaStoreUri = outputSaver.saveToDocuments(tempFile, targetFileName)

                _uiState.value = _uiState.value.copy(saveProgressPercent = 90)

                pdfHistoryDao.insertHistory(
                    PdfHistoryEntity(
                        fileName = targetFileName,
                        filePath = "Documents/Adeel PDF/$targetFileName",
                        fileUri = savedMediaStoreUri.toString(),
                        toolTypeCode = "scan",
                        pageCount = pageCount,
                        fileSize = fileSize,
                        timestamp = System.currentTimeMillis()
                    )
                )
                SyncWorker.enqueueSync(context)

                _uiState.value = ScanUiState(
                    isSaving = false,
                    saveProgressPercent = 100,
                    savedPdfUri = savedMediaStoreUri,
                    fileName = targetFileName,
                    fileSizeText = formattedSize,
                    fileSizeBytes = fileSize,
                    pageCount = pageCount,
                    savedFolderText = "Documents/Adeel PDF/$targetFileName"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    errorMessage = e.localizedMessage ?: context.getString(R.string.vm_scan_save_failed)
                )
            }
        }
    }

    fun renameScan(newName: String) {
        val currentUri = _uiState.value.savedPdfUri ?: return
        viewModelScope.launch {
            val historyItem = pdfHistoryDao.getByFileUri(currentUri.toString())
            if (historyItem != null) {
                pdfHistoryDao.insertHistory(historyItem.copy(fileName = newName))
                _uiState.value = _uiState.value.copy(fileName = newName)
            }
        }
    }

    fun cancelSave() {
        activeJob?.cancel()
        activeJob = null
        _uiState.value = ScanUiState()
    }

    fun resetState() {
        activeJob?.cancel()
        activeJob = null
        _uiState.value = ScanUiState()
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
