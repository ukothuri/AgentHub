package com.agenthub.mcp.protocol.jsonrpc

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

sealed interface JsonRpcMessage {
    data class Request(val request: JsonRpcRequest) : JsonRpcMessage
    data class Notification(val notification: JsonRpcNotification) : JsonRpcMessage
    data class SuccessResponse(val response: JsonRpcResponse) : JsonRpcMessage
    data class ErrorResponse(val response: JsonRpcResponse) : JsonRpcMessage
}

class JsonRpcCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    fun encodeRequest(request: JsonRpcRequest): String {
        return json.encodeToString(JsonRpcRequest.serializer(), request)
    }

    fun encodeNotification(notification: JsonRpcNotification): String {
        return json.encodeToString(JsonRpcNotification.serializer(), notification)
    }

    fun encodeResponse(response: JsonRpcResponse): String {
        return json.encodeToString(JsonRpcResponse.serializer(), response)
    }

    fun <T> decodeFromJsonElement(deserializer: DeserializationStrategy<T>, element: JsonElement): T {
        return json.decodeFromJsonElement(deserializer, element)
    }

    fun decodeMessage(jsonString: String): JsonRpcMessage {
        val jsonObject = try {
            json.decodeFromString(JsonObject.serializer(), jsonString)
        } catch (e: Exception) {
            throw SerializationException("Malformed JSON: ${e.message}", e)
        }

        // Validate jsonrpc field
        val jsonrpc = jsonObject["jsonrpc"]?.jsonPrimitive?.content
            ?: throw SerializationException("Missing 'jsonrpc' field in message")
        if (jsonrpc != "2.0") {
            throw SerializationException("Invalid 'jsonrpc' version: expected '2.0', found '$jsonrpc'")
        }

        val hasMethod = jsonObject.containsKey("method")
        val hasId = jsonObject.containsKey("id")
        val hasResult = jsonObject.containsKey("result")
        val hasError = jsonObject.containsKey("error")

        // Reject conflicting protocol fields (method together with result or error)
        if (hasMethod && (hasResult || hasError)) {
            throw SerializationException("Invalid JSON-RPC message: cannot contain both 'method' and 'result'/'error'")
        }

        return if (hasMethod) {
            if (hasId) {
                // Request
                val request = json.decodeFromJsonElement(JsonRpcRequest.serializer(), jsonObject)
                if (request.id is JsonRpcId.NullId) {
                    throw SerializationException("JSON-RPC Request ID cannot be null")
                }
                JsonRpcMessage.Request(request)
            } else {
                // Notification
                val notification = json.decodeFromJsonElement(JsonRpcNotification.serializer(), jsonObject)
                JsonRpcMessage.Notification(notification)
            }
        } else {
            // Response
            if (!hasId) {
                throw SerializationException("JSON-RPC Response must contain an 'id' field")
            }
            if (hasResult && hasError) {
                throw SerializationException("Response cannot contain both 'result' and 'error'")
            }
            if (!hasResult && !hasError) {
                throw SerializationException("Response must contain either 'result' or 'error'")
            }

            val id = jsonObject["id"]?.let {
                json.decodeFromJsonElement(JsonRpcId.serializer(), it)
            } ?: JsonRpcId.NullId

            val result: JsonElement? = if (hasResult) {
                jsonObject["result"] ?: JsonNull
            } else {
                null
            }

            val error: JsonRpcError? = if (hasError && jsonObject["error"] !is JsonNull) {
                json.decodeFromJsonElement(JsonRpcError.serializer(), jsonObject["error"]!!)
            } else {
                null
            }

            val response = JsonRpcResponse(
                jsonrpc = jsonrpc,
                result = result,
                error = error,
                id = id
            )

            if (response.error != null) {
                JsonRpcMessage.ErrorResponse(response)
            } else {
                JsonRpcMessage.SuccessResponse(response)
            }
        }
    }
}
