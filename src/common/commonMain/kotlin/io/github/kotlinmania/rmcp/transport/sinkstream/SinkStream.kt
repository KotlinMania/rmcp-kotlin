// port-lint: source transport/sink_stream.rs
package io.github.kotlinmania.rmcp.transport.sinkstream

import io.github.kotlinmania.rmcp.model.Role
import io.github.kotlinmania.rmcp.service.RxJsonRpcMessage
import io.github.kotlinmania.rmcp.service.ServiceRole
import io.github.kotlinmania.rmcp.service.TxJsonRpcMessage
import io.github.kotlinmania.rmcp.transport.Transport
import io.github.kotlinmania.rmcp.transport.intoTransport
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public typealias Error<Si> = Si.Error

public open class SinkStreamTransport<Si, St>(
    public var stream: St,
    public var sink: Mutex<Si>,
) {
    public companion object {
        public fun <Si, St> new(sink: Si, stream: St): SinkStreamTransport<Si, St> = SinkStreamTransport(stream = stream, sink = Mutex.new(sink))
    }
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Si, St> SinkStreamTransport<Si, St>.send(item: TxJsonRpcMessage<Role>): Future<Result<Unit, Error>> where St : Stream<RxJsonRpcMessage<Role>>, Si : Sink<TxJsonRpcMessage<Role>> {
    val lock = this.sink.clone()
    return run {
        val write = lock.lock()
        write.send(item)
    }
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Si, St> SinkStreamTransport<Si, St>.receive(): Future<RxJsonRpcMessage<Role>?> where St : Stream<RxJsonRpcMessage<Role>>, Si : Sink<TxJsonRpcMessage<Role>> = this.stream.next()

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Si, St> SinkStreamTransport<Si, St>.close(): Result<Unit, Error> where St : Stream<RxJsonRpcMessage<Role>>, Si : Sink<TxJsonRpcMessage<Role>> = Result.Ok<Unit, Error>(Unit)

public open class TransportAdapterSinkStream(
    public val handle: Long = -1L,
) {
    public val ptr: Long get() = handle
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Role, Si, St> Pair<Si, St>.intoTransport(): Transport<Role, Error> where Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Si : Sink<TxJsonRpcMessage<Role>>, St : Stream<RxJsonRpcMessage<Role>> = SinkStreamTransport.new(this.first, this.second)

public open class TransportAdapterAsyncCombinedRW(
    public val handle: Long = -1L,
) {
    public val ptr: Long get() = handle
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Role, S> S.intoTransport(): Transport<Role, Error> where Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : Sink<TxJsonRpcMessage<Role>>, S : Stream<RxJsonRpcMessage<Role>> = this.split().intoTransport()
