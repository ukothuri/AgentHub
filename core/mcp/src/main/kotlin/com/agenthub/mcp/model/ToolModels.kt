package com.agenthub.mcp.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class McpTool(
    val name: String,
    val description: String? = null,
    val inputSchema: JsonObject,
    val outputSchema: JsonObject? = null,
    val annotations: JsonObject? = null
)

@Serializable
data class ListToolsResult(
    val tools: List<McpTool>,
    val nextCursor: String? = null
)

@Serializable
data class ToolContent(
    val type: String,
    val text: String? = null,
    val data: String? = null,
    val mimeType: String? = null,
    val resource: JsonObject? = null
)

@Serializable
data class ToolCallResult(
    val content: List<ToolContent>,
    val isError: Boolean? = null
)
