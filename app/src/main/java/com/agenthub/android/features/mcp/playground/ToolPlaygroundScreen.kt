package com.agenthub.android.features.mcp.playground

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agenthub.mcp.model.McpTool
import com.agenthub.mcp.model.ToolCallResult
import com.agenthub.mcp.model.ToolContent
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun ToolPlaygroundRoute(
    viewModel: ToolPlaygroundViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ToolPlaygroundScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolPlaygroundScreen(
    uiState: ToolPlaygroundUiState,
    onAction: (ToolPlaygroundAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredTools = remember(uiState.tools, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.tools
        else uiState.tools.filter {
            it.name.contains(uiState.searchQuery, ignoreCase = true) ||
                    (it.description?.contains(uiState.searchQuery, ignoreCase = true) == true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MCP Tool Playground") }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Left Pane: Tool Explorer
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(16.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { onAction(ToolPlaygroundAction.SearchQueryChanged(it)) },
                    label = { Text("Search Tools") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (uiState.isExecuting && uiState.tools.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (filteredTools.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No tools found.")
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredTools, key = { it.name }) { tool ->
                            ToolItemCard(
                                tool = tool,
                                isSelected = uiState.selectedTool?.name == tool.name,
                                onClick = { onAction(ToolPlaygroundAction.SelectTool(tool)) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
            )

            // Right Pane: Tool Execution & Results
            Column(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val tool = uiState.selectedTool
                if (tool == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Select a tool from the explorer to begin.")
                    }
                } else {
                    Text(
                        text = tool.name,
                        style = MaterialTheme.typography.titleLarge
                    )
                    tool.description?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Input mode toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Raw JSON Input")
                        Switch(
                            checked = uiState.useRawJsonInput,
                            onCheckedChange = { onAction(ToolPlaygroundAction.ToggleInputMode(it)) }
                        )
                    }

                    if (uiState.useRawJsonInput) {
                        OutlinedTextField(
                            value = uiState.rawJsonArguments,
                            onValueChange = { onAction(ToolPlaygroundAction.RawJsonChanged(it)) },
                            label = { Text("Arguments JSON") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                        )
                    } else {
                        // Dynamic Form Generator placeholder
                        OutlinedTextField(
                            value = uiState.toolArguments["query"] ?: "",
                            onValueChange = { onAction(ToolPlaygroundAction.ArgumentChanged("query", it)) },
                            label = { Text("query (string)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = { onAction(ToolPlaygroundAction.ExecuteTool) },
                        enabled = !uiState.isExecuting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.isExecuting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Execute Tool")
                    }

                    uiState.executionDurationMs?.let { duration ->
                        Text(
                            text = "Execution completed in ${duration}ms",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    uiState.executionResult?.let { result ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxSize()
                            ) {
                                Text("Result:", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(result.content) { content ->
                                        Text(
                                            text = content.text ?: content.data ?: "[Binary content]",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToolItemCard(
    tool: McpTool,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = tool.name,
                style = MaterialTheme.typography.titleMedium
            )
            tool.description?.let {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(name = "Tool Playground Light")
@Composable
fun ToolPlaygroundScreenPreview() {
    MaterialTheme {
        ToolPlaygroundScreen(
            uiState = ToolPlaygroundUiState(
                tools = listOf(
                    McpTool(
                        name = "search_movies",
                        description = "Search movies by title query",
                        inputSchema = buildJsonObject { put("type", "object") }
                    )
                ),
                selectedTool = McpTool(
                    name = "search_movies",
                    description = "Search movies by title query",
                    inputSchema = buildJsonObject { put("type", "object") }
                ),
                executionResult = ToolCallResult(
                    content = listOf(ToolContent(type = "text", text = "Found 3 movies matching query."))
                )
            ),
            onAction = {}
        )
    }
}
