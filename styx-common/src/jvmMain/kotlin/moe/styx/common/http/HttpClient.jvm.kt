package moe.styx.common.http

import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.compression.*
import okhttp3.CompressionInterceptor
import okhttp3.Gzip
import okhttp3.zstd.Zstd
import java.util.concurrent.TimeUnit

actual fun getNativeClient(enableZstd: Boolean, block: HttpClientConfig<*>.() -> Unit): HttpClient = HttpClient(OkHttp) {
    engine {
        config {
            pingInterval(20, TimeUnit.SECONDS)
            if (enableZstd) {
                addInterceptor(CompressionInterceptor(Zstd, Gzip))
            }
        }
    }
    if (!enableZstd) {
        install(ContentEncoding) {
            gzip(1.0F)
            deflate(0.5F)
        }
    }
    block()
}
