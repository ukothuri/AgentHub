package com.agenthub.android.features.inspector

data class ExecutionTraceItem(
    val id: String,
    val timestamp: String,
    val objective: String,
    val model: String,
    val durationMs: Long,
    val inputTokens: Int,
    val outputTokens: Int,
    val estimatedCost: Double,
    val status: String
)

data class ObservabilityUiState(
    val traces: List<ExecutionTraceItem> = emptyList(),
    val selectedTrace: ExecutionTraceItem? = null,
    val totalExecutions: Int = 0,
    val totalTokens: Int = 0,
    val totalCost: Double = 0.0
)

sealed interface ObservabilityAction {
    data class SelectTrace(val trace: ExecutionTraceItem) : ObservabilityAction
    object ClearTraces : ObservabilityAction
}
