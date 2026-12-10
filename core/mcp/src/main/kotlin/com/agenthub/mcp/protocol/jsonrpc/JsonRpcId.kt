package com.agenthub.mcp.protocol.jsonrpc

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

@Serializable(with = JsonRpcIdSerializer::class)
sealed interface JsonRpcId {
    data class StringId(val value: String) : JsonRpcId {
        override fun toString(): String = value
    }
    data class NumberId(val value: Long) : JsonRpcId {
        override fun toString(): String = value.toString()
    }
    object NullId : JsonRpcId {
        override fun toString(): String = "null"
    }
}

object JsonRpcIdSerializer : KSerializer<JsonRpcId> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("JsonRpcId", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: JsonRpcId) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("Expected JsonEncoder")
        when (value) {
            is JsonRpcId.StringId -> jsonEncoder.encodeJsonElement(JsonPrimitive(value.value))
            is JsonRpcId.NumberId -> jsonEncoder.encodeJsonElement(JsonPrimitive(value.value))
            is JsonRpcId.NullId -> jsonEncoder.encodeJsonElement(JsonNull)
        }
    }

    override fun deserialize(decoder: Decoder): JsonRpcId {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("Expected JsonDecoder")
        when (val element = jsonDecoder.decodeJsonElement()) {
            is JsonNull -> return JsonRpcId.NullId
            is JsonPrimitive -> {
                if (element.booleanOrNull != null) {
                    throw SerializationException("Boolean IDs are not permitted in JSON-RPC 2.0")
                }
                if (element.isString) {
                    val content = element.content
                    if (content.isEmpty()) {
                        throw SerializationException("String ID cannot be empty")
                    }
                    return JsonRpcId.StringId(content)
                } else {
                    val longVal = element.longOrNull
                        ?: throw SerializationException("Unsupported numeric ID format: $element")
                    return JsonRpcId.NumberId(longVal)
                }
            }
            is JsonObject -> throw SerializationException("Object IDs are not permitted in JSON-RPC 2.0")
            is JsonArray -> throw SerializationException("Array IDs are not permitted in JSON-RPC 2.0")
        }
    }
}
