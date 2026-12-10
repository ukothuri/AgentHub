package com.agenthub.mcp.llm

import kotlinx.serialization.Serializable

@Serializable
data class ProviderConfig(
    val selectedProvider: String = "Demo",
    val selectedModel: String = "demo-model",
    val apiKey: String = "",
    val isLiveMode: Boolean = false
)
