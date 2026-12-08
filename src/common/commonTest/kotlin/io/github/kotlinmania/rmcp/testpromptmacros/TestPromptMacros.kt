// port-lint: tests tests/test_prompt_macros.rs
package io.github.kotlinmania.rmcp.testpromptmacros

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.ptr.nullVal
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public open class CodeReviewRequest(
    public var filePath: String,
    public var language: String,
) {
    public companion object
}

public open class Server internal constructor(
    promptRouterCtorArg: PromptRouter<Server>,
) : ServerHandler {
    public var promptRouter: PromptRouter<Server> = promptRouterCtorArg
        internal set

    public open fun clone(): Server = Server(promptRouter)

    /**
     * This prompt is used to review code for best practices.
     */
    public open fun codeReview(params: Parameters<CodeReviewRequest>): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.User, "Please review the ${params.first.language} code in: ${params.first.filePath}"), PromptMessage.newText(PromptMessageRole.Assistant, "I'll review this code for best practices and potential issues.".toString()))

    public open fun emptyParam(): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "This is a prompt with no parameters.".toString()))

    public companion object {
        public operator fun invoke(
            promptRouter: PromptRouter<Server>,
        ): Server = Server(
            promptRouterCtorArg = promptRouter,
        )

        public fun default(): Server = Server.new()

        public fun new(): Server = Server(promptRouter = Server.promptRouter())
    }
}

// define generic service trait
public interface DataService {
    public fun getContext(): String
}

// mock service for test
public open class MockDataService : DataService {
    public open fun clone(): MockDataService = MockDataService()

    public override fun getContext(): String = "mock context data".toString()

    public companion object
}

// define generic server
public open class GenericServer<DS : DataService> internal constructor(
    public var dataService: DS,
    promptRouterCtorArg: PromptRouter<GenericServer<DS>>,
) : ServerHandler {
    public var promptRouter: PromptRouter<GenericServer<DS>> = promptRouterCtorArg
        internal set

    public open fun clone(): GenericServer<DS> = GenericServer(dataService, promptRouter)

    public open fun getHelp(): GetPromptResult {
        val context = this.dataService.getContext()
        return GetPromptResult(description = "Contextual help based on service data".toString(), messages = mutableListOf(PromptMessage.newText(PromptMessageRole.User, "I need help with the current context.".toString()), PromptMessage.newText(PromptMessageRole.Assistant, "Based on the context '$context', here's how I can help...")))
    }

    public companion object {
        public operator fun <DS : DataService> invoke(
            dataService: DS,
            promptRouter: PromptRouter<GenericServer<DS>>,
        ): GenericServer<DS> = GenericServer<DS>(
            dataService = dataService,
            promptRouterCtorArg = promptRouter,
        )

        public fun <DS : DataService> new(dataService: DS): GenericServer<DS> = GenericServer(dataService = dataService, promptRouter = GenericServer.promptRouter())
    }
}

// Struct defined for testing optional field schema generation
public open class OptionalFieldTestSchema(
    public var description: String?,
) {
    public companion object
}

// Struct defined for testing optional i64 field schema generation and null handling
public open class OptionalI64TestSchema(
    public var count: Long?,
    public var mandatoryField: String,
) {
    public companion object
}

// Dummy struct to host the test prompt method
public open class OptionalSchemaTester internal constructor(
    promptRouterCtorArg: PromptRouter<OptionalSchemaTester>,
) : ServerHandler {
    public var promptRouter: PromptRouter<OptionalSchemaTester> = promptRouterCtorArg
        internal set

    public open fun clone(): OptionalSchemaTester = OptionalSchemaTester(promptRouter)

    // Dummy prompt function using the test schema as an aggregated parameter
    public open fun testOptional(req: Parameters<OptionalFieldTestSchema>): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Testing optional fields".toString()))

    // Prompt function to test optional i64 handling
    public open fun testOptionalI64(destructuredArg0: Parameters<OptionalI64TestSchema>): GetPromptResult {
        val req = destructuredArg0.value
        val message =
            when (val matchVal = req.count) {
                null -> "Received null count".toString()
                else -> {
                    val c = matchVal
                    "Received count: $c"
                }
            }
        return GetPromptResult(description = "Test result for optional i64".toString(), messages = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, message)))
    }

    // Implement ServerHandler to route prompt calls for OptionalSchemaTester

    public companion object {
        public operator fun invoke(
            promptRouter: PromptRouter<OptionalSchemaTester>,
        ): OptionalSchemaTester = OptionalSchemaTester(
            promptRouterCtorArg = promptRouter,
        )

        public fun default(): OptionalSchemaTester = OptionalSchemaTester.new()

        public fun new(): OptionalSchemaTester = OptionalSchemaTester(promptRouter = OptionalSchemaTester.promptRouter())
    }
}

