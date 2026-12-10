package com.agenthub.mcp.llm

import com.agenthub.mcp.model.McpTool

interface LlmProvider {
    suspend fun generateChat(
        messages: List<LlmMessage>,
        tools: List<McpTool>? = null
    ): LlmResponse
}
