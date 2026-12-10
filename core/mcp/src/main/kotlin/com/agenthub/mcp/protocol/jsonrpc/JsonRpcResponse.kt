package com.agenthub.mcp.protocol.jsonrpc

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class JsonRpcResponse(
    val jsonrpc: String = "2.0",
    val result: JsonElement? = null,
    val error: JsonRpcError? = null,
    val id: JsonRpcId? = null
) {
    init {
        require(jsonrpc == "2.0") { "jsonrpc must be '2.0'" }
        require((result != null) xor (error != null)) { "Response must contain either result or error, but not both or neither." }
    }

    val resolvedId: JsonRpcId
        get() = id ?: JsonRpcId.NullId
}
