package com.agenthub.android.features.settings

data class SettingsUiState(
    val selectedProvider: String = "Demo",
    val selectedModel: String = "demo-model",
    val apiKey: String = "",
    val isLiveMode: Boolean = false,
    val isVerifying: Boolean = false,
    val verificationStatusMessage: String? = null
)

sealed interface SettingsAction {
    data class ProviderChanged(val provider: String) : SettingsAction
    data class ModelChanged(val model: String) : SettingsAction
    data class ApiKeyChanged(val key: String) : SettingsAction
    data class LiveModeToggled(val isLive: Boolean) : SettingsAction
    object VerifyConnection : SettingsAction
}
