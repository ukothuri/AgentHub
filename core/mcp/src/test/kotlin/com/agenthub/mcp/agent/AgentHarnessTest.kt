package com.agenthub.mcp.agent

import com.agenthub.mcp.client.McpClient
import com.agenthub.mcp.llm.DemoLlmProvider
import com.agenthub.mcp.transport.StreamableHttpTransport
import com.agenthub.mcp.transport.TransportConfig
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AgentHarnessTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var transport: StreamableHttpTransport
    private lateinit var client: McpClient
    private lateinit var llmProvider: DemoLlmProvider
    private lateinit var harness: AgentHarness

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
        llmProvider = DemoLlmProvider()
        harness = AgentHarness(client, llmProvider)
    }

    @After
    fun tearDown() {
        client.disconnect()
        mockWebServer.shutdown()
    }

    @Test
    fun testAgentExecutionLoopWithToolCall() = runTest {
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
                            "description": "Search movies",
                            "inputSchema": { "type": "object" }
                        }
                    ]
                },
                "id": "req-2"
            }
        """.trimIndent()

        val toolCallResponse = """
            {
                "jsonrpc": "2.0",
                "result": {
                    "content": [
                        { "type": "text", "text": "Interstellar (2014) - Rating: 8.7" }
                    ]
                },
                "id": "req-3"
            }
        """.trimIndent()

        mockWebServer.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(initResponse))
        mockWebServer.enqueue(MockResponse().setResponseCode(202))
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(toolsResponse))
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(toolCallResponse))

        client.connect()

        llmProvider.shouldCallToolFirst = true
        llmProvider.customResponseText = "Here is the top recommendation: Interstellar."

        val events = harness.executeObjective("Recommend a sci-fi movie").toList()

        assertTrue(events.any { it is AgentEvent.ToolExecution && it.toolName == "search_movies" })
        assertTrue(events.any { it is AgentEvent.FinalAnswer && it.answer.contains("Interstellar") })
    }
}
