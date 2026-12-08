// port-lint: source service/tower.rs
package io.github.kotlinmania.rmcp.service.tower

import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.service.NotificationContext
import io.github.kotlinmania.rmcp.service.RequestContext
import io.github.kotlinmania.rmcp.service.ServiceRole
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public open class TowerHandler<S, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
    public var service: S,
    public var info: Info,
    public var role: Unit,
) {
    public companion object {
        public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, S, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> new(service: S, info: Info): TowerHandler<S, R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = TowerHandler(service = service, role = Unit, info = info)
    }
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, S, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> TowerHandler<S, R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>.handleRequest(request: PeerReq, context: RequestContext<R>): Result<Resp, ErrorData> where S : TowerService<PeerReq, Resp> {
    val service = this.service.clone()
    when (val tryResult = pollFn({ cx -> service.pollReady(cx) }).mapErr(Into::into)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Resp, ErrorData>(tryResult.errValue()) }
    val resp = when (val tryResult = service.call(request).mapErr(Into::into)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Resp, ErrorData>(tryResult.errValue()) }
    return Result.Ok<Resp, ErrorData>(resp)
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, S, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> TowerHandler<S, R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>.handleNotification(notification: PeerNot, context: NotificationContext<R>): Future<Result<Unit, ErrorData>> where S : TowerService<PeerReq, Resp> = ready(Result.Ok(Unit))

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, S, R : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>> TowerHandler<S, R, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>.getInfo(): Info where S : TowerService<PeerReq, Resp> = this.info.clone()
