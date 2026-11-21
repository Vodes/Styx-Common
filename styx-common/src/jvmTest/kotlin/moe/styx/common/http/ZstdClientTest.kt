package moe.styx.common.http

import com.sun.net.httpserver.HttpServer
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.util.Base64
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZstdClientTest {
    private val text = "A compressed response payload. ".repeat(10_000)

    // Produced with zstd from the repeated text above; this frame contains compressed blocks.
    private val zstd = Base64.getDecoder().decode(
        "KLUv/aTwugQARAEA+EEgY29tcHJlc3NlZCByZXNwb25zZSBwYXlsb2FkLiABAHv/i1w5AUwAAAhtAQD8/zkQAk0AAAhzAQDsOh0IAUB9aGM="
    )

    private fun gzip(): ByteArray = ByteArrayOutputStream().apply {
        GZIPOutputStream(this).use { it.write(text.toByteArray()) }
    }.toByteArray()

    private suspend fun withServer(
        body: ByteArray,
        encoding: String,
        block: suspend (String, AtomicReference<String>) -> Unit
    ) {
        val accepted = AtomicReference<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            accepted.set(exchange.requestHeaders.getFirst(HttpHeaders.AcceptEncoding))
            exchange.responseHeaders.add(HttpHeaders.ContentEncoding, encoding)
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            block("http://127.0.0.1:${server.address.port}/", accepted)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun decodesZstdAndNegotiatesWithOkHttp() = runBlocking {
        withServer(zstd, "zstd") { url, accepted ->
            getNativeClient(enableZstd = true).use { client ->
                val response = client.get(url)
                assertEquals(text, response.bodyAsText())
                assertEquals("zstd, gzip", accepted.get())
                assertNull(response.headers[HttpHeaders.ContentEncoding])
                assertNull(response.headers[HttpHeaders.ContentLength])
            }
        }
    }

    @Test
    fun gzipFallbackWorksWhenZstdIsEnabled() = runBlocking {
        withServer(gzip(), "gzip") { url, accepted ->
            getNativeClient(enableZstd = true).use { client ->
                assertEquals(text, client.get(url).bodyAsText())
                assertEquals("zstd, gzip", accepted.get())
            }
        }
    }

    @Test
    fun disabledZstdKeepsKtorGzipAndDeflateNegotiation() = runBlocking {
        withServer(gzip(), "gzip") { url, accepted ->
            getNativeClient(enableZstd = false).use { client ->
                assertEquals(text, client.get(url).bodyAsText())
                assertEquals(setOf("gzip;q=1.0", "deflate;q=0.5"), accepted.get().split(',').map(String::trim).toSet())
            }
        }
    }

    @Test
    fun explicitAcceptEncodingIsNotOverriddenOrDecoded() = runBlocking {
        withServer(zstd, "zstd") { url, accepted ->
            getNativeClient(enableZstd = true).use { client ->
                val response = client.get(url) { header(HttpHeaders.AcceptEncoding, "zstd") }
                assertEquals("zstd", accepted.get())
                assertEquals("zstd", response.headers[HttpHeaders.ContentEncoding])
                assertContentEquals(zstd, response.body<ByteArray>())
            }
        }
    }

    @Test
    fun zstdResponseCanBeReadBeforeServerFinishes() = runBlocking {
        val continueServer = CountDownLatch(1)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            exchange.responseHeaders.add(HttpHeaders.ContentEncoding, "zstd")
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.use { output ->
                output.write(zstd)
                output.flush()
                if (continueServer.await(5, TimeUnit.SECONDS)) output.write(zstd)
            }
        }
        server.start()
        try {
            getNativeClient(enableZstd = true).use { client ->
                client.prepareGet("http://127.0.0.1:${server.address.port}/").execute { response ->
                    val channel: ByteReadChannel = response.body()
                    val buffer = ByteArray(1024)
                    val count = withTimeout(3_000) { channel.readAvailable(buffer) }
                    assertTrue(count > 0)
                    assertFalse(channel.isClosedForRead)
                    assertContentEquals(text.toByteArray().copyOf(count), buffer.copyOf(count))
                    val received = ByteArrayOutputStream().apply { write(buffer, 0, count) }
                    continueServer.countDown()
                    while (true) {
                        val next = withTimeout(3_000) { channel.readAvailable(buffer) }
                        if (next < 0) break
                        received.write(buffer, 0, next)
                    }
                    assertEquals(text + text, received.toString(Charsets.UTF_8))
                }
            }
        } finally {
            continueServer.countDown()
            server.stop(0)
        }
    }
}
