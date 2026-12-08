// port-lint: source transport/worker.rs
package io.github.kotlinmania.rmcp.transport.worker

import io.github.kotlinmania.rmcp.service.RxJsonRpcMessage
import io.github.kotlinmania.rmcp.service.TxJsonRpcMessage
import io.github.kotlinmania.rmcp.transport.Transport
import io.github.kotlinmania.rmcp.transport.name
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public typealias Error<W> = W.Error

public sealed class WorkerQuitReason<E> {
    public data class Join<E>(public var value: JoinError) : WorkerQuitReason<E>()
    public data class Fatal<E>(public var error: E, public var context: String) : WorkerQuitReason<E>()
    public class Cancelled<E>() : WorkerQuitReason<E>()
    public class TransportClosed<E>() : WorkerQuitReason<E>()
    public class HandlerTerminated<E>() : WorkerQuitReason<E>()

    public companion object {
        public fun <E> fatal(error: E, context: Any): WorkerQuitReason<E> = WorkerQuitReason.Fatal(error = error, context = context.into())

        public fun <E> fatalContext(context: Any): (E) -> WorkerQuitReason<E> = { e -> WorkerQuitReason.Fatal(error = e, context = context.into()) }
    }
}

public interface Worker<T, Error, out Role> {
    public fun errClosed(): Error

    public fun errJoin(e: JoinError): Error

    public fun run(context: WorkerContext<T, Error, Role>): Future<Result<Unit, WorkerQuitReason<Error>>>

    public fun config(): WorkerConfig = WorkerConfig.default()
}

public open class WorkerSendRequest<W : Worker<W, Error, Role>, Error, Role> internal constructor(
    messageCtorArg: TxJsonRpcMessage<Role>,
    responderCtorArg: Sender<Result<Unit, Error>>,
) {
    public var message: TxJsonRpcMessage<Role> = messageCtorArg
        internal set

    public var responder: Sender<Result<Unit, Error>> = responderCtorArg
        internal set

    public companion object {
        public operator fun <W : Worker<W, Error, Role>, Error, Role> invoke(
            message: TxJsonRpcMessage<Role>,
            responder: Sender<Result<Unit, Error>>,
        ): WorkerSendRequest<W, Error, Role> = WorkerSendRequest<W, Error, Role>(
            messageCtorArg = message,
            responderCtorArg = responder,
        )
    }
}

