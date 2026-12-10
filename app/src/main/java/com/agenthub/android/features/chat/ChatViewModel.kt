package com.agenthub.android.features.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenthub.android.data.repository.ProviderConfigurationRepository
import com.agenthub.mcp.agent.AgentEvent
import com.agenthub.mcp.agent.AgentHarness
import com.agenthub.mcp.llm.LlmProviderFactory
import com.agenthub.mcp.registry.McpConnectionRegistry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val connectionRegistry: McpConnectionRegistry,
    private val providerConfigRepo: ProviderConfigurationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val providerFactory = LlmProviderFactory()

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
                currentStatus = "Initializing agent with configured LLM provider...",
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val activeSessions = connectionRegistry.activeSessions.value
                val primaryClient = activeSessions.values.firstOrNull()?.client
                if (primaryClient == null) {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            currentStatus = null,
                            errorMessage = "No active MCP server connection found. Please connect to a server in the Servers tab."
                        )
                    }
                    return@launch
                }

                val config = providerConfigRepo.config.value
                val llmProvider = providerFactory.createProvider(config)
                val harness = AgentHarness(primaryClient, llmProvider)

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
                                val modeText = if (config.isLiveMode) " [Live: ${config.selectedProvider}]" else " [Demo Mode]"
                                it.copy(
                                    messages = it.messages + assistantMsg.copy(content = assistantMsg.content + modeText),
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
}
