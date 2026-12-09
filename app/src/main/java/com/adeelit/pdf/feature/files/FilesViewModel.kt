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
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.dao.TrashDao
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.data.local.entity.TrashEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first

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
    private val trashDao: TrashDao
) : AndroidViewModel(application) {

    init {
        purgeExpiredTrash()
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

    val historyUiList: StateFlow<List<FileHistoryUiItem>> = combine(
        pdfHistoryDao.getAllHistoryFlow(),
        _searchQuery,
        _selectedFilter,
        _sortOption
    ) { history, query, filter, sort ->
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
            val fileExists = checkFileExists(item.filePath, item.fileUri)
            FileHistoryUiItem(
                entity = item,
                parsedUri = Uri.parse(item.fileUri),
                fileSizeText = formatSize(item.fileSize),
                formattedDate = formatShortDate(item.timestamp),
                toolLabel = getToolLabel(item.toolTypeCode),
                dateGroup = getDateGroup(item.timestamp),
                isMissingOnPhone = !fileExists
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
            val file = File(item.filePath)
            var newPath = item.filePath
            var newUri = item.fileUri

            if (file.exists()) {
                val parent = file.parentFile
                if (parent != null) {
                    val newFile = File(parent, sanitizedName)
                    if (file.renameTo(newFile)) {
                        newPath = newFile.absolutePath
                        newUri = Uri.fromFile(newFile).toString()
                    }
                }
            } else if (item.fileUri.startsWith("content://")) {
                try {
                    val contentUri = Uri.parse(item.fileUri)
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, sanitizedName)
                    }
                    context.contentResolver.update(contentUri, values, null, null)
                } catch (e: Exception) {
                    Timber.w(e, "Could not rename content URI directly")
                }
            }

            pdfHistoryDao.updateFileNameAndPath(
                id = item.id,
                newName = sanitizedName,
                newPath = newPath,
                newUri = newUri
            )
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
                createdTrashEntities.add(trashEntity)
            }
            clearSelection()
            onUndoAvailable(createdTrashEntities)
        }
    }

    fun restoreFromTrash(trashEntity: TrashEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    id = trashEntity.uuid.ifEmpty { UUID.randomUUID().toString() },
                    fileName = trashEntity.displayName,
                    filePath = trashEntity.originalPath,
                    fileUri = trashEntity.fileUri.ifEmpty { trashEntity.originalPath },
                    toolTypeCode = "restored",
                    pageCount = trashEntity.pageCount,
                    fileSize = trashEntity.sizeBytes,
                    timestamp = System.currentTimeMillis()
                )
            )
            trashDao.deleteById(trashEntity.id)
        }
    }

    private suspend fun deleteRealFile(context: Context, trashEntity: TrashEntity): Boolean = withContext(Dispatchers.IO) {
        try {
            var deleted = false
            val uriString = trashEntity.fileUri.ifEmpty { trashEntity.originalPath }
            if (uriString.startsWith("content://")) {
                try {
                    val uri = Uri.parse(uriString)
                    val rows = context.contentResolver.delete(uri, null, null)
                    if (rows > 0) {
                        deleted = true
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to delete content URI: $uriString")
                }
            }

            if (!deleted) {
                val file = File(trashEntity.originalPath)
                if (file.exists()) {
                    deleted = file.delete()
                }
            }

            if (!deleted && trashEntity.originalPath.contains("Adeel PDF")) {
                try {
                    val selection = "${MediaStore.MediaColumns.DATA} LIKE ?"
                    val args = arrayOf("%${trashEntity.displayName}")
                    context.contentResolver.delete(
                        MediaStore.Files.getContentUri("external"),
                        selection,
                        args
                    )
                    deleted = true
                } catch (e: Exception) {
                    Timber.e(e, "Failed to delete via MediaStore query for ${trashEntity.displayName}")
                }
            }

            val checkFile = File(trashEntity.originalPath)
            if (checkFile.exists()) {
                checkFile.delete()
            }

            !checkFile.exists()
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
        }
    }

    fun relocateFile(entity: PdfHistoryEntity, newUri: Uri, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val resolvedPath = newUri.path ?: entity.filePath
            pdfHistoryDao.updateFileNameAndPath(
                id = entity.id,
                newName = entity.fileName,
                newPath = resolvedPath,
                newUri = newUri.toString()
            )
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
            withContext(Dispatchers.Main) {
                onComplete(count)
            }
        }
    }

    companion object {
        private fun checkFileExists(path: String, uriString: String): Boolean {
            return try {
                val f = File(path)
                if (f.exists()) return true
                if (path.startsWith("Documents/Adeel PDF/")) return false
                true
            } catch (_: Exception) {
                true
            }
        }

        private fun formatSize(bytes: Long): String {
            if (bytes <= 0) return "0 B"
            val kb = bytes / 1024.0
            if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
            val mb = kb / 1024.0
            return String.format(Locale.US, "%.1f MB", mb)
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
