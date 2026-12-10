package com.agenthub.mcp.protocol.jsonrpc

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonRpcTest {

    private val codec = JsonRpcCodec()
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true }

    @Test
    fun testRequestSerializationWithStringId() {
        val request = JsonRpcRequest(
            method = "initialize",
            params = buildJsonObject { put("protocolVersion", "2025-03-26") },
            id = JsonRpcId.StringId("req-1")
        )

        val jsonString = codec.encodeRequest(request)
        val jsonElement = json.decodeFromString(JsonObject.serializer(), jsonString)

        assertEquals("2.0", jsonElement["jsonrpc"]?.jsonPrimitive?.content)
        assertEquals("initialize", jsonElement["method"]?.jsonPrimitive?.content)
        assertEquals("req-1", jsonElement["id"]?.jsonPrimitive?.content)
        assertNotNull(jsonElement["params"])

        val decodedMsg = codec.decodeMessage(jsonString)
        assertTrue(decodedMsg is JsonRpcMessage.Request)
        assertEquals(JsonRpcId.StringId("req-1"), (decodedMsg as JsonRpcMessage.Request).request.id)
    }

    @Test
    fun testStringIdsTrueAndFalsePreserved() {
        val jsonTrueId = """{"jsonrpc":"2.0","method":"ping","id":"true"}"""
        val decoded1 = codec.decodeMessage(jsonTrueId) as JsonRpcMessage.Request
        assertEquals(JsonRpcId.StringId("true"), decoded1.request.id)

        val jsonFalseId = """{"jsonrpc":"2.0","method":"ping","id":"false"}"""
        val decoded2 = codec.decodeMessage(jsonFalseId) as JsonRpcMessage.Request
        assertEquals(JsonRpcId.StringId("false"), decoded2.request.id)
    }

    @Test
    fun testRequestSerializationWithNumberId() {
        val request = JsonRpcRequest(
            method = "ping",
            id = JsonRpcId.NumberId(42)
        )

        val jsonString = codec.encodeRequest(request)
        val jsonElement = json.decodeFromString(JsonObject.serializer(), jsonString)

        assertEquals(42L, jsonElement["id"]?.jsonPrimitive?.longOrNull)

        val decodedMsg = codec.decodeMessage(jsonString)
        assertTrue(decodedMsg is JsonRpcMessage.Request)
        assertEquals(JsonRpcId.NumberId(42), (decodedMsg as JsonRpcMessage.Request).request.id)
    }

    @Test
    fun testNotificationSerialization() {
        val notification = JsonRpcNotification(
            method = "notifications/initialized",
            params = buildJsonObject { put("status", "ready") }
        )

        val jsonString = codec.encodeNotification(notification)
        val jsonElement = json.decodeFromString(JsonObject.serializer(), jsonString)

        assertEquals("2.0", jsonElement["jsonrpc"]?.jsonPrimitive?.content)
        assertEquals("notifications/initialized", jsonElement["method"]?.jsonPrimitive?.content)
        assertTrue(!jsonElement.containsKey("id"))

        val decodedMsg = codec.decodeMessage(jsonString)
        assertTrue(decodedMsg is JsonRpcMessage.Notification)
        assertEquals("notifications/initialized", (decodedMsg as JsonRpcMessage.Notification).notification.method)
    }

    @Test
    fun testResponseSerializationSuccess() {
        val response = JsonRpcResponse(
            result = buildJsonObject { put("tools", true) },
            id = JsonRpcId.StringId("req-1")
        )

        val jsonString = codec.encodeResponse(response)
        val jsonElement = json.decodeFromString(JsonObject.serializer(), jsonString)

        assertEquals("2.0", jsonElement["jsonrpc"]?.jsonPrimitive?.content)
        assertNotNull(jsonElement["result"])
        assertNull(jsonElement["error"])
        assertEquals("req-1", jsonElement["id"]?.jsonPrimitive?.content)

        val decodedMsg = codec.decodeMessage(jsonString)
        assertTrue(decodedMsg is JsonRpcMessage.SuccessResponse)
        assertEquals(JsonRpcId.StringId("req-1"), (decodedMsg as JsonRpcMessage.SuccessResponse).response.id)
    }

    @Test
    fun testExplicitNullResultDistinguished() {
        val response = JsonRpcResponse(
            result = JsonNull,
            id = JsonRpcId.StringId("req-1")
        )
        val jsonString = codec.encodeResponse(response)
        val decodedMsg = codec.decodeMessage(jsonString) as JsonRpcMessage.SuccessResponse
        assertEquals(JsonNull, decodedMsg.response.result)
    }

    @Test
    fun testResponseSerializationError() {
        val response = JsonRpcResponse(
            error = JsonRpcError(code = -32601, message = "Method not found"),
            id = JsonRpcId.NumberId(123)
        )

        val jsonString = codec.encodeResponse(response)
        val jsonElement = json.decodeFromString(JsonObject.serializer(), jsonString)

        assertNull(jsonElement["result"])
        assertNotNull(jsonElement["error"])
        assertEquals(123L, jsonElement["id"]?.jsonPrimitive?.longOrNull)

        val decodedMsg = codec.decodeMessage(jsonString)
        assertTrue(decodedMsg is JsonRpcMessage.ErrorResponse)
        assertEquals(-32601, (decodedMsg as JsonRpcMessage.ErrorResponse).response.error?.code)
    }

    @Test
    fun testResponseWithNullIdWhenValid() {
        val response = JsonRpcResponse(
            error = JsonRpcError(code = -32700, message = "Parse error"),
            id = JsonRpcId.NullId
        )

        val jsonString = codec.encodeResponse(response)
        val jsonElement = json.decodeFromString(JsonObject.serializer(), jsonString)

        assertEquals(JsonNull, jsonElement["id"])

        val decodedMsg = codec.decodeMessage(jsonString)
        assertTrue(decodedMsg is JsonRpcMessage.ErrorResponse)
        assertEquals(JsonRpcId.NullId, (decodedMsg as JsonRpcMessage.ErrorResponse).response.id)
    }

    @Test(expected = SerializationException::class)
    fun testBooleanIdRejected() {
        val jsonInput = """{"jsonrpc":"2.0","method":"ping","id":true}"""
        codec.decodeMessage(jsonInput)
    }

    @Test(expected = SerializationException::class)
    fun testObjectIdRejected() {
        val jsonInput = """{"jsonrpc":"2.0","method":"ping","id":{"key":"val"}}"""
        codec.decodeMessage(jsonInput)
    }

    @Test(expected = SerializationException::class)
    fun testArrayIdRejected() {
        val jsonInput = """{"jsonrpc":"2.0","method":"ping","id":[1]}"""
        codec.decodeMessage(jsonInput)
    }

    @Test(expected = SerializationException::class)
    fun testConflictingMethodAndResultRejected() {
        val jsonInput = """{"jsonrpc":"2.0","method":"ping","result":{},"id":1}"""
        codec.decodeMessage(jsonInput)
    }

    @Test(expected = SerializationException::class)
    fun testMissingJsonRpcFieldRejected() {
        val jsonInput = """{"method":"ping","id":1}"""
        codec.decodeMessage(jsonInput)
    }

    @Test(expected = SerializationException::class)
    fun testInvalidJsonRpcVersionRejected() {
        val jsonInput = """{"jsonrpc":"1.0","method":"ping","id":1}"""
        codec.decodeMessage(jsonInput)
    }

    @Test(expected = SerializationException::class)
    fun testResponseWithBothResultAndErrorRejected() {
        val jsonInput = """{"jsonrpc":"2.0","result":{},"error":{"code":-1,"message":"err"},"id":1}"""
        codec.decodeMessage(jsonInput)
    }

    @Test(expected = SerializationException::class)
    fun testResponseWithNeitherResultNorErrorRejected() {
        val jsonInput = """{"jsonrpc":"2.0","id":1}"""
        codec.decodeMessage(jsonInput)
    }

    @Test
    fun testUnknownExtensionFieldsPreserved() {
        val jsonInput = """{"jsonrpc":"2.0","method":"ping","id":1,"customExtension":"value"}"""
        val decoded = codec.decodeMessage(jsonInput)
        assertTrue(decoded is JsonRpcMessage.Request)
    }
}
