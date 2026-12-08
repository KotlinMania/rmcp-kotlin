// port-lint: source handler/server.rs
package io.github.kotlinmania.rmcp.handler.server

import io.github.kotlinmania.rmcp.model.CallToolRequestMethod
import io.github.kotlinmania.rmcp.model.CallToolRequestParams
import io.github.kotlinmania.rmcp.model.CallToolResult
import io.github.kotlinmania.rmcp.model.CancelTaskMethod
import io.github.kotlinmania.rmcp.model.CancelTaskParams
import io.github.kotlinmania.rmcp.model.CancelledNotificationParam
import io.github.kotlinmania.rmcp.model.CompleteRequestParams
import io.github.kotlinmania.rmcp.model.CompleteResult
import io.github.kotlinmania.rmcp.model.CustomNotification
import io.github.kotlinmania.rmcp.model.CustomRequest
import io.github.kotlinmania.rmcp.model.CustomResult
import io.github.kotlinmania.rmcp.model.ErrorCode
import io.github.kotlinmania.rmcp.model.GetPromptRequestMethod
import io.github.kotlinmania.rmcp.model.GetPromptRequestParams
import io.github.kotlinmania.rmcp.model.GetPromptResult
import io.github.kotlinmania.rmcp.model.GetTaskInfoMethod
import io.github.kotlinmania.rmcp.model.GetTaskInfoParams
import io.github.kotlinmania.rmcp.model.GetTaskInfoResult
import io.github.kotlinmania.rmcp.model.GetTaskResultMethod
import io.github.kotlinmania.rmcp.model.GetTaskResultParams
import io.github.kotlinmania.rmcp.model.InitializeRequestParams
import io.github.kotlinmania.rmcp.model.InitializeResult
import io.github.kotlinmania.rmcp.model.ListPromptsResult
import io.github.kotlinmania.rmcp.model.ListResourceTemplatesResult
import io.github.kotlinmania.rmcp.model.ListResourcesResult
import io.github.kotlinmania.rmcp.model.ListTasksMethod
import io.github.kotlinmania.rmcp.model.ListTasksResult
import io.github.kotlinmania.rmcp.model.ListToolsResult
import io.github.kotlinmania.rmcp.model.PaginatedRequestParams
import io.github.kotlinmania.rmcp.model.ProgressNotificationParam
import io.github.kotlinmania.rmcp.model.ReadResourceRequestMethod
import io.github.kotlinmania.rmcp.model.ReadResourceRequestParams
import io.github.kotlinmania.rmcp.model.ReadResourceResult
import io.github.kotlinmania.rmcp.model.ServerInfo
import io.github.kotlinmania.rmcp.model.ServerResult
import io.github.kotlinmania.rmcp.model.SetLevelRequestMethod
import io.github.kotlinmania.rmcp.model.SetLevelRequestParams
import io.github.kotlinmania.rmcp.model.SubscribeRequestMethod
import io.github.kotlinmania.rmcp.model.SubscribeRequestParams
import io.github.kotlinmania.rmcp.model.UnsubscribeRequestMethod
import io.github.kotlinmania.rmcp.model.UnsubscribeRequestParams
import io.github.kotlinmania.rmcp.model.task.CreateTaskResult
import io.github.kotlinmania.rmcp.model.tool.TaskSupport
import io.github.kotlinmania.rmcp.model.tool.Tool
import io.github.kotlinmania.rmcp.service.NotificationContext
import io.github.kotlinmania.rmcp.service.RequestContext
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rmcp.taskmanager.TaskResult
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rmcp.model.ErrorData as McpError

