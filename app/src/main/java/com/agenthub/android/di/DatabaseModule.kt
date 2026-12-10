/**
 * Copyright 2025 AgentHub. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.agenthub.android.di

import android.content.Context
import androidx.room.Room
import com.agenthub.android.data.database.AgentHubDatabase
import com.agenthub.android.data.database.ChatMessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt dependency injection module providing SQLite database instances and DAOs.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /**
     * Provides the singleton [AgentHubDatabase] instance.
     */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AgentHubDatabase {
        return Room.databaseBuilder(
            context,
            AgentHubDatabase::class.java,
            "agenthub.db"
        ).build()
    }

    /**
     * Provides the [ChatMessageDao] data access object.
     */
    @Provides
    fun provideChatMessageDao(database: AgentHubDatabase): ChatMessageDao {
        return database.chatMessageDao()
    }
}
