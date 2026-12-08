// port-lint: source transport/common/reqwest/streamable_http_client.rs
package io.github.kotlinmania.rmcp.transport.common.reqwest.streamablehttpclient

import io.github.kotlinmania.rmcp.error.Error
import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ServerJsonRpcMessage
import io.github.kotlinmania.rmcp.reqwest.Client
import io.github.kotlinmania.rmcp.reqwest.header.ACCEPT
import io.github.kotlinmania.rmcp.reqwest.header.CONTENT_TYPE
import io.github.kotlinmania.rmcp.transport.common.httpheader.EVENT_STREAM_MIME_TYPE
import io.github.kotlinmania.rmcp.transport.common.httpheader.HEADER_LAST_EVENT_ID
import io.github.kotlinmania.rmcp.transport.common.httpheader.HEADER_SESSION_ID
import io.github.kotlinmania.rmcp.transport.common.httpheader.JSON_MIME_TYPE
import io.github.kotlinmania.rmcp.transport.streamablehttpclient.AuthRequiredError
import io.github.kotlinmania.rmcp.transport.streamablehttpclient.StreamableHttpClientTransport
import io.github.kotlinmania.rmcp.transport.streamablehttpclient.StreamableHttpClientTransportConfig
import io.github.kotlinmania.rmcp.transport.streamablehttpclient.StreamableHttpError
import io.github.kotlinmania.rmcp.transport.streamablehttpclient.StreamableHttpPostResponse
import io.github.kotlinmania.rustlang.alloc.borrow.Cow
import io.github.kotlinmania.rustlang.core.result.Result

public fun fromStreamableHttpErrorError(e: Error): StreamableHttpError<Error> = StreamableHttpError.Client(e)

public fun Client.getStream(uri: String, sessionId: String, lastEventId: String?, authToken: String?): Result<BoxStream<Result<Sse, SseError>>, StreamableHttpError<Error>> {
    var requestBuilder = this.get(uri).header(ACCEPT, listOf(EVENT_STREAM_MIME_TYPE, JSON_MIME_TYPE).join(", ")).header(HEADER_SESSION_ID, sessionId)
    if (lastEventId != null) {
        val lastEventId1 = lastEventId
        requestBuilder = requestBuilder.header(HEADER_LAST_EVENT_ID, lastEventId1)
    }
    if (authToken != null) {
        val authHeader = authToken
        requestBuilder = requestBuilder.bearerAuth(authHeader)
    }
    val response = when (val tryResult = requestBuilder.send()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxStream<Result<Sse, SseError>>, StreamableHttpError<Error>>(tryResult.errValue()) }
    if (response.status() == StatusCode.METHOD_NOT_ALLOWED) {
        return Result.Err<BoxStream<Result<Sse, SseError>>, StreamableHttpError<Error>>(StreamableHttpError.ServerDoesNotSupportSse())
    }
    val response1 = when (val tryResult = response.errorForStatus()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxStream<Result<Sse, SseError>>, StreamableHttpError<Error>>(tryResult.errValue()) }
    when (val matchVal = response1.headers().get(CONTENT_TYPE)) {
        null -> {
            return Result.Err<BoxStream<Result<Sse, SseError>>, StreamableHttpError<Error>>(StreamableHttpError.UnexpectedContentType(null))
        }
        else -> {
            val ct = matchVal
            if (!ct.encodeToByteArray().map { it.toUByte() }.startsWith(EVENT_STREAM_MIME_TYPE.encodeToByteArray().map { it.toUByte() }) && !ct.encodeToByteArray().map { it.toUByte() }.startsWith(JSON_MIME_TYPE.encodeToByteArray().map { it.toUByte() })) {
                return Result.Err<BoxStream<Result<Sse, SseError>>, StreamableHttpError<Error>>(StreamableHttpError.UnexpectedContentType(String.fromUtf8Lossy(ct.encodeToByteArray().map { it.toUByte() }).toString()))
            }
        }
    }
    val eventStream = SseStream.fromByteStream(response1.bytesStream()).boxed()
    return Result.Ok<BoxStream<Result<Sse, SseError>>, StreamableHttpError<Error>>(eventStream)
}

public fun Client.deleteSession(uri: String, session: String, authToken: String?): Result<Unit, StreamableHttpError<Error>> {
    var requestBuilder = this.delete(uri)
    if (authToken != null) {
        val authHeader = authToken
        requestBuilder = requestBuilder.bearerAuth(authHeader)
    }
    val response = when (val tryResult = requestBuilder.header(HEADER_SESSION_ID, session).send()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, StreamableHttpError<Error>>(tryResult.errValue()) }
    // if method no allowed
    if (response.status() == StatusCode.METHOD_NOT_ALLOWED) {
        debug("this server doesn't support deleting session")
        return Result.Ok<Unit, StreamableHttpError<Error>>(Unit)
    }
    return Result.Ok<Unit, StreamableHttpError<Error>>(Unit)
}

