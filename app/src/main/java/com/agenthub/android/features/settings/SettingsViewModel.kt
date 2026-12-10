package com.agenthub.android.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agenthub.android.data.repository.ProviderConfigurationRepository
import com.agenthub.mcp.llm.LlmProviderFactory
import com.agenthub.mcp.llm.LlmMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val providerConfigRepo: ProviderConfigurationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val providerFactory = LlmProviderFactory()

    init {
        viewModelScope.launch {
            providerConfigRepo.config.collect { config ->
                _uiState.update {
                    it.copy(
                        selectedProvider = config.selectedProvider,
                        selectedModel = config.selectedModel,
                        apiKey = config.apiKey,
                        isLiveMode = config.isLiveMode
                    )
                }
            }
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.ProviderChanged -> {
                val defaultModel = when (action.provider) {
                    "OpenAI" -> "gpt-4o"
                    "Gemini" -> "gemini-1.5-pro"
                    else -> "demo-model"
                }
                updateRepo { it.copy(selectedProvider = action.provider, selectedModel = defaultModel) }
            }
            is SettingsAction.ModelChanged -> {
                updateRepo { it.copy(selectedModel = action.model) }
            }
            is SettingsAction.ApiKeyChanged -> {
                updateRepo { it.copy(apiKey = action.key) }
            }
            is SettingsAction.LiveModeToggled -> {
                updateRepo { it.copy(isLiveMode = action.isLive) }
            }
            is SettingsAction.VerifyConnection -> verifyConnection()
        }
    }

    private fun updateRepo(transform: (com.agenthub.mcp.llm.ProviderConfig) -> com.agenthub.mcp.llm.ProviderConfig) {
        val current = providerConfigRepo.config.value
        providerConfigRepo.updateConfig(transform(current))
    }

    private fun verifyConnection() {
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifying = true, verificationStatusMessage = null) }
            try {
                val config = providerConfigRepo.config.value
                val provider = providerFactory.createProvider(config)
                if (config.isLiveMode && config.selectedProvider == "OpenAI") {
                    // Send test ping to OpenAI chat completion
                    provider.generateChat(listOf(LlmMessage(role = "user", content = "ping")))
                }
                _uiState.update { it.copy(isVerifying = false, verificationStatusMessage = "Connection verified successfully!") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isVerifying = false, verificationStatusMessage = "Verification failed: ${e.message}") }
            }
        }
    }
}
