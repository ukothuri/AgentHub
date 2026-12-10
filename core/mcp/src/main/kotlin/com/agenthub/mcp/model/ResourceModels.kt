package com.agenthub.mcp.model

import kotlinx.serialization.Serializable

@Serializable
data class McpResource(
    val uri: String,
    val name: String,
    val description: String? = null,
    val mimeType: String? = null
)

@Serializable
data class ListResourcesResult(
    val resources: List<McpResource>,
    val nextCursor: String? = null
)

@Serializable
data class ResourceContent(
    val uri: String,
    val mimeType: String? = null,
    val text: String? = null,
    val blob: String? = null
)

@Serializable
data class ReadResourceResult(
    val contents: List<ResourceContent>
)
