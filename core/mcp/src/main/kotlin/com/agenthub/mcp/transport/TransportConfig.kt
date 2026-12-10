package com.agenthub.mcp.transport

data class TransportConfig(
    val endpointUrl: String,
    val timeoutMillis: Long = 30_000L,
    val maxResponseBytes: Long = 10 * 1024 * 1024L, // 10MB limit
    val maxEventBytes: Long = 1 * 1024 * 1024L,     // 1MB limit per SSE event
    val customHeaders: Map<String, String> = emptyMap(),
    val allowInsecureHttpForTests: Boolean = false
)
