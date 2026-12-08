// port-lint: source error.rs
package io.github.kotlinmania.rmcp.error

import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.service.ServiceError
import io.github.kotlinmania.rmcp.service.client.ClientInitializeError
import io.github.kotlinmania.rmcp.service.server.ServerInitializeError
import io.github.kotlinmania.rustlang.core.RustTypeId

public typealias Error = ErrorData

public fun ErrorData.fmt(f: StringBuilder) {
    f.append("${this.code.value}: ${this.message}")
    when (val matchVal = this.data) {
        null -> {}
        else -> {
            val data = matchVal
            f.append("($data)")
        }
    }
}

/**
 * This is an unified error type for the errors could be returned by the service.
 */
public sealed class RmcpError {
    public data class Service(public var value: ServiceError) : RmcpError()
    public data class ClientInitialize(public var value: ClientInitializeError) : RmcpError()
    public data class ServerInitialize(public var value: ServerInitializeError) : RmcpError()
    public data class Runtime(public var value: JoinError) : RmcpError()
    // Note: Maybe we can introduce something like `TryIntoTransport` to auto wrap transport type,
    // but it could be an breaking change, so we could do it in the future.
    public data class TransportCreation(public var intoTransportTypeName: String, public var intoTransportTypeId: RustTypeId, public var error: Error) : RmcpError()
    // and cancellation shouldn't be an error?
    // Note: add more error variants as needed
    public data class TaskError(public var value: String) : RmcpError()

    public companion object {
        public fun <T> transportCreation(error: Any): RmcpError = RmcpError.TransportCreation(intoTransportTypeId = RustTypeId.of<T>(), intoTransportTypeName = "RmcpError".into(), error = error.into())
    }
}
