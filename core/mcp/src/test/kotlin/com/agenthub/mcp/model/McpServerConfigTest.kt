package com.agenthub.mcp.model

import org.junit.Assert.assertEquals
import org.junit.Test

class McpServerConfigTest {

    @Test
    fun testServerConfigSerializationModel() {
        val config = McpServerConfig(
            id = "server-1",
            name = "Local MCP Server",
            endpointUrl = "http://localhost:8080/mcp"
        )

        assertEquals("server-1", config.id)
        assertEquals("Local MCP Server", config.name)
        assertEquals("http://localhost:8080/mcp", config.endpointUrl)
        assertEquals(true, config.isEnabled)
    }
}
