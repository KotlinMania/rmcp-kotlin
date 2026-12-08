// port-lint: source transport/streamable_http_client.rs
package io.github.kotlinmania.rmcp.transport.streamablehttpclient

import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ServerJsonRpcMessage
import io.github.kotlinmania.rmcp.model.task.Task
import io.github.kotlinmania.rmcp.service.client.RoleClient
import io.github.kotlinmania.rmcp.transport.auth.AuthError
import io.github.kotlinmania.rmcp.transport.common.clientsidesse.ExponentialBackoff
import io.github.kotlinmania.rmcp.transport.common.clientsidesse.SseAutoReconnectStream
import io.github.kotlinmania.rmcp.transport.common.clientsidesse.SseRetryPolicy
import io.github.kotlinmania.rmcp.transport.worker.Worker
import io.github.kotlinmania.rmcp.transport.worker.WorkerConfig
import io.github.kotlinmania.rmcp.transport.worker.WorkerContext
import io.github.kotlinmania.rmcp.transport.worker.WorkerQuitReason
import io.github.kotlinmania.rmcp.transport.worker.WorkerSendRequest
import io.github.kotlinmania.rmcp.transport.worker.WorkerTransport
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.fmt.DebugTuple
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.time.Duration

public typealias Future = BoxFuture<Result<BoxedSseStream, Error>>

public typealias Role = RoleClient

public typealias BoxedSseStream = BoxStream<Result<Sse, SseError>>

public open class AuthRequiredError(
    public var wwwAuthenticateHeader: String,
) {
    public companion object
}

public sealed class StreamableHttpError<E : Error> {
    public data class Sse<E : Error>(public var value: SseError) : StreamableHttpError<E>()
    public data class Io<E : Error>(public var value: Error) : StreamableHttpError<E>()
    public data class Client<E : Error>(public var value: E) : StreamableHttpError<E>()
    public class UnexpectedEndOfStream<E : Error>() : StreamableHttpError<E>()
    public data class UnexpectedServerResponse<E : Error>(public var value: String) : StreamableHttpError<E>()
    public data class UnexpectedContentType<E : Error>(public var value: String?) : StreamableHttpError<E>()
    public class ServerDoesNotSupportSse<E : Error>() : StreamableHttpError<E>()
    public class ServerDoesNotSupportDeleteSession<E : Error>() : StreamableHttpError<E>()
    public data class TokioJoinError<E : Error>(public var value: JoinError) : StreamableHttpError<E>()
    public data class Deserialize<E : Error>(public var value: Error) : StreamableHttpError<E>()
    public class TransportChannelClosed<E : Error>() : StreamableHttpError<E>()
    public class MissingSessionIdInResponse<E : Error>() : StreamableHttpError<E>()
    public data class Auth<E : Error>(public var value: AuthError) : StreamableHttpError<E>()
    public data class AuthRequired<E : Error>(public var value: AuthRequiredError) : StreamableHttpError<E>()
}

public sealed class StreamableHttpProtocolError {
    public data object MissingSessionIdInResponse : StreamableHttpProtocolError()

    private fun kmDiscriminant(): Int =
        when (this) {
        MissingSessionIdInResponse -> 0
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()
}

public sealed class StreamableHttpPostResponse {
    public data object Accepted : StreamableHttpPostResponse()
    public data class Json(public var field0: ServerJsonRpcMessage, public var field1: String?) : StreamableHttpPostResponse()
    public class Sse internal constructor(field0CtorArg: BoxedSseStream, public var field1: String?) : StreamableHttpPostResponse() {
        public var field0: BoxedSseStream = field0CtorArg
            internal set

        public operator fun component1(): BoxedSseStream = this.field0

        public operator fun component2(): String? = this.field1

        public fun copy(field0: BoxedSseStream = this.field0, field1: String? = this.field1): Sse = Sse(field0CtorArg = field0, field1 = field1)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Sse) return false
            if (this.field0 != other.field0) return false
            if (this.field1 != other.field1) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.field0.hashCode()
            result = 31 * result + this.field1.hashCode()
            return result
        }

