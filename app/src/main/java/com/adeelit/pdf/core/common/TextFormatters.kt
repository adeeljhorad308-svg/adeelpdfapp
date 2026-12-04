package com.adeelit.pdf.core.common

fun formatMiddleEllipsis(text: String, maxChars: Int = 22): String {
    if (text.length <= maxChars) return text
    val ext = text.substringAfterLast('.', "")
    val nameWithoutExt = if (ext.isNotEmpty()) text.substringBeforeLast('.') else text
    val targetLen = maxChars - 3 - (if (ext.isNotEmpty()) ext.length + 1 else 0)
    if (targetLen <= 4) return text.take((maxChars - 3).coerceAtLeast(1)) + "..."
    val frontLen = (targetLen / 2) + (targetLen % 2)
    val backLen = targetLen / 2
    val front = nameWithoutExt.take(frontLen)
    val back = nameWithoutExt.takeLast(backLen)
    val extSuffix = if (ext.isNotEmpty()) ".$ext" else ""
    return "$front…$back$extSuffix"
}
