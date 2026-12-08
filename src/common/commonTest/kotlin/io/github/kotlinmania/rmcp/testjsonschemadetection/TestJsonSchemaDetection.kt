// port-lint: tests tests/test_json_schema_detection.rs
package io.github.kotlinmania.rmcp.testjsonschemadetection

import io.github.kotlinmania.rustlang.core.result.Result

public open class TestData(
    public var value: String,
) {
    public companion object
}

public open class TestServer internal constructor(
    toolRouterCtorArg: ToolRouter<TestServer>,
) : ServerHandler {
    public var toolRouter: ToolRouter<TestServer> = toolRouterCtorArg
        internal set

    public open fun clone(): TestServer = TestServer(toolRouter)

    /**
     * Tool that returns Json<T> - should have output schema
     */
    public open fun withJson(): Result<Json<TestData>, String> = Result.Ok<Json<TestData>, String>(Json(TestData(value = "test".toString())))

    /**
     * Tool that returns regular type - should NOT have output schema
     */
    public open fun withoutJson(): Result<String, String> = Result.Ok<String, String>("test".toString())

    /**
     * Tool that returns Result with inner Json - should have output schema
     */
    public open fun resultWithJson(): Result<Json<TestData>, ErrorData> = Result.Ok<Json<TestData>, ErrorData>(Json(TestData(value = "test".toString())))

    /**
     * Tool with explicit outputSchema attribute - should have output schema
     */
    public open fun explicitSchema(): Result<String, String> = Result.Ok<String, String>("test".toString())

    public companion object {
        public operator fun invoke(
            toolRouter: ToolRouter<TestServer>,
        ): TestServer = TestServer(
            toolRouterCtorArg = toolRouter,
        )

        public fun default(): TestServer = TestServer.new()

        public fun new(): TestServer = TestServer(toolRouter = TestServer.toolRouter())
    }
}

public class TestJsonSchemaDetectionTests {
    @kotlin.test.Test
    public fun testJsonTypeGeneratesSchema() {
        val server = TestServer.new()
        val tools = server.toolRouter.listAll()
        // Find the with-json tool
        val jsonTool = (tools.iter().indexOf({ t -> t.name == "with-json" }).takeIf { it >= 0 })!!
        check(jsonTool.outputSchema != null) { "Json<T> return type should generate output schema" }
    }

    @kotlin.test.Test
    public fun testNonJsonTypeNoSchema() {
        val server = TestServer.new()
        val tools = server.toolRouter.listAll()
        // Find the without-json tool
        val nonJsonTool = (tools.iter().indexOf({ t -> t.name == "without-json" }).takeIf { it >= 0 })!!
        check(nonJsonTool.outputSchema == null) { "Regular return type should NOT generate output schema" }
    }

    @kotlin.test.Test
    public fun testResultWithJsonGeneratesSchema() {
        val server = TestServer.new()
        val tools = server.toolRouter.listAll()
        // Find the result-with-json tool
        val resultJsonTool = (tools.iter().indexOf({ t -> t.name == "result-with-json" }).takeIf { it >= 0 })!!
        check(resultJsonTool.outputSchema != null) { "Result<Json<T>, E> return type should generate output schema" }
    }

    @kotlin.test.Test
    public fun testExplicitSchemaOverride() {
        val server = TestServer.new()
        val tools = server.toolRouter.listAll()
        // Find the explicit-schema tool
        val explicitTool = (tools.iter().indexOf({ t -> t.name == "explicit-schema" }).takeIf { it >= 0 })!!
        check(explicitTool.outputSchema != null) { "Explicit output_schema attribute should work" }
    }
}
