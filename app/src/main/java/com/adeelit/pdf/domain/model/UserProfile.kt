package com.adeelit.pdf.domain.model

data class UserProfile(
    val uid: String,
    val displayName: String?,
    val email: String?,
    val photoUrl: String?,
    val isGuest: Boolean = false,
    val provider: String? = null
)