public fun Client.postMessage(uri: String, message: ClientJsonRpcMessage, sessionId: String?, authToken: String?): Result<StreamableHttpPostResponse, StreamableHttpError<Error>> {
    var request = this.post(uri).header(ACCEPT, listOf(EVENT_STREAM_MIME_TYPE, JSON_MIME_TYPE).join(", "))
    if (authToken != null) {
        val authHeader = authToken
        request = request.bearerAuth(authHeader)
    }
    if (sessionId != null) {
        val sessionId1 = sessionId
        request = request.header(HEADER_SESSION_ID, sessionId1)
    }
    val response = when (val tryResult = request.json(message).send()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpPostResponse, StreamableHttpError<Error>>(tryResult.errValue()) }
    if (response.status() == StatusCode.UNAUTHORIZED) {
        when (val matchVal = response.headers().get(WWW_AUTHENTICATE)) {
            null -> {}
            else -> {
                val header = matchVal
                val header1 =
                    when (val tryResult = header.toStr().mapErr({
                        StreamableHttpError.UnexpectedServerResponse(Cow.from("invalid www-authenticate header value"))
                    })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpPostResponse, StreamableHttpError<Error>>(tryResult.errValue()) }.toString()
                return Result.Err<StreamableHttpPostResponse, StreamableHttpError<Error>>(StreamableHttpError.AuthRequired(AuthRequiredError(wwwAuthenticateHeader = header1)))
            }
        }
    }
    val status = response.status()
    if (when (status) {
        StatusCode.accepted, StatusCode.noContent -> true
        else -> false
    }) {
        return Result.Ok<StreamableHttpPostResponse, StreamableHttpError<Error>>(StreamableHttpPostResponse.Accepted)
    }
    val contentType = response.headers().get(CONTENT_TYPE)
    val sessionId2 = response.headers().get(HEADER_SESSION_ID)
    val sessionId3 = sessionId2.andThen({ v -> v.toStr().ok() }).map({ s -> s.toString() })
    return when {
        contentType != null && contentType.encodeToByteArray().map { it.toUByte() }.startsWith(EVENT_STREAM_MIME_TYPE.encodeToByteArray().map { it.toUByte() }) -> {
            val ct = contentType
            val eventStream = SseStream.fromByteStream(response.bytesStream()).boxed()
            Result.Ok<StreamableHttpPostResponse, StreamableHttpError<Error>>(StreamableHttpPostResponse.Sse(eventStream, sessionId3))
        }
        contentType != null && contentType.encodeToByteArray().map { it.toUByte() }.startsWith(JSON_MIME_TYPE.encodeToByteArray().map { it.toUByte() }) -> {
            val ct1 = contentType
            val message1: ServerJsonRpcMessage = when (val tryResult = response.json()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpPostResponse, StreamableHttpError<Error>>(tryResult.errValue()) }
            Result.Ok<StreamableHttpPostResponse, StreamableHttpError<Error>>(StreamableHttpPostResponse.Json(message1, sessionId3))
        }
        else -> {
            // unexpected content type
            error("unexpected content type: {:?}", contentType)
            Result.Err<StreamableHttpPostResponse, StreamableHttpError<Error>>(StreamableHttpError.UnexpectedContentType(contentType.map({ ct2 -> String.fromUtf8Lossy(ct2.encodeToByteArray().map { it.toUByte() }).toString() })))
        }
    }
}

/**
 * Creates a new transport using reqwest with the specified URI.
 *
 * This is a convenience method that creates a transport using the default
 * reqwest client. This method is only available when the
 * `transport - streamable - http - client - reqwest` feature is enabled.
 *
 * # Arguments
 *
 * * `uri` - The server URI to connect to
 *
 * # Example
 *
 * ```kotlin
 * import rmcp.transport.StreamableHttpClientTransport
 *
 * // Enable the reqwest feature in Cargo.toml:
 * // rmcp = ( version = "0.5", features = ["transport-streamable-http-client-reqwest"] )
 * val transport = StreamableHttpClientTransport.fromUri("http://localhost:8000/mcp")
 * ```
 *
 * # Feature requirement
 *
 * This method requires the `transport - streamable - http - client - reqwest` feature.
 */
public fun StreamableHttpClientTransport.Companion.fromUri(uri: Any): StreamableHttpClientTransport<Client> = StreamableHttpClientTransport.withClient(Client.default(), StreamableHttpClientTransport.default().copy(uri = uri.into(), authHeader = null))

/**
 * Build this transport form a config
 *
 * # Arguments
 *
 * * `config` - The config to use with this transport
 */
public fun StreamableHttpClientTransport.Companion.fromConfig(config: StreamableHttpClientTransportConfig): StreamableHttpClientTransport<Client> = StreamableHttpClientTransport.withClient(Client.default(), config)
