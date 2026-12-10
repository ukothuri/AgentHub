package com.agenthub.android.di

import com.agenthub.mcp.registry.McpConnectionRegistry
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object McpModule {

    @Provides
    @Singleton
    fun provideMcpConnectionRegistry(): McpConnectionRegistry {
        return McpConnectionRegistry()
    }
}
