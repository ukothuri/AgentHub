package com.agenthub.mcp.agent

import com.agenthub.mcp.client.McpClient
import com.agenthub.mcp.llm.LlmMessage
import com.agenthub.mcp.llm.LlmProvider
import com.agenthub.mcp.security.SecurityPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

sealed interface AgentEvent {
    data class StatusUpdate(val statusText: String) : AgentEvent
    data class ToolExecution(val toolName: String, val arguments: String, val result: String) : AgentEvent
    data class FinalAnswer(val answer: String, val inputTokens: Int, val outputTokens: Int) : AgentEvent
    data class Error(val errorMessage: String) : AgentEvent
}

class AgentHarness(
    private val mcpClient: McpClient,
    private val llmProvider: LlmProvider,
    private val securityPolicy: SecurityPolicy = SecurityPolicy.DEFAULT,
    private val maxIterations: Int = 5
) {

    fun executeObjective(objective: String): Flow<AgentEvent> = flow {
        emit(AgentEvent.StatusUpdate("Discovering available tools..."))

        val toolsResult = try {
            mcpClient.listTools()
        } catch (e: Exception) {
            emit(AgentEvent.Error("Failed to discover tools: ${e.message}"))
            return@flow
        }

        // Filter tools according to security policy
        val allowedTools = toolsResult.tools.filter { securityPolicy.isToolAllowed(it.name) }
        emit(AgentEvent.StatusUpdate("Discovered ${allowedTools.size} permitted tools. Starting agent loop..."))

        val messages = mutableListOf(
            LlmMessage(role = "system", content = "You are an AI assistant powered by Model Context Protocol (MCP). Use available tools when necessary to answer user requests."),
            LlmMessage(role = "user", content = objective)
        )

        var totalInputTokens = 0
        var totalOutputTokens = 0
        var iteration = 0

        while (iteration < maxIterations) {
            iteration++
            emit(AgentEvent.StatusUpdate("Consulting LLM (Iteration $iteration)..."))

            val llmResponse = try {
                llmProvider.generateChat(messages, allowedTools)
            } catch (e: Exception) {
                emit(AgentEvent.Error("LLM generation failed: ${e.message}"))
                return@flow
            }

            totalInputTokens += llmResponse.inputTokens
            totalOutputTokens += llmResponse.outputTokens

            messages.add(llmResponse.message)

            if (llmResponse.finishReason == "tool_calls" && !llmResponse.message.toolCalls.isNullOrEmpty()) {
                val toolCalls = llmResponse.message.toolCalls!!
                for (call in toolCalls) {
                    if (!securityPolicy.isToolAllowed(call.name)) {
                        emit(AgentEvent.Error("Security Policy blocked execution of unauthorized tool: '${call.name}'"))
                        return@flow
                    }

                    emit(AgentEvent.StatusUpdate("Executing tool '${call.name}'..."))
                    val sanitizedArgs = securityPolicy.sanitizeToolArguments(call.arguments)

                    val toolResult = try {
                        mcpClient.callTool(call.name, sanitizedArgs)
                    } catch (e: Exception) {
                        com.agenthub.mcp.model.ToolCallResult(
                            content = listOf(com.agenthub.mcp.model.ToolContent(type = "text", text = "Error: ${e.message}")),
                            isError = true
                        )
                    }

                    val rawResultText = toolResult.content.joinToString("\n") { it.text ?: it.data ?: "" }
                    val sanitizedResultText = securityPolicy.sanitizeToolOutput(rawResultText)

                    emit(AgentEvent.ToolExecution(call.name, sanitizedArgs.toString(), sanitizedResultText))

                    messages.add(
                        LlmMessage(
                            role = "tool",
                            content = sanitizedResultText,
                            toolCallId = call.id
                        )
                    )
                }
            } else {
                val finalAnswer = llmResponse.message.content ?: "No response generated."
                emit(AgentEvent.FinalAnswer(finalAnswer, totalInputTokens, totalOutputTokens))
                return@flow
            }
        }

        emit(AgentEvent.Error("Agent reached maximum iterations ($maxIterations) without concluding."))
    }
}
