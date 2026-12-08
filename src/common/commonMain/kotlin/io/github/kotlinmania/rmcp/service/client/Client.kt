// port-lint: source service/client.rs
package io.github.kotlinmania.rmcp.service.client

import io.github.kotlinmania.rmcp.model.ArgumentInfo
import io.github.kotlinmania.rmcp.model.CallToolRequest
import io.github.kotlinmania.rmcp.model.CallToolRequestParams
import io.github.kotlinmania.rmcp.model.CallToolResult
import io.github.kotlinmania.rmcp.model.CancelledNotification
import io.github.kotlinmania.rmcp.model.CancelledNotificationParam
import io.github.kotlinmania.rmcp.model.ClientInfo
import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ClientNotification
import io.github.kotlinmania.rmcp.model.ClientRequest
import io.github.kotlinmania.rmcp.model.ClientResult
import io.github.kotlinmania.rmcp.model.CompleteRequest
import io.github.kotlinmania.rmcp.model.CompleteRequestParams
import io.github.kotlinmania.rmcp.model.CompleteResult
import io.github.kotlinmania.rmcp.model.CompletionContext
import io.github.kotlinmania.rmcp.model.CompletionInfo
import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.model.GetPromptRequest
import io.github.kotlinmania.rmcp.model.GetPromptRequestParams
import io.github.kotlinmania.rmcp.model.GetPromptResult
import io.github.kotlinmania.rmcp.model.InitializeRequest
import io.github.kotlinmania.rmcp.model.InitializedNotification
import io.github.kotlinmania.rmcp.model.ListPromptsRequest
import io.github.kotlinmania.rmcp.model.ListPromptsResult
import io.github.kotlinmania.rmcp.model.ListResourceTemplatesRequest
import io.github.kotlinmania.rmcp.model.ListResourceTemplatesResult
import io.github.kotlinmania.rmcp.model.ListResourcesRequest
import io.github.kotlinmania.rmcp.model.ListResourcesResult
import io.github.kotlinmania.rmcp.model.ListToolsRequest
import io.github.kotlinmania.rmcp.model.ListToolsResult
import io.github.kotlinmania.rmcp.model.PaginatedRequestParams
import io.github.kotlinmania.rmcp.model.ProgressNotification
import io.github.kotlinmania.rmcp.model.ProgressNotificationParam
import io.github.kotlinmania.rmcp.model.ReadResourceRequest
import io.github.kotlinmania.rmcp.model.ReadResourceRequestParams
import io.github.kotlinmania.rmcp.model.ReadResourceResult
import io.github.kotlinmania.rmcp.model.Reference
import io.github.kotlinmania.rmcp.model.RequestId
import io.github.kotlinmania.rmcp.model.RootsListChangedNotification
import io.github.kotlinmania.rmcp.model.ServerInfo
import io.github.kotlinmania.rmcp.model.ServerJsonRpcMessage
import io.github.kotlinmania.rmcp.model.ServerNotification
import io.github.kotlinmania.rmcp.model.ServerRequest
import io.github.kotlinmania.rmcp.model.ServerResult
import io.github.kotlinmania.rmcp.model.SetLevelRequest
import io.github.kotlinmania.rmcp.model.SetLevelRequestParams
import io.github.kotlinmania.rmcp.model.SubscribeRequest
import io.github.kotlinmania.rmcp.model.SubscribeRequestParams
import io.github.kotlinmania.rmcp.model.UnsubscribeRequest
import io.github.kotlinmania.rmcp.model.UnsubscribeRequestParams
import io.github.kotlinmania.rmcp.model.extension.Extensions
import io.github.kotlinmania.rmcp.model.meta.Meta
import io.github.kotlinmania.rmcp.model.prompt.Prompt
import io.github.kotlinmania.rmcp.model.resource.Resource
import io.github.kotlinmania.rmcp.model.resource.ResourceTemplate
import io.github.kotlinmania.rmcp.model.tool.Tool
import io.github.kotlinmania.rmcp.service.AtomicU32RequestIdProvider
import io.github.kotlinmania.rmcp.service.NotificationContext
import io.github.kotlinmania.rmcp.service.Peer
import io.github.kotlinmania.rmcp.service.RunningService
import io.github.kotlinmania.rmcp.service.Service
import io.github.kotlinmania.rmcp.service.ServiceError
import io.github.kotlinmania.rmcp.service.ServiceRole
import io.github.kotlinmania.rmcp.service.serveInner
import io.github.kotlinmania.rmcp.transport.DynamicTransportError
import io.github.kotlinmania.rmcp.transport.IntoTransport
import io.github.kotlinmania.rmcp.transport.Transport
import io.github.kotlinmania.rmcp.transport.intoTransport
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

