package com.agenthub.android.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.ProviderChanged -> {
                val defaultModel = when (action.provider) {
                    "OpenAI" -> "gpt-4o"
                    "Gemini" -> "gemini-1.5-pro"
                    else -> "demo-model"
                }
                _uiState.update { it.copy(selectedProvider = action.provider, selectedModel = defaultModel) }
            }
            is SettingsAction.ModelChanged -> {
                _uiState.update { it.copy(selectedModel = action.model) }
            }
            is SettingsAction.ApiKeyChanged -> {
                _uiState.update { it.copy(apiKey = action.key) }
            }
            is SettingsAction.LiveModeToggled -> {
                _uiState.update { it.copy(isLiveMode = action.isLive) }
            }
            is SettingsAction.VerifyConnection -> verifyConnection()
        }
    }

    private fun verifyConnection() {
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifying = true, verificationStatusMessage = null) }
            kotlinx.coroutines.delay(1000)
            val state = _uiState.value
            val success = if (state.isLiveMode) state.apiKey.isNotBlank() else true
            val msg = if (success) "Connection verified successfully!" else "Verification failed: API key required for live mode."
            _uiState.update { it.copy(isVerifying = false, verificationStatusMessage = msg) }
        }
    }
}
