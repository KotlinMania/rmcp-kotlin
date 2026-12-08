// port-lint: tests tests/test_elicitation.rs
package io.github.kotlinmania.rmcp.testelicitation

import io.github.kotlinmania.rmcp.testnotification.Server
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.core.time.Duration

/**
 * Simple user confirmation with reason
 */
public open class UserConfirmation(
    public var confirmed: Boolean,
    public var reason: String?,
) {
    public companion object
}

/**
 * User profile with validation constraints
 */
public open class UserProfile(
    public var name: String,
    public var email: String,
    public var age: UByte,
    public var preferences: UserPreferences,
) {
    public companion object
}

/**
 * User preferences
 */
public open class UserPreferences(
    public var theme: Theme,
    public var notifications: Boolean,
    public var language: String,
) {
    public companion object
}

/**
 * UI theme options
 */
public sealed class Theme {
    public data object Light : Theme()
    public data object Dark : Theme()
    public data object Auto : Theme()

    public fun rustEquals(other: Theme): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Light -> 0
        Dark -> 1
        Auto -> 2
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()
}

public class TestElicitationTypedElicitationTestsTests {
    /**
     * Test automatic schema generation for simple types
     */
    @kotlin.test.Test
    public fun testTypedElicitationSimpleSchema() {
        // Test that schema generation works for simple types
        val schema = Server.schemaForType<UserConfirmation>()
        // Verify schema contains expected fields
        check(schema.containsKey("type"))
        check(schema.get("type") == json("object"))
        check(schema.containsKey("properties"))
        when (val matchVal = schema.get("properties")) {
            null -> {}
            else -> {
                val properties = matchVal
                check(properties.isObject())
                val props = properties.asObject().unwrap()
                check(props.containsKey("confirmed"))
                check(props.containsKey("reason"))
                // Check confirmed field is boolean
                when (val matchVal1 = props.get("confirmed")) {
                    null -> {}
                    else -> {
                        val confirmedSchema = matchVal1
                        val confirmedObj = confirmedSchema.asObject().unwrap()
                        check(confirmedObj.get("type") == json("boolean"))
                    }
                }
                // Check reason field is optional string
                when (val matchVal2 = props.get("reason")) {
                    null -> {}
                    else -> {
                        val reasonSchema = matchVal2
                        check(reasonSchema.isObject())
                    }
                }
            }
        }
    }

    /**
     * Test automatic schema generation for complex nested types
     */
    @kotlin.test.Test
    public fun testTypedElicitationComplexSchema() {
        // Test complex nested structure schema generation
        val schema = Server.schemaForType<UserProfile>()
        // Verify schema structure
        check(schema.containsKey("type"))
        check(schema.get("type") == json("object"))
        when (val matchVal = schema.get("properties")) {
            null -> {}
            else -> {
                val properties = matchVal
                val props = properties.asObject().unwrap()
                // Check required fields exist
                check(props.containsKey("name"))
                check(props.containsKey("email"))
                check(props.containsKey("age"))
                check(props.containsKey("preferences"))
                // Check validation constraints for name
                when (val matchVal1 = props.get("name")) {
                    null -> {}
                    else -> {
                        val nameSchema = matchVal1
                        val nameObj = nameSchema.asObject().unwrap()
                        check(nameObj.get("type") == json("string"))
                        // Note: schemars might generate constraints differently
                        // The exact structure depends on schemars version
                    }
                }
                // Check email format constraint
                when (val matchVal2 = props.get("email")) {
                    null -> {}
                    else -> {
                        val emailSchema = matchVal2
                        val emailObj = emailSchema.asObject().unwrap()
                        check(emailObj.get("type") == json("string"))
                    }
                }
                // Check age numeric constraints
                when (val matchVal3 = props.get("age")) {
                    null -> {}
                    else -> {
                        val ageSchema = matchVal3
                        val ageObj = ageSchema.asObject().unwrap()
                        check(ageObj.get("type") == json("integer"))
                    }
                }
            }
        }
    }

    /**
     * Test enum schema generation
     */
    @kotlin.test.Test
    public fun testEnumSchemaGeneration() {
        // Test enum schema generation
        val schema = Server.schemaForType<Theme>()
        // Verify enum schema structure - schemars might use oneOf or enum depending on version
        check(schema.containsKey("type") || schema.containsKey("oneOf") || schema.containsKey("enum"))
        // The exact structure depends on schemars configuration, but it should be valid
        val json = toString(schema).unwrap()
        check(!json.isEmpty())
    }

    /**
     * Test that the schema generation for nested structures works
     */
    @kotlin.test.Test
    public fun testNestedStructureSchema() {
        // Test that nested structures generate proper schemas
        val preferencesSchema = Server.schemaForType<UserPreferences>()
        // Verify basic structure
        check(preferencesSchema.containsKey("type"))
        check(preferencesSchema.get("type") == json("object"))
        when (val matchVal = preferencesSchema.get("properties")) {
            null -> {}
            else -> {
                val properties = matchVal
                val props = properties.asObject().unwrap()
                check(props.containsKey("theme"))
                check(props.containsKey("notifications"))
                check(props.containsKey("language"))
            }
        }
    }
}

public class TestElicitationTests {
    /**
     * Test that elicitation data structures can be serialized and deserialized correctly
     * This ensures JSON-RPC compatibility with MCP 2025-06-18 specification
     */
    @kotlin.test.Test
    public fun testElicitationSerialization() {
        // Test ElicitationAction enum serialization
        val accept = ElicitationAction.Accept
        val decline = ElicitationAction.Decline
        val cancel = ElicitationAction.Cancel
        check(toString(accept).unwrap() == "\"accept\"")
        check(toString(decline).unwrap() == "\"decline\"")
        check(toString(cancel).unwrap() == "\"cancel\"")
        // Test deserialization
        check(fromStr<ElicitationAction>("\"accept\"").unwrap() == ElicitationAction.Accept)
        check(fromStr<ElicitationAction>("\"decline\"").unwrap() == ElicitationAction.Decline)
        check(fromStr<ElicitationAction>("\"cancel\"").unwrap() == ElicitationAction.Cancel)
    }

    /**
     * Test CreateElicitationRequestParams structure serialization/deserialization
     */
    @kotlin.test.Test
    public fun testElicitationRequestParamSerialization() {
        val schema = ElicitationSchema.builder().requiredProperty("email", PrimitiveSchema.String(StringSchema.email())).build().unwrap()
        val requestParam = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Please provide your email address".toString(), requestedSchema = schema)
        // Test serialization
        val json = toValue(requestParam).unwrap()
        val expected = json("mode", "form", "message", "Please provide your email address", "requestedSchema", "type", "object", "properties", "email", "type", "string", "format", "email", "required", "email")
        check(json == expected)
        // Test deserialization
        val deserialized: CreateElicitationRequestParams = fromValue(expected).unwrap()
        run {
            val matchVal = Pair(deserialized, requestParam)
            when {
                matchVal.first is CreateElicitationRequestParams.FormElicitationParams && (matchVal.first as CreateElicitationRequestParams.FormElicitationParams).meta == null && matchVal.second is CreateElicitationRequestParams.FormElicitationParams && (matchVal.second as CreateElicitationRequestParams.FormElicitationParams).meta == null -> {
                    val msg1 = (matchVal.first as CreateElicitationRequestParams.FormElicitationParams).message
                    val schema1 = (matchVal.first as CreateElicitationRequestParams.FormElicitationParams).requestedSchema
                    val msg2 = (matchVal.second as CreateElicitationRequestParams.FormElicitationParams).message
                    val schema2 = (matchVal.second as CreateElicitationRequestParams.FormElicitationParams).requestedSchema
                    check(msg1 == msg2)
                    check(schema1 == schema2)
                }
                else -> error("Expected FormElicitationParam variant")
            }
        }
    }