        public companion object {
            public operator fun invoke(
                field0: BoxedSseStream,
                field1: String?,
            ): Sse = Sse(
                field0CtorArg = field0,
                field1 = field1,
            )
        }
    }

    public open fun fmt(f: StringBuilder) {
        when (this) {
            StreamableHttpPostResponse.Accepted -> f.append("Accepted")
            is Json -> {
                val (arg0, arg1) = this as Json
                DebugTuple(f, "Json").field(arg0).field(arg1).finish()
            }
            is Sse<*> -> {
                val (_, arg11) = this as Sse<*>
                DebugTuple(f, "Sse").field(arg11).finish()
            }
        }
    }

    public open fun <E> expectInitialized(): Result<Pair<ServerJsonRpcMessage, String?>, StreamableHttpError<E>> where E : Error {
        return when (this) {
            is Json -> {
                val (message, sessionId) = this as Json
                Result.Ok<Pair<ServerJsonRpcMessage, String?>, StreamableHttpError<E>>(Pair(message, sessionId))
            }
            is Sse<*> -> {
                val (stream, sessionId1) = this as Sse<E>
                while (true) {
                    val matchVal = stream.next()
                    if (matchVal == null) break
                    val event = matchVal
                    val event1 = when (val tryResult = event) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Pair<ServerJsonRpcMessage, String?>, StreamableHttpError<E>>(tryResult.errValue()) }
                    val payload = event1.data.unwrapOrDefault()
                    if (payload.trim().isEmpty()) {
                        continue
                    }
                    val message1: ServerJsonRpcMessage = when (val tryResult = fromStr(payload)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Pair<ServerJsonRpcMessage, String?>, StreamableHttpError<E>>(tryResult.errValue()) }
                    if (when (message1) {
                        is ServerJsonRpcMessage.Response<*, *, *> -> true
                        else -> false
                    }) {
                        return Result.Ok<Pair<ServerJsonRpcMessage, String?>, StreamableHttpError<E>>(Pair(message1, sessionId1))
                    }
                    debug(message1, "received message before initialize response; continuing to drain stream")
                }
                Result.Err<Pair<ServerJsonRpcMessage, String?>, StreamableHttpError<E>>(StreamableHttpError.UnexpectedServerResponse("empty sse stream".into()))
            }
            else -> Result.Err<Pair<ServerJsonRpcMessage, String?>, StreamableHttpError<E>>(StreamableHttpError.UnexpectedServerResponse("expect initialized, accepted".into()))
        }
    }

    public open fun <E> expectJson(): Result<ServerJsonRpcMessage, StreamableHttpError<E>> where E : Error =
        when (this) {
            is Json -> {
                val (message, _) = this as Json
                Result.Ok<ServerJsonRpcMessage, StreamableHttpError<E>>(message)
            }
            else -> {
                val got = this
                Result.Err<ServerJsonRpcMessage, StreamableHttpError<E>>(StreamableHttpError.UnexpectedServerResponse("expect json, got $got".into()))
            }
        }

    public open fun <E> expectAccepted(): Result<Unit, StreamableHttpError<E>> where E : Error =
        when (this) {
            StreamableHttpPostResponse.Accepted -> Result.Ok<Unit, StreamableHttpError<E>>(Unit)
            else -> {
                val got = this
                Result.Err<Unit, StreamableHttpError<E>>(StreamableHttpError.UnexpectedServerResponse("expect accepted, got $got".into()))
            }
        }
}

public interface StreamableHttpClient<Error> {
    public fun postMessage(uri: String, message: ClientJsonRpcMessage, sessionId: String?, authHeader: String?): Future

    public fun deleteSession(uri: String, sessionId: String, authHeader: String?): Future

    public fun getStream(uri: String, sessionId: String, lastEventId: String?, authHeader: String?): Future
}

public open class RetryConfig(
    public var maxTimes: Int?,
    public var minDuration: Duration,
) {
    public companion object
}

