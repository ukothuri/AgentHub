package com.agenthub.mcp.transport

data class SseEvent(
    val event: String? = null,
    val data: String,
    val id: String? = null,
    val retry: Long? = null
)

class SseParser(private val maxEventBytes: Long = 1 * 1024 * 1024L) {
    private var eventType: String? = null
    private val dataBuilder = StringBuilder()
    private var eventId: String? = null
    private var retryValue: Long? = null
    private var currentEventBytes = 0L
    private var lastEventId: String? = null
    private var isFirstLine = true

    fun feedLine(line: String): SseEvent? {
        var processedLine = line

        // Handle optional initial UTF-8 BOM on the first line
        if (isFirstLine) {
            isFirstLine = false
            if (processedLine.startsWith("\uFEFF")) {
                processedLine = processedLine.substring(1)
            }
        }

        // Measure UTF-8 byte size limit incrementally
        val lineBytes = processedLine.toByteArray(Charsets.UTF_8).size + 1 // +1 for newline
        currentEventBytes += lineBytes.toLong()
        if (currentEventBytes > maxEventBytes) {
            throw TransportException.SizeLimitExceeded("SSE event size exceeded maximum limit of $maxEventBytes bytes")
        }

        // Blank line indicates event dispatch per WHATWG specification
        if (processedLine.isEmpty()) {
            return dispatchEvent()
        }

        // Comment line (starts with :)
        if (processedLine.startsWith(':')) {
            return null
        }

        val colonIndex = processedLine.indexOf(':')
        val field: String
        val value: String

        if (colonIndex == -1) {
            field = processedLine
            value = ""
        } else {
            field = processedLine.substring(0, colonIndex)
            val startIndex = if (colonIndex + 1 < processedLine.length && processedLine[colonIndex + 1] == ' ') {
                colonIndex + 2
            } else {
                colonIndex + 1
            }
            value = if (startIndex <= processedLine.length) processedLine.substring(startIndex) else ""
        }

        when (field) {
            "event" -> eventType = value
            "data" -> {
                if (dataBuilder.isNotEmpty()) {
                    dataBuilder.append("\n")
                }
                dataBuilder.append(value)
            }
            "id" -> {
                // If ID contains a null character, ignore it per specification
                if (!value.contains('\u0000')) {
                    eventId = value
                    lastEventId = value
                }
            }
            "retry" -> {
                retryValue = value.toLongOrNull()
            }
            else -> {
                // Unknown fields are ignored per specification
            }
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
            resetForNextEvent()
            return null
        }

        val event = SseEvent(
            event = eventType,
            data = data,
            id = eventId ?: lastEventId,
            retry = retryValue
        )
        resetForNextEvent()
        return event
    }

    private fun resetForNextEvent() {
        eventType = null
        dataBuilder.clear()
        eventId = null
        retryValue = null
        currentEventBytes = 0L
    }
}
