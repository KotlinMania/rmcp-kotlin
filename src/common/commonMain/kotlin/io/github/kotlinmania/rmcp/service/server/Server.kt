// port-lint: source service/server.rs
package io.github.kotlinmania.rmcp.service.server

import io.github.kotlinmania.rmcp.handler.server.common.RequestId
import io.github.kotlinmania.rmcp.model.CancelledNotification
import io.github.kotlinmania.rmcp.model.CancelledNotificationParam
import io.github.kotlinmania.rmcp.model.ClientInfo
import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ClientNotification
import io.github.kotlinmania.rmcp.model.ClientRequest
import io.github.kotlinmania.rmcp.model.ClientResult
import io.github.kotlinmania.rmcp.model.CreateElicitationRequest
import io.github.kotlinmania.rmcp.model.CreateElicitationRequestParams
import io.github.kotlinmania.rmcp.model.CreateElicitationResult
import io.github.kotlinmania.rmcp.model.CreateMessageRequest
import io.github.kotlinmania.rmcp.model.CreateMessageRequestParams
import io.github.kotlinmania.rmcp.model.CreateMessageResult
import io.github.kotlinmania.rmcp.model.ElicitationAction
import io.github.kotlinmania.rmcp.model.ElicitationCompletionNotification
import io.github.kotlinmania.rmcp.model.ElicitationResponseNotificationParam
import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.model.ListRootsRequest
import io.github.kotlinmania.rmcp.model.ListRootsResult
import io.github.kotlinmania.rmcp.model.LoggingMessageNotification
import io.github.kotlinmania.rmcp.model.LoggingMessageNotificationParam
import io.github.kotlinmania.rmcp.model.ProgressNotification
import io.github.kotlinmania.rmcp.model.ProgressNotificationParam
import io.github.kotlinmania.rmcp.model.PromptListChangedNotification
import io.github.kotlinmania.rmcp.model.ProtocolVersion
import io.github.kotlinmania.rmcp.model.ResourceListChangedNotification
import io.github.kotlinmania.rmcp.model.ResourceUpdatedNotification
import io.github.kotlinmania.rmcp.model.ResourceUpdatedNotificationParam
import io.github.kotlinmania.rmcp.model.ServerInfo
import io.github.kotlinmania.rmcp.model.ServerJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ServerNotification
import io.github.kotlinmania.rmcp.model.ServerRequest
import io.github.kotlinmania.rmcp.model.ServerResult
import io.github.kotlinmania.rmcp.model.ToolListChangedNotification
import io.github.kotlinmania.rmcp.model.elicitationschema.ElicitationSchema
import io.github.kotlinmania.rmcp.service.AtomicU32RequestIdProvider
import io.github.kotlinmania.rmcp.service.NotificationContext
import io.github.kotlinmania.rmcp.service.Peer
import io.github.kotlinmania.rmcp.service.PeerRequestOptions
import io.github.kotlinmania.rmcp.service.RequestContext
import io.github.kotlinmania.rmcp.service.RunningService
import io.github.kotlinmania.rmcp.service.ServiceError
import io.github.kotlinmania.rmcp.service.ServiceRole
import io.github.kotlinmania.rmcp.service.serveInner
import io.github.kotlinmania.rmcp.transport.DynamicTransportError
import io.github.kotlinmania.rmcp.transport.IntoTransport
import io.github.kotlinmania.rmcp.transport.Transport
import io.github.kotlinmania.rmcp.transport.intoTransport
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

public typealias Req = ServerRequest

public typealias Resp = ServerResult

public typealias Not = ServerNotification

public typealias PeerReq = ClientRequest

public typealias PeerResp = ClientResult

public typealias PeerNot = ClientNotification

public typealias Info = ServerInfo

public typealias PeerInfo = ClientInfo

public typealias InitializeError = ServerInitializeError

public open class RoleServer : ServiceRole<ServerRequest, ServerResult, ServerNotification, ClientRequest, ClientResult, ClientNotification, ServerInitializeError, ServerInfo, ClientInfo> {
    public open fun clone(): RoleServer = RoleServer()

    public companion object {
        public val IS_CLIENT: Boolean = false
    }
}

/**
 * It represents the error that may occur when serving the server.
 *
 * if you want to handle the error, you can use `serveServerWithCt` or `serveServer` with `Result<RunningService<RoleServer, S>, ServerError>`
 */
