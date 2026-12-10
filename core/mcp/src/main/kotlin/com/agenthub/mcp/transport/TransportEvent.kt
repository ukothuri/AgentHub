package com.agenthub.mcp.transport

import com.agenthub.mcp.protocol.jsonrpc.JsonRpcMessage

sealed interface TransportEvent {
    data class HttpResponse(
        val statusCode: Int,
        val headers: Map<String, String>,
        val contentType: String?
    ) : TransportEvent

    data class Message(
        val jsonRpcMessage: JsonRpcMessage,
        val rawJson: String
    ) : TransportEvent

    object Completed : TransportEvent
}
