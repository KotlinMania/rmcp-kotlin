// port-lint: tests model/elicitation_schema.rs
package io.github.kotlinmania.rmcp.model.elicitationschema

import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

// Type-safe schema definitions for MCP elicitation requests.
//
// This module provides strongly-typed schema definitions for elicitation requests
// that comply with the MCP 2025-06-18 specification. Elicitation schemas must be
// objects with primitive-typed properties.
//
// # Example
//
// ```kotlin
// import rmcp.model.*
//
// val schema = ElicitationSchema.builder().requiredEmail("email").requiredInteger("age", 0, 150).optionalBool("newsletter", false).build()
// ```

public class ElicitationSchemaInlineTests {
    @kotlin.test.Test
    public fun testStringSchemaSerialization() {
        val schema = StringSchema.email().description("Email address")
        val json = toValue(schema).unwrap()
        check(json["type"] == "string")
        check(json["format"] == "email")
        check(json["description"] == "Email address")
    }

    @kotlin.test.Test
    public fun testNumberSchemaSerialization() {
        val schema = NumberSchema.new().range(0.0, 100.0).description("Percentage")
        val json = toValue(schema).unwrap()
        check(json["type"] == "number")
        check(json["minimum"] == 0.0)
        check(json["maximum"] == 100.0)
    }

    @kotlin.test.Test
    public fun testIntegerSchemaSerialization() {
        val schema = IntegerSchema.new().range(0, 150)
        val json = toValue(schema).unwrap()
        check(json["type"] == "integer")
        check(json["minimum"] == 0)
        check(json["maximum"] == 150)
    }

    @kotlin.test.Test
    public fun testBooleanSchemaSerialization() {
        val schema = BooleanSchema.new().withDefault(true)
        val json = toValue(schema).unwrap()
        check(json["type"] == "boolean")
        check(json["default"] == true)
    }

    @kotlin.test.Test
    public fun testEnumSchemaUntitledSingleSelectSerialization() {
        val schema = EnumSchema.builder(mutableListOf("US".toString(), "UK".toString())).description("Country code").build()
        val json = toValue(schema).unwrap()
        check(json["type"] == "string")
        check(json["enum"] == json(listOf("US", "UK")))
        check(json["description"] == "Country code")
    }

