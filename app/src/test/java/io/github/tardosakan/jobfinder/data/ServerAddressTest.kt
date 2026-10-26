package io.github.tardosakan.jobfinder.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ServerAddressTest {
    @Test
    fun addsTheFinalSlash() {
        assertEquals("https://asus.example.ts.net/", baseUrl("https://asus.example.ts.net"))
    }

    @Test
    fun keepsAFinalSlash() {
        assertEquals("https://asus.example.ts.net/", baseUrl("https://asus.example.ts.net/"))
    }

    @Test
    fun trimsSpaces() {
        assertEquals("https://asus.example.ts.net/", baseUrl("  https://asus.example.ts.net \n"))
    }

    @Test
    fun emptyIsNull() {
        assertNull(baseUrl(""))
        assertNull(baseUrl("   "))
    }

    @Test
    fun onlyHttpsOrNothing() {
        assertNull(baseUrl("http://asus.example.ts.net")) // Android blocks plain http
        assertNull(baseUrl("asus.example.ts.net")) // no scheme
    }

    @Test
    fun theSchemeAloneIsNull() {
        assertNull(baseUrl("https://"))
    }

    @Test
    fun repositoryForEmptyIsNull() {
        assertNull(repositoryFor(""))
    }

    @Test
    fun repositoryForHttpIsNull() {
        assertNull(repositoryFor("http://asus.example.ts.net"))
    }

    @Test
    fun repositoryForHttpsIsARepository() {
        assertNotNull(repositoryFor("https://asus.example.ts.net"))
    }
}