public typealias Req = ClientRequest

public typealias Resp = ClientResult

public typealias Not = ClientNotification

public typealias PeerReq = ServerRequest

public typealias PeerResp = ServerResult

public typealias PeerNot = ServerNotification

public typealias Info = ClientInfo

public typealias PeerInfo = ServerInfo

public typealias InitializeError = ClientInitializeError

/**
 * It represents the error that may occur when serving the client.
 *
 * if you want to handle the error, you can use `serveClientWithCt` or `serveClient` with `Result<RunningService<RoleClient, S>, ClientError>`
 */
public sealed class ClientInitializeError {
    public data class ExpectedInitResponse(public var value: ServerJsonRpcMessage?) : ClientInitializeError()
    public data class ExpectedInitResult(public var value: ServerResult?) : ClientInitializeError()
    public data class ConflictInitResponseId(public var field0: RequestId, public var field1: RequestId) : ClientInitializeError()
    public data class ConnectionClosed(public var value: String) : ClientInitializeError()
    public data class TransportError(public var error: DynamicTransportError, public var context: String) : ClientInitializeError()
    public data class JsonRpcError(public var value: ErrorData) : ClientInitializeError()
    public data object Cancelled : ClientInitializeError()

    public companion object {
        public fun <Error, T : Transport<RoleClient, Error>> transport(error: Error, context: Any): ClientInitializeError = ClientInitializeError.TransportError(error = DynamicTransportError.new<T>(error), context = context.into())
    }
}

/**
 * Helper function to get the next message from the stream
 */
public fun <Error, T> expectNextMessage(transport: T, context: String): Result<ServerJsonRpcMessage, ClientInitializeError> where T : Transport<RoleClient, Error> = transport.receive().okOrElse({ ClientInitializeError.ConnectionClosed(context.toString()) })

/**
 * Helper function to expect a response from the stream
 */
public fun <Error, T, S> expectResponse(transport: T, context: String, service: S, peer: Peer<RoleClient>): Result<Pair<ServerResult, RequestId>, ClientInitializeError> where T : Transport<RoleClient, Error>, S : Service<RoleClient> {
    while (true) {
        val message = when (val tryResult = expectNextMessage(transport, context)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Pair<ServerResult, RequestId>, ClientInitializeError>(tryResult.errValue()) }
        when {
            // Expected message to complete the initialization
            message is ServerJsonRpcMessage.Response<*, *, *> -> {
                val id = message.value.id
                val result = message.value.result
                break
            }
            // Handle JSON-RPC error responses
            message is ServerJsonRpcMessage.Error -> {
                val (error) = message
                break
            }
            // Server could send logging messages before handshake
            message is ServerJsonRpcMessage.Notification -> {
                val (notification) = message
                val logging = notification.notification ?: run {
                    warn(notification, "Received unexpected message")
                    continue
                }
                var context1 = NotificationContext(peer = peer.clone(), meta = Meta.default(), extensions = Extensions.default())
                when (val matchVal = logging.extensions.getMut<Meta>()) {
                    null -> {}
                    else -> {
                        val meta = matchVal
                        swap(context1.meta, meta)
                    }
                }
                swap(context1.extensions, logging.extensions)
                when (val matchVal1 = service.handleNotification(notification.notification, context1)) {
                    is Result.Err<*, *> -> {
                        val error1 = matchVal1.errValue()
                        warn(error1, "Handle logging before handshake failed.")
                    }
                    else -> {}
                }
            }
            // Server could send pings before handshake
            message is ServerJsonRpcMessage.Request && when (val matchVal2 = message.value.request) {
                is ServerRequest.PingRequest -> true
                else -> false
            } -> {
                val (request) = message
                trace("Received ping request. Ignored.")
            }
            // Server SHOULD NOT send any other messages before handshake. We ignore them anyway
            else -> warn(message, "Received unexpected message")
        }
    }
}

public open class RoleClient : ServiceRole<ClientRequest, ClientResult, ClientNotification, ServerRequest, ServerResult, ServerNotification, ClientInitializeError, ClientInfo, ServerInfo> {
    public open fun clone(): RoleClient = RoleClient()

    public companion object {
        public val IS_CLIENT: Boolean = true
    }
}

public typealias ServerSink = Peer<RoleClient>

