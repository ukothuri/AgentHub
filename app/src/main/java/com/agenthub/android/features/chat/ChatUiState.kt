package com.agenthub.android.features.chat

data class UiChatMessage(
    val id: String,
    val role: String, // "user", "assistant", "system"
    val content: String,
    val toolSummary: String? = null
)

data class ChatUiState(
    val messages: List<UiChatMessage> = emptyList(),
    val inputText: String = "",
    val isGenerating: Boolean = false,
    val currentStatus: String? = null,
    val totalInputTokens: Int = 0,
    val totalOutputTokens: Int = 0,
    val errorMessage: String? = null
)

sealed interface ChatAction {
    data class InputTextChanged(val text: String) : ChatAction
    object SendMessage : ChatAction
    object ClearChat : ChatAction
}
