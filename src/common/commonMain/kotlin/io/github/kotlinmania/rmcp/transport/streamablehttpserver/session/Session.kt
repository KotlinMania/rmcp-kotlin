// port-lint: source transport/streamable_http_server/session.rs
package io.github.kotlinmania.rmcp.transport.streamablehttpserver.session

import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ServerJsonRpcMessage
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.ServerSseMessage
import io.github.kotlinmania.rmcp.transport.common.serversidehttp.SessionId
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

public interface SessionManager<Error, Transport> {
    /**
     * Create a new session with the given id and configuration.
     */
    public fun createSession(): Future<Result<Pair<SessionId, Transport>, Error>>

    public fun initializeSession(id: SessionId, message: ClientJsonRpcMessage): Future<Result<ServerJsonRpcMessage, Error>>

    public fun hasSession(id: SessionId): Future<Result<Boolean, Error>>

    public fun closeSession(id: SessionId): Future<Result<Unit, Error>>

    public fun createStream(id: SessionId, message: ClientJsonRpcMessage): Future<Result<Stream<ServerSseMessage>, Error>>

    public fun acceptMessage(id: SessionId, message: ClientJsonRpcMessage): Future<Result<Unit, Error>>

    public fun createStandaloneStream(id: SessionId): Future<Result<Stream<ServerSseMessage>, Error>>

    public fun resume(id: SessionId, lastEventId: String): Future<Result<Stream<ServerSseMessage>, Error>>
}