public fun <S : Service<RoleClient>, T, E, A> S.serveWithCt(transport: T, ct: CancellationToken): Future<Result<RunningService<RoleClient, S>, ClientInitializeError>> where T : IntoTransport<RoleClient, E, A>, E : Error = serveClientWithCt(this, transport, ct)

public fun <S, T, E, A> serveClient(service: S, transport: T): Result<RunningService<RoleClient, S>, ClientInitializeError> where S : Service<RoleClient>, T : IntoTransport<RoleClient, E, A>, E : Error = serveClientWithCt(service, transport, Default.default())

public fun <S, T, E, A> serveClientWithCt(service: S, transport: T, ct: CancellationToken): Result<RunningService<RoleClient, S>, ClientInitializeError> where S : Service<RoleClient>, T : IntoTransport<RoleClient, E, A>, E : Error = select(result, serveClientWithCtInner, service, transport, intoTransport, ct, clone, result, ct, cancelled, Err, ClientInitializeError, Cancelled)

public fun <Error, S, T> serveClientWithCtInner(service: S, transport: T, ct: CancellationToken): Result<RunningService<RoleClient, S>, ClientInitializeError> where S : Service<RoleClient>, T : Transport<RoleClient, Error> {
    val transport1 = transport.intoTransport()
    val idProvider = AtomicU32RequestIdProvider.default()
    // service
    val id = idProvider.nextRequestId()
    val initRequest = InitializeRequest(method = Result.default(), params = service.getInfo(), extensions = Result.default())
    when (val tryResult = transport1.send(ClientJsonRpcMessage.request(ClientRequest.InitializeRequest(initRequest), id.clone())).mapErr({ error -> ClientInitializeError.TransportError(error = DynamicTransportError.new<T>(error), context = "send initialize request".into()) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RunningService<RoleClient, S>, ClientInitializeError>(tryResult.errValue()) }
    val (peer, peerRx) = Peer.new(idProvider, null)
    val (response, responseId) = when (val tryResult = expectResponse(transport1, "initialize response", service, peer.clone())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RunningService<RoleClient, S>, ClientInitializeError>(tryResult.errValue()) }
    if (id != responseId) {
        return Result.Err<RunningService<RoleClient, S>, ClientInitializeError>(ClientInitializeError.ConflictInitResponseId(id, responseId))
    }
    val initializeResult = response ?: return Result.Err<RunningService<RoleClient, S>, ClientInitializeError>(ClientInitializeError.ExpectedInitResult(response))
    peer.setPeerInfo(initializeResult)
    // send notification
    val notification = ClientJsonRpcMessage.notification(ClientNotification.InitializedNotification(InitializedNotification(method = Result.default(), extensions = Result.default())))
    when (val tryResult = transport1.send(notification).mapErr({ error ->
        ClientInitializeError.transport<T>(error, "send initialized notification")
    })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RunningService<RoleClient, S>, ClientInitializeError>(tryResult.errValue()) }
    return Result.Ok<RunningService<RoleClient, S>, ClientInitializeError>(serveInner(service, transport1, peer, peerRx, ct))
}

public fun Peer<RoleClient>.complete(params: CompleteRequestParams): Result<CompleteResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.CompleteRequest(CompleteRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CompleteResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.CompleteResult -> {
            val (result1) = result
            Result.Ok<CompleteResult, ServiceError>(result1)
        }
        else -> Result.Err<CompleteResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.setLevel(params: SetLevelRequestParams): Result<Unit, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.SetLevelRequest(SetLevelRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.EmptyResult -> Result.Ok<Unit, ServiceError>(Unit)
        else -> Result.Err<Unit, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.getPrompt(params: GetPromptRequestParams): Result<GetPromptResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.GetPromptRequest(GetPromptRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<GetPromptResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.GetPromptResult -> {
            val (result1) = result
            Result.Ok<GetPromptResult, ServiceError>(result1)
        }
        else -> Result.Err<GetPromptResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.listPrompts(params: PaginatedRequestParams?): Result<ListPromptsResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.ListPromptsRequest(ListPromptsRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListPromptsResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.ListPromptsResult -> {
            val (result1) = result
            Result.Ok<ListPromptsResult, ServiceError>(result1)
        }
        else -> Result.Err<ListPromptsResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.listResources(params: PaginatedRequestParams?): Result<ListResourcesResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.ListResourcesRequest(ListResourcesRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListResourcesResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.ListResourcesResult -> {
            val (result1) = result
            Result.Ok<ListResourcesResult, ServiceError>(result1)
        }
        else -> Result.Err<ListResourcesResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.listResourceTemplates(params: PaginatedRequestParams?): Result<ListResourceTemplatesResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.ListResourceTemplatesRequest(ListResourceTemplatesRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListResourceTemplatesResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.ListResourceTemplatesResult -> {
            val (result1) = result
            Result.Ok<ListResourceTemplatesResult, ServiceError>(result1)
        }
        else -> Result.Err<ListResourceTemplatesResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.readResource(params: ReadResourceRequestParams): Result<ReadResourceResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.ReadResourceRequest(ReadResourceRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ReadResourceResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.ReadResourceResult -> {
            val (result1) = result
            Result.Ok<ReadResourceResult, ServiceError>(result1)
        }
        else -> Result.Err<ReadResourceResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.subscribe(params: SubscribeRequestParams): Result<Unit, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.SubscribeRequest(SubscribeRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.EmptyResult -> Result.Ok<Unit, ServiceError>(Unit)
        else -> Result.Err<Unit, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.unsubscribe(params: UnsubscribeRequestParams): Result<Unit, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.UnsubscribeRequest(UnsubscribeRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.EmptyResult -> Result.Ok<Unit, ServiceError>(Unit)
        else -> Result.Err<Unit, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.callTool(params: CallToolRequestParams): Result<CallToolResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.CallToolRequest(CallToolRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CallToolResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.CallToolResult -> {
            val (result1) = result
            Result.Ok<CallToolResult, ServiceError>(result1)
        }
        else -> Result.Err<CallToolResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.listTools(params: PaginatedRequestParams?): Result<ListToolsResult, ServiceError> {
    val result = when (val tryResult = this.sendRequest(ClientRequest.ListToolsRequest(ListToolsRequest(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListToolsResult, ServiceError>(tryResult.errValue()) }
    return when (result) {
        is ServerResult.ListToolsResult -> {
            val (result1) = result
            Result.Ok<ListToolsResult, ServiceError>(result1)
        }
        else -> Result.Err<ListToolsResult, ServiceError>(ServiceError.UnexpectedResponse)
    }
}

public fun Peer<RoleClient>.notifyCancelled(params: CancelledNotificationParam): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ClientNotification.CancelledNotification(CancelledNotification(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleClient>.notifyProgress(params: ProgressNotificationParam): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ClientNotification.ProgressNotification(ProgressNotification(method = Result.default(), params = params, extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleClient>.notifyInitialized(): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ClientNotification.InitializedNotification(InitializedNotification(method = Result.default(), extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

public fun Peer<RoleClient>.notifyRootsListChanged(): Result<Unit, ServiceError> {
    when (val tryResult = this.sendNotification(ClientNotification.RootsListChangedNotification(RootsListChangedNotification(method = Result.default(), extensions = Result.default())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ServiceError>(tryResult.errValue()) }
    return Result.Ok<Unit, ServiceError>(Unit)
}

/**
 * A wrapper method for [Peer.RoleClient.listTools].
 *
 * This function will call [Peer.RoleClient.listTools] multiple times until all tools are listed.
 */
public fun Peer<RoleClient>.listAllTools(): Result<List<Tool>, ServiceError> {
    val tools = mutableListOf<Tool>()
    var cursor = null
    while (true) {
        val result = when (val tryResult = this.listTools(PaginatedRequestParams(meta = null, cursor = cursor))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<List<Tool>, ServiceError>(tryResult.errValue()) }
        tools.extend(result.tools)
        cursor = result.nextCursor
        if (cursor == null) {
            break
        }
    }
    return Result.Ok<List<Tool>, ServiceError>(tools)
}

/**
 * A wrapper method for [Peer.RoleClient.listPrompts].
 *
 * This function will call [Peer.RoleClient.listPrompts] multiple times until all prompts are listed.
 */
public fun Peer<RoleClient>.listAllPrompts(): Result<List<Prompt>, ServiceError> {
    val prompts = mutableListOf<Prompt>()
    var cursor = null
    while (true) {
        val result = when (val tryResult = this.listPrompts(PaginatedRequestParams(meta = null, cursor = cursor))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<List<Prompt>, ServiceError>(tryResult.errValue()) }
        prompts.extend(result.prompts)
        cursor = result.nextCursor
        if (cursor == null) {
            break
        }
    }
    return Result.Ok<List<Prompt>, ServiceError>(prompts)
}

/**
 * A wrapper method for [Peer.RoleClient.listResources].
 *
 * This function will call [Peer.RoleClient.listResources] multiple times until all resources are listed.
 */
public fun Peer<RoleClient>.listAllResources(): Result<List<Resource>, ServiceError> {
    val resources = mutableListOf<Resource>()
    var cursor = null
    while (true) {
        val result = when (val tryResult = this.listResources(PaginatedRequestParams(meta = null, cursor = cursor))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<List<Resource>, ServiceError>(tryResult.errValue()) }
        resources.extend(result.resources)
        cursor = result.nextCursor
        if (cursor == null) {
            break
        }
    }
    return Result.Ok<List<Resource>, ServiceError>(resources)
}

/**
 * A wrapper method for [Peer.RoleClient.listResourceTemplates].
 *
 * This function will call [Peer.RoleClient.listResourceTemplates] multiple times until all resource templates are listed.
 */
public fun Peer<RoleClient>.listAllResourceTemplates(): Result<List<ResourceTemplate>, ServiceError> {
    val resourceTemplates = mutableListOf<ResourceTemplate>()
    var cursor = null
    while (true) {
        val result = when (val tryResult = this.listResourceTemplates(PaginatedRequestParams(meta = null, cursor = cursor))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<List<ResourceTemplate>, ServiceError>(tryResult.errValue()) }
        resourceTemplates.extend(result.resourceTemplates)
        cursor = result.nextCursor
        if (cursor == null) {
            break
        }
    }
    return Result.Ok<List<ResourceTemplate>, ServiceError>(resourceTemplates)
}

/**
 * Convenient method to get completion suggestions for a prompt argument
 *
 * # Arguments
 * * `promptName` - Name of the prompt being completed
 * * `argumentName` - Name of the argument being completed
 * * `currentValue` - Current partial value of the argument
 * * `context` - Optional context with previously resolved arguments
 *
 * # Returns
 * CompletionInfo with suggestions for the specified prompt argument
 */
public fun Peer<RoleClient>.completePromptArgument(promptName: Any, argumentName: Any, currentValue: Any, context: CompletionContext?): Result<CompletionInfo, ServiceError> {
    val request = CompleteRequestParams(meta = null, ref = Reference.forPrompt(promptName), argument = ArgumentInfo(name = argumentName.into(), value = currentValue.into()), context = context)
    val result = when (val tryResult = this.complete(request)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CompletionInfo, ServiceError>(tryResult.errValue()) }
    return Result.Ok<CompletionInfo, ServiceError>(result.completion)
}

/**
 * Convenient method to get completion suggestions for a resource URI argument
 *
 * # Arguments
 * * `uriTemplate` - URI template pattern being completed
 * * `argumentName` - Name of the URI parameter being completed
 * * `currentValue` - Current partial value of the parameter
 * * `context` - Optional context with previously resolved arguments
 *
 * # Returns
 * CompletionInfo with suggestions for the specified resource URI argument
 */
public fun Peer<RoleClient>.completeResourceArgument(uriTemplate: Any, argumentName: Any, currentValue: Any, context: CompletionContext?): Result<CompletionInfo, ServiceError> {
    val request = CompleteRequestParams(meta = null, ref = Reference.forResource(uriTemplate), argument = ArgumentInfo(name = argumentName.into(), value = currentValue.into()), context = context)
    val result = when (val tryResult = this.complete(request)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CompletionInfo, ServiceError>(tryResult.errValue()) }
    return Result.Ok<CompletionInfo, ServiceError>(result.completion)
}

/**
 * Simple completion for a prompt argument without context
 *
 * This is a convenience wrapper around `completePromptArgument` for
 * simple completion scenarios that don't require context awareness.
 */
public fun Peer<RoleClient>.completePromptSimple(promptName: Any, argumentName: Any, currentValue: Any): Result<List<String>, ServiceError> {
    val completion = when (val tryResult = this.completePromptArgument(promptName, argumentName, currentValue, null)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<List<String>, ServiceError>(tryResult.errValue()) }
    return Result.Ok<List<String>, ServiceError>(completion.values)
}

/**
 * Simple completion for a resource URI argument without context
 *
 * This is a convenience wrapper around `completeResourceArgument` for
 * simple completion scenarios that don't require context awareness.
 */
public fun Peer<RoleClient>.completeResourceSimple(uriTemplate: Any, argumentName: Any, currentValue: Any): Result<List<String>, ServiceError> {
    val completion = when (val tryResult = this.completeResourceArgument(uriTemplate, argumentName, currentValue, null)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<List<String>, ServiceError>(tryResult.errValue()) }
    return Result.Ok<List<String>, ServiceError>(completion.values)
}
