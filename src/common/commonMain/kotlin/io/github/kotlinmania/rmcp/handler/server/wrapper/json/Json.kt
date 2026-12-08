// port-lint: source handler/server/wrapper/json.rs
package io.github.kotlinmania.rmcp.handler.server.wrapper.json

import io.github.kotlinmania.rmcp.model.CallToolResult
import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.model.content.IntoContents
import io.github.kotlinmania.rmcp.model.content.intoContents
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Json wrapper for structured output
 *
 * When used with tools, this wrapper indicates that the value should be
 * serialized as structured JSON content with an associated schema.
 * The framework will place the JSON in the `structuredContent` field
 * of the tool result rather than the regular `content` field.
 */
public open class Json<T>(
    public var value: T,
) {
    public var field0: T
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

// Implement JsonSchema for Json<T> to delegate to T's schema
public fun <T : JsonSchema> jsonSchemaSchemaNameJsonT(schemaNameTFn: () -> String): String = schemaNameTFn()

public fun <T : JsonSchema> jsonSchemaJsonT(generator: SchemaGenerator, jsonSchemaTFn: (SchemaGenerator) -> Schema): Schema = jsonSchemaTFn(generator)

// Implementation for Json<T> to create structured content
public fun <T> Json<T>.intoCallToolResult(): Result<CallToolResult, ErrorData> where T : Serialize, T : JsonSchema {
    val value =
        when (val tryResult = toValue(this.value).mapErr({ e ->
            ErrorData.internalError("Failed to serialize structured content: $e", null)
        })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CallToolResult, ErrorData>(tryResult.errValue()) }
    return Result.Ok<CallToolResult, ErrorData>(CallToolResult.structured(value))
}

// Implementation for Result<Json<T>, E>
public fun <T, E : IntoContents> Result<Json<T>, E>.intoCallToolResult(): Result<CallToolResult, ErrorData> where T : Serialize, T : JsonSchema =
    when (this) { is Result.Ok<*, *> -> {
        val value = this.okValue()
        value.intoCallToolResult()
    }; is Result.Err<*, *> -> {
        val error = this.errValue()
        Result.Ok<CallToolResult, ErrorData>(CallToolResult.error(error.intoContents()))
    } }
