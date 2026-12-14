package com.adeelit.pdf.core.common

/**
 * Shown by tools that open a PDF: asks the user for the file's password.
 * Lives only in memory (never in Intents, nav args or disk). [error] is set after a wrong try.
 */
data class PasswordPrompt(val error: String? = null)
