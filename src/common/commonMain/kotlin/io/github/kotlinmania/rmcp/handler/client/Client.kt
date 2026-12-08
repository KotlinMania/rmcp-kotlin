// port-lint: source handler/client.rs
package io.github.kotlinmania.rmcp.handler.client

import io.github.kotlinmania.rmcp.model.CancelledNotificationParam
import io.github.kotlinmania.rmcp.model.ClientInfo
import io.github.kotlinmania.rmcp.model.ClientResult
import io.github.kotlinmania.rmcp.model.CreateElicitationRequestParams
import io.github.kotlinmania.rmcp.model.CreateElicitationResult
import io.github.kotlinmania.rmcp.model.CreateMessageRequestMethod
import io.github.kotlinmania.rmcp.model.CreateMessageRequestParams
import io.github.kotlinmania.rmcp.model.CreateMessageResult
import io.github.kotlinmania.rmcp.model.CustomNotification
import io.github.kotlinmania.rmcp.model.CustomRequest
import io.github.kotlinmania.rmcp.model.CustomResult
import io.github.kotlinmania.rmcp.model.ElicitationAction
import io.github.kotlinmania.rmcp.model.ElicitationResponseNotificationParam
import io.github.kotlinmania.rmcp.model.ErrorCode
import io.github.kotlinmania.rmcp.model.ListRootsResult
import io.github.kotlinmania.rmcp.model.LoggingMessageNotificationParam
import io.github.kotlinmania.rmcp.model.ProgressNotificationParam
import io.github.kotlinmania.rmcp.model.ResourceUpdatedNotificationParam
import io.github.kotlinmania.rmcp.service.NotificationContext
import io.github.kotlinmania.rmcp.service.RequestContext
import io.github.kotlinmania.rmcp.service.client.RoleClient
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rmcp.model.ErrorData as McpError

public fun <H : ClientHandler> H.handleRequest(request: PeerReq, context: RequestContext<RoleClient>): Result<Resp, McpError> =
    when (request) {
        is ServerRequest.PingRequest -> this.ping(context).map(ClientResult::empty)
        is ServerRequest.CreateMessageRequest -> {
            val (request1) = request
            this.createMessage(request1.params, context).map({ ClientResult.CreateMessageResult(it) })
        }
        is ServerRequest.ListRootsRequest -> this.listRoots(context).map({ ClientResult.ListRootsResult(it) })
        is ServerRequest.CreateElicitationRequest -> {
            val (request2) = request
            this.createElicitation(request2.params, context).map({ ClientResult.CreateElicitationResult(it) })
        }
        is ServerRequest.CustomRequest -> {
            val (request3) = request
            this.onCustomRequest(request3, context).map({ ClientResult.CustomResult(it) })
        }
    }

public fun <H : ClientHandler> H.handleNotification(notification: PeerNot, context: NotificationContext<RoleClient>): Result<Unit, McpError> {
    when (notification) {
        is ServerNotification.CancelledNotification -> {
            val (notification1) = notification
            this.onCancelled(notification1.params, context)
        }
        is ServerNotification.ProgressNotification -> {
            val (notification2) = notification
            this.onProgress(notification2.params, context)
        }
        is ServerNotification.LoggingMessageNotification -> {
            val (notification3) = notification
            this.onLoggingMessage(notification3.params, context)
        }
        is ServerNotification.ResourceUpdatedNotification -> {
            val (notification4) = notification
            this.onResourceUpdated(notification4.params, context)
        }
        is ServerNotification.ResourceListChangedNotification -> {
            this.onResourceListChanged(context)
        }
        is ServerNotification.ToolListChangedNotification -> {
            this.onToolListChanged(context)
        }
        is ServerNotification.PromptListChangedNotification -> {
            this.onPromptListChanged(context)
        }
        is ServerNotification.ElicitationCompletionNotification -> {
            val (notification5) = notification
            this.onUrlElicitationNotificationComplete(notification5.params, context)
        }
        is ServerNotification.CustomNotification -> {
            val (notification6) = notification
            this.onCustomNotification(notification6, context)
        }
    }
    return Result.Ok<Unit, McpError>(Unit)
}

public fun <H : ClientHandler> H.getInfo(): Info = this.getInfo()

public interface ClientHandler {
    public fun ping(context: RequestContext<RoleClient>): Future<Result<Unit, McpError>> = ready(Result.Ok(Unit))

