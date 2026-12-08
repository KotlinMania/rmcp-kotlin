// port-lint: source transport/streamable_http_server/tower.rs
package io.github.kotlinmania.rmcp.transport.streamablehttpserver.tower

import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ClientRequest
import io.github.kotlinmania.rmcp.model.Request
import io.github.kotlinmania.rmcp.model.task.Task
import io.github.kotlinmania.rmcp.service.Service
import io.github.kotlinmania.rmcp.service.serveDirectly
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rmcp.service.server.serveServer
import io.github.kotlinmania.rmcp.transport.OneshotTransport
import io.github.kotlinmania.rmcp.transport.TransportAdapterIdentity
import io.github.kotlinmania.rmcp.transport.common.httpheader.EVENT_STREAM_MIME_TYPE
import io.github.kotlinmania.rmcp.transport.common.httpheader.HEADER_LAST_EVENT_ID
import io.github.kotlinmania.rmcp.transport.common.httpheader.HEADER_SESSION_ID
import io.github.kotlinmania.rmcp.transport.common.httpheader.JSON_MIME_TYPE
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.BoxResponse
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.ServerSseMessage
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.acceptedResponse
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.expectJson
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.internalErrorResponse
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.sseStreamResponse
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.unexpectedMessageResponse
import io.github.kotlinmania.rmcp.transport.streamablehttpserver.session.SessionManager
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.time.Duration

public typealias Response = BoxResponse

public typealias Error = Nothing

public typealias Future = BoxFuture<Result<Response, Error>>

public open class StreamableHttpServerConfig(
    /**
     * The ping message duration for SSE connections.
     */
    public var sseKeepAlive: Duration?,
    /**
     * The retry interval for SSE priming events.
     */
    public var sseRetry: Duration?,
    /**
     * If true, the server will create a session for each request and keep it alive.
     * When enabled, SSE priming events are sent to enable client reconnection.
     */
    public var statefulMode: Boolean,
    /**
     * Cancellation token for the Streamable HTTP server.
     *
     * When this token is cancelled, all active sessions are terminated and
     * the server stops accepting new requests.
     */
    public var cancellationToken: CancellationToken,
) {
    public open fun clone(): StreamableHttpServerConfig = StreamableHttpServerConfig(sseKeepAlive, sseRetry, statefulMode, cancellationToken)

    public companion object {
        public fun default(): StreamableHttpServerConfig = StreamableHttpServerConfig(sseKeepAlive = Duration.fromSecs(15), sseRetry = Duration.fromSecs(3), statefulMode = true, cancellationToken = CancellationToken.new())
    }
}

/**
 * # Streamable Http Server
 *
 * ## Extract information from raw http request
 *
 * The http service will consume the request body, however the rest part will be remain and injected into [model.Extensions],
 * which you can get from [service.RequestContext].
 * ```kotlin
 * import http.request.Parts
 * import rmcp.handler.server.tool.Extension
 *
 * fun myTool(destructuredArg0: Extension<Parts>) {
 *     val parts = destructuredArg0.value
 *     info("http parts:{parts:?}")
 * }
 * ```
 */
