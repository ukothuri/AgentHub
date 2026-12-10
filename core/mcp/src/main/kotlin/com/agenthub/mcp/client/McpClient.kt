/**
 * Copyright 2025 AgentHub. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.agenthub.mcp.client

import com.agenthub.mcp.model.GetPromptResult
import com.agenthub.mcp.model.ListPromptsResult
import com.agenthub.mcp.model.ListResourcesResult
import com.agenthub.mcp.model.ListToolsResult
import com.agenthub.mcp.model.ReadResourceResult
import com.agenthub.mcp.model.ToolCallResult
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcCodec
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcId
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcMessage
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcNotification
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcRequest
import com.agenthub.mcp.transport.McpTransport
import com.agenthub.mcp.transport.TransportEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Represents the connection lifecycle state of an [McpClient] session.
 */
sealed interface ConnectionState {
    object Disconnected : ConnectionState
    object Connecting : ConnectionState
    object Initializing : ConnectionState
    data class Connected(val serverInfo: ServerInfo?, val negotiatedVersion: String) : ConnectionState
    object Disconnecting : ConnectionState
    data class Failed(val error: Throwable) : ConnectionState
}

/**
 * Metadata about the MCP client instance.
 */
data class ClientInfo(
    val name: String = "AgentHub",
    val version: String = "1.0.0"
)

/**
 * Metadata about the connected MCP server.
 */
data class ServerInfo(
    val name: String,
    val version: String,
    val protocolVersion: String
)

/**
 * High-level Model Context Protocol (MCP) client managing transport communication,
 * initialization handshakes, and capability discovery (Tools, Resources, Prompts).
 */
