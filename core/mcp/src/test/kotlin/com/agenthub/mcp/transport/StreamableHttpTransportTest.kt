package com.agenthub.mcp.transport

import com.agenthub.mcp.protocol.jsonrpc.JsonRpcId
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcMessage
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
        val config = TransportConfig(endpointUrl = baseUrl)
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
    fun testHttp202AcceptedResponse() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(202)
        )

        val request = JsonRpcRequest(
            method = "notifications/initialized",
            id = JsonRpcId.StringId("req-2")
        )

        val events = transport.sendRequest(request).toList()

        assertEquals(2, events.size)
        assertTrue(events[0] is TransportEvent.HttpResponse)
        assertEquals(202, (events[0] as TransportEvent.HttpResponse).statusCode)
        assertTrue(events[1] is TransportEvent.Completed)
    }

    @Test
    fun testHttpErrorResponse() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(500)
                .setBody("Internal Server Error")
        )

        val request = JsonRpcRequest(
            method = "initialize",
            id = JsonRpcId.StringId("req-4")
        )

        var caught = false
        try {
            transport.sendRequest(request).toList()
        } catch (e: TransportException.HttpError) {
            caught = true
            assertEquals(500, e.statusCode)
        }
        assertTrue(caught)
    }
}