public open class StreamableHttpService<S, M> internal constructor(
    public var config: StreamableHttpServerConfig,
    public var sessionManager: M,
    serviceFactoryCtorArg: () -> Result<S, Error>,
) {
    public var serviceFactory: () -> Result<S, Error> = serviceFactoryCtorArg
        internal set

    public open fun clone(): StreamableHttpService<S, M> = StreamableHttpService(config = this.config.clone(), sessionManager = this.sessionManager.clone(), serviceFactory = this.serviceFactory.clone())

    public open fun getService(): Result<S, Error> = (this.serviceFactory)()

    public open fun <B> handle(request: Request<B>): Response<BoxBody<Bytes, Nothing>> where B : Body {
        val method = request.method().clone()
        val allowedMethods =
            when (this.config.statefulMode) {
                true -> "GET, POST, DELETE"
                false -> "POST"
            }
        val result =
            run {
                val matchVal = Pair(method, this.config.statefulMode)
                when {
                    matchVal.first == Method.POST -> this.handlePost(request)
                    // if we're not in stateful mode, we don't support GET or DELETE because there is no session
                    matchVal.first == Method.GET && matchVal.second == true -> this.handleGet(request)
                    matchVal.first == Method.DELETE && matchVal.second == true -> this.handleDelete(request)
                    else -> {
                        // Handle other methods or return an error
                        val response = Response.builder().status(StatusCode.METHOD_NOT_ALLOWED).header(ALLOW, allowedMethods).body(Full.new(Bytes.from("Method Not Allowed")).boxed()).expect("valid response")
                        return response
                    }
                }
            }
        return when (result) { is Result.Ok<*, *> -> {
            val response1 = result.okValue()
            response1
        }; is Result.Err<*, *> -> {
            val response2 = result.errValue()
            response2
        } }
    }

    public open fun <B> handleGet(request: Request<B>): Result<BoxResponse, BoxResponse> where B : Body {
        // check accept header
        if (!request.headers().get(ACCEPT)?.let({ header -> header.toStr().ok() }).isSomeAnd({ header -> header.contains(EVENT_STREAM_MIME_TYPE) })) {
            return Result.Ok<BoxResponse, BoxResponse>(Response.builder().status(StatusCode.NOT_ACCEPTABLE).body(Full.new(Bytes.from("Not Acceptable: Client must accept text/event-stream")).boxed()).expect("valid response"))
        }
        // check session id
        val sessionId = request.headers().get(HEADER_SESSION_ID)?.let({ v -> v.toStr().ok() })?.let({ s -> s.toOwned().into() })
        val sessionId1 = sessionId ?: // unauthorized
return Result.Ok<BoxResponse, BoxResponse>(Response.builder().status(StatusCode.UNAUTHORIZED).body(Full.new(Bytes.from("Unauthorized: Session ID is required")).boxed()).expect("valid response"))
        // check if session exists
        val hasSession = when (val tryResult = this.sessionManager.hasSession(sessionId1).mapErr(internalErrorResponse("check session"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
        if (!hasSession) {
            // unauthorized
            return Result.Ok<BoxResponse, BoxResponse>(Response.builder().status(StatusCode.UNAUTHORIZED).body(Full.new(Bytes.from("Unauthorized: Session not found")).boxed()).expect("valid response"))
        }
        // check if last event id is provided
        val lastEventId = request.headers().get(HEADER_LAST_EVENT_ID)?.let({ v -> v.toStr().ok() })?.let({ s -> s.toOwned() })
        return if (lastEventId != null) {
            val lastEventId1 = lastEventId
            // check if session has this event id
            val stream = when (val tryResult = this.sessionManager.resume(sessionId1, lastEventId1).mapErr(internalErrorResponse("resume session"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
            // Resume doesn't need priming - client already has the event ID
            Result.Ok<BoxResponse, BoxResponse>(sseStreamResponse(stream, this.config.sseKeepAlive, this.config.cancellationToken.childToken()))
        } else {
            // create standalone stream
            val stream1 = when (val tryResult = this.sessionManager.createStandaloneStream(sessionId1).mapErr(internalErrorResponse("create standalone stream"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
            // Prepend priming event if sseRetry configured
            val stream2 =
                when (val matchVal = this.config.sseRetry) {
                    null -> {
                        stream1.rightStream()
                    }
                    else -> {
                        val retry = matchVal
                        val priming = ServerSseMessage(eventId = "0".into(), message = null, retry = retry)
                        listOf(priming).chain(stream1).leftStream()
                    }
                }
            Result.Ok<BoxResponse, BoxResponse>(sseStreamResponse(stream2, this.config.sseKeepAlive, this.config.cancellationToken.childToken()))
        }
    }

    public open fun <B> handlePost(request: Request<B>): Result<BoxResponse, BoxResponse> where B : Body {
        // check accept header
        if (!request.headers().get(ACCEPT)?.let({ header -> header.toStr().ok() }).isSomeAnd({ header ->
            header.contains(JSON_MIME_TYPE) && header.contains(EVENT_STREAM_MIME_TYPE)
        })) {
            return Result.Ok<BoxResponse, BoxResponse>(Response.builder().status(StatusCode.NOT_ACCEPTABLE).body(Full.new(Bytes.from("Not Acceptable: Client must accept both application/json and text/event-stream")).boxed()).expect("valid response"))
        }
        // check content type
        if (!request.headers().get(CONTENT_TYPE)?.let({ header -> header.toStr().ok() }).isSomeAnd({ header -> header.startsWith(JSON_MIME_TYPE) })) {
            return Result.Ok<BoxResponse, BoxResponse>(Response.builder().status(StatusCode.UNSUPPORTED_MEDIA_TYPE).body(Full.new(Bytes.from("Unsupported Media Type: Content-Type must be application/json")).boxed()).expect("valid response"))
        }
        // json deserialize request body
        val (part, body) = request.intoParts()
        var message1 =
            run {
                val matchVal = expectJson(body)
                when (matchVal) { is Result.Ok<*, *> -> {
                    val message = matchVal.okValue()
                    message
                }; is Result.Err<*, *> -> {
                    val response = matchVal.errValue()
                    return Result.Ok<BoxResponse, BoxResponse>(response)
                } }
            }
        return if (this.config.statefulMode) {
            // do we have a session id?
            val sessionId = part.headers.get(HEADER_SESSION_ID)?.let({ v -> v.toStr().ok() })
            if (sessionId != null) {
                val sessionId1 = sessionId
                val sessionId2 = sessionId1.toOwned().into()
                val hasSession = when (val tryResult = this.sessionManager.hasSession(sessionId2).mapErr(internalErrorResponse("check session"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
                if (!hasSession) {
                    // unauthorized
                    return Result.Ok<BoxResponse, BoxResponse>(Response.builder().status(StatusCode.UNAUTHORIZED).body(Full.new(Bytes.from("Unauthorized: Session not found")).boxed()).expect("valid response"))
                }
                // inject request part to extensions
                when (message1) {
                    is ClientJsonRpcMessage.Request -> {
                        val (req) = message1
                        req.request.extensionsMut().insert(part)
                    }
                    is ClientJsonRpcMessage.Notification -> {
                        val (not) = message1
                        not.notification.extensionsMut().insert(part)
                    }
                    else -> {
                        // skip
                    }
                }
                when (message1) {
                    is ClientJsonRpcMessage.Request -> {
                        val stream = when (val tryResult = this.sessionManager.createStream(sessionId2, message1).mapErr(internalErrorResponse("get session"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
                        // Prepend priming event if sseRetry configured
                        val stream1 =
                            when (val matchVal1 = this.config.sseRetry) {
                                null -> {
                                    stream.rightStream()
                                }
                                else -> {
                                    val retry = matchVal1
                                    val priming = ServerSseMessage(eventId = "0".into(), message = null, retry = retry)
                                    listOf(priming).chain(stream).leftStream()
                                }
                            }
                        Result.Ok<BoxResponse, BoxResponse>(sseStreamResponse(stream1, this.config.sseKeepAlive, this.config.cancellationToken.childToken()))
                    }
                    is ClientJsonRpcMessage.Notification -> {
                        // handle notification
                        when (val tryResult = this.sessionManager.acceptMessage(sessionId2, message1).mapErr(internalErrorResponse("accept message"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
                        Result.Ok<BoxResponse, BoxResponse>(acceptedResponse())
                    }
                    is ClientJsonRpcMessage.Response<*, *, *> -> {
                        when (val tryResult = this.sessionManager.acceptMessage(sessionId2, message1).mapErr(internalErrorResponse("accept message"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
                        Result.Ok<BoxResponse, BoxResponse>(acceptedResponse())
                    }
                    is ClientJsonRpcMessage.Error -> {
                        when (val tryResult = this.sessionManager.acceptMessage(sessionId2, message1).mapErr(internalErrorResponse("accept message"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
                        Result.Ok<BoxResponse, BoxResponse>(acceptedResponse())
                    }
                }
            } else {
                val (sessionId3, transport) = when (val tryResult = this.sessionManager.createSession().mapErr(internalErrorResponse("create session"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
                if (message1 is ClientJsonRpcMessage.Request) {
                    val (req1) = message1
                    if (!when (val matchVal2 = req1.request) {
                        is ClientRequest.InitializeRequest -> true
                        else -> false
                    }) {
                        return Result.Err<BoxResponse, BoxResponse>(unexpectedMessageResponse("initialize request"))
                    }
                    // inject request part to extensions
                    req1.request.extensionsMut().insert(part)
                } else {
                    return Result.Err<BoxResponse, BoxResponse>(unexpectedMessageResponse("initialize request"))
                }
                val service = when (val tryResult = this.getService().mapErr(internalErrorResponse("get service"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
                // spawn a task to serve the session
                spawn(run {
                    val sessionManager = this.sessionManager.clone()
                    val sessionId4 = sessionId3.clone()
                    run {
                        val service1 = serveServer<S, Transport, TransportAdapterIdentity>(service, transport)
                        when (service1) { is Result.Ok<*, *> -> {
                            val service2 = service1.okValue()
                            // on service created
                            service2.waiting()
                        }; is Result.Err<*, *> -> {
                            val e = service1.errValue()
                            error("Failed to create service: {e}")
                        } }
                        sessionManager.closeSession(sessionId4).inspectErr({ e1 ->
                            error("Failed to close session {session_id}: {e}")
                        })
                    }
                })
                // get initialize response
                val response1 = when (val tryResult = this.sessionManager.initializeSession(sessionId3, message1).mapErr(internalErrorResponse("create stream"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
                val stream2 = listOf(ServerSseMessage(eventId = null, message = response1, retry = null))
                // Prepend priming event if sseRetry configured
                val stream3 =
                    when (val matchVal3 = this.config.sseRetry) {
                        null -> {
                            stream2.rightStream()
                        }
                        else -> {
                            val retry1 = matchVal3
                            val priming1 = ServerSseMessage(eventId = "0".into(), message = null, retry = retry1)
                            listOf(priming1).chain(stream2).leftStream()
                        }
                    }
                val response2 = sseStreamResponse(stream3, this.config.sseKeepAlive, this.config.cancellationToken.childToken())
                response2.headersMut().insert(HEADER_SESSION_ID, when (val tryResult = sessionId3.parse().mapErr(internalErrorResponse("create session id header"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) })
                Result.Ok<BoxResponse, BoxResponse>(response2)
            }
        } else {
            val service3 = when (val tryResult = this.getService().mapErr(internalErrorResponse("get service"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
            when (message1) {
                is ClientJsonRpcMessage.Request -> {
                    val (request1) = message1
                    request1.request.extensionsMut().insert(part)
                    val (transport1, receiver) = OneshotTransport.new(ClientJsonRpcMessage.Request(request1))
                    val service4 = serveDirectly(service3, transport1, null)
                    spawn(run {
                        // on service created
                        service4.waiting()
                    })
                    // Stateless mode: no priming (no session to resume)
                    val stream4 =
                        ReceiverStream.new(receiver).map({ message2 ->
                            info(message2)
                            ServerSseMessage(eventId = null, message = message2, retry = null)
                        })
                    Result.Ok<BoxResponse, BoxResponse>(sseStreamResponse(stream4, this.config.sseKeepAlive, this.config.cancellationToken.childToken()))
                }
                is ClientJsonRpcMessage.Notification -> {
                    // ignore
                    Result.Ok<BoxResponse, BoxResponse>(acceptedResponse())
                }
                is ClientJsonRpcMessage.Response<*, *, *> -> Result.Ok<BoxResponse, BoxResponse>(acceptedResponse())
                is ClientJsonRpcMessage.Error -> Result.Ok<BoxResponse, BoxResponse>(acceptedResponse())
            }
        }
    }

    public open fun <B> handleDelete(request: Request<B>): Result<BoxResponse, BoxResponse> where B : Body {
        // check session id
        val sessionId = request.headers().get(HEADER_SESSION_ID)?.let({ v -> v.toStr().ok() })?.let({ s -> s.toOwned().into() })
        val sessionId1 = sessionId ?: // unauthorized
return Result.Ok<BoxResponse, BoxResponse>(Response.builder().status(StatusCode.UNAUTHORIZED).body(Full.new(Bytes.from("Unauthorized: Session ID is required")).boxed()).expect("valid response"))
        // close session
        when (val tryResult = this.sessionManager.closeSession(sessionId1).mapErr(internalErrorResponse("close session"))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxResponse, BoxResponse>(tryResult.errValue()) }
        return Result.Ok<BoxResponse, BoxResponse>(acceptedResponse())
    }

    public companion object {
        public operator fun <S, M> invoke(
            config: StreamableHttpServerConfig,
            sessionManager: M,
            serviceFactory: () -> Result<S, Error>,
        ): StreamableHttpService<S, M> = StreamableHttpService<S, M>(
            config = config,
            sessionManager = sessionManager,
            serviceFactoryCtorArg = serviceFactory,
        )

        public fun <Error, Transport, S, M> new(serviceFactory: () -> Result<S, Error>, sessionManager: M, config: StreamableHttpServerConfig): StreamableHttpService<S, M> where S : Service<RoleServer>, M : SessionManager<Error, Transport> = StreamableHttpService(config = config, sessionManager = sessionManager, serviceFactory = serviceFactory)
    }
}

public fun <Error, Transport, RequestBody, S, M> StreamableHttpService<S, M>.call(req: Request<RequestBody>): BoxFuture<Result<BoxResponse, Nothing>> where RequestBody : Body, S : Service<RoleServer>, M : SessionManager<Error, Transport> {
    val service = this.clone()
    return Box.pin(run {
        val response = service.handle(req)
        Result.Ok(response)
    })
}

public fun <Error, Transport, RequestBody, S, M> StreamableHttpService<S, M>.pollReady(cx: Context): Poll<Result<Unit, Nothing>> where RequestBody : Body, S : Service<RoleServer>, M : SessionManager<Error, Transport> = Task.Poll.Ready(Result.Ok(Unit))
