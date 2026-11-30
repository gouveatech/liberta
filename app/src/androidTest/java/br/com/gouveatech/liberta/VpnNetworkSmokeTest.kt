package br.com.gouveatech.liberta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Executa consultas DNS e HTTPS do próprio AVD enquanto a VPN local está ativa. */
@RunWith(AndroidJUnit4::class)
class VpnNetworkSmokeTest {
    @Test
    fun debugCanaryIsBlockedAndPermittedHttpsRemainsReachable() {
        ApplicationProvider.getApplicationContext<Context>()

        assertTrue(
            "O DNS local deve responder NXDOMAIN para o canário debug",
            queryLocalDns(BLOCKED_DEBUG_CANARY) == DNS_RCODE_NAME_ERROR,
        )
        assertTrue(
            "O DNS local deve encaminhar um nome permitido",
            queryLocalDns(ALLOWED_DNS_NAME) == DNS_RCODE_SUCCESS,
        )

        val connection = URL(ALLOWED_HTTPS_URL).openConnection() as HttpsURLConnection
        connection.connectTimeout = REQUEST_TIMEOUT_MS
        connection.readTimeout = REQUEST_TIMEOUT_MS
        connection.instanceFollowRedirects = true
        try {
            val status = connection.responseCode
            assertTrue("HTTPS permitido retornou status HTTP $status", status in 200..299)
        } finally {
            connection.disconnect()
        }

    }

    private fun queryLocalDns(domain: String): Int {
        val query = buildDnsQuery(domain)
        val response = ByteArray(1500)
        DatagramSocket().use { socket ->
            socket.soTimeout = REQUEST_TIMEOUT_MS
            val dnsAddress = InetAddress.getByAddress(TUN_DNS_IPV4)
            socket.send(DatagramPacket(query, query.size, dnsAddress, DNS_PORT))
            val packet = DatagramPacket(response, response.size)
            socket.receive(packet)
            assertTrue("A resposta DNS deve conter o cabeçalho", packet.length >= DNS_HEADER_SIZE)
            assertTrue("A resposta DNS deve corresponder à consulta", response[0] == query[0] && response[1] == query[1])
            val flags = ((response[2].toInt() and 0xff) shl 8) or (response[3].toInt() and 0xff)
            assertTrue("O pacote recebido deve ser uma resposta DNS", flags and DNS_RESPONSE_FLAG != 0)
            return flags and DNS_RCODE_MASK
        }
    }

    private fun buildDnsQuery(domain: String): ByteArray {
        val encodedName = ByteArrayOutputStream().apply {
            domain.split('.').forEach { label ->
                val bytes = label.toByteArray(Charsets.US_ASCII)
                require(bytes.isNotEmpty() && bytes.size <= 63)
                write(bytes.size)
                write(bytes)
            }
            write(0)
        }.toByteArray()
        val identifier = NEXT_DNS_ID++
        return ByteArray(DNS_HEADER_SIZE + encodedName.size + DNS_QUESTION_TRAILER_SIZE).apply {
            this[0] = (identifier shr 8).toByte()
            this[1] = identifier.toByte()
            this[2] = 0x01 // recursion desired
            this[5] = 0x01 // one question
            System.arraycopy(encodedName, 0, this, DNS_HEADER_SIZE, encodedName.size)
            val trailerOffset = DNS_HEADER_SIZE + encodedName.size
            this[trailerOffset + 1] = 0x01 // type A
            this[trailerOffset + 3] = 0x01 // class IN
        }
    }

    private companion object {
        const val ALLOWED_HTTPS_URL = "https://example.org/"
        const val ALLOWED_DNS_NAME = "example.org"
        const val BLOCKED_DEBUG_CANARY = "blocked.example"
        const val REQUEST_TIMEOUT_MS = 15_000
        const val DNS_HEADER_SIZE = 12
        const val DNS_QUESTION_TRAILER_SIZE = 4
        const val DNS_PORT = 53
        const val DNS_RCODE_MASK = 0x0f
        const val DNS_RCODE_SUCCESS = 0
        const val DNS_RCODE_NAME_ERROR = 3
        const val DNS_RESPONSE_FLAG = 0x8000
        val TUN_DNS_IPV4 = byteArrayOf(10, 111, 0, 1)
        var NEXT_DNS_ID = 0x4c42
    }
}
