// port-lint: source transport/streamable_http_server/session/local.rs
package io.github.kotlinmania.rmcp.transport.streamablehttpserver.session.local

import io.github.kotlinmania.rmcp.error.Error
import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ClientNotification
import io.github.kotlinmania.rmcp.model.ClientRequest
import io.github.kotlinmania.rmcp.model.JsonRpcMessage
import io.github.kotlinmania.rmcp.model.JsonRpcNotification
import io.github.kotlinmania.rmcp.model.JsonRpcRequest
import io.github.kotlinmania.rmcp.model.Notification
import io.github.kotlinmania.rmcp.model.ProgressToken
import io.github.kotlinmania.rmcp.model.RequestId
import io.github.kotlinmania.rmcp.model.ServerJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ServerNotification
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.ServerSseMessage
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.SessionId
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.sessionId
import io.github.kotlinmania.rmcp.transport.streamablehttpserver.session.SessionManager
import io.github.kotlinmania.rmcp.transport.worker.Worker
import io.github.kotlinmania.rmcp.transport.worker.WorkerConfig
import io.github.kotlinmania.rmcp.transport.worker.WorkerContext
import io.github.kotlinmania.rmcp.transport.worker.WorkerQuitReason
import io.github.kotlinmania.rmcp.transport.worker.WorkerSendRequest
import io.github.kotlinmania.rmcp.transport.worker.WorkerTransport
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.num.error.ParseIntError
import io.github.kotlinmania.rustlang.core.num.saturatingSub
import io.github.kotlinmania.rustlang.core.num.wrappingAdd
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.core.time.Duration

public typealias Transport = WorkerTransport<LocalSessionWorker>

public typealias Role = RoleServer

