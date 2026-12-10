package com.agenthub.mcp.transport

import com.agenthub.mcp.protocol.jsonrpc.JsonRpcMessage
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcRequest
import kotlinx.coroutines.flow.Flow

interface McpTransport {
    suspend fun sendRequest(request: JsonRpcRequest): Flow<TransportEvent> = sendMessage(JsonRpcMessage.Request(request))
    suspend fun sendMessage(message: JsonRpcMessage): Flow<TransportEvent>
    fun close()
}
