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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class FileHistoryUiItem(
    val entity: PdfHistoryEntity,
    val parsedUri: Uri,
    val fileSizeText: String,
    val formattedDate: String
)

enum class FileCategoryFilter(val code: String, val title: String) {
    ALL("all", "All Files"),
    SCAN("scan", "Scanned"),
    MERGE("merge", "Merged"),
    COMPRESS("compress", "Compressed"),
    TRASH("trash", "Recently Deleted")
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

    val historyUiList: StateFlow<List<FileHistoryUiItem>> = combine(
        pdfHistoryDao.getAllHistoryFlow(),
        _searchQuery,
        _selectedFilter
    ) { history, query, filter ->
        var list = history
        if (filter != FileCategoryFilter.ALL && filter != FileCategoryFilter.TRASH) {
            list = list.filter { it.toolTypeCode.equals(filter.code, ignoreCase = true) }
        }
        if (query.isNotBlank()) {
            list = list.filter { it.fileName.contains(query, ignoreCase = true) }
        }
        list.map { item ->
            FileHistoryUiItem(
                entity = item,
                parsedUri = Uri.parse(item.fileUri),
                fileSizeText = formatSize(item.fileSize),
                formattedDate = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(item.timestamp))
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

    fun clearAllHistory() {
        viewModelScope.launch {
            pdfHistoryDao.clearAll()
        }
    }

    fun clearAllTrash() {
        viewModelScope.launch {
            trashDao.clearAll()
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
    }
}
