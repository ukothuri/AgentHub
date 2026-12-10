package com.agenthub.mcp.llm

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class ToolCall(
    val id: String,
    val name: String,
    val arguments: JsonObject
)

@Serializable
data class LlmMessage(
    val role: String, // "system", "user", "assistant", "tool"
    val content: String? = null,
    val toolCalls: List<ToolCall>? = null,
    val toolCallId: String? = null
)

@Serializable
data class LlmResponse(
    val message: LlmMessage,
    val finishReason: String, // "stop", "tool_calls", "length"
    val inputTokens: Int = 0,
    val outputTokens: Int = 0
)
