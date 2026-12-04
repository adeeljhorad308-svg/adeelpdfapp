package com.adeelit.pdf.feature.files

import android.net.Uri
import androidx.lifecycle.ViewModel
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
    val dateGroup: DateGroup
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
    private val pdfHistoryDao: PdfHistoryDao,
    private val trashDao: TrashDao
) : ViewModel() {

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
            FileHistoryUiItem(
                entity = item,
                parsedUri = Uri.parse(item.fileUri),
                fileSizeText = formatSize(item.fileSize),
                formattedDate = formatShortDate(item.timestamp),
                toolLabel = getToolLabel(item.toolTypeCode),
                dateGroup = getDateGroup(item.timestamp)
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

    fun clearSelection() {
        _selectedItemIds.value = emptySet()
    }

    fun renameFile(item: PdfHistoryEntity, newNameWithExt: String) {
        viewModelScope.launch {
            val sanitizedName = if (newNameWithExt.endsWith(".pdf", ignoreCase = true)) {
                newNameWithExt
            } else {
                "$newNameWithExt.pdf"
            }
            val newPath = item.filePath.substringBeforeLast('/') + "/" + sanitizedName
            pdfHistoryDao.updateFileNameAndPath(
                id = item.id,
                newName = sanitizedName,
                newPath = newPath,
                newUri = item.fileUri
            )
        }
    }

    fun deleteToTrash(item: PdfHistoryEntity, onUndoAvailable: (TrashEntity) -> Unit) {
        viewModelScope.launch {
            val trashEntity = TrashEntity(
                uuid = UUID.randomUUID().toString(),
                displayName = item.fileName,
                originalPath = item.filePath,
                sizeBytes = item.fileSize
            )
            trashDao.insertTrash(trashEntity)
            pdfHistoryDao.deleteById(item.id)
            onUndoAvailable(trashEntity)
        }
    }

    fun deleteSelectedToTrash(items: List<PdfHistoryEntity>) {
        viewModelScope.launch {
            items.forEach { item ->
                val trashEntity = TrashEntity(
                    uuid = UUID.randomUUID().toString(),
                    displayName = item.fileName,
                    originalPath = item.filePath,
                    sizeBytes = item.fileSize
                )
                trashDao.insertTrash(trashEntity)
                pdfHistoryDao.deleteById(item.id)
            }
            clearSelection()
        }
    }

    fun restoreFromTrash(trashEntity: TrashEntity) {
        viewModelScope.launch {
            pdfHistoryDao.insertHistory(
                PdfHistoryEntity(
                    fileName = trashEntity.displayName,
                    filePath = trashEntity.originalPath,
                    fileUri = trashEntity.originalPath,
                    toolTypeCode = "restored",
                    pageCount = 1,
                    fileSize = trashEntity.sizeBytes,
                    timestamp = System.currentTimeMillis()
                )
            )
            trashDao.deleteById(trashEntity.id)
        }
    }

    fun permanentlyDeleteTrash(id: Long) {
        viewModelScope.launch {
            trashDao.deleteById(id)
        }
    }

    companion object {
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
