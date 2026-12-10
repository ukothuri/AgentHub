package com.agenthub.android.features.mcp.servers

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

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateLoadsDefaultServer() = runTest {
        val viewModel = McpServersViewModel()
        val state = viewModel.uiState.value

        assertEquals(false, state.isLoading)
        assertEquals(1, state.servers.size)
        assertEquals("Localhost Filesystem MCP", state.servers[0].name)
    }

    @Test
    fun testAddServerAction() = runTest {
        val viewModel = McpServersViewModel()
        viewModel.onAction(McpServersAction.AddServer("Test Server", "http://test.com/mcp"))

        val state = viewModel.uiState.value
        assertEquals(2, state.servers.size)
        assertEquals("Test Server", state.servers[1].name)
        assertEquals("http://test.com/mcp", state.servers[1].endpointUrl)
    }

    @Test
    fun testDeleteServerAction() = runTest {
        val viewModel = McpServersViewModel()
        val serverId = viewModel.uiState.value.servers[0].id

        viewModel.onAction(McpServersAction.DeleteServer(serverId))

        val state = viewModel.uiState.value
        assertEquals(0, state.servers.size)
    }
}
