// port-lint: source transport.rs
package io.github.kotlinmania.rmcp.transport

import io.github.kotlinmania.rmcp.service.RxJsonRpcMessage
import io.github.kotlinmania.rmcp.service.ServiceRole
import io.github.kotlinmania.rmcp.service.TxJsonRpcMessage
import io.github.kotlinmania.rustlang.core.RustTypeId
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

// # Transport
// The transport type must implemented [Transport] trait, which allow it send message concurrently and receive message sequentially.
// ## Standard Transport Types
// There are 2 pairs of standard transport types:
//
// | transport         | client                                                    | server                                                |
// |:-:                |:-:                                                        |:-:                                                    |
// | std IO            | [childProcess.TokioChildProcess]                      | [io.stdio]                                         |
// | streamable http   | [streamableHttpClient.StreamableHttpClientTransport] | [streamableHttpServer.StreamableHttpService]     |
//
// Thers are several helper transport types that can help you to create transport quickly.
//
// ##@workerTransport(`worker.WorkerTransport`)
// Which allows you to run a worker and process messages in another tokio task.
//
// ##@asyncRead / Write Transport(`asyncRw.AsyncRwTransport`)
// You need to enable `transport - async - rw` feature to use this transport.
//
// This transport is used to create a transport from a byte stream which implemented [tokio.io.AsyncRead] and [tokio.io.AsyncWrite].
//
// This could be very helpful when you want to create a transport from a byte stream, such as a file or a tcp connection.
//
// ##@sink/ Stream Transport(`sinkStream.SinkStreamTransport`)
// This transport is used to create a transport from a sink and a stream.
//
// This could be very helpful when you want to create a transport from a duplex object stream, such as a websocket connection.
//
// #@intoTransport(`IntoTransport`) trait
// [IntoTransport] is a helper trait that implicitly convert a type into a transport type.
//
// ### These types is automatically implemented [IntoTransport] trait
// 1. A type that already implement both [futures.Sink] and [futures.Stream] trait, or a tuple `(Tx, Rx)`  where `Tx` is [futures.Sink] and `Rx` is [futures.Stream].
// 2. A type that implement both [tokio.io.AsyncRead] and [tokio.io.AsyncWrite] trait. or a tuple `(R, W)` where `R` is [tokio.io.AsyncRead] and `W` is [tokio.io.AsyncWrite].
// 3. A type that implement [Worker](`worker.Worker`) trait.
// 4. A type that implement [Transport] trait.
//
// ## Examples
//
// ```kotlin
// import tokio.io.stdin
// import tokio.io.stdout
//
// // create transport from tcp stream
// fun client(): Result<Unit> {
//     val stream = TcpSocket.newV4().getOrElse { return Result.failure(it) }.connect("127.0.0.1:8001".parse().getOrElse { return Result.failure(it) }).getOrElse { return Result.failure(it) }
//     val client = Unit.serve(stream).getOrElse { return Result.failure(it) }
//     val tools = client.peer().listTools(Default.default()).getOrElse { return Result.failure(it) }
//     println("$tools")
//     return Result.success(Unit)
// }
// // create transport from std io
// fun io(): Result<Unit> {
//     val client = Unit.serve(Pair(stdin(), stdout())).getOrElse { return Result.failure(it) }
//     val tools = client.peer().listTools(Default.default()).getOrElse { return Result.failure(it) }
//     println("$tools")
//     return Result.success(Unit)
// }
// ```

public typealias Error<R> = SendError<TxJsonRpcMessage<R>>

public interface Transport<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Error> where R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?> {
    public fun name(): String = "Transport".into()

    /**
     * Send a message to the transport
     *
     * Notice that the future returned by this function should be `Send` and `static`.
     * It's because the sending message could be executed concurrently.
     */
    public fun send(item: TxJsonRpcMessage<R>): Future<Result<Unit, Error>>