public fun <H : ServerHandler> H.handleRequest(request: PeerReq, context: RequestContext<RoleServer>): Result<Resp, McpError> {
    return when (request) {
        is ClientRequest.InitializeRequest -> {
            val (request1) = request
            this.initialize(request1.params, context).map({ ServerResult.InitializeResult(it) })
        }
        is ClientRequest.PingRequest -> {
            this.ping(context).map(ServerResult::empty)
        }
        is ClientRequest.CompleteRequest -> {
            val (request2) = request
            this.complete(request2.params, context).map({ ServerResult.CompleteResult(it) })
        }
        is ClientRequest.SetLevelRequest -> {
            val (request3) = request
            this.setLevel(request3.params, context).map(ServerResult::empty)
        }
        is ClientRequest.GetPromptRequest -> {
            val (request4) = request
            this.getPrompt(request4.params, context).map({ ServerResult.GetPromptResult(it) })
        }
        is ClientRequest.ListPromptsRequest -> {
            val (request5) = request
            this.listPrompts(request5.params, context).map({ ServerResult.ListPromptsResult(it) })
        }
        is ClientRequest.ListResourcesRequest -> {
            val (request6) = request
            this.listResources(request6.params, context).map({ ServerResult.ListResourcesResult(it) })
        }
        is ClientRequest.ListResourceTemplatesRequest -> {
            val (request7) = request
            this.listResourceTemplates(request7.params, context).map({ ServerResult.ListResourceTemplatesResult(it) })
        }
        is ClientRequest.ReadResourceRequest -> {
            val (request8) = request
            this.readResource(request8.params, context).map({ ServerResult.ReadResourceResult(it) })
        }
        is ClientRequest.SubscribeRequest -> {
            val (request9) = request
            this.subscribe(request9.params, context).map(ServerResult::empty)
        }
        is ClientRequest.UnsubscribeRequest -> {
            val (request10) = request
            this.unsubscribe(request10.params, context).map(ServerResult::empty)
        }
        is ClientRequest.CallToolRequest -> {
            val (request11) = request
            val isTask = request11.params.task != null
            // Validate task support mode per MCP specification
            when (val matchVal = this.getTool(request11.params.name)) {
                null -> {}
                else -> {
                    val tool = matchVal
                    run {
                        val matchVal1 = Pair(tool.taskSupport(), isTask)
                        when {
                            // If taskSupport is "required", clients MUST invoke the tool as a task.
                            // Servers MUST return a -32601 (Method not found) error if they don't.
                            matchVal1.first == TaskSupport.Required && matchVal1.second == false -> {
                                return Result.Err<Resp, McpError>(McpError.new(ErrorCode.METHOD_NOT_FOUND, "Tool requires task-based invocation", null))
                            }
                            // If taskSupport is "forbidden" (default), clients MUST NOT invoke as a task.
                            matchVal1.first == TaskSupport.Forbidden && matchVal1.second == true -> {
                                return Result.Err<Resp, McpError>(McpError.invalidParams("Tool does not support task-based invocation", null))
                            }
                            else -> {}
                        }
                    }
                }
            }
            if (isTask) {
                info("Enqueueing task for tool call: {}", request11.params.name)
                this.enqueueTask(request11.params, context.clone()).map({ ServerResult.CreateTaskResult(it) })
            } else {
                this.callTool(request11.params, context).map({ ServerResult.CallToolResult(it) })
            }
        }
        is ClientRequest.ListToolsRequest -> {
            val (request12) = request
            this.listTools(request12.params, context).map({ ServerResult.ListToolsResult(it) })
        }
        is ClientRequest.CustomRequest -> {
            val (request13) = request
            this.onCustomRequest(request13, context).map({ ServerResult.CustomResult(it) })
        }
        is ClientRequest.ListTasksRequest -> {
            val (request14) = request
            this.listTasks(request14.params, context).map({ ServerResult.ListTasksResult(it) })
        }
        is ClientRequest.GetTaskInfoRequest -> {
            val (request15) = request
            this.getTaskInfo(request15.params, context).map({ ServerResult.GetTaskInfoResult(it) })
        }
        is ClientRequest.GetTaskResultRequest -> {
            val (request16) = request
            this.getTaskResult(request16.params, context).map({ ServerResult.TaskResult(it) })
        }
        is ClientRequest.CancelTaskRequest -> {
            val (request17) = request
            this.cancelTask(request17.params, context).map(ServerResult::empty)
        }
    }
}

public fun <H : ServerHandler> H.handleNotification(notification: PeerNot, context: NotificationContext<RoleServer>): Result<Unit, McpError> {
    when (notification) {
        is ClientNotification.CancelledNotification -> {
            val (notification1) = notification
            this.onCancelled(notification1.params, context)
        }
        is ClientNotification.ProgressNotification -> {
            val (notification2) = notification
            this.onProgress(notification2.params, context)
        }
        is ClientNotification.InitializedNotification -> {
            this.onInitialized(context)
        }
        is ClientNotification.RootsListChangedNotification -> {
            this.onRootsListChanged(context)
        }
        is ClientNotification.CustomNotification -> {
            val (notification3) = notification
            this.onCustomNotification(notification3, context)
        }
    }
    return Result.Ok<Unit, McpError>(Unit)
}

public fun <H : ServerHandler> H.getInfo(): Info = this.getInfo()

public interface ServerHandler {
    public fun enqueueTask(request: CallToolRequestParams, context: RequestContext<RoleServer>): Future<Result<CreateTaskResult, McpError>> = ready(Result.Err(McpError.internalError("Task processing not implemented".toString(), null)))

    public fun ping(context: RequestContext<RoleServer>): Future<Result<Unit, McpError>> = ready(Result.Ok(Unit))

