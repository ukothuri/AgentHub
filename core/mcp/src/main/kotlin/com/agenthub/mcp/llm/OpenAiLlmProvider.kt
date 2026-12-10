package com.agenthub.mcp.llm

import com.agenthub.mcp.model.McpTool
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class OpenAiLlmProvider(
    private val apiKey: String,
    private val model: String = "gpt-4o",
    private val client: OkHttpClient = OkHttpClient()
) : LlmProvider {

    override suspend fun generateChat(
        messages: List<LlmMessage>,
        tools: List<McpTool>?
    ): LlmResponse {
        val jsonBody = buildJsonObject {
            put("model", model)
            put("messages", buildJsonArray {
                messages.forEach { msg ->
                    add(buildJsonObject {
                        put("role", msg.role)
                        if (msg.content != null) put("content", msg.content)
                        if (msg.toolCallId != null) put("tool_call_id", msg.toolCallId)
                    })
                }
            })
            if (!tools.isNullOrEmpty()) {
                put("tools", buildJsonArray {
                    tools.forEach { tool ->
                        add(buildJsonObject {
                            put("type", "function")
                            put("function", buildJsonObject {
                                put("name", tool.name)
                                put("description", tool.description ?: "")
                                put("parameters", tool.inputSchema)
                            })
                        })
                    }
                })
            }
        }

        val request = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        if (!response.isSuccessful) {
            val errBody = response.body?.string() ?: "Unknown error"
            throw IllegalStateException("OpenAI API error (${response.code}): $errBody")
        }

        val respString = response.body?.string() ?: throw IllegalStateException("Empty response body")
        val jsonResp = Json.parseToJsonElement(respString).jsonObject
        val choice = jsonResp["choices"]?.jsonArray?.firstOrNull()?.jsonObject
        val messageObj = choice?.get("message")?.jsonObject

        val content = messageObj?.get("content")?.jsonPrimitive?.contentOrNull
        val finishReason = choice?.get("finish_reason")?.jsonPrimitive?.contentOrNull ?: "stop"

        val toolCallsList = mutableListOf<ToolCall>()
        messageObj?.get("tool_calls")?.jsonArray?.forEach { tc ->
            val tcObj = tc.jsonObject
            val id = tcObj["id"]?.jsonPrimitive?.content ?: "call-1"
            val fnObj = tcObj["function"]?.jsonObject
            val name = fnObj?.get("name")?.jsonPrimitive?.content ?: ""
            val argsStr = fnObj?.get("arguments")?.jsonPrimitive?.content ?: "{}"
            val argsObj = try { Json.parseToJsonElement(argsStr) as? JsonObject ?: buildJsonObject {} } catch (_: Exception) { buildJsonObject {} }
            toolCallsList.add(ToolCall(id, name, argsObj))
        }

        val usage = jsonResp["usage"]?.jsonObject
        val promptTokens = usage?.get("prompt_tokens")?.jsonPrimitive?.intOrNull ?: 0
        val completionTokens = usage?.get("completion_tokens")?.jsonPrimitive?.intOrNull ?: 0

        return LlmResponse(
            message = LlmMessage(
                role = "assistant",
                content = content,
                toolCalls = if (toolCallsList.isNotEmpty()) toolCallsList else null
            ),
            finishReason = finishReason,
            inputTokens = promptTokens,
            outputTokens = completionTokens
        )
    }
}
