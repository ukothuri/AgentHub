/**
 * Copyright 2025 AgentHub. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.agenthub.android.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.agenthub.android.features.chat.ChatRoute
import com.agenthub.android.features.chat.ChatViewModel
import com.agenthub.android.features.inspector.ObservabilityRoute
import com.agenthub.android.features.inspector.ObservabilityViewModel
import com.agenthub.android.features.mcp.playground.ToolPlaygroundRoute
import com.agenthub.android.features.mcp.playground.ToolPlaygroundViewModel
import com.agenthub.android.features.mcp.servers.McpServersRoute
import com.agenthub.android.features.mcp.servers.McpServersViewModel
import com.agenthub.android.features.settings.SettingsRoute
import com.agenthub.android.features.settings.SettingsViewModel

/**
 * Sealed class defining the 7 navigation destinations in AgentHub.
 */
sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Servers : Screen("servers", "Servers", Icons.Default.Home)
    object Tools : Screen("tools", "Tools", Icons.Default.Build)
    object Chat : Screen("chat", "Chat", Icons.Default.PlayArrow)
    object Agents : Screen("agents", "Agents", Icons.Default.Search)
    object Knowledge : Screen("knowledge", "Knowledge", Icons.Default.Info)
    object Inspector : Screen("inspector", "Inspector", Icons.Default.Menu)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

/**
 * Main Jetpack Compose navigation graph hosting the bottom navigation bar and screen destinations.
 */
@Composable
fun AgentHubNavGraph(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val items = listOf(
        Screen.Servers,
        Screen.Tools,
        Screen.Chat,
        Screen.Agents,
        Screen.Knowledge,
        Screen.Inspector,
        Screen.Settings
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Servers.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Servers.route) {
                val viewModel: McpServersViewModel = hiltViewModel()
                McpServersRoute(viewModel = viewModel)
            }
            composable(Screen.Tools.route) {
                val viewModel: ToolPlaygroundViewModel = hiltViewModel()
                ToolPlaygroundRoute(viewModel = viewModel)
            }
            composable(Screen.Chat.route) {
                val viewModel: ChatViewModel = hiltViewModel()
                ChatRoute(viewModel = viewModel)
            }
            composable(Screen.Agents.route) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text("Multi-Agent Playground (Coming Soon)")
                }
            }
            composable(Screen.Knowledge.route) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text("RAG Knowledge Base (Coming Soon)")
                }
            }
            composable(Screen.Inspector.route) {
                val viewModel: ObservabilityViewModel = hiltViewModel()
                ObservabilityRoute(viewModel = viewModel)
            }
            composable(Screen.Settings.route) {
                val viewModel: SettingsViewModel = hiltViewModel()
                SettingsRoute(viewModel = viewModel)
            }
        }
    }
}
