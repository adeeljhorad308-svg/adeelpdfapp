package com.adeelit.pdf.data.repository

import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserInfo
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderMappingTest {

    @Test
    fun testAnonymousUserReturnsAnonymous() {
        val user: FirebaseUser = mockk()
        every { user.isAnonymous } returns true
        val provider = AuthRepositoryImpl.getRealProvider(user)
        assertEquals("anonymous", provider)
    }

    @Test
    fun testGoogleUserReturnsGoogleCom() {
        val user: FirebaseUser = mockk()
        val userInfo: UserInfo = mockk()
        every { user.isAnonymous } returns false
        every { userInfo.providerId } returns "google.com"
        every { user.providerData } returns listOf(userInfo)
        every { user.providerId } returns "firebase"

        val provider = AuthRepositoryImpl.getRealProvider(user)
        assertEquals("google.com", provider)
    }

    @Test
    fun testEmailPasswordUserReturnsPassword() {
        val user: FirebaseUser = mockk()
        val userInfo: UserInfo = mockk()
        every { user.isAnonymous } returns false
        every { userInfo.providerId } returns "password"
        every { user.providerData } returns listOf(userInfo)
        every { user.providerId } returns "firebase"

        val provider = AuthRepositoryImpl.getRealProvider(user)
        assertEquals("password", provider)
    }
}
