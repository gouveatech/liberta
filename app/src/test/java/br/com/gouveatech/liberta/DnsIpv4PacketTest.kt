package br.com.gouveatech.liberta

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsIpv4PacketTest {
    @Test
    fun parsesIpv4UdpDnsRequest() {
        val dns = byteArrayOf(1, 2, 3, 4) + ByteArray(8)
        val packet = ipv4UdpPacket(dns, destinationPort = 53)

        val parsed = DnsIpv4Packet.parseDnsQuery(packet, packet.size)

        assertNotNull(parsed)
        assertEquals(53000, parsed?.sourcePort)
        assertEquals(53, parsed?.destinationPort)
        assertTrue(parsed?.payload?.contentEquals(dns) == true)
    }

    @Test
    fun ignoresNonDnsAndFragmentedPackets() {
        val packet = ipv4UdpPacket(ByteArray(12), destinationPort = 5353)
        assertNull(DnsIpv4Packet.parseDnsQuery(packet, packet.size))

        val fragmented = ipv4UdpPacket(ByteArray(12), destinationPort = 53)
        fragmented[6] = 0x20
        assertNull(DnsIpv4Packet.parseDnsQuery(fragmented, fragmented.size))
    }

    @Test
    fun buildsIpv4DnsResponseWithValidHeaderChecksum() {
        val payload = byteArrayOf(0x12, 0x34, 0x81.toByte(), 0x83.toByte())
        val response = DnsIpv4Packet.buildResponse(
            sourceAddress = byteArrayOf(10, 111, 0, 1),
            destinationAddress = byteArrayOf(10, 111, 0, 2),
            sourcePort = 53,
            destinationPort = 53000,
            dnsPayload = payload,
        )

        assertEquals(4, response[0].toInt() ushr 4)
        assertEquals(17, response[9].toInt() and 0xff)
        assertEquals(payload.size + 8, DnsMessage.readU16(response, 24))
        assertEquals(53, DnsMessage.readU16(response, 20))
        assertEquals(53000, DnsMessage.readU16(response, 22))
        assertTrue(response.copyOfRange(28, response.size).contentEquals(payload))
        assertEquals(0xffff, foldedHeaderSum(response))
    }

    private fun ipv4UdpPacket(payload: ByteArray, destinationPort: Int): ByteArray {
        val udpLength = payload.size + 8
        val packet = ByteArray(20 + udpLength)
        packet[0] = 0x45
        putU16(packet, 2, packet.size)
        packet[8] = 64
        packet[9] = 17
        byteArrayOf(10, 111, 0, 2).copyInto(packet, 12)
        byteArrayOf(10, 111, 0, 1).copyInto(packet, 16)
        putU16(packet, 20, 53000)
        putU16(packet, 22, destinationPort)
        putU16(packet, 24, udpLength)
        payload.copyInto(packet, 28)
        return packet
    }

    private fun foldedHeaderSum(packet: ByteArray): Int {
        var sum = 0
        for (offset in 0 until 20 step 2) {
            sum += DnsMessage.readU16(packet, offset)
        }
        while (sum ushr 16 != 0) {
            sum = (sum and 0xffff) + (sum ushr 16)
        }
        return sum
    }

    private fun putU16(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value ushr 8).toByte()
        bytes[offset + 1] = value.toByte()
    }
}