public open class StreamableHttpClientReconnect<C>(
    public var client: C,
    public var sessionId: String,
    public var uri: String,
    public var authHeader: String?,
) {
    public companion object
}

public fun <Error, C : StreamableHttpClient<Error>> StreamableHttpClientReconnect<C>.retryConnection(lastEventId: String?): BoxFuture<Result<BoxedSseStream, StreamableHttpError<Error>>> {
    val client = this.client.clone()
    val uri = this.uri.clone()
    val sessionId = this.sessionId.clone()
    val authHeader = this.authHeader
    val lastEventId1 = lastEventId?.let({ s -> s.toOwned() })
    return Box.pin(client.getStream(uri, sessionId, lastEventId1, authHeader))
}

public open class StreamableHttpClientWorker<C : StreamableHttpClient<Error>, Error>(
    public var client: C,
    public var config: StreamableHttpClientTransportConfig,
) : Worker<StreamableHttpClientWorker<C, Error>, Error, StreamableHttpError<Error>, RoleClient> {
    public open fun clone(): StreamableHttpClientWorker<C, Error> = StreamableHttpClientWorker(client, config)

    public override fun config(): WorkerConfig = WorkerConfig(name = "StreamableHttpClientWorker".into(), channelBufferCapacity = this.config.channelBufferCapacity)

    public override fun run(context: WorkerContext<StreamableHttpClientWorker<C, Error>>): Result<Unit, WorkerQuitReason<StreamableHttpError<Error>>> {
        sealed class Event<W : Worker<W, Error, Any?>, E : Error, Error, Role> {
            public data class ClientMessage<W : Worker<W, Error, Any?>, E : Error, Error, Role>(public var value: WorkerSendRequest<W>) : Event<W, E, Error, Role>()
            public data class ServerMessage<W : Worker<W, Error, Any?>, E : Error, Error, Role>(public var value: ServerJsonRpcMessage) : Event<W, E, Error, Role>()
            public data class StreamResult<W : Worker<W, Error, Any?>, E : Error, Error, Role>(public var value: Result<Unit, StreamableHttpError<E>>) : Event<W, E, Error, Role>()
        }
        val channelBufferCapacity = this.config.channelBufferCapacity
        var (sseWorkerTx, sseWorkerRx) = channel<ServerJsonRpcMessage>(channelBufferCapacity)
        val config = this.config.clone()
        val transportTaskCt = context.cancellationToken.clone()
        val structVal = when (val tryResult = context.recvFromHandler()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(tryResult.errValue()) }
        val responder = structVal.responder
        val initializeRequest = structVal.message
        val (message, sessionId) =
            run {
                val matchVal = this.client.postMessage(config.uri.clone(), initializeRequest, null, this.config.authHeader)
                when (matchVal) { is Result.Ok<*, *> -> {
                    val res = matchVal.okValue()
                    responder.send(Result.Ok<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(Unit))
                    when (val tryResult = res.expectInitialized<Error>().mapErr(WorkerQuitReason.fatalContext("process initialize response"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(tryResult.errValue()) }
                }; is Result.Err<*, *> -> {
                    val err = matchVal.errValue()
                    val msg = "$err"
                    responder.send(Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(err))
                    return Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(WorkerQuitReason.Fatal(StreamableHttpError.TransportChannelClosed(), msg))
                } }
            }
        val sessionId2: String? =
            if (sessionId != null) {
                val sessionId1 = sessionId
                sessionId1.into()
            } else {
                if (!this.config.allowStateless) {
                    return Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(WorkerQuitReason.Fatal(StreamableHttpError.MissingSessionIdInResponse(), "process initialize response"))
                }
                null
            }
        // Store session info for cleanup when run() exits (not spawned, so cleanup completes before close() returns)
        val sessionCleanupInfo =
            sessionId2?.let({ sid ->
                listOf(this.client.clone(), config.uri.clone(), sid.clone(), config.authHeader)
            })
        when (val tryResult = context.sendToHandler(message)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(tryResult.errValue()) }
        val initializedNotification = when (val tryResult = context.recvFromHandler()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(tryResult.errValue()) }
        // expect a initialized response
        when (val tryResult = when (val tryResult = this.client.postMessage(config.uri.clone(), initializedNotification.message, sessionId2, config.authHeader).mapErr(WorkerQuitReason.fatalContext("send initialized notification"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(tryResult.errValue()) }.expectAccepted<Error>().mapErr(WorkerQuitReason.fatalContext("process initialized notification response"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(tryResult.errValue()) }
        initializedNotification.responder.send(Result.Ok<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(Unit))
        val streams = Task.JoinSet.new()
        if (sessionId2 != null) {
            val sessionId3 = sessionId2
            val client = this.client.clone()
            val uri = config.uri.clone()
            val sessionId4 = sessionId3.clone()
            val authHeader = config.authHeader
            val retryConfig = this.config.retryConfig.clone()
            val sseWorkerTx1 = sseWorkerTx.clone()
            val transportTaskCt1 = transportTaskCt.clone()
            val configUri = config.uri.clone()
            val configAuthHeader = config.authHeader
            streams.spawn(run {
                val matchVal1 = client.getStream(uri.clone(), sessionId4.clone(), null, authHeader)
                when {
                    matchVal1 is Result.Ok<*, *> -> {
                        val stream = matchVal1.okValue()
                        val sseStream = SseAutoReconnectStream.new(stream, StreamableHttpClientReconnect(client = client.clone(), sessionId = sessionId4.clone(), uri = configUri, authHeader = configAuthHeader), retryConfig)
                        StreamableHttpClientWorker.executeSseStream(sseStream, sseWorkerTx1, false, transportTaskCt1.childToken())
                    }
                    matchVal1 is Result.Err<*, *> && matchVal1.errValue() is StreamableHttpError.ServerDoesNotSupportSse<*> -> {
                        val errValueVal = matchVal1.errValue()
                        debug("server doesn't support sse, skip common stream")
                        Result.Ok<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(Unit)
                    }
                    else -> {
                        val e = matchVal1.errValue()
                        // fail to get common stream
                        error("fail to get common stream: {e}")
                        Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(e)
                    }
                }
            })
        }
        // Main event loop - capture exit reason so we can do cleanup before returning
        val loopResult: Result<Unit, WorkerQuitReason<StreamableHttpError<Error>>> =
            while (true) {
                val event = select(transportTaskCt, cancelled, tracing, debug, "cancelled", mainLoop, Err, WorkerQuitReason, Cancelled, message, context, recvFromHandler, message, Ok, msg, Event, ClientMessage, msg, Err, e, mainLoop, Err, e, message, sseWorkerRx, recv, Some, message, message, tracing, trace, "transport dropped, exiting", mainLoop, Err, WorkerQuitReason, HandlerTerminated, Event, ServerMessage, message, terminatedStream = streams.joinNext(), streams, isEmpty, terminatedStream, Some, result, Event, StreamResult, result, mapErr, StreamableHttpError, TokioJoinError, andThen, std, convert, identity, None)
                when (event) {
                    is Event.ClientMessage<*, *> -> {
                        val (sendRequest) = event
                        val message1 = sendRequest.message
                        val responder1 = sendRequest.responder
                        val response = this.client.postMessage(config.uri.clone(), message1, sessionId2, config.authHeader)
                        val sendResult =
                            when {
                                response is Result.Err<*, *> -> {
                                    val e1 = response.errValue()
                                    Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(e1)
                                }
                                response is Result.Ok<*, *> && response.okValue() == StreamableHttpPostResponse.Accepted -> {
                                    val okValueVal = response.okValue()
                                    trace("client message accepted")
                                    Result.Ok<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(Unit)
                                }
                                response is Result.Ok<*, *> && response.okValue() is StreamableHttpPostResponse.Json -> {
                                    val okValueVal1 = response.okValue()
                                    val (message2, _) = okValueVal1 as StreamableHttpPostResponse.Json
                                    when (val tryResult = context.sendToHandler(message2)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(tryResult.errValue()) }
                                    Result.Ok<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(Unit)
                                }
                                else -> {
                                    val okValueVal2 = response.okValue()
                                    val (stream1, _) = okValueVal2 as StreamableHttpPostResponse.Sse<*>
                                    if (sessionId2 != null) {
                                        val sessionId5 = sessionId2
                                        val sseStream1 = SseAutoReconnectStream.new(stream1, StreamableHttpClientReconnect(client = this.client.clone(), sessionId = sessionId5.clone(), uri = config.uri.clone(), authHeader = config.authHeader), this.config.retryConfig.clone())
                                        streams.spawn(StreamableHttpClientWorker.executeSseStream(sseStream1, sseWorkerTx.clone(), true, transportTaskCt.childToken()))
                                    } else {
                                        val sseStream2 = SseAutoReconnectStream.neverReconnect(stream1, StreamableHttpError.UnexpectedEndOfStream())
                                        streams.spawn(StreamableHttpClientWorker.executeSseStream(sseStream2, sseWorkerTx.clone(), true, transportTaskCt.childToken()))
                                    }
                                    trace("got new sse stream")
                                    Result.Ok<Unit, WorkerQuitReason<StreamableHttpError<Error>>>(Unit)
                                }
                            }
                        responder1.send(sendResult)
                    }
                    is Event.ServerMessage<*, *> -> {
                        val (jsonRpcMessage) = event
                        // send the message to the handler
                        when (val matchVal2 = context.sendToHandler(jsonRpcMessage)) {
                            is Result.Err<*, *> -> {
                                break
                            }
                            else -> {}
                        }
                    }
                    is Event.StreamResult<*, *> -> {
                        val (result) = event
                        if (result.isErr()) {
                            warn("sse client event stream terminated with error: {:?}", result)
                        }
                    }
                }
            }
        // Cleanup session before returning (ensures close() waits for session deletion)
        // Use a timeout to prevent indefinite hangs if the server is unresponsive
        if (sessionCleanupInfo != null) {
            val client1 = sessionCleanupInfo[0]
            val url = sessionCleanupInfo[1]
            val sessionId6 = sessionCleanupInfo[2]
            val authHeader1 = sessionCleanupInfo[3]
            val SESSION_CLEANUP_TIMEOUT: Duration = Duration.fromSecs(5)
            run {
                val matchVal3 = timeout(SESSION_CLEANUP_TIMEOUT, client1.deleteSession(url, sessionId6.clone(), authHeader1))
                when {
                    matchVal3 is Result.Ok<*, *> && matchVal3.okValue() is Result.Ok<*, *> -> {
                        val okValueVal3 = matchVal3.okValue()
                        info(sessionId6 = sessionId6.asRef(), "delete session success")
                    }
                    matchVal3 is Result.Ok<*, *> && matchVal3.okValue() is Result.Err<*, *> && (matchVal3.okValue() as Result.Err<*, *>).errValue() is StreamableHttpError.ServerDoesNotSupportDeleteSession<*> -> {
                        val okValueVal4 = matchVal3.okValue()
                        val errValueVal1 = okValueVal4.errValue()
                        info(sessionId6 = sessionId6.asRef(), "server doesn't support delete session")
                    }
                    matchVal3 is Result.Ok<*, *> && matchVal3.okValue() is Result.Err<*, *> -> {
                        val okValueVal5 = matchVal3.okValue()
                        val e3 = okValueVal5.errValue()
                        error(sessionId6 = sessionId6.asRef(), "fail to delete session: {e}")
                    }
                    else -> {
                        warn(sessionId6 = sessionId6.asRef(), "session cleanup timed out after {:?}", SESSION_CLEANUP_TIMEOUT)
                    }
                }
            }
        }
        return loopResult
    }

    public companion object {
        public fun <Error, C : StreamableHttpClient<Error>> newSimple(url: Any, defaultCFn: () -> C): StreamableHttpClientWorker<C, Error> = StreamableHttpClientWorker(client = defaultCFn(), config = defaultCFn().copy(uri = url.into()))

        public fun <Error, C : StreamableHttpClient<Error>> new(client: C, config: StreamableHttpClientTransportConfig): StreamableHttpClientWorker<C, Error> = StreamableHttpClientWorker(client = client, config = config)

        public fun <Error, C : StreamableHttpClient<Error>> executeSseStream(sseStream: Stream<Result<ServerJsonRpcMessage, StreamableHttpError<Error>>>, sseWorkerTx: Sender<ServerJsonRpcMessage>, closeOnResponse: Boolean, ct: CancellationToken): Result<Unit, StreamableHttpError<Error>> {
            val sseStream1 = pin(sseStream)
            while (true) {
                val message = select(event, sseStream1, next, event, ct, cancelled, tracing, debug, "cancelled")
                val message1 = when (val tryResult = message.transpose()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, StreamableHttpError<Error>>(tryResult.errValue()) } ?: break
                val isResponse =
                    when (message1) {
                        is ServerJsonRpcMessage.Response<*, *, *> -> true
                        else -> false
                    }
                val yieldResult = sseWorkerTx.send(message1)
                if (yieldResult.isErr()) {
                    trace("streamable http transport worker dropped, exiting")
                    break
                }
                if (closeOnResponse && isResponse) {
                    debug("got response, closing sse stream")
                    break
                }
            }
            return Result.Ok<Unit, StreamableHttpError<Error>>(Unit)
        }

        public fun <Error, C : StreamableHttpClient<Error>> errClosed(): StreamableHttpError<Error> = StreamableHttpError.TransportChannelClosed()

        public fun <Error, C : StreamableHttpClient<Error>> errJoin(e: JoinError): StreamableHttpError<Error> = StreamableHttpError.TokioJoinError(e)
    }
}

/**
 * A client-agnostic HTTP transport for RMCP that supports streaming responses.
 *
 * This transport allows you to choose your preferred HTTP client implementation
 * by implementing the [StreamableHttpClient] trait. The transport handles
 * session management, SSE streaming, and automatic reconnection.
 *
 * # Usage
 *
 * ## Using reqwest
 *
 * ```kotlin
 * import rmcp.transport.StreamableHttpClientTransport
 *
 * // Enable the reqwest feature in Cargo.toml:
 * // rmcp = ( version = "0.5", features = ["transport-streamable-http-client-reqwest"] )
 * val transport = StreamableHttpClientTransport.fromUri("http://localhost:8000/mcp")
 * ```
 *
 * ## Using a custom HTTP client
 *
 * ```kotlin
 * import futures.stream.BoxStream
 * import rmcp.model.ClientJsonRpcMessage
 * import rmcp.transport.streamablehttpclient.StreamableHttpClient
 * import rmcp.transport.streamablehttpclient.StreamableHttpClientTransport
 * import rmcp.transport.streamablehttpclient.StreamableHttpClientTransportConfig
 * import rmcp.transport.streamablehttpclient.StreamableHttpPostResponse
 * import ssestream.Error as SseError
 * import ssestream.Sse
 *
 * public typealias Error = MyError
 *
 * public fun doctestEntry() {
 *     open class MyHttpClient : StreamableHttpClient {
 *         public open fun clone(): MyHttpClient = MyHttpClient()
 *
 *         public open fun postMessage(uri: String, message: ClientJsonRpcMessage, sessionId: String?, authHeader: String?): Result<StreamableHttpPostResponse> {
 *             return error("unsupported")
 *         }
 *
 *         public open fun deleteSession(uri: String, sessionId: String, authHeader: String?): Result<Unit> {
 *             return error("unsupported")
 *         }
 *
 *         public open fun getStream(uri: String, sessionId: String, lastEventId: String?, authHeader: String?): Result<BoxStream<Result<Sse>>> {
 *             return error("unsupported")
 *         }
 *     }
 *     open class MyError {
 *         public open fun fmt(f: StringBuilder) {
 *             f.append("MyError")
 *         }
 *     }
 *     val transport = StreamableHttpClientTransport.withClient(MyHttpClient(), StreamableHttpClientTransportConfig.withUri("http://localhost:8000/mcp"))
 * }
 * ```
 *
 * # Feature Flags
 *
 * - `transport - streamable - http - client`: Base feature providing the generic transport infrastructure
 * - `transport - streamable - http - client - reqwest`: Includes reqwest HTTP client support with convenience methods
 */
public typealias StreamableHttpClientTransport<C> = WorkerTransport<StreamableHttpClientWorker<C, Error>>

/**
 * Creates a new transport with a custom HTTP client implementation.
 *
 * This method allows you to use any HTTP client that implements the [StreamableHttpClient] trait.
 * Use this when you want to use a custom HTTP client or when the reqwest feature is not enabled.
 *
 * # Arguments
 *
 * * `client` - Your HTTP client implementation
 * * `config` - Transport configuration including the server URI
 *
 * # Example
 *
 * ```kotlin
 * import futures.stream.BoxStream
 * import rmcp.model.ClientJsonRpcMessage
 * import rmcp.transport.streamablehttpclient.StreamableHttpClient
 * import rmcp.transport.streamablehttpclient.StreamableHttpClientTransport
 * import rmcp.transport.streamablehttpclient.StreamableHttpClientTransportConfig
 * import rmcp.transport.streamablehttpclient.StreamableHttpPostResponse
 * import ssestream.Error as SseError
 * import ssestream.Sse
 *
 * public typealias Error = MyError
 *
 * public fun doctestEntry() {
 *     // Define your custom client
 *     open class MyHttpClient : StreamableHttpClient {
 *         public open fun clone(): MyHttpClient = MyHttpClient()
 *
 *         public open fun postMessage(uri: String, message: ClientJsonRpcMessage, sessionId: String?, authHeader: String?): Result<StreamableHttpPostResponse> {
 *             return error("unsupported")
 *         }
 *
 *         public open fun deleteSession(uri: String, sessionId: String, authHeader: String?): Result<Unit> {
 *             return error("unsupported")
 *         }
 *
 *         public open fun getStream(uri: String, sessionId: String, lastEventId: String?, authHeader: String?): Result<BoxStream<Result<Sse>>> {
 *             return error("unsupported")
 *         }
 *     }
 *     open class MyError {
 *         public open fun fmt(f: StringBuilder) {
 *             f.append("MyError")
 *         }
 *     }
 *     val transport = StreamableHttpClientTransport.withClient(MyHttpClient(), StreamableHttpClientTransportConfig.withUri("http://localhost:8000/mcp"))
 * }
 * ```
 */
public fun <Error, C : StreamableHttpClient<Error>> StreamableHttpClientTransport.Companion.withClient(client: C, config: StreamableHttpClientTransportConfig): StreamableHttpClientTransport<C> {
    val worker = StreamableHttpClientWorker.new(client, config)
    return WorkerTransport.spawn(worker)
}

public open class StreamableHttpClientTransportConfig(
    public var uri: String,
    public var retryConfig: SseRetryPolicy,
    public var channelBufferCapacity: Int,
    /**
     * if true, the transport will not require a session to be established
     */
    public var allowStateless: Boolean,
    /**
     * The value to send in the authorization header
     */
    public var authHeader: String?,
) {
    public open fun clone(): StreamableHttpClientTransportConfig = StreamableHttpClientTransportConfig(uri, retryConfig, channelBufferCapacity, allowStateless, authHeader)

    /**
     * Set the authorization header to send with requests
     *
     * # Arguments
     *
     * * `value` - A bearer token without the `Bearer` prefix
     */
    public open fun authHeader(value: String): StreamableHttpClientTransportConfig {
        // set our authorization header
        this.authHeader = value
        return this
    }

    public companion object {
        public fun withUri(uri: Any): StreamableHttpClientTransportConfig = StreamableHttpClientTransportConfig.default().copy(uri = uri.into())

        public fun default(): StreamableHttpClientTransportConfig = StreamableHttpClientTransportConfig(uri = "localhost".into(), retryConfig = ExponentialBackoff.default(), channelBufferCapacity = 16, allowStateless = true, authHeader = null)
    }
}
