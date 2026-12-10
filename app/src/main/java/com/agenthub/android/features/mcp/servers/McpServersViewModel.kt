package com.agenthub.android.features.mcp.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenthub.mcp.client.ConnectionState
import com.agenthub.mcp.registry.McpConnectionRegistry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class McpServersViewModel @Inject constructor(
    private val connectionRegistry: McpConnectionRegistry
) : ViewModel() {

    private val _uiState = MutableStateFlow(McpServersUiState())
    val uiState: StateFlow<McpServersUiState> = _uiState.asStateFlow()

    init {
        observeRegistry()
    }

    private fun observeRegistry() {
        viewModelScope.launch {
            connectionRegistry.servers.collect { servers ->
                _uiState.update { it.copy(servers = servers) }
            }
        }
        viewModelScope.launch {
            connectionRegistry.connectionStates.collect { states ->
                val statusMap = states.mapValues { (_, state) ->
                    when (state) {
                        is ConnectionState.Connected -> "Connected (${state.negotiatedVersion})"
                        is ConnectionState.Connecting -> "Connecting..."
                        is ConnectionState.Initializing -> "Initializing..."
                        is ConnectionState.Failed -> "Failed: ${state.error.message}"
                        else -> "Disconnected"
                    }
                }
                _uiState.update { it.copy(connectionStatusMap = statusMap) }
            }
        }
    }

    fun onAction(action: McpServersAction) {
        when (action) {
            is McpServersAction.AddServer -> addServer(action.name, action.endpointUrl)
            is McpServersAction.ToggleServer -> {}
            is McpServersAction.DeleteServer -> deleteServer(action.serverId)
            is McpServersAction.ConnectServer -> connectServer(action.serverId)
            is McpServersAction.DisconnectServer -> disconnectServer(action.serverId)
            is McpServersAction.AddPresetServer -> addServer(action.presetName, action.presetUrl)
            is McpServersAction.RefreshServers -> {}
        }
    }

    private fun addServer(name: String, endpointUrl: String) {
        if (name.isBlank() || endpointUrl.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Name and endpoint URL cannot be blank") }
            return
        }
        viewModelScope.launch {
            connectionRegistry.addServer(name, endpointUrl)
            _uiState.update { it.copy(errorMessage = null) }
        }
    }

    private fun deleteServer(serverId: String) {
        viewModelScope.launch {
            connectionRegistry.removeServer(serverId)
        }
    }

    private fun connectServer(serverId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            val result = connectionRegistry.connectServer(serverId)
            if (result.isFailure) {
                _uiState.update { it.copy(errorMessage = result.exceptionOrNull()?.message) }
            } else {
                _uiState.update { it.copy(selectedServerId = serverId) }
            }
        }
    }

    private fun disconnectServer(serverId: String) {
        viewModelScope.launch {
            connectionRegistry.disconnectServer(serverId)
        }
    }
}
