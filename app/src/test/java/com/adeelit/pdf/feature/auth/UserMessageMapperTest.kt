package com.adeelit.pdf.feature.auth

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class UserMessageMapperTest {

    @Test
    fun map_universityDomainError_returnsFriendlyMessage() {
        val ex = Exception("Please use your university account (@student.uol.edu.pk)")
        val mapped = UserMessageMapper.map(ex)
        assertThat(mapped).contains("university account")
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
