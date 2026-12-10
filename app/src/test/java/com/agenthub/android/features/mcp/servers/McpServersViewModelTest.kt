package com.agenthub.android.features.mcp.servers

import com.agenthub.mcp.registry.McpConnectionRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class McpServersViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var registry: McpConnectionRegistry

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        registry = McpConnectionRegistry()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateLoadsDefaultServer() = runTest {
        val viewModel = McpServersViewModel(registry)
        val state = viewModel.uiState.value

        assertEquals(false, state.isLoading)
        assertEquals(2, state.servers.size)
        assertEquals("DeepWiki Public MCP", state.servers[0].name)
    }

    @Test
    fun testAddServerAction() = runTest {
        val viewModel = McpServersViewModel(registry)
        viewModel.onAction(McpServersAction.AddServer("Test Server", "https://test.com/mcp"))

        val state = viewModel.uiState.value
        assertEquals(3, state.servers.size)
        assertEquals("Test Server", state.servers[2].name)
        assertEquals("https://test.com/mcp", state.servers[2].endpointUrl)
    }

    @Test
    fun testDeleteServerAction() = runTest {
        val viewModel = McpServersViewModel(registry)
        val serverId = viewModel.uiState.value.servers[0].id

        viewModel.onAction(McpServersAction.DeleteServer(serverId))

        val state = viewModel.uiState.value
        assertEquals(1, state.servers.size)
    }
}