public sealed class ServerInitializeError {
    public data class ExpectedInitializeRequest(public var value: ClientJsonRpcMessage?) : ServerInitializeError()
    public data class ExpectedInitializedNotification(public var value: ClientJsonRpcMessage?) : ServerInitializeError()
    public data class ConnectionClosed(public var value: String) : ServerInitializeError()
    public data class UnexpectedInitializeResponse(public var value: ServerResult) : ServerInitializeError()
    public data class InitializeFailed(public var value: ErrorData) : ServerInitializeError()
    public data class UnsupportedProtocolVersion(public var value: ProtocolVersion) : ServerInitializeError()
    public data class TransportError(public var error: DynamicTransportError, public var context: String) : ServerInitializeError()
    public data object Cancelled : ServerInitializeError()

    public companion object {
        public fun <Error, T : Transport<RoleServer, Error>> transport(error: Error, context: Any): ServerInitializeError = ServerInitializeError.TransportError(error = DynamicTransportError.new<T>(error), context = context.into())
    }
}

public typealias ClientSink = Peer<RoleServer>

public fun <S : Service<RoleServer>, T, E, A> S.serveWithCt(transport: T, ct: CancellationToken): Future<Result<RunningService<RoleServer, S>, ServerInitializeError>> where T : IntoTransport<RoleServer, E, A>, E : Error = serveServerWithCt(this, transport, ct)

public fun <S, T, E, A> serveServer(service: S, transport: T): Result<RunningService<RoleServer, S>, ServerInitializeError> where S : Service<RoleServer>, T : IntoTransport<RoleServer, E, A>, E : Error = serveServerWithCt(service, transport, CancellationToken.new())

/**
 * Helper function to get the next message from the stream
 */
public fun <Error, T> expectNextMessage(transport: T, context: String): Result<ClientJsonRpcMessage, ServerInitializeError> where T : Transport<RoleServer, Error> = transport.receive().okOrElse({ ServerInitializeError.ConnectionClosed(context.toString()) })

/**
 * Helper function to expect a request from the stream
 */
public fun <Error, T> expectRequest(transport: T, context: String): Result<Pair<ClientRequest, RequestId>, ServerInitializeError> where T : Transport<RoleServer, Error> {
    val msg = when (val tryResult = expectNextMessage(transport, context)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Pair<ClientRequest, RequestId>, ServerInitializeError>(tryResult.errValue()) }
    val msgClone = msg.clone()
    return msg.intoRequest().okOr(ServerInitializeError.ExpectedInitializeRequest(msgClone))
}

/**
 * Helper function to expect a notification from the stream
 */
public fun <Error, T> expectNotification(transport: T, context: String): Result<ClientNotification, ServerInitializeError> where T : Transport<RoleServer, Error> {
    val msg = when (val tryResult = expectNextMessage(transport, context)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ClientNotification, ServerInitializeError>(tryResult.errValue()) }
    val msgClone = msg.clone()
    return msg.intoNotification().okOr(ServerInitializeError.ExpectedInitializedNotification(msgClone))
}

public fun <S, T, E, A> serveServerWithCt(service: S, transport: T, ct: CancellationToken): Result<RunningService<RoleServer, S>, ServerInitializeError> where S : Service<RoleServer>, T : IntoTransport<RoleServer, E, A>, E : Error = select(result, serveServerWithCtInner, service, transport, intoTransport, ct, clone, result, ct, cancelled, Err, ServerInitializeError, Cancelled)