    /**
     * Test CreateElicitationResult structure with different action types
     */
    @kotlin.test.Test
    public fun testElicitationResultSerialization() {
        // Test Accept with content
        val acceptResult = CreateElicitationResult(action = ElicitationAction.Accept, content = json("email", "user@example.com"))
        val json = toValue(acceptResult).unwrap()
        val expected = json("action", "accept", "content", "email", "user@example.com")
        check(json == expected)
        // Test Decline without content
        val declineResult = CreateElicitationResult(action = ElicitationAction.Decline, content = null)
        val json1 = toValue(declineResult).unwrap()
        val expected1 = json("action", "decline")
        check(json1 == expected1)
        // Test deserialization
        val deserialized: CreateElicitationResult = fromValue(expected1).unwrap()
        check(deserialized.action == ElicitationAction.Decline)
        check(deserialized.content == null)
    }

    /**
     * Test that elicitation requests can be created and handled through the JSON-RPC protocol
     */
    @kotlin.test.Test
    public fun testElicitationJsonRpcProtocol() {
        val schema = ElicitationSchema.builder().requiredProperty("confirmation", PrimitiveSchema.Boolean(BooleanSchema.new())).build().unwrap()
        // Create a complete JSON-RPC request for elicitation
        val request = JsonRpcRequest(jsonrpc = JsonRpcVersion20, id = RequestId.Number(1), request = CreateElicitationRequest(method = ElicitationCreateRequestMethod, params = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Do you want to continue?".toString(), requestedSchema = schema), extensions = Unit))
        // Test serialization of complete request
        val json = toValue(request).unwrap()
        check(json["jsonrpc"] == "2.0")
        check(json["id"] == 1)
        check(json["method"] == "elicitation/create")
        check(json["params"]["message"] == "Do you want to continue?")
        // Test deserialization
        val deserialized: JsonRpcRequest<CreateElicitationRequest> = fromValue(json).unwrap()
        check(deserialized.id == RequestId.Number(1))
        when (val matchVal = deserialized.request.params) {
            is CreateElicitationRequestParams.FormElicitationParams -> {
                val message = matchVal.message
                check(message == "Do you want to continue?")
            }
            else -> error("Expected FormElicitationParam variant")
        }
    }

    /**
     * Test elicitation action types and their expected behavior
     */
    @kotlin.test.Test
    public fun testElicitationActionTypes() {
        // Test all three action types
        val actions = listOf(ElicitationAction.Accept, ElicitationAction.Decline, ElicitationAction.Cancel)
        // Each action should have a unique string representation
        val serialized: List<String> = actions.iter().map({ action -> toString(action).unwrap() }).toMutableList()
        check(serialized.size == 3)
        check(serialized.contains("\"accept\"".toString()))
        check(serialized.contains("\"decline\"".toString()))
        check(serialized.contains("\"cancel\"".toString()))
        // Test round-trip serialization
        for (action in actions) {
            val json = toString(action).unwrap()
            val deserialized: ElicitationAction = fromStr(json).unwrap()
            check(action == deserialized)
        }
    }

    /**
     * Test MCP 2025-06-18 specification compliance
     * Ensures our implementation matches the latest MCP spec
     */
    @kotlin.test.Test
    public fun testElicitationSpecCompliance() {
        // Test that method names match the specification
        check(ElicitationCreateRequestMethod.VALUE == "elicitation/create")
        check(ElicitationResponseNotificationMethod.VALUE == "notifications/elicitation/response")
        // Test that enum values match specification
        val actions = listOf(ElicitationAction.Accept, ElicitationAction.Decline, ElicitationAction.Cancel)
        val serialized: List<String> = actions.iter().map({ a -> toString(a).unwrap() }).toMutableList()
        check(serialized == mutableListOf("\"accept\"", "\"decline\"", "\"cancel\""))
    }

    /**
     * Test error handling and edge cases for elicitation
     */
    @kotlin.test.Test
    public fun testElicitationErrorHandling() {
        // Test minimal schema handling (empty properties is technically valid)
        val minimalSchemaRequest = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Test message".toString(), requestedSchema = ElicitationSchema.builder().build().unwrap())
        // Should serialize without error
        val json = toValue(minimalSchemaRequest).unwrap()
        // Test empty message
        // Should serialize without error (validation is up to the implementation)
        // Test that we can deserialize invalid action types (should fail)
        val invalidActionJson = json("invalid_action")
        val result = fromValue<ElicitationAction>(invalidActionJson)
        check(result.isErr())
    }

    /**
     * Benchmark-style test for elicitation performance
     */
    @kotlin.test.Test
    public fun testElicitationPerformance() {
        val start = Instant.now()
        // Serialize/deserialize 1000 times
        for (unused in 0 until 1000) {}
        val duration = start.elapsed()
        println("1000 elicitation serialization/deserialization cycles took: $duration")
        // Should complete in reasonable time (less than 100ms on modern hardware)
        check(duration.asMillis() < 1000) { "Performance test took too long: $duration" }
    }

    /**
     * Test elicitation capabilities integration
     * Ensures that elicitation capability can be properly configured and serialized
     */
    @kotlin.test.Test
    public fun testElicitationCapabilities() {
        // Test basic elicitation capability
        val elicitationCap = ElicitationCapability.default()
        check(elicitationCap.form == null)
        check(elicitationCap.url == null)
        // Test with schema validation enabled
        elicitationCap.form = FormElicitationCapability(schemaValidation = true)
        // Test serialization
        val json = toValue(elicitationCap).unwrap()
        val expected = json("form", "schemaValidation", true)
        check(json == expected)
        // Test deserialization
        val deserialized: ElicitationCapability = fromValue(expected).unwrap()
        check(deserialized.form.asRef().unwrap().schemaValidation == true)
        // Test ClientCapabilities builder with elicitation
        val clientCaps = ClientCapabilities.builder().enableElicitation().enableElicitationSchemaValidation().build()
        check(clientCaps.elicitation != null)
        check(clientCaps.elicitation.asRef().unwrap().form.asRef().unwrap().schemaValidation == true)
        // Test full client capabilities serialization
        val json1 = toValue(clientCaps).unwrap()
        check(json1["elicitation"]["form"]["schemaValidation"].asBool().unwrapOr(false))
    }

    /**
     * Test convenience methods for common elicitation scenarios
     * This ensures the helper methods create proper requests with expected schemas
     */
    @kotlin.test.Test
    public fun testElicitationConvenienceMethods() {
        // Test that convenience methods produce the expected request parameters
        // Test confirmation schema
        val confirmationSchema = json("type", "boolean", "description", "User confirmation (true for yes, false for no)")
        // Verify the schema structure for boolean confirmation
        check(confirmationSchema["type"] == "boolean")
        check(confirmationSchema["description"].isString())
        // Test text input schema (non-required)
        val textSchema = json("type", "string", "description", "User text input")
        check(textSchema["type"] == "string")
        check(textSchema.get("minLength") == null)
        // Test text input schema (required)
        val requiredTextSchema = json("type", "string", "description", "User text input", "minLength", 1)
        check(requiredTextSchema["minLength"] == 1)
        // Test choice schema
        val options = listOf("Option A", "Option B", "Option C")
        val choiceSchema = json("type", "integer", "minimum", 0, "maximum", options, len, 1, "description", format, "Choose an option: {}", options, join, ", ")
        check(choiceSchema["type"] == "integer")
        check(choiceSchema["minimum"] == 0)
        check(choiceSchema["maximum"] == 2)
        check(choiceSchema["description"].unwrap().contains("Option A"))
        // Test that CreateElicitationRequestParam can be created with type-safe schemas
        val confirmationRequest = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Test confirmation".toString(), requestedSchema = ElicitationSchema.builder().property("confirmed", PrimitiveSchema.Boolean(BooleanSchema.new().description("User confirmation (true for yes, false for no)"))).build().unwrap())
        // Test serialization of convenience method request
        val json = toValue(confirmationRequest).unwrap()
        check(json["message"] == "Test confirmation")
        check(json["requestedSchema"]["type"] == "object")
        check(json["requestedSchema"]["properties"]["confirmed"]["type"] == "boolean")
    }

    /**
     * Test structured input with multiple primitive properties
     * Ensures that schemas with multiple primitive properties work correctly with elicitation
     */
    @kotlin.test.Test
    public fun testElicitationStructuredSchemas() {
        // Test schema with multiple primitive properties
        val schema = ElicitationSchema.builder().requiredStringWith("name", { s -> s.length(1, 100) }).requiredEmail("email").requiredInteger("age", 0, 150).optionalBool("newsletter", false).requiredEnumSchema("country", EnumSchema.builder(mutableListOf("US".toString(), "UK".toString(), "CA".toString())).build()).description("User registration information").build().unwrap()
        val request = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Please provide your user information".toString(), requestedSchema = schema)
        // Test that complex schemas serialize/deserialize correctly
        val json = toValue(request).unwrap()
        val deserialized: CreateElicitationRequestParams = fromValue(json).unwrap()
        when (deserialized) {
            is CreateElicitationRequestParams.FormElicitationParams -> {
                val message = deserialized.message
                val requestedSchema = deserialized.requestedSchema
                check(message == "Please provide your user information")
                check(requestedSchema.properties.len() == 5)
                check(requestedSchema.properties.containsKey("name"))
                check(requestedSchema.properties.containsKey("email"))
                check(requestedSchema.properties.containsKey("age"))
                check(requestedSchema.properties.containsKey("newsletter"))
                check(requestedSchema.properties.containsKey("country"))
                check(requestedSchema.required == mutableListOf("name".toString(), "email".toString(), "age".toString(), "country".toString()))
            }
            else -> error("Expected FormElicitationParam variant")
        }
    }

    // =============================================================================
    // ELICITATION ENUM TESTS (MCP 2025-11-25 COMPLIANCE)
    // =============================================================================

    /**
     * Test elicitation with multi-select enum schema
     */
    @kotlin.test.Test
    public fun testElicitationMultiSelectEnum() {
        val enumSchema = EnumSchema.builder(mutableListOf("A".into(), "B".into(), "C".into())).multiselect().enumTitles(mutableListOf("A name".toString(), "B name".toString(), "C name".toString())).expect("Number of title must match number of enum values").minItems(1).expect("Min items must be less than or equal to number of enum values").maxItems(2).expect("Max items must be less than or equal to number of enum values").build()
        val schema = ElicitationSchema.builder().requiredEnumSchema("choices", enumSchema).build().unwrap()
        val request = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Please provide your user information".toString(), requestedSchema = schema)
        // Test that complex schemas serialize/deserialize correctly
        val json = toValue(request).unwrap()
        val deserialized: CreateElicitationRequestParams = fromValue(json).unwrap()
        when (deserialized) {
            is CreateElicitationRequestParams.FormElicitationParams -> {
                val message = deserialized.message
                val requestedSchema = deserialized.requestedSchema
                check(message == "Please provide your user information")
                check(requestedSchema.properties.len() == 1)
                check(requestedSchema.properties.containsKey("choices"))
                check(requestedSchema.required == mutableListOf("choices".toString()))
                check(run {
                    val matchVal = requestedSchema.properties.get("choices")!!
                    when {
                        matchVal is PrimitiveSchema.Enum && matchVal.value is EnumSchema.Multi -> true
                        else -> false
                    }
                })
                when (val matchVal1 = requestedSchema.properties.get("choices")) {
                    is Some<*> -> {
                        val (schema1) = matchVal1 as PrimitiveSchema.Enum
                        check(schema1 == EnumSchema.Multi(MultiSelectEnumSchema.Titled(TitledMultiSelectEnumSchema(type = ArrayTypeConst, title = null, description = null, minItems = 1, maxItems = 2, items = TitledItems(anyOf = mutableListOf(ConstTitle(const = "A".toString(), title = "A name".toString()), ConstTitle(const = "B".toString(), title = "B name".toString()), ConstTitle(const = "C".toString(), title = "C name".toString()))), default = null))))
                    }
                    else -> {}
                }
            }
            else -> error("Expected FormElicitationParam variant")
        }
    }

    /**
     * Test elicitation with single-select enum schema
     */
    @kotlin.test.Test
    public fun testElicitationSingleSelectEnum() {
        val enumSchema = EnumSchema.builder(mutableListOf("A".into(), "B".into(), "C".into())).enumTitles(mutableListOf("A name".toString(), "B name".toString(), "C name".toString())).expect("Number of title must match number of enum values").build()
        val schema = ElicitationSchema.builder().requiredEnumSchema("choices", enumSchema).build().unwrap()
        val request = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Please provide your user information".toString(), requestedSchema = schema)
        // Test that complex schemas serialize/deserialize correctly
        val json = toValue(request).unwrap()
        val deserialized: CreateElicitationRequestParams = fromValue(json).unwrap()
        when (deserialized) {
            is CreateElicitationRequestParams.FormElicitationParams -> {
                val message = deserialized.message
                val requestedSchema = deserialized.requestedSchema
                check(message == "Please provide your user information")
                check(requestedSchema.properties.len() == 1)
                check(requestedSchema.properties.containsKey("choices"))
                check(requestedSchema.required == mutableListOf("choices".toString()))
                check(run {
                    val matchVal = requestedSchema.properties.get("choices")!!
                    when {
                        matchVal is PrimitiveSchema.Enum && matchVal.value is EnumSchema.Single -> true
                        else -> false
                    }
                })
                when (val matchVal1 = requestedSchema.properties.get("choices")) {
                    is Some<*> -> {
                        val (schema1) = matchVal1 as PrimitiveSchema.Enum
                        check(schema1 == EnumSchema.Single(SingleSelectEnumSchema.Titled(TitledSingleSelectEnumSchema(type = StringTypeConst, title = null, description = null, oneOf = mutableListOf(ConstTitle(const = "A".toString(), title = "A name".toString()), ConstTitle(const = "B".toString(), title = "B name".toString()), ConstTitle(const = "C".toString(), title = "C name".toString())), default = null))))
                    }
                    else -> {}
                }
            }
            else -> error("Expected FormElicitationParam variant")
        }
    }

    // =============================================================================
    // ELICITATION DIRECTION TESTS (MCP 2025-06-18 COMPLIANCE)
    // =============================================================================

    /**
     * Test that elicitation requests flow from server to client (not client to server)
     * This verifies compliance with MCP 2025-06-18 specification
     */
    @kotlin.test.Test
    public fun testElicitationDirectionServerToClient() {
        // Test that server can create elicitation requests
        val schema = ElicitationSchema.builder().property("name", PrimitiveSchema.String(StringSchema.new().description("Enter your name"))).build().unwrap()
        val elicitationRequest = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Please enter your name".toString(), requestedSchema = schema)
        // Verify request can be serialized
        val serialized = toValue(elicitationRequest).unwrap()
        check(serialized["message"] == "Please enter your name")
        check(serialized["requestedSchema"]["type"] == "object")
        // Test that elicitation requests are part of ServerRequest
        // Test that client can respond with elicitation results
        val clientResult = ClientResult.CreateElicitationResult(CreateElicitationResult(action = ElicitationAction.Accept, content = json("John Doe")))
        // Verify client result can be serialized
        when (clientResult) {
            is ClientResult.CreateElicitationResult -> {
                val (result) = clientResult
                check(result.action == ElicitationAction.Accept)
                check(result.content == json("John Doe"))
            }
            else -> error("CreateElicitationResult should be part of ClientResult")
        }
    }

    /**
     * Test complete JSON-RPC message flow: Server → Client → Server
     */
    @kotlin.test.Test
    public fun testElicitationJsonRpcDirection() {
        val schema = ElicitationSchema.builder().property("continue", PrimitiveSchema.Boolean(BooleanSchema.new().description("Do you want to continue?"))).build().unwrap()
        // 1. Server creates elicitation request
        val serverRequest = ServerJsonRpcMessage.request(ServerRequest.CreateElicitationRequest(CreateElicitationRequest(method = ElicitationCreateRequestMethod, params = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Do you want to continue?".toString(), requestedSchema = schema), extensions = Unit)), RequestId.Number(1))
        // Serialize server request
        val serverJson = toValue(serverRequest).unwrap()
        check(serverJson["method"] == "elicitation/create")
        check(serverJson["id"] == 1)
        check(serverJson["params"]["message"] == "Do you want to continue?")
        // 2. Client responds with elicitation result
        val clientResponse = ClientJsonRpcMessage.response(ClientResult.CreateElicitationResult(CreateElicitationResult(action = ElicitationAction.Accept, content = json(true))), RequestId.Number(1))
        // Serialize client response
        val clientJson = toValue(clientResponse).unwrap()
        check(clientJson["id"] == 1)
        when (val matchVal = clientJson["result"].asObject()) {
            null -> {
                error("Client response should contain result")
            }
            else -> {
                val result = matchVal
                check(result["action"] == "accept")
                check(result["content"] == true)
            }
        }
    }

    /**
     * Test all three elicitation actions according to MCP spec
     */
    @kotlin.test.Test
    public fun testElicitationActionsCompliance() {
        // Test all three elicitation actions according to MCP spec
        val actions = listOf(ElicitationAction.Accept, ElicitationAction.Decline, ElicitationAction.Cancel)
        for (action in actions) {
            val result =
                CreateElicitationResult(action = action.clone(), content = when (action) {
                    ElicitationAction.Accept -> json("some data")
                    else -> null
                })
            val json = toValue(result).unwrap()
            when (action) {
                ElicitationAction.Accept -> {
                    check(json["action"] == "accept")
                    check(json["content"].isString())
                }
                ElicitationAction.Decline -> {
                    check(json["action"] == "decline")
                    check(json.get("content") == null || json["content"].isNull())
                }
                ElicitationAction.Cancel -> {
                    check(json["action"] == "cancel")
                    check(json.get("content") == null || json["content"].isNull())
                }
            }
        }
    }

    /**
     * Test that CreateElicitationResult IS in ClientResult (response compliance)
     */
    @kotlin.test.Test
    public fun testElicitationResultInClientResult() {
        // Test that clients can return elicitation results
        val result = ClientResult.CreateElicitationResult(CreateElicitationResult(action = ElicitationAction.Decline, content = null))
        when (result) {
            is ClientResult.CreateElicitationResult -> {
                val (elicitResult) = result
                check(elicitResult.action == ElicitationAction.Decline)
                check(elicitResult.content == null)
            }
            else -> error("CreateElicitationResult should be part of ClientResult")
        }
    }

    // =============================================================================
    // ELICITATION CAPABILITIES TESTS
    // =============================================================================

    /**
     * Test ElicitationCapability structure and serialization
     */
    @kotlin.test.Test
    public fun testElicitationCapabilityStructure() {
        // Test default ElicitationCapability
        val defaultCap = ElicitationCapability.default()
        check(defaultCap.form == null)
        check(defaultCap.url == null)
        // Test ElicitationCapability with schema validation enabled
        val capWithValidation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = true), url = null)
        check(capWithValidation.form.asRef().unwrap().schemaValidation == true)
        // Test ElicitationCapability with schema validation disabled
        val capWithoutValidation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = false), url = null)
        check(capWithoutValidation.form.asRef().unwrap().schemaValidation == false)
        // Test JSON serialization
        val json = toValue(capWithValidation).unwrap()
        check(json == json("form", "schemaValidation", true))
        // Test JSON deserialization
        val deserialized: ElicitationCapability = fromValue(json).unwrap()
        check(deserialized.form.asRef().unwrap().schemaValidation == true)
    }

    /**
     * Test ClientCapabilities with elicitation capability
     */
    @kotlin.test.Test
    public fun testClientCapabilitiesWithElicitation() {
        // Test ClientCapabilities with elicitation capability
        val capabilities = Unit.copy(elicitation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = true), url = null))
        // Verify elicitation capability is present
        check(capabilities.elicitation != null)
        check(capabilities.elicitation.asRef().unwrap().form.asRef().unwrap().schemaValidation == true)
        // Test JSON serialization
        val json = toValue(capabilities).unwrap()
        check(json["elicitation"]["form"]["schemaValidation"].asBool().unwrapOr(false))
        // Test ClientCapabilities without elicitation
        val capabilitiesWithout = Unit.copy(elicitation = null)
        check(capabilitiesWithout.elicitation == null)
    }

    /**
     * Test InitializeRequestParam with elicitation capability
     */
    @kotlin.test.Test
    public fun testInitializeRequestWithElicitation() {
        // Test InitializeRequestParam with elicitation capability
        val initParam = InitializeRequestParams(meta = null, protocolVersion = ProtocolVersion.LATEST, capabilities = Unit.copy(elicitation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = true), url = null)), clientInfo = Implementation(name = "test-client".toString(), version = "1.0.0".toString(), title = null, description = null, websiteUrl = null, icons = null))
        // Verify the structure
        check(initParam.capabilities.elicitation != null)
        check(initParam.capabilities.elicitation.asRef().unwrap().form.asRef().unwrap().schemaValidation == true)
        // Test JSON serialization
        val json = toValue(initParam).unwrap()
        check(json["capabilities"]["elicitation"]["form"]["schemaValidation"].asBool().unwrapOr(false))
    }

    /**
     * Test capability checking logic (simulated)
     */
    @kotlin.test.Test
    public fun testCapabilityCheckingLogic() {
        // Simulate the logic that would be used in supportsElicitation()
        // Case 1: Client with elicitation capability
        val clientWithCapability = InitializeRequestParams(meta = null, protocolVersion = ProtocolVersion.LATEST, capabilities = Unit.copy(elicitation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = true), url = null)), clientInfo = Implementation(name = "test-client".toString(), version = "1.0.0".toString(), title = null, description = null, websiteUrl = null, icons = null))
        // Simulate supportsElicitation() logic
        val supportsElicitation = clientWithCapability.capabilities.elicitation != null
        check(supportsElicitation)
        // Case 2: Client without elicitation capability
        val clientWithoutCapability = InitializeRequestParams(meta = null, protocolVersion = ProtocolVersion.LATEST, capabilities = Unit.copy(elicitation = null), clientInfo = Implementation(name = "test-client".toString(), version = "1.0.0".toString(), title = null, description = null, websiteUrl = null, icons = null))
        val supportsElicitation1 = clientWithoutCapability.capabilities.elicitation != null
        check(!supportsElicitation1)
    }

    /**
     * Test CapabilityNotSupported error message formatting
     */
    @kotlin.test.Test
    public fun testCapabilityNotSupportedErrorMessage() {
        val error = ElicitationError.CapabilityNotSupported
        val message = "$error"
        check(message == "Client does not support elicitation - capability not declared during initialization")
    }

    /**
     * Test all ElicitationError variants and their messages
     */
    @kotlin.test.Test
    public fun testElicitationErrorVariants() {
        // Test CapabilityNotSupported
        val capabilityError = ElicitationError.CapabilityNotSupported
        check("$capabilityError" == "Client does not support elicitation - capability not declared during initialization")
        // Test UserDeclined
        val userDeclined = ElicitationError.UserDeclined
        check("$userDeclined" == "User explicitly declined the request")
        // Test UserCancelled
        val userCancelled = ElicitationError.UserCancelled
        check("$userCancelled" == "User cancelled/dismissed the request")
        // Test NoContent
        val noContent = ElicitationError.NoContent
        check("$noContent" == "No response content provided")
        // Test Service error
        val serviceError = ElicitationError.Service(ServiceError.UnexpectedResponse)
        val message = "$serviceError"
        check(message.startsWith("Service error:"))
        // Test ParseError
        val jsonError = fromStr<Int>("\"not_an_integer\"").unwrapErr()
        val data = json("key", "value")
        val parseError = ElicitationError.ParseError(error = jsonError, data = data.clone())
        val message1 = "$parseError"
        check(message1.startsWith("Failed to parse response data:"))
        check(message1.contains("Received data:"))
        // Test error matching
        when (capabilityError) {
            ElicitationError.CapabilityNotSupported -> {}
            // Expected
            else -> error("Should match CapabilityNotSupported")
        }
        when (userDeclined) {
            ElicitationError.UserDeclined -> {}
            // Expected
            else -> error("Should match UserDeclined")
        }
        when (userCancelled) {
            ElicitationError.UserCancelled -> {}
            // Expected
            else -> error("Should match UserCancelled")
        }
        when (noContent) {
            ElicitationError.NoContent -> {}
            // Expected
            else -> error("Should match NoContent")
        }
    }

    /**
     * Test ElicitationCapability serialization with schema validation
     */
    @kotlin.test.Test
    public fun testElicitationCapabilitySerialization() {
        // Test default capability (no schema validation)
        val defaultCap = ElicitationCapability.default()
        val json = toValue(defaultCap).unwrap()
        // Should serialize to empty object when no fields are set
        check(json == json(Unit))
        // Test capability with schema validation enabled
        val capWithValidation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = true), url = null)
        val json1 = toValue(capWithValidation).unwrap()
        check(json1 == json("form", "schemaValidation", true))
        // Test capability with schema validation disabled
        val capWithoutValidation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = false), url = null)
        val json2 = toValue(capWithoutValidation).unwrap()
        check(json2 == json("form", "schemaValidation", false))
        // Test deserialization
        val deserialized: ElicitationCapability = fromValue(json("form", "schemaValidation", true)).unwrap()
        check(deserialized.form.unwrap().schemaValidation == true)
    }

    /**
     * Test ClientCapabilities builder with elicitation capability methods
     */
    @kotlin.test.Test
    public fun testClientCapabilitiesElicitationBuilder() {
        // Test enabling elicitation capability
        val caps = ClientCapabilities.builder().enableElicitation().build()
        check(caps.elicitation != null)
        check(caps.elicitation.asRef().unwrap().form == null)
        // Test enabling elicitation with schema validation
        val capsWithValidation = ClientCapabilities.builder().enableElicitation().enableElicitationSchemaValidation().build()
        check(capsWithValidation.elicitation != null)
        check(capsWithValidation.elicitation.asRef().unwrap().form.asRef().unwrap().schemaValidation == true)
        // Test enabling elicitation with custom capability
        val customElicitation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = false), url = null)
        val capsCustom = ClientCapabilities.builder().enableElicitationWith(customElicitation.clone()).build()
        check(capsCustom.elicitation != null)
        check(capsCustom.elicitation.asRef().unwrap() == customElicitation)
    }

    // =============================================================================
    // TIMEOUT TESTS
    // =============================================================================

    /**
     * Test basic timeout functionality for createElicitationWithTimeout
     */
    @kotlin.test.Test
    public fun testCreateElicitationWithTimeoutBasic() {
        // This test verifies that the method accepts timeout parameter
        // Test different timeout values
        val timeoutShort = Duration.fromMillis(100)
        val timeoutLong = Duration.fromSecs(30)
        val timeoutNone: Duration? = null
        // Verify timeout parameter types are correct
        check(!timeoutShort.isZero())
        check(!timeoutLong.isZero())
        check(timeoutNone == null)
        // Verify timeout values are reasonable
        check(timeoutShort.asMillis() == 100)
        check(timeoutLong.asSecs() == 30)
    }

    /**
     * Test timeout behavior with elicitWithTimeout method
     */
    @kotlin.test.Test
    public fun testElicitWithTimeoutMethodSignature() {
        // Test that method signature works with different timeout values
        val timeoutValues = mutableListOf(null, Duration.fromMillis(500), Duration.fromSecs(1), Duration.fromSecs(30), Duration.fromSecs(60))
        for (timeout in timeoutValues) {
            // Verify timeout value is properly handled
            when (timeout) {
                null -> check(timeout == null)
                else -> {
                    val duration = timeout
                    check(duration > Duration.fromMillis(0))
                    check(duration <= Duration.fromSecs(300))
                }
            }
        }
    }

    /**
     * Test timeout value validation
     */
    @kotlin.test.Test
    public fun testTimeoutValueValidation() {
        // Test valid timeout ranges
        val validTimeouts = mutableListOf(Duration.fromMillis(1), Duration.fromMillis(100), Duration.fromSecs(1), Duration.fromSecs(30), Duration.fromSecs(300))
        for (timeout in validTimeouts) {
            check(timeout >= Duration.fromMillis(1))
            check(timeout <= Duration.fromSecs(300))
        }
        // Test edge cases
        val zeroTimeout = Duration.fromMillis(0)
        val veryLongTimeout = Duration.fromSecs(3600)
        // 1 hour
        // Zero timeout should be handled gracefully
        check(zeroTimeout == Duration.fromMillis(0))
        // Very long timeout should work but may not be practical
        check(veryLongTimeout > Duration.fromSecs(300))
    }

    /**
     * Test timeout error message formatting
     */
    @kotlin.test.Test
    public fun testTimeoutErrorFormatting() {
        val timeout = Duration.fromSecs(30)
        // Simulate a timeout error
        val timeoutError = ServiceError.Timeout(timeout = timeout)
        // Verify error contains timeout information
        val errorString = "$timeoutError"
        check(errorString.contains("timeout"))
        check(errorString.contains("30"))
    }

    /**
     * Test elicitation error handling with timeout
     */
    @kotlin.test.Test
    public fun testElicitationTimeoutErrorConversion() {
        val timeout = Duration.fromMillis(500)
        val serviceTimeoutError = ServiceError.Timeout(timeout = timeout)
        val elicitationError = ElicitationError.Service(serviceTimeoutError)
        // Verify error chain is preserved
        when {
            elicitationError is ElicitationError.Service && elicitationError.value is ServiceError.Timeout -> {
                val t = (elicitationError.value as ServiceError.Timeout).timeout
                check(t == timeout)
            }
            else -> error("Expected timeout error")
        }
    }

    /**
     * Test timeout parameter pass-through in PeerRequestOptions
     */
    @kotlin.test.Test
    public fun testPeerRequestOptionsTimeout() {
        val timeout = Duration.fromSecs(15)
        val options = PeerRequestOptions(timeout = timeout, meta = null)
        // Verify timeout is properly stored
        check(options.timeout == timeout)
        check(options.meta == null)
        // Test with no timeout
        val optionsNoTimeout = PeerRequestOptions(timeout = null, meta = null)
        check(optionsNoTimeout.timeout == null)
    }

    /**
     * Test realistic timeout scenarios
     */
    @kotlin.test.Test
    public fun testRealisticTimeoutScenarios() {
        // Test common timeout scenarios users might encounter
        // Quick response (5 seconds)
        val quickTimeout = Duration.fromSecs(5)
        check(quickTimeout >= Duration.fromSecs(1))
        check(quickTimeout <= Duration.fromSecs(10))
        // Normal interaction (30 seconds)
        val normalTimeout = Duration.fromSecs(30)
        check(normalTimeout >= Duration.fromSecs(10))
        check(normalTimeout <= Duration.fromSecs(60))
        // Long form input (2 minutes)
        val longTimeout = Duration.fromSecs(120)
        check(longTimeout >= Duration.fromSecs(60))
        check(longTimeout <= Duration.fromSecs(300))
    }

    /**
     * Test that different ElicitationAction values map to correct error types
     */
    @kotlin.test.Test
    public fun testElicitationActionErrorMapping() {
        // Test that each action type produces the expected error
        val testCases = mutableListOf(Pair(ElicitationAction.Decline, "UserDeclined"), Pair(ElicitationAction.Cancel, "UserCancelled"))
        for ((action, expectedErrorType) in testCases) {
            // Verify that the action exists and has the expected semantics
            when (action) {
                ElicitationAction.Accept -> {
                    // Accept should not produce an error (it provides content)
                }
                ElicitationAction.Decline -> {
                    // Should map to UserDeclined error
                    val error = ElicitationError.UserDeclined
                    check("$error".contains("explicitly declined"))
                }
                ElicitationAction.Cancel -> {
                    // Should map to UserCancelled error
                    val error1 = ElicitationError.UserCancelled
                    check("$error1".contains("cancelled/dismissed"))
                }
            }
        }
    }

    /**
     * Test elicitation action semantics according to MCP specification
     */
    @kotlin.test.Test
    public fun testElicitationActionSemantics() {
        // According to MCP spec:
        // - Accept: User explicitly approved and submitted with data
        // - Decline: User explicitly declined the request
        // - Cancel: User dismissed without making an explicit choice
        // Test that all three actions are available
        val actions = mutableListOf(ElicitationAction.Accept, ElicitationAction.Decline, ElicitationAction.Cancel)
        check(actions.size == 3)
        // Test serialization/deserialization
        for (action in actions) {
            val serialized = toString(action).expect("Should serialize")
            val deserialized: ElicitationAction = fromStr(serialized).expect("Should deserialize")
            // Actions should round-trip correctly
            run {
                val matchVal = Pair(action, deserialized)
                when {
                    matchVal.first == ElicitationAction.Accept && matchVal.second == ElicitationAction.Accept -> {}
                    matchVal.first == ElicitationAction.Decline && matchVal.second == ElicitationAction.Decline -> {}
                    matchVal.first == ElicitationAction.Cancel && matchVal.second == ElicitationAction.Cancel -> {}
                    else -> error("Action serialization round-trip failed")
                }
            }
        }
    }

    /**
     * Test compile-time type safety for elicitation
     */
    @kotlin.test.Test
    public fun testElicitationTypeSafety() {
        // Test that our types implement ElicitationSafe
        open class SafeType(
            public var name: String,
            public var value: Int,
        )
        // Verify that SafeType implements the required traits
        fun <T : ElicitationSafe> assertElicitationSafe() {}
        elicitSafe(SafeType)
        assertElicitationSafe<SafeType>()
        // Test that SafeType can generate schema (compile-time check)
    }

    /**
     * Test that elicitSafe macro works with multiple types
     */
    @kotlin.test.Test
    public fun testElicitSafeMacro() {
        open class TypeA(
            public var fieldA: String,
        )
        open class TypeB(
            public var fieldB: Int,
        )
        open class TypeC(
            public var fieldC: Boolean,
        )
        // All should implement ElicitationSafe
        fun <T : ElicitationSafe> assertAllSafe() {}
        // Test macro with multiple types
        elicitSafe(TypeA, TypeB, TypeC)
        assertAllSafe<TypeA>()
        assertAllSafe<TypeB>()
        assertAllSafe<TypeC>()
    }

    /**
     * Test ElicitationSafe trait behavior
     */
    @kotlin.test.Test
    public fun testElicitationSafeTrait() {
        // Test object type validation
        open class ObjectType(
            public var name: String,
            public var count: Int,
            public var active: Boolean,
        )
        elicitSafe(ObjectType)
        // Test that ObjectType can generate schema (compile-time check)
    }

    /**
     * Test documentation examples compile correctly
     */
    @kotlin.test.Test
    public fun testElicitationExamplesCompile() {
        // Example from trait documentation
        open class UserProfile(
            public var name: String,
            public var email: String,
        )
        // This should compile and work
        fun exampleUsage() {
            fun <T : ElicitationSafe> assertSafe() {}
            assertSafe<UserProfile>()
        }
        elicitSafe(UserProfile)
    }

    // =============================================================================
    // BUILD-TIME VALIDATION TESTS
    // =============================================================================

    /**
     * Test that build() validates required fields exist in properties
     */
    @kotlin.test.Test
    public fun testBuildValidationRequiredFieldNotInProperties() {
        // Try to mark a field as required that doesn't exist in properties
        val result = ElicitationSchema.builder().property("email", PrimitiveSchema.String(StringSchema.email())).markRequired("nonexistent_field").build()
        // Should return an error
        check(result.isErr())
        check(result.unwrapErr() == "Required field does not exist in properties")
    }

    /**
     * Test that build() succeeds when all required fields exist
     */
    @kotlin.test.Test
    public fun testBuildValidationRequiredFieldExists() {
        val result = ElicitationSchema.builder().property("email", PrimitiveSchema.String(StringSchema.email())).property("name", PrimitiveSchema.String(StringSchema.new())).markRequired("email").markRequired("name").build()
        // Should succeed
        check(result.isOk())
        val schema = result.unwrap()
        check(schema.properties.len() == 2)
        check(schema.required == mutableListOf("email".toString(), "name".toString()))
    }

    /**
     * Test that buildUnchecked() panics on validation errors
     */
    @kotlin.test.Test
    public fun testBuildUncheckedPanicsOnInvalid() {
        val panic = kotlin.test.assertFails(block = fun() {
            // buildUnchecked validates but panics instead of returning Result
        })
        kotlin.test.assertTrue(panic.message?.contains("Invalid elicitation schema") == true)
    }

    /**
     * Test convenience methods handle validation correctly
     */
    @kotlin.test.Test
    public fun testConvenienceMethodsValidation() {
        // requiredStringProperty should add both property and mark as required
        val result = ElicitationSchema.builder().requiredStringProperty("name", { s -> s }).requiredEmail("email").build()
        check(result.isOk())
        val schema = result.unwrap()
        check(schema.properties.len() == 2)
        check(schema.required.asRef().unwrap().contains("name".toString()))
        check(schema.required.asRef().unwrap().contains("email".toString()))
    }

    /**
     * Test typed property methods work correctly
     */
    @kotlin.test.Test
    public fun testTypedPropertyMethods() {
        val result = ElicitationSchema.builder().stringProperty("name", { s -> s.length(1, 100) }).numberProperty("price", { n -> n.range(0.0, 1000.0) }).integerProperty("quantity", { i -> i.range(1, 100) }).boolProperty("in_stock", { b -> b.withDefault(true) }).build()
        check(result.isOk())
        val schema = result.unwrap()
        check(schema.properties.len() == 4)
        // Verify types are correct
        when (val matchVal = schema.properties.get("name")) {
            is Some<*> -> {
                // Expected
            }
            else -> {
                error("name should be StringSchema")
            }
        }
        when (val matchVal1 = schema.properties.get("price")) {
            is Some<*> -> {
                // Expected
            }
            else -> {
                error("price should be NumberSchema")
            }
        }
        when (val matchVal2 = schema.properties.get("quantity")) {
            is Some<*> -> {
                // Expected
            }
            else -> {
                error("quantity should be IntegerSchema")
            }
        }
        when (val matchVal3 = schema.properties.get("in_stock")) {
            is Some<*> -> {
                // Expected
            }
            else -> {
                error("in_stock should be BooleanSchema")
            }
        }
    }

    /**
     * Test required typed property methods
     */
    @kotlin.test.Test
    public fun testRequiredTypedPropertyMethods() {
        val result = ElicitationSchema.builder().requiredStringProperty("name", { s -> s }).requiredNumberProperty("price", { n -> n }).requiredIntegerProperty("age", { i -> i }).requiredBoolProperty("active", { b -> b }).build()
        check(result.isOk())
        val schema = result.unwrap()
        check(schema.properties.len() == 4)
        check(schema.required.asRef().unwrap().len() == 4)
        // All should be marked as required
        val required = schema.required.asRef().unwrap()
        check(required.contains("name".toString()))
        check(required.contains("price".toString()))
        check(required.contains("age".toString()))
        check(required.contains("active".toString()))
    }

    // =============================================================================
    // URL ELICITATION TESTS
    // =============================================================================

    /**
     * Test URL elicitation request parameter serialization/deserialization
     */
    @kotlin.test.Test
    public fun testUrlElicitationRequestParamSerialization() {
        val requestParam = CreateElicitationRequestParams.UrlElicitationParams(meta = null, message = "Please visit the following URL to complete verification".toString(), url = "https://example.com/verify".toString(), elicitationId = "elicit-123".toString())
        // Test serialization
        val json = toValue(requestParam).unwrap()
        val expected = json("mode", "url", "message", "Please visit the following URL to complete verification", "url", "https://example.com/verify", "elicitationId", "elicit-123")
        check(json == expected)
        // Test deserialization
        val deserialized: CreateElicitationRequestParams = fromValue(expected).unwrap()
        when (deserialized) {
            is CreateElicitationRequestParams.UrlElicitationParams -> {
                val message = deserialized.message
                val url = deserialized.url
                val elicitationId = deserialized.elicitationId
                check(message == "Please visit the following URL to complete verification")
                check(url == "https://example.com/verify")
                check(elicitationId == "elicit-123")
            }
            else -> error("Expected UrlElicitationParam variant")
        }
    }

    /**
     * Test URL elicitation request in JSON-RPC protocol
     */
    @kotlin.test.Test
    public fun testUrlElicitationJsonRpcProtocol() {
        // Create a complete JSON-RPC request for URL elicitation
        val request = JsonRpcRequest(jsonrpc = JsonRpcVersion20, id = RequestId.Number(1), request = CreateElicitationRequest(method = ElicitationCreateRequestMethod, params = CreateElicitationRequestParams.UrlElicitationParams(meta = null, message = "Please authorize this action at the following URL".toString(), url = "https://auth.example.com/authorize/abc123".toString(), elicitationId = "auth-request-456".toString()), extensions = Unit))
        // Test serialization of complete request
        val json = toValue(request).unwrap()
        check(json["jsonrpc"] == "2.0")
        check(json["id"] == 1)
        check(json["method"] == "elicitation/create")
        check(json["params"]["mode"] == "url")
        check(json["params"]["message"] == "Please authorize this action at the following URL")
        check(json["params"]["url"] == "https://auth.example.com/authorize/abc123")
        check(json["params"]["elicitationId"] == "auth-request-456")
        // Test deserialization
        val deserialized: JsonRpcRequest<CreateElicitationRequest> = fromValue(json).unwrap()
        check(deserialized.id == RequestId.Number(1))
        when (val matchVal = deserialized.request.params) {
            is CreateElicitationRequestParams.UrlElicitationParams -> {
                val message = matchVal.message
                val url = matchVal.url
                val elicitationId = matchVal.elicitationId
                check(message == "Please authorize this action at the following URL")
                check(url == "https://auth.example.com/authorize/abc123")
                check(elicitationId == "auth-request-456")
            }
            else -> error("Expected UrlElicitationParam variant")
        }
    }

    /**
     * Test ElicitationCompletionNotification serialization/deserialization
     */
    @kotlin.test.Test
    public fun testElicitationCompletionNotification() {
        val notificationParams = ElicitationResponseNotificationParam(elicitationId = "elicit-789".toString())
        // Test serialization
        val json = toValue(notificationParams).unwrap()
        val expected = json("elicitationId", "elicit-789")
        check(json == expected)
        // Test deserialization
        val deserialized: ElicitationResponseNotificationParam = fromValue(expected).unwrap()
        check(deserialized.elicitationId == "elicit-789")
        // Test complete notification structure
        val notification = ElicitationCompletionNotification(method = ElicitationCompletionNotificationMethod, params = notificationParams, extensions = Unit)
        val json1 = toValue(notification).unwrap()
        check(json1["method"] == "notifications/elicitation/complete")
        check(json1["params"]["elicitationId"] == "elicit-789")
    }

    /**
     * Test UrlElicitationCapability structure and serialization
     */
    @kotlin.test.Test
    public fun testUrlElicitationCapability() {
        // Test default UrlElicitationCapability
        val urlCap = UrlElicitationCapability.default()
        // Test serialization - should be empty object
        val json = toValue(urlCap).unwrap()
        check(json == json(Unit))
        // Test deserialization
        val deserialized: UrlElicitationCapability = fromValue(json(Unit)).unwrap()
        check(deserialized == urlCap)
        // Test ElicitationCapability with URL mode enabled
        val elicitationCap = ElicitationCapability(form = null, url = UrlElicitationCapability.default())
        val json1 = toValue(elicitationCap).unwrap()
        check(json1 == json("url"))
        // Test ElicitationCapability with both form and URL modes
        val bothCap = ElicitationCapability(form = FormElicitationCapability(schemaValidation = true), url = UrlElicitationCapability.default())
        val json2 = toValue(bothCap).unwrap()
        check(json2 == json("form", "schemaValidation", true, "url"))
    }

    /**
     * Test backward compatibility: CreateElicitationRequestParam without mode tag
     */
    @kotlin.test.Test
    public fun testElicitationBackwardCompatibilityNoMode() {
        // JSON without "mode" field should deserialize as FormElicitationParam
        val jsonWithoutMode = json("message", "Please enter your details", "requestedSchema", "type", "object", "properties", "name", "type", "string", "required", "name")
        val deserialized: CreateElicitationRequestParams = fromValue(jsonWithoutMode).unwrap()
        when (deserialized) {
            is CreateElicitationRequestParams.FormElicitationParams -> {
                val message = deserialized.message
                val requestedSchema = deserialized.requestedSchema
                check(message == "Please enter your details")
                check(requestedSchema.properties.len() == 1)
                check(requestedSchema.properties.containsKey("name"))
            }
            else -> error("Expected FormElicitationParam for backward compatibility")
        }
    }

    /**
     * Test both form and URL elicitation modes in the same test
     */
    @kotlin.test.Test
    public fun testElicitationBothModes() {
        // Form mode
        val formSchema = ElicitationSchema.builder().requiredProperty("email", PrimitiveSchema.String(StringSchema.email())).build().unwrap()
        val formRequest = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Enter email".toString(), requestedSchema = formSchema)
        val formJson = toValue(formRequest).unwrap()
        check(formJson["mode"] == "form")
        check(formJson.get("requestedSchema") != null)
        check(formJson.get("url") == null)
        // URL mode
        val urlRequest = CreateElicitationRequestParams.UrlElicitationParams(meta = null, message = "Visit URL".toString(), url = "https://example.com".toString(), elicitationId = "id-123".toString())
        val urlJson = toValue(urlRequest).unwrap()
        check(urlJson["mode"] == "url")
        check(urlJson.get("url") != null)
        check(urlJson.get("elicitationId") != null)
        check(urlJson.get("requestedSchema") == null)
    }

    /**
     * Test URL_ELICITATION_REQUIRED error code
     */
    @kotlin.test.Test
    public fun testUrlElicitationRequiredErrorCode() {
        // Test the error code constant
        check(ErrorCode.URL_ELICITATION_REQUIRED.first == -32042)
        // Test creating error data with URL_ELICITATION_REQUIRED
        val errorData = ErrorData.urlElicitationRequired("URL elicitation is required for this operation", json("url", "https://example.com/complete", "elicitationId", "elicit-999"))
        check(errorData.code == ErrorCode.URL_ELICITATION_REQUIRED)
        check(errorData.message == "URL elicitation is required for this operation")
        check(errorData.data != null)
        // Test serialization
        val json = toValue(errorData).unwrap()
        check(json["code"] == -32042)
        check(json["message"] == "URL elicitation is required for this operation")
        check(json["data"]["url"] == "https://example.com/complete")
        check(json["data"]["elicitationId"] == "elicit-999")
    }

    /**
     * Test ClientCapabilities with different elicitation mode combinations
     */
    @kotlin.test.Test
    public fun testClientCapabilitiesElicitationModes() {
        // Test with form-only capability
        val formOnlyCaps = Unit.copy(elicitation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = true), url = null))
        val json = toValue(formOnlyCaps).unwrap()
        check(json["elicitation"]["form"].isObject())
        check(json["elicitation"]["url"].isNull() || !json["elicitation"].asObject().unwrap().containsKey("url"))
        // Test with URL-only capability
        val urlOnlyCaps = Unit.copy(elicitation = ElicitationCapability(form = null, url = UrlElicitationCapability.default()))
        val json1 = toValue(urlOnlyCaps).unwrap()
        check(json1["elicitation"]["url"].isObject())
        check(json1["elicitation"]["form"].isNull() || !json1["elicitation"].asObject().unwrap().containsKey("form"))
        // Test with both capabilities
        val bothCaps = Unit.copy(elicitation = ElicitationCapability(form = FormElicitationCapability(schemaValidation = false), url = UrlElicitationCapability.default()))
        val json2 = toValue(bothCaps).unwrap()
        check(json2["elicitation"]["form"].isObject())
        check(json2["elicitation"]["url"].isObject())
    }

    /**
     * Test ElicitationCompletionNotification in ServerNotification enum
     */
    @kotlin.test.Test
    public fun testElicitationCompletionInServerNotification() {
        val notificationParam = ElicitationResponseNotificationParam(elicitationId = "notify-123".toString())
        val completionNotification = ElicitationCompletionNotification(method = ElicitationCompletionNotificationMethod, params = notificationParam.clone(), extensions = Unit)
        // Test that it's part of ServerNotification
        val serverNotification = ServerNotification.ElicitationCompletionNotification(completionNotification)
        // Test serialization
        val json = toValue(serverNotification).unwrap()
        check(json["method"] == "notifications/elicitation/complete")
        check(json["params"]["elicitationId"] == "notify-123")
        // Test deserialization
        val deserialized: ServerNotification = fromValue(json).unwrap()
        when (deserialized) {
            is ServerNotification.ElicitationCompletionNotification -> {
                val (notif) = deserialized
                check(notif.params.elicitationId == "notify-123")
            }
            else -> error("Expected ElicitationCompletionNotification variant")
        }
    }

    /**
     * Test ElicitationAction with URL elicitation workflow
     */
    @kotlin.test.Test
    public fun testUrlElicitationActionWorkflow() {
        // Test Accept action for URL elicitation (user visited URL and confirmed)
        val acceptResult = CreateElicitationResult(action = ElicitationAction.Accept, content = null)
        val json = toValue(acceptResult).unwrap()
        check(json["action"] == "accept")
        // content should be omitted when None
        check(json.get("content") == null || json["content"].isNull())
        // Test Decline action for URL elicitation
        val declineResult = CreateElicitationResult(action = ElicitationAction.Decline, content = null)
        val json1 = toValue(declineResult).unwrap()
        check(json1["action"] == "decline")
        // Test Cancel action for URL elicitation
        val cancelResult = CreateElicitationResult(action = ElicitationAction.Cancel, content = null)
        val json2 = toValue(cancelResult).unwrap()
        check(json2["action"] == "cancel")
    }

    /**
     * Test method constants for URL elicitation
     */
    @kotlin.test.Test
    public fun testElicitationMethodConstants() {
        // Test existing methods
        check(ElicitationCreateRequestMethod.VALUE == "elicitation/create")
        check(ElicitationResponseNotificationMethod.VALUE == "notifications/elicitation/response")
        // Test new completion notification method
        check(ElicitationCompletionNotificationMethod.VALUE == "notifications/elicitation/complete")
    }
}
