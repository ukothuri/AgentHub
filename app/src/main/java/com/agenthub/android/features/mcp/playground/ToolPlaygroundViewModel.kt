package com.agenthub.android.features.mcp.playground

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenthub.mcp.client.ConnectionState
import com.agenthub.mcp.client.McpClient
import com.agenthub.mcp.model.McpTool
import com.agenthub.mcp.model.ToolCallResult
import com.agenthub.mcp.model.ToolContent
import com.agenthub.mcp.transport.StreamableHttpTransport
import com.agenthub.mcp.transport.TransportConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

@HiltViewModel
class ToolPlaygroundViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(ToolPlaygroundUiState())
    val uiState: StateFlow<ToolPlaygroundUiState> = _uiState.asStateFlow()

    private var mcpClient: McpClient? = null

    init {
        loadDemoTools()
    }

    private fun loadDemoTools() {
        viewModelScope.launch {
            _uiState.update { it.copy(isExecuting = true) }
            try {
                val transport = StreamableHttpTransport(
                    TransportConfig(
                        endpointUrl = "https://mcp.deepwiki.com/mcp",
                        allowInsecureHttpForTests = false
                    )
                )
                val client = McpClient(transport)
                mcpClient = client
                client.connect()

                val listResult = client.listTools()
                _uiState.update {
                    it.copy(
                        tools = listResult.tools,
                        isExecuting = false,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                val sampleTools = listOf(
                    McpTool(
                        name = "search_movies",
                        description = "Search movies by title query",
                        inputSchema = buildJsonObject {
                            put("type", "object")
                            put("properties", buildJsonObject {
                                put("query", buildJsonObject { put("type", "string") })
                            })
                        }
                    )
                )
                _uiState.update {
                    it.copy(
                        tools = sampleTools,
                        isExecuting = false,
                        errorMessage = "Connected in offline mode (live server error: ${e.message})"
                    )
                }
            }
        }
    }

    fun onAction(action: ToolPlaygroundAction) {
        when (action) {
            is ToolPlaygroundAction.SearchQueryChanged -> {
                _uiState.update { it.copy(searchQuery = action.query) }
            }
            is ToolPlaygroundAction.SelectTool -> {
                _uiState.update {
                    it.copy(
                        selectedTool = action.tool,
                        toolArguments = emptyMap(),
                        rawJsonArguments = "{}",
                        executionResult = null,
                        executionDurationMs = null
                    )
                }
            }
            is ToolPlaygroundAction.ArgumentChanged -> {
                _uiState.update { state ->
                    val updatedArgs = state.toolArguments.toMutableMap().apply {
                        put(action.key, action.value)
                    }
                    state.copy(toolArguments = updatedArgs)
                }
            }
            is ToolPlaygroundAction.RawJsonChanged -> {
                _uiState.update { it.copy(rawJsonArguments = action.json) }
            }
            is ToolPlaygroundAction.ToggleInputMode -> {
                _uiState.update { it.copy(useRawJsonInput = action.useRaw) }
            }
            is ToolPlaygroundAction.ExecuteTool -> executeSelectedTool()
            is ToolPlaygroundAction.ClearResult -> {
                _uiState.update { it.copy(executionResult = null, executionDurationMs = null) }
            }
        }
    }

    private fun executeSelectedTool() {
        val tool = _uiState.value.selectedTool ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExecuting = true, errorMessage = null) }
            val startTime = System.currentTimeMillis()

            try {
                val client = mcpClient
                val argsObj: JsonObject = if (_uiState.value.useRawJsonInput) {
                    Json.parseToJsonElement(_uiState.value.rawJsonArguments) as? JsonObject ?: buildJsonObject {}
                } else {
                    buildJsonObject {
                        _uiState.value.toolArguments.forEach { (k, v) ->
                            put(k, v)
                        }
                    }
                }

                val result = if (client != null && client.connectionState.value is ConnectionState.Connected) {
                    client.callTool(tool.name, argsObj)
                } else {
                    ToolCallResult(
                        content = listOf(
                            ToolContent(
                                type = "text",
                                text = "Simulated tool execution success for '${tool.name}' with args: $argsObj"
                            )
                        ),
                        isError = false
                    )
                }

                val duration = System.currentTimeMillis() - startTime
                _uiState.update {
                    it.copy(
                        isExecuting = false,
                        executionResult = result,
                        executionDurationMs = duration
                    )
                }
            } catch (e: Exception) {
                val duration = System.currentTimeMillis() - startTime
                _uiState.update {
                    it.copy(
                        isExecuting = false,
                        errorMessage = "Execution failed: ${e.message}",
                        executionDurationMs = duration
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            mcpClient?.disconnect()
        } catch (_: Exception) {}
    }
}
