package br.com.gouveatech.liberta

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.util.Collections

internal data class DomainListSnapshot(
    val version: Long,
    val domains: Set<String>,
    val exceptions: Set<String>,
)

internal object DomainBlocklist {
    const val VERSION = 2026112701L
    const val EXPECTED_THIRD_PARTY_DOMAIN_COUNT = 9703
    const val EXPECTED_SHA256 = "9d30c925f0880b5da82ce96402e32332cc71bbe2b334903b1e2d5a3e21aea2b1"

    private const val OFFICIAL_HISTORICAL_SUFFIX = "bet.br"
    internal const val DEBUG_TEST_DOMAIN = "blocked.example"

    fun load(input: InputStream): DomainListSnapshot {
        val bytes = input.use { it.readBytes() }
        val actualHash = sha256(bytes)
        require(actualHash == EXPECTED_SHA256) { "Hash da base de domínios não confere." }

        val text = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (_: Exception) {
            throw IllegalArgumentException("A base de domínios não é UTF-8 válido.")
        }

        val parsedDomains = parseLines(text)
        require(parsedDomains.size == EXPECTED_THIRD_PARTY_DOMAIN_COUNT) {
            "Quantidade inesperada de domínios na base."
        }

        val allBlockedDomains = HashSet(parsedDomains)
        allBlockedDomains += OFFICIAL_HISTORICAL_SUFFIX
        return DomainListSnapshot(
            version = VERSION,
            domains = Collections.unmodifiableSet(allBlockedDomains),
            exceptions = emptySet(),
        )
    }

    fun domainsForRuntime(snapshot: DomainListSnapshot, includeDebugTestDomain: Boolean): Set<String> {
        if (!includeDebugTestDomain) return snapshot.domains

        val runtimeDomains = HashSet(snapshot.domains)
        runtimeDomains += DEBUG_TEST_DOMAIN
        return Collections.unmodifiableSet(runtimeDomains)
    }

    internal fun parseLines(text: String): Set<String> {
        val domains = LinkedHashSet<String>()
        text.lineSequence().forEachIndexed { index, rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith('#')) return@forEachIndexed

            val normalized = DomainFilter.normalizeDomain(line)
                ?: throw IllegalArgumentException("Domínio inválido na linha ${index + 1}.")
            domains += normalized
        }
        return Collections.unmodifiableSet(domains)
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes)
        .joinToString(separator = "") { byte -> "%02x".format(byte) }
}
