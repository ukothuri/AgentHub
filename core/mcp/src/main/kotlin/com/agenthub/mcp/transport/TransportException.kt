package com.agenthub.mcp.transport

sealed class TransportException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class DnsException(message: String, cause: Throwable? = null) : TransportException(message, cause)
    class ConnectionException(message: String, cause: Throwable? = null) : TransportException(message, cause)
    class TlsException(message: String, cause: Throwable? = null) : TransportException(message, cause)
    class TimeoutException(message: String, cause: Throwable? = null) : TransportException(message, cause)
    class HttpError(val statusCode: Int, message: String) : TransportException("HTTP Error $statusCode: $message")
    class UnsupportedContentType(val contentType: String?) : TransportException("Unsupported Content-Type: $contentType")
    class JsonRpcDecodingException(message: String, cause: Throwable? = null) : TransportException(message, cause)
    class SseParsingException(message: String, cause: Throwable? = null) : TransportException(message, cause)
    class SizeLimitExceeded(message: String) : TransportException(message)
    class TransportClosed(message: String = "Transport is closed") : TransportException(message)
}