public open class LocalSessionManager internal constructor(
    sessionsCtorArg: RwLock<MutableMap<SessionId, LocalSessionHandle>>,
    public var sessionConfig: SessionConfig,
) : SessionManager<LocalSessionManagerError, WorkerTransport<LocalSessionWorker>> {
    public var sessions: RwLock<MutableMap<SessionId, LocalSessionHandle>> = sessionsCtorArg
        internal set

    public override fun createSession(): Result<Pair<SessionId, WorkerTransport<LocalSessionWorker>>, LocalSessionManagerError> {
        val id = sessionId()
        val (handle, worker) = createLocalSession(id.clone(), this.sessionConfig.clone())
        this.sessions.write().insert(id.clone(), handle)
        return Result.Ok<Pair<SessionId, WorkerTransport<LocalSessionWorker>>, LocalSessionManagerError>(Pair(id, WorkerTransport.spawn(worker)))
    }

    public override fun initializeSession(id: SessionId, message: ClientJsonRpcMessage): Result<ServerJsonRpcMessage, LocalSessionManagerError> {
        val sessions = this.sessions.read()
        val handle = when (val tryResult = run { val optRecv0 = sessions.get(id); val optErr0 = LocalSessionManagerError.SessionNotFound(id.clone()); if (optRecv0 != null) Result.Ok<ServerJsonRpcMessage, LocalSessionManagerError>(optRecv0) else Result.Err<ServerJsonRpcMessage, LocalSessionManagerError>(optErr0) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ServerJsonRpcMessage, LocalSessionManagerError>(tryResult.errValue()) }
        val response = when (val tryResult = handle.initialize(message)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ServerJsonRpcMessage, LocalSessionManagerError>(tryResult.errValue()) }
        return Result.Ok<ServerJsonRpcMessage, LocalSessionManagerError>(response)
    }

    public override fun closeSession(id: SessionId): Result<Unit, LocalSessionManagerError> {
        val sessions = this.sessions.write()
        when (val matchVal = sessions.remove(id)) {
            null -> {}
            else -> {
                val handle = matchVal
                when (val tryResult = handle.close()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, LocalSessionManagerError>(tryResult.errValue()) }
            }
        }
        return Result.Ok<Unit, LocalSessionManagerError>(Unit)
    }

    public override fun hasSession(id: SessionId): Result<Boolean, LocalSessionManagerError> {
        val sessions = this.sessions.read()
        return Result.Ok<Boolean, LocalSessionManagerError>(sessions.containsKey(id))
    }

    public override fun createStream(id: SessionId, message: ClientJsonRpcMessage): Result<Stream<ServerSseMessage>, LocalSessionManagerError> {
        val sessions = this.sessions.read()
        val handle = when (val tryResult = run { val optRecv1 = sessions.get(id); val optErr1 = LocalSessionManagerError.SessionNotFound(id.clone()); if (optRecv1 != null) Result.Ok<Stream<ServerSseMessage>, LocalSessionManagerError>(optRecv1) else Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(optErr1) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(tryResult.errValue()) }
        val receiver = when (val tryResult = handle.establishRequestWiseChannel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(tryResult.errValue()) }
        when (val tryResult = handle.pushMessage(message, receiver.httpRequestId)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(tryResult.errValue()) }
        return Result.Ok<Stream<ServerSseMessage>, LocalSessionManagerError>(ReceiverStream.new(receiver.inner))
    }

    public override fun createStandaloneStream(id: SessionId): Result<Stream<ServerSseMessage>, LocalSessionManagerError> {
        val sessions = this.sessions.read()
        val handle = when (val tryResult = run { val optRecv2 = sessions.get(id); val optErr2 = LocalSessionManagerError.SessionNotFound(id.clone()); if (optRecv2 != null) Result.Ok<Stream<ServerSseMessage>, LocalSessionManagerError>(optRecv2) else Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(optErr2) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(tryResult.errValue()) }
        val receiver = when (val tryResult = handle.establishCommonChannel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(tryResult.errValue()) }
        return Result.Ok<Stream<ServerSseMessage>, LocalSessionManagerError>(ReceiverStream.new(receiver.inner))
    }

    public override fun resume(id: SessionId, lastEventId: String): Result<Stream<ServerSseMessage>, LocalSessionManagerError> {
        val sessions = this.sessions.read()
        val handle = when (val tryResult = run { val optRecv3 = sessions.get(id); val optErr3 = LocalSessionManagerError.SessionNotFound(id.clone()); if (optRecv3 != null) Result.Ok<Stream<ServerSseMessage>, LocalSessionManagerError>(optRecv3) else Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(optErr3) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(tryResult.errValue()) }
        val receiver = when (val tryResult = handle.resume(when (val tryResult = lastEventId.parse()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(tryResult.errValue()) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Stream<ServerSseMessage>, LocalSessionManagerError>(tryResult.errValue()) }
        return Result.Ok<Stream<ServerSseMessage>, LocalSessionManagerError>(ReceiverStream.new(receiver.inner))
    }

    public override fun acceptMessage(id: SessionId, message: ClientJsonRpcMessage): Result<Unit, LocalSessionManagerError> {
        val sessions = this.sessions.read()
        val handle = when (val tryResult = run { val optRecv4 = sessions.get(id); val optErr4 = LocalSessionManagerError.SessionNotFound(id.clone()); if (optRecv4 != null) Result.Ok<Unit, LocalSessionManagerError>(optRecv4) else Result.Err<Unit, LocalSessionManagerError>(optErr4) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, LocalSessionManagerError>(tryResult.errValue()) }
        when (val tryResult = handle.pushMessage(message, null)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, LocalSessionManagerError>(tryResult.errValue()) }
        return Result.Ok<Unit, LocalSessionManagerError>(Unit)
    }

    public companion object {
        public operator fun invoke(
            sessions: RwLock<MutableMap<SessionId, LocalSessionHandle>>,
            sessionConfig: SessionConfig,
        ): LocalSessionManager = LocalSessionManager(
            sessionsCtorArg = sessions,
            sessionConfig = sessionConfig,
        )
    }
}

public sealed class LocalSessionManagerError {
    public data class SessionNotFound(public var value: SessionId) : LocalSessionManagerError()
    public data class SessionError(public var value: io.github.kotlinmania.rmcp.transport.streamablehttpserver.session.local.SessionError) : LocalSessionManagerError()
    public data class InvalidEventId(public var value: EventIdParseError) : LocalSessionManagerError()
}

/**
 * `<index> / requestId>`
 */
public open class EventId(
    public var httpRequestId: HttpRequestId?,
    public var index: Int,
) : FromStr<EventIdParseError> {
    public open fun clone(): EventId = EventId(httpRequestId, index)

    public open fun fmt(f: StringBuilder) {
        f.append("${this.index}")
        when (val matchVal = this.httpRequestId) {
            null -> f.append("")
            else -> {
                val httpRequestId = matchVal
                f.append("/$httpRequestId")
            }
        }
    }

    public companion object {
        public fun fromStr(s: String): Result<EventId, EventIdParseError> {
            return when (val matchVal = s.let { s -> val d = "/"; val idx = s.indexOf(d); if (idx < 0) null else Pair(s.substring(0, idx), s.substring(idx + d.length)) }) {
                null -> {
                    val index = when (val tryResult = Int.fromStr(s).mapErr({ EventIdParseError.InvalidIndex(it) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<EventId, EventIdParseError>(tryResult.errValue()) }
                    Result.Ok<EventId, EventIdParseError>(EventId(httpRequestId = null, index = index))
                }
                else -> {
                    val index1 = matchVal.first
                    val requestId = matchVal.second
                    val index2 = when (val tryResult = Int.fromStr(index1).mapErr({ EventIdParseError.InvalidIndex(it) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<EventId, EventIdParseError>(tryResult.errValue()) }
                    val requestId1 = when (val tryResult = ULong.fromStr(requestId).mapErr({ EventIdParseError.InvalidIndex(it) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<EventId, EventIdParseError>(tryResult.errValue()) }
                    Result.Ok<EventId, EventIdParseError>(EventId(httpRequestId = requestId1, index = index2))
                }
            }
        }
    }
}

public sealed class EventIdParseError {
    public data class InvalidIndex(public var value: ParseIntError) : EventIdParseError()
    public data class InvalidNumericRequestId(public var value: ParseIntError) : EventIdParseError()
    public data object InvalidRequestIdType : EventIdParseError()
    public data object MissingRequestId : EventIdParseError()
}

public open class CachedTx internal constructor(
    txCtorArg: Sender<ServerSseMessage>,
    cacheCtorArg: VecDeque<ServerSseMessage, Global>,
    public var httpRequestId: HttpRequestId?,
    public var capacity: Int,
) {
    public var tx: Sender<ServerSseMessage> = txCtorArg
        internal set

    public var cache: VecDeque<ServerSseMessage, Global> = cacheCtorArg
        internal set

    public open fun nextEventId(): EventId {
        val index =
            this.cache.back().mapOr(0, { m ->
                m.eventId.asDeref().unwrapOrDefault().parse<EventId>().expect("valid event id").index + 1
            })
        return EventId(httpRequestId = this.httpRequestId, index = index)
    }

    public open fun send(message: ServerJsonRpcMessage) {
        val eventId = this.nextEventId()
        val message1 = ServerSseMessage(eventId = eventId.toString(), message = message, retry = null)
        this.cacheAndSend(message1)
    }

    public open fun sendPriming(retry: Duration) {
        val eventId = this.nextEventId()
        val message = ServerSseMessage(eventId = eventId.toString(), message = null, retry = retry)
        this.cacheAndSend(message)
    }

    public open fun cacheAndSend(message: ServerSseMessage) {
        if (this.cache.len() >= this.capacity) {
            this.cache.removeFirstOrNull()
            this.cache.addLast(message.clone())
        } else {
            this.cache.addLast(message.clone())
        }
        this.tx.send(message).inspectErr({ e ->
            val eventId = e.first.eventId
            trace(eventId, "trying to send message in a closed session")
        })
    }

    public open fun sync(index: Int): Result<Unit, SessionError> {
        val front = this.cache.front() ?: return Result.Ok<Unit, SessionError>(Unit)
        val frontEventId = when (val tryResult = front.eventId.asDeref().unwrapOrDefault().parse<EventId>()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
        val syncIndex = index.saturatingSub(frontEventId.index)
        if (syncIndex > this.cache.len()) {
            // invalid index
            return Result.Err<Unit, SessionError>(SessionError.InvalidEventId)
        }
        for (message in this.cache.iter().skip(syncIndex)) {
            val sendResult = this.tx.send(message.clone())
            if (sendResult.isErr()) {
                val eventId: EventId = when (val tryResult = message.eventId.asDeref().unwrapOrDefault().parse(EventId::parse)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
                return Result.Err<Unit, SessionError>(SessionError.ChannelClosed(eventId.index.toULong()))
            }
        }
        return Result.Ok<Unit, SessionError>(Unit)
    }

    public companion object {
        public operator fun invoke(
            tx: Sender<ServerSseMessage>,
            cache: VecDeque<ServerSseMessage, Global>,
            httpRequestId: HttpRequestId?,
            capacity: Int,
        ): CachedTx = CachedTx(
            txCtorArg = tx,
            cacheCtorArg = cache,
            httpRequestId = httpRequestId,
            capacity = capacity,
        )

        public fun new(tx: Sender<ServerSseMessage>, httpRequestId: HttpRequestId?): CachedTx = CachedTx(cache = VecDeque.withCapacity(tx.capacity()), capacity = tx.capacity(), tx = tx, httpRequestId = httpRequestId)

        public fun newCommon(tx: Sender<ServerSseMessage>): CachedTx = CachedTx.new(tx, null)
    }
}

public open class HttpRequestWise(
    public var resources: MutableSet<ResourceKey>,
    public var tx: CachedTx,
) {
    public companion object
}

public typealias HttpRequestId = ULong

public sealed class ResourceKey {
    public data class McpRequestId(public var value: RequestId) : ResourceKey()
    public data class ProgressToken(public var value: io.github.kotlinmania.rmcp.model.ProgressToken) : ResourceKey()

    public fun rustEquals(other: ResourceKey): Boolean = this == other
}

public open class LocalSessionWorker internal constructor(
    public var id: SessionId,
    public var nextHttpRequestId: HttpRequestId,
    public var txRouter: MutableMap<HttpRequestId, HttpRequestWise>,
    public var resourceRouter: MutableMap<ResourceKey, HttpRequestId>,
    public var common: CachedTx,
    eventRxCtorArg: Receiver<SessionEvent>,
    public var sessionConfig: SessionConfig,
) : Worker<LocalSessionWorker, LocalSessionWorkerError, RoleServer> {
    public var eventRx: Receiver<SessionEvent> = eventRxCtorArg
        internal set

    public open fun id(): SessionId = this.id

    public open fun unregisterResource(resource: ResourceKey) {
        when (val matchVal = this.resourceRouter.remove(resource)) {
            null -> {}
            else -> {
                val httpRequestId = matchVal
                trace(resource, httpRequestId, "unregister resource")
                when (val matchVal1 = this.txRouter.get(httpRequestId)) {
                    null -> {
                        warn(httpRequestId, "http request wise channel not found")
                    }
                    else -> {
                        val channel = matchVal1
                        // It's okey to do so, since we don't handle batch json rpc request anymore
                        // and this can be refactored after the batch request is removed in the coming version.
                        if (channel.resources.isEmpty() ||
                            when (resource) {
                                is ResourceKey.McpRequestId -> true
                                else -> false
                            }) {
                            debug(httpRequestId, "close http request wise channel")
                            when (val matchVal2 = this.txRouter.remove(httpRequestId)) {
                                null -> {}
                                else -> {
                                    val channel1 = matchVal2
                                    for (resource1 in channel1.resources) {
                                        this.resourceRouter.remove(resource1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public open fun registerResource(resource: ResourceKey, httpRequestId: HttpRequestId) {
        trace(resource, httpRequestId, "register resource")
        when (val matchVal = this.txRouter.get(httpRequestId)) {
            null -> {}
            else -> {
                val channel = matchVal
                channel.resources.add(resource.clone())
                this.resourceRouter.put(resource, httpRequestId)
            }
        }
    }

    public open fun registerRequest(request: JsonRpcRequest<ClientRequest>, httpRequestId: HttpRequestId) {
        this.registerResource(ResourceKey.McpRequestId(request.id.clone()), httpRequestId)
        when (val matchVal = request.request.getMeta().getProgressToken()) {
            null -> {}
            else -> {
                val progressToken = matchVal
                this.registerResource(ResourceKey.ProgressToken(progressToken.clone()), httpRequestId)
            }
        }
    }

    public open fun catchCancellationNotification(notification: JsonRpcNotification<ClientNotification>) {
        when (val matchVal = notification.notification) {
            is ClientNotification.CancelledNotification -> {
                val (n) = matchVal
                val requestId = n.params.requestId.clone()
                val resource = ResourceKey.McpRequestId(requestId)
                this.unregisterResource(resource)
            }
            else -> {}
        }
    }

    public open fun nextHttpRequestId(): HttpRequestId {
        val id = this.nextHttpRequestId
        this.nextHttpRequestId = this.nextHttpRequestId.wrappingAdd(1uL)
        return id
    }

    public open fun establishRequestWiseChannel(): Result<StreamableHttpMessageReceiver, SessionError> {
        val httpRequestId = this.nextHttpRequestId()
        val (tx, rx) = channel(this.sessionConfig.channelCapacity)
        this.txRouter.put(httpRequestId, HttpRequestWise(resources = Default.default(), tx = CachedTx.new(tx, httpRequestId)))
        debug(httpRequestId, "establish new request wise channel")
        return Result.Ok<StreamableHttpMessageReceiver, SessionError>(StreamableHttpMessageReceiver(httpRequestId = httpRequestId, inner = rx))
    }

    public open fun resolveOutboundChannel(message: ServerJsonRpcMessage): OutboundChannel =
        when {
            message is ServerJsonRpcMessage.Request -> OutboundChannel.Common
            message is ServerJsonRpcMessage.Notification && message.value.notification is ServerNotification.ProgressNotification -> {
                val progressToken = (message.value.notification as ServerNotification.ProgressNotification).value.params.progressToken
                val id = this.resourceRouter.get(ResourceKey.ProgressToken(progressToken.clone()))
                if (id != null) {
                    val id1 = id
                    OutboundChannel.RequestWise(id = id1, close = false)
                } else {
                    OutboundChannel.Common
                }
            }
            message is ServerJsonRpcMessage.Notification && message.value.notification is ServerNotification.CancelledNotification -> {
                val requestId = (message.value.notification as ServerNotification.CancelledNotification).value.params.requestId
                when (val matchVal = this.resourceRouter.get(ResourceKey.McpRequestId(requestId.clone()))) {
                    null -> {
                        OutboundChannel.Common
                    }
                    else -> {
                        val id2 = matchVal
                        OutboundChannel.RequestWise(id = id2, close = false)
                    }
                }
            }
            message is ServerJsonRpcMessage.Notification -> OutboundChannel.Common
            message is ServerJsonRpcMessage.Response<*, *, *> -> {
                val (jsonRpcResponse) = message
                when (val matchVal1 = this.resourceRouter.get(ResourceKey.McpRequestId(jsonRpcResponse.id.clone()))) {
                    null -> {
                        OutboundChannel.Common
                    }
                    else -> {
                        val id3 = matchVal1
                        OutboundChannel.RequestWise(id = id3, close = false)
                    }
                }
            }
            else -> {
                val (jsonRpcError) = message as ServerJsonRpcMessage.Error
                when (val matchVal2 = this.resourceRouter.get(ResourceKey.McpRequestId(jsonRpcError.id.clone()))) {
                    null -> {
                        OutboundChannel.Common
                    }
                    else -> {
                        val id4 = matchVal2
                        OutboundChannel.RequestWise(id = id4, close = false)
                    }
                }
            }
        }

    public open fun handleServerMessage(message: ServerJsonRpcMessage): Result<Unit, SessionError> {
        val outboundChannel = this.resolveOutboundChannel(message)
        when (outboundChannel) {
            is OutboundChannel.RequestWise -> {
                val id = outboundChannel.id
                val close = outboundChannel.close
                when (val matchVal = this.txRouter.get(id)) {
                    null -> {
                        return Result.Err<Unit, SessionError>(SessionError.ChannelClosed(id))
                    }
                    else -> {
                        val requestWise = matchVal
                        requestWise.tx.send(message)
                        if (close) {
                            this.txRouter.remove(id)
                        }
                    }
                }
            }
            OutboundChannel.Common -> this.common.send(message)
        }
        return Result.Ok<Unit, SessionError>(Unit)
    }

    public open fun resume(lastEventId: EventId): Result<StreamableHttpMessageReceiver, SessionError> {
        return when (val matchVal = lastEventId.httpRequestId) {
            null -> {
                val channel = channel(this.sessionConfig.channelCapacity)
                val (tx, rx) = channel
                this.common.tx = tx
                val index = lastEventId.index
                // sync messages after index
                when (val tryResult = this.common.sync(index)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpMessageReceiver, SessionError>(tryResult.errValue()) }
                Result.Ok<StreamableHttpMessageReceiver, SessionError>(StreamableHttpMessageReceiver(httpRequestId = null, inner = rx))
            }
            else -> {
                val httpRequestId = matchVal
                val requestWise = when (val tryResult = run { val optRecv5 = this.txRouter.get(httpRequestId); val optErr5 = SessionError.ChannelClosed(httpRequestId); if (optRecv5 != null) Result.Ok<HttpRequestWise, SessionError>(optRecv5) else Result.Err<HttpRequestWise, SessionError>(optErr5) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpMessageReceiver, SessionError>(tryResult.errValue()) }
                val channel1 = channel(this.sessionConfig.channelCapacity)
                val (tx1, rx1) = channel1
                requestWise.tx.tx = tx1
                val index1 = lastEventId.index
                // sync messages after index
                when (val tryResult = requestWise.tx.sync(index1)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpMessageReceiver, SessionError>(tryResult.errValue()) }
                Result.Ok<StreamableHttpMessageReceiver, SessionError>(StreamableHttpMessageReceiver(httpRequestId = httpRequestId, inner = rx1))
            }
        }
    }

    public open fun closeSseStream(httpRequestId: HttpRequestId?, retryInterval: Duration?): Result<Unit, SessionError> {
        return when (httpRequestId) {
            // Close the standalone (common) stream
            null -> {
                // Send priming event if retry interval is specified
                if (retryInterval != null) {
                    val interval = retryInterval
                    this.common.sendPriming(interval)
                }
                // Close the stream by dropping the sender
                val (tx, rx) = channel(1)
                this.common.tx = tx
                debug("closed standalone SSE stream for server-initiated disconnection")
                Result.Ok<Unit, SessionError>(Unit)
            }
            // Close a request-wise stream
            else -> {
                val id = httpRequestId
                val requestWise = when (val tryResult = run { val optRecv6 = this.txRouter.get(id); val optErr6 = SessionError.ChannelClosed(id); if (optRecv6 != null) Result.Ok<HttpRequestWise, SessionError>(optRecv6) else Result.Err<HttpRequestWise, SessionError>(optErr6) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
                // Send priming event if retry interval is specified
                if (retryInterval != null) {
                    val interval1 = retryInterval
                    requestWise.tx.sendPriming(interval1)
                }
                // Close the stream by dropping the sender
                val (tx1, rx1) = channel(1)
                requestWise.tx.tx = tx1
                debug(httpRequestId = id, "closed SSE stream for server-initiated disconnection")
                Result.Ok<Unit, SessionError>(Unit)
            }
        }
    }

    public override fun config(): WorkerConfig = WorkerConfig(name = "streamable-http-session-${this.id}", channelBufferCapacity = this.sessionConfig.channelCapacity)

    public override fun run(context: WorkerContext<LocalSessionWorker>): Result<Unit, WorkerQuitReason<LocalSessionWorkerError>> {
        sealed class InnerEvent {
            public data class FromHttpService(public var value: SessionEvent) : InnerEvent()
            public data class FromHandler(public var value: WorkerSendRequest<LocalSessionWorker>) : InnerEvent()
        }
        // waiting for initialize request
        val evt =
            when (val tryResult = this.eventRx.recv().okOrElse({
                WorkerQuitReason.Fatal(LocalSessionWorkerError.TransportTerminated, "get initialize request")
            })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<LocalSessionWorkerError>>(tryResult.errValue()) }
        val (request, responder) = evt ?: return Result.Err<Unit, WorkerQuitReason<LocalSessionWorkerError>>(WorkerQuitReason.Fatal(LocalSessionWorkerError.UnexpectedEvent(evt), "get initialize request"))
        when (val tryResult = context.sendToHandler(request)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<LocalSessionWorkerError>>(tryResult.errValue()) }
        val sendInitializeResponse = when (val tryResult = context.recvFromHandler()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<LocalSessionWorkerError>>(tryResult.errValue()) }
        when (val tryResult = responder.send(Result.Ok<Unit, WorkerQuitReason<LocalSessionWorkerError>>(sendInitializeResponse.message)).mapErr({
            WorkerQuitReason.Fatal(LocalSessionWorkerError.FailToSendInitializeRequest(SessionError.SessionServiceTerminated), "send initialize response")
        })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<LocalSessionWorkerError>>(tryResult.errValue()) }
        when (val tryResult = sendInitializeResponse.responder.send(Result.Ok<Unit, WorkerQuitReason<LocalSessionWorkerError>>(Unit)).mapErr({ WorkerQuitReason.HandlerTerminated() })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<LocalSessionWorkerError>>(tryResult.errValue()) }
        val ct = context.cancellationToken.clone()
        val keepAlive = (this.sessionConfig.keepAlive ?: Duration.MAX)
        while (true) {
            val keepAliveTimeout = sleep(keepAlive)
            val event = select(event, this, eventRx, recv, Some, event, event, InnerEvent, FromHttpService, event, Err, WorkerQuitReason, fatal, LocalSessionWorkerError, TransportTerminated, "waiting next session event", fromHandler, context, recvFromHandler, InnerEvent, FromHandler, fromHandler, ct, cancelled, Err, WorkerQuitReason, Cancelled, keepAliveTimeout, Err, WorkerQuitReason, fatal, LocalSessionWorkerError, KeepAliveTimeout, keepAlive, "poll next session event")
            when {
                event is InnerEvent.FromHandler -> {
                    val message = event.value.message
                    val responder1 = event.value.responder
                    // catch response
                    val toUnregister =
                        when (message) {
                            is JsonRpcMessage.Response<*, *, *> -> {
                                val (jsonRpcResponse) = message
                                val requestId = jsonRpcResponse.id.clone()
                                ResourceKey.McpRequestId(requestId)
                            }
                            is JsonRpcMessage.Error<*, *, *> -> {
                                val (jsonRpcError) = message
                                val requestId1 = jsonRpcError.id.clone()
                                ResourceKey.McpRequestId(requestId1)
                            }
                            else -> {
                                null
                                // no need to unregister resource
                            }
                        }
                    val handleResult = this.handleServerMessage(message).mapErr({ LocalSessionWorkerError.FailToHandleMessage(it) })
                    responder1.send(handleResult).inspectErr({ error ->
                        warn(error, "failed to send message to http service handler")
                    })
                    if (toUnregister != null) {
                        val toUnregister1 = toUnregister
                        this.unregisterResource(toUnregister1)
                    }
                }
                event is InnerEvent.FromHttpService && event.value is SessionEvent.ClientMessage -> {
                    val jsonRpcMessage = (event.value as SessionEvent.ClientMessage).message
                    val httpRequestId = (event.value as SessionEvent.ClientMessage).httpRequestId
                    when (jsonRpcMessage) {
                        is JsonRpcMessage.Request<*, *, *> -> {
                            val (request1) = jsonRpcMessage
                            if (httpRequestId != null) {
                                val httpRequestId1 = httpRequestId
                                this.registerRequest(request1, httpRequestId1)
                            }
                        }
                        is JsonRpcMessage.Notification<*, *, *> -> {
                            val (notification) = jsonRpcMessage
                            this.catchCancellationNotification(notification)
                        }
                        else -> {}
                    }
                    when (val tryResult = context.sendToHandler(jsonRpcMessage)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, WorkerQuitReason<LocalSessionWorkerError>>(tryResult.errValue()) }
                }
                event is InnerEvent.FromHttpService && event.value is SessionEvent.EstablishRequestWiseChannel -> {
                    val responder2 = (event.value as SessionEvent.EstablishRequestWiseChannel).responder
                    val handleResult1 = this.establishRequestWiseChannel()
                    responder2.send(handleResult1)
                }
                event is InnerEvent.FromHttpService && event.value is SessionEvent.CloseRequestWiseChannel -> {
                    val id = (event.value as SessionEvent.CloseRequestWiseChannel).id
                    val responder3 = (event.value as SessionEvent.CloseRequestWiseChannel).responder
                    val handleResult = this.txRouter.remove(id)
                    responder3.send(Result.Ok<Unit, WorkerQuitReason<LocalSessionWorkerError>>(Unit))
                }
                event is InnerEvent.FromHttpService && event.value is SessionEvent.Resume -> {
                    val lastEventId = (event.value as SessionEvent.Resume).lastEventId
                    val responder4 = (event.value as SessionEvent.Resume).responder
                    val handleResult2 = this.resume(lastEventId)
                    responder4.send(handleResult2)
                }
                event is InnerEvent.FromHttpService && event.value == SessionEvent.Close -> {
                    return Result.Err<Unit, WorkerQuitReason<LocalSessionWorkerError>>(WorkerQuitReason.TransportClosed())
                }
                event is InnerEvent.FromHttpService && event.value is SessionEvent.CloseSseStream -> {
                    val httpRequestId2 = (event.value as SessionEvent.CloseSseStream).httpRequestId
                    val retryInterval = (event.value as SessionEvent.CloseSseStream).retryInterval
                    val responder5 = (event.value as SessionEvent.CloseSseStream).responder
                    val handleResult3 = this.closeSseStream(httpRequestId2, retryInterval)
                    responder5.send(handleResult3)
                }
                else -> {
                    // ignore
                }
            }
        }
    }

    public companion object {
        public operator fun invoke(
            id: SessionId,
            nextHttpRequestId: HttpRequestId,
            txRouter: MutableMap<HttpRequestId, HttpRequestWise>,
            resourceRouter: MutableMap<ResourceKey, HttpRequestId>,
            common: CachedTx,
            eventRx: Receiver<SessionEvent>,
            sessionConfig: SessionConfig,
        ): LocalSessionWorker = LocalSessionWorker(
            id = id,
            nextHttpRequestId = nextHttpRequestId,
            txRouter = txRouter,
            resourceRouter = resourceRouter,
            common = common,
            eventRxCtorArg = eventRx,
            sessionConfig = sessionConfig,
        )

        public fun errClosed(): LocalSessionWorkerError = LocalSessionWorkerError.TransportClosed

        public fun errJoin(e: JoinError): LocalSessionWorkerError = LocalSessionWorkerError.TokioJoinError(e)
    }
}

public sealed class SessionError {
    public data class DuplicatedRequestId(public var value: HttpRequestId) : SessionError()
    public data class ChannelClosed(public var value: HttpRequestId?) : SessionError()
    public data class EventIdParseError(public var value: io.github.kotlinmania.rmcp.transport.streamablehttpserver.session.local.EventIdParseError) : SessionError()
    public data object SessionServiceTerminated : SessionError()
    public data object InvalidEventId : SessionError()
    public data class Io(public var value: Error) : SessionError()
}

public fun fromError(value: SessionError): Error =
    when (value) {
        is SessionError.Io -> {
            val (io) = value
            io
        }
        else -> Error.other("Session error: $value")
    }

public sealed class OutboundChannel {
    public data class RequestWise(public var id: HttpRequestId, public var close: Boolean) : OutboundChannel()
    public data object Common : OutboundChannel()
}

public open class StreamableHttpMessageReceiver internal constructor(
    public var httpRequestId: HttpRequestId?,
    innerCtorArg: Receiver<ServerSseMessage>,
) {
    public var inner: Receiver<ServerSseMessage> = innerCtorArg
        internal set

    public companion object {
        public operator fun invoke(
            httpRequestId: HttpRequestId?,
            inner: Receiver<ServerSseMessage>,
        ): StreamableHttpMessageReceiver = StreamableHttpMessageReceiver(
            httpRequestId = httpRequestId,
            innerCtorArg = inner,
        )
    }
}

public sealed class SessionEvent {
    public data class ClientMessage(public var message: ClientJsonRpcMessage, public var httpRequestId: HttpRequestId?) : SessionEvent()
    public class EstablishRequestWiseChannel internal constructor(responderCtorArg: oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>>) : SessionEvent() {
        public var responder: oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>> = responderCtorArg
            internal set

        public operator fun component1(): oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>> = this.responder

        public fun copy(responder: oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>> = this.responder): EstablishRequestWiseChannel = EstablishRequestWiseChannel(responderCtorArg = responder)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is EstablishRequestWiseChannel) return false
            if (this.responder != other.responder) return false
            return true
        }

        override fun hashCode(): Int = this.responder.hashCode()

        public companion object {
            public operator fun invoke(
                responder: oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>>,
            ): EstablishRequestWiseChannel = EstablishRequestWiseChannel(
                responderCtorArg = responder,
            )
        }
    }
    public class CloseRequestWiseChannel internal constructor(public var id: HttpRequestId, responderCtorArg: oneshot.Sender<Result<Unit, SessionError>>) : SessionEvent() {
        public var responder: oneshot.Sender<Result<Unit, SessionError>> = responderCtorArg
            internal set

        public operator fun component1(): HttpRequestId = this.id

        public operator fun component2(): oneshot.Sender<Result<Unit, SessionError>> = this.responder

        public fun copy(id: HttpRequestId = this.id, responder: oneshot.Sender<Result<Unit, SessionError>> = this.responder): CloseRequestWiseChannel = CloseRequestWiseChannel(id = id, responderCtorArg = responder)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CloseRequestWiseChannel) return false
            if (this.id != other.id) return false
            if (this.responder != other.responder) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.id.hashCode()
            result = 31 * result + this.responder.hashCode()
            return result
        }

        public companion object {
            public operator fun invoke(
                id: HttpRequestId,
                responder: oneshot.Sender<Result<Unit, SessionError>>,
            ): CloseRequestWiseChannel = CloseRequestWiseChannel(
                id = id,
                responderCtorArg = responder,
            )
        }
    }
    public class Resume internal constructor(public var lastEventId: EventId, responderCtorArg: oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>>) : SessionEvent() {
        public var responder: oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>> = responderCtorArg
            internal set

        public operator fun component1(): EventId = this.lastEventId

        public operator fun component2(): oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>> = this.responder

        public fun copy(lastEventId: EventId = this.lastEventId, responder: oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>> = this.responder): Resume = Resume(lastEventId = lastEventId, responderCtorArg = responder)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Resume) return false
            if (this.lastEventId != other.lastEventId) return false
            if (this.responder != other.responder) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.lastEventId.hashCode()
            result = 31 * result + this.responder.hashCode()
            return result
        }

        public companion object {
            public operator fun invoke(
                lastEventId: EventId,
                responder: oneshot.Sender<Result<StreamableHttpMessageReceiver, SessionError>>,
            ): Resume = Resume(
                lastEventId = lastEventId,
                responderCtorArg = responder,
            )
        }
    }
    public class InitializeRequest internal constructor(public var request: ClientJsonRpcMessage, responderCtorArg: oneshot.Sender<Result<ServerJsonRpcMessage, SessionError>>) : SessionEvent() {
        public var responder: oneshot.Sender<Result<ServerJsonRpcMessage, SessionError>> = responderCtorArg
            internal set

        public operator fun component1(): ClientJsonRpcMessage = this.request

        public operator fun component2(): oneshot.Sender<Result<ServerJsonRpcMessage, SessionError>> = this.responder

        public fun copy(request: ClientJsonRpcMessage = this.request, responder: oneshot.Sender<Result<ServerJsonRpcMessage, SessionError>> = this.responder): InitializeRequest = InitializeRequest(request = request, responderCtorArg = responder)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is InitializeRequest) return false
            if (this.request != other.request) return false
            if (this.responder != other.responder) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.request.hashCode()
            result = 31 * result + this.responder.hashCode()
            return result
        }

        public companion object {
            public operator fun invoke(
                request: ClientJsonRpcMessage,
                responder: oneshot.Sender<Result<ServerJsonRpcMessage, SessionError>>,
            ): InitializeRequest = InitializeRequest(
                request = request,
                responderCtorArg = responder,
            )
        }
    }
    public data object Close : SessionEvent()
    public class CloseSseStream internal constructor(public var httpRequestId: HttpRequestId?, public var retryInterval: Duration?, responderCtorArg: oneshot.Sender<Result<Unit, SessionError>>) : SessionEvent() {
        public var responder: oneshot.Sender<Result<Unit, SessionError>> = responderCtorArg
            internal set

        public operator fun component1(): HttpRequestId? = this.httpRequestId

        public operator fun component2(): Duration? = this.retryInterval

        public operator fun component3(): oneshot.Sender<Result<Unit, SessionError>> = this.responder

        public fun copy(httpRequestId: HttpRequestId? = this.httpRequestId, retryInterval: Duration? = this.retryInterval, responder: oneshot.Sender<Result<Unit, SessionError>> = this.responder): CloseSseStream = CloseSseStream(httpRequestId = httpRequestId, retryInterval = retryInterval, responderCtorArg = responder)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CloseSseStream) return false
            if (this.httpRequestId != other.httpRequestId) return false
            if (this.retryInterval != other.retryInterval) return false
            if (this.responder != other.responder) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.httpRequestId.hashCode()
            result = 31 * result + this.retryInterval.hashCode()
            result = 31 * result + this.responder.hashCode()
            return result
        }

        public companion object {
            public operator fun invoke(
                httpRequestId: HttpRequestId?,
                retryInterval: Duration?,
                responder: oneshot.Sender<Result<Unit, SessionError>>,
            ): CloseSseStream = CloseSseStream(
                httpRequestId = httpRequestId,
                retryInterval = retryInterval,
                responderCtorArg = responder,
            )
        }
    }
}

public sealed class SessionQuitReason {
    public data object ServiceTerminated : SessionQuitReason()
    public data object ClientTerminated : SessionQuitReason()
    public data object ExpectInitializeRequest : SessionQuitReason()
    public data object ExpectInitializeResponse : SessionQuitReason()
    public data object Cancelled : SessionQuitReason()

    private fun kmDiscriminant(): Int =
        when (this) {
        ServiceTerminated -> 0
        ClientTerminated -> 1
        ExpectInitializeRequest -> 2
        ExpectInitializeResponse -> 3
        Cancelled -> 4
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

public open class LocalSessionHandle internal constructor(
    public var id: SessionId,
    eventTxCtorArg: Sender<SessionEvent>,
) {
    // after all eventTx drop, inner task will be terminated
    public var eventTx: Sender<SessionEvent> = eventTxCtorArg
        internal set

    public open fun clone(): LocalSessionHandle = LocalSessionHandle(id, eventTx)

    /**
     * Get the session id
     */
    public open fun id(): SessionId = this.id

    /**
     * Close the session
     */
    public open fun close(): Result<Unit, SessionError> {
        when (val tryResult = this.eventTx.send(SessionEvent.Close).mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
        return Result.Ok<Unit, SessionError>(Unit)
    }

    /**
     * Send a message to the session
     */
    public open fun pushMessage(message: ClientJsonRpcMessage, httpRequestId: HttpRequestId?): Result<Unit, SessionError> {
        when (val tryResult = this.eventTx.send(SessionEvent.ClientMessage(message = message, httpRequestId = httpRequestId)).mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
        return Result.Ok<Unit, SessionError>(Unit)
    }

    /**
     * establish a channel for a http-request, the corresponded message from server will be
     * sent through this channel. The channel will be closed when the request is completed,
     * or you can close it manually by calling [LocalSessionHandle.closeRequestWiseChannel].
     */
    public open fun establishRequestWiseChannel(): Result<StreamableHttpMessageReceiver, SessionError> {
        val (tx, rx) = oneshot.channel()
        when (val tryResult = this.eventTx.send(SessionEvent.EstablishRequestWiseChannel(responder = tx)).mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpMessageReceiver, SessionError>(tryResult.errValue()) }
        return when (val tryResult = rx.mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpMessageReceiver, SessionError>(tryResult.errValue()) }
    }

    /**
     * close the http-request wise channel.
     */
    public open fun closeRequestWiseChannel(requestId: HttpRequestId): Result<Unit, SessionError> {
        val (tx, rx) = oneshot.channel()
        when (val tryResult = this.eventTx.send(SessionEvent.CloseRequestWiseChannel(id = requestId, responder = tx)).mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
        return when (val tryResult = rx.mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
    }

    /**
     * Establish a common channel for general purpose messages.
     */
    public open fun establishCommonChannel(): Result<StreamableHttpMessageReceiver, SessionError> {
        val (tx, rx) = oneshot.channel()
        when (val tryResult = this.eventTx.send(SessionEvent.Resume(lastEventId = EventId(httpRequestId = null, index = 0), responder = tx)).mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpMessageReceiver, SessionError>(tryResult.errValue()) }
        return when (val tryResult = rx.mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpMessageReceiver, SessionError>(tryResult.errValue()) }
    }

    /**
     * Resume streaming response by the last event id. This is suitable for both request wise and common channel.
     */
    public open fun resume(lastEventId: EventId): Result<StreamableHttpMessageReceiver, SessionError> {
        val (tx, rx) = oneshot.channel()
        when (val tryResult = this.eventTx.send(SessionEvent.Resume(lastEventId = lastEventId, responder = tx)).mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpMessageReceiver, SessionError>(tryResult.errValue()) }
        return when (val tryResult = rx.mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpMessageReceiver, SessionError>(tryResult.errValue()) }
    }

    /**
     * Send an initialize request to the session. And wait for the initialized response.
     *
     * This is used to establish a session with the server.
     */
    public open fun initialize(request: ClientJsonRpcMessage): Result<ServerJsonRpcMessage, SessionError> {
        val (tx, rx) = oneshot.channel()
        when (val tryResult = this.eventTx.send(SessionEvent.InitializeRequest(request = request, responder = tx)).mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ServerJsonRpcMessage, SessionError>(tryResult.errValue()) }
        return when (val tryResult = rx.mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ServerJsonRpcMessage, SessionError>(tryResult.errValue()) }
    }

    /**
     * Close an SSE stream for a specific request.
     *
     * This closes the SSE connection for a POST request stream, but keeps the session
     * and message cache active. Clients can reconnect using the `Last - Event - ID` header
     * via a GET request to resume receiving messages.
     *
     * # Arguments
     *
     * * `httpRequestId` - The HTTP request ID of the stream to close
     * * `retryInterval` - Optional retry interval. If provided, a priming event is sent
     */
    public open fun closeSseStream(httpRequestId: HttpRequestId, retryInterval: Duration?): Result<Unit, SessionError> {
        val (tx, rx) = oneshot.channel()
        when (val tryResult = this.eventTx.send(SessionEvent.CloseSseStream(httpRequestId = httpRequestId, retryInterval = retryInterval, responder = tx)).mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
        return when (val tryResult = rx.mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
    }

    /**
     * Close the standalone SSE stream.
     *
     * This closes the standalone SSE connection (established via GET request),
     * but keeps the session and message cache active. Clients can reconnect using
     * the `Last - Event - ID` header via a GET request to resume receiving messages.
     *
     * # Arguments
     *
     * * `retryInterval` - Optional retry interval. If provided, a priming event is sent
     */
    public open fun closeStandaloneSseStream(retryInterval: Duration?): Result<Unit, SessionError> {
        val (tx, rx) = oneshot.channel()
        when (val tryResult = this.eventTx.send(SessionEvent.CloseSseStream(httpRequestId = null, retryInterval = retryInterval, responder = tx)).mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
        return when (val tryResult = rx.mapErr({ SessionError.SessionServiceTerminated })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, SessionError>(tryResult.errValue()) }
    }

    public companion object {
        public operator fun invoke(
            id: SessionId,
            eventTx: Sender<SessionEvent>,
        ): LocalSessionHandle = LocalSessionHandle(
            id = id,
            eventTxCtorArg = eventTx,
        )
    }
}

public typealias SessionTransport = WorkerTransport<LocalSessionWorker>

public sealed class LocalSessionWorkerError {
    public data object TransportTerminated : LocalSessionWorkerError()
    public data class UnexpectedEvent(public var value: SessionEvent) : LocalSessionWorkerError()
    public data class FailToSendInitializeRequest(public var value: SessionError) : LocalSessionWorkerError()
    public data class FailToHandleMessage(public var value: SessionError) : LocalSessionWorkerError()
    public data class KeepAliveTimeout(public var value: Duration) : LocalSessionWorkerError()
    public data object TransportClosed : LocalSessionWorkerError()
    public data class TokioJoinError(public var value: JoinError) : LocalSessionWorkerError()
}

public open class SessionConfig(
    /**
     * the capacity of the channel for the session. Default is 16.
     */
    public var channelCapacity: Int,
    /**
     * if set, the session will be closed after this duration of inactivity.
     */
    public var keepAlive: Duration?,
) {
    public open fun clone(): SessionConfig = SessionConfig(channelCapacity, keepAlive)

    public companion object {
        public val DEFAULT_CHANNEL_CAPACITY: Int = 16

        public fun default(): SessionConfig = SessionConfig(channelCapacity = SessionConfig.DEFAULT_CHANNEL_CAPACITY, keepAlive = null)
    }
}

/**
 * Create a new session with the given id and configuration.
 *
 * This function will return a pair of [LocalSessionHandle] and [LocalSessionWorker].
 *
 * You can run the [LocalSessionWorker] as a transport for mcp server. And use the [LocalSessionHandle] operate the session.
 */
public fun createLocalSession(id: Any, config: SessionConfig): Pair<LocalSessionHandle, LocalSessionWorker> {
    val id1 = id.into()
    val (eventTx, eventRx) = channel(config.channelCapacity)
    val (commonTx, _) = channel(config.channelCapacity)
    val common = CachedTx.newCommon(commonTx)
    info(sessionId, id1, "create new session")
    val handle = LocalSessionHandle(eventTx = eventTx, id = id1.clone())
    val sessionWorker = LocalSessionWorker(nextHttpRequestId = 0uL, id = id1, txRouter = mutableMapOf(), resourceRouter = mutableMapOf(), common = common, eventRx = eventRx, sessionConfig = config.clone())
    return Pair(handle, sessionWorker)
}
