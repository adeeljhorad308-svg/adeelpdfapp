package com.adeelit.pdf.feature.imagesepdf

import android.net.Uri
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput

sealed interface ImagesToPdfUiState {
    data class Ready(
        val selectedUris: List<Uri> = emptyList(),
        /** The picture whose move/remove buttons are shown; null when none is picked. */
        val picked: Uri? = null
    ) : ImagesToPdfUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : ImagesToPdfUiState

    data class Success(val jobOutput: JobOutput) : ImagesToPdfUiState

    data class Error(val appError: AppError) : ImagesToPdfUiState
}

/** Pure list operations for ordering the pictures. */
object ImageListOps {

    fun <T> moveEarlier(list: List<T>, item: T): List<T> {
        val pos = list.indexOf(item)
        if (pos <= 0) return list
        return list.toMutableList().also { it.removeAt(pos); it.add(pos - 1, item) }
    }

    fun <T> moveLater(list: List<T>, item: T): List<T> {
        val pos = list.indexOf(item)
        if (pos < 0 || pos >= list.size - 1) return list
        return list.toMutableList().also { it.removeAt(pos); it.add(pos + 1, item) }
    }
}
