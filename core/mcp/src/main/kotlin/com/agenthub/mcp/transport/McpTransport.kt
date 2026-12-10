package com.agenthub.mcp.transport

import com.agenthub.mcp.protocol.jsonrpc.JsonRpcRequest
import kotlinx.coroutines.flow.Flow

interface McpTransport {
    suspend fun sendRequest(request: JsonRpcRequest): Flow<TransportEvent>
    fun close()
}
