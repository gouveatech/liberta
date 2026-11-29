package br.com.gouveatech.liberta

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsIpv6PacketTest {
    @Test
    fun parsesIpv6UdpDnsRequest() {
        val dns = byteArrayOf(1, 2, 3, 4) + ByteArray(8)
        val packet = ipv6UdpPacket(dns, destinationPort = 53)

        val parsed = DnsIpv6Packet.parseDnsQuery(packet, packet.size)

        assertNotNull(parsed)
        assertEquals(53000, parsed?.sourcePort)
        assertEquals(53, parsed?.destinationPort)
        assertTrue(parsed?.payload?.contentEquals(dns) == true)
        assertTrue(parsed?.sourceAddress?.contentEquals(clientAddress()) == true)
        assertTrue(parsed?.destinationAddress?.contentEquals(dnsAddress()) == true)
    }

    @Test
    fun ignoresNonDnsAndUnsupportedExtensionHeaders() {
        val nonDns = ipv6UdpPacket(ByteArray(12), destinationPort = 5353)
        assertNull(DnsIpv6Packet.parseDnsQuery(nonDns, nonDns.size))

        val extensionHeader = ipv6UdpPacket(ByteArray(12), destinationPort = 53)
        extensionHeader[6] = 0 // Hop-by-hop options are deliberately not parsed by this PoC.
        assertNull(DnsIpv6Packet.parseDnsQuery(extensionHeader, extensionHeader.size))

        assertNull(DnsIpv6Packet.parseDnsQuery(ByteArray(39), 39))
    }

    @Test
    fun buildsIpv6DnsResponseWithValidUdpChecksum() {
        val payload = byteArrayOf(0x12, 0x34, 0x81.toByte(), 0x83.toByte())
        val response = DnsIpv6Packet.buildResponse(
            sourceAddress = dnsAddress(),
            destinationAddress = clientAddress(),
            sourcePort = 53,
            destinationPort = 53000,
            dnsPayload = payload,
        )

        assertEquals(6, (response[0].toInt() ushr 4) and 0x0f)
        assertEquals(17, response[6].toInt() and 0xff)
        assertEquals(payload.size + 8, DnsMessage.readU16(response, 44))
        assertEquals(53, DnsMessage.readU16(response, 40))
        assertEquals(53000, DnsMessage.readU16(response, 42))
        assertTrue(response.copyOfRange(48, response.size).contentEquals(payload))
        assertEquals(0xffff, foldedUdpChecksum(response))
    }

    private fun ipv6UdpPacket(payload: ByteArray, destinationPort: Int): ByteArray {
        val udpLength = payload.size + 8
        val packet = ByteArray(40 + udpLength)
        packet[0] = 0x60
        putU16(packet, 4, udpLength)
        packet[6] = 17
        packet[7] = 64
        clientAddress().copyInto(packet, 8)
        dnsAddress().copyInto(packet, 24)
        putU16(packet, 40, 53000)
        putU16(packet, 42, destinationPort)
        putU16(packet, 44, udpLength)
        payload.copyInto(packet, 48)
        return packet
    }

    private fun foldedUdpChecksum(packet: ByteArray): Int {
        var sum = 0L
        sum = addWords(sum, packet, 8, 32)
        sum += DnsMessage.readU16(packet, 4)
        sum += 17
        sum = addWords(sum, packet, 40, packet.size - 40)
        while (sum ushr 16 != 0L) {
            sum = (sum and 0xffff) + (sum ushr 16)
        }
        return sum.toInt()
    }

    private fun addWords(initialSum: Long, bytes: ByteArray, offset: Int, length: Int): Long {
        var sum = initialSum
        val end = offset + length
        var index = offset
        while (index + 1 < end) {
            sum += DnsMessage.readU16(bytes, index)
            index += 2
        }
        if (index < end) sum += ((bytes[index].toInt() and 0xff) shl 8)
        return sum
    }

    private fun clientAddress(): ByteArray = byteArrayOf(
        0x20, 0x01, 0x0d, 0xb8.toByte(), 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 2,
    )

    private fun dnsAddress(): ByteArray = byteArrayOf(
        0xfd.toByte(), 0x66, 0x6d, 0x69, 0x73, 0x73, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 1,
    )

    private fun putU16(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value ushr 8).toByte()
        bytes[offset + 1] = value.toByte()
    }
}
