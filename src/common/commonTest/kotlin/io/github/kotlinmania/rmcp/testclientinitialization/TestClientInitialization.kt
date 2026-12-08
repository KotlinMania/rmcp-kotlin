// port-lint: tests tests/test_client_initialization.rs
package io.github.kotlinmania.rmcp.testclientinitialization

import io.github.kotlinmania.rmcp.testclientinitialization.common.handlers.TestClientHandler
import io.github.kotlinmania.rustlang.core.result.Result

public class TestClientInitializationTests {
    @kotlin.test.Test
    public fun testClientInitHandlesJsonrpcError() {
        val (serverTransport, clientTransport) = duplex(1024)
        val clientHandle = spawn(TestClientHandler.new(true, true).serve(clientTransport))
        spawn(run {})
        val result = clientHandle.unwrap()
        check(result.isErr())
        when {
            result is Result.Err<*, *> && result.errValue() is ClientInitializeError.JsonRpcError -> {
                val errValueVal = result.errValue()
                val (errorData) = errValueVal as ClientInitializeError.JsonRpcError
                check(errorData.code == ErrorCode(-32600))
                check(errorData.message == "Invalid Request")
            }
            else -> error("Expected ClientInitializeError::JsonRpcError")
        }
    }
}
