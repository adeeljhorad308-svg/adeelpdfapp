package com.adeelit.pdf.core.pdf.params

import java.io.File

enum class RotationAngle(val degrees: Int) {
    CLOCKWISE_90(90),
    DEGREES_180(180),
    COUNTER_CLOCKWISE_270(270)
}

enum class RotationTargetPages {
    ALL,
    EVEN,
    ODD,
    CUSTOM
}

data class RotateParams(
    val jobId: String,
    val inputFile: File,
    val outputFile: File,
    val angle: RotationAngle,
    val targetPages: RotationTargetPages,
    val customPages: String = "",
    val password: String? = null
)
