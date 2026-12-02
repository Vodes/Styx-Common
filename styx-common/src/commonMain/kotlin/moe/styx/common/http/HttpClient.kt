package moe.styx.common.http

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.cookies.*
import io.ktor.client.plugins.websocket.*
import io.ktor.client.request.*
import io.ktor.client.utils.*
import io.ktor.http.*
import io.ktor.utils.io.*
import kotlinx.io.readByteArray
import moe.styx.common.json
import moe.styx.common.util.Log
import moe.styx.common.util.SYSTEMFILES
import okio.Path
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

private var initializedHttpClient: HttpClient? = null

val httpClient: HttpClient
    get() = initializedHttpClient ?: getHttpClient()

/** See [getNativeClient] for platform-specific Zstd behavior. */
fun getHttpClient(userAgent: String? = null, enableZstd: Boolean = false): HttpClient {
    initializedHttpClient = getNativeClient(enableZstd) {
        if (!userAgent.isNullOrBlank())
            install(UserAgent) {
                agent = userAgent
            }

        install(ContentNegotiation) {
            json
        }
        install(HttpCookies)
        install(WebSockets) {
            pingInterval = 20.seconds
        }
        install(HttpRequestRetry) {
            maxRetries = 2
            delayMillis(true) { 500 }
            retryOnException(2, false)
        }
    }
    return initializedHttpClient as HttpClient
}

sealed class DownloadResult {
    data object OK : DownloadResult()
    data object AbortExists : DownloadResult()
    data object FailedIO : DownloadResult()
    data object FailedRemote : DownloadResult()
    data object FailedUnknown : DownloadResult()
}

suspend fun downloadFileStream(url: String, outputPath: Path, progressCallback: (Int) -> Unit = {}): DownloadResult {
    if (SYSTEMFILES.exists(outputPath))
        return DownloadResult.AbortExists

    val result = runCatching {
        httpClient.prepareGet(url) {
            onDownload { bytesSentTotal, contentLength ->
                if (contentLength != null)
                    progressCallback((bytesSentTotal * 100f / contentLength).roundToInt())
            }
        }.execute { resp ->
            if (!resp.status.isSuccess()) {
                Log.e { "Failed to download file! (Response code ${resp.status.value})" }
                return@execute DownloadResult.FailedRemote
            }
            val channel: ByteReadChannel = resp.body()
            SYSTEMFILES.write(outputPath) {
                while (!channel.isClosedForRead) {
                    val packet = channel.readRemaining(DEFAULT_HTTP_BUFFER_SIZE.toLong())
                    while (!packet.exhausted()) {
                        val bytes = packet.readByteArray()
                        write(bytes)
                    }
                }
            }
            return@execute DownloadResult.OK
        }
    }.onFailure {
        Log.e(exception = it) { "Failed to download file!" }
        return DownloadResult.FailedIO
    }
    return result.getOrNull() ?: DownloadResult.FailedUnknown
}

/**
 * When Zstd is enabled on Android or JVM, OkHttp negotiates and decodes Zstd and gzip.
 * Explicit `Accept-Encoding` headers, including those added by Ktor's ContentEncoding plugin,
 * bypass that transparent decoding. The flag has no effect on iOS.
 */
expect fun getNativeClient(enableZstd: Boolean = false, block: HttpClientConfig<*>.() -> Unit = {}): HttpClient