public open class WorkerTransport<W : Worker<W, Error, Role>, Error, Role> internal constructor(
    rxCtorArg: Receiver<RxJsonRpcMessage<Role>>,
    sendServiceCtorArg: Sender<WorkerSendRequest<W, Error, Role>>,
    joinHandleCtorArg: JoinHandle<Result<Unit, WorkerQuitReason<Error>>>?,
    public var dropGuard: DropGuard,
    public var ct: CancellationToken,
) : Transport<Role, Error, Error> {
    public var rx: Receiver<RxJsonRpcMessage<Role>> = rxCtorArg
        internal set

    public var sendService: Sender<WorkerSendRequest<W, Error, Role>> = sendServiceCtorArg
        internal set

    public var joinHandle: JoinHandle<Result<Unit, WorkerQuitReason<Error>>>? = joinHandleCtorArg
        internal set

    public open fun cancelToken(): CancellationToken = this.ct.clone()

    public override fun send(item: TxJsonRpcMessage<Role>, errClosedWFn: () -> Error): Future<Result<Unit, Error>> {
        val tx = this.sendService.clone()
        val (responder, receiver) = channel()
        val request = WorkerSendRequest(message = item, responder = responder)
        return run {
            when (val tryResult = tx.send(request).mapErr({ errClosedWFn() })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            when (val tryResult = when (val tryResult = receiver.mapErr({ errClosedWFn() })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            Result.Ok(Unit)
        }
    }

    public override fun receive(): RxJsonRpcMessage<Role>? = this.rx.recv()

    public override fun close(errJoinWFn: (JoinError) -> Error): Result<Unit, Error> =
        when (val matchVal = this.joinHandle.also { this.joinHandle = null }) {
            null -> {
                Result.Ok<Unit, Error>(Unit)
            }
            else -> {
                this.ct.cancel()
                Result.Ok<Unit, Error>(Unit)
            }
        }

    public companion object {
        public operator fun <W : Worker<W, Error, Role>, Error, Role> invoke(
            rx: Receiver<RxJsonRpcMessage<Role>>,
            sendService: Sender<WorkerSendRequest<W, Error, Role>>,
            joinHandle: JoinHandle<Result<Unit, WorkerQuitReason<Error>>>?,
            dropGuard: DropGuard,
            ct: CancellationToken,
        ): WorkerTransport<W, Error, Role> = WorkerTransport<W, Error, Role>(
            rxCtorArg = rx,
            sendServiceCtorArg = sendService,
            joinHandleCtorArg = joinHandle,
            dropGuard = dropGuard,
            ct = ct,
        )

        public fun <Error, Role, W : Worker<W, Error, Role>> spawn(worker: W): WorkerTransport<W, Error, Role> = WorkerTransport.spawnWithCt(worker, CancellationToken.new())

        public fun <Error, Role, W : Worker<W, Error, Role>> spawnWithCt(worker: W, transportTaskCt: CancellationToken): WorkerTransport<W, Error, Role> {
            val config = worker.config()
            val workerName = config.name
            val (toTransportTx, fromHandlerRx) = channel<WorkerSendRequest<W, Error, Role>>(config.channelBufferCapacity)
            val (toHandlerTx, fromTransportRx) = channel<RxJsonRpcMessage<Role>>(config.channelBufferCapacity)
            val context = WorkerContext(toHandlerTx = toHandlerTx, fromHandlerRx = fromHandlerRx, cancellationToken = transportTaskCt.clone())
            val joinHandle =
                spawn(worker.run(context).instrument(span(Level.TRACE, "transport_worker", name = workerName)).inspectErr({ e -> when (e) {
                    is WorkerQuitReason.Cancelled<*>, is WorkerQuitReason.TransportClosed<*>, is WorkerQuitReason.HandlerTerminated<*> -> {
                        debug("worker quit with reason: {:?}", e)
                    }
                    is WorkerQuitReason.Join<*> -> {
                        val (e1) = e
                        error("worker quit with join error: {:?}", e1)
                    }
                    is WorkerQuitReason.Fatal<*> -> {
                        val error = e.error
                        val context1 = e.context
                        error("worker quit with fatal: {error}, when {context}")
                    }
                } }).inspect({
                    debug("worker quit")
                }))
            return WorkerTransport(rx = fromTransportRx, sendService = toTransportTx, joinHandle = joinHandle, ct = transportTaskCt.clone(), dropGuard = transportTaskCt.dropGuard())
        }
    }
}

public open class WorkerConfig(
    public var name: String?,
    public var channelBufferCapacity: Int,
) {
    public companion object {
        public fun default(): WorkerConfig = WorkerConfig(name = null, channelBufferCapacity = 16)
    }
}

public open class WorkerAdapter(
    public val handle: Long = -1L,
) {
    public val ptr: Long get() = handle
}

public fun <Error, Role, W : Worker<W, Error, Role>> W.intoTransport(): Transport<Role, Error> = WorkerTransport.spawn(this)

public open class SendRequest<W : Worker<W, Error, Role>, Error, Role> internal constructor(
    messageCtorArg: TxJsonRpcMessage<Role>,
    responderCtorArg: Sender<RxJsonRpcMessage<Role>>,
) {
    public var message: TxJsonRpcMessage<Role> = messageCtorArg
        internal set

    public var responder: Sender<RxJsonRpcMessage<Role>> = responderCtorArg
        internal set

    public companion object {
        public operator fun <W : Worker<W, Error, Role>, Error, Role> invoke(
            message: TxJsonRpcMessage<Role>,
            responder: Sender<RxJsonRpcMessage<Role>>,
        ): SendRequest<W, Error, Role> = SendRequest<W, Error, Role>(
            messageCtorArg = message,
            responderCtorArg = responder,
        )
    }
}

public open class WorkerContext<W : Worker<W, Error, Role>, Error, Role> internal constructor(
    toHandlerTxCtorArg: Sender<RxJsonRpcMessage<Role>>,
    fromHandlerRxCtorArg: Receiver<WorkerSendRequest<W, Error, Role>>,
    public var cancellationToken: CancellationToken,
) {
    public var toHandlerTx: Sender<RxJsonRpcMessage<Role>> = toHandlerTxCtorArg
        internal set

    public var fromHandlerRx: Receiver<WorkerSendRequest<W, Error, Role>> = fromHandlerRxCtorArg
        internal set

    public open fun sendToHandler(item: RxJsonRpcMessage<Role>): Result<Unit, WorkerQuitReason<Error>> = this.toHandlerTx.send(item).mapErr({ WorkerQuitReason.HandlerTerminated() })

    public open fun recvFromHandler(): Result<WorkerSendRequest<W, Error, Role>, WorkerQuitReason<Error>> = this.fromHandlerRx.recv().okOr(WorkerQuitReason.HandlerTerminated())

    public companion object {
        public operator fun <W : Worker<W, Error, Role>, Error, Role> invoke(
            toHandlerTx: Sender<RxJsonRpcMessage<Role>>,
            fromHandlerRx: Receiver<WorkerSendRequest<W, Error, Role>>,
            cancellationToken: CancellationToken,
        ): WorkerContext<W, Error, Role> = WorkerContext<W, Error, Role>(
            toHandlerTxCtorArg = toHandlerTx,
            fromHandlerRxCtorArg = fromHandlerRx,
            cancellationToken = cancellationToken,
        )
    }
}
