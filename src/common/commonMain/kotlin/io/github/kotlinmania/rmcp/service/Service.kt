// port-lint: source service.rs
package io.github.kotlinmania.rmcp.service

import io.github.kotlinmania.rmcp.model.CancelledNotification
import io.github.kotlinmania.rmcp.model.CancelledNotificationMethod
import io.github.kotlinmania.rmcp.model.CancelledNotificationParam
import io.github.kotlinmania.rmcp.model.JsonRpcMessage
import io.github.kotlinmania.rmcp.model.NumberOrString
import io.github.kotlinmania.rmcp.model.ProgressToken
import io.github.kotlinmania.rmcp.model.RequestId
import io.github.kotlinmania.rmcp.model.extension.Extensions
import io.github.kotlinmania.rmcp.model.meta.Meta
import io.github.kotlinmania.rmcp.model.task.Task
import io.github.kotlinmania.rmcp.transport.DynamicTransportError
import io.github.kotlinmania.rmcp.transport.IntoTransport
import io.github.kotlinmania.rmcp.transport.Transport
import io.github.kotlinmania.rmcp.transport.intoTransport
import io.github.kotlinmania.rustlang.core.cell.once.OnceCell
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.sync.atomic.AtomicU64
import io.github.kotlinmania.rustlang.core.sync.atomic.fetchAdd
import io.github.kotlinmania.rustlang.core.time.Duration
import io.github.kotlinmania.rmcp.model.ErrorData as McpError

public sealed class ServiceError {
    public data class McpError(public var value: McpError) : ServiceError()
    public data class TransportSend(public var value: DynamicTransportError) : ServiceError()
    public data object TransportClosed : ServiceError()
    public data object UnexpectedResponse : ServiceError()
    public data class Cancelled(public var reason: String?) : ServiceError()
    public data class Timeout(public var timeout: Duration) : ServiceError()
}

public interface TransferObject : Serialize, DeserializeOwned

public interface ServiceRole<out Req, out Resp, out Not, out PeerReq, out PeerResp, out PeerNot, out InitializeError, out Info, out PeerInfo> {
    public val IS_CLIENT: Boolean
}

public typealias TxJsonRpcMessage<R> = JsonRpcMessage<Req, Resp, Not>

public typealias RxJsonRpcMessage<R> = JsonRpcMessage<PeerReq, PeerResp, PeerNot>

public interface Service<R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> {
    public fun handleRequest(request: PeerReq, context: RequestContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>): Future<Result<Resp, McpError>>

    public fun handleNotification(notification: PeerNot, context: NotificationContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>): Future<Result<Unit, McpError>>

    public fun getInfo(): Info
}

public interface ServiceExt<R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, SelfType> : Service<R> {
    /**
     * Convert this service to a dynamic boxed service
     *
     * This could be very helpful when you want to store the services in a collection
     */
    public fun intoDyn(): DynService<R> = this

    public fun <T, E, A> serve(transport: T): Future<Result<RunningService<R, SelfType, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, InitializeError>> where T : IntoTransport<R, E, A>, E : Error = this.serveWithCt(this, transport, Future.default())

    public fun <T, E, A> serveWithCt(transport: T, ct: CancellationToken): Future<Result<RunningService<R, SelfType, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, InitializeError>> where T : IntoTransport<R, E, A>, E : Error
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> DynService<R>.handleRequest(request: PeerReq, context: RequestContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>): Future<Result<Resp, McpError>> = this.asRef().handleRequest(request, context)

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> DynService<R>.handleNotification(notification: PeerNot, context: NotificationContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>): Future<Result<Unit, McpError>> = this.asRef().handleNotification(notification, context)

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> DynService<R>.getInfo(): Info = this.asRef().getInfo()

public interface DynService<R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> {
    public fun handleRequest(request: PeerReq, context: RequestContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>): BoxFuture<Result<Resp, McpError>>

    public fun handleNotification(notification: PeerNot, context: NotificationContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>): BoxFuture<Result<Unit, McpError>>

