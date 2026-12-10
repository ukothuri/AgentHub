package com.agenthub.mcp.transport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SseParserTest {

    @Test
    fun testParseSingleEvent() {
        val parser = SseParser()
        assertNull(parser.feedLine("data: {\"hello\":\"world\"}"))
        val event = parser.feedLine("") // blank line dispatches
        assertNotNull(event)
        assertEquals("{\"hello\":\"world\"}", event?.data)
    }

    @Test
    fun testParseMultilineData() {
        val parser = SseParser()
        assertNull(parser.feedLine("data: line 1"))
        assertNull(parser.feedLine("data: line 2"))
        val event = parser.feedLine("")
        assertNotNull(event)
        assertEquals("line 1\nline 2", event?.data)
    }

    @Test
    fun testIgnoreComments() {
        val parser = SseParser()
        assertNull(parser.feedLine(": this is a keep-alive comment"))
        assertNull(parser.feedLine("data: test"))
        val event = parser.feedLine("")
        assertEquals("test", event?.data)
    }
}
