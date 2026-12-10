package com.adeelit.pdf.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AllowedDomainsProviderTest {

    @Test
    fun testDefaultDomainStudentUolEduPkAllowed() {
        val email = "70144738@student.uol.edu.pk"
        val allowed = AllowedDomainsProvider.isDomainAllowed(email, "student.uol.edu.pk")
        assertTrue("Student UOL email should be allowed", allowed)
    }

    @Test
    fun testNonAllowedGmailRejected() {
        val email = "testuser@gmail.com"
        val allowed = AllowedDomainsProvider.isDomainAllowed(email, "student.uol.edu.pk")
        assertFalse("Gmail address should be rejected", allowed)
    }

    @Test
    fun testMultipleCommaSeparatedDomainsAllowed() {
        val config = "student.uol.edu.pk, uol.edu.pk"
        assertTrue("Subdomain email should be allowed", AllowedDomainsProvider.isDomainAllowed("user@student.uol.edu.pk", config))
        assertTrue("Faculty email should be allowed", AllowedDomainsProvider.isDomainAllowed("faculty@uol.edu.pk", config))
        assertFalse("Other domain should be rejected", AllowedDomainsProvider.isDomainAllowed("user@yahoo.com", config))
    }

    @Test
    fun testCaseInsensitiveAndWhitespaceHandling() {
        val config = " STUDENT.UOL.EDU.PK "
        val email = "  70144738@Student.UOL.Edu.PK  "
        assertTrue("Upper case and spaced email should be matched case-insensitively", AllowedDomainsProvider.isDomainAllowed(email, config))
    }

    @Test
    fun testEmptyConfigPermitsAnyEmail() {
        val config = ""
        assertTrue("Empty domain config permits any email", AllowedDomainsProvider.isDomainAllowed("anyone@gmail.com", config))
    }
}
