/**
 * Copyright 2025 AgentHub. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.agenthub.android

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Custom [Application] class annotated with `@HiltAndroidApp` to bootstrap Hilt dependency injection
 * across the AgentHub Android application.
 */
@HiltAndroidApp
class AgentHubApplication : Application()
