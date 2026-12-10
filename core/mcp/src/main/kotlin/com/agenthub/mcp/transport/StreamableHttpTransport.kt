package com.agenthub.mcp.transport

import com.agenthub.mcp.protocol.jsonrpc.JsonRpcCodec
import com.agenthub.mcp.protocol.jsonrpc.JsonRpcRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class StreamableHttpTransport(
    private val config: TransportConfig,
    private val codec: JsonRpcCodec = JsonRpcCodec(),
    clientBuilder: OkHttpClient.Builder = OkHttpClient.Builder()
) : McpTransport {

    private val okHttpClient = clientBuilder
        .connectTimeout(config.timeoutMillis, TimeUnit.MILLISECONDS)
        .readTimeout(config.timeoutMillis, TimeUnit.MILLISECONDS)
        .writeTimeout(config.timeoutMillis, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    override suspend fun sendRequest(request: JsonRpcRequest): Flow<TransportEvent> = flow {
        val jsonPayload = codec.encodeRequest(request)
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = jsonPayload.toRequestBody(mediaType)

        val httpRequest = Request.Builder()
            .url(config.endpointUrl)
            .post(body)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
            .apply {
                config.customHeaders.forEach { (key, value) ->
                    header(key, value)
                }
            }
            .build()

        val call = okHttpClient.newCall(httpRequest)

        try {
            val response = withContext(Dispatchers.IO) {
                call.execute()
            }
            response.use { resp ->
                val statusCode = resp.code
                val headersMap = resp.headers.toMap()
                val contentType = resp.header("Content-Type")

                emit(TransportEvent.HttpResponse(statusCode, headersMap, contentType))

                if (statusCode == 202) {
                    // HTTP 202 Accepted (notification acknowledgement with no body)
                    emit(TransportEvent.Completed)
                    return@use
                }

                if (!resp.isSuccessful) {
                    val errorBody = resp.body?.string() ?: "Unknown error"
                    throw TransportException.HttpError(statusCode, errorBody)
                }

                val responseBody = resp.body ?: throw TransportException.NetworkException("Response body is null")

                if (contentType?.contains("text/event-stream") == true) {
                    // Parse SSE stream incrementally via BufferedSource
                    val source = responseBody.source()
                    val sseParser = SseParser(config.maxEventBytes)
                    while (!source.exhausted()) {
                        val line = source.readUtf8Line() ?: break
                        val event = sseParser.feedLine(line)
                        if (event != null) {
                            val msg = codec.decodeMessage(event.data)
                            emit(TransportEvent.Message(msg, event.data))
                        }
                    }
                    val finalEvent = sseParser.flush()
                    if (finalEvent != null) {
                        val msg = codec.decodeMessage(finalEvent.data)
                        emit(TransportEvent.Message(msg, finalEvent.data))
                    }
                } else {
                    // Standard application/json response
                    val responseString = responseBody.string()
                    if (responseString.isNotBlank()) {
                        val msg = codec.decodeMessage(responseString)
                        emit(TransportEvent.Message(msg, responseString))
                    }
                }

                emit(TransportEvent.Completed)
            }
        } catch (e: CancellationException) {
            call.cancel()
            throw e
        } catch (e: IOException) {
            call.cancel()
            throw TransportException.NetworkException("Network error during request: ${e.message}", e)
        } catch (e: TransportException) {
            call.cancel()
            throw e
        } catch (e: Exception) {
            call.cancel()
            throw TransportException.ParseException("Failed to parse transport response: ${e.message}", e)
        }
    }

    override fun close() {
        okHttpClient.dispatcher.executorService.shutdown()
        okHttpClient.connectionPool.evictAll()
    }
}
