package br.com.gouveatech.liberta

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.SocketTimeoutException

/** Encaminha uma consulta DNS convencional com um orçamento total de tempo limitado. */
internal object DnsUpstreamForwarder {
    internal data class Result(
        val response: ByteArray?,
        val respondingServer: InetSocketAddress?,
        val attemptedServers: List<InetSocketAddress>,
    )

    fun forward(
        socket: DatagramSocket,
        query: ByteArray,
        upstreamDnsServers: List<InetSocketAddress>,
        timeoutMillis: Long,
    ): ByteArray? = forwardDetailed(socket, query, upstreamDnsServers, timeoutMillis).response

    fun forwardDetailed(
        socket: DatagramSocket,
        query: ByteArray,
        upstreamDnsServers: List<InetSocketAddress>,
        timeoutMillis: Long,
    ): Result {
        if (upstreamDnsServers.isEmpty() || timeoutMillis <= 0L) {
            return Result(null, null, emptyList())
        }

        val deadlineNanos = System.nanoTime() + timeoutMillis * NANOS_PER_MILLISECOND
        val attempted = mutableListOf<InetSocketAddress>()
        upstreamDnsServers.forEachIndexed { index, upstreamDnsServer ->
            val remainingNanos = deadlineNanos - System.nanoTime()
            if (remainingNanos <= 0L) return Result(null, null, attempted)

            attempted += upstreamDnsServer
            val remainingServers = upstreamDnsServers.size - index
            val serverStartedAtNanos = System.nanoTime()
            val serverBudgetNanos = remainingNanos / remainingServers
            val serverDeadlineNanos = serverStartedAtNanos + serverBudgetNanos
            try {
                socket.disconnect()
                socket.connect(upstreamDnsServer)
                val queryPacket = DatagramPacket(query, query.size)
                socket.send(queryPacket)
                var retransmitted = false
                val retryAtNanos = serverStartedAtNanos + (serverBudgetNanos / 2)

                while (true) {
                    if (!retransmitted && System.nanoTime() >= retryAtNanos) {
                        socket.send(queryPacket)
                        retransmitted = true
                    }

                    val serverRemainingNanos = serverDeadlineNanos - System.nanoTime()
                    if (serverRemainingNanos <= 0L) break

                    val receiveWindowNanos = if (retransmitted) {
                        serverRemainingNanos
                    } else {
                        minOf(serverRemainingNanos, (retryAtNanos - System.nanoTime()).coerceAtLeast(1L))
                    }
                    socket.soTimeout = nanosToTimeoutMillis(receiveWindowNanos)
                    val buffer = ByteArray(MAX_DNS_RESPONSE_BYTES)
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                    } catch (_: SocketTimeoutException) {
                        if (!retransmitted && serverDeadlineNanos - System.nanoTime() > 0L) {
                            socket.send(queryPacket)
                            retransmitted = true
                            continue
                        }
                        break
                    }
                    val response = packet.data.copyOf(packet.length)
                    if (DnsMessage.isResponseTo(response, query)) {
                        return Result(response, upstreamDnsServer, attempted.toList())
                    }
                }
            } catch (_: Exception) {
                // Tenta o próximo DNS sem registrar domínio ou conteúdo da consulta.
            }
        }

        return Result(null, null, attempted.toList())
    }

    private fun nanosToTimeoutMillis(nanos: Long): Int =
        ((nanos + NANOS_PER_MILLISECOND - 1) / NANOS_PER_MILLISECOND)
            .coerceAtLeast(1L)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()

    private const val MAX_DNS_RESPONSE_BYTES = 4096
    private const val NANOS_PER_MILLISECOND = 1_000_000L
}
