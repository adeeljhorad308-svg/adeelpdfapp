package com.adeelit.pdf.data.repository

import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor() : AuthRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    init {
        updateUserProfile(auth.currentUser)
        auth.addAuthStateListener { firebaseAuth ->
            scope.launch {
                updateUserProfile(firebaseAuth.currentUser)
            }
        }
    }

    private fun updateUserProfile(firebaseUser: FirebaseUser?) {
        if (firebaseUser != null) {
            _currentUser.value = UserProfile(
                uid = firebaseUser.uid,
                displayName = firebaseUser.displayName ?: if (firebaseUser.isAnonymous) "Guest User" else "Adeel PDF User",
                email = firebaseUser.email,
                photoUrl = firebaseUser.photoUrl?.toString(),
                isGuest = firebaseUser.isAnonymous
            )
        } else {
            _currentUser.value = UserProfile(
                uid = "GUEST",
                displayName = "Guest User",
                email = null,
                photoUrl = null,
                isGuest = true
            )
        }
    }

    override suspend fun signInAnonymously(): Result<UserProfile> {
        return try {
            val user = auth.currentUser
            if (user != null) {
                val profile = UserProfile(
                    uid = user.uid,
                    displayName = user.displayName ?: "Guest User",
                    email = user.email,
                    photoUrl = user.photoUrl?.toString(),
                    isGuest = user.isAnonymous
                )
                _currentUser.value = profile
                return Result.success(profile)
            }
            val result = auth.signInAnonymously().await()
            val newUser = result.user ?: throw Exception("Anonymous sign in returned null")
            val profile = UserProfile(
                uid = newUser.uid,
                displayName = "Guest User",
                email = null,
                photoUrl = null,
                isGuest = true
            )
            _currentUser.value = profile
            Result.success(profile)
        } catch (e: Exception) {
            Timber.e(e, "Anonymous sign in failed")
            Result.failure(e)
        }
    }

    override suspend fun signInWithGoogleCredential(idToken: String): Result<UserProfile> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val activeUser = auth.currentUser

            val user = if (activeUser != null && activeUser.isAnonymous) {
                try {
                    val linkResult = activeUser.linkWithCredential(credential).await()
                    linkResult.user
                } catch (e: FirebaseAuthUserCollisionException) {
                    val signResult = auth.signInWithCredential(credential).await()
                    signResult.user
                }
            } else {
                val signResult = auth.signInWithCredential(credential).await()
                signResult.user
            }

            if (user != null) {
                val profile = UserProfile(
                    uid = user.uid,
                    displayName = user.displayName ?: "Adeel PDF User",
                    email = user.email,
                    photoUrl = user.photoUrl?.toString(),
                    isGuest = false
                )
                _currentUser.value = profile
                Result.success(profile)
            } else {
                Result.failure(Exception("Google sign in returned null"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Google Sign-In failed")
            Result.failure(e)
        }
    }

    override suspend fun signUpWithEmail(
        name: String,
        email: String,
        pass: String
    ): Result<UserProfile> {
        return try {
            val credential = EmailAuthProvider.getCredential(email, pass)
            val activeUser = auth.currentUser

            val user = if (activeUser != null && activeUser.isAnonymous) {
                try {
                    val linkResult = activeUser.linkWithCredential(credential).await()
                    linkResult.user
                } catch (e: FirebaseAuthUserCollisionException) {
                    val createResult = auth.createUserWithEmailAndPassword(email, pass).await()
                    createResult.user
                }
            } else {
                val createResult = auth.createUserWithEmailAndPassword(email, pass).await()
                createResult.user
            }

            if (user != null) {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()
                user.updateProfile(profileUpdate).await()
                user.sendEmailVerification()

                val profile = UserProfile(
                    uid = user.uid,
                    displayName = name,
                    email = user.email,
                    photoUrl = user.photoUrl?.toString(),
                    isGuest = false
                )
                _currentUser.value = profile
                Result.success(profile)
            } else {
                Result.failure(Exception("Email sign up returned null"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Email sign up failed")
            Result.failure(e)
        }
    }

    override suspend fun signInWithEmail(email: String, pass: String): Result<UserProfile> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, pass).await()
            val user = result.user ?: throw Exception("Sign in returned null user")
            val profile = UserProfile(
                uid = user.uid,
                displayName = user.displayName ?: "Adeel PDF User",
                email = user.email,
                photoUrl = user.photoUrl?.toString(),
                isGuest = false
            )
            _currentUser.value = profile
            Result.success(profile)
        } catch (e: Exception) {
            Timber.e(e, "Email sign in failed")
            Result.failure(e)
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Send password reset email failed")
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("No user logged in"))
            val uid = user.uid

            // Delete Firestore user document if accessible
            try {
                FirebaseFirestore.getInstance().collection("users").document(uid).delete().await()
            } catch (e: Exception) {
                Timber.w(e, "Could not delete Firestore document on account delete")
            }

            user.delete().await()
            signInAnonymously()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Account deletion failed")
            Result.failure(e)
        }
    }

    override suspend fun signOut() {
        try {
            auth.signOut()
            signInAnonymously()
        } catch (e: Exception) {
            Timber.e(e, "Sign-Out failed")
        }
    }
}
