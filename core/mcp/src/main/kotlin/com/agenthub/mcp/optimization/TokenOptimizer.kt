package com.agenthub.mcp.optimization

import com.agenthub.mcp.model.McpTool

class TokenOptimizer(
    private val maxTokensPerSession: Int = 10_000,
    private val maxCostPerSession: Double = 0.05
) {
    private var currentTokensUsed = 0
    private var currentCost = 0.0

    fun recordUsage(inputTokens: Int, outputTokens: Int, costPerToken: Double = 0.000002) {
        val tokens = inputTokens + outputTokens
        currentTokensUsed += tokens
        currentCost += tokens * costPerToken
    }

    fun isBudgetExceeded(): Boolean {
        return currentTokensUsed >= maxTokensPerSession || currentCost >= maxCostPerSession
    }

    fun filterRelevantTools(query: String, allTools: List<McpTool>, maxTools: Int = 3): List<McpTool> {
        if (allTools.size <= maxTools) return allTools
        val queryLower = query.lowercase()
        return allTools.sortedByDescending { tool ->
            var score = 0
            if (queryLower.contains(tool.name.lowercase())) score += 10
            tool.description?.let { desc ->
                if (queryLower.split("\\s+".toRegex()).any { desc.lowercase().contains(it) }) score += 5
            }
            score
        }.take(maxTools)
    }
}