public fun <Error, S, T> serveServerWithCtInner(service: S, transport: T, ct: CancellationToken): Result<RunningService<RoleServer, S>, ServerInitializeError> where S : Service<RoleServer>, T : Transport<RoleServer, Error> {
    val transport1 = transport.intoTransport()
    val idProvider = AtomicU32RequestIdProvider.default()
    // Get initialize request
    val (request, id) = when (val tryResult = expectRequest(transport1, "initialized request")) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RunningService<RoleServer, S>, ServerInitializeError>(tryResult.errValue()) }
    val peerInfo = request ?: return Result.Err<RunningService<RoleServer, S>, ServerInitializeError>(ServerInitializeError.ExpectedInitializeRequest(ClientJsonRpcMessage.request(request, id)))
    val (peer, peerRx) = Peer.new(idProvider, peerInfo.params.clone())
    val context = RequestContext(ct = ct.childToken(), id = id.clone(), meta = request.getMeta().clone(), extensions = request.extensions().clone(), peer = peer.clone())
    // Send initialize response
    val initResponse = service.handleRequest(request.clone(), context)
    var initResponse2 =
        when {
            initResponse is Result.Ok<*, *> && initResponse.okValue() is ServerResult.InitializeResult -> {
                val okValueVal = initResponse.okValue()
                val (initResponse1) = okValueVal as ServerResult.InitializeResult
                initResponse1
            }
            initResponse is Result.Ok<*, *> -> {
                val result = initResponse.okValue()
                return Result.Err<RunningService<RoleServer, S>, ServerInitializeError>(ServerInitializeError.UnexpectedInitializeResponse(result))
            }
            else -> {
                val e = initResponse.errValue()
                when (val tryResult = transport1.send(ServerJsonRpcMessage.error(e.clone(), id)).mapErr({ error ->
                    ServerInitializeError.transport<T>(error, "sending error response")
                })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RunningService<RoleServer, S>, ServerInitializeError>(tryResult.errValue()) }
                return Result.Err<RunningService<RoleServer, S>, ServerInitializeError>(ServerInitializeError.InitializeFailed(e))
            }
        }
    val peerProtocolVersion = peerInfo.params.protocolVersion.clone()
    val protocolVersion =
        when (when (val tryResult = peerProtocolVersion.partialCmp(initResponse2.protocolVersion).okOr(ServerInitializeError.UnsupportedProtocolVersion(peerProtocolVersion))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RunningService<RoleServer, S>, ServerInitializeError>(tryResult.errValue()) }) {
            Ordering.Less -> peerInfo.params.protocolVersion.clone()
            else -> initResponse2.protocolVersion
        }
    initResponse2.protocolVersion = protocolVersion
    when (val tryResult = transport1.send(ServerJsonRpcMessage.response(ServerResult.InitializeResult(initResponse2), id)).mapErr({ error ->
        ServerInitializeError.transport<T>(error, "sending initialize response")
    })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RunningService<RoleServer, S>, ServerInitializeError>(tryResult.errValue()) }
    // Wait for initialize notification
    val notification = when (val tryResult = expectNotification(transport1, "initialize notification")) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RunningService<RoleServer, S>, ServerInitializeError>(tryResult.errValue()) }
    val context1 = NotificationContext(meta = notification.getMeta().clone(), extensions = notification.extensions().clone(), peer = peer.clone())
    service.handleNotification(notification, context1)
    // Continue processing service
    return Result.Ok<RunningService<RoleServer, S>, ServerInitializeError>(serveInner(service, transport1, peer, peerRx, ct))
}

/**
 * Check if the client supports sampling tools capability.
 */
public fun Peer<RoleServer>.supportsSamplingTools(): Boolean =
    when (val matchVal = this.peerInfo()) {
        null -> {
            false
        }
        else -> {
            val clientInfo = matchVal
            clientInfo.capabilities.sampling.asRef().andThen({ s -> s.tools.asRef() }) != null
        }
    }

