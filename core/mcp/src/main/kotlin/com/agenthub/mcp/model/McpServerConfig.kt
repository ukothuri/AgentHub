package com.agenthub.mcp.model

import kotlinx.serialization.Serializable

@Serializable
data class McpServerConfig(
    val id: String,
    val name: String,
    val endpointUrl: String,
    val isEnabled: Boolean = true
)
