package moe.styx.common.data.gateway

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import moe.styx.common.json

val gatewayJson: Json = Json(json) {
    classDiscriminator = "type"
    encodeDefaults = true
    explicitNulls = false
    ignoreUnknownKeys = true
}

sealed interface GatewayDecodeResult<out T> {
    data class Decoded<T>(val message: T) : GatewayDecodeResult<T>
    data class UnknownType(val type: String) : GatewayDecodeResult<Nothing>
    data class Malformed(val reason: String) : GatewayDecodeResult<Nothing>
}

fun encodeGatewayClientMessage(message: GatewayClientMessage): String =
    gatewayJson.encodeToString(GatewayClientMessage.serializer(), message)

fun encodeGatewayServerMessage(message: GatewayServerMessage): String =
    gatewayJson.encodeToString(GatewayServerMessage.serializer(), message)

fun decodeGatewayClientMessage(raw: String): GatewayDecodeResult<GatewayClientMessage> =
    decodeGatewayEnvelope(raw, GatewayClientMessage.knownTypes) { element ->
        gatewayJson.decodeFromJsonElement<GatewayClientMessage>(element)
    }

fun decodeGatewayServerMessage(raw: String): GatewayDecodeResult<GatewayServerMessage> =
    decodeGatewayEnvelope(raw, GatewayServerMessage.knownTypes) { element ->
        gatewayJson.decodeFromJsonElement<GatewayServerMessage>(element)
    }

private inline fun <T> decodeGatewayEnvelope(
    raw: String,
    knownTypes: Set<String>,
    decode: (JsonObject) -> T
): GatewayDecodeResult<T> {
    val element = runCatching { gatewayJson.parseToJsonElement(raw) }
        .getOrElse { return GatewayDecodeResult.Malformed(it.message ?: "Invalid JSON") }
    val obj = element as? JsonObject
        ?: return GatewayDecodeResult.Malformed("Expected JSON object")
    val type = (obj["type"] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
        ?: return GatewayDecodeResult.Malformed("Missing or non-string 'type' discriminator")
    if (type !in knownTypes) {
        return GatewayDecodeResult.UnknownType(type)
    }
    return runCatching { GatewayDecodeResult.Decoded(decode(obj)) }
        .getOrElse { GatewayDecodeResult.Malformed(it.message ?: "Failed to decode '$type'") }
}
