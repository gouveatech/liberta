package br.com.gouveatech.liberta

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainFilterTest {
    @Test
    fun blocksExactDomainAndSubdomainsAtLabelBoundaries() {
        val filter = DomainFilter(setOf("example.com"))

        assertTrue(filter.isBlocked("example.com"))
        assertTrue(filter.isBlocked("www.example.com"))
        assertTrue(filter.isBlocked("shop.eu.example.com"))
        assertFalse(filter.isBlocked("notexample.com"))
        assertFalse(filter.isBlocked("example.com.attacker.test"))
    }

    @Test
    fun normalizesCaseAndOneFinalDnsDot() {
        val filter = DomainFilter(setOf("Example.COM"))

        assertTrue(filter.isBlocked("WWW.Example.Com."))
        assertFalse(filter.isBlocked("www.example.com.."))
    }

    @Test
    fun normalizesInternationalizedNamesToAscii() {
        val filter = DomainFilter(setOf("bücher.de"))

        assertEquals("xn--bcher-kva.de", DomainFilter.normalizeDomain("BÜCHER.DE."))
        assertTrue(filter.isBlocked("shop.bücher.de"))
        assertTrue(filter.isBlocked("shop.xn--bcher-kva.de"))
    }

    @Test
    fun acceptsDnsServiceLabelsContainingUnderscoresWithoutFailingOpenOnSuffix() {
        val filter = DomainFilter(setOf("example.com"))

        assertEquals("_sip._tcp.example.com", DomainFilter.normalizeDomain("_SIP._TCP.Example.COM"))
        assertTrue(filter.isBlocked("_sip._tcp.example.com"))
        assertFalse(filter.isBlocked("_sip.example.net"))
        assertNull(DomainFilter.normalizeDomain("_sip.*.example.com"))
    }

    @Test
    fun rejectsUrlsPortsWildcardsAndInvalidLabels() {
        listOf(
            "https://example.com",
            "example.com:443",
            "*.example.com",
            "example..com",
            "-bad.example",
            "bad-.example",
            "localhost",
        ).forEach { assertNull(DomainFilter.normalizeDomain(it)) }

        val filter = DomainFilter(setOf("example.com"))
        assertFalse(filter.isBlocked("https://example.com"))
    }

    @Test
    fun explicitExceptionAllowsItsExactDomainAndSubdomains() {
        val filter = DomainFilter(
            blockedDomains = setOf("example.com"),
            exceptionDomains = setOf("support.example.com"),
        )

        assertFalse(filter.isBlocked("support.example.com"))
        assertFalse(filter.isBlocked("help.support.example.com"))
        assertTrue(filter.isBlocked("shop.example.com"))
        assertTrue(filter.isBlocked("example.com"))
    }
}