    public fun getInfo(): Info
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : Service<R>> S.handleRequest(request: PeerReq, context: RequestContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>): BoxFuture<Result<Resp, McpError>> = Box.pin(this.handleRequest(request, context))

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : Service<R>> S.handleNotification(notification: PeerNot, context: NotificationContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>): BoxFuture<Result<Unit, McpError>> = Box.pin(this.handleNotification(notification, context))

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : Service<R>> S.getInfo(): Info = this.getInfo()

public interface RequestIdProvider {
    public fun nextRequestId(): RequestId
}

public interface ProgressTokenProvider {
    public fun nextProgressToken(): ProgressToken
}

public typealias AtomicU32RequestIdProvider = AtomicU32Provider

public typealias AtomicU32ProgressTokenProvider = AtomicU32Provider

public open class AtomicU32Provider(
    public var id: AtomicU64,
) : RequestIdProvider, ProgressTokenProvider {
    public override fun nextRequestId(): RequestId {
        val id = this.id.fetchAdd(1uL, Ordering.SeqCst)
        // Safe conversion: we start at 0 and increment by 1, so we won't overflow i64.Max in practice
        return RequestId.Number(id.toLong())
    }

    public override fun nextProgressToken(): ProgressToken {
        val id = this.id.fetchAdd(1uL, Ordering.SeqCst)
        return ProgressToken(NumberOrString.Number(id.toLong()))
    }

    public companion object
}

public typealias Responder<T> = Sender<T>

/**
 * A handle to a remote request
 *
 * You can cancel it by call [RequestHandle.cancel] with a reason,
 *
 * or wait for response by call [RequestHandle.awaitResponse]
 */
public open class RequestHandle<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> internal constructor(
    rxCtorArg: Receiver<Result<PeerResp, ServiceError>>,
    public var options: PeerRequestOptions,
    peerCtorArg: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>,
    public var id: RequestId,
    public var progressToken: ProgressToken,
) {
    public var rx: Receiver<Result<PeerResp, ServiceError>> = rxCtorArg
        internal set

    public var peer: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = peerCtorArg
        internal set

    public open fun awaitResponse(): Result<PeerResp, ServiceError> {
        return when (val matchVal = this.options.timeout) {
            null -> {
                when (val tryResult = this.rx.mapErr({ e -> ServiceError.TransportClosed })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<PeerResp, ServiceError>(tryResult.errValue()) }
            }
            else -> {
                val timeout = matchVal
                val timeoutResult = timeout(timeout, when (val tryResult = this.rx.mapErr({ e -> ServiceError.TransportClosed })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<PeerResp, ServiceError>(tryResult.errValue()) })
                when (timeoutResult) { is Result.Ok<*, *> -> {
                    val response = timeoutResult.okValue()
                    response
                }; is Result.Err<*, *> -> {
                    val error = Result.Err<PeerResp, ServiceError>(ServiceError.Timeout(timeout = timeout))
                    // cancel this request
                    val notification = CancelledNotification(params = CancelledNotificationParam(requestId = this.id, reason = RequestHandle.REQUEST_TIMEOUT_REASON.toOwned()), method = CancelledNotificationMethod, extensions = Result.default())
                    this.peer.sendNotification(notification.into())
                    error
                } }
            }
        }
    }

    /**
     * Cancel this request
     */
    public open fun cancel(reason: String?): Result<Unit, ServiceError> {
        val notification = CancelledNotification(params = CancelledNotificationParam(requestId = this.id, reason = reason), method = CancelledNotificationMethod, extensions = Result.default())
        when (val tryResult = this.peer.sendNotification(notification.into())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
        return Result.Ok<Unit, ServiceError>(Unit)
    }

    public companion object {
        public operator fun <R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> invoke(
            rx: Receiver<Result<PeerResp, ServiceError>>,
            options: PeerRequestOptions,
            peer: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>,
            id: RequestId,
            progressToken: ProgressToken,
        ): RequestHandle<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = RequestHandle<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
            rxCtorArg = rx,
            options = options,
            peerCtorArg = peer,
            id = id,
            progressToken = progressToken,
        )

        public val REQUEST_TIMEOUT_REASON: String = "request timeout"
    }
}

public sealed class PeerSinkMessage<R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> {
    public class Request<R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> internal constructor(public var request: Req, public var id: RequestId, responderCtorArg: Responder<Result<PeerResp, ServiceError>>) : PeerSinkMessage<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>() {
        public var responder: Responder<Result<PeerResp, ServiceError>> = responderCtorArg
            internal set

        public operator fun component1(): Req = this.request

        public operator fun component2(): RequestId = this.id

        public operator fun component3(): Responder<Result<PeerResp, ServiceError>> = this.responder

