package br.com.gouveatech.liberta

import java.io.File
import java.io.FileInputStream
import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainBlocklistTest {
    @Test
    fun bundledSnapshotHasPinnedHashVersionAndExpectedDomains() {
        val asset = File("src/main/assets/blocklists/gambling-shadowwhisperer.txt")
        val snapshot = DomainBlocklist.load(FileInputStream(asset))

        assertEquals(2026112701L, snapshot.version)
        assertEquals(DomainBlocklist.EXPECTED_THIRD_PARTY_DOMAIN_COUNT + 2, snapshot.domains.size)
        assertTrue("1xbet.com" in snapshot.domains)
        assertTrue("bet365.com" in snapshot.domains)
        assertTrue("bet.br" in snapshot.domains)
        assertTrue("example.com" in snapshot.domains)
        assertTrue(snapshot.exceptions.isEmpty())

        val filter = DomainFilter(snapshot.domains, snapshot.exceptions)
        assertTrue(filter.isBlocked("casino.1xbet.com"))
        assertFalse(filter.isBlocked("example.org"))
    }

    @Test
    fun parserNormalizesAndDeduplicatesEntries() {
        val domains = DomainBlocklist.parseLines(
            """
                # source comment
                Example.COM
                example.com.
                bücher.de
            """.trimIndent(),
        )

        assertEquals(setOf("example.com", "xn--bcher-kva.de"), domains)
    }

    @Test(expected = IllegalArgumentException::class)
    fun parserRejectsUrlsInsteadOfTurningThemIntoEntries() {
        DomainBlocklist.parseLines("https://example.com/path")
    }

    @Test(expected = IllegalArgumentException::class)
    fun loaderRejectsSnapshotWithChangedBytes() {
        DomainBlocklist.load(ByteArrayInputStream("example.org\n".toByteArray()))
    }
}
