package com.agenthub.android.features.mcp.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenthub.mcp.model.McpServerConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class McpServersViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(McpServersUiState())
    val uiState: StateFlow<McpServersUiState> = _uiState.asStateFlow()

    init {
        loadInitialServers()
    }

    fun onAction(action: McpServersAction) {
        when (action) {
            is McpServersAction.AddServer -> addServer(action.name, action.endpointUrl)
            is McpServersAction.ToggleServer -> toggleServer(action.serverId)
            is McpServersAction.DeleteServer -> deleteServer(action.serverId)
            is McpServersAction.RefreshServers -> loadInitialServers()
        }
    }

    private fun loadInitialServers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            // Placeholder initial server
            val defaultServers = listOf(
                McpServerConfig(
                    id = "1",
                    name = "Localhost Filesystem MCP",
                    endpointUrl = "http://localhost:3000/mcp",
                    isEnabled = true
                )
            )
            _uiState.update { it.copy(servers = defaultServers, isLoading = false) }
        }
    }

    private fun addServer(name: String, endpointUrl: String) {
        if (name.isBlank() || endpointUrl.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Name and endpoint URL cannot be blank") }
            return
        }
        viewModelScope.launch {
            val newServer = McpServerConfig(
                id = System.currentTimeMillis().toString(),
                name = name,
                endpointUrl = endpointUrl,
                isEnabled = true
            )
            _uiState.update { state ->
                state.copy(
                    servers = state.servers + newServer,
                    errorMessage = null
                )
            }
        }
    }

    private fun toggleServer(serverId: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    servers = state.servers.map { server ->
                        if (server.id == serverId) {
                            server.copy(isEnabled = !server.isEnabled)
                        } else {
                            server
                        }
                    }
                )
            }
        }
    }

    private fun deleteServer(serverId: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    servers = state.servers.filterNot { it.id == serverId }
                )
            }
        }
    }
}
