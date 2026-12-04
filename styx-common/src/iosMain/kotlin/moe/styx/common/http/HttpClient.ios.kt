package moe.styx.common.http

import io.ktor.client.*
import io.ktor.client.engine.darwin.*

actual fun getNativeClient(enableZstd: Boolean, block: HttpClientConfig<*>.() -> Unit): HttpClient = HttpClient(Darwin) {
    block()
}
