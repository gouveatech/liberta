package br.com.gouveatech.liberta

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsUpstreamForwarderTest {
    @Test
    fun retransmitsOnceToSameServerAfterFirstDatagramIsLost() {
        val query = query("example.org")
        FakeDnsServer(respondOnRequestNumber = 2).use { upstream ->
            DatagramSocket().use { client ->
                val startedAt = System.nanoTime()
                val response = DnsUpstreamForwarder.forward(
                    socket = client,
                    query = query,
                    upstreamDnsServers = listOf(upstream.socketAddress),
                    timeoutMillis = TOTAL_TIMEOUT_MS,
                )
                val elapsedMillis = (System.nanoTime() - startedAt) / NANOS_PER_MILLISECOND

                assertNotNull(response)
                assertTrue(DnsMessage.isResponseTo(requireNotNull(response), query))
                assertTrue("The same upstream did not receive a retry", upstream.receivedQueryCount >= 2)
                assertTrue("Retry exceeded the single query budget", elapsedMillis < 800L)
            }
        }
    }

    @Test
    fun fallsBackToResponsiveServerWithinOneTotalBudget() {
        val query = query("example.org")
        FakeDnsServer(respond = false).use { slowFirst ->
            FakeDnsServer(respond = true).use { responsiveSecond ->
                DatagramSocket().use { client ->
                    val startedAt = System.nanoTime()
                    val response = DnsUpstreamForwarder.forward(
                        socket = client,
                        query = query,
                        upstreamDnsServers = listOf(slowFirst.socketAddress, responsiveSecond.socketAddress),
                        timeoutMillis = TOTAL_TIMEOUT_MS,
                    )
                    val elapsedMillis = (System.nanoTime() - startedAt) / NANOS_PER_MILLISECOND

                    assertNotNull(response)
                    assertTrue(DnsMessage.isResponseTo(requireNotNull(response), query))
                    assertTrue("Fallback exceeded the single query budget", elapsedMillis < 800L)
                }
            }
        }
    }

    @Test
    fun unansweredServersShareOneTotalTimeout() {
        val query = query("example.org")
        FakeDnsServer(respond = false).use { first ->
            FakeDnsServer(respond = false).use { second ->
                FakeDnsServer(respond = false).use { third ->
                    DatagramSocket().use { client ->
                        val startedAt = System.nanoTime()
                        val response = DnsUpstreamForwarder.forward(
                            socket = client,
                            query = query,
                            upstreamDnsServers = listOf(first.socketAddress, second.socketAddress, third.socketAddress),
                            timeoutMillis = TOTAL_TIMEOUT_MS,
                        )
                        val elapsedMillis = (System.nanoTime() - startedAt) / NANOS_PER_MILLISECOND

                        assertNull(response)
                        assertTrue("Server timeouts exceeded the shared query budget", elapsedMillis < 800L)
                    }
                }
            }
        }
    }

    private fun query(name: String): ByteArray {
        val labels = name.split('.')
        val qname = labels.flatMap { label ->
            listOf(label.length.toByte()) + label.toByteArray(Charsets.US_ASCII).toList()
        } + listOf(0.toByte())
        return ByteArray(12 + qname.size + 4).also { query ->
            query[0] = 0x12
            query[1] = 0x34
            query[2] = 0x01
            query[5] = 0x01
            qname.toByteArray().copyInto(query, 12)
            query[query.size - 3] = 1
            query[query.size - 1] = 1
        }
    }

    private class FakeDnsServer(
        private val respondOnRequestNumber: Int?,
    ) : AutoCloseable {
        constructor(respond: Boolean) : this(if (respond) 1 else null)

        private val socket = DatagramSocket(InetSocketAddress(LOOPBACK, 0))
        private val receivedQueries = AtomicInteger()
        val socketAddress: InetSocketAddress = InetSocketAddress(LOOPBACK, socket.localPort)
        val receivedQueryCount: Int
            get() = receivedQueries.get()
        private val worker = Thread({ serve() }, "fake-dns-test-server").apply {
            isDaemon = true
            start()
        }

        override fun close() {
            socket.close()
            worker.join(500L)
        }

        private fun serve() {
            val buffer = ByteArray(4096)
            while (!socket.isClosed) {
                try {
                    val request = DatagramPacket(buffer, buffer.size)
                    socket.receive(request)
                    val requestNumber = receivedQueries.incrementAndGet()
                    if (respondOnRequestNumber != null && requestNumber >= respondOnRequestNumber) {
                        val query = request.data.copyOf(request.length)
                        val question = DnsMessage.readQuestion(query) ?: continue
                        val response = DnsMessage.errorResponse(query, question, responseCode = 0)
                        socket.send(DatagramPacket(response, response.size, request.socketAddress))
                    }
                } catch (_: Exception) {
                    if (!socket.isClosed) throw AssertionError("Fake DNS server failed")
                }
            }
        }
    }

    private companion object {
        val LOOPBACK: InetAddress = InetAddress.getByName("127.0.0.1")
        const val TOTAL_TIMEOUT_MS = 300L
        const val NANOS_PER_MILLISECOND = 1_000_000L
    }
}
