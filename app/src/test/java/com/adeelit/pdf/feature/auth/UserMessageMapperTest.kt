package com.adeelit.pdf.feature.auth

import com.adeelit.pdf.core.common.UserMessageMapper
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class UserMessageMapperTest {

    @Test
    fun map_universityDomainError_returnsFriendlyMessage() {
        val ex = Exception("Please use your university account (@student.uol.edu.pk)")
        val mapped = UserMessageMapper.map(ex)
        assertThat(mapped).contains("Use your university email (…@student.uol.edu.pk)")
    }

    @Test
    fun map_developerError_returnsHardenedMessage() {
        val ex = ApiException(Status(10, "DEVELOPER_ERROR"))
        val mapped = UserMessageMapper.map(ex)
        assertThat(mapped).isEqualTo("Sign-in isn't set up for this app version. Contact support.")
    }

    @Test
    fun map_noInternetError_returnsFriendlyNetworkMessage() {
        val ex = java.io.IOException("No internet connection. Check your Wi-Fi or mobile data.")
        val mapped = UserMessageMapper.map(ex)
        assertThat(mapped).isEqualTo("No internet connection. Check your Wi-Fi or mobile data.")
    }

    @Test
    fun map_googleTimeoutError_returnsFriendlyReachGoogleMessage() {
        val ex = java.io.IOException("Couldn't reach Google. Try again.")
        val mapped = UserMessageMapper.map(ex)
        assertThat(mapped).isEqualTo("Couldn't reach Google. Try again.")
    }
}
