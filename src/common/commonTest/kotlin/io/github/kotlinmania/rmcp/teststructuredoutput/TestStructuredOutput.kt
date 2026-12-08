// port-lint: tests tests/test_structured_output.rs
package io.github.kotlinmania.rmcp.teststructuredoutput

import io.github.kotlinmania.rmcp.testnotification.Server
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public open class CalculationRequest(
    public var a: Int,
    public var b: Int,
) {
    public companion object
}

public open class CalculationResult(
    public var sum: Int,
    public var product: Int,
) {
    public companion object
}

public open class UserInfo(
    public var name: String,
    public var age: UInt,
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
     * Tool that returns structured output
     */
    public open fun calculate(params: Parameters<CalculationRequest>): Result<Json<CalculationResult>, String> = Result.Ok<Json<CalculationResult>, String>(Json(CalculationResult(sum = params.first.a + params.first.b, product = params.first.a * params.first.b)))

    /**
     * Tool that returns regular string output
     */
    public open fun getGreeting(name: Parameters<String>): String = "Hello, ${name.first}!"

    /**
     * Tool that returns structured user info
     */
    public open fun getUser(userId: Parameters<String>): Result<Json<UserInfo>, String> =
        if (userId.first == "123") {
            Result.Ok<Json<UserInfo>, String>(Json(UserInfo(name = "Alice".toString(), age = 30u)))
        } else {
            Result.Err<Json<UserInfo>, String>("User not found".toString())
        }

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

public class TestStructuredOutputTests {
    @kotlin.test.Test
    public fun testToolWithOutputSchema() {
        val server = TestServer.new()
        val tools = server.toolRouter.listAll()
        // Find the calculate tool
        val calculateTool = (tools.iter().indexOf({ t -> t.name == "calculate" }).takeIf { it >= 0 })!!
        // Verify it has an output schema
        check(calculateTool.outputSchema != null)
        val schema = calculateTool.outputSchema.asRef().unwrap()
        // Check that the schema contains expected fields
        val schemaStr = toString(schema).unwrap()
        check(schemaStr.contains("sum"))
        check(schemaStr.contains("product"))
    }

    @kotlin.test.Test
    public fun testToolWithoutOutputSchema() {
        val server = TestServer.new()
        val tools = server.toolRouter.listAll()
        // Find the get-greeting tool
        val greetingTool = (tools.iter().indexOf({ t -> t.name == "get-greeting" }).takeIf { it >= 0 })!!
        // Verify it doesn't have an output schema (returns String)
        check(greetingTool.outputSchema == null)
    }

    @kotlin.test.Test
    public fun testStructuredContentInCallResult() {
        // Test creating a CallToolResult with structured content
        val structuredData = json("sum", 7, "product", 12)
        val result = CallToolResult.structured(structuredData.clone())
        check(!result.content.isEmpty())
        check(result.structuredContent != null)
        val contents = result.content
        check(contents.len() == 1)
        val contentText = contents.first()!!.asText()
        check(contentText != null)
        val contentValue: Value = fromStr(contentText.unwrap().text).unwrap()
        check(contentValue == structuredData)
        check(result.structuredContent.unwrap() == structuredData)
        check(result.isError == false)
    }

    @kotlin.test.Test
    public fun testStructuredErrorInCallResult() {
        // Test creating a CallToolResult with structured error
        val errorData = json("error_code", "NOT_FOUND", "message", "User not found")
        val result = CallToolResult.structuredError(errorData.clone())
        check(!result.content.isEmpty())
        check(result.structuredContent != null)
        val contents = result.content
        check(contents.len() == 1)
        val contentText = contents.first()!!.asText()
        check(contentText != null)
        val contentValue: Value = fromStr(contentText.unwrap().text).unwrap()
        check(contentValue == errorData)
        check(result.structuredContent.unwrap() == errorData)
        check(result.isError == true)
    }

    @kotlin.test.Test
    public fun testMutualExclusivityValidation() {
        open class Response(
            public var message: String,
        ) {
            public open fun clone(): Response = Response(message)
        }
        val response = Response(message = "Hello".into())
        // Test that content and structuredContent can both be passed separately
        val contentResult = CallToolResult.success(mutableListOf(Content.json(response.clone()).unwrap()))
        val structuredResult = CallToolResult.structured(json("message", "Hello"))
        // Verify the validation
        contentResult.intoTyped<Response>().expect("Failed to extract content")
        structuredResult.intoTyped<Response>().expect("Failed to extract content")
        // Try to create a result with both fields
        val jsonWithBoth = json("content", "type", "text", "text", "Hello", "structuredContent", "message", "Hello")
        // The deserialization itself should not fail
        val deserialized: Result<CallToolResult> = fromValue(jsonWithBoth)
        check(deserialized.isOk())
    }

    @kotlin.test.Test
    public fun testStructuredReturnConversion() {
        // Test that Json<T> converts to CallToolResult with structuredContent
        val calcResult = CalculationResult(sum = 7, product = 12)
        val structured = Json(calcResult)
        val result: Result<CallToolResult, ErrorData> = Server.tool.IntoCallToolResult.intoCallToolResult(structured)
        check(result.isOk())
        val callResult = result.unwrap()
        // Tools which return structured content should also return a serialized version as
        // Content.text for backwards compatibility.
        check(!callResult.content.isEmpty())
        check(callResult.structuredContent != null)
        val contents = callResult.content
        check(contents.len() == 1)
        val contentText = contents.first()!!.asText()
        check(contentText != null)
        val contentValue: Value = fromStr(contentText.unwrap().text).unwrap()
        val structuredValue = callResult.structuredContent.unwrap()
        check(contentValue == structuredValue)
        check(structuredValue["sum"] == 7)
        check(structuredValue["product"] == 12)
    }

    @kotlin.test.Test
    public fun testToolSerializationWithOutputSchema() {
        val server = TestServer.new()
        val tools = server.toolRouter.listAll()
        val calculateTool = (tools.iter().indexOf({ t -> t.name == "calculate" }).takeIf { it >= 0 })!!
        // Serialize the tool
        val serialized = toValue(calculateTool).unwrap()
        // Check that outputSchema is included
        check(serialized["outputSchema"].isObject())
        // Deserialize back
        val deserialized: Tool = fromValue(serialized).unwrap()
        check(deserialized.outputSchema != null)
    }

    @kotlin.test.Test
    public fun testOutputSchemaRequiresStructuredContent() {
        // Test that tools with outputSchema must use structuredContent
        val server = TestServer.new()
        val tools = server.toolRouter.listAll()
        // The calculate tool should have outputSchema
        val calculateTool = (tools.iter().indexOf({ t -> t.name == "calculate" }).takeIf { it >= 0 })!!
        check(calculateTool.outputSchema != null)
        // Directly call the tool and verify its result structure
        val params = Parameters(CalculationRequest(a = 5, b = 3))
        val result = server.calculate(params).unwrap()
        // Convert the Json<CalculationResult> to CallToolResult
        val callResult: Result<CallToolResult, ErrorData> = IntoCallToolResult.intoCallToolResult(result)
        check(callResult.isOk())
        val callResult1 = callResult.unwrap()
        // Verify it has structuredContent and content
        check(callResult1.structuredContent != null)
        check(!callResult1.content.isEmpty())
    }
}
