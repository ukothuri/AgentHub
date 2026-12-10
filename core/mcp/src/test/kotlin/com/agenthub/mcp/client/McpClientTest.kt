package com.agenthub.mcp.client

import com.agenthub.mcp.transport.StreamableHttpTransport
import com.agenthub.mcp.transport.TransportConfig
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class McpClientTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var transport: StreamableHttpTransport
    private lateinit var client: McpClient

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
        client = McpClient(transport)
    }

    @After
    fun tearDown() {
        client.disconnect()
        mockWebServer.shutdown()
    }

    @Test
    fun testInitializationHandshakeSuccess() = runTest {
        val initResponse = """
            {
                "jsonrpc": "2.0",
                "result": {
                    "protocolVersion": "2025-03-26",
                    "serverInfo": {
                        "name": "TestMcpServer",
                        "version": "1.2.3"
                    }
                },
                "id": "init-1"
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(initResponse)
        )

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(202)
        )

        client.connect()

        val state = client.connectionState.value
        assertTrue(state is ConnectionState.Connected)
        val connectedState = state as ConnectionState.Connected
        assertEquals("TestMcpServer", connectedState.serverInfo?.name)
        assertEquals("1.2.3", connectedState.serverInfo?.version)
        assertEquals("2025-03-26", connectedState.negotiatedVersion)
    }

    @Test
    fun testListToolsDiscovery() = runTest {
        val initResponse = """
            {
                "jsonrpc": "2.0",
                "result": {
                    "protocolVersion": "2025-03-26",
                    "serverInfo": { "name": "Server", "version": "1.0" }
                },
                "id": "init-1"
            }
        """.trimIndent()

        val toolsResponse = """
            {
                "jsonrpc": "2.0",
                "result": {
                    "tools": [
                        {
                            "name": "search_movies",
                            "description": "Search for movies by query",
                            "inputSchema": {
                                "type": "object",
                                "properties": {
                                    "query": { "type": "string" }
                                }
                            }
                        }
                    ]
                },
                "id": "req-2"
            }
        """.trimIndent()

        mockWebServer.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(initResponse))
        mockWebServer.enqueue(MockResponse().setResponseCode(202))
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(toolsResponse))

        client.connect()
        val toolsResult = client.listTools()

        assertEquals(1, toolsResult.tools.size)
        assertEquals("search_movies", toolsResult.tools[0].name)
        assertEquals("Search for movies by query", toolsResult.tools[0].description)
    }
}
