// port-lint: tests tests/test_logging.rs
package io.github.kotlinmania.rmcp.testlogging

import io.github.kotlinmania.rmcp.testlogging.common.handlers.TestClientHandler
import io.github.kotlinmania.rmcp.testlogging.common.handlers.TestServer
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.std.sync.nonpoison.mutex.Mutex

public class TestLoggingTests {
    @kotlin.test.Test
    public fun testLoggingSpecCompliance(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val receiveSignal = Notify.new()
        val receivedMessages = Mutex.new(mutableListOf())
        // Start server in a separate task
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                // Test server can send messages before level is set
                when (val tryResult = server.peer().notifyLoggingMessage(LoggingMessageNotificationParam(level = LoggingLevel.Info, data = json("message", "Server initiated message", "timestamp", chrono, Utc, now, toRfc3339), logger = "test_server".toString()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val client = when (val tryResult = TestClientHandler.withNotification(true, true, receiveSignal.clone(), receivedMessages.clone()).serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Wait for the initial server message
        receiveSignal.notified()
        run {
            val messages = receivedMessages.lock().unwrap()
            check(messages.len() == 1)
            messages.clear()
        }
        // Test level filtering and message format
        for (level in listOf(LoggingLevel.Emergency, LoggingLevel.Warning, LoggingLevel.Debug)) {
            when (val tryResult = client.peer().setLevel(SetLevelRequestParams(meta = null, level = level))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            // Wait for each message response
            receiveSignal.notified()
            val messages1 = receivedMessages.lock().unwrap()
            val msg = messages1.last()!!
            // Verify required fields
            check(msg.level == level)
            check(msg.data.isObject())
            // Verify data format
            val data = msg.data.asObject().unwrap()
            check(data.containsKey("message"))
            check(data.containsKey("timestamp"))
            // Verify timestamp
            val timestamp = data["timestamp"].unwrap()
            DateTime.parseFromRfc3339(timestamp).expect("RFC3339 timestamp")
            messages1.clear()
        }
        // Important: Cancel the client before ending the test
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Wait for server to complete
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testLoggingUserScenarios(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val receiveSignal = Notify.new()
        val receivedMessages = Mutex.new(mutableListOf())
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val client = when (val tryResult = TestClientHandler.withNotification(true, true, receiveSignal.clone(), receivedMessages.clone()).serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Test 1: Error reporting scenario
        when (val tryResult = client.peer().setLevel(SetLevelRequestParams(meta = null, level = LoggingLevel.Error))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        receiveSignal.notified()
        // Wait for response
        run {
            val messages = receivedMessages.lock().unwrap()
            val msg = messages[0]
            val data = msg.data.asObject().unwrap()
            check(data.containsKey("error_code")) { "Error should have an error code" }
            check(data.containsKey("error_details")) { "Error should have details" }
            check(data.containsKey("timestamp")) { "Should know when error occurred" }
        }
        // Test 2: Debug scenario
        when (val tryResult = client.peer().setLevel(SetLevelRequestParams(meta = null, level = LoggingLevel.Debug))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        receiveSignal.notified()
        // Wait for response
        run {
            val messages1 = receivedMessages.lock().unwrap()
            val msg1 = messages1.last()!!
            val data1 = msg1.data.asObject().unwrap()
            check(data1.containsKey("function")) { "Debug should show function name" }
            check(data1.containsKey("line")) { "Debug should show line number" }
            check(data1.containsKey("context")) { "Debug should show execution context" }
        }
        // Test 3: Production monitoring scenario
        when (val tryResult = client.peer().setLevel(SetLevelRequestParams(meta = null, level = LoggingLevel.Info))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        receiveSignal.notified()
        // Wait for response
        run {
            val messages2 = receivedMessages.lock().unwrap()
            val msg2 = messages2.last()!!
            val data2 = msg2.data.asObject().unwrap()
            check(data2.containsKey("status")) { "Should show system status" }
            check(data2.containsKey("metrics")) { "Should include metrics" }
        }
        // Important: Cancel client and wait for server before ending
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testLoggingLevelSerialization() {
        // Test all levels match spec exactly
        val testCases = listOf(Pair(LoggingLevel.Alert, "alert"), Pair(LoggingLevel.Critical, "critical"), Pair(LoggingLevel.Debug, "debug"), Pair(LoggingLevel.Emergency, "emergency"), Pair(LoggingLevel.Error, "error"), Pair(LoggingLevel.Info, "info"), Pair(LoggingLevel.Notice, "notice"), Pair(LoggingLevel.Warning, "warning"))
        for ((level, expected) in testCases) {
            val serialized = toString(level).unwrap()
            // Remove quotes from serialized string
            val serialized1 = serialized.trimMatches('"')
            check(serialized1 == expected)
        }
        // Test deserialization from spec strings
        for ((level1, specString) in testCases) {
            val deserialized: LoggingLevel = fromStr("\"$specString\"").unwrap()
            check(deserialized == level1)
        }
    }

    @kotlin.test.Test
    public fun testLoggingEdgeCases(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val receiveSignal = Notify.new()
        val receivedMessages = Mutex.new(mutableListOf())
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val client = when (val tryResult = TestClientHandler.withNotification(true, true, receiveSignal.clone(), receivedMessages.clone()).serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Test all logging levels from spec
        for (level in listOf(LoggingLevel.Alert, LoggingLevel.Critical, LoggingLevel.Notice)) {
            when (val tryResult = client.peer().setLevel(SetLevelRequestParams(meta = null, level = level))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            receiveSignal.notified()
            val messages = receivedMessages.lock().unwrap()
            val msg = messages.last()!!
            check(msg.level == level)
        }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testLoggingOptionalFields(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val receiveSignal = Notify.new()
        val receivedMessages = Mutex.new(mutableListOf())
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                // Test message with and without optional logger field
                for ((level, hasLogger) in listOf(Pair(LoggingLevel.Info, true), Pair(LoggingLevel.Debug, false))) {
                    when (val tryResult = server.peer().notifyLoggingMessage(LoggingMessageNotificationParam(level = level, data = json("test", "data"), logger = hasLogger.then({ "test_logger".toString() })))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val client = when (val tryResult = TestClientHandler.withNotification(true, true, receiveSignal.clone(), receivedMessages.clone()).serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Wait for the initial server message
        receiveSignal.notified()
        run {
            val messages = receivedMessages.lock().unwrap()
            check(messages.len() == 2)
            messages.clear()
        }
        // Test level filtering and message format
        for (level1 in listOf(LoggingLevel.Info, LoggingLevel.Debug)) {
            when (val tryResult = client.peer().setLevel(SetLevelRequestParams(meta = null, level = level1))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            // Wait for each message response
            receiveSignal.notified()
            val messages1 = receivedMessages.lock().unwrap()
            val msg = messages1.last()!!
            // Verify required fields
            check(msg.level == level1)
            check(msg.data.isObject())
            // Verify data format
            val data = msg.data.asObject().unwrap()
            check(data.containsKey("message"))
            check(data.containsKey("timestamp"))
            // Verify timestamp
            val timestamp = data["timestamp"].unwrap()
            DateTime.parseFromRfc3339(timestamp).expect("RFC3339 timestamp")
            messages1.clear()
        }
        // Important: Cancel the client before ending the test
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Wait for server to complete
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }
}
