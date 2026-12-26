package com.adeelit.pdf.feature.files

import androidx.annotation.StringRes
import com.adeelit.pdf.R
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
import com.adeelit.pdf.data.local.dao.CloudDeletionDao
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.dao.TrashDao
import com.adeelit.pdf.data.local.entity.CloudDeletionEntity
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.data.local.entity.TrashEntity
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

enum class FileCategoryFilter(val code: String, @StringRes val titleRes: Int) {
    ALL("all", R.string.filter_all),
    SCAN("scan", R.string.filter_scanned),
    MERGE("merge", R.string.filter_merged),
    COMPRESS("compress", R.string.filter_compressed),
    CONVERTED("images_to_pdf", R.string.filter_converted)
}

enum class SortOption(@StringRes val titleRes: Int) {
    DATE_DESC(R.string.sort_date_newest),
    NAME_ASC(R.string.sort_name_az),
    SIZE_DESC(R.string.sort_size_largest)
}

@HiltViewModel
class FilesViewModel @Inject constructor(
    application: Application,
    private val pdfHistoryDao: PdfHistoryDao,
    private val trashDao: TrashDao,
    private val cloudDeletionDao: CloudDeletionDao,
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
                // After 30 days the entry always leaves the trash, even if Android keeps the file.
                expired.forEach { item -> removeFromTrashForGood(context, item) }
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
                toolLabel = getToolLabel(getApplication(), item.toolTypeCode),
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
            // Remember to mark it as deleted in the cloud backup, or the next backup brings it back.
            cloudDeletionDao.insert(CloudDeletionEntity(id = item.id))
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
                cloudDeletionDao.insert(CloudDeletionEntity(id = item.id))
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
                timestamp = System.currentTimeMillis(),
                // Back it up again: the cloud copy was marked as deleted when it went to the trash.
                syncStatus = "PENDING_UPLOAD"
            )
            cloudDeletionDao.delete(historyItem.id)
            pdfHistoryDao.insertHistory(historyItem)
            trashDao.deleteById(trashEntity.id)
            fileAvailabilityChecker.invalidate(historyItem.id)
            refreshAvailability()
        }
    }

    /**
     * Tries to delete the real file. Returns true when it is gone from the phone afterwards.
     * Android does not let an app delete a file that an earlier install of it created, so false is possible.
     */
    private suspend fun deleteRealFile(context: Context, trashEntity: TrashEntity): Boolean = withContext(Dispatchers.IO) {
        try {
            var contentDeleteSuccess = false
            val uriString = trashEntity.fileUri.takeIf { it.isNotBlank() } ?: trashEntity.originalPath
            if (uriString.startsWith("content://")) {
                try {
                    val rows = context.contentResolver.delete(Uri.parse(uriString), null, null)
                    if (rows > 0) contentDeleteSuccess = true
                } catch (e: Exception) {
                    Timber.w(e, "Android did not allow deleting this file")
                }
            }

            if (!contentDeleteSuccess && trashEntity.originalPath.startsWith("/")) {
                val file = File(trashEntity.originalPath)
                if (file.exists()) {
                    file.delete()
                }
            }

            !fileAvailabilityChecker.computeExists(trashEntity.originalPath, trashEntity.fileUri)
        } catch (e: Exception) {
            Timber.e(e, "Error deleting the file")
            false
        }
    }

    /**
     * Removes one item from Recently Deleted for good. The entry always leaves the list: the person asked for it
     * to be gone, and a file Android refuses to delete must not stay stuck in the trash forever.
     * Returns true when the file itself could not be deleted and is still in Documents/Adeel PDF.
     */
    private suspend fun removeFromTrashForGood(context: Context, trashEntity: TrashEntity): Boolean {
        val deleted = deleteRealFile(context, trashEntity)
        trashDao.deleteById(trashEntity.id)
        if (trashEntity.uuid.isNotBlank()) {
            // Normally already recorded when it went to the trash; this covers older entries.
            cloudDeletionDao.insert(CloudDeletionEntity(id = trashEntity.uuid))
        }
        return !deleted
    }

    /** [onDone] gets how many files Android refused to delete (they are gone from the list but still on the phone). */
    fun permanentlyDeleteTrash(context: Context, trashEntity: TrashEntity, onDone: (kept: Int) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val kept = if (removeFromTrashForGood(context, trashEntity)) 1 else 0
            withContext(Dispatchers.Main) { onDone(kept) }
        }
    }

    fun permanentlyDeleteSelectedTrash(context: Context, items: List<TrashEntity>, onDone: (deleted: Int, kept: Int) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            var kept = 0
            items.forEach { if (removeFromTrashForGood(context, it)) kept++ }
            withContext(Dispatchers.Main) {
                clearSelection()
                onDone(items.size, kept)
            }
        }
    }

    fun emptyTrash(context: Context, onDone: (deleted: Int, kept: Int) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val allTrash = trashDao.getAllTrashFlow().first()
            var kept = 0
            allTrash.forEach { if (removeFromTrashForGood(context, it)) kept++ }
            withContext(Dispatchers.Main) {
                clearSelection()
                onDone(allTrash.size, kept)
            }
        }
    }
    fun removeHistoryItem(id: String) {
        viewModelScope.launch {
            pdfHistoryDao.deleteById(id)
            cloudDeletionDao.insert(CloudDeletionEntity(id = id))
            fileAvailabilityChecker.invalidate(id)
            refreshAvailability()
        }
    }

    /** Removes several list entries at once (the "Clean up" button) with a single refresh. */
    fun removeHistoryItems(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { pdfHistoryDao.deleteById(it) }
            cloudDeletionDao.insertAll(ids.map { CloudDeletionEntity(id = it) })
            ids.forEach { fileAvailabilityChecker.invalidate(it) }
            refreshAvailability()
        }
    }

    fun restoreHistoryItem(entity: PdfHistoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            cloudDeletionDao.delete(entity.id)
            pdfHistoryDao.insertHistory(entity.copy(syncStatus = "PENDING_UPLOAD"))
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
                    onResult(false, getApplication<Application>().getString(R.string.msg_locate_failed))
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

        private fun getToolLabel(context: android.content.Context, code: String): String {
            return when (code.lowercase()) {
                "scan" -> context.getString(R.string.tool_label_scan)
                "merge" -> context.getString(R.string.tool_label_merge)
                "split" -> context.getString(R.string.tool_label_split)
                "compress" -> context.getString(R.string.tool_label_compress)
                "images_to_pdf" -> context.getString(R.string.tool_label_images_to_pdf)
                "pdf_to_images" -> context.getString(R.string.tool_label_pdf_to_images)
                "rotate" -> context.getString(R.string.tool_label_rotate)
                "organize" -> context.getString(R.string.tool_label_organize)
                "protect" -> context.getString(R.string.tool_label_protect)
                "unlock" -> context.getString(R.string.tool_label_unlock)
                "ocr" -> context.getString(R.string.tool_label_ocr)
                "pdf_to_word" -> context.getString(R.string.tool_label_pdf_to_word)
                "watermark" -> context.getString(R.string.tool_label_watermark)
                "page_numbers" -> context.getString(R.string.tool_label_page_numbers)
                "sign" -> context.getString(R.string.tool_label_sign)
                "imported" -> context.getString(R.string.tool_label_imported)
                else -> context.getString(R.string.tool_label_processed)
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
