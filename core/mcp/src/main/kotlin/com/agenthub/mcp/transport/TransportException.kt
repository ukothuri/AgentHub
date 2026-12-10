package com.agenthub.mcp.transport

sealed class TransportException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class NetworkException(message: String, cause: Throwable? = null) : TransportException(message, cause)
    class HttpError(val statusCode: Int, message: String) : TransportException("HTTP Error $statusCode: $message")
    class TimeoutException(message: String, cause: Throwable? = null) : TransportException(message, cause)
    class ParseException(message: String, cause: Throwable? = null) : TransportException(message, cause)
    class SizeLimitExceeded(message: String) : TransportException(message)
}
