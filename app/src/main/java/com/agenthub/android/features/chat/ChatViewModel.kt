package com.agenthub.android.features.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenthub.mcp.agent.AgentEvent
import com.agenthub.mcp.agent.AgentHarness
import com.agenthub.mcp.client.McpClient
import com.agenthub.mcp.llm.DemoLlmProvider
import com.agenthub.mcp.transport.StreamableHttpTransport
import com.agenthub.mcp.transport.TransportConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val mcpClient: McpClient
    private val llmProvider = DemoLlmProvider()
    private val harness: AgentHarness

    init {
        val transport = StreamableHttpTransport(
            TransportConfig(
                endpointUrl = "https://mcp.deepwiki.com/mcp",
                allowInsecureHttpForTests = false
            )
        )
        mcpClient = McpClient(transport)
        harness = AgentHarness(mcpClient, llmProvider)
    }

    fun onAction(action: ChatAction) {
        when (action) {
            is ChatAction.InputTextChanged -> {
                _uiState.update { it.copy(inputText = action.text) }
            }
            is ChatAction.SendMessage -> sendMessage()
            is ChatAction.ClearChat -> {
                _uiState.update { ChatUiState() }
            }
        }
    }

    private fun sendMessage() {
        val query = _uiState.value.inputText.trim()
        if (query.isBlank() || _uiState.value.isGenerating) return

        val userMessage = UiChatMessage(
            id = UUID.randomUUID().toString(),
            role = "user",
            content = query
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userMessage,
                inputText = "",
                isGenerating = true,
                currentStatus = "Initializing agent...",
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                // Ensure client is connected
                if (mcpClient.connectionState.value !is com.agenthub.mcp.client.ConnectionState.Connected) {
                    try {
                        mcpClient.connect()
                    } catch (_: Exception) {}
                }

                harness.executeObjective(query).collect { event ->
                    when (event) {
                        is AgentEvent.StatusUpdate -> {
                            _uiState.update { it.copy(currentStatus = event.statusText) }
                        }
                        is AgentEvent.ToolExecution -> {
                            val toolMsg = UiChatMessage(
                                id = UUID.randomUUID().toString(),
                                role = "assistant",
                                content = "Executed tool [${event.toolName}] with args: ${event.arguments}\nResult: ${event.result}",
                                toolSummary = event.toolName
                            )
                            _uiState.update { it.copy(messages = it.messages + toolMsg, currentStatus = "Processing tool output...") }
                        }
                        is AgentEvent.FinalAnswer -> {
                            val assistantMsg = UiChatMessage(
                                id = UUID.randomUUID().toString(),
                                role = "assistant",
                                content = event.answer
                            )
                            _uiState.update {
                                it.copy(
                                    messages = it.messages + assistantMsg,
                                    isGenerating = false,
                                    currentStatus = null,
                                    totalInputTokens = it.totalInputTokens + event.inputTokens,
                                    totalOutputTokens = it.totalOutputTokens + event.outputTokens
                                )
                            }
                        }
                        is AgentEvent.Error -> {
                            _uiState.update {
                                it.copy(
                                    isGenerating = false,
                                    currentStatus = null,
                                    errorMessage = event.errorMessage
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        currentStatus = null,
                        errorMessage = "Chat error: ${e.message}"
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            mcpClient.disconnect()
        } catch (_: Exception) {}
    }
}
