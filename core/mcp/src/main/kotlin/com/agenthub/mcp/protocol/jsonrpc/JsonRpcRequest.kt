package com.agenthub.mcp.protocol.jsonrpc

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class JsonRpcRequest(
    val jsonrpc: String = "2.0",
    val method: String,
    val params: JsonElement? = null,
    val id: JsonRpcId
) {
    init {
        require(jsonrpc == "2.0") { "jsonrpc must be '2.0'" }
        require(method.isNotBlank()) { "method cannot be blank" }
        require(id !is JsonRpcId.NullId) { "JSON-RPC Request ID cannot be null" }
    }
}
