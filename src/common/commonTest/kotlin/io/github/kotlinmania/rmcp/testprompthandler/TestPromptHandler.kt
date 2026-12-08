// port-lint: tests tests/test_prompt_handler.rs
package io.github.kotlinmania.rmcp.testprompthandler

import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public open class TestPromptServer internal constructor(
    promptRouterCtorArg: PromptRouter<TestPromptServer>,
) : ServerHandler {
    public var promptRouter: PromptRouter<TestPromptServer> = promptRouterCtorArg
        internal set

    public open fun clone(): TestPromptServer = TestPromptServer(promptRouter)

    public companion object {
        public operator fun invoke(
            promptRouter: PromptRouter<TestPromptServer>,
        ): TestPromptServer = TestPromptServer(
            promptRouterCtorArg = promptRouter,
        )

        public fun default(): TestPromptServer = TestPromptServer.new()

        public fun new(): TestPromptServer = TestPromptServer(promptRouter = PromptRouter.new())
    }
}

public open class CustomRouterServer internal constructor(
    customRouterCtorArg: PromptRouter<CustomRouterServer>,
) : ServerHandler {
    public var customRouter: PromptRouter<CustomRouterServer> = customRouterCtorArg
        internal set

    public open fun clone(): CustomRouterServer = CustomRouterServer(customRouter)

    public open fun getCustomRouter(): PromptRouter<CustomRouterServer> = this.customRouter

    public companion object {
        public operator fun invoke(
            customRouter: PromptRouter<CustomRouterServer>,
        ): CustomRouterServer = CustomRouterServer(
            customRouterCtorArg = customRouter,
        )

        public fun default(): CustomRouterServer = CustomRouterServer.new()

        public fun new(): CustomRouterServer = CustomRouterServer(customRouter = PromptRouter.new())
    }
}

public open class GenericPromptServer<T> internal constructor(
    promptRouterCtorArg: PromptRouter<GenericPromptServer<T>>,
    public var marker: Unit,
) : ServerHandler {
    public var promptRouter: PromptRouter<GenericPromptServer<T>> = promptRouterCtorArg
        internal set

    public open fun clone(): GenericPromptServer<T> = GenericPromptServer(promptRouter, marker)

    public companion object {
        public operator fun <T> invoke(
            promptRouter: PromptRouter<GenericPromptServer<T>>,
            marker: Unit,
        ): GenericPromptServer<T> = GenericPromptServer<T>(
            promptRouterCtorArg = promptRouter,
            marker = marker,
        )

        public fun <T> default(): GenericPromptServer<T> = GenericPromptServer.new()

        public fun <T> new(): GenericPromptServer<T> = GenericPromptServer(promptRouter = PromptRouter.new(), marker = Unit)
    }
}

public open class NestedServer internal constructor(
    promptRouterCtorArg: PromptRouter<NestedServer>,
) : ServerHandler {
    public var promptRouter: PromptRouter<NestedServer> = promptRouterCtorArg
        internal set

    public open fun clone(): NestedServer = NestedServer(promptRouter)

    public companion object {
        public operator fun invoke(
            promptRouter: PromptRouter<NestedServer>,
        ): NestedServer = NestedServer(
            promptRouterCtorArg = promptRouter,
        )

        public fun new(): NestedServer = NestedServer(promptRouter = PromptRouter.new())
    }
}

public class TestPromptHandlerNestedTests {
    @kotlin.test.Test
    public fun testNestedPromptHandler() {
        // Verify it implements ServerHandler
        fun <T : ServerHandler> assertServerHandler(arg0: T) {}
        val server = NestedServer.new()
        assertServerHandler(server)
    }
}

public class TestPromptHandlerTests {
    @kotlin.test.Test
    public fun testPromptHandlerBasic() {
        // Test that the server implements ServerHandler
        fun <T : ServerHandler> assertServerHandler(arg0: T) {}
        val server = TestPromptServer.new()
        assertServerHandler(server)
        // Test that the prompt router is accessible
        check(server.promptRouter.listAll().len() == 0)
    }

    @kotlin.test.Test
    public fun testPromptHandlerCustomRouter() {
        // Test that the server implements ServerHandler
        fun <T : ServerHandler> assertServerHandler(arg0: T) {}
        val server = CustomRouterServer.new()
        assertServerHandler(server)
        // Test that the custom router is used
        check(server.customRouter.listAll().len() == 0)
    }

    @kotlin.test.Test
    public fun testPromptHandlerWithGenerics() {
        // Test that generic server implements ServerHandler
        fun <T : ServerHandler> assertServerHandler(arg0: T) {}
        val server = GenericPromptServer.new()
        assertServerHandler(server)
        // Test with a different generic type
        val server2 = GenericPromptServer.new()
        assertServerHandler(server2)
    }

    @kotlin.test.Test
    public fun testPromptHandlerTraitImplementation() {
        // This test verifies that the promptHandler macro generates proper ServerHandler implementation
        // The actual method signatures are tested through the ServerHandler trait bound
        fun <T : ServerHandler> compileTimeCheck() {}
        compileTimeCheck<TestPromptServer>()
        compileTimeCheck<CustomRouterServer>()
        compileTimeCheck<GenericPromptServer<String>>()
    }
}
