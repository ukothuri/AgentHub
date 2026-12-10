package com.agenthub.mcp.llm

class LlmProviderFactory {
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
