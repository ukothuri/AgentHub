/**
 * Copyright 2025 AgentHub. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.agenthub.mcp.llm

/**
 * Factory class responsible for instantiating concrete [LlmProvider] implementations
 * (such as [OpenAiLlmProvider] or [DemoLlmProvider]) based on a given [ProviderConfig].
 */
class LlmProviderFactory {
    /**
     * Creates and returns an appropriate [LlmProvider] instance according to configuration.
     *
     * @param config The current [ProviderConfig] settings.
     * @return An instantiated [LlmProvider].
     */
    fun createProvider(config: ProviderConfig): LlmProvider {
        return when (config.selectedProvider) {
            "OpenAI" -> {
                if (config.isLiveMode && config.apiKey.isBlank()) {
                    throw IllegalStateException("API key is required for live OpenAI mode.")
                }
                OpenAiLlmProvider(apiKey = config.apiKey, model = config.selectedModel)
            }
            "Gemini" -> {
                if (config.isLiveMode && config.apiKey.isBlank()) {
                    throw IllegalStateException("API key is required for live Gemini mode.")
                }
                DemoLlmProvider()
            }
            else -> DemoLlmProvider()
        }
    }
}
