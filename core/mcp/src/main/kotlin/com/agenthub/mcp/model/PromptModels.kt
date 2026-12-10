package com.agenthub.mcp.model

import kotlinx.serialization.Serializable

@Serializable
data class PromptArgument(
    val name: String,
    val description: String? = null,
    val required: Boolean? = null
)

@Serializable
data class McpPrompt(
    val name: String,
    val description: String? = null,
    val arguments: List<PromptArgument>? = null
)

@Serializable
data class ListPromptsResult(
    val prompts: List<McpPrompt>,
    val nextCursor: String? = null
)

@Serializable
data class PromptMessage(
    val role: String,
    val content: ToolContent
)

@Serializable
data class GetPromptResult(
    val description: String? = null,
    val messages: List<PromptMessage>
)