        public fun copy(request: Req = this.request, id: RequestId = this.id, responder: Responder<Result<PeerResp, ServiceError>> = this.responder): Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(request = request, id = id, responderCtorArg = responder)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Request<*>) return false
            if (this.request != other.request) return false
            if (this.id != other.id) return false
            if (this.responder != other.responder) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.request.hashCode()
            result = 31 * result + this.id.hashCode()
            result = 31 * result + this.responder.hashCode()
            return result
        }

        public companion object {
            public operator fun <R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> invoke(
                request: Req,
                id: RequestId,
                responder: Responder<Result<PeerResp, ServiceError>>,
            ): Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
                request = request,
                id = id,
                responderCtorArg = responder,
            )
        }
    }
    public class Notification<R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> internal constructor(public var notification: Not, responderCtorArg: Responder<Result<Unit, ServiceError>>) : PeerSinkMessage<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>() {
        public var responder: Responder<Result<Unit, ServiceError>> = responderCtorArg
            internal set

        public operator fun component1(): Not = this.notification

        public operator fun component2(): Responder<Result<Unit, ServiceError>> = this.responder

        public fun copy(notification: Not = this.notification, responder: Responder<Result<Unit, ServiceError>> = this.responder): Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(notification = notification, responderCtorArg = responder)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Notification<*>) return false
            if (this.notification != other.notification) return false
            if (this.responder != other.responder) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.notification.hashCode()
            result = 31 * result + this.responder.hashCode()
            return result
        }

        public companion object {
            public operator fun <R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> invoke(
                notification: Not,
                responder: Responder<Result<Unit, ServiceError>>,
            ): Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
                notification = notification,
                responderCtorArg = responder,
            )
        }
    }
}

/**
 * An interface to fetch the remote client or server
 *
 * For general purpose, call [Peer.sendRequest] or [Peer.sendNotification] to send message to remote peer.
 *
 * To create a cancellable request, call [Peer.sendRequestWithOption].
 */
