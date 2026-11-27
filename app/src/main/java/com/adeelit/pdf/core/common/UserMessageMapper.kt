package com.adeelit.pdf.core.common

import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

object UserMessageMapper {
    fun getFriendlyMessage(throwable: Throwable): String {
        val message = throwable.localizedMessage ?: ""
        if (message.contains("university account", ignoreCase = true) || message.contains("student.uol.edu.pk", ignoreCase = true)) {
            return "Please use your university account (@student.uol.edu.pk)"
        }
        return when (throwable) {
            is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. Please check and try again."
            is FirebaseAuthInvalidUserException -> "Account not found or disabled."
            is FirebaseAuthUserCollisionException -> "An account with this email already exists. Please log in instead."
            is FirebaseAuthWeakPasswordException -> "Password is too weak. Please use at least 8 characters with letters and numbers."
            else -> {
                when {
                    message.contains("network", ignoreCase = true) -> "No internet connection. Please check your network and try again."
                    message.contains("password", ignoreCase = true) -> "Incorrect password. Please try again."
                    else -> "An unexpected error occurred. Please try again."
                }
            }
        }
    }
}
