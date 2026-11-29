package br.com.gouveatech.liberta

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsMessageTest {
    @Test
    fun parsesSingleQuestionName() {
        val query = query("www.example.com")

        val question = DnsMessage.readQuestion(query)

        assertNotNull(question)
        assertEquals("www.example.com", question?.name)
        assertEquals(query.size, question?.endOffset)
    }

    @Test
    fun buildsNxDomainWithMatchingIdAndQuestion() {
        val query = query("example.com", id = 0x42a1)
        val question = requireNotNull(DnsMessage.readQuestion(query))

        val response = DnsMessage.errorResponse(query, question, responseCode = 3)

        assertEquals(query[0], response[0])
        assertEquals(query[1], response[1])
        assertTrue(DnsMessage.readU16(response, 2) and 0x8000 != 0)
        assertEquals(3, DnsMessage.readU16(response, 2) and 0x000f)
        assertEquals(1, DnsMessage.readU16(response, 4))
        assertEquals(0, DnsMessage.readU16(response, 6))
        assertEquals(
            query.copyOfRange(12, query.size).toList(),
            response.copyOfRange(12, response.size).toList(),
        )
        assertTrue(DnsMessage.isResponseTo(response, query))
    }

    @Test
    fun rejectsCompressedOrTruncatedQuestion() {
        val compressed = query("example.com").copyOf()
        compressed[12] = 0xc0.toByte()
        compressed[13] = 0x0c

        assertNull(DnsMessage.readQuestion(compressed))
        assertNull(DnsMessage.readQuestion(query("example.com"), 14))
    }

    @Test
    fun rejectsResponseWithDifferentTransactionId() {
        val query = query("example.com")
        val response = DnsMessage.errorResponse(
            query,
            requireNotNull(DnsMessage.readQuestion(query)),
            responseCode = 3,
        )
        response[0] = (response[0].toInt() xor 1).toByte()

        assertFalse(DnsMessage.isResponseTo(response, query))
    }

    @Test
    fun rejectsResponseForDifferentQuestion() {
        val query = query("example.com")
        val otherQuery = query("example.org")
        val response = DnsMessage.errorResponse(
            otherQuery,
            requireNotNull(DnsMessage.readQuestion(otherQuery)),
            responseCode = 0,
        )

        assertFalse(DnsMessage.isResponseTo(response, query))
    }

    @Test
    fun rejectsResponsePacketsAsQueries() {
        val query = query("example.com")
        val response = DnsMessage.errorResponse(
            query,
            requireNotNull(DnsMessage.readQuestion(query)),
            responseCode = 3,
        )

        assertFalse(DnsMessage.isQuery(response))
    }

    @Test
    fun malformedQueryGetsFormErrorInsteadOfBeingSilentlyDropped() {
        val malformed = query("example.com").also { it[5] = 2 }

        val response = requireNotNull(DnsMessage.malformedQueryResponse(malformed))

        assertTrue(DnsMessage.readU16(response, 2) and 0x8000 != 0)
        assertEquals(1, DnsMessage.readU16(response, 2) and 0x000f)
        assertEquals(0, DnsMessage.readU16(response, 4))
    }

    @Test
    fun blocksCnameResponseWhenItsTargetMatchesTheLocalBlocklist() {
        val response = cnameResponse(query("alias.example.org"), "blocked.example.com")
        val filter = DomainFilter(setOf("example.com"))

        assertTrue(DnsMessage.isResponseTo(response, query("alias.example.org")))
        assertTrue(DnsMessage.containsBlockedAnswer(response, filter))
    }

    @Test
    fun allowsCnameResponseWhenOwnerAndTargetAreOutsideTheBlocklist() {
        val response = cnameResponse(query("alias.example.org"), "target.example.net")
        val filter = DomainFilter(setOf("example.com"))

        assertFalse(DnsMessage.containsBlockedAnswer(response, filter))
    }

    private fun cnameResponse(query: ByteArray, target: String): ByteArray {
        val encodedTarget = target.split('.').flatMap { label ->
            listOf(label.length.toByte()) + label.toByteArray(Charsets.US_ASCII).toList()
        } + listOf(0.toByte())
        val response = query.copyOf(query.size + 2 + 10 + encodedTarget.size)
        response[2] = 0x81.toByte()
        response[3] = 0x80.toByte()
        response[6] = 0
        response[7] = 1
        var offset = query.size
        response[offset++] = 0xc0.toByte()
        response[offset++] = 0x0c
        response[offset++] = 0
        response[offset++] = 5
        response[offset++] = 0
        response[offset++] = 1
        response[offset++] = 0
        response[offset++] = 0
        response[offset++] = 0
        response[offset++] = 60
        response[offset++] = (encodedTarget.size ushr 8).toByte()
        response[offset++] = encodedTarget.size.toByte()
        encodedTarget.toByteArray().copyInto(response, offset)
        return response
    }

    private fun query(name: String, id: Int = 0x1234): ByteArray {
        val labels = name.split('.')
        val qname = labels.flatMap { label ->
            listOf(label.length.toByte()) + label.toByteArray(Charsets.US_ASCII).toList()
        } + listOf(0.toByte())
        val result = ByteArray(12 + qname.size + 4)
        result[0] = (id ushr 8).toByte()
        result[1] = id.toByte()
        result[2] = 0x01
        result[5] = 0x01
        qname.toByteArray().copyInto(result, 12)
        result[result.size - 4] = 0
        result[result.size - 3] = 1
        result[result.size - 2] = 0
        result[result.size - 1] = 1
        return result
    }
}
