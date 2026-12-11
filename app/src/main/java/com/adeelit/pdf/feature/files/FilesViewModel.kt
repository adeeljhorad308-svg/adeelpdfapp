package com.adeelit.pdf.feature.files

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.files.FileAvailabilityChecker
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.dao.TrashDao
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.data.local.entity.TrashEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class FileHistoryUiItem(
    val entity: PdfHistoryEntity,
    val parsedUri: Uri,
    val fileSizeText: String,
    val formattedDate: String,
    val toolLabel: String,
    val dateGroup: DateGroup,
    val isMissingOnPhone: Boolean = false
)

enum class DateGroup(val title: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    EARLIER("Earlier")
}

enum class FileCategoryFilter(val code: String, val title: String) {
    ALL("all", "All"),
    SCAN("scan", "Scanned"),
    MERGE("merge", "Merged"),
    COMPRESS("compress", "Compressed"),
    CONVERTED("images_to_pdf", "Converted")
}

enum class SortOption(val title: String) {
    DATE_DESC("Date (Newest)"),
    NAME_ASC("Name (A-Z)"),
    SIZE_DESC("Size (Largest)")
}

@HiltViewModel
class FilesViewModel @Inject constructor(
    application: Application,
    private val pdfHistoryDao: PdfHistoryDao,
    private val trashDao: TrashDao,
    private val fileAvailabilityChecker: FileAvailabilityChecker
) : AndroidViewModel(application) {

    init {
        purgeExpiredTrash()
        observeHistoryAvailability()
    }

    private fun observeHistoryAvailability() {
        viewModelScope.launch {
            pdfHistoryDao.getAllHistoryFlow().collect { history ->
                refreshAvailability(history)
            }
        }
    }

    fun onResume() {
        fileAvailabilityChecker.invalidate()
        refreshAvailability()
    }

    fun refreshAvailability(historyList: List<PdfHistoryEntity>? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val items = historyList ?: pdfHistoryDao.getAllHistoryFlow().first()
            val newMap = items.associate { item ->
                item.id to fileAvailabilityChecker.checkExists(item.id, item.filePath, item.fileUri)
            }
            _availabilityMap.value = newMap
        }
    }

    private fun purgeExpiredTrash() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val currentTime = System.currentTimeMillis()
                val expired = trashDao.getExpiredItems(currentTime)
                expired.forEach { item ->
                    val success = deleteRealFile(context, item)
                    if (success) {
                        trashDao.deleteById(item.id)
                        markCloudTombstone(item.uuid)
                    } else {
                        Timber.e("Auto-purge failed to delete real file for ${item.displayName}")
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to purge expired trash items")
            }
        }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(FileCategoryFilter.ALL)
    val selectedFilter: StateFlow<FileCategoryFilter> = _selectedFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _isTrashViewActive = MutableStateFlow(false)
    val isTrashViewActive: StateFlow<Boolean> = _isTrashViewActive.asStateFlow()

    private val _selectedItemIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedItemIds: StateFlow<Set<String>> = _selectedItemIds.asStateFlow()

    private val _availabilityMap = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    val historyUiList: StateFlow<List<FileHistoryUiItem>> = combine(
        pdfHistoryDao.getAllHistoryFlow(),
        _searchQuery,
        _selectedFilter,
        _sortOption,
        _availabilityMap
    ) { history, query, filter, sort, availabilityMap ->
        var list = history

        if (filter != FileCategoryFilter.ALL) {
            list = list.filter {
                if (filter == FileCategoryFilter.CONVERTED) {
                    it.toolTypeCode.equals("images_to_pdf", ignoreCase = true) || it.toolTypeCode.equals("pdf_to_images", ignoreCase = true)
                } else {
                    it.toolTypeCode.equals(filter.code, ignoreCase = true)
                }
            }
        }

        if (query.isNotBlank()) {
            list = list.filter { it.fileName.contains(query, ignoreCase = true) }
        }

        list = when (sort) {
            SortOption.DATE_DESC -> list.sortedByDescending { it.timestamp }
            SortOption.NAME_ASC -> list.sortedBy { it.fileName.lowercase() }
            SortOption.SIZE_DESC -> list.sortedByDescending { it.fileSize }
        }

        list.map { item ->
            val isExists = availabilityMap[item.id] ?: true
            var effectiveSize = item.fileSize
            if (effectiveSize <= 0L) {
                try {
                    val file = File(item.filePath)
                    if (file.exists() && file.length() > 0L) {
                        effectiveSize = file.length()
                    } else {
                        val uri = Uri.parse(item.fileUri)
                        val pfd = getApplication<Application>().contentResolver.openFileDescriptor(uri, "r")
                        pfd?.use {
                            if (it.statSize > 0L) {
                                effectiveSize = it.statSize
                            }
                        }
                        if (effectiveSize <= 0L) {
                            getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                                val available = stream.available().toLong()
                                if (available > 0L) effectiveSize = available
                            }
                        }
                    }
                } catch (_: Exception) {}

                if (effectiveSize > 0L) {
                    viewModelScope.launch(Dispatchers.IO) {
                        pdfHistoryDao.updateFileDetails(
                            id = item.id,
                            newName = item.fileName,
                            newPath = item.filePath,
                            newUri = item.fileUri,
                            fileSize = effectiveSize,
                            pageCount = item.pageCount
                        )
                    }
                }
            }

            val updatedEntity = if (effectiveSize != item.fileSize) item.copy(fileSize = effectiveSize) else item

            FileHistoryUiItem(
                entity = updatedEntity,
                parsedUri = Uri.parse(item.fileUri),
                fileSizeText = formatSize(effectiveSize),
                formattedDate = formatShortDate(item.timestamp),
                toolLabel = getToolLabel(item.toolTypeCode),
                dateGroup = getDateGroup(item.timestamp),
                isMissingOnPhone = !isExists
            )
        }
    }
    .flowOn(Dispatchers.Default)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val trashList: StateFlow<List<TrashEntity>> = combine(
        trashDao.getAllTrashFlow(),
        _searchQuery
    ) { trash, query ->
        if (query.isNotBlank()) {
            trash.filter { it.displayName.contains(query, ignoreCase = true) }
        } else {
            trash
        }
    }
    .flowOn(Dispatchers.Default)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFilterChanged(filter: FileCategoryFilter) {
        _selectedFilter.value = filter
    }

    fun onSortChanged(sort: SortOption) {
        _sortOption.value = sort
    }

    fun setTrashViewActive(active: Boolean) {
        _isTrashViewActive.value = active
    }

    fun toggleItemSelection(id: String) {
        _selectedItemIds.update { set ->
            if (set.contains(id)) set - id else set + id
        }
    }

    fun selectAll(allItems: List<PdfHistoryEntity>) {
        _selectedItemIds.value = allItems.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedItemIds.value = emptySet()
    }

    fun renameFile(context: Context, item: PdfHistoryEntity, newNameWithExt: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val sanitizedName = if (newNameWithExt.endsWith(".pdf", ignoreCase = true)) {
                newNameWithExt
            } else {
                "$newNameWithExt.pdf"
            }
            var newPath = item.filePath
            var newUri = item.fileUri

            if (item.fileUri.startsWith("content://")) {
                try {
                    val contentUri = Uri.parse(item.fileUri)
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, sanitizedName)
                    }
                    val updatedRows = context.contentResolver.update(contentUri, values, null, null)
                    if (updatedRows > 0) {
                        if (!newPath.startsWith("/")) {
                            val lastSlash = newPath.lastIndexOf('/')
                            if (lastSlash != -1) {
                                newPath = newPath.substring(0, lastSlash + 1) + sanitizedName
                            } else {
                                newPath = sanitizedName
                            }
                        }
                    }
                } catch (e: Exception) {
                    Timber.w(e, "Could not rename content URI directly")
                }
            } else if (item.filePath.startsWith("/")) {
                val file = File(item.filePath)
                if (file.exists()) {
                    val parent = file.parentFile
                    if (parent != null) {
                        val newFile = File(parent, sanitizedName)
                        if (file.renameTo(newFile)) {
                            newPath = newFile.absolutePath
                            newUri = Uri.fromFile(newFile).toString()
                        }
                    }
                }
            }

            pdfHistoryDao.updateFileNameAndPath(
                id = item.id,
                newName = sanitizedName,
                newPath = newPath,
                newUri = newUri
            )
            fileAvailabilityChecker.invalidate(item.id)
            refreshAvailability()
        }
    }

    fun deleteToTrash(item: PdfHistoryEntity, onUndoAvailable: (TrashEntity) -> Unit) {
        viewModelScope.launch {
            val trashEntity = TrashEntity(
                uuid = item.id,
                displayName = item.fileName,
                originalPath = item.filePath,
                fileUri = item.fileUri,
                pageCount = item.pageCount,
                sizeBytes = item.fileSize
            )
            trashDao.insertTrash(trashEntity)
            pdfHistoryDao.deleteById(item.id)
            fileAvailabilityChecker.invalidate(item.id)
            refreshAvailability()
            onUndoAvailable(trashEntity)
        }
    }

    fun deleteSelectedToTrash(items: List<PdfHistoryEntity>, onUndoAvailable: (List<TrashEntity>) -> Unit) {
        viewModelScope.launch {
            val createdTrashEntities = mutableListOf<TrashEntity>()
            items.forEach { item ->
                val trashEntity = TrashEntity(
                    uuid = item.id,
                    displayName = item.fileName,
                    originalPath = item.filePath,
                    fileUri = item.fileUri,
                    pageCount = item.pageCount,
                    sizeBytes = item.fileSize
                )
                trashDao.insertTrash(trashEntity)
                pdfHistoryDao.deleteById(item.id)
                fileAvailabilityChecker.invalidate(item.id)
                createdTrashEntities.add(trashEntity)
            }
            clearSelection()
            refreshAvailability()
            onUndoAvailable(createdTrashEntities)
        }
    }

    fun restoreFromTrash(trashEntity: TrashEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val historyItem = PdfHistoryEntity(
                id = trashEntity.uuid.ifEmpty { UUID.randomUUID().toString() },
                fileName = trashEntity.displayName,
                filePath = trashEntity.originalPath,
                fileUri = trashEntity.fileUri.ifEmpty { trashEntity.originalPath },
                toolTypeCode = "restored",
                pageCount = trashEntity.pageCount,
                fileSize = trashEntity.sizeBytes,
                timestamp = System.currentTimeMillis()
            )
            pdfHistoryDao.insertHistory(historyItem)
            trashDao.deleteById(trashEntity.id)
            fileAvailabilityChecker.invalidate(historyItem.id)
            refreshAvailability()
        }
    }

    private suspend fun deleteRealFile(context: Context, trashEntity: TrashEntity): Boolean = withContext(Dispatchers.IO) {
        try {
            var contentDeleteSuccess = false
            val uriString = trashEntity.fileUri.takeIf { it.isNotBlank() } ?: trashEntity.originalPath
            if (uriString.startsWith("content://")) {
                try {
                    val uri = Uri.parse(uriString)
                    val rows = context.contentResolver.delete(uri, null, null)
                    if (rows > 0) {
                        contentDeleteSuccess = true
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to delete content URI: $uriString")
                }
            }

            if (!contentDeleteSuccess && trashEntity.originalPath.startsWith("/")) {
                val file = File(trashEntity.originalPath)
                if (file.exists()) {
                    file.delete()
                }
            }

            val stillExists = fileAvailabilityChecker.computeExists(trashEntity.originalPath, trashEntity.fileUri)
            !stillExists
        } catch (e: Exception) {
            Timber.e(e, "Error deleting real file for ${trashEntity.displayName}")
            false
        }
    }

    fun permanentlyDeleteTrash(context: Context, trashEntity: TrashEntity, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = deleteRealFile(context, trashEntity)
            if (success) {
                trashDao.deleteById(trashEntity.id)
                markCloudTombstone(trashEntity.uuid)
                withContext(Dispatchers.Main) {
                    onSuccess()
                }
            } else {
                Timber.e("Couldn't delete the real file for ${trashEntity.displayName}")
                withContext(Dispatchers.Main) {
                    onError("Couldn't delete the file")
                }
            }
        }
    }

    fun permanentlyDeleteSelectedTrash(context: Context, items: List<TrashEntity>, onSuccess: (Int) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            var deletedCount = 0
            var hasError = false
            items.forEach { trashEntity ->
                val success = deleteRealFile(context, trashEntity)
                if (success) {
                    trashDao.deleteById(trashEntity.id)
                    markCloudTombstone(trashEntity.uuid)
                    deletedCount++
                } else {
                    hasError = true
                    Timber.e("Couldn't delete the real file for ${trashEntity.displayName}")
                }
            }
            withContext(Dispatchers.Main) {
                clearSelection()
                if (hasError && deletedCount == 0) {
                    onError("Couldn't delete the file(s)")
                } else {
                    onSuccess(deletedCount)
                }
            }
        }
    }

    fun emptyTrash(context: Context, onSuccess: (Int) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val allTrash = trashDao.getAllTrashFlow().first()
            var deletedCount = 0
            var hasError = false
            allTrash.forEach { trashEntity ->
                val success = deleteRealFile(context, trashEntity)
                if (success) {
                    trashDao.deleteById(trashEntity.id)
                    markCloudTombstone(trashEntity.uuid)
                    deletedCount++
                } else {
                    hasError = true
                    Timber.e("Couldn't delete the real file for ${trashEntity.displayName}")
                }
            }
            withContext(Dispatchers.Main) {
                clearSelection()
                if (hasError && deletedCount == 0) {
                    onError("Couldn't delete the files")
                } else {
                    onSuccess(deletedCount)
                }
            }
        }
    }

    private fun markCloudTombstone(uuid: String) {
        if (uuid.isBlank()) return
        try {
            val user = FirebaseAuth.getInstance().currentUser
            if (user != null && !user.isAnonymous) {
                val uid = user.uid
                val firestore = FirebaseFirestore.getInstance()
                firestore.collection("users").document(uid)
                    .collection("history").document(uuid)
                    .update("deleted", true, "updatedAt", System.currentTimeMillis())
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not update cloud tombstone for $uuid")
        }
    }

    fun removeHistoryItem(id: String) {
        viewModelScope.launch {
            pdfHistoryDao.deleteById(id)
            fileAvailabilityChecker.invalidate(id)
            refreshAvailability()
        }
    }

    fun restoreHistoryItem(entity: PdfHistoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            pdfHistoryDao.insertHistory(entity)
            fileAvailabilityChecker.invalidate(entity.id)
            refreshAvailability()
        }
    }

    fun relocateFile(entity: PdfHistoryEntity, newUri: Uri, context: Context, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val isPdf = isValidPdfHeader(context, newUri)
                if (!isPdf) {
                    withContext(Dispatchers.Main) {
                        onResult(false, "Selected file is not a valid PDF")
                    }
                    return@launch
                }

                var size = entity.fileSize
                var name = entity.fileName
                context.contentResolver.query(newUri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx != -1) {
                            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                        }
                        if (sizeIdx != -1) {
                            val s = cursor.getLong(sizeIdx)
                            if (s > 0) size = s
                        }
                    }
                }

                var pageCount = entity.pageCount
                try {
                    context.contentResolver.openFileDescriptor(newUri, "r")?.use { pfd ->
                        val renderer = android.graphics.pdf.PdfRenderer(pfd)
                        pageCount = renderer.pageCount
                        renderer.close()
                    }
                } catch (_: Exception) {}

                val resolvedPath = newUri.path ?: entity.filePath
                pdfHistoryDao.updateFileDetails(
                    id = entity.id,
                    newName = name,
                    newPath = resolvedPath,
                    newUri = newUri.toString(),
                    fileSize = size,
                    pageCount = pageCount
                )
                fileAvailabilityChecker.invalidate(entity.id)
                refreshAvailability()
                withContext(Dispatchers.Main) {
                    onResult(true, null)
                }
            } catch (e: Exception) {
                Timber.e(e, "Error relocating file")
                withContext(Dispatchers.Main) {
                    onResult(false, "Failed to locate file")
                }
            }
        }
    }

    private fun isValidPdfHeader(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(1024)
                val bytesRead = stream.read(buffer)
                if (bytesRead < 5) return false
                val header = String(buffer, 0, bytesRead, Charsets.US_ASCII)
                header.contains("%PDF-")
            } ?: false
        } catch (e: Exception) {
            false
        }
    }

    fun importPdfs(context: Context, uris: List<Uri>, onComplete: (Int) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            var count = 0
            val destDir = File(context.filesDir, "imported_pdfs").apply { mkdirs() }
            uris.forEach { uri ->
                try {
                    var fileName = "Imported_${System.currentTimeMillis()}.pdf"
                    var fileSize = 0L
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (nameIndex != -1) {
                                val name = cursor.getString(nameIndex)
                                if (!name.isNullOrBlank()) fileName = name
                            }
                            if (sizeIndex != -1) {
                                fileSize = cursor.getLong(sizeIndex)
                            }
                        }
                    }

                    val destFile = File(destDir, "${System.currentTimeMillis()}_$fileName")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }

                    if (fileSize == 0L) fileSize = destFile.length()

                    var pageCount = 1
                    try {
                        ParcelFileDescriptor.open(destFile, ParcelFileDescriptor.MODE_READ_ONLY)?.use { pfd ->
                            val renderer = android.graphics.pdf.PdfRenderer(pfd)
                            pageCount = renderer.pageCount
                            renderer.close()
                        }
                    } catch (_: Exception) {}

                    val entity = PdfHistoryEntity(
                        fileName = fileName,
                        filePath = destFile.absolutePath,
                        fileUri = Uri.fromFile(destFile).toString(),
                        toolTypeCode = "imported",
                        pageCount = pageCount,
                        fileSize = fileSize,
                        timestamp = System.currentTimeMillis()
                    )
                    pdfHistoryDao.insertHistory(entity)
                    count++
                } catch (e: Exception) {
                    Timber.e(e, "Failed to import PDF: $uri")
                }
            }
            refreshAvailability()
            withContext(Dispatchers.Main) {
                onComplete(count)
            }
        }
    }

    companion object {
        private fun formatSize(bytes: Long): String {
            return com.adeelit.pdf.core.common.formatFileSize(bytes)
        }

        private fun formatShortDate(timestamp: Long): String {
            return SimpleDateFormat("d MMM", Locale.US).format(Date(timestamp))
        }

        private fun getToolLabel(code: String): String {
            return when (code.lowercase()) {
                "scan" -> "Scanned"
                "merge" -> "Merged"
                "split" -> "Split"
                "compress" -> "Compressed"
                "images_to_pdf" -> "Converted"
                "pdf_to_images" -> "Exported"
                "rotate" -> "Rotated"
                "organize" -> "Organized"
                "protect" -> "Protected"
                "unlock" -> "Unlocked"
                "ocr" -> "OCR Text"
                "pdf_to_word" -> "Word file"
                "watermark" -> "Watermarked"
                "page_numbers" -> "Numbered"
                "sign" -> "Signed"
                "imported" -> "Imported"
                else -> "Processed"
            }
        }

        private fun getDateGroup(timestamp: Long): DateGroup {
            val now = Calendar.getInstance()
            val todayStart = now.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val yesterdayStart = todayStart - 86400_000L

            return when {
                timestamp >= todayStart -> DateGroup.TODAY
                timestamp >= yesterdayStart -> DateGroup.YESTERDAY
                else -> DateGroup.EARLIER
            }
        }
    }
}
