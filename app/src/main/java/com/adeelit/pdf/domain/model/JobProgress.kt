package com.adeelit.pdf.domain.model

data class JobProgress(
    val jobId: String,
    val toolType: ToolType,
    val percent: Int,
    val message: String,
    val currentStep: Int = 1,
    val totalSteps: Int = 1
)
