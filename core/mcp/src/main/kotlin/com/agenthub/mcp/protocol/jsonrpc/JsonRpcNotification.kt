package com.agenthub.mcp.protocol.jsonrpc

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class JsonRpcNotification(
    val jsonrpc: String = "2.0",
    val method: String,
    val params: JsonElement? = null
) {
    init {
        require(jsonrpc == "2.0") { "jsonrpc must be '2.0'" }
        require(method.isNotBlank()) { "method cannot be blank" }
    }
}