public open class Peer<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> internal constructor(
    txCtorArg: mpsc.Sender<PeerSinkMessage<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>>,
    public var requestIdProvider: RequestIdProvider,
    public var progressTokenProvider: ProgressTokenProvider,
    infoCtorArg: OnceCell<PeerInfo>,
) {
    public var tx: mpsc.Sender<PeerSinkMessage<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> = txCtorArg
        internal set

    public var info: OnceCell<PeerInfo> = infoCtorArg
        internal set

    public open fun clone(): Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = Peer(tx, requestIdProvider, progressTokenProvider, info)

    public open fun fmt(f: StringBuilder) {
        DebugStruct(f, "PeerSink").field("tx", this.tx).field("is_client", R.IS_CLIENT).finish()
    }

    public open fun sendNotification(notification: Not): Result<Unit, ServiceError> {
        val (responder, receiver) = channel()
        when (val tryResult = this.tx.send(PeerSinkMessage.Notification(notification = notification, responder = responder)).mapErr({ m -> ServiceError.TransportClosed })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
        return when (val tryResult = receiver.mapErr({ e -> ServiceError.TransportClosed })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    }

    public open fun sendRequest(request: Req): Result<PeerResp, ServiceError> {
        return when (val tryResult = this.sendRequestWithOption(request, PeerRequestOptions.noOptions())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<PeerResp, ServiceError>(tryResult.errValue()) }.awaitResponse()
    }

    public open fun sendCancellableRequest(request: Req, options: PeerRequestOptions): Result<RequestHandle<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, ServiceError> = this.sendRequestWithOption(request, options)

    public open fun sendRequestWithOption(request: Req, options: PeerRequestOptions): Result<RequestHandle<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, ServiceError> {
        val id = this.requestIdProvider.nextRequestId()
        val progressToken = this.progressTokenProvider.nextProgressToken()
        request.getMetaMut().setProgressToken(progressToken.clone())
        when (val matchVal = options.meta) {
            null -> {}
            else -> {
                val meta = matchVal
                request.getMetaMut().extend(meta)
            }
        }
        val (responder, receiver) = channel()
        when (val tryResult = this.tx.send(PeerSinkMessage.Request(request = request, id = id.clone(), responder = responder)).mapErr({ m -> ServiceError.TransportClosed })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RequestHandle<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, ServiceError>(tryResult.errValue()) }
        return Result.Ok<RequestHandle<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, ServiceError>(RequestHandle(id = id, rx = receiver, progressToken = progressToken, options = options, peer = this.clone()))
    }

    public open fun peerInfo(): PeerInfo? = this.info.get()

    public open fun setPeerInfo(info: PeerInfo) {
        if (this.info.initialized()) {
            warn("trying to set peer info, which is already initialized")
        } else {
            this.info.set(info)
        }
    }

    public open fun isTransportClosed(): Boolean = this.tx.isClosed()

    public companion object {
        public operator fun <R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> invoke(
            tx: mpsc.Sender<PeerSinkMessage<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>>,
            requestIdProvider: RequestIdProvider,
            progressTokenProvider: ProgressTokenProvider,
            info: OnceCell<PeerInfo>,
        ): Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
            txCtorArg = tx,
            requestIdProvider = requestIdProvider,
            progressTokenProvider = progressTokenProvider,
            infoCtorArg = info,
        )

        public val CLIENT_CHANNEL_BUFFER_SIZE: Int = 1024

        public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> new(requestIdProvider: RequestIdProvider, peerInfo: PeerInfo?): Pair<Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, ProxyOutbound<R>> {
            val (tx, rx) = mpsc.channel(Peer.CLIENT_CHANNEL_BUFFER_SIZE)
            return Pair(Peer(tx = tx, requestIdProvider = requestIdProvider, progressTokenProvider = AtomicU32Provider.default(), info = OnceCell.newWith(peerInfo)), rx)
        }
    }
}

public typealias ProxyOutbound<R> = mpsc.Receiver<PeerSinkMessage<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>>

public open class PeerRequestOptions(
    public var timeout: Duration?,
    public var meta: Meta?,
) {
    public companion object {
        public fun noOptions(): PeerRequestOptions = PeerRequestOptions.default()
    }
}

public open class RunningService<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : Service<R>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> internal constructor(
    public var service: S,
    peerCtorArg: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>,
    handleCtorArg: JoinHandle<QuitReason>?,
    public var cancellationToken: CancellationToken,
    public var dg: DropGuard,
) {
    public var peer: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = peerCtorArg
        internal set

    public var handle: JoinHandle<QuitReason>? = handleCtorArg
        internal set

    public open fun deref(): Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = this.peer

    public open fun peer(): Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = this.peer

    public open fun service(): S = this.service.asRef()

    public open fun cancellationToken(): RunningServiceCancellationToken = RunningServiceCancellationToken(this.cancellationToken.clone())

    /**
     * Returns true if the service has been closed or cancelled.
     */
    public open fun isClosed(): Boolean = this.handle == null || this.cancellationToken.isCancelled()

    /**
     * Wait for the service to complete.
     *
     * This will block until the service loop terminates (either due to
     * cancellation, transport closure, or an error).
     */
    public open fun waiting(): Result<QuitReason, JoinError> =
        when (val matchVal = this.handle.also { this.handle = null }) {
            null -> Result.Ok<QuitReason, JoinError>(QuitReason.Closed)
            else -> {
                val handle = matchVal
                handle
            }
        }

    /**
     * Gracefully close the connection and wait for cleanup to complete.
     *
     * This method cancels the service, waits for the background task to finish
     * (which includes calling `transport.close()`), and ensures all cleanup
     * operations complete before returning.
     *
     * Unlike [`cancel`](Self.cancel), this method takes `self` and can be
     * called without consuming the `RunningService`. After calling this method,
     * the service is considered closed and subsequent operations will fail.
     *
     * # Example
     *
     * ```rust,ignore
     * let mut client = ().serve(transport).await?;
     * // ... use the client ...
     * client.close().await?;
     * ```
     */
    public open fun close(): Result<QuitReason, JoinError> =
        when (val matchVal = this.handle.also { this.handle = null }) {
            null -> {
                // Already closed
                Result.Ok<QuitReason, JoinError>(QuitReason.Closed)
            }
            else -> {
                val handle = matchVal
                // Disarm the drop guard so it doesn't try to cancel again
                // We need to cancel manually and wait for completion
                this.cancellationToken.cancel()
                handle
            }
        }

    /**
     * Gracefully close the connection with a timeout.
     *
     * Similar to [`close`](Self.close), but returns after the specified timeout
     * if the cleanup doesn't complete in time. This is useful for ensuring
     * a bounded shutdown time.
     *
     * Returns `Ok(Some(reason))` if shutdown completed within the timeout,
     * `Ok(None)` if the timeout was reached, or `Err` if there was a join error.
     */
    public open fun closeWithTimeout(timeout: Duration): Result<QuitReason?, JoinError> =
        when (val matchVal = this.handle.also { this.handle = null }) {
            null -> {
                Result.Ok<QuitReason?, JoinError>(QuitReason.Closed)
            }
            else -> {
                val handle = matchVal
                this.cancellationToken.cancel()
                run {
                    val matchVal1 = timeout(timeout, handle)
                    when (matchVal1) { is Result.Ok<*, *> -> {
                        val result = matchVal1.okValue()
                        result.map({ it })
                    }; is Result.Err<*, *> -> {
                        val elapsed = matchVal1.errValue()
                        warn("close_with_timeout: cleanup did not complete within {:?}", timeout)
                        Result.Ok<QuitReason?, JoinError>(null)
                    } }
                }
            }
        }

    /**
     * Cancel the service and wait for cleanup to complete.
     *
     * This consumes the `RunningService` and ensures the connection is properly
     * closed. For a non-consuming alternative, see [`close`](Self.close).
     */
    public open fun cancel(): Result<QuitReason, JoinError> {
        // Disarm the drop guard since we're handling cancellation explicitly
        replace(this.dg, this.cancellationToken.clone().dropGuard())
        return this.close()
    }

    public open fun drop() {
        if (this.handle != null && !this.cancellationToken.isCancelled()) {
            debug("RunningService dropped without explicit close(). The connection will be closed asynchronously. For guaranteed cleanup, call close() or cancel() before dropping.")
        }
        // The DropGuard will handle cancellation
    }

    public companion object {
        public operator fun <R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : Service<R>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> invoke(
            service: S,
            peer: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>,
            handle: JoinHandle<QuitReason>?,
            cancellationToken: CancellationToken,
            dg: DropGuard,
        ): RunningService<R, S, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = RunningService<R, S, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
            service = service,
            peerCtorArg = peer,
            handleCtorArg = handle,
            cancellationToken = cancellationToken,
            dg = dg,
        )
    }
}

