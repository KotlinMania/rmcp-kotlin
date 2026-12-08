// port-lint: tests tests/test_tool_macros.rs
package io.github.kotlinmania.rmcp.testtoolmacros

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.ptr.nullVal
import io.github.kotlinmania.rustlang.core.result.Result

// Test tool macros, including documentation for generated fns.

/**
 * Parameters for weather tool.
 */
public open class GetWeatherRequest(
    /**
     * City of interest.
     */
    public var city: String,
    /**
     * Date of interest.
     */
    public var date: String,
) {
    public companion object
}

/**
 * Trivial stateless server.
 */
public open class Server internal constructor(
    toolRouterCtorArg: ToolRouter<Server>,
) : ServerHandler {
    public var toolRouter: ToolRouter<Server> = toolRouterCtorArg
        internal set

    public open fun clone(): Server = Server(toolRouter)

    /**
     * This tool is used to get the weather of a city.
     */
    public open fun getWeather(city: Parameters<GetWeatherRequest>): String {
        (city).let { }
        return "rain".toString()
    }

    public open fun emptyParam() {}

    public companion object {
        public operator fun invoke(
            toolRouter: ToolRouter<Server>,
        ): Server = Server(
            toolRouterCtorArg = toolRouter,
        )

        /**
         * Create weather server.
         */
        public fun new(): Server = Server(toolRouter = Server.toolRouter())

        public fun default(): Server = Server.new()
    }
}

/**
 * Generic service trait.
 */
public interface DataService {
    /**
     * Get data from service.
     */
    public fun getData(): String
}

// mock service for test
public open class MockDataService : DataService {
    public open fun clone(): MockDataService = MockDataService()

    public override fun getData(): String = "mock data".toString()

    public companion object
}

/**
 * Generic server.
 */
public open class GenericServer<DS : DataService> internal constructor(
    public var dataService: DS,
    toolRouterCtorArg: ToolRouter<GenericServer<DS>>,
) : ServerHandler {
    public var toolRouter: ToolRouter<GenericServer<DS>> = toolRouterCtorArg
        internal set

    public open fun clone(): GenericServer<DS> = GenericServer(dataService, toolRouter)

    public open fun getData(): String = this.dataService.getData()

    public companion object {
        public operator fun <DS : DataService> invoke(
            dataService: DS,
            toolRouter: ToolRouter<GenericServer<DS>>,
        ): GenericServer<DS> = GenericServer<DS>(
            dataService = dataService,
            toolRouterCtorArg = toolRouter,
        )

        /**
         * Create data server instance.
         */
        public fun <DS : DataService> new(dataService: DS): GenericServer<DS> = GenericServer(dataService = dataService, toolRouter = GenericServer.toolRouter())
    }
}

/**
 * Struct defined for testing optional field schema generation.
 */
public open class OptionalFieldTestSchema(
    /**
     * Field description.
     */
    public var description: String?,
) {
    public companion object
}

/**
 * Struct defined for testing optional i64 field schema generation and null handling.
 */
public open class OptionalI64TestSchema(
    /**
     * Optional count field.
     */
    public var count: Long?,
    /**
     * Added to ensure non-empty object schema.
     */
    public var mandatoryField: String,
) {
    public companion object
}

/**
 * Dummy struct to host the test tool method.
 */
public open class OptionalSchemaTester internal constructor(
    toolRouterCtorArg: ToolRouter<OptionalSchemaTester>,
) : ServerHandler {
    public var toolRouter: ToolRouter<OptionalSchemaTester> = toolRouterCtorArg
        internal set

    public open fun clone(): OptionalSchemaTester = OptionalSchemaTester(toolRouter)

    // Dummy tool function using the test schema as an aggregated parameter
    public open fun testOptional(req: Parameters<OptionalFieldTestSchema>) {
        // Implementation doesn't matter for schema testing
        // Return type changed to () to satisfy IntoCallToolResult
    }

    // Tool function to test optional i64 handling
    public open fun testOptionalI64(destructuredArg0: Parameters<OptionalI64TestSchema>): String {
        val req = destructuredArg0.value
        return when (val matchVal = req.count) {
            null -> "Received null count".toString()
            else -> {
                val c = matchVal
                "Received count: $c"
            }
        }
    }

    // Implement ServerHandler to route tool calls for OptionalSchemaTester

    public companion object {
        public operator fun invoke(
            toolRouter: ToolRouter<OptionalSchemaTester>,
        ): OptionalSchemaTester = OptionalSchemaTester(
            toolRouterCtorArg = toolRouter,
        )

        public fun default(): OptionalSchemaTester = OptionalSchemaTester.new()

        /**
         * Create instance of optional schema tester service.
         */
        public fun new(): OptionalSchemaTester = OptionalSchemaTester(toolRouter = OptionalSchemaTester.toolRouter())
    }
}

