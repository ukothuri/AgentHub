package com.agenthub.android.features.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Provider Configuration") }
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
            Text(text = "LLM Provider Selection", style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Demo", "OpenAI", "Gemini").forEach { provider ->
                    Button(
                        onClick = { onAction(SettingsAction.ProviderChanged(provider)) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.selectedProvider == provider)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(provider)
                    }
                }
            }

            OutlinedTextField(
                value = uiState.selectedModel,
                onValueChange = { onAction(SettingsAction.ModelChanged(it)) },
                label = { Text("Model Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.selectedProvider != "Demo") {
                OutlinedTextField(
                    value = uiState.apiKey,
                    onValueChange = { onAction(SettingsAction.ApiKeyChanged(it)) },
                    label = { Text("${uiState.selectedProvider} API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Mode Execution")
                Switch(
                    checked = uiState.isLiveMode,
                    onCheckedChange = { onAction(SettingsAction.LiveModeToggled(it)) }
                )
            }

            Button(
                onClick = { onAction(SettingsAction.VerifyConnection) },
                enabled = !uiState.isVerifying,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isVerifying) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Verify Connection")
            }

            uiState.verificationStatusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.contains("success", ignoreCase = true)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
