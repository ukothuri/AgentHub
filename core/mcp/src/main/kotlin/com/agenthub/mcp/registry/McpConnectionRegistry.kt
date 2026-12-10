package com.agenthub.mcp.registry

import com.agenthub.mcp.client.ConnectionState
import com.agenthub.mcp.client.McpClient
import com.agenthub.mcp.model.McpServerConfig
import com.agenthub.mcp.model.McpTool
import com.agenthub.mcp.transport.StreamableHttpTransport
import com.agenthub.mcp.transport.TransportConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ConnectedServerSession(
    val serverConfig: McpServerConfig,
    val client: McpClient,
    val tools: List<McpTool> = emptyList()
)

class McpConnectionRegistry {
    private val _servers = MutableStateFlow<List<McpServerConfig>>(
        listOf(
            McpServerConfig("preset-1", "DeepWiki Public MCP", "https://mcp.deepwiki.com/mcp", true),
            McpServerConfig("preset-2", "Context7 Public MCP", "https://mcp.context7.com/mcp", true)
        )
    )
    val servers: StateFlow<List<McpServerConfig>> = _servers.asStateFlow()

    private val _activeSessions = MutableStateFlow<Map<String, ConnectedServerSession>>(emptyMap())
    val activeSessions: StateFlow<Map<String, ConnectedServerSession>> = _activeSessions.asStateFlow()

    private val _connectionStates = MutableStateFlow<Map<String, ConnectionState>>(emptyMap())
    val connectionStates: StateFlow<Map<String, ConnectionState>> = _connectionStates.asStateFlow()

    suspend fun addServer(name: String, endpointUrl: String) {
        val newServer = McpServerConfig(
            id = System.currentTimeMillis().toString(),
            name = name,
            endpointUrl = endpointUrl,
            isEnabled = true
        )
        _servers.update { it + newServer }
    }

    suspend fun removeServer(serverId: String) {
        disconnectServer(serverId)
        _servers.update { it.filterNot { s -> s.id == serverId } }
    }

    suspend fun connectServer(serverId: String): Result<Unit> {
        val server = _servers.value.find { it.id == serverId } ?: return Result.failure(IllegalArgumentException("Server not found"))
        _connectionStates.update { it + (serverId to ConnectionState.Connecting) }

        return try {
            val transport = StreamableHttpTransport(
                TransportConfig(
                    endpointUrl = server.endpointUrl,
                    allowInsecureHttpForTests = server.endpointUrl.startsWith("http://")
                )
            )
            val client = McpClient(transport)
            client.connect()

            val toolsResult = try { client.listTools() } catch (_: Exception) { com.agenthub.mcp.model.ListToolsResult(emptyList()) }
            val session = ConnectedServerSession(server, client, toolsResult.tools)

            _activeSessions.update { it + (serverId to session) }
            _connectionStates.update { it + (serverId to client.connectionState.value) }
            Result.success(Unit)
        } catch (e: Exception) {
            _connectionStates.update { it + (serverId to ConnectionState.Failed(e)) }
            Result.failure(e)
        }
    }

    suspend fun disconnectServer(serverId: String) {
        _activeSessions.value[serverId]?.client?.disconnect()
        _activeSessions.update { it - serverId }
        _connectionStates.update { it + (serverId to ConnectionState.Disconnected) }
    }

    fun getAllDiscoveredTools(): List<Pair<String, McpTool>> {
        val result = mutableListOf<Pair<String, McpTool>>()
        _activeSessions.value.forEach { (_, session) ->
            session.tools.forEach { tool ->
                result.add(session.serverConfig.name to tool)
            }
        }
        return result
    }

    suspend fun callToolOnAnyServer(toolName: String, arguments: kotlinx.serialization.json.JsonObject?): com.agenthub.mcp.model.ToolCallResult {
        for ((_, session) in _activeSessions.value) {
            if (session.tools.any { it.name == toolName }) {
                return session.client.callTool(toolName, arguments)
            }
        }
        throw IllegalArgumentException("Tool '$toolName' not found on any connected MCP server.")
    }
}