    @kotlin.test.Test
    public fun testEnumSchemaUntitledMultiSelectSerialization(): anyhow.Result<Unit> {
        val schema = when (val tryResult = when (val tryResult = EnumSchema.builder(mutableListOf("US".toString(), "UK".toString())).multiselect().minItems(1uL).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.maxItems(4uL).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.description("Country code").build()
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "array")
        check(json["minItems"] == 1uL)
        check(json["maxItems"] == 4uL)
        check(json["items"] == json("type", "string", "enum", "US", "UK"))
        check(json["description"] == "Country code")
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testEnumSchemaTitledSingleSelectSerialization(): anyhow.Result<Unit> {
        val schema = when (val tryResult = EnumSchema.builder(mutableListOf("US".toString(), "UK".toString())).enumTitles(mutableListOf("United States".toString(), "United Kingdom".toString())).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.description("Country code").build()
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "string")
        check(json["oneOf"] == json("const", "US", "title", "United States", "const", "UK", "title", "United Kingdom"))
        check(json["description"] == "Country code")
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testEnumSchemaLegacySerialization(): anyhow.Result<Unit> {
        val schema = EnumSchema.Legacy(LegacyEnumSchema(type = StringTypeConst, title = "Legacy Enum".into(), description = "A legacy enum schema".into(), enumVal = mutableListOf("A".toString(), "B".toString()), enumNames = mutableListOf("Option A".toString(), "Option B".toString())))
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "string")
        check(json["title"] == "Legacy Enum")
        check(json["description"] == "A legacy enum schema")
        check(json["enum"] == json(listOf("A", "B")))
        check(json["enumNames"] == json(listOf("Option A", "Option B")))
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testEnumSchemaTitledMultiSelectSerialization(): anyhow.Result<Unit> {
        val schema = when (val tryResult = when (val tryResult = when (val tryResult = EnumSchema.builder(mutableListOf("US".toString(), "UK".toString())).enumTitles(mutableListOf("United States".toString(), "United Kingdom".toString())).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.multiselect().minItems(1uL).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.maxItems(4uL).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.description("Country code").build()
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "array")
        check(json["minItems"] == 1uL)
        check(json["maxItems"] == 4uL)
        check(json["items"] == json("anyOf", "const", "US", "title", "United States", "const", "UK", "title", "United Kingdom"))
        check(json["description"] == "Country code")
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testEnumSchemaSingleSelectWithDefault(): anyhow.Result<Unit> {
        val schema = when (val tryResult = EnumSchema.builder(mutableListOf("red".toString(), "green".toString(), "blue".toString())).withDefault("green").mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.description("Favorite color").build()
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "string")
        check(json["enum"] == json(listOf("red", "green", "blue")))
        check(json["default"] == "green")
        check(json["description"] == "Favorite color")
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testEnumSchemaMultiSelectWithDefault(): anyhow.Result<Unit> {
        val schema = when (val tryResult = when (val tryResult = when (val tryResult = EnumSchema.builder(mutableListOf("red".toString(), "green".toString(), "blue".toString())).multiselect().withDefault(mutableListOf("red".toString(), "blue".toString())).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.minItems(1).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.maxItems(3).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.build()
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "array")
        check(json["items"]["enum"] == json(listOf("red", "green", "blue")))
        check(json["default"] == json(listOf("red", "blue")))
        check(json["minItems"] == 1)
        check(json["maxItems"] == 3)
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testEnumSchemaTransitionClearsDefaults(): anyhow.Result<Unit> {
        // Start with single-select with default
        val builder = when (val tryResult = EnumSchema.builder(mutableListOf("A".toString(), "B".toString())).withDefault("A").mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        // Transition to multi-select should clear the default
        val schema = builder.multiselect().build()
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "array")
        check(json["default"].isNull())
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testEnumSchemaMultiToSingleTransition(): anyhow.Result<Unit> {
        // Start with multi-select with defaults
        val builder = when (val tryResult = when (val tryResult = EnumSchema.builder(mutableListOf("A".toString(), "B".toString(), "C".toString())).multiselect().withDefault(mutableListOf("A".toString(), "B".toString())).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.minItems(1).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        // Transition back to single-select should clear defaults and min/max items
        val schema = builder.singleSelect().build()
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "string")
        check(json["default"].isNull())
        check(json["minItems"].isNull())
        check(json["maxItems"].isNull())
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testEnumSchemaInvalidSingleDefault() {
        val result = EnumSchema.builder(mutableListOf("A".toString(), "B".toString())).withDefault("C")
        check(result.isErr())
        check(result.unwrapErr() == "Provided default value is not in enum values")
    }

    @kotlin.test.Test
    public fun testEnumSchemaInvalidMultiDefault() {
        val result = EnumSchema.builder(mutableListOf("A".toString(), "B".toString())).multiselect().withDefault(mutableListOf("A".toString(), "C".toString()))
        check(result.isErr())
        check(result.unwrapErr() == "One of the provided default values is not in enum values")
    }

    @kotlin.test.Test
    public fun testEnumSchemaTitledWithDefault(): anyhow.Result<Unit> {
        val schema = when (val tryResult = when (val tryResult = EnumSchema.builder(mutableListOf("US".toString(), "UK".toString())).enumTitles(mutableListOf("United States".toString(), "United Kingdom".toString())).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.withDefault("UK").mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.build()
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "string")
        check(json["default"] == "UK")
        check(json["oneOf"] == json("const", "US", "title", "United States", "const", "UK", "title", "United Kingdom"))
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testEnumSchemaUntitledAfterTitled(): anyhow.Result<Unit> {
        val schema = when (val tryResult = EnumSchema.builder(mutableListOf("A".toString(), "B".toString())).enumTitles(mutableListOf("Option A".toString(), "Option B".toString())).mapErr({ e -> anyhow("{e}") })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }.untitled().build()
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "string")
        check(json["enum"] == json(listOf("A", "B")))
        check(json["oneOf"].isNull())
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testPrimitiveSchemaEnumDeserialization() {
        // Test that enum schemas deserialize as Enum variant, not String
        val json = json("type", "string", "enum", "a", "b")
        val schema: PrimitiveSchema = fromValue(json).unwrap()
        check(when (schema) {
            is PrimitiveSchema.Enum -> true
            else -> false
        })
        // Test that string schemas deserialize as String variant
        val json1 = json("type", "string")
        val schema1: PrimitiveSchema = fromValue(json1).unwrap()
        check(when (schema1) {
            is PrimitiveSchema.String -> true
            else -> false
        })
    }

    @kotlin.test.Test
    public fun testElicitationSchemaBuilderSimple() {
        val schema = ElicitationSchema.builder().requiredEmail("email").optionalBool("newsletter", false).build().unwrap()
        check(schema.properties.len() == 2)
        check(schema.properties.containsKey("email"))
        check(schema.properties.containsKey("newsletter"))
        check(schema.required == mutableListOf("email".toString()))
    }

    @kotlin.test.Test
    public fun testElicitationSchemaBuilderComplex() {
        val enumSchema = EnumSchema.builder(mutableListOf("US".toString(), "UK".toString(), "CA".toString())).build()
        val schema = ElicitationSchema.builder().requiredStringWith("name", { s -> s.length(1, 100) }).requiredInteger("age", 0, 150).optionalBool("newsletter", false).requiredEnumSchema("country", enumSchema).description("User registration").build().unwrap()
        check(schema.properties.len() == 4)
        check(schema.required == mutableListOf("name".toString(), "age".toString(), "country".toString()))
        check(schema.description.asDeref() == "User registration")
    }

    @kotlin.test.Test
    public fun testElicitationSchemaSerialization() {
        val schema = ElicitationSchema.builder().requiredStringWith("name", { s -> s.length(1, 100) }).build().unwrap()
        val json = toValue(schema).unwrap()
        check(json["type"] == "object")
        check(json["properties"]["name"].isObject())
        check(json["required"] == json(listOf("name")))
    }

    @kotlin.test.Test
    public fun testIntegerRangeValidation() {
        val panic = kotlin.test.assertFails(block = fun() {
            IntegerSchema.new().range(10, 5)
            // Should panic
        })
        kotlin.test.assertTrue(panic.message?.contains("minimum must be <= maximum") == true)
    }

    @kotlin.test.Test
    public fun testStringLengthValidation() {
        val panic = kotlin.test.assertFails(block = fun() {
            StringSchema.new().length(10, 5)
            // Should panic
        })
        kotlin.test.assertTrue(panic.message?.contains("min_length must be <= max_length") == true)
    }

    @kotlin.test.Test
    public fun testIntegerRangeValidationWithResult() {
        val result = IntegerSchema.new().withRange(10, 5)
        check(result.isErr())
        check(result.unwrapErr() == "minimum must be <= maximum")
    }
}

public sealed class TitledEnum {
    public data object FirstValue : TitledEnum()
    public data object SecondValue : TitledEnum()

    private fun kmDiscriminant(): Int =
        when (this) {
        FirstValue -> 0
        SecondValue -> 1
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

public sealed class UntitledEnum {
    public data object First : UntitledEnum()
    public data object Second : UntitledEnum()
    public data object Third : UntitledEnum()

    private fun kmDiscriminant(): Int =
        when (this) {
        First -> 0
        Second -> 1
        Third -> 2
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

public fun defaultUntitledMultiSelect(): List<UntitledEnum> = mutableListOf(UntitledEnum.Second, UntitledEnum.Third)

public open class UserInfo(
    public var name: String,
    public var singleSelectUntitled: UntitledEnum,
    public var singleSelectTitled: TitledEnum,
    public var multiSelectUntitled: List<UntitledEnum>,
    public var multiSelectTitled: List<TitledEnum>,
) {
    public companion object
}

public class ElicitationSchemaSchemarsTestsInlineTests {
    @kotlin.test.Test
    public fun testSchemaInferenceForEnumFields(): Result<Unit> {
        val schema = when (val tryResult = ElicitationSchema.fromType<UserInfo>()) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val json = when (val tryResult = toValue(schema)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json["type"] == "object")
        check(json["description"] == "User information")
        check(json["required"] == json(listOf("name", "single_select_untitled", "multi_select_titled")))
        val properties =
            when (val matchVal = json.get("properties")) {
                is Value.Object -> {
                    val (map) = matchVal as Value.Object
                    map
                }
                else -> error("Schema does not have 'properties' field or it is not object type")
            }
        check(properties.len() == 5)
        check(properties["name"] == json("description", "User's name", "type", "string"))
        check(properties["single_select_untitled"] == json("type", "string", "enum", "First", "Second", "Third"))
        check(properties["single_select_titled"] == json("type", "string", "title", "Single Select Titled", "description", "Description for single select enum", "oneOf", "const", "FirstValue", "title", "Title for the first value", "const", "SecondValue", "title", "Title for the second value", "default", "FirstValue"))
        check(properties["multi_select_untitled"] == json("type", "array", "items", "type", "string", "enum", "First", "Second", "Third", "default", "Second", "Third"))
        check(properties["multi_select_titled"] == json("type", "array", "title", "Multi Select Titled", "description", "Multi Select Description", "items", "anyOf", "const", "FirstValue", "title", "Title for the first value", "const", "SecondValue", "title", "Title for the second value"))
        return RustResult.Ok(Unit)
    }
}
