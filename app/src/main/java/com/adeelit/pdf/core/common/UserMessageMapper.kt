package com.adeelit.pdf.core.common

import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

object UserMessageMapper {
    fun getFriendlyMessage(throwable: Throwable): String {
        val message = throwable.localizedMessage ?: throwable.message ?: ""

        if (message.contains("No internet connection", ignoreCase = true) ||
            message.contains("Check your Wi-Fi or mobile data", ignoreCase = true) ||
            message.contains("network", ignoreCase = true) ||
            message.contains("connection", ignoreCase = true) ||
            throwable is java.net.UnknownHostException ||
            throwable is java.net.ConnectException ||
            throwable is java.net.SocketTimeoutException
        ) {
            return "No internet connection. Check your Wi-Fi or mobile data."
        }

        if (message.contains("Couldn't reach Google", ignoreCase = true) ||
            message.contains("timed out", ignoreCase = true) ||
            message.contains("remote provider", ignoreCase = true) ||
            throwable is androidx.credentials.exceptions.GetCredentialException
        ) {
            return "Couldn't reach Google. Try again."
        }

        if (message.contains("university account", ignoreCase = true) || message.contains("student.uol.edu.pk", ignoreCase = true)) {
            return "Please use your university account (@student.uol.edu.pk)"
        }

        return when (throwable) {
            is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. Please check and try again."
            is FirebaseAuthInvalidUserException -> "Account not found or disabled."
            is FirebaseAuthUserCollisionException -> "An account with this email already exists. Please log in instead."
            is FirebaseAuthWeakPasswordException -> "Password is too weak. Please use at least 8 characters with letters and numbers."
            else -> {
                if (message.isNotBlank()) message else "Authentication failed. Please try again."
            }
        }
    }
}
