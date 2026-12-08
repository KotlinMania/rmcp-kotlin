// port-lint: tests tests/common/handlers.rs
package io.github.kotlinmania.rmcp.common.handlers

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.future.future.Future
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.std.sync.nonpoison.mutex.Mutex

public open class TestClientHandler internal constructor(
    public var honorThisServer: Boolean,
    public var honorAllServers: Boolean,
    public var receiveSignal: Notify,
    receivedMessagesCtorArg: Mutex<List<LoggingMessageNotificationParam>>,
) : ClientHandler {
    public var receivedMessages: Mutex<List<LoggingMessageNotificationParam>> = receivedMessagesCtorArg
        internal set

    public open fun clone(): TestClientHandler = TestClientHandler(honorThisServer, honorAllServers, receiveSignal, receivedMessages)

    public open fun createMessage(params: CreateMessageRequestParams, context: RequestContext<RoleClient>): Result<CreateMessageResult, McpError> {
        // First validate that there's at least one User message
        if (!params.messages.iter().any({ msg -> msg.role == Role.User })) {
            return Result.Err<CreateMessageResult, McpError>(McpError.invalidRequest("Message sequence must contain at least one user message", json("messages", params, messages)))
        }
        // Create response based on context inclusion
        val response =
            run {
                val matchVal = params.includeContext
                when {
                    matchVal != null && matchVal == ContextInclusion.ThisServer && this.honorThisServer -> {
                        "Test response with context: test context"
                    }
                    matchVal != null && matchVal == ContextInclusion.AllServers && this.honorAllServers -> {
                        "Test response with context: test context"
                    }
                    else -> "Test response without context"
                }
            }
        return Result.Ok<CreateMessageResult, McpError>(CreateMessageResult(message = SamplingMessage.assistantText(response.toString()), model = "test-model".toString(), stopReason = CreateMessageResult.STOP_REASON_END_TURN.toString()))
    }

    public open fun onLoggingMessage(params: LoggingMessageNotificationParam, context: NotificationContext<RoleClient>): Future<Unit> {
        val receiveSignal = this.receiveSignal.clone()
        val receivedMessages = this.receivedMessages.clone()
        return run {
            println("Client: Received log message: $params")
            val messages = receivedMessages.lock().unwrap()
            messages.push(params)
            receiveSignal.notifyOne()
        }
    }

    public companion object {
        public operator fun invoke(
            honorThisServer: Boolean,
            honorAllServers: Boolean,
            receiveSignal: Notify,
            receivedMessages: Mutex<List<LoggingMessageNotificationParam>>,
        ): TestClientHandler = TestClientHandler(
            honorThisServer = honorThisServer,
            honorAllServers = honorAllServers,
            receiveSignal = receiveSignal,
            receivedMessagesCtorArg = receivedMessages,
        )

        public fun new(honorThisServer: Boolean, honorAllServers: Boolean): TestClientHandler = TestClientHandler(honorThisServer = honorThisServer, honorAllServers = honorAllServers, receiveSignal = Notify.new(), receivedMessages = Mutex.new(mutableListOf()))

        public fun withNotification(honorThisServer: Boolean, honorAllServers: Boolean, receiveSignal: Notify, receivedMessages: Mutex<List<LoggingMessageNotificationParam>>): TestClientHandler = TestClientHandler(honorThisServer = honorThisServer, honorAllServers = honorAllServers, receiveSignal = receiveSignal, receivedMessages = receivedMessages)
    }
}

public open class TestServer : ServerHandler {
    public open fun getInfo(): ServerInfo = Default.default().copy(capabilities = ServerCapabilities.builder().enableLogging().build())

    public open fun setLevel(request: SetLevelRequestParams, context: RequestContext<RoleServer>): Future<Result<Unit, McpError>> {
        val peer = context.peer
        return run {
            val (data, logger) =
                when (request.level) {
                    LoggingLevel.Error -> Pair(json("message", "Failed to process request", "error_code", "E1001", "error_details", "Connection timeout", "timestamp", chrono, Utc, now, toRfc3339), "error_handler".toString())
                    LoggingLevel.Debug -> Pair(json("message", "Processing request", "function", "handle_request", "line", 42, "context", "request_id", "req-123", "user_id", "user-456", "timestamp", chrono, Utc, now, toRfc3339), "debug_logger".toString())
                    LoggingLevel.Info -> Pair(json("message", "System status update", "status", "healthy", "metrics", "requests_per_second", 150, "average_latency_ms", 45, "error_rate", 0.01, "timestamp", chrono, Utc, now, toRfc3339), "monitoring".toString())
                    else -> Pair(json("message", format, "Message at level {:?}", request, level, "timestamp", chrono, Utc, now, toRfc3339), null)
                }
            when (val matchVal = peer.notifyLoggingMessage(LoggingMessageNotificationParam(level = request.level, data = data, logger = logger))) {
                is Result.Err<*, *> -> {
                    val e = matchVal.errValue()
                    error("Failed to send notification: $e")
                }
                else -> {}
            }
            Result.Ok(Unit)
        }
    }

    public companion object {
        public fun new(): TestServer = TestServer()
    }
}
