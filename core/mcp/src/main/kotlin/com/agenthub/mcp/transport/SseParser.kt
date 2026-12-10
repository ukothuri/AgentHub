package com.agenthub.mcp.transport

data class SseEvent(
    val event: String? = null,
    val data: String,
    val id: String? = null
)

class SseParser(private val maxEventBytes: Long = 1 * 1024 * 1024L) {
    private var eventType: String? = null
    private val dataBuilder = StringBuilder()
    private var eventId: String? = null
    private var currentEventBytes = 0L

    fun feedLine(line: String): SseEvent? {
        currentEventBytes += line.length.toLong()
        if (currentEventBytes > maxEventBytes) {
            throw TransportException.SizeLimitExceeded("SSE event size exceeded maximum limit of $maxEventBytes bytes")
        }

        // Blank line indicates event dispatch
        if (line.isEmpty()) {
            return dispatchEvent()
        }

        // Comment line (starts with :)
        if (line.startsWith(':')) {
            return null
        }

        val colonIndex = line.indexOf(':')
        val field: String
        val value: String

        if (colonIndex == -1) {
            field = line
            value = ""
        } else {
            field = line.substring(0, colonIndex)
            // If space follows colon, strip it per SSE specification
            val startIndex = if (colonIndex + 1 < line.length && line[colonIndex + 1] == ' ') colonIndex + 2 else colonIndex + 1
            value = if (startIndex <= line.length) line.substring(startIndex) else ""
        }

        when (field) {
            "event" -> eventType = value
            "data" -> {
                if (dataBuilder.isNotEmpty()) {
                    dataBuilder.append("\n")
                }
                dataBuilder.append(value)
            }
            "id" -> eventId = value
        }

        return null
    }

    fun flush(): SseEvent? {
        return if (dataBuilder.isNotEmpty()) {
            dispatchEvent()
        } else {
            null
        }
    }

    private fun dispatchEvent(): SseEvent? {
        val data = dataBuilder.toString()
        if (data.isEmpty()) {
            reset()
            return null
        }

        val event = SseEvent(
            event = eventType,
            data = data,
            id = eventId
        )
        reset()
        return event
    }

    private fun reset() {
        eventType = null
        dataBuilder.clear()
        eventId = null
        currentEventBytes = 0L
    }
}
