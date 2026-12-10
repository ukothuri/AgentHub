/**
 * Copyright 2025 AgentHub. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.agenthub.android.data.repository

import com.agenthub.mcp.llm.ProviderConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Application-scoped repository managing persistent storage and state observation
 * for LLM [ProviderConfig] settings.
 */
@Singleton
class ProviderConfigurationRepository @Inject constructor() {
    private val _config = MutableStateFlow(ProviderConfig())
    val config: StateFlow<ProviderConfig> = _config.asStateFlow()

    /**
     * Updates and emits the new LLM provider configuration.
     *
     * @param newConfig The updated [ProviderConfig] instance.
     */
    fun updateConfig(newConfig: ProviderConfig) {
        _config.update { newConfig }
    }
}
