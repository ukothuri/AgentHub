package com.agenthub.android.features.mcp.playground

import com.agenthub.mcp.model.McpTool
import com.agenthub.mcp.model.ToolCallResult

data class ToolPlaygroundUiState(
    val tools: List<McpTool> = emptyList(),
    val searchQuery: String = "",
    val selectedTool: McpTool? = null,
    val toolArguments: Map<String, String> = emptyMap(),
    val rawJsonArguments: String = "{}",
    val useRawJsonInput: Boolean = false,
    val isExecuting: Boolean = false,
    val executionResult: ToolCallResult? = null,
    val executionDurationMs: Long? = null,
    val errorMessage: String? = null
)

sealed interface ToolPlaygroundAction {
    data class SearchQueryChanged(val query: String) : ToolPlaygroundAction
    data class SelectTool(val tool: McpTool) : ToolPlaygroundAction
    data class ArgumentChanged(val key: String, val value: String) : ToolPlaygroundAction
    data class RawJsonChanged(val json: String) : ToolPlaygroundAction
    data class ToggleInputMode(val useRaw: Boolean) : ToolPlaygroundAction
    object ExecuteTool : ToolPlaygroundAction
    object ClearResult : ToolPlaygroundAction
}