// Define a dummy client handler
public open class DummyClientHandler : ClientHandler {
    public open fun clone(): DummyClientHandler = DummyClientHandler()

    public open fun getInfo(): ClientInfo = ClientInfo.default()

    public companion object
}

public class TestPromptMacrosTests {
    @kotlin.test.Test
    public fun testPromptMacros() {
        val server = Server.new()
        val result = server.codeReview(Parameters(CodeReviewRequest(filePath = "/src/main.rs".into(), language = "rust".into())))
        check(result.size == 2)
        check(result[0].role == PromptMessageRole.User)
        check(result[1].role == PromptMessageRole.Assistant)
    }

    @kotlin.test.Test
    public fun testPromptMacrosWithEmptyParam() {
        val attr = Server.emptyParamPromptAttr()
        println("$attr")
        check(attr.arguments == null) { "Empty param prompt should have no arguments" }
    }

    @kotlin.test.Test
    public fun testPromptMacrosWithGenerics() {
        val mockService = MockDataService()
        val server = GenericServer.new(mockService)
        val result = server.getHelp()
        check(result.description != null)
        check(result.messages.len() == 2)
        when (val matchVal = result.messages[1].content) {
            is PromptMessageContent.Text -> {
                val text = matchVal.text
                check(text.contains("mock context data"))
            }
            else -> error("Expected text content")
        }
    }

    @kotlin.test.Test
    public fun testPromptMacrosWithOptionalParam() {
        val attr = Server.codeReviewPromptAttr()
        val arguments = attr.arguments.asRef().unwrap()
        // Check that we have the expected number of arguments
        check(arguments.len() == 2)
        // Verify filePath is required
        val filePathArg = (arguments.iter().indexOf({ a -> a.name == "file_path" }).takeIf { it >= 0 })!!
        check(filePathArg.required == true)
        // Verify language is required
        val languageArg = (arguments.iter().indexOf({ a -> a.name == "language" }).takeIf { it >= 0 })!!
        check(languageArg.required == true)
    }

    @kotlin.test.Test
    public fun testOptionalFieldSchemaGenerationViaMacro() {
        // tests https://github.com/modelcontextprotocol/rust-sdk/issues/135
        // Get the attributes generated by the @prompt macro helper
        val promptAttr = OptionalSchemaTester.testOptionalPromptAttr()
        // Print the actual generated schema for debugging
        println("Actual arguments generated by macro: ${promptAttr.arguments}")
        // Verify the schema generated for the aggregated OptionalFieldTestSchema
        val arguments = promptAttr.arguments.expect("Should have arguments")
        // Check that we have an argument for the optional description field
        val descriptionArg = (arguments.iter().indexOf({ arg -> arg.name == "description" }).takeIf { it >= 0 } ?: error("Should have description argument"))
        // Assert that optional fields are marked as not required
        check(descriptionArg.required == false)
        // Check the description is correct
        check(descriptionArg.description.asDeref() == "An optional description field")
    }

    @kotlin.test.Test
    public fun testOptionalI64FieldWithNullInput(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        // Server setup
        val server = OptionalSchemaTester.new()
        val serverHandle =
            spawn(run {
                when (val tryResult = when (val tryResult = server.serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        // Create a simple client handler that just forwards prompt calls
        val clientHandler = DummyClientHandler.default()
        val client = when (val tryResult = clientHandler.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Test null case
        val result = when (val tryResult = client.getPrompt(GetPromptRequestParams(meta = null, name = "test_optional_i64".into(), arguments = json("count", nullVal, "mandatory_field", "test_null").asObject().unwrap().clone()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val resultText =
            when (val matchVal = result.messages.first()!!.content) {
                is PromptMessageContent.Text -> {
                    val text = matchVal.text
                    text
                }
                else -> error("Expected text content")
            }
        check(resultText == "Received null count")
        // Test Some case
        val someResult = when (val tryResult = client.getPrompt(GetPromptRequestParams(meta = null, name = "test_optional_i64".into(), arguments = json("count", 42, "mandatory_field", "test_some").asObject().unwrap().clone()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val someResultText =
            when (val matchVal1 = someResult.messages.first()!!.content) {
                is PromptMessageContent.Text -> {
                    val text1 = matchVal1.text
                    text1
                }
                else -> error("Expected text content")
            }
        check(someResultText == "Received count: 42")
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }
}
