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
    fun map_passwordError_returnsFriendlyMessage() {
        val ex = Exception("ERROR_INVALID_PASSWORD")
        val mapped = UserMessageMapper.map(ex)
        assertThat(mapped).contains("Invalid email or password")
    }
}
