package com.agenthub.mcp.transport

import com.agenthub.mcp.protocol.jsonrpc.JsonRpcCodec
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcMessage
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSource
import java.io.IOException
import java.net.URL
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class StreamableHttpTransport(
    private val config: TransportConfig,
    private val codec: JsonRpcCodec = JsonRpcCodec(),
    clientBuilder: OkHttpClient.Builder = OkHttpClient.Builder()
) : McpTransport {

    private val isClosed = AtomicBoolean(false)
    private val activeCalls = Collections.newSetFromMap(Collections.synchronizedMap(IdentityHashMap<Call, Boolean>()))

    private val okHttpClient = clientBuilder
        .connectTimeout(config.timeoutMillis, TimeUnit.MILLISECONDS)
        .readTimeout(config.timeoutMillis, TimeUnit.MILLISECONDS)
        .writeTimeout(config.timeoutMillis, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    init {
        validateEndpointUrl(config.endpointUrl, config.allowInsecureHttpForTests)
    }

    private fun validateEndpointUrl(urlString: String, allowInsecure: Boolean) {
        val url = try {
            URL(urlString)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid endpoint URL: $urlString", e)
        }

        if (url.userInfo != null) {
            throw IllegalArgumentException("Endpoint URL must not contain embedded credentials (userInfo)")
        }

        if (!allowInsecure && url.protocol.lowercase() != "https") {
            throw IllegalArgumentException("HTTPS is required by default. Insecure HTTP is only permitted for test fixtures.")
        }
    }

    override suspend fun sendMessage(message: JsonRpcMessage): Flow<TransportEvent> = flow {
        if (isClosed.get()) {
            throw TransportException.TransportClosed()
        }

        val (payload, expectsResponse) = when (message) {
            is JsonRpcMessage.Request -> codec.encodeRequest(message.request) to true
            is JsonRpcMessage.Notification -> codec.encodeNotification(message.notification) to false
            is JsonRpcMessage.SuccessResponse -> codec.encodeResponse(message.response) to false
            is JsonRpcMessage.ErrorResponse -> codec.encodeResponse(message.response) to false
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = payload.toRequestBody(mediaType)

        val httpRequest = Request.Builder()
            .url(config.endpointUrl)
            .post(body)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
            .apply {
                config.customHeaders.forEach { (key, value) ->
                    // Prevent custom headers from overriding mandatory protocol headers incorrectly
                    if (!key.equals("Content-Type", true) && !key.equals("Accept", true)) {
                        header(key, value)
                    }
                }
            }
            .build()

        val call = okHttpClient.newCall(httpRequest)
        activeCalls.add(call)

        try {
            val response = withContext(Dispatchers.IO) {
                if (isClosed.get()) {
                    throw TransportException.TransportClosed()
                }
                call.execute()
            }

            response.use { resp ->
                val statusCode = resp.code
                val headersMap = resp.headers.toMap()
                val contentType = resp.header("Content-Type")

                emit(TransportEvent.HttpResponse(statusCode, headersMap, contentType))

                if (statusCode == 202) {
                    if (expectsResponse) {
                        throw TransportException.HttpError(statusCode, "Received HTTP 202 Accepted for a request expecting a response.")
                    }
                    emit(TransportEvent.Completed)
                    return@use
                }

                if (!resp.isSuccessful) {
                    val errorBody = readBoundedString(resp.body?.source(), config.maxResponseBytes)
                    throw TransportException.HttpError(statusCode, errorBody)
                }

                val responseBody = resp.body ?: throw TransportException.ConnectionException("Response body is null")
                val cleanContentType = contentType?.lowercase() ?: ""

                if (cleanContentType.contains("text/event-stream")) {
                    val source = responseBody.source()
                    val sseParser = SseParser(config.maxEventBytes)
                    while (!source.exhausted()) {
                        if (isClosed.get()) break
                        val line = source.readUtf8Line() ?: break
                        val event = try {
                            sseParser.feedLine(line)
                        } catch (e: TransportException.SizeLimitExceeded) {
                            throw e
                        } catch (e: Exception) {
                            throw TransportException.SseParsingException("SSE parsing error: ${e.message}", e)
                        }

                        if (event != null) {
                            val msg = try {
                                codec.decodeMessage(event.data)
                            } catch (e: Exception) {
                                throw TransportException.JsonRpcDecodingException("Failed to decode SSE event JSON-RPC message: ${e.message}", e)
                            }
                            emit(TransportEvent.Message(msg, event.data))
                        }
                    }
                    val finalEvent = try {
                        sseParser.flush()
                    } catch (e: TransportException.SizeLimitExceeded) {
                        throw e
                    } catch (e: Exception) {
                        throw TransportException.SseParsingException("SSE flush error: ${e.message}", e)
                    }

                    if (finalEvent != null) {
                        val msg = try {
                            codec.decodeMessage(finalEvent.data)
                        } catch (e: Exception) {
                            throw TransportException.JsonRpcDecodingException("Failed to decode final SSE event JSON-RPC message: ${e.message}", e)
                        }
                        emit(TransportEvent.Message(msg, finalEvent.data))
                    }
                } else if (cleanContentType.contains("application/json") || cleanContentType.isEmpty()) {
                    val responseString = readBoundedString(responseBody.source(), config.maxResponseBytes)
                    if (responseString.isNotBlank()) {
                        val msg = try {
                            codec.decodeMessage(responseString)
                        } catch (e: Exception) {
                            throw TransportException.JsonRpcDecodingException("Failed to decode JSON response: ${e.message}", e)
                        }
                        emit(TransportEvent.Message(msg, responseString))
                    } else if (expectsResponse) {
                        throw TransportException.JsonRpcDecodingException("Empty response body received for request expecting a response")
                    }
                } else {
                    throw TransportException.UnsupportedContentType(contentType)
                }

                emit(TransportEvent.Completed)
            }
        } catch (e: CancellationException) {
            call.cancel()
            throw e
        } catch (e: IOException) {
            if (isClosed.get()) {
                throw TransportException.TransportClosed()
            }
            throw TransportException.ConnectionException("Network connection error: ${e.message}", e)
        } catch (e: TransportException) {
            throw e
        } catch (e: Exception) {
            throw TransportException.JsonRpcDecodingException("Transport processing error: ${e.message}", e)
        } finally {
            activeCalls.remove(call)
        }
    }

    private fun readBoundedString(source: BufferedSource?, maxBytes: Long): String {
        if (source == null) return ""
        val buffer = okio.Buffer()
        var totalBytes = 0L
        while (!source.exhausted()) {
            val read = source.read(buffer, 8192L)
            if (read == -1L) break
            totalBytes += read
            if (totalBytes > maxBytes) {
                throw TransportException.SizeLimitExceeded("Response size exceeded maximum limit of $maxBytes bytes")
            }
        }
        return buffer.readUtf8()
    }

    override fun close() {
        if (isClosed.compareAndSet(false, true)) {
            synchronized(activeCalls) {
                for (call in activeCalls) {
                    try {
                        call.cancel()
                    } catch (_: Exception) {}
                }
                activeCalls.clear()
            }
        }
    }
}
