package com.adeelit.pdf

import android.content.Context
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.repository.AuthRepository
import com.adeelit.pdf.domain.repository.CloudSyncRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import org.junit.Test

class MainViewModelAppLockTest {

    private val preferencesRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val authRepository = mockk<AuthRepository>(relaxed = true)
    private val cloudSyncRepository = mockk<CloudSyncRepository>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)

    @Test
    fun testAppLockStateMachine() {
        val viewModel = MainViewModel(context, preferencesRepository, authRepository, cloudSyncRepository)

        // Initially unlocked
        assertThat(viewModel.appLocked.value).isFalse()

        // Locked
        viewModel.setAppLocked(true)
        assertThat(viewModel.appLocked.value).isTrue()

        // Success -> Unlocked
        viewModel.onAuthenticationSucceeded()
        assertThat(viewModel.appLocked.value).isFalse()

        // Locked again
        viewModel.setAppLocked(true)
        assertThat(viewModel.appLocked.value).isTrue()

        // Cancel / fail -> Still locked
        viewModel.onAuthenticationFailedOrCancelled()
        assertThat(viewModel.appLocked.value).isTrue()
    }
}