    public fun createMessage(params: CreateMessageRequestParams, context: RequestContext<RoleClient>): Future<Result<CreateMessageResult, McpError>> = ready(Result.Err(McpError.methodNotFound<CreateMessageRequestMethod>()))

    public fun listRoots(context: RequestContext<RoleClient>): Future<Result<ListRootsResult, McpError>> = ready(Result.Ok(ListRootsResult.default()))

    /**
     * Handle an elicitation request from a server asking for user input.
     *
     * This method is called when a server needs interactive input from the user
     * during tool execution. Implementations should present the message to the user,
     * collect their input according to the requested schema, and return the result.
     *
     * # Arguments
     * * `request` - The elicitation request with message and schema
     * * `context` - The request context
     *
     * # Returns
     * The user's response including action (accept/decline/cancel) and optional data
     *
     * # Default Behavior
     * The default implementation automatically declines all elicitation requests.
     * Real clients should override this to provide user interaction.
     *
     * # Example
     * ```rust,ignore
     * use rmcp.model.CreateElicitationRequestParam;
     * use rmcp::{
     *     model.ErrorData as McpError,
     *     model::*,
     *     service::{NotificationContext, RequestContext, RoleClient, Service, ServiceRole},
     * };
     * use rmcp.ClientHandler;
     *
     * impl ClientHandler for MyClient {
     *  async fn createElicitation(
     *     &self,
     *     request: CreateElicitationRequestParam,
     *     context: RequestContext<RoleClient>,
     *  ) -> Result<CreateElicitationResult, McpError> {
     *     match request {
     *         CreateElicitationRequestParam.FormElicitationParam {meta, message, requestedSchema,} => {
     *            // Display message to user and collect input according to requestedSchema
     *           let userInput = getUserInput(message, requestedSchema).await?;
     *          Ok(CreateElicitationResult {
     *             action: ElicitationAction.Accept,
     *              content: Some(userInput),
     *          })
     *         }
     *         CreateElicitationRequestParam.UrlElicitationParam {meta, message, url, elicitationId,} => {
     *           // Open URL in browser for user to complete elicitation
     *           openUrlInBrowser(url).await?;
     *          Ok(CreateElicitationResult {
     *              action: ElicitationAction.Accept,
     *             content: None,
     *             })
     *         }
     *     }
     *  }
     * }
     * ```
     */
    public fun createElicitation(request: CreateElicitationRequestParams, context: RequestContext<RoleClient>): Future<Result<CreateElicitationResult, McpError>> {
        // Default implementation declines all requests - real clients should override this
        return ready(Result.Ok(CreateElicitationResult(action = ElicitationAction.Decline, content = null)))
    }

    public fun onCustomRequest(request: CustomRequest, context: RequestContext<RoleClient>): Future<Result<CustomResult, McpError>> {
        val method = request.method
        return ready(Result.Err(McpError.new(ErrorCode.METHOD_NOT_FOUND, method, null)))
    }

    public fun onCancelled(params: CancelledNotificationParam, context: NotificationContext<RoleClient>): Future<Unit> = ready(Unit)

    public fun onProgress(params: ProgressNotificationParam, context: NotificationContext<RoleClient>): Future<Unit> = ready(Unit)

    public fun onLoggingMessage(params: LoggingMessageNotificationParam, context: NotificationContext<RoleClient>): Future<Unit> = ready(Unit)

    public fun onResourceUpdated(params: ResourceUpdatedNotificationParam, context: NotificationContext<RoleClient>): Future<Unit> = ready(Unit)

    public fun onResourceListChanged(context: NotificationContext<RoleClient>): Future<Unit> = ready(Unit)

    public fun onToolListChanged(context: NotificationContext<RoleClient>): Future<Unit> = ready(Unit)

    public fun onPromptListChanged(context: NotificationContext<RoleClient>): Future<Unit> = ready(Unit)

    public fun onUrlElicitationNotificationComplete(params: ElicitationResponseNotificationParam, context: NotificationContext<RoleClient>): Future<Unit> = ready(Unit)

    public fun onCustomNotification(notification: CustomNotification, context: NotificationContext<RoleClient>): Future<Unit> = ready(Unit)

    public fun getInfo(): ClientInfo = ClientInfo.default()
}

/**
 * Do nothing, with default client info.
 */

/**
 * Do nothing, with a specific client info.
 */
public fun ClientInfo.getInfo(): ClientInfo = this.clone()
