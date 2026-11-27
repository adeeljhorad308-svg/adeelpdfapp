package com.adeelit.pdf.feature.auth

object UserMessageMapper {
    fun map(throwable: Throwable): String {
        val msg = throwable.localizedMessage ?: throwable.message ?: "Unknown error"
        return when {
            msg.contains("student.uol.edu.pk", ignoreCase = true) -> "Please use your university account (@student.uol.edu.pk)"
            msg.contains("password", ignoreCase = true) || msg.contains("credential", ignoreCase = true) || msg.contains("mismatch", ignoreCase = true) -> "Invalid email or password. Please try again."
            msg.contains("network", ignoreCase = true) || msg.contains("connection", ignoreCase = true) -> "Network error. Please check your internet connection."
            msg.contains("already in use", ignoreCase = true) -> "This email address is already registered."
            msg.contains("no user record", ignoreCase = true) || msg.contains("user-not-found", ignoreCase = true) -> "No account found with this email."
            else -> msg
        }
    }
}
