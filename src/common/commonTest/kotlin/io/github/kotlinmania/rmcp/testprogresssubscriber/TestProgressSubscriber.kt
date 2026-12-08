// port-lint: tests tests/test_progress_subscriber.rs
package io.github.kotlinmania.rmcp.testprogresssubscriber

import io.github.kotlinmania.rmcp.testpromptrouters.Request
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public open class MyClient(
    public var progressHandler: ProgressDispatcher,
) : ClientHandler {
    public open fun onProgress(params: ProgressNotificationParam, context: NotificationContext<RoleClient>) {
        info("Received progress notification: {:?}", params)
        this.progressHandler.handleNotification(params)
    }

    public companion object {
        public fun new(): MyClient = MyClient(progressHandler = ProgressDispatcher.new())

        public fun default(): MyClient = MyClient.new()
    }
}

public open class MyServer internal constructor(
    toolRouterCtorArg: ToolRouter<MyServer>,
) : ServerHandler {
    public var toolRouter: ToolRouter<MyServer> = toolRouterCtorArg
        internal set

    public companion object {
        public operator fun invoke(
            toolRouter: ToolRouter<MyServer>,
        ): MyServer = MyServer(
            toolRouterCtorArg = toolRouter,
        )

        public fun new(): MyServer = MyServer(toolRouter = MyServer.toolRouter())

        public fun default(): MyServer = MyServer.new()

        public fun someProgress(meta: Meta, client: Peer<RoleServer>): Result<Unit, ErrorData> {
            val progressToken = when (val tryResult = meta.getProgressToken().okOr(ErrorData.invalidParams("Progress token is required for this tool", null))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, ErrorData>(tryResult.errValue()) }
            for (step in 0 until 10) {
                client.notifyProgress(ProgressNotificationParam(progressToken = progressToken.clone(), progress = (step.toDouble()), total = 10.0, message = "Some message".into()))
                sleep(Duration.fromMillis(100))
            }
            return Result.Ok<Unit, ErrorData>(Unit)
        }
    }
}

public class TestProgressSubscriberTests {
    @kotlin.test.Test
    public fun testProgressSubscriber(): Result<Unit> {
        registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
        val client = MyClient.new()
        val server = MyServer.new()
        val (transportServer, transportClient) = duplex(4096)
        spawn(run {
            val service = when (val tryResult = server.serve(transportServer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            when (val tryResult = service.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            Result.Ok(Unit)
        })
        val clientService = when (val tryResult = client.serve(transportClient)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val handle = when (val tryResult = clientService.sendCancellableRequest(ClientRequest.CallToolRequest(Request.new(CallToolRequestParams(meta = null, name = "some_progress".into(), arguments = null, task = null))), PeerRequestOptions.noOptions())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val progressSubscriber = clientService.service().progressHandler.subscribe(handle.progressToken.clone())
        spawn(while (true) {
            val matchVal = progressSubscriber.next()
            if (matchVal == null) break
            val notification = matchVal
            info("Progress notification: {:?}", notification)
        })
        // Simulate some delay to allow the async task to complete
        sleep(Duration.fromSecs(1))
        return Result.Ok(Unit)
    }
}
