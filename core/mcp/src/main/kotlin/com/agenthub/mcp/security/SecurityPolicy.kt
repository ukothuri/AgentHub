package com.agenthub.mcp.security

import kotlinx.serialization.json.JsonObject

class SecurityPolicy(
    val deniedToolNames: Set<String> = setOf("delete_file", "execute_shell", "system_reboot"),
    val requireApprovalForTools: Set<String> = setOf("call_api", "write_file", "database_query"),
    val maxOutputBytes: Long = 100 * 1024L // 100KB truncate limit for tool output
) {
    fun isToolAllowed(toolName: String): Boolean {
        return !deniedToolNames.contains(toolName.lowercase())
    }

    fun requiresApproval(toolName: String): Boolean {
        return requireApprovalForTools.contains(toolName.lowercase())
    }

    fun sanitizeToolArguments(arguments: JsonObject): JsonObject {
        return arguments
    }

    fun sanitizeToolOutput(output: String): String {
        return if (output.length > maxOutputBytes.toInt()) {
            output.substring(0, maxOutputBytes.toInt()) + "\n[Output truncated due to size limits]"
        } else {
            output
        }
    }

    companion object {
        val DEFAULT = SecurityPolicy()
    }
}
