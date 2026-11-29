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
}
