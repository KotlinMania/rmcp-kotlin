// port-lint: tests tests/test_close_connection.rs
package io.github.kotlinmania.rmcp.testcloseconnection

import io.github.kotlinmania.rmcp.testcloseconnection.common.handlers.TestClientHandler
import io.github.kotlinmania.rmcp.testcloseconnection.common.handlers.TestServer
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.time.Duration

public class TestCloseConnectionTests {
    /**
     * Test that close() properly shuts down the connection
     */
    @kotlin.test.Test
    public fun testCloseMethod(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        // Start server
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        // Start client
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Verify client is not closed
        check(!client.isClosed())
        // Call close() and verify it returns
        val result = when (val tryResult = client.close()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(when (result) {
            QuitReason.Cancelled -> true
            else -> false
        })
        // Verify client is now closed
        check(client.isClosed())
        // Calling close() again should return Closed immediately
        val result1 = when (val tryResult = client.close()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(when (result1) {
            QuitReason.Closed -> true
            else -> false
        })
        // Wait for server to finish
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    /**
     * Test that closeWithTimeout() respects the timeout
     */
    @kotlin.test.Test
    public fun testCloseWithTimeout(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        // Start server
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        // Start client
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Close with a reasonable timeout
        val result = when (val tryResult = client.closeWithTimeout(Duration.fromSecs(5))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(result != null)
        check(when (result.unwrap()) {
            QuitReason.Cancelled -> true
            else -> false
        })
        // Verify client is now closed
        check(client.isClosed())
        // Wait for server to finish
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    /**
     * Test that cancel() still works and consumes self
     */
    @kotlin.test.Test
    public fun testCancelMethod(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        // Start server
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        // Start client
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Cancel should work as before
        val result = when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(when (result) {
            QuitReason.Cancelled -> true
            else -> false
        })
        // Wait for server to finish
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    /**
     * Test that dropping without close() logs a debug message (we can't easily test
     * the log output, but we can verify the drop doesn't panic)
     */
    @kotlin.test.Test
    public fun testDropWithoutClose(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        // Start server that will handle the drop
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                // The server should close when the client drops
                val result = when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                // Server should detect closure
                check(when (result) {
                    QuitReason.Closed, QuitReason.Cancelled -> true
                    else -> false
                })
                Result.Ok(Unit)
            })
        // Create and immediately drop the client
        run {
            // Client dropped here without calling close()
        }
        // Give the async cleanup a moment to run
        sleep(Duration.fromMillis(100))
        // Wait for server to finish (it should detect the closure)
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }
}