public fun Peer<RoleServer>.createMessage(params: CreateMessageRequestParams): Result<CreateMessageResult, ServiceError> {
    // MUST throw error when tools/toolChoice provided without capability
    if ((params.tools != null || params.toolChoice != null) && !this.supportsSamplingTools()) {
        return Result.Err<CreateMessageResult, ServiceError>(ServiceError.McpError(ErrorData.invalidParams("tools or toolChoice provided but client does not support sampling tools capability", null)))
    }
    // Validate message structure
    when (val tryResult = params.validate().mapErr({ e -> ServiceError.McpError(ErrorData.invalidParams(e, null)) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CreateMessageResult, ServiceError>(tryResult.errValue()) }
    val result = when (val tryResult = this.sendRequest(ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CreateMessageResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ClientResult.CreateMessageResult -> {
            val (result1) = result
            Result.Ok<CreateMessageResult, ServiceError>(result1)
        }
        else -> Result.Err<CreateMessageResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleServer>.listRoots(): Result<ListRootsResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ServerRequest.ListRootsRequest(ListRootsRequest(method = Result.default(), extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListRootsResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ClientResult.ListRootsResult -> {
            val (result1) = result
            Result.Ok<ListRootsResult, ServiceError>(result1)
        }
        else -> Result.Err<ListRootsResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleServer>.createElicitation(params: CreateElicitationRequestParams): Result<CreateElicitationResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ServerRequest.CreateElicitationRequest(CreateElicitationRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CreateElicitationResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ClientResult.CreateElicitationResult -> {
            val (result1) = result
            Result.Ok<CreateElicitationResult, ServiceError>(result1)
        }
        else -> Result.Err<CreateElicitationResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleServer>.createElicitationWithTimeout(params: CreateElicitationRequestParams, timeout: Duration?): Result<CreateElicitationResult, ServiceError> {
    val request = ServerRequest.CreateElicitationRequest(CreateElicitationRequest(method = Result.default(), params = params, extensions = Result.default()))
    val options = PeerRequestOptions(timeout = timeout, meta = null)
    val result = when (val tryResult = when (val tryResult = this.sendRequestWithOption(request, options)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CreateElicitationResult, ServiceError>(tryResult.errValue()) }.awaitResponse()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CreateElicitationResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ClientResult.CreateElicitationResult -> {
            val (result1) = result
            Result.Ok<CreateElicitationResult, ServiceError>(result1)
        }
        else -> Result.Err<CreateElicitationResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleServer>.notifyUrlElicitationCompleted(params: ElicitationResponseNotificationParam): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ServerNotification.ElicitationCompletionNotification(ElicitationCompletionNotification(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleServer>.notifyCancelled(params: CancelledNotificationParam): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ServerNotification.CancelledNotification(CancelledNotification(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleServer>.notifyProgress(params: ProgressNotificationParam): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ServerNotification.ProgressNotification(ProgressNotification(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleServer>.notifyLoggingMessage(params: LoggingMessageNotificationParam): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ServerNotification.LoggingMessageNotification(LoggingMessageNotification(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleServer>.notifyResourceUpdated(params: ResourceUpdatedNotificationParam): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ServerNotification.ResourceUpdatedNotification(ResourceUpdatedNotification(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleServer>.notifyResourceListChanged(): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ServerNotification.ResourceListChangedNotification(ResourceListChangedNotification(method = Result.default(), extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleServer>.notifyToolListChanged(): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ServerNotification.ToolListChangedNotification(ToolListChangedNotification(method = Result.default(), extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleServer>.notifyPromptListChanged(): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ServerNotification.PromptListChangedNotification(PromptListChangedNotification(method = Result.default(), extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

// =============================================================================
// ELICITATION CONVENIENCE METHODS
// These methods are specific to server role and provide typed elicitation functionality
// =============================================================================

/**
 * Errors that can occur during typed elicitation operations
 */
public sealed class ElicitationError {
    /**
     * The elicitation request failed at the service level
     */
    public data class Service(public var value: ServiceError) : ElicitationError()
    /**
     * User explicitly declined to provide the requested information
     * This indicates a conscious decision by the user to reject the request
     * (e.g., clicked "Reject", "Decline", "No", etc.)
     */
    public data object UserDeclined : ElicitationError()
    /**
     * User dismissed the request without making an explicit choice
     * This indicates the user cancelled without explicitly declining
     * (e.g., closed dialog, clicked outside, pressed Escape, etc.)
     */
    public data object UserCancelled : ElicitationError()
    /**
     * The response data could not be parsed into the requested type
     */
    public data class ParseError(public var error: Error, public var data: Value) : ElicitationError()
    /**
     * No response content was provided by the user
     */
    public data object NoContent : ElicitationError()
    /**
     * Client does not support elicitation capability
     */
    public data object CapabilityNotSupported : ElicitationError()
}

/**
 * Marker trait to ensure that elicitation types generate object-type JSON schemas.
 *
 * This trait provides compile-time safety to ensure that types used with
 * `elicit<T>()` methods will generate JSON schemas of type "object", which
 * aligns with MCP client expectations for structured data input.
 *
 * # Type Safety Rationale
 *
 * MCP clients typically expect JSON objects for elicitation schemas to
 * provide structured forms and validation. This trait prevents common
 * mistakes like:
 *
 * ```compile_fail
 * // These would not compile due to missing ElicitationSafe bound:
 * let name: String = server.elicit("Enter name").await?;        // Primitive
 * let items: Vec<i32> = server.elicit("Enter items").await?;    // Array
 * ```
 */
public interface ElicitationSafe : JsonSchema

public sealed class ElicitationMode {
    public data object Form : ElicitationMode()
    public data object Url : ElicitationMode()

    public fun rustEquals(other: ElicitationMode): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Form -> 0
        Url -> 1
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

/**
 * Check if the client supports elicitation capability
 *
 * Returns true if the client declared elicitation capability during initialization,
 * false otherwise. According to MCP 2025-06-18 specification, clients that support
 * elicitation MUST declare the capability during initialization.
 */
public fun Peer<RoleServer>.supportedElicitationModes(): MutableSet<ElicitationMode> =
    when (val matchVal = this.peerInfo()) {
        null -> {
            mutableSetOf()
        }
        else -> {
            val clientInfo = matchVal
            when (val matchVal1 = clientInfo.capabilities.elicitation) {
                null -> {
                    mutableSetOf()
                }
                else -> {
                    val elicitCapability = matchVal1
                    val modes = mutableSetOf()
                    // Backward compatibility: if neither form nor url is specified, assume form
                    if (elicitCapability.form == null && elicitCapability.url == null) {
                        modes.add(ElicitationMode.Form)
                    } else {
                        if (elicitCapability.form != null) {
                            modes.add(ElicitationMode.Form)
                        }
                        if (elicitCapability.url != null) {
                            modes.add(ElicitationMode.Url)
                        }
                    }
                    modes
                }
            }
        }
    }

/**
 * Request typed data from the user with automatic schema generation.
 *
 * This method automatically generates the JSON schema from the Rust type using `schemars`,
 * eliminating the need to manually create schemas. The response is automatically parsed
 * into the requested type.
 *
 * **Requires the `elicitation` feature to be enabled.**
 *
 * # Type Requirements
 * The type `T` must implement:
 * - `schemars.JsonSchema` - for automatic schema generation
 * - `serde.Deserialize` - for parsing the response
 *
 * # Arguments
 * * `message` - The prompt message for the user
 *
 * # Returns
 * * `Ok(Some(data))` if user provided valid data that matches type T
 * * `Err(ElicitationError.UserDeclined)` if user explicitly declined the request
 * * `Err(ElicitationError.UserCancelled)` if user cancelled/dismissed the request
 * * `Err(ElicitationError.ParseError ( .. ))` if response data couldn't be parsed into type T
 * * `Err(ElicitationError.NoContent)` if no response content was provided
 * * `Err(ElicitationError.Service(_))` if the underlying service call failed
 *
 * # Example
 *
 * Add to your `Cargo.toml`:
 * ```toml
 * [dependencies]
 * rmcp = { version = "0.3", features = ["elicitation"] }
 * serde = { version = "1.0", features = ["derive"] }
 * schemars = "1.0"
 * ```
 *
 * ```kotlin
 * open class UserProfile(
 *     @schemars(description = "Full name")
 *     public var name: String,
 *     @schemars(description = "Email address")
 *     public var email: String,
 *     @schemars(description = "Age")
 *     public var age: UByte,
 * )
 * // Mark as safe for elicitation (generates object schema)
 * elicitSafe(UserProfile)
 * run {
 *     val matchVal = peer.elicit<UserProfile>("Please enter your profile information")
 *     when {
 *         matchVal is Ok && matchVal.value != null -> {
 *             val profile = matchVal.value
 *             println("Name: ${profile.name}, Email: ${profile.email}, Age: ${profile.age}")
 *         }
 *         matchVal is Ok && matchVal.value == null -> {
 *             val (None) = matchVal
 *             println("User provided no content")
 *         }
 *         matchVal is Err && matchVal.value == ElicitationError.UserDeclined -> {
 *             println("User explicitly declined to provide information")
 *             // Handle explicit decline - perhaps offer alternatives
 *         }
 *         matchVal is Err && matchVal.value == ElicitationError.UserCancelled -> {
 *             println("User cancelled the request")
 *             // Handle cancellation - perhaps prompt again later
 *         }
 *         matchVal is Err && matchVal.value is ElicitationError.ParseError -> {
 *             val error = (matchVal.value as ElicitationError.ParseError).error
 *             val data = (matchVal.value as ElicitationError.ParseError).data
 *             println("Failed to parse response: $error\nData: $data")
 *         }
 *         else -> {
 *             val (e) = matchVal as Err
 *             return Result.failure(e.into())
 *         }
 *     }
 * }
 * ```
 */
public fun <T> Peer<RoleServer>.elicit(message: Any): Result<T?, ElicitationError> where T : ElicitationSafe, T : Deserialize = this.elicitWithTimeout(message, null)

/**
 * Request typed data from the user with custom timeout.
 *
 * Same as `elicit()` but allows specifying a custom timeout for the request.
 * If the user doesn't respond within the timeout, the request will be cancelled.
 *
 * # Arguments
 * * `message` - The prompt message for the user
 * * `timeout` - Optional timeout duration. If None, uses default timeout behavior
 *
 * # Returns
 * Same as `elicit()` but may also return `ServiceError.Timeout` if timeout expires
 *
 * # Example
 * ```kotlin
 * open class QuickResponse(public var answer: String)
 * // Mark as safe for elicitation
 * elicitSafe(QuickResponse)
 * // Give user 30 seconds to respond
 * val timeout = Duration.fromSecs(30)
 * run {
 *     val matchVal = peer.elicitWithTimeout<QuickResponse>("Quick question - what's your answer?", timeout)
 *     when {
 *         matchVal is Ok && matchVal.value != null -> {
 *             val response = matchVal.value
 *             println("Got answer: ${response.answer}")
 *         }
 *         matchVal is Ok && matchVal.value == null -> {
 *             val (None) = matchVal
 *             println("User provided no content")
 *         }
 *         matchVal is Err && matchVal.value == ElicitationError.UserDeclined -> {
 *             println("User explicitly declined")
 *             // Handle explicit decline
 *         }
 *         matchVal is Err && matchVal.value == ElicitationError.UserCancelled -> {
 *             println("User cancelled/dismissed")
 *             // Handle cancellation
 *         }
 *         matchVal is Err && matchVal.value is ElicitationError.Service && (matchVal.value as ElicitationError.Service).value is ServiceError.Timeout -> {
 *             println("User didn't respond in time")
 *         }
 *         else -> {
 *             val (e) = matchVal as Err
 *             return Result.failure(e.into())
 *         }
 *     }
 * }
 * ```
 */
public fun <T> Peer<RoleServer>.elicitWithTimeout(message: Any, timeout: Duration?): Result<T?, ElicitationError> where T : ElicitationSafe, T : Deserialize {
    // Check if client supports form elicitation capability
    if (!this.supportedElicitationModes().contains(ElicitationMode.Form)) {
        return Result.Err<T?, ElicitationError>(ElicitationError.CapabilityNotSupported)
    }
    // Generate schema automatically from type
    val schema =
        when (val tryResult = ElicitationSchema.fromType<T>().mapErr({ e ->
            ElicitationError.Service(ServiceError.McpError(ErrorData.invalidParams("Invalid schema for type " + ("Peer").toString() + ": " + (e).toString(), null)))
        })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<T?, ElicitationError>(tryResult.errValue()) }
    val response = when (val tryResult = this.createElicitationWithTimeout(CreateElicitationRequestParams.FormElicitationParams(meta = null, message = message.into(), requestedSchema = schema), timeout)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<T?, ElicitationError>(tryResult.errValue()) }
    return when (response.action) {
        ElicitationAction.Accept -> {
            when (val matchVal = response.content) {
                null -> {
                    Result.Err<T?, ElicitationError>(ElicitationError.NoContent)
                }
                else -> {
                    val value = matchVal
                    run {
                        val matchVal1 = fromValue<T>(value.clone())
                        when (matchVal1) { is Result.Ok<*, *> -> {
                            val parsed = matchVal1.okValue()
                            Result.Ok<T?, ElicitationError>(parsed)
                        }; is Result.Err<*, *> -> {
                            val error = matchVal1.errValue()
                            Result.Err<T?, ElicitationError>(ElicitationError.ParseError(error = error, data = value))
                        } }
                    }
                }
            }
        }
        ElicitationAction.Decline -> Result.Err<T?, ElicitationError>(ElicitationError.UserDeclined)
        ElicitationAction.Cancel -> Result.Err<T?, ElicitationError>(ElicitationError.UserCancelled)
    }
}

/**
 * Request the user to visit a URL and confirm completion.
 *
 * This method sends a URL elicitation request to the client, prompting the user
 * to visit the specified URL and confirm completion. It returns the user's action
 * (accept/decline/cancel) without any additional data.
 * **Requires the `elicitation` feature to be enabled.**
 *
 * # Arguments
 * * `message` - The prompt message for the user
 * * `url` - The URL the user is requested to visit
 * * `elicitationId` - A unique identifier for this elicitation request
 * # Returns
 * * `Ok(action)` indicating the user's response action
 * * `Err(ElicitationError.CapabilityNotSupported)` if client does not support elicitation via URL
 * * `Err(ElicitationError.Service(_))` if the underlying service call failed
 * # Example
 * ```kotlin
 * fun example(peer: Peer<RoleServer>): Result<Unit> {
 *     val elicitResult = peer.elicitUrl("Please visit the following URL to complete the action", Url.parse("https://example.com/completeAction").getOrElse { return Result.failure(it) }, "elicit123").getOrElse { return Result.failure(it) }
 *     when (elicitResult) {
 *         ElicitationAction.Accept -> {
 *             println("User accepted and confirmed completion")
 *         }
 *         ElicitationAction.Decline -> {
 *             println("User declined the request")
 *         }
 *         ElicitationAction.Cancel -> {
 *             println("User cancelled/dismissed the request")
 *         }
 *     }
 *     return Result.success(Unit)
 * }
 * ```
 */
public fun Peer<RoleServer>.elicitUrl(message: Any, url: Any, elicitationId: Any): Result<ElicitationAction, ElicitationError> = this.elicitUrlWithTimeout(message, url, elicitationId, null)

/**
 * Request the user to visit a URL and confirm completion.
 *
 * Same as `elicitUrl()` but allows specifying a custom timeout for the request.
 *
 * # Arguments
 * * `message` - The prompt message for the user
 * * `url` - The URL the user is requested to visit
 * * `elicitationId` - A unique identifier for this elicitation request
 * * `timeout` - Optional timeout duration. If None, uses default timeout behavior
 * # Returns
 * * `Ok(action)` indicating the user's response action
 * * `Err(ElicitationError.CapabilityNotSupported)` if client does not support elicitation via URL
 * * `Err(ElicitationError.Service(_))` if the underlying service call failed
 * # Example
 * ```kotlin
 * import rmcp.*
 *
 * fun example(peer: Peer<RoleServer>): Result<Unit> {
 *     val elicitResult = peer.elicitUrlWithTimeout("Please visit the following URL to complete the action", Url.parse("https://example.com/completeAction").getOrElse { return Result.failure(it) }, "elicit123", Duration.fromSecs(30)).getOrElse { return Result.failure(it) }
 *     when (elicitResult) {
 *         ElicitationAction.Accept -> {
 *             println("User accepted and confirmed completion")
 *         }
 *         ElicitationAction.Decline -> {
 *             println("User declined the request")
 *         }
 *         ElicitationAction.Cancel -> {
 *             println("User cancelled/dismissed the request")
 *         }
 *     }
 *     return Result.success(Unit)
 * }
 * ```
 */
public fun Peer<RoleServer>.elicitUrlWithTimeout(message: Any, url: Any, elicitationId: Any, timeout: Duration?): Result<ElicitationAction, ElicitationError> {
    // Check if client supports url elicitation
    if (!this.supportedElicitationModes().contains(ElicitationMode.Url)) {
        return Result.Err<ElicitationAction, ElicitationError>(ElicitationError.CapabilityNotSupported)
    }
    val action = when (val tryResult = this.createElicitationWithTimeout(CreateElicitationRequestParams.UrlElicitationParams(meta = null, message = message.into(), url = url.into().toString(), elicitationId = elicitationId.into()), timeout)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ElicitationAction, ElicitationError>(tryResult.errValue()) }.action
    return Result.Ok<ElicitationAction, ElicitationError>(action)
}

public const val CFG_FEATURE_ELICITATION: Boolean = true

private const val ELICIT_SAFE_TEMPLATE: String = "\$(class service.ElicitationSafe forLoop \$t {}) *"

/**
 * Macro to mark types as safe for elicitation by verifying they generate object schemas.
 *
 * This macro automatically implements the `ElicitationSafe` trait for struct types
 * that should be used with `elicit<T>()` methods.
 *
 * # Example
 *
 * ```kotlin
 * import rmcp.elicitSafe
 * import schemars.JsonSchema
 * import serde.Deserialize
 * import serde.Serialize
 *
 * open class UserProfile(public var name: String, public var email: String)
 * elicitSafe(UserProfile)
 * // Now safe to use in async context:
 * // let profile: UserProfile = server.elicit("Enter profile").await?;
 * ```
 */

public fun elicitSafe(t: String = ""): String =
    if (CFG_FEATURE_ELICITATION) {
        ELICIT_SAFE_TEMPLATE.replace("\$t", t)
    } else {
        ""
    }
