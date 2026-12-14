package com.adeelit.pdf.domain.model

import android.content.Context
import com.adeelit.pdf.R

sealed class AppError : Exception() {
    object PasswordRequired : AppError()
    object WrongPassword : AppError()
    object CorruptedFile : AppError()
    object UnsupportedFile : AppError()
    object FileTooLarge : AppError()
    object NotEnoughStorage : AppError()
    object OutOfMemory : AppError()
    object Cancelled : AppError()
    data class Unknown(val causeException: Throwable? = null) : AppError()

    fun getFriendlyMessage(context: Context): String {
        return when (this) {
            is PasswordRequired -> context.getString(R.string.error_password_required)
            is WrongPassword -> context.getString(R.string.error_wrong_password)
            is CorruptedFile -> context.getString(R.string.error_corrupted_file)
            is UnsupportedFile -> context.getString(R.string.error_unsupported_file)
            is FileTooLarge -> context.getString(R.string.error_file_too_large)
            is NotEnoughStorage -> context.getString(R.string.error_not_enough_storage)
            is OutOfMemory -> context.getString(R.string.error_out_of_memory)
            is Cancelled -> context.getString(R.string.error_cancelled)
            // Never show raw exception text (it can contain paths and provider names).
            is Unknown -> if (causeException is SecurityException) {
                context.getString(R.string.error_file_access_lost)
            } else {
                context.getString(R.string.error_unknown)
            }
        }
    }
}
