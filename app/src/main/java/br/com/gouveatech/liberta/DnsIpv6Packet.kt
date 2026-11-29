package br.com.gouveatech.liberta

internal object DnsIpv6Packet {
    private const val IPV6_HEADER_LENGTH = 40
    private const val UDP_HEADER_LENGTH = 8
    private const val UDP_PROTOCOL = 17

    fun parseDnsQuery(packet: ByteArray, length: Int): DnsUdpPacket? {
        if (length < IPV6_HEADER_LENGTH + UDP_HEADER_LENGTH || length > packet.size) return null
        if (((packet[0].toInt() ushr 4) and 0x0f) != 6) return null

        val payloadLength = DnsMessage.readU16(packet, 4)
        val totalLength = IPV6_HEADER_LENGTH + payloadLength
        if (payloadLength < UDP_HEADER_LENGTH + 12 || totalLength > length) return null
        if ((packet[6].toInt() and 0xff) != UDP_PROTOCOL) return null

        val udpOffset = IPV6_HEADER_LENGTH
        val udpLength = DnsMessage.readU16(packet, udpOffset + 4)
        if (udpLength < UDP_HEADER_LENGTH + 12 || udpOffset + udpLength > totalLength) return null

        val sourcePort = DnsMessage.readU16(packet, udpOffset)
        val destinationPort = DnsMessage.readU16(packet, udpOffset + 2)
        if (destinationPort != 53) return null

        val dnsOffset = udpOffset + UDP_HEADER_LENGTH
        val dnsLength = udpLength - UDP_HEADER_LENGTH
        return DnsUdpPacket(
            sourceAddress = packet.copyOfRange(8, 24),
            destinationAddress = packet.copyOfRange(24, 40),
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
        require(sourceAddress.size == 16 && destinationAddress.size == 16)
        require(sourcePort in 0..65535 && destinationPort in 0..65535)
        require(dnsPayload.size <= 65527)

        val udpLength = UDP_HEADER_LENGTH + dnsPayload.size
        val packet = ByteArray(IPV6_HEADER_LENGTH + udpLength)
        packet[0] = 0x60
        putU16(packet, 4, udpLength)
        packet[6] = UDP_PROTOCOL.toByte()
        packet[7] = 64
        sourceAddress.copyInto(packet, 8)
        destinationAddress.copyInto(packet, 24)

        putU16(packet, IPV6_HEADER_LENGTH, sourcePort)
        putU16(packet, IPV6_HEADER_LENGTH + 2, destinationPort)
        putU16(packet, IPV6_HEADER_LENGTH + 4, udpLength)
        dnsPayload.copyInto(packet, IPV6_HEADER_LENGTH + UDP_HEADER_LENGTH)
        putU16(packet, IPV6_HEADER_LENGTH + 6, udpChecksum(packet, sourceAddress, destinationAddress))
        return packet
    }

    private fun udpChecksum(packet: ByteArray, sourceAddress: ByteArray, destinationAddress: ByteArray): Int {
        var sum = 0L
        sum = addWords(sum, sourceAddress, 0, sourceAddress.size)
        sum = addWords(sum, destinationAddress, 0, destinationAddress.size)
        sum += DnsMessage.readU16(packet, 4).toLong()
        sum += UDP_PROTOCOL.toLong()
        sum = addWords(sum, packet, IPV6_HEADER_LENGTH, packet.size - IPV6_HEADER_LENGTH)

        while (sum ushr 16 != 0L) {
            sum = (sum and 0xffff) + (sum ushr 16)
        }
        val checksum = sum.inv().toInt() and 0xffff
        return if (checksum == 0) 0xffff else checksum
    }

    private fun addWords(initialSum: Long, bytes: ByteArray, offset: Int, length: Int): Long {
        var sum = initialSum
        var index = offset
        val end = offset + length
        while (index + 1 < end) {
            sum += DnsMessage.readU16(bytes, index).toLong()
            index += 2
        }
        if (index < end) sum += ((bytes[index].toInt() and 0xff) shl 8).toLong()
        return sum
    }

    private fun putU16(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value ushr 8).toByte()
        bytes[offset + 1] = value.toByte()
    }
}
