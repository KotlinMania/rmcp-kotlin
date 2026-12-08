// port-lint: source handler/server/router.rs
package io.github.kotlinmania.rmcp.handler.server.router

import io.github.kotlinmania.rmcp.handler.server.ServerHandler
import io.github.kotlinmania.rmcp.handler.server.prompt.PromptContext
import io.github.kotlinmania.rmcp.handler.server.router.prompt.IntoPromptRoute
import io.github.kotlinmania.rmcp.handler.server.router.prompt.PromptRouter
import io.github.kotlinmania.rmcp.handler.server.router.prompt.intoPromptRoute
import io.github.kotlinmania.rmcp.handler.server.router.tool.IntoToolRoute
import io.github.kotlinmania.rmcp.handler.server.router.tool.ToolRouter
import io.github.kotlinmania.rmcp.handler.server.router.tool.intoToolRoute
import io.github.kotlinmania.rmcp.handler.server.tool.ToolCallContext
import io.github.kotlinmania.rmcp.model.ClientRequest
import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.model.ListPromptsResult
import io.github.kotlinmania.rmcp.model.ListToolsResult
import io.github.kotlinmania.rmcp.model.ServerResult
import io.github.kotlinmania.rmcp.service.NotificationContext
import io.github.kotlinmania.rmcp.service.RequestContext
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rustlang.core.result.Result

public open class Router<S>(
    public var toolRouter: ToolRouter<S>,
    public var promptRouter: PromptRouter<S>,
    public var service: S,
) {
    public open fun <R, A> withTool(route: R): Router<S> where R : IntoToolRoute<S, A> {
        this.toolRouter.addRoute(route.intoToolRoute())
        return this
    }

    public open fun withTools(routes: Any): Router<S> {
        for (route in routes) {
            this.toolRouter.addRoute(route)
        }
        return this
    }

    public open fun <R, A> withPrompt(route: R): Router<S> where R : IntoPromptRoute<S, A> {
        this.promptRouter.addRoute(route.intoPromptRoute())
        return this
    }

    public open fun withPrompts(routes: Any): Router<S> {
        for (route in routes) {
            this.promptRouter.addRoute(route)
        }
        return this
    }

    public companion object {
        public fun <S> new(service: S): Router<S> where S : ServerHandler = Router(toolRouter = ToolRouter.new(), promptRouter = PromptRouter.new(), service = service)
    }
}

public fun <S> Router<S>.handleNotification(notification: PeerNot, context: NotificationContext<RoleServer>): Result<Unit, ErrorData> where S : ServerHandler = this.service.handleNotification(notification, context)

public fun <S> Router<S>.handleRequest(request: PeerReq, context: RequestContext<RoleServer>): Result<Resp, ErrorData> where S : ServerHandler {
    return when (request) {
        is ClientRequest.CallToolRequest -> {
            val (request1) = request
            if (this.toolRouter.hasRoute(request1.params.name.asRef()) || !this.toolRouter.transparentWhenNotFound) {
                val toolCallContext = ToolCallContext.new(this.service.asRef(), request1.params, context)
                val result = when (val tryResult = this.toolRouter.call(toolCallContext)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Resp, ErrorData>(tryResult.errValue()) }
                Result.Ok<Resp, ErrorData>(ServerResult.CallToolResult(result))
            } else {
                this.service.handleRequest(ClientRequest.CallToolRequest(request1), context)
            }
        }
        is ClientRequest.ListToolsRequest -> {
            val tools = this.toolRouter.listAll()
            Result.Ok<Resp, ErrorData>(ServerResult.ListToolsResult(Result.default().copy(tools = tools)))
        }
        is ClientRequest.GetPromptRequest -> {
            val (request2) = request
            if (this.promptRouter.hasRoute(request2.params.name.asRef())) {
                val promptContext = PromptContext.new(this.service.asRef(), request2.params.name, request2.params.arguments, context)
                val result1 = when (val tryResult = this.promptRouter.getPrompt(promptContext)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Resp, ErrorData>(tryResult.errValue()) }
                Result.Ok<Resp, ErrorData>(ServerResult.GetPromptResult(result1))
            } else {
                this.service.handleRequest(ClientRequest.GetPromptRequest(request2), context)
            }
        }
        is ClientRequest.ListPromptsRequest -> {
            val prompts = this.promptRouter.listAll()
            Result.Ok<Resp, ErrorData>(ServerResult.ListPromptsResult(Result.default().copy(prompts = prompts)))
        }
        else -> {
            val rest = request
            this.service.handleRequest(rest, context)
        }
    }
}

public fun <S> Router<S>.getInfo(): Info where S : ServerHandler = this.service.getInfo()
