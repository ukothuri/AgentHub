package com.agenthub.android.features.mcp.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenthub.mcp.client.ConnectionState
import com.agenthub.mcp.client.McpClient
import com.agenthub.mcp.model.McpServerConfig
import com.agenthub.mcp.transport.StreamableHttpTransport
import com.agenthub.mcp.transport.TransportConfig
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

    private val activeClients = mutableMapOf<String, McpClient>()

    init {
        loadInitialServers()
    }

    fun onAction(action: McpServersAction) {
        when (action) {
            is McpServersAction.AddServer -> addServer(action.name, action.endpointUrl)
            is McpServersAction.ToggleServer -> toggleServer(action.serverId)
            is McpServersAction.DeleteServer -> deleteServer(action.serverId)
            is McpServersAction.ConnectServer -> connectServer(action.serverId)
            is McpServersAction.DisconnectServer -> disconnectServer(action.serverId)
            is McpServersAction.AddPresetServer -> addServer(action.presetName, action.presetUrl)
            is McpServersAction.RefreshServers -> loadInitialServers()
        }
    }

    private fun loadInitialServers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val defaultServers = listOf(
                McpServerConfig(
                    id = "preset-1",
                    name = "DeepWiki Public MCP",
                    endpointUrl = "https://mcp.deepwiki.com/mcp",
                    isEnabled = true
                ),
                McpServerConfig(
                    id = "preset-2",
                    name = "Context7 Public MCP",
                    endpointUrl = "https://mcp.context7.com/mcp",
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
            disconnectServer(serverId)
            _uiState.update { state ->
                state.copy(
                    servers = state.servers.filterNot { it.id == serverId }
                )
            }
        }
    }

    private fun connectServer(serverId: String) {
        val server = _uiState.value.servers.find { it.id == serverId } ?: return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    connectionStatusMap = state.connectionStatusMap + (serverId to "Connecting...")
                )
            }

            try {
                val transport = StreamableHttpTransport(
                    TransportConfig(
                        endpointUrl = server.endpointUrl,
                        allowInsecureHttpForTests = server.endpointUrl.startsWith("http://")
                    )
                )
                val client = McpClient(transport)
                activeClients[serverId] = client

                client.connect()
                val state = client.connectionState.value
                val statusText = if (state is ConnectionState.Connected) {
                    "Connected (${state.negotiatedVersion})"
                } else {
                    "Connected"
                }

                _uiState.update { s ->
                    s.copy(
                        connectionStatusMap = s.connectionStatusMap + (serverId to statusText),
                        selectedServerId = serverId
                    )
                }
            } catch (e: Exception) {
                _uiState.update { s ->
                    s.copy(
                        connectionStatusMap = s.connectionStatusMap + (serverId to "Failed: ${e.message}"),
                        errorMessage = e.message
                    )
                }
            }
        }
    }

    private fun disconnectServer(serverId: String) {
        viewModelScope.launch {
            activeClients.remove(serverId)?.disconnect()
            _uiState.update { state ->
                state.copy(
                    connectionStatusMap = state.connectionStatusMap + (serverId to "Disconnected")
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeClients.values.forEach { it.disconnect() }
        activeClients.clear()
    }
}
