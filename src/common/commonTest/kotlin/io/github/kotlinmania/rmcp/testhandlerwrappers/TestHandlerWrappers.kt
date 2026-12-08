// port-lint: tests tests/test_handler_wrappers.rs
package io.github.kotlinmania.rmcp.testhandlerwrappers

import io.github.kotlinmania.rmcp.testhandlerwrappers.common.handlers.TestClientHandler
import io.github.kotlinmania.rmcp.testhandlerwrappers.common.handlers.TestServer
import io.github.kotlinmania.rustlang.core.clone.clone

public class TestHandlerWrappersTests {
    @kotlin.test.Test
    public fun testWrappedServerHandlers() {
        // This test asserts that, when T: ServerHandler, both Holder<T> and Arc<T> also implement ServerHandler.
        fun <H : ServerHandler> acceptsServerHandler(handler: H) {}
        acceptsServerHandler(TestServer.new())
        acceptsServerHandler(TestServer.new())
    }

    @kotlin.test.Test
    public fun testWrappedClientHandlers() {
        // This test asserts that, when T: ClientHandler, both Holder<T> and Arc<T> also implement ClientHandler.
        fun <H : ClientHandler> acceptsClientHandler(handler: H) {}
        val client = TestClientHandler.new(false, false)
        acceptsClientHandler(client.clone())
        acceptsClientHandler(client)
    }
}
