package com.adeelit.pdf.feature.protect

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

enum class PasswordStrength(val label: String) {
    WEAK("weak"),
    FAIR("okay"),
    STRONG("strong")
}

/** A simple hint for people choosing a password; it never blocks a password. */
fun passwordStrength(password: String): PasswordStrength {
    val kinds = listOf(
        password.any { it.isLowerCase() },
        password.any { it.isUpperCase() },
        password.any { it.isDigit() },
        password.any { !it.isLetterOrDigit() }
    ).count { it }
    return when {
        password.length < 6 || kinds <= 1 -> PasswordStrength.WEAK
        password.length >= 10 && kinds >= 3 -> PasswordStrength.STRONG
        password.length >= 8 && kinds >= 3 -> PasswordStrength.STRONG
        else -> PasswordStrength.FAIR
    }
}

sealed interface ProtectUiState {
    object Empty : ProtectUiState
    data class LoadingFile(val uriString: String) : ProtectUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        val password: String = "",
        val confirmPassword: String = "",
        val allowPrinting: Boolean = true,
        val allowExtraction: Boolean = true,
        val isPasswordRequired: Boolean = false,
        val passwordError: String? = null
    ) : ProtectUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : ProtectUiState

    data class Success(val jobOutput: JobOutput) : ProtectUiState

    data class Error(val appError: AppError) : ProtectUiState
}
