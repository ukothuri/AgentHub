package com.agenthub.mcp.llm

import com.agenthub.mcp.model.McpTool
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class DemoLlmProvider : LlmProvider {
    var shouldCallToolFirst: Boolean = true
    var customResponseText: String = "Here are the results found for your entertainment request."

    override suspend fun generateChat(
        messages: List<LlmMessage>,
        tools: List<McpTool>?
    ): LlmResponse {
        val lastUserMessage = messages.lastOrNull { it.role == "user" }?.content ?: ""

        if (shouldCallToolFirst && !messages.any { it.role == "tool" } && !tools.isNullOrEmpty()) {
            val targetTool = tools.firstOrNull { it.name.contains("search") || it.name.contains("movie") } ?: tools.first()
            return LlmResponse(
                message = LlmMessage(
                    role = "assistant",
                    content = "Let me search for that information using ${targetTool.name}.",
                    toolCalls = listOf(
                        ToolCall(
                            id = "call-1",
                            name = targetTool.name,
                            arguments = buildJsonObject {
                                put("query", lastUserMessage)
                            }
                        )
                    )
                ),
                finishReason = "tool_calls",
                inputTokens = 120,
                outputTokens = 45
            )
        }

        return LlmResponse(
            message = LlmMessage(
                role = "assistant",
                content = customResponseText
            ),
            finishReason = "stop",
            inputTokens = 200,
            outputTokens = 80
        )
    }
}
