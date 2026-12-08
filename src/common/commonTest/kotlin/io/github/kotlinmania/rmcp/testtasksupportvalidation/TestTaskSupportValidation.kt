// port-lint: tests tests/test_task_support_validation.rs
package io.github.kotlinmania.rmcp.testtasksupportvalidation

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

// Tests for task support validation in tool calls.
//
// Verifies that the server correctly validates `execution.taskSupport` settings
// per the MCP specification:
// - `Required`: MUST be invoked as a task, returns -32601 otherwise
// - `Forbidden`: MUST NOT be invoked as a task, returns error otherwise
// - `Optional`: MAY be invoked either way

/**
 * Server with tools having different task support modes.
 */
public open class TaskSupportTestServer internal constructor(
    toolRouterCtorArg: ToolRouter<TaskSupportTestServer>,
) : ServerHandler {
    public var toolRouter: ToolRouter<TaskSupportTestServer> = toolRouterCtorArg
        internal set

    public open fun clone(): TaskSupportTestServer = TaskSupportTestServer(toolRouter)

    public open fun requiredTaskTool(): String = "required task executed".toString()

    public open fun forbiddenTaskTool(): String = "forbidden task executed".toString()

    public open fun optionalTaskTool(): String = "optional task executed".toString()

    public companion object {
        public operator fun invoke(
            toolRouter: ToolRouter<TaskSupportTestServer>,
        ): TaskSupportTestServer = TaskSupportTestServer(
            toolRouterCtorArg = toolRouter,
        )

        public fun default(): TaskSupportTestServer = TaskSupportTestServer.new()

        public fun new(): TaskSupportTestServer = TaskSupportTestServer(toolRouter = TaskSupportTestServer.toolRouter())
    }
}

public open class DummyClientHandler : ClientHandler {
    public open fun clone(): DummyClientHandler = DummyClientHandler()

    public open fun getInfo(): ClientInfo = ClientInfo.default()

    public companion object
}

/**
 * Helper to create a task object for tool calls
 */
public fun makeTask(): JsonObject? = json(Unit).asObject().unwrap().clone()

public class TestTaskSupportValidationTests {
    @kotlin.test.Test
    public fun testRequiredTaskToolWithoutTaskReturnsMethodNotFound(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val server = TaskSupportTestServer.new()
        val serverHandle =
            spawn(run {
                when (val tryResult = when (val tryResult = server.serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val clientHandler = DummyClientHandler.default()
        val client = when (val tryResult = clientHandler.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Call the task-required tool without a task - should fail with -32601
        val result = client.callTool(CallToolRequestParams(meta = null, name = "required_task_tool".into(), arguments = null, task = null))
        // Should be an error with code -32601 (METHOD_NOT_FOUND)
        check(result.isErr()) { "Expected error for required task tool without task" }
        val error = result.unwrapErr()
        // Check the error data contains the expected code
        when (error) {
            is ServiceError.McpError -> {
                val (errorData) = error
                check(errorData.code == ErrorCode.METHOD_NOT_FOUND)
                check(errorData.message.contains("requires task-based invocation")) { "Error message should indicate task-based invocation is required, got: ${errorData.message}" }
            }
            else -> error("Expected McpError variant, got: $error")
        }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testForbiddenTaskToolWithTaskReturnsError(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val server = TaskSupportTestServer.new()
        val serverHandle =
            spawn(run {
                when (val tryResult = when (val tryResult = server.serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val clientHandler = DummyClientHandler.default()
        val client = when (val tryResult = clientHandler.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Call the forbidden task tool WITH a task - should fail
        val result = client.callTool(CallToolRequestParams(meta = null, name = "forbidden_task_tool".into(), arguments = null, task = makeTask()))
        // Should be an error with code INVALID_PARAMS
        check(result.isErr()) { "Expected error for forbidden task tool with task" }
        val error = result.unwrapErr()
        // Check the error data contains the expected code
        when (error) {
            is ServiceError.McpError -> {
                val (errorData) = error
                check(errorData.code == ErrorCode.INVALID_PARAMS)
                check(errorData.message.contains("does not support task-based invocation")) { "Error message should indicate task-based invocation is not supported, got: ${errorData.message}" }
            }
            else -> error("Expected McpError variant, got: $error")
        }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testForbiddenTaskToolWithoutTaskSucceeds(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val server = TaskSupportTestServer.new()
        val serverHandle =
            spawn(run {
                when (val tryResult = when (val tryResult = server.serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val clientHandler = DummyClientHandler.default()
        val client = when (val tryResult = clientHandler.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Call the forbidden task tool WITHOUT a task - should succeed
        val result = client.callTool(CallToolRequestParams(meta = null, name = "forbidden_task_tool".into(), arguments = null, task = null))
        check(result.isOk()) { "Forbidden task tool without task should succeed" }
        val result1 = result.unwrap()
        val text = (result1.content.first()?.let({ c -> c.raw.asText() })?.let({ t -> t.text }) ?: "")
        check(text == "forbidden task executed")
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testOptionalTaskToolWithoutTaskSucceeds(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val server = TaskSupportTestServer.new()
        val serverHandle =
            spawn(run {
                when (val tryResult = when (val tryResult = server.serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val clientHandler = DummyClientHandler.default()
        val client = when (val tryResult = clientHandler.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Call the optional task tool WITHOUT a task - should succeed
        val result = client.callTool(CallToolRequestParams(meta = null, name = "optional_task_tool".into(), arguments = null, task = null))
        check(result.isOk()) { "Optional task tool without task should succeed" }
        val result1 = result.unwrap()
        val text = (result1.content.first()?.let({ c -> c.raw.asText() })?.let({ t -> t.text }) ?: "")
        check(text == "optional task executed")
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }
}
