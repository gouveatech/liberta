package br.com.gouveatech.liberta

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress

/** Encaminha uma consulta DNS convencional com um orçamento total de tempo limitado. */
internal object DnsUpstreamForwarder {
    fun forward(
        socket: DatagramSocket,
        query: ByteArray,
        upstreamDnsServers: List<InetSocketAddress>,
        timeoutMillis: Long,
    ): ByteArray? {
        if (upstreamDnsServers.isEmpty() || timeoutMillis <= 0L) return null

        val deadlineNanos = System.nanoTime() + timeoutMillis * NANOS_PER_MILLISECOND
        upstreamDnsServers.forEachIndexed { index, upstreamDnsServer ->
            val remainingNanos = deadlineNanos - System.nanoTime()
            if (remainingNanos <= 0L) return null

            val remainingServers = upstreamDnsServers.size - index
            val serverDeadlineNanos = System.nanoTime() + remainingNanos / remainingServers
            try {
                socket.disconnect()
                socket.connect(upstreamDnsServer)
                socket.send(DatagramPacket(query, query.size))

                while (true) {
                    val serverRemainingNanos = serverDeadlineNanos - System.nanoTime()
                    if (serverRemainingNanos <= 0L) break

                    socket.soTimeout = nanosToTimeoutMillis(serverRemainingNanos)
                    val buffer = ByteArray(MAX_DNS_RESPONSE_BYTES)
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val response = packet.data.copyOf(packet.length)
                    if (DnsMessage.isResponseTo(response, query)) return response
                }
            } catch (_: Exception) {
                // Tenta o próximo DNS sem registrar domínio ou conteúdo da consulta.
            }
        }

        return null
    }

    private fun nanosToTimeoutMillis(nanos: Long): Int =
        ((nanos + NANOS_PER_MILLISECOND - 1) / NANOS_PER_MILLISECOND)
            .coerceAtLeast(1L)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()

    private const val MAX_DNS_RESPONSE_BYTES = 4096
    private const val NANOS_PER_MILLISECOND = 1_000_000L
}
