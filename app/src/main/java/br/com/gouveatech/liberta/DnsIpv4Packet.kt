package br.com.gouveatech.liberta

internal data class DnsUdpPacket(
    val sourceAddress: ByteArray,
    val destinationAddress: ByteArray,
    val sourcePort: Int,
    val destinationPort: Int,
    val payload: ByteArray,
)

internal object DnsIpv4Packet {
    fun parseDnsQuery(packet: ByteArray, length: Int): DnsUdpPacket? {
        if (length < 28 || length > packet.size) return null
        if ((packet[0].toInt() ushr 4) != 4) return null

        val headerLength = (packet[0].toInt() and 0x0f) * 4
        val totalLength = DnsMessage.readU16(packet, 2)
        if (headerLength < 20 || totalLength > length || totalLength < headerLength + 8) {
            return null
        }
        if ((packet[9].toInt() and 0xff) != 17) return null

        val fragmentFlags = DnsMessage.readU16(packet, 6)
        if (fragmentFlags and 0x3fff != 0) return null

        val udpOffset = headerLength
        val udpLength = DnsMessage.readU16(packet, udpOffset + 4)
        if (udpLength < 20 || udpOffset + udpLength > totalLength) return null

        val sourcePort = DnsMessage.readU16(packet, udpOffset)
        val destinationPort = DnsMessage.readU16(packet, udpOffset + 2)
        if (destinationPort != 53) return null

        val dnsOffset = udpOffset + 8
        val dnsLength = udpLength - 8
        if (dnsLength < 12) return null

        return DnsUdpPacket(
            sourceAddress = packet.copyOfRange(12, 16),
            destinationAddress = packet.copyOfRange(16, 20),
            sourcePort = sourcePort,
            destinationPort = destinationPort,
            payload = packet.copyOfRange(dnsOffset, dnsOffset + dnsLength),
        )
    }

    fun buildResponse(
        sourceAddress: ByteArray,
        destinationAddress: ByteArray,
        sourcePort: Int,
        destinationPort: Int,
        dnsPayload: ByteArray,
    ): ByteArray {
        require(sourceAddress.size == 4 && destinationAddress.size == 4)
        require(sourcePort in 0..65535 && destinationPort in 0..65535)
        require(dnsPayload.size <= 65507)

        val udpLength = 8 + dnsPayload.size
        val totalLength = 20 + udpLength
        val packet = ByteArray(totalLength)

        packet[0] = 0x45
        putU16(packet, 2, totalLength)
        putU16(packet, 4, 0)
        putU16(packet, 6, 0x4000)
        packet[8] = 64
        packet[9] = 17
        sourceAddress.copyInto(packet, 12)
        destinationAddress.copyInto(packet, 16)
        putU16(packet, 10, ipv4HeaderChecksum(packet))

        putU16(packet, 20, sourcePort)
        putU16(packet, 22, destinationPort)
        putU16(packet, 24, udpLength)
        putU16(packet, 26, 0)
        dnsPayload.copyInto(packet, 28)
        return packet
    }

    private fun ipv4HeaderChecksum(packet: ByteArray): Int {
        var sum = 0
        for (offset in 0 until 20 step 2) {
            sum += DnsMessage.readU16(packet, offset)
        }
        while (sum ushr 16 != 0) {
            sum = (sum and 0xffff) + (sum ushr 16)
        }
        return sum.inv() and 0xffff
    }

    private fun putU16(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value ushr 8).toByte()
        bytes[offset + 1] = value.toByte()
    }
}
