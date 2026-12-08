// port-lint: source transport/common/server_side_http.rs
package io.github.kotlinmania.rmcp.transport.common.serversidehttp

import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ServerJsonRpcMessage
import io.github.kotlinmania.rmcp.transport.common.httpheader.EVENT_STREAM_MIME_TYPE
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.time.Duration

public typealias SessionId = String

public fun sessionId(): SessionId = Uuid.newV4().toString().into()

public val DEFAULT_AUTO_PING_INTERVAL: Duration = Duration.fromSecs(15)

public typealias BoxResponse = Response<BoxBody<Bytes, Nothing>>

public fun acceptedResponse(): Response<BoxBody<Bytes, Nothing>> = Response.builder().status(StatusCode.ACCEPTED).body(Empty.new().boxed()).expect("valid response")

public fun TokioTimer.poll(cx: Context): Poll<Unit> {
    val thisRef = this.project()
    return thisRef.sleep.poll(cx)
}

public fun timerFromDurationTokioTimer(duration: Duration): TokioTimer = TokioTimer(sleep = sleep(duration))

public fun TokioTimer.reset(whenBranch: Instant) {
    val thisRef = this.project()
    thisRef.sleep.reset(Instant.fromStd(whenBranch))
}

public open class ServerSseMessage(
    /**
     * The event ID for this message. When set, clients can use this ID
     * with the `Last - Event - ID` header to resume the stream from this point.
     */
    public var eventId: String?,
    /**
     * The JSON-RPC message content. Set to `None` for priming events.
     * See [SEP-1699](https://github.com/modelcontextprotocol/modelcontextprotocol/issues/1699)
     */
    public var message: ServerJsonRpcMessage?,
    /**
     * The retry interval hint for clients. Clients should wait this duration
     * before attempting to reconnect. This maps to the SSE `retry:` field.
     */
    public var retry: Duration?,
) {
    public open fun clone(): ServerSseMessage = ServerSseMessage(eventId, message, retry)

    public companion object
}

public fun sseStreamResponse(stream: Stream<ServerSseMessage>, keepAlive: Duration?, ct: CancellationToken): Response<BoxBody<Bytes, Nothing>> {
    val stream1 =
        stream.map({ message ->
            var sse =
                when (val matchVal = message.message) {
                    null -> {
                        // Priming event: empty data per SEP-1699 (just "data:\n")
                        Sse.default().data("")
                    }
                    else -> {
                        val msg = matchVal
                        val data = toString(msg.asRef()).expect("valid message")
                        Sse.default().data(data)
                    }
                }
            sse.id = message.eventId
            when (val matchVal1 = message.retry) {
                null -> {}
                else -> {
                    val retry = matchVal1
                    sse.retry = retry.asMillis().toULong()
                }
            }
            Result.Ok(sse)
        }).takeUntil(ct.cancelled())
    val stream2 = SseBody.new(stream1)
    val stream3 =
        when (keepAlive) {
            null -> stream2.boxed()
            else -> {
                val duration = keepAlive
                stream2.withKeepAlive<TokioTimer>(KeepAlive.new().interval(duration)).boxed()
            }
        }
    return Response.builder().status(StatusCode.OK).header(CONTENT_TYPE, EVENT_STREAM_MIME_TYPE).header(CACHE_CONTROL, "no-cache").body(stream3).expect("valid response")
}

public fun <E> internalErrorResponse(context: String): (E) -> Response<BoxBody<Bytes, Nothing>> =
    { error ->
        error("Internal server error when {context}: {error}")
        Response.builder().status(StatusCode.INTERNAL_SERVER_ERROR).body(Full.new(Bytes.from("Encounter an error when $context: $error")).boxed()).expect("valid response")
    }

public fun unexpectedMessageResponse(expect: String): Response<BoxBody<Bytes, Nothing>> = Response.builder().status(StatusCode.UNPROCESSABLE_ENTITY).body(Full.new(Bytes.from("Unexpected message, expect $expect")).boxed()).expect("valid response")

public fun <B> expectJson(body: B): Result<ClientJsonRpcMessage, Response<BoxBody<Bytes, Nothing>>> where B : Body =
    run {
        val matchVal = body.collect()
        when (matchVal) { is Result.Ok<*, *> -> {
            val bytes = matchVal.okValue()
            run {
                val matchVal1 = fromReader<ClientJsonRpcMessage>(bytes.aggregate().reader())
                when (matchVal1) { is Result.Ok<*, *> -> {
                    val message = matchVal1.okValue()
                    Result.Ok<ClientJsonRpcMessage, Response<BoxBody<Bytes, Nothing>>>(message)
                }; is Result.Err<*, *> -> {
                    val e = matchVal1.errValue()
                    val response = Response.builder().status(StatusCode.UNSUPPORTED_MEDIA_TYPE).body(Full.new(Bytes.from("fail to deserialize request body $e")).boxed()).expect("valid response")
                    Result.Err<ClientJsonRpcMessage, Response<BoxBody<Bytes, Nothing>>>(response)
                } }
            }
        }; is Result.Err<*, *> -> {
            val e1 = matchVal.errValue()
            val response1 = Response.builder().status(StatusCode.INTERNAL_SERVER_ERROR).body(Full.new(Bytes.from("Failed to read request body: $e")).boxed()).expect("valid response")
            Result.Err<ClientJsonRpcMessage, Response<BoxBody<Bytes, Nothing>>>(response1)
        } }
    }
