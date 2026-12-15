package com.tobirama.terrarium.data

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress

/** The proxy's 429 bodies become friendly lines (the per-IP wallet cap in particular). */
class ProxyLimitTest {
    private fun serve(status: Int, body: String, block: (String) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { ex ->
            val bytes = body.toByteArray()
            ex.sendResponseHeaders(status, bytes.size.toLong()); ex.responseBody.use { it.write(bytes) }
        }
        server.start()
        try { block("http://127.0.0.1:${server.address.port}") } finally { server.stop(0) }
    }

    @Test fun walletLimitIsFriendly() = serve(429, """{"error":"wallet_limit"}""") { base ->
        val e = runCatching { runBlocking { ProxyClient(base).portfolio("86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY") } }.exceptionOrNull()
        assertTrue(e is ProxyClient.ProxyException)
        e as ProxyClient.ProxyException
        assertEquals(429, e.status); assertEquals("wallet_limit", e.code)
        assertTrue(e.friendly!!.startsWith("You've looked at 5 different wallets this hour"))
    }

    @Test fun otherErrorsHaveNoFriendlyLine() = serve(502, """{"error":"upstream","service":"helius"}""") { base ->
        val e = runCatching { runBlocking { ProxyClient(base).portfolio("86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY") } }.exceptionOrNull() as ProxyClient.ProxyException
        assertEquals("upstream", e.code); assertEquals(null, e.friendly)
    }
}