    public fun initialize(request: InitializeRequestParams, context: RequestContext<RoleServer>): Future<Result<InitializeResult, McpError>> {
        if (context.peer.peerInfo() == null) {
            context.peer.setPeerInfo(request)
        }
        return ready(Result.Ok(this.getInfo()))
    }

    public fun complete(request: CompleteRequestParams, context: RequestContext<RoleServer>): Future<Result<CompleteResult, McpError>> = ready(Result.Ok(CompleteResult.default()))

    public fun setLevel(request: SetLevelRequestParams, context: RequestContext<RoleServer>): Future<Result<Unit, McpError>> = ready(Result.Err(McpError.methodNotFound<SetLevelRequestMethod>()))

    public fun getPrompt(request: GetPromptRequestParams, context: RequestContext<RoleServer>): Future<Result<GetPromptResult, McpError>> = ready(Result.Err(McpError.methodNotFound<GetPromptRequestMethod>()))

    public fun listPrompts(request: PaginatedRequestParams?, context: RequestContext<RoleServer>): Future<Result<ListPromptsResult, McpError>> = ready(Result.Ok(ListPromptsResult.default()))

    public fun listResources(request: PaginatedRequestParams?, context: RequestContext<RoleServer>): Future<Result<ListResourcesResult, McpError>> = ready(Result.Ok(ListResourcesResult.default()))

    public fun listResourceTemplates(request: PaginatedRequestParams?, context: RequestContext<RoleServer>): Future<Result<ListResourceTemplatesResult, McpError>> = ready(Result.Ok(ListResourceTemplatesResult.default()))

    public fun readResource(request: ReadResourceRequestParams, context: RequestContext<RoleServer>): Future<Result<ReadResourceResult, McpError>> = ready(Result.Err(McpError.methodNotFound<ReadResourceRequestMethod>()))

    public fun subscribe(request: SubscribeRequestParams, context: RequestContext<RoleServer>): Future<Result<Unit, McpError>> = ready(Result.Err(McpError.methodNotFound<SubscribeRequestMethod>()))

    public fun unsubscribe(request: UnsubscribeRequestParams, context: RequestContext<RoleServer>): Future<Result<Unit, McpError>> = ready(Result.Err(McpError.methodNotFound<UnsubscribeRequestMethod>()))

    public fun callTool(request: CallToolRequestParams, context: RequestContext<RoleServer>): Future<Result<CallToolResult, McpError>> = ready(Result.Err(McpError.methodNotFound<CallToolRequestMethod>()))

    public fun listTools(request: PaginatedRequestParams?, context: RequestContext<RoleServer>): Future<Result<ListToolsResult, McpError>> = ready(Result.Ok(ListToolsResult.default()))

    /**
     * Get a tool definition by name.
     *
     * The default implementation returns `None`, which bypasses validation.
     * When using `@toolHandler`, this method is automatically implemented.
     */
    public fun getTool(name: String): Tool? = null

    public fun onCustomRequest(request: CustomRequest, context: RequestContext<RoleServer>): Future<Result<CustomResult, McpError>> {
        val method = request.method
        return ready(Result.Err(McpError.new(ErrorCode.METHOD_NOT_FOUND, method, null)))
    }

    public fun onCancelled(notification: CancelledNotificationParam, context: NotificationContext<RoleServer>): Future<Unit> = ready(Unit)

    public fun onProgress(notification: ProgressNotificationParam, context: NotificationContext<RoleServer>): Future<Unit> = ready(Unit)

    public fun onInitialized(context: NotificationContext<RoleServer>): Future<Unit> {
        info("client initialized")
        return ready(Unit)
    }

    public fun onRootsListChanged(context: NotificationContext<RoleServer>): Future<Unit> = ready(Unit)

    public fun onCustomNotification(notification: CustomNotification, context: NotificationContext<RoleServer>): Future<Unit> = ready(Unit)

    public fun getInfo(): ServerInfo = ServerInfo.default()

    public fun listTasks(request: PaginatedRequestParams?, context: RequestContext<RoleServer>): Future<Result<ListTasksResult, McpError>> = ready(Result.Err(McpError.methodNotFound<ListTasksMethod>()))

    public fun getTaskInfo(request: GetTaskInfoParams, context: RequestContext<RoleServer>): Future<Result<GetTaskInfoResult, McpError>> = ready(Result.Err(McpError.methodNotFound<GetTaskInfoMethod>()))

    public fun getTaskResult(request: GetTaskResultParams, context: RequestContext<RoleServer>): Future<Result<TaskResult, McpError>> = ready(Result.Err(McpError.methodNotFound<GetTaskResultMethod>()))

    public fun cancelTask(request: CancelTaskParams, context: RequestContext<RoleServer>): Future<Result<Unit, McpError>> = ready(Result.Err(McpError.methodNotFound<CancelTaskMethod>()))
}
