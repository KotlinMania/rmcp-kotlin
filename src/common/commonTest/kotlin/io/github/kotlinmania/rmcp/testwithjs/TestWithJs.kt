// port-lint: tests tests/test_with_js.rs
package io.github.kotlinmania.rmcp.testwithjs

import io.github.kotlinmania.rmcp.testwithjs.common.calculator.Calculator
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public val STREAMABLE_HTTP_BIND_ADDRESS: String = "127.0.0.1:8001"

public val STREAMABLE_HTTP_JS_BIND_ADDRESS: String = "127.0.0.1:8002"

public class TestWithJsTests {
    @kotlin.test.Test
    public fun testWithJsStdioServer(): Result<Unit> {
        registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
        when (val tryResult = when (val tryResult = Command.new("npm").arg("install").currentDir("tests/test_with_js").spawn()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.wait()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val transport =
            when (val tryResult = TokioChildProcess.new(Command.new("node").configure({ cmd ->
                cmd.arg("tests/test_with_js/server.js")
            }))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val client = when (val tryResult = Unit.serve(transport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val resources = when (val tryResult = client.listAllResources()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        info("{:#?}", resources)
        val tools = when (val tryResult = client.listAllTools()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        info("{:#?}", tools)
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testWithJsStreamableHttpClient(): Result<Unit> {
        registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
        when (val tryResult = when (val tryResult = Command.new("npm").arg("install").currentDir("tests/test_with_js").spawn()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.wait()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val ct = CancellationToken.new()
        val service: StreamableHttpService<Calculator, LocalSessionManager> = StreamableHttpService.new({ Result.Ok(Calculator.new()) }, Result.default(), Result.default().copy(statefulMode = true, sseKeepAlive = null, cancellationToken = ct.childToken()))
        val router = Router.new().nestService("/mcp", service)
        val tcpListener = when (val tryResult = TcpListener.bind(STREAMABLE_HTTP_BIND_ADDRESS)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val handle =
            spawn(run {
                val ct1 = ct.clone()
                run {
                    serve(tcpListener, router).withGracefulShutdown(ct1.cancelledOwned())
                }
            })
        val exitStatus = when (val tryResult = when (val tryResult = Command.new("node").arg("tests/test_with_js/streamable_client.js").spawn()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.wait()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(exitStatus.success())
        ct.cancel()
        when (val tryResult = handle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testWithJsStreamableHttpServer(): Result<Unit> {
        registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
        when (val tryResult = when (val tryResult = Command.new("npm").arg("install").currentDir("tests/test_with_js").spawn()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.wait()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val transport = StreamableHttpClientTransport.fromUri("http://$streamableHttpJsBindAddress/mcp")
        val server = when (val tryResult = Command.new("node").arg("tests/test_with_js/streamable_server.js").spawn()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // waiting for server up
        sleep(Duration.fromMillis(1000))
        val client = when (val tryResult = Unit.serve(transport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val resources = when (val tryResult = client.listAllResources()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        info("{:#?}", resources)
        val tools = when (val tryResult = client.listAllTools()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        info("{:#?}", tools)
        val quitReason = when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = server.kill()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(when (quitReason) {
            QuitReason.Cancelled -> true
            else -> false
        })
        return Result.Ok(Unit)
    }
}