class McpClient(
    private val transport: McpTransport,
    private val clientInfo: ClientInfo = ClientInfo(),
    private val requestedProtocolVersion: String = "2025-03-26",
    private val codec: JsonRpcCodec = JsonRpcCodec()
) {
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val pendingRequests = ConcurrentHashMap<String, CompletableDeferred<com.agenthub.mcp.protocol.jsonrpc.JsonRpcResponse>>()
    private val idCounter = AtomicLong(1L)

    /**
     * Gracefully disconnects the client session and closes underlying transports.
     */
    fun disconnect() {
        _connectionState.update { ConnectionState.Disconnecting }
        pendingRequests.values.forEach {
            it.completeExceptionally(IllegalStateException("Client disconnected"))
        }
        pendingRequests.clear()
        try {
            transport.close()
        } catch (_: Exception) {}
        _connectionState.update { ConnectionState.Disconnected }
    }

    /**
     * Establishes connection and performs the MCP initialization handshake.
     */
    suspend fun connect(timeoutMillis: Long = 10_000L) {
        if (_connectionState.value is ConnectionState.Connected || _connectionState.value is ConnectionState.Initializing) {
            return
        }

        _connectionState.update { ConnectionState.Connecting }

        try {
            withContext(Dispatchers.Default.limitedParallelism(1)) {
                withTimeout(timeoutMillis) {
                    _connectionState.update { ConnectionState.Initializing }

                    val initId = "init-${idCounter.getAndIncrement()}"
                    val initParams = buildJsonObject {
                        put("protocolVersion", requestedProtocolVersion)
                        put("clientInfo", buildJsonObject {
                            put("name", clientInfo.name)
                            put("version", clientInfo.version)
                        })
                        put("capabilities", buildJsonObject {})
                    }

                    val initRequest = JsonRpcRequest(
                        method = "initialize",
                        params = initParams,
                        id = JsonRpcId.StringId(initId)
                    )

                    val responseDeferred = CompletableDeferred<com.agenthub.mcp.protocol.jsonrpc.JsonRpcResponse>()
                    pendingRequests[initId] = responseDeferred

                    transport.sendRequest(initRequest).collect { event ->
                        handleTransportEvent(event)
                    }

                    val initResponse = responseDeferred.await()
                    if (initResponse.error != null) {
                        throw IllegalStateException("Initialization failed: ${initResponse.error.message}")
                    }

                    val result = initResponse.result
                    var serverName = "Unknown Server"
                    var serverVersion = "1.0.0"
                    var negotiatedVersion = requestedProtocolVersion

                    result?.let { res ->
                        try {
                            val jsonObj = res as? JsonObject
                            jsonObj?.get("protocolVersion")?.let { negotiatedVersion = it.toString().removeSurrounding("\"") }
                            val sInfo = jsonObj?.get("serverInfo") as? JsonObject
                            sInfo?.get("name")?.let { serverName = it.toString().removeSurrounding("\"") }
                            sInfo?.get("version")?.let { serverVersion = it.toString().removeSurrounding("\"") }
                        } catch (_: Exception) {}
                    }

                    val initializedNotification = JsonRpcNotification(
                        method = "notifications/initialized"
                    )
                    transport.sendMessage(JsonRpcMessage.Notification(initializedNotification)).collect {}

                    _connectionState.update {
                        ConnectionState.Connected(
                            ServerInfo(serverName, serverVersion, negotiatedVersion),
                            negotiatedVersion
                        )
                    }
                }
            }
        } catch (e: Exception) {
            _connectionState.update { ConnectionState.Failed(e) }
            disconnect()
            throw e
        }
    }

    private fun handleTransportEvent(event: TransportEvent) {
        when (event) {
            is TransportEvent.Message -> {
                when (val msg = event.jsonRpcMessage) {
                    is JsonRpcMessage.SuccessResponse -> {
                        val idStr = msg.response.id.toString()
                        pendingRequests.remove(idStr)?.complete(msg.response)
                    }
                    is JsonRpcMessage.ErrorResponse -> {
                        val idStr = msg.response.id.toString()
                        pendingRequests.remove(idStr)?.complete(msg.response)
                    }
                    is JsonRpcMessage.Request -> {}
                    is JsonRpcMessage.Notification -> {}
                }
            }
            else -> {}
        }
    }

    /**
     * Sends a JSON-RPC request to the connected MCP server.
     */
    suspend fun sendRequest(method: String, params: JsonElement? = null, timeoutMillis: Long = 10_000L): com.agenthub.mcp.protocol.jsonrpc.JsonRpcResponse {
        val state = _connectionState.value
        if (state !is ConnectionState.Connected) {
            throw IllegalStateException("Cannot send request when not connected. Current state: $state")
        }

        val reqId = "req-${idCounter.getAndIncrement()}"
        val request = JsonRpcRequest(
            method = method,
            params = params,
            id = JsonRpcId.StringId(reqId)
        )

        val deferred = CompletableDeferred<com.agenthub.mcp.protocol.jsonrpc.JsonRpcResponse>()
        pendingRequests[reqId] = deferred

        return withContext(Dispatchers.Default.limitedParallelism(1)) {
            withTimeout(timeoutMillis) {
                transport.sendMessage(JsonRpcMessage.Request(request)).collect { event ->
                    handleTransportEvent(event)
                }
                deferred.await()
            }
        }
    }

    /**
     * Discovers available tools provided by the MCP server.
     */
    suspend fun listTools(cursor: String? = null): ListToolsResult {
        val params = cursor?.let { buildJsonObject { put("cursor", it) } }
        val response = sendRequest("tools/list", params)
        if (response.error != null) {
            throw IllegalStateException("Failed to list tools: ${response.error.message}")
        }
        return response.result?.let {
            codec.decodeFromJsonElement(ListToolsResult.serializer(), it)
        } ?: ListToolsResult(emptyList())
    }

    /**
     * Executes a tool on the MCP server with provided arguments.
     */
    suspend fun callTool(name: String, arguments: JsonObject? = null): ToolCallResult {
        val params = buildJsonObject {
            put("name", name)
            if (arguments != null) {
                put("arguments", arguments)
            }
        }
        val response = sendRequest("tools/call", params)
        if (response.error != null) {
            throw IllegalStateException("Tool execution failed: ${response.error.message}")
        }
        return response.result?.let {
            codec.decodeFromJsonElement(ToolCallResult.serializer(), it)
        } ?: ToolCallResult(emptyList(), isError = true)
    }

    /**
     * Lists available resources on the MCP server.
     */
    suspend fun listResources(cursor: String? = null): ListResourcesResult {
        val params = cursor?.let { buildJsonObject { put("cursor", it) } }
        val response = sendRequest("resources/list", params)
        if (response.error != null) {
            throw IllegalStateException("Failed to list resources: ${response.error.message}")
        }
        return response.result?.let {
            codec.decodeFromJsonElement(ListResourcesResult.serializer(), it)
        } ?: ListResourcesResult(emptyList())
    }

    /**
     * Reads a specific resource URI from the MCP server.
     */
    suspend fun readResource(uri: String): ReadResourceResult {
        val params = buildJsonObject { put("uri", uri) }
        val response = sendRequest("resources/read", params)
        if (response.error != null) {
            throw IllegalStateException("Failed to read resource: ${response.error.message}")
        }
        return response.result?.let {
            codec.decodeFromJsonElement(ReadResourceResult.serializer(), it)
        } ?: ReadResourceResult(emptyList())
    }

    /**
     * Lists available prompt templates on the MCP server.
     */
    suspend fun listPrompts(cursor: String? = null): ListPromptsResult {
        val params = cursor?.let { buildJsonObject { put("cursor", it) } }
        val response = sendRequest("prompts/list", params)
        if (response.error != null) {
            throw IllegalStateException("Failed to list prompts: ${response.error.message}")
        }
        return response.result?.let {
            codec.decodeFromJsonElement(ListPromptsResult.serializer(), it)
        } ?: ListPromptsResult(emptyList())
    }

    /**
     * Retrieves a specific prompt template with populated arguments.
     */
    suspend fun getPrompt(name: String, arguments: Map<String, String>? = null): GetPromptResult {
        val params = buildJsonObject {
            put("name", name)
            if (arguments != null) {
                put("arguments", buildJsonObject {
                    arguments.forEach { (k, v) -> put(k, v) }
                })
            }
        }
        val response = sendRequest("prompts/get", params)
        if (response.error != null) {
            throw IllegalStateException("Failed to get prompt: ${response.error.message}")
        }
        return response.result?.let {
            codec.decodeFromJsonElement(GetPromptResult.serializer(), it)
        } ?: GetPromptResult(null, emptyList())
    }

    suspend fun notify(method: String, params: JsonElement? = null) {
        val notification = JsonRpcNotification(
            method = method,
            params = params
        )
        transport.sendMessage(JsonRpcMessage.Notification(notification)).collect {}
    }

    suspend fun ping(): Boolean {
        return try {
            val res = sendRequest("ping", timeoutMillis = 5_000L)
            res.error == null
        } catch (_: Exception) {
            false
        }
    }
}
