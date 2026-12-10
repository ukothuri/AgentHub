package com.agenthub.android.features.inspector

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ObservabilityViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(ObservabilityUiState())
    val uiState: StateFlow<ObservabilityUiState> = _uiState.asStateFlow()

    init {
        loadSampleTraces()
    }

    private fun loadSampleTraces() {
        val sampleTraces = listOf(
            ExecutionTraceItem(
                id = "trace-1",
                timestamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date()),
                objective = "Recommend five science-fiction movies",
                model = "gemini-nano / demo-llm",
                durationMs = 840,
                inputTokens = 180,
                outputTokens = 95,
                estimatedCost = 0.0012,
                status = "Success"
            )
        )
        _uiState.update {
            it.copy(
                traces = sampleTraces,
                totalExecutions = sampleTraces.size,
                totalTokens = sampleTraces.sumOf { t -> t.inputTokens + t.outputTokens },
                totalCost = sampleTraces.sumOf { t -> t.estimatedCost }
            )
        }
    }

    fun onAction(action: ObservabilityAction) {
        when (action) {
            is ObservabilityAction.SelectTrace -> {
                _uiState.update { it.copy(selectedTrace = action.trace) }
            }
            is ObservabilityAction.ClearTraces -> {
                _uiState.update { ObservabilityUiState() }
            }
        }
    }
}
