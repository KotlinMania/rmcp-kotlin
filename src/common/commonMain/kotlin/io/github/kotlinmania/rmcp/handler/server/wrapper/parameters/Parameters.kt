// port-lint: source handler/server/wrapper/parameters.rs
package io.github.kotlinmania.rmcp.handler.server.wrapper.parameters

/**
 * Parameter extractor for tools and prompts
 *
 * When used in tool and prompt handlers, this wrapper extracts and deserializes
 * parameters from the incoming request. The framework will automatically parse
 * the JSON arguments from tool calls or prompt arguments and deserialize them
 * into the specified type `P`.
 *
 * The `@serde(transparent)` attribute ensures that the wrapper doesn't add
 * an extra layer in the JSON structure - it directly delegates serialization
 * and deserialization to the inner type `P`.
 *
 * # Usage
 *
 * Use `Parameters<T>` as a parameter in your tool or prompt handler functions:
 *
 * ```kotlin
 * open class CalculationRequest(
 *     public var operation: String,
 *     public var a: Double,
 *     public var b: Double,
 * )
 * // In a tool handler
 * fun calculate(params: Parameters<CalculationRequest>): Result<String> {
 *     val request = params.first
 *     // Extract the inner value
 *     return when (request.operation) {
 *         "add" -> Result.success((request.a + request.b).toString())
 *         else -> Result.failure("Unknown operation".toString())
 *     }
 * }
 * ```
 *
 * The framework handles the extraction automatically:
 * - For tools: Parses the `arguments` field from tool call requests
 * - For prompts: Parses the `arguments` field from prompt requests
 * - Returns appropriate error responses if deserialization fails
 */
public open class Parameters<P>(
    public var value: P,
) {
    public var field0: P
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): Parameters<P> = Parameters(value)

    public companion object
}

public fun <P : JsonSchema> jsonSchemaSchemaNameParametersP(schemaNamePFn: () -> String): String = schemaNamePFn()

public fun <P : JsonSchema> jsonSchemaParametersP(generator: SchemaGenerator, jsonSchemaPFn: (SchemaGenerator) -> Schema): Schema = jsonSchemaPFn(generator)
