package br.com.gouveatech.liberta

import java.nio.charset.StandardCharsets
import java.util.Locale

internal data class DnsQuestion(
    val name: String,
    val endOffset: Int,
)

internal object DnsMessage {
    fun isQuery(message: ByteArray): Boolean {
        return message.size >= 12 && readU16(message, 2) and 0x8000 == 0
    }

    fun readQuestion(message: ByteArray, length: Int = message.size): DnsQuestion? {
        if (length < 17 || length > message.size) return null
        if (readU16(message, 4) != 1) return null

        val labels = mutableListOf<String>()
        var offset = 12
        var nameLength = 0

        while (true) {
            if (offset >= length) return null
            val labelLength = message[offset].toInt() and 0xff
            offset += 1

            if (labelLength == 0) break
            if (labelLength and 0xc0 != 0 || labelLength > 63) return null
            if (offset + labelLength > length) return null

            val labelBytes = message.copyOfRange(offset, offset + labelLength)
            if (labelBytes.any { (it.toInt() and 0xff) !in 0x21..0x7e }) return null

            val label = String(labelBytes, StandardCharsets.US_ASCII)
                .lowercase(Locale.ROOT)
            nameLength += labelLength + if (labels.isEmpty()) 0 else 1
            if (nameLength > 253) return null

            labels += label
            offset += labelLength
        }

        if (offset + 4 > length) return null
        return DnsQuestion(labels.joinToString("."), offset + 4)
    }

    fun errorResponse(
        query: ByteArray,
        question: DnsQuestion,
        responseCode: Int,
    ): ByteArray {
        require(query.size >= 12)
        require(question.endOffset in 17..query.size)

        val response = query.copyOfRange(0, question.endOffset)
        val requestFlags = readU16(query, 2)
        val responseFlags =
            0x8000 or (requestFlags and 0x7910) or 0x0080 or (responseCode and 0x000f)

        writeU16(response, 2, responseFlags)
        writeU16(response, 4, 1)
        writeU16(response, 6, 0)
        writeU16(response, 8, 0)
        writeU16(response, 10, 0)
        return response
    }

    fun malformedQueryResponse(query: ByteArray, responseCode: Int = 1): ByteArray? {
        if (query.size < 12) return null
        val response = query.copyOfRange(0, 12)
        val requestFlags = readU16(query, 2)
        writeU16(response, 2, 0x8000 or (requestFlags and 0x7910) or 0x0080 or
            (responseCode and 0x000f))
        writeU16(response, 4, 0)
        writeU16(response, 6, 0)
        writeU16(response, 8, 0)
        writeU16(response, 10, 0)
        return response
    }

    /** Detects blocked owner names and CNAME targets in a matched DNS response. */
    fun containsBlockedAnswer(response: ByteArray, filter: DomainFilter): Boolean {
        if (response.size < 12 || readU16(response, 2) and 0x8000 == 0) return false
        val counts = intArrayOf(
            readU16(response, 4),
            readU16(response, 6),
            readU16(response, 8),
            readU16(response, 10),
        )
        if (counts.any { it > MAX_RESOURCE_RECORDS }) return false
        var offset = 12
        repeat(counts[0]) {
            val questionName = decodeName(response, offset) ?: return false
            offset = questionName.nextOffset
            if (offset + 4 > response.size) return false
            offset += 4
        }

        for (section in 1..3) {
            repeat(counts[section]) {
                val owner = decodeName(response, offset) ?: return false
                if (filter.isBlocked(owner.name)) return true
                offset = owner.nextOffset
                if (offset + 10 > response.size) return false
                val type = readU16(response, offset)
                val recordClass = readU16(response, offset + 2)
                val dataLength = readU16(response, offset + 8)
                val dataStart = offset + 10
                val dataEnd = dataStart + dataLength
                if (dataEnd > response.size) return false
                if (type == CNAME_RECORD_TYPE && recordClass == IN_RECORD_CLASS) {
                    val target = decodeName(response, dataStart) ?: return false
                    if (target.nextOffset > dataEnd) return false
                    if (filter.isBlocked(target.name)) return true
                }
                offset = dataEnd
            }
        }
        return false
    }

    fun isResponseTo(response: ByteArray, query: ByteArray): Boolean {
        if (response.size < 12 || query.size < 12) return false
        val sameId = response[0] == query[0] && response[1] == query[1]
        val isResponse = readU16(response, 2) and 0x8000 != 0
        if (!sameId || !isResponse) return false

        val queryQuestion = readQuestion(query) ?: return false
        val responseQuestion = readQuestion(response) ?: return false
        if (queryQuestion.name != responseQuestion.name) return false

        val queryTypeAndClass = query.copyOfRange(queryQuestion.endOffset - 4, queryQuestion.endOffset)
        val responseTypeAndClass =
            response.copyOfRange(responseQuestion.endOffset - 4, responseQuestion.endOffset)
        return queryTypeAndClass.contentEquals(responseTypeAndClass)
    }

    internal fun readU16(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xff) shl 8) or
            (bytes[offset + 1].toInt() and 0xff)
    }

    private fun writeU16(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value ushr 8).toByte()
        bytes[offset + 1] = value.toByte()
    }

    private fun decodeName(message: ByteArray, start: Int): DecodedName? {
        if (start !in message.indices) return null
        val labels = mutableListOf<String>()
        val visited = HashSet<Int>()
        var cursor = start
        var nextOffset = -1
        var expandedLength = 0
        while (cursor < message.size) {
            if (!visited.add(cursor)) return null
            val labelLength = message[cursor].toInt() and 0xff
            when {
                labelLength == 0 -> {
                    if (nextOffset < 0) nextOffset = cursor + 1
                    return DecodedName(labels.joinToString("."), nextOffset)
                }
                labelLength and 0xc0 == 0xc0 -> {
                    if (cursor + 1 >= message.size) return null
                    val pointer = ((labelLength and 0x3f) shl 8) or
                        (message[cursor + 1].toInt() and 0xff)
                    if (pointer >= message.size) return null
                    if (nextOffset < 0) nextOffset = cursor + 2
                    cursor = pointer
                }
                labelLength and 0xc0 != 0 || labelLength > 63 -> return null
                else -> {
                    val end = cursor + 1 + labelLength
                    if (end > message.size) return null
                    val labelBytes = message.copyOfRange(cursor + 1, end)
                    if (labelBytes.any { (it.toInt() and 0xff) !in 0x21..0x7e }) return null
                    val label = String(labelBytes, StandardCharsets.US_ASCII)
                    expandedLength += labelLength + if (labels.isEmpty()) 0 else 1
                    if (expandedLength > 253) return null
                    labels += label
                    cursor = end
                }
            }
        }
        return null
    }

    private data class DecodedName(val name: String, val nextOffset: Int)

    private const val CNAME_RECORD_TYPE = 5
    private const val IN_RECORD_CLASS = 1
    private const val MAX_RESOURCE_RECORDS = 128
}
