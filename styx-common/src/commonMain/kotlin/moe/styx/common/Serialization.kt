package moe.styx.common

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.cbor.Cbor
import kotlinx.serialization.json.Json
import net.peanuuutz.tomlkt.Toml

val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = true
}

@OptIn(ExperimentalSerializationApi::class)
val cbor = Cbor {
    ignoreUnknownKeys = true
}

val toml = Toml {
    explicitNulls = true
    ignoreUnknownKeys = true
}

val prettyPrintJson = Json(json) {
    prettyPrint = true
}
