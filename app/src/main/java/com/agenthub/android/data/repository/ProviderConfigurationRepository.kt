package com.agenthub.android.data.repository

import com.agenthub.mcp.llm.ProviderConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProviderConfigurationRepository @Inject constructor() {
    private val _config = MutableStateFlow(ProviderConfig())
    val config: StateFlow<ProviderConfig> = _config.asStateFlow()

    fun updateConfig(newConfig: ProviderConfig) {
        _config.update { newConfig }
    }
}
