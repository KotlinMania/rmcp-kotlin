// port-lint: source transport/streamable_http_server/session/never.rs
package io.github.kotlinmania.rmcp.transport.streamablehttpserver.session.never

import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ServerJsonRpcMessage
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rmcp.transport.Transport
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.ServerSseMessage
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.SessionId
import io.github.kotlinmania.rmcp.transport.streamablehttpserver.session.SessionManager
import io.github.kotlinmania.rustlang.core.result.Result

public open class ErrorSessionManagementNotSupported {
    public open fun clone(): ErrorSessionManagementNotSupported = ErrorSessionManagementNotSupported()

    public companion object
}

public open class NeverSessionManager : SessionManager<ErrorSessionManagementNotSupported, NeverTransport> {
    public open fun clone(): NeverSessionManager = NeverSessionManager()

    public override fun createSession(): Future<Result<Pair<SessionId, NeverTransport>, ErrorSessionManagementNotSupported>> = ready(Result.Err(ErrorSessionManagementNotSupported()))

    public override fun initializeSession(id: SessionId, message: ClientJsonRpcMessage): Future<Result<ServerJsonRpcMessage, ErrorSessionManagementNotSupported>> = ready(Result.Err(ErrorSessionManagementNotSupported()))

    public override fun hasSession(id: SessionId): Future<Result<Boolean, ErrorSessionManagementNotSupported>> = ready(Result.Err(ErrorSessionManagementNotSupported()))

    public override fun closeSession(id: SessionId): Future<Result<Unit, ErrorSessionManagementNotSupported>> = ready(Result.Err(ErrorSessionManagementNotSupported()))

    public override fun createStream(id: SessionId, message: ClientJsonRpcMessage): Future<Result<Stream<ServerSseMessage>, ErrorSessionManagementNotSupported>> = ready(Result.Err(ErrorSessionManagementNotSupported()))

    public override fun createStandaloneStream(id: SessionId): Future<Result<Stream<ServerSseMessage>, ErrorSessionManagementNotSupported>> = ready(Result.Err(ErrorSessionManagementNotSupported()))

    public override fun resume(id: SessionId, lastEventId: String): Future<Result<Stream<ServerSseMessage>, ErrorSessionManagementNotSupported>> = ready(Result.Err(ErrorSessionManagementNotSupported()))

    public override fun acceptMessage(id: SessionId, message: ClientJsonRpcMessage): Future<Result<Unit, ErrorSessionManagementNotSupported>> = ready(Result.Err(ErrorSessionManagementNotSupported()))

    public companion object
}

public object NeverTransport : Transport<RoleServer, ErrorSessionManagementNotSupported> {
    public override fun send(item: ServerJsonRpcMessage): Future<Result<Unit, ErrorSessionManagementNotSupported>> = ready(Result.Err(ErrorSessionManagementNotSupported()))

    public override fun receive(): Future<ClientJsonRpcMessage?> = ready(null)

    public override fun close(): Result<Unit, ErrorSessionManagementNotSupported> = Result.Err<Unit, ErrorSessionManagementNotSupported>(ErrorSessionManagementNotSupported())
}
