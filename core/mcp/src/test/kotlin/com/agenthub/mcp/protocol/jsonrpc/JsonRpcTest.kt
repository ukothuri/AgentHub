package com.agenthub.mcp.protocol.jsonrpc

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonRpcTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true }

    @Test
    fun testRequestSerializationWithStringId() {
        val request = JsonRpcRequest(
            method = "initialize",
            params = buildJsonObject { put("protocolVersion", "2024-11-05") },
            id = JsonRpcId.StringId("req-1")
        )

        val jsonString = json.encodeToString(JsonRpcRequest.serializer(), request)
        assertTrue(jsonString.contains("jsonrpc"))
        assertTrue(jsonString.contains("initialize"))
        assertTrue(jsonString.contains("req-1"))

        val deserialized = json.decodeFromString(JsonRpcRequest.serializer(), jsonString)
        assertEquals("initialize", deserialized.method)
        assertEquals(JsonRpcId.StringId("req-1"), deserialized.id)
        assertNotNull(deserialized.params)
    }

    @Test
    fun testRequestSerializationWithNumberId() {
        val request = JsonRpcRequest(
            method = "ping",
            id = JsonRpcId.NumberId(42)
        )

        val jsonString = json.encodeToString(JsonRpcRequest.serializer(), request)
        assertTrue(jsonString.contains("42"))

        val deserialized = json.decodeFromString(JsonRpcRequest.serializer(), jsonString)
        assertEquals(JsonRpcId.NumberId(42), deserialized.id)
    }

    @Test
    fun testNotificationSerialization() {
        val notification = JsonRpcNotification(
            method = "notifications/initialized",
            params = buildJsonObject { put("status", "ready") }
        )

        val jsonString = json.encodeToString(JsonRpcNotification.serializer(), notification)
        assertTrue(!jsonString.contains("id"))

        val deserialized = json.decodeFromString(JsonRpcNotification.serializer(), jsonString)
        assertEquals("notifications/initialized", deserialized.method)
        assertNotNull(deserialized.params)
    }

    @Test
    fun testResponseSerializationSuccess() {
        val response = JsonRpcResponse(
            result = buildJsonObject { put("tools", true) },
            id = JsonRpcId.StringId("req-1")
        )

        val jsonString = json.encodeToString(JsonRpcResponse.serializer(), response)
        assertTrue(jsonString.contains("result"))
        assertTrue(!jsonString.contains("error"))

        val deserialized = json.decodeFromString(JsonRpcResponse.serializer(), jsonString)
        assertNotNull(deserialized.result)
        assertNull(deserialized.error)
        assertEquals(JsonRpcId.StringId("req-1"), deserialized.id)
    }

    @Test
    fun testResponseSerializationError() {
        val response = JsonRpcResponse(
            error = JsonRpcError(code = -32601, message = "Method not found"),
            id = JsonRpcId.NumberId(123)
        )

        val jsonString = json.encodeToString(JsonRpcResponse.serializer(), response)
        assertTrue(jsonString.contains("error"))
        assertTrue(!jsonString.contains("result"))

        val deserialized = json.decodeFromString(JsonRpcResponse.serializer(), jsonString)
        assertNull(deserialized.result)
        assertNotNull(deserialized.error)
        assertEquals(-32601, deserialized.error?.code)
        assertEquals("Method not found", deserialized.error?.message)
    }

    @Test
    fun testResponseWithNullIdWhenValid() {
        val response = JsonRpcResponse(
            error = JsonRpcError(code = -32700, message = "Parse error"),
            id = null
        )

        val jsonString = json.encodeToString(JsonRpcResponse.serializer(), response)
        assertTrue(jsonString.contains("error"))

        val deserialized = json.decodeFromString(JsonRpcResponse.serializer(), jsonString)
        assertEquals(JsonRpcId.NullId, deserialized.resolvedId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testResponseValidationFailsWithBothResultAndError() {
        JsonRpcResponse(
            result = buildJsonObject { put("ok", true) },
            error = JsonRpcError(code = -32603, message = "Error"),
            id = JsonRpcId.NumberId(1)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun testRequestValidationFailsWithNullId() {
        JsonRpcRequest(
            method = "test",
            id = JsonRpcId.NullId
        )
    }

    @Test
    fun testUnknownFieldsIgnored() {
        val jsonInput = """
            {
                "jsonrpc": "2.0",
                "method": "ping",
                "params": {},
                "id": 1,
                "unknownField": "shouldBeIgnored"
            }
        """.trimIndent()

        val deserialized = json.decodeFromString(JsonRpcRequest.serializer(), jsonInput)
        assertEquals("ping", deserialized.method)
    }
}
