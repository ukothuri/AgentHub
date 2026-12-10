/**
 * Copyright 2025 AgentHub. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.agenthub.mcp.llm

import kotlinx.serialization.Serializable

/**
 * Data class representing LLM provider configuration parameters including selected provider,
 * model name, API key credentials, and live versus demo mode flags.
 */
@Serializable
data class ProviderConfig(
    val selectedProvider: String = "Demo",
    val selectedModel: String = "demo-model",
    val apiKey: String = "",
    val isLiveMode: Boolean = false
)
