package com.adeelit.pdf.feature.protect

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PasswordStrengthTest {

    @Test
    fun short_orSingleKind_isWeak() {
        assertThat(passwordStrength("abc")).isEqualTo(PasswordStrength.WEAK)
        assertThat(passwordStrength("abcdefghij")).isEqualTo(PasswordStrength.WEAK)
        assertThat(passwordStrength("12345678")).isEqualTo(PasswordStrength.WEAK)
    }

    @Test
    fun mixedButShort_isFair() {
        assertThat(passwordStrength("abc123")).isEqualTo(PasswordStrength.FAIR)
        assertThat(passwordStrength("Ab12")).isEqualTo(PasswordStrength.WEAK)
    }

    @Test
    fun longAndMixed_isStrong() {
        assertThat(passwordStrength("Test1234")).isEqualTo(PasswordStrength.STRONG)
        assertThat(passwordStrength("correct Horse 9 battery")).isEqualTo(PasswordStrength.STRONG)
    }
}