// use a wrapper type so we can tweak the implementation if needed
public open class RunningServiceCancellationToken(
    public var value: CancellationToken,
) {
    public var field0: CancellationToken
        get() = value
        set(v) {
            value = v
        }

    public open fun cancel() {
        this.value.cancel()
    }

    public companion object
}

public sealed class QuitReason {
    public data object Cancelled : QuitReason()
    public data object Closed : QuitReason()
    public data class JoinError(public var value: JoinError) : QuitReason()
}

/**
 * Request execution context
 */
public open class RequestContext<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> internal constructor(
    /**
     * this token will be cancelled when the [CancelledNotification] is received.
     */
    public var ct: CancellationToken,
    public var id: RequestId,
    public var meta: Meta,
    public var extensions: Extensions,
    peerCtorArg: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>,
) {
    /**
     * An interface to fetch the remote client or server
     */
    public var peer: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = peerCtorArg
        internal set

    public open fun clone(): RequestContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = RequestContext(ct, id, meta, extensions, peer)

    public companion object {
        public operator fun <R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> invoke(
            ct: CancellationToken,
            id: RequestId,
            meta: Meta,
            extensions: Extensions,
            peer: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>,
        ): RequestContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = RequestContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
            ct = ct,
            id = id,
            meta = meta,
            extensions = extensions,
            peerCtorArg = peer,
        )
    }
}

/**
 * Request execution context
 */
public open class NotificationContext<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> internal constructor(
    public var meta: Meta,
    public var extensions: Extensions,
    peerCtorArg: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>,
) {
    /**
     * An interface to fetch the remote client or server
     */
    public var peer: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = peerCtorArg
        internal set

    public open fun clone(): NotificationContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = NotificationContext(meta, extensions, peer)

    public companion object {
        public operator fun <R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> invoke(
            meta: Meta,
            extensions: Extensions,
            peer: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>,
        ): NotificationContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = NotificationContext<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
            meta = meta,
            extensions = extensions,
            peerCtorArg = peer,
        )
    }
}

/**
 * Use this function to skip initialization process
 */
public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R, S, T, E, A> serveDirectly(service: S, transport: T, peerInfo: PeerInfo?): RunningService<R, S, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> where R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : Service<R>, T : IntoTransport<R, E, A>, E : Error = serveDirectlyWithCt(service, transport, peerInfo, Default.default())

