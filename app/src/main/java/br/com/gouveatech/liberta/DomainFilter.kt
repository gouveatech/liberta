package br.com.gouveatech.liberta

import java.net.IDN
import java.util.Collections
import java.util.Locale

internal class DomainFilter(
    blockedDomains: Set<String>,
    exceptionDomains: Set<String> = emptySet(),
) {
    private val blocked = normalizeSet(blockedDomains)
    private val exceptions = normalizeSet(exceptionDomains)

    fun isBlocked(host: String): Boolean {
        val normalizedHost = normalizeDomain(host) ?: return false
        if (matches(normalizedHost, exceptions)) return false
        return matches(normalizedHost, blocked)
    }

    private fun matches(host: String, domains: Set<String>): Boolean {
        var candidate = host
        while (true) {
            if (candidate in domains) return true
            val firstLabelEnd = candidate.indexOf('.')
            if (firstLabelEnd < 0) return false
            candidate = candidate.substring(firstLabelEnd + 1)
        }
    }

    private fun normalizeSet(domains: Set<String>): Set<String> {
        val normalized = domains.map { domain ->
            requireNotNull(normalizeDomain(domain)) { "Domínio inválido na lista." }
        }.toHashSet()
        return Collections.unmodifiableSet(normalized)
    }

    companion object {
        fun normalizeDomain(value: String): String? {
            val trimmed = value.trim()
            if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null

            val withoutFinalDot = if (trimmed.endsWith('.')) trimmed.dropLast(1) else trimmed
            if (withoutFinalDot.isEmpty() || withoutFinalDot.endsWith('.')) return null

            val ascii = withoutFinalDot.split('.').map { label ->
                try {
                    if ('_' in label) {
                        if (label.length > MAX_LABEL_LENGTH ||
                            label.any { it !in 'A'..'Z' && it !in 'a'..'z' && it !in '0'..'9' && it != '_' && it != '-' }
                        ) return null
                        label.lowercase(Locale.ROOT)
                    } else {
                        IDN.toASCII(label, IDN.USE_STD3_ASCII_RULES).lowercase(Locale.ROOT)
                    }
                } catch (_: IllegalArgumentException) {
                    return null
                }
            }.joinToString(".")

            if (ascii.length > MAX_DOMAIN_LENGTH) return null
            val labels = ascii.split('.')
            if (labels.size < 2 || labels.any { label ->
                    label.isEmpty() || label.length > MAX_LABEL_LENGTH
                }
            ) {
                return null
            }
            return ascii
        }

        private const val MAX_DOMAIN_LENGTH = 253
        private const val MAX_LABEL_LENGTH = 63
    }
}
