package com.agenthub.android.features.inspector

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ObservabilityRoute(
    viewModel: ObservabilityViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ObservabilityScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObservabilityScreen(
    uiState: ObservabilityUiState,
    onAction: (ObservabilityAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Execution Inspector & Observability") },
                actions = {
                    IconButton(onClick = { onAction(ObservabilityAction.ClearTraces) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear Traces")
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Metrics Summary Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Executions",
                    value = uiState.totalExecutions.toString(),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Total Tokens",
                    value = uiState.totalTokens.toString(),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Est. Cost",
                    value = "$${String.format(java.util.Locale.US, "%.4f", uiState.totalCost)}",
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Execution Timeline",
                style = MaterialTheme.typography.titleMedium
            )

            if (uiState.traces.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No execution traces recorded yet.")
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.traces, key = { it.id }) { trace ->
                        TraceItemCard(
                            trace = trace,
                            onClick = { onAction(ObservabilityAction.SelectTrace(trace)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun TraceItemCard(
    trace: ExecutionTraceItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = trace.objective,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = trace.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Model: ${trace.model} | Duration: ${trace.durationMs}ms | Tokens: ${trace.inputTokens + trace.outputTokens}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Time: ${trace.timestamp} | Est. Cost: $${String.format(java.util.Locale.US, "%.4f", trace.estimatedCost)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(name = "Observability Screen Light")
@Composable
fun ObservabilityScreenPreview() {
    MaterialTheme {
        ObservabilityScreen(
            uiState = ObservabilityUiState(
                traces = listOf(
                    ExecutionTraceItem(
                        id = "1",
                        timestamp = "12:00:00",
                        objective = "Recommend sci-fi movies",
                        model = "gemini-nano",
                        durationMs = 520,
                        inputTokens = 120,
                        outputTokens = 50,
                        estimatedCost = 0.0008,
                        status = "Success"
                    )
                ),
                totalExecutions = 1,
                totalTokens = 170,
                totalCost = 0.0008
            ),
            onAction = {}
        )
    }
}
