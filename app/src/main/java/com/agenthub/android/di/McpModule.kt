/**
 * Copyright 2025 AgentHub. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.agenthub.android.di

import com.agenthub.mcp.registry.McpConnectionRegistry
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt dependency injection module providing application-scoped MCP connection registry.
 */
@Module
@InstallIn(SingletonComponent::class)
object McpModule {

    /**
     * Provides the singleton [McpConnectionRegistry] instance.
     */
    @Provides
    @Singleton
    fun provideMcpConnectionRegistry(): McpConnectionRegistry {
        return McpConnectionRegistry()
    }
}
