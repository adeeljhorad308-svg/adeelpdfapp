package com.adeelit.pdf.domain.model

import androidx.compose.ui.graphics.vector.ImageVector

data class ToolItem(
    val id: String,
    val nameResId: Int,
    val descriptionResId: Int,
    val icon: ImageVector,
    val category: ToolCategory,
    val keywords: List<String>,
    val isAvailable: Boolean = true
)
