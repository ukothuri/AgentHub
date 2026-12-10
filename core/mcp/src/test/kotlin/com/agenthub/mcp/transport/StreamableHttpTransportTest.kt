package com.agenthub.mcp.transport

import com.agenthub.mcp.protocol.jsonrpc.JsonRpcId
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcMessage
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcNotification
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcRequest
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StreamableHttpTransportTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var transport: StreamableHttpTransport

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
        val baseUrl = mockWebServer.url("/mcp").toString()
        val config = TransportConfig(
            endpointUrl = baseUrl,
            allowInsecureHttpForTests = true
        )
        transport = StreamableHttpTransport(config)
    }

    @After
    fun tearDown() {
        transport.close()
        mockWebServer.shutdown()
    }

    @Test
    fun testSuccessfulJsonPostResponse() = runTest {
        val jsonResponse = """
            {
                "jsonrpc": "2.0",
                "result": {"protocolVersion": "2025-03-26"},
                "id": "req-1"
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(jsonResponse)
        )

        val request = JsonRpcRequest(
            method = "initialize",
            id = JsonRpcId.StringId("req-1")
        )

        val events = transport.sendRequest(request).toList()

        assertEquals(3, events.size)
        assertTrue(events[0] is TransportEvent.HttpResponse)
        val msgEvent = events[1] as TransportEvent.Message
        assertTrue(msgEvent.jsonRpcMessage is JsonRpcMessage.SuccessResponse)
        assertEquals(JsonRpcId.StringId("req-1"), (msgEvent.jsonRpcMessage as JsonRpcMessage.SuccessResponse).response.id)
        assertTrue(events[2] is TransportEvent.Completed)
    }

    @Test
    fun testNotificationHttp202Accepted() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(202)
        )

        val notification = JsonRpcNotification(
            method = "notifications/initialized"
        )

        val events = transport.sendMessage(JsonRpcMessage.Notification(notification)).toList()

        assertEquals(2, events.size)
        assertEquals(202, (events[0] as TransportEvent.HttpResponse).statusCode)
        assertTrue(events[1] is TransportEvent.Completed)
    }

    @Test(expected = TransportException.HttpError::class)
    fun testRequestReceivingHttp202Rejected() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(202)
        )

        val request = JsonRpcRequest(
            method = "initialize",
            id = JsonRpcId.StringId("req-2")
        )

        transport.sendRequest(request).toList()
    }

    @Test(expected = TransportException.SizeLimitExceeded::class)
    fun testOversizedResponseRejected() = runTest {
        val largeBody = "a".repeat(100)
        val config = TransportConfig(
            endpointUrl = mockWebServer.url("/mcp").toString(),
            maxResponseBytes = 50L,
            allowInsecureHttpForTests = true
        )
        val restrictedTransport = StreamableHttpTransport(config)

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(largeBody)
        )

        val request = JsonRpcRequest(
            method = "ping",
            id = JsonRpcId.StringId("req-3")
        )

        try {
            restrictedTransport.sendRequest(request).toList()
        } finally {
            restrictedTransport.close()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun testInsecureHttpRejectedByDefault() {
        TransportConfig(endpointUrl = "http://example.com/mcp", allowInsecureHttpForTests = false)
        StreamableHttpTransport(TransportConfig(endpointUrl = "http://example.com/mcp", allowInsecureHttpForTests = false))
    }
}