/**
 * Use this function to skip initialization process
 */
public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R, S, T, E, A> serveDirectlyWithCt(service: S, transport: T, peerInfo: PeerInfo?, ct: CancellationToken): RunningService<R, S, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> where R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : Service<R>, T : IntoTransport<R, E, A>, E : Error {
    val (peer, peerRx) = Peer.new(AtomicU32Provider.default(), peerInfo)
    return serveInner(service, transport.intoTransport(), peer, peerRx, ct)
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Error, R, S, T> serveInner(service: S, transport: T, peer: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, peerRx: mpsc.Receiver<PeerSinkMessage<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>>, ct: CancellationToken): RunningService<R, S, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> where R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : Service<R>, T : Transport<R, Error> {
    val SINK_PROXY_BUFFER_SIZE: Int = 64
    var (sinkProxyTx, sinkProxyRx) = mpsc.channel<TxJsonRpcMessage<R>>(SINK_PROXY_BUFFER_SIZE)
    val peerInfo = peer.peerInfo()
    if (R.IS_CLIENT) {
        info(peerInfo, "Service initialized as client")
    } else {
        info(peerInfo, "Service initialized as server")
    }
    val localResponderPool = mutableMapOf()
    val localCtPool = mutableMapOf()
    val sharedService = service
    // for return
    val service1 = sharedService.clone()
    // let messageSink = tokio.sync::
    // let mut stream = std.pin.pin(stream);
    val serveLoopCt = ct.childToken()
    val peerReturn: Peer<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = peer.clone()
    val currentSpan = Span.current()
    val handle =
        spawn(run {
            sealed class SendTaskResult {
                public data class Request(public var id: RequestId, public var result: Result<Unit, DynamicTransportError>) : SendTaskResult()
                public data class Notification(public var responder: Responder<Result<Unit, ServiceError>>, public var cancellationParam: CancelledNotificationParam?, public var result: Result<Unit, DynamicTransportError>) : SendTaskResult()
            }
            sealed class Event<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> {
                public data class ProxyMessage<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(public var value: PeerSinkMessage<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>) : Event<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>()
                public data class PeerMessage<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(public var value: RxJsonRpcMessage<R>) : Event<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>()
                public data class ToSink<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(public var value: TxJsonRpcMessage<R>) : Event<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>()
                public data class SendTaskResult<R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(public var value: SendTaskResult) : Event<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>()
            }
            val transport1 = transport.intoTransport()
            val batchMessages = VecDeque.new()
            val sendTaskSet = Task.JoinSet.new()
            val quitReason =
                while (true) {
                    val evt =
                        when (val matchVal = batchMessages.removeFirstOrNull()) {
                            null -> {
                                select(m = sinkProxyRx.recv(), sinkProxyRx, isClosed, Some, m, m, Event, ToSink, m, m, transport1, receive, Some, m, m, Event, PeerMessage, m, tracing, info, "input stream terminated", QuitReason, Closed, m, peerRx, recv, peerRx, isClosed, Some, m, m, Event, ProxyMessage, m, m, sendTaskSet, joinNext, sendTaskSet, isEmpty, Some, result, m, result, Err, e, tracing, error, e, "send request task encounter a tokio join error", QuitReason, JoinError, e, Ok, result, Event, SendTaskResult, result, serveLoopCt, cancelled, tracing, info, "task cancelled", QuitReason, Cancelled)
                            }
                            else -> {
                                val m = matchVal
                                Event.PeerMessage(m)
                            }
                        }
                    trace(evt, "new event")
                    when {
                        evt is Event.SendTaskResult<*> && evt.value is SendTaskResult.Request -> {
                            val id = (evt.value as SendTaskResult.Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).id
                            val result = (evt.value as SendTaskResult.Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).result
                            if (result is Result.Err<*, *>) {
                                val e = result.errValue()
                                when (val matchVal1 = localResponderPool.remove(id)) {
                                    null -> {}
                                    else -> {
                                        val responder = matchVal1
                                        responder.send(Result.Err(ServiceError.TransportSend(e)))
                                    }
                                }
                            }
                        }
                        evt is Event.SendTaskResult<*> && evt.value is SendTaskResult.Notification -> {
                            val responder1 = (evt.value as SendTaskResult.Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).responder
                            val result1 = (evt.value as SendTaskResult.Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).result
                            val cancellationParam = (evt.value as SendTaskResult.Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).cancellationParam
                            val response =
                                if (result1 is Result.Err<*, *>) {
                                    val e1 = result1.errValue()
                                    Result.Err(ServiceError.TransportSend(e1))
                                } else {
                                    Result.Ok(Unit)
                                }
                            responder1.send(response)
                            if (cancellationParam != null) {
                                val param = cancellationParam
                                when (val matchVal2 = localResponderPool.remove(param.requestId)) {
                                    null -> {}
                                    else -> {
                                        info(id, param, requestId, reason = param.reason, "cancelled")
                                    }
                                }
                            }
                        }
                        // response and error
                        evt is Event.ToSink<*> -> {
                            val (m1) = evt
                            when (val matchVal3 = when (m1) {
                                is JsonRpcMessage.Response<*, *, *> -> {
                                    val (response1) = m1
                                    response1.id
                                }
                                is JsonRpcMessage.Error<*, *, *> -> {
                                    val (error) = m1
                                    error.id
                                }
                                else -> null
                            }) {
                                null -> {}
                                else -> {
                                    val id1 = matchVal3
                                    when (val matchVal4 = localCtPool.remove(id1)) {
                                        null -> {}
                                        else -> {
                                            val ct1 = matchVal4
                                            ct1.cancel()
                                        }
                                    }
                                    val send = transport1.send(m1)
                                    val currentSpan1 = Span.current()
                                    spawn(run {
                                        val sendResult = send
                                        if (sendResult is Result.Err<*, *>) {
                                            val error1 = sendResult.errValue()
                                            error(error1, "fail to response message")
                                        }
                                    }.instrument(currentSpan1))
                                }
                            }
                        }
                        evt is Event.ProxyMessage<*> && evt.value is PeerSinkMessage.Request<*, *, *, *, *, *, *, *, *, *> -> {
                            val request = (evt.value as PeerSinkMessage.Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).request
                            val id2 = (evt.value as PeerSinkMessage.Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).id
                            val responder3 = (evt.value as PeerSinkMessage.Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).responder
                            localResponderPool.put(id2.clone(), responder3)
                            val send1 = transport1.send(JsonRpcMessage.Request(request, id2.clone()))
                            run {
                                val id3 = id2.clone()
                                val currentSpan2 = Span.current()
                                sendTaskSet.spawn(send1.map({ r -> SendTaskResult.Request(id = id3, result = r.mapErr({ DynamicTransportError.new<T, R>(it) })) }).instrument(currentSpan2))
                            }
                        }
                        evt is Event.ProxyMessage<*> && evt.value is PeerSinkMessage.Notification<*, *, *, *, *, *, *, *, *, *> -> {
                            val notification = (evt.value as PeerSinkMessage.Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).notification
                            val responder4 = (evt.value as PeerSinkMessage.Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).responder
                            // catch cancellation notification
                            var cancellationParam1 = null
                            val notification2 =
                                run {
                                    val matchVal5 = notification.tryInto()
                                    when (matchVal5) { is Result.Ok<*, *> -> {
                                        val cancelled = matchVal5.okValue()
                                        cancellationParam1.replace(cancelled.params.clone())
                                        cancelled.into()
                                    }; is Result.Err<*, *> -> {
                                        val notification1 = matchVal5.errValue()
                                        notification1
                                    } }
                                }
                            val send2 = transport1.send(JsonRpcMessage.Notification(notification2))
                            val currentSpan3 = Span.current()
                            sendTaskSet.spawn(send2.map({ result2 -> SendTaskResult.Notification(responder = responder4, cancellationParam = cancellationParam1, result = result2.mapErr({ DynamicTransportError.new<T, R>(it) })) }).instrument(currentSpan3))
                        }
                        evt is Event.PeerMessage<*> && evt.value is JsonRpcMessage.Request<*, *, *> -> {
                            val id4 = (evt.value as JsonRpcMessage.Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).value.id
                            val request1 = (evt.value as JsonRpcMessage.Request<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).value.request
                            debug(id4, request1, "received request")
                            run {
                                val service2 = sharedService.clone()
                                val requestCt = serveLoopCt.childToken()
                                val contextCt = requestCt.childToken()
                                localCtPool.put(id4.clone(), requestCt)
                                var extensions = Extensions.new()
                                var meta = Meta.new()
                                // avoid clone
                                // swap meta firstly, otherwise progress token will be lost
                                swap(meta, request1.getMetaMut())
                                swap(extensions, request1.extensionsMut())
                                val context = RequestContext(ct = contextCt, id = id4.clone(), peer = peer.clone(), meta = meta, extensions = extensions)
                                val currentSpan4 = Span.current()
                                spawn(run {
                                    val result2 = service2.handleRequest(request1, context)
                                    val response2 =
                                        when (result2) { is Result.Ok<*, *> -> {
                                            val result3 = result2.okValue()
                                            debug(id4, result3, "response message")
                                            JsonRpcMessage.Response(result3, id4)
                                        }; is Result.Err<*, *> -> {
                                            val error2 = result2.errValue()
                                            warn(id4, error2, "response error")
                                            JsonRpcMessage.Error(error2, id4)
                                        } }
                                }.instrument(currentSpan4))
                            }
                        }
                        evt is Event.PeerMessage<*> && evt.value is JsonRpcMessage.Notification<*, *, *> -> {
                            val notification3 = (evt.value as JsonRpcMessage.Notification<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>).value.notification
                            info(notification3, "received notification")
                            // catch cancelled notification
                            var notification5 =
                                run {
                                    val matchVal6 = notification3.tryInto()
                                    when (matchVal6) { is Result.Ok<*, *> -> {
                                        val cancelled1 = matchVal6.okValue()
                                        when (val matchVal7 = localCtPool.remove(cancelled1.params.requestId)) {
                                            null -> {}
                                            else -> {
                                                val ct2 = matchVal7
                                                info(id, cancelled1, params, requestId, reason = cancelled1.params.reason, "cancelled")
                                                ct2.cancel()
                                            }
                                        }
                                        cancelled1.into()
                                    }; is Result.Err<*, *> -> {
                                        val notification4 = matchVal6.errValue()
                                        notification4
                                    } }
                                }
                            run {
                                val service3 = sharedService.clone()
                                val extensions1 = Extensions.new()
                                val meta1 = Meta.new()
                                // avoid clone
                                swap(extensions1, notification5.extensionsMut())
                                swap(meta1, notification5.getMetaMut())
                                val context1 = NotificationContext(peer = peer.clone(), meta = meta1, extensions = extensions1)
                                val currentSpan5 = Span.current()
                                spawn(run {
                                    val result4 = service3.handleNotification(notification5, context1)
                                    if (result4 is Result.Err<*, *>) {
                                        val error3 = result4.errValue()
                                        warn(error3, "Error sending notification")
                                    }
                                }.instrument(currentSpan5))
                            }
                        }
                        evt is Event.PeerMessage<*> && evt.value is JsonRpcMessage.Response<*, *, *> -> {
                            val result5 = (evt.value as JsonRpcMessage.Response<*, *, *>).value.result
                            val id5 = (evt.value as JsonRpcMessage.Response<*, *, *>).value.id
                            when (val matchVal8 = localResponderPool.remove(id5)) {
                                null -> {}
                                else -> {
                                    val responder5 = matchVal8
                                    val responseResult = responder5.send(Result.Ok(result5))
                                    if (responseResult is Result.Err<*, *>) {
                                        warn(id5, "Error sending response")
                                    }
                                }
                            }
                        }
                        else -> {
                            val error4 = ((evt as Event.PeerMessage<R>).value as JsonRpcMessage.Error<*, *, *>).value.error
                            val id6 = ((evt as Event.PeerMessage<R>).value as JsonRpcMessage.Error<*, *, *>).value.id
                            when (val matchVal9 = localResponderPool.remove(id6)) {
                                null -> {}
                                else -> {
                                    val responder6 = matchVal9
                                    val responseResult1 = responder6.send(Result.Err(ServiceError.McpError(error4)))
                                    if (responseResult1 is Result.Err<*, *>) {
                                        warn(id6, "Error sending response")
                                    }
                                }
                            }
                        }
                    }
                }
            val sinkCloseResult = transport1.close()
            if (sinkCloseResult is Result.Err<*, *>) {
                val e2 = sinkCloseResult.errValue()
                error(e2, "fail to close sink")
            }
            info(quitReason, "serve finished")
            quitReason
        }.instrument(currentSpan))
    return RunningService(service = service1, peer = peerReturn, handle = handle, cancellationToken = ct.clone(), dg = ct.dropGuard())
}