    /**
     * Receive a message from the transport, this operation is sequential.
     */
    public fun receive(): Future<RxJsonRpcMessage<R>?>

    /**
     * Close the transport
     */
    public fun close(): Future<Result<Unit, Error>>
}

public interface IntoTransport<R, E, A, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> where R : ServiceRole<Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?, Any?>, E : Error {
    public fun intoTransport(): Transport<R, E>
}

public open class TransportAdapterIdentity(
    public val handle: Long = -1L,
) {
    public val ptr: Long get() = handle
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R, T, E> T.intoTransport(): Transport<R, E> where T : Transport<R, E>, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, E : Error = this

/**
 * A transport that can send a single message and then close itself
 */
public open class OneshotTransport<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> internal constructor(
    messageCtorArg: RxJsonRpcMessage<R>?,
    senderCtorArg: Sender<TxJsonRpcMessage<R>>,
    public var termination: Semaphore,
) : Transport<R, SendError<TxJsonRpcMessage<R>>> where R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> {
    public var message: RxJsonRpcMessage<R>? = messageCtorArg
        internal set

    public var sender: Sender<TxJsonRpcMessage<R>> = senderCtorArg
        internal set

    public override fun send(item: TxJsonRpcMessage<R>): Future<Result<Unit, SendError<TxJsonRpcMessage<R>>>> {
        val sender = this.sender.clone()
        val terminate =
            when (item) {
                is TxJsonRpcMessage.Response<*, *, *> -> true
                else -> false
            } ||
                when (item) {
                    is TxJsonRpcMessage.Error -> true
                    else -> false
                }
        val termination = this.termination.clone()
        return run {
            when (val tryResult = sender.send(item)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            if (terminate) {
                termination.addPermits(1)
            }
            Result.Ok(Unit)
        }
    }

    public override fun receive(): RxJsonRpcMessage<R>? {
        when (val matchVal = this.message.also { this.message = null }) {
            null -> {}
            else -> {
                val msg = matchVal
                return msg
            }
        }
        this.termination.acquire()
        return null
    }

    public override fun close(): Future<Result<Unit, SendError<TxJsonRpcMessage<R>>>> {
        this.message.also { this.message = null }
        return ready(Result.Ok(Unit))
    }

    public companion object {
        public operator fun <R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> invoke(
            message: RxJsonRpcMessage<R>?,
            sender: Sender<TxJsonRpcMessage<R>>,
            termination: Semaphore,
        ): OneshotTransport<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = OneshotTransport<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
            messageCtorArg = message,
            senderCtorArg = sender,
            termination = termination,
        )

        public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, R> new(message: RxJsonRpcMessage<R>): Pair<OneshotTransport<R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Receiver<TxJsonRpcMessage<R>>> where R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> {
            val (sender, receiver) = channel(16)
            return Pair(OneshotTransport(message = message, sender = sender, termination = Semaphore.new(0)), receiver)
        }
    }
}

public open class DynamicTransportError(
    public var transportName: String,
    public var transportTypeId: RustTypeId,
    public var error: Error,
) {
    public open fun <Error, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, T : Transport<R, Error>, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> downcast(): Result<Error, DynamicTransportError> =
        if (!this.isMatch<T, R>()) {
            Result.Err<Error, DynamicTransportError>(this)
        } else {
            Result.Ok<Error, DynamicTransportError>(this.error.downcast<Error>().map({ e -> e }).expect("type is checked"))
        }

    public open fun <Error, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, T : Transport<R, Error>, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> isMatch(): Boolean = this.error.isMatch<Error>() && this.transportTypeId == RustTypeId.of<T>()

    public companion object {
        public fun <Error, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, T : Transport<R, Error>, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> new(e: Error, nameTFn: () -> String): DynamicTransportError = DynamicTransportError(transportName = nameTFn(), transportTypeId = RustTypeId.of<T>(), error = e)
    }
}
