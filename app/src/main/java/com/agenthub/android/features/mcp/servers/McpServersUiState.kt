package com.agenthub.android.features.mcp.servers

import com.agenthub.mcp.model.McpServerConfig

data class McpServersUiState(
    val servers: List<McpServerConfig> = emptyList(),
    val selectedServerId: String? = null,
    val connectionStatusMap: Map<String, String> = emptyMap(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface McpServersAction {
    data class AddServer(val name: String, val endpointUrl: String) : McpServersAction
    data class ToggleServer(val serverId: String) : McpServersAction
    data class DeleteServer(val serverId: String) : McpServersAction
    data class ConnectServer(val serverId: String) : McpServersAction
    data class DisconnectServer(val serverId: String) : McpServersAction
    data class AddPresetServer(val presetName: String, val presetUrl: String) : McpServersAction
    object RefreshServers : McpServersAction
}
