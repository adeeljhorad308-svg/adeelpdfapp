package com.adeelit.pdf.domain.repository

import com.adeelit.pdf.domain.model.UserProfile
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<UserProfile?>

    suspend fun signInAnonymously(): Result<UserProfile>

    suspend fun signInWithGoogleCredential(idToken: String): Result<UserProfile>

    suspend fun signUpWithEmail(name: String, email: String, pass: String): Result<UserProfile>

    suspend fun signInWithEmail(email: String, pass: String): Result<UserProfile>

    suspend fun sendPasswordResetEmail(email: String): Result<Unit>

    suspend fun deleteAccount(): Result<Unit>

    suspend fun signOut()
}
