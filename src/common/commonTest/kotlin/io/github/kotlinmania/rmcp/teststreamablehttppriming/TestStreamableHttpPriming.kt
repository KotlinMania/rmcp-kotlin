// port-lint: tests tests/test_streamable_http_priming.rs
package io.github.kotlinmania.rmcp.teststreamablehttppriming

import io.github.kotlinmania.rmcp.testnotification.Client
import io.github.kotlinmania.rmcp.teststreamablehttppriming.common.calculator.Calculator
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.time.Duration

public class TestStreamableHttpPrimingTests {
    @kotlin.test.Test
    public fun testPrimingOnStreamStart(): Result<Unit> {
        val ct = CancellationToken.new()
        // statefulMode: true automatically enables priming with DEFAULT_RETRY_INTERVAL (3 seconds)
        val service: StreamableHttpService<Calculator, LocalSessionManager> = StreamableHttpService.new({ Result.Ok(Calculator.new()) }, Result.default(), Result.default().copy(statefulMode = true, sseKeepAlive = null, cancellationToken = ct.childToken()))
        val router = Router.new().nestService("/mcp", service)
        val tcpListener = when (val tryResult = TcpListener.bind("127.0.0.1:0")) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val addr = when (val tryResult = tcpListener.localAddr()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val handle =
            spawn(run {
                val ct1 = ct.clone()
                run {
                    serve(tcpListener, router).withGracefulShutdown(ct1.cancelledOwned())
                }
            })
        // Send initialize request
        val client = Client.new()
        val response = when (val tryResult = client.post("http://$addr/mcp").header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream").body("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-11-25\",\"capabilities\":{},\"clientInfo\":{\"name\":\"test\",\"version\":\"1.0\"}}}").send()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(response.status() == 200)
        val body = when (val tryResult = response.text()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Split SSE events by double newline
        val events: List<String> = body.split("\n\n").filter({ e -> !e.isEmpty() }).toMutableList()
        check(events.size >= 2)
        // Verify priming event (first event)
        val primingEvent = events[0]
        check(primingEvent.contains("id: 0"))
        check(primingEvent.contains("retry: 3000"))
        check(primingEvent.contains("data:"))
        // Verify initialize response (second event)
        val responseEvent = events[1]
        check(responseEvent.contains("\"jsonrpc\":\"2.0\""))
        check(responseEvent.contains("\"id\":1"))
        ct.cancel()
        when (val tryResult = handle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testPrimingOnStreamClose(): Result<Unit> {
        val ct = CancellationToken.new()
        val sessionManager = LocalSessionManager.default()
        // statefulMode: true automatically enables priming with DEFAULT_RETRY_INTERVAL (3 seconds)
        val service = StreamableHttpService.new({ Result.Ok(Calculator.new()) }, sessionManager.clone(), Result.default().copy(statefulMode = true, sseKeepAlive = null, cancellationToken = ct.childToken()))
        val router = Router.new().nestService("/mcp", service)
        val tcpListener = when (val tryResult = TcpListener.bind("127.0.0.1:0")) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val addr = when (val tryResult = tcpListener.localAddr()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val handle =
            spawn(run {
                val ct1 = ct.clone()
                run {
                    serve(tcpListener, router).withGracefulShutdown(ct1.cancelledOwned())
                }
            })
        // Send initialize request to create a session
        val client = Client.new()
        val response = when (val tryResult = client.post("http://$addr/mcp").header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream").body("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-11-25\",\"capabilities\":{},\"clientInfo\":{\"name\":\"test\",\"version\":\"1.0\"}}}").send()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val sessionId: SessionId = when (val tryResult = response.headers()["mcp-session-id"].toStr()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.into()
        // Open a standalone GET stream (send() returns when headers are received)
        val response1 = when (val tryResult = client.get("http://$addr/mcp").header("Accept", "text/event-stream").header("mcp-session-id", sessionId.toString()).send()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(response1.status() == 200)
        // Spawn a task to read the response body (blocks until stream closes)
        val readTask = spawn(response1.text().unwrap())
        // Close the standalone stream with a 5-second retry hint
        val sessions = sessionManager.sessions.read()
        val session = sessions.get(sessionId)!!
        when (val tryResult = session.closeStandaloneSseStream(Duration.fromSecs(5))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        (sessions).let { }
        // Wait for the read task to complete and verify the response
        val body = when (val tryResult = readTask) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Verify the stream received two priming events:
        // 1. At stream start (retry: 3000)
        // 2. Before close (retry: 5000)
        val events: List<String> = body.split("\n\n").filter({ e -> !e.isEmpty() }).toMutableList()
        check(events.size == 2)
        // First event: priming at stream start
        val startPriming = events[0]
        check(startPriming.contains("id:"))
        check(startPriming.contains("retry: 3000"))
        check(startPriming.contains("data:"))
        // Second event: priming before close
        val closePriming = events[1]
        check(closePriming.contains("id:"))
        check(closePriming.contains("retry: 5000"))
        check(closePriming.contains("data:"))
        ct.cancel()
        when (val tryResult = handle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }
}