// Define a dummy client handler
public open class DummyClientHandler : ClientHandler {
    public open fun clone(): DummyClientHandler = DummyClientHandler()

    public open fun getInfo(): ClientInfo = ClientInfo.default()

    public companion object
}

public class TestToolMacrosTests {
    @kotlin.test.Test
    public fun testToolMacros() {
        val server = Server.new()
        server.getWeather(Parameters(GetWeatherRequest(city = "Harbin".into(), date = "Yesterday".into())))
    }

    @kotlin.test.Test
    public fun testToolMacrosWithEmptyParam() {
        val attr = Server.emptyParamToolAttr()
        println("$attr")
        check(attr.inputSchema.get("type") == Value.String("object".toString()))
        check(attr.inputSchema.get("properties") == Value.Object(Map.new()))
    }

    @kotlin.test.Test
    public fun testToolMacrosWithGenerics() {
        val mockService = MockDataService()
        val server = GenericServer.new(mockService)
        check(server.getData() == "mock data")
    }

    @kotlin.test.Test
    public fun testToolMacrosWithOptionalParam() {
        val attr = Server.getWeatherToolAttr()
        // println("(_attr:?)");
        val attrType = attr.inputSchema.get("properties")!!.get("city")!!.get("type")!!
        println("_attr.input_schema: $attrType")
        check(attrType.unwrap() == "string")
    }

    @kotlin.test.Test
    public fun testOptionalFieldSchemaGenerationViaMacro() {
        // tests https://github.com/modelcontextprotocol/rust-sdk/issues/135
        // Get the attributes generated by the @tool macro helper
        val toolAttr = OptionalSchemaTester.testOptionalToolAttr()
        // Print the actual generated schema for debugging
        println("Actual input schema generated by macro: ${toolAttr.inputSchema}")
        // Verify the schema generated for the aggregated OptionalFieldTestSchema
        // by the macro infrastructure (which should now use OpenAPI 3 settings)
        val inputSchemaMap = toolAttr.inputSchema
        // Dereference Arc<JsonObject>
        // Check the schema for the `description` property within the input schema
        val properties = (inputSchemaMap.get("properties") ?: error("Schema should have properties")).asObject().unwrap()
        val descriptionSchema = (properties.get("description") ?: error("Properties should include description")).asObject().unwrap()
        // Assert that the format is now `type: "string", nullable: true`
        check(descriptionSchema.get("type")?.let({ v -> v.unwrap() }) == "string")
        check(descriptionSchema.get("nullable")?.let({ v -> v.asBool().unwrap() }) == true)
        // We still check the description is correct
        check(descriptionSchema.get("description")?.let({ v -> v.unwrap() }) == "An optional description field")
        // Ensure the old type: [T, null]' format is NOT used
        val typeValue = descriptionSchema.get("type")!!
        check(!typeValue.isArray()) { "Schema type should not be an array [T, null]" }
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
        // Create a simple client handler that just forwards tool calls
        val clientHandler = DummyClientHandler.default()
        val client = when (val tryResult = clientHandler.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Test null case
        val result = when (val tryResult = client.callTool(CallToolRequestParams(meta = null, name = "test_optional_i64".into(), arguments = json("count", nullVal, "mandatory_field", "test_null").asObject().unwrap().clone(), task = null))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val resultText = (result.content.first()?.let({ content -> content.raw.asText() })?.let({ text -> text.text }) ?: error("Expected text content"))
        check(resultText == "Received null count")
        // Test Some case
        val someResult = when (val tryResult = client.callTool(CallToolRequestParams(meta = null, name = "test_optional_i64".into(), arguments = json("count", 42, "mandatory_field", "test_some").asObject().unwrap().clone(), task = null))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val someResultText = (someResult.content.first()?.let({ content -> content.raw.asText() })?.let({ text -> text.text }) ?: error("Expected text content"))
        check(someResultText == "Received count: 42")
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }
}
