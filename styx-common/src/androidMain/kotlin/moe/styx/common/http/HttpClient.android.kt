package moe.styx.common.http

import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.compression.*
import okhttp3.CompressionInterceptor
import okhttp3.Gzip
import okhttp3.zstd.Zstd

actual fun getNativeClient(enableZstd: Boolean, block: HttpClientConfig<*>.() -> Unit): HttpClient {
    return HttpClient(OkHttp) {
        if (enableZstd) {
            engine {
                config { addInterceptor(CompressionInterceptor(Zstd, Gzip)) }
            }
        } else {
            install(ContentEncoding) {
                gzip(1.0F)
                deflate(0.5F)
            }
        }
        block()
    }
}
