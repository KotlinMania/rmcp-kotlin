// port-lint: source model.rs
package io.github.kotlinmania.rmcp.model

import io.github.kotlinmania.rmcp.model.capabilities.ClientCapabilities
import io.github.kotlinmania.rmcp.model.capabilities.ServerCapabilities
import io.github.kotlinmania.rmcp.model.content.Content
import io.github.kotlinmania.rmcp.model.content.RawAudioContent
import io.github.kotlinmania.rmcp.model.content.RawImageContent
import io.github.kotlinmania.rmcp.model.content.RawTextContent
import io.github.kotlinmania.rmcp.model.content.ToolResultContent
import io.github.kotlinmania.rmcp.model.content.ToolUseContent
import io.github.kotlinmania.rmcp.model.elicitationschema.ElicitationSchema
import io.github.kotlinmania.rmcp.model.extension.Extensions
import io.github.kotlinmania.rmcp.model.meta.GetExtensions
import io.github.kotlinmania.rmcp.model.meta.Meta
import io.github.kotlinmania.rmcp.model.meta.RequestParamsMeta
import io.github.kotlinmania.rmcp.model.meta.TaskAugmentedRequestParamsMeta
import io.github.kotlinmania.rmcp.model.prompt.PromptMessage
import io.github.kotlinmania.rmcp.model.resource.ResourceContents
import io.github.kotlinmania.rmcp.model.resource.ResourceTemplate
import io.github.kotlinmania.rmcp.model.task.Task
import io.github.kotlinmania.rmcp.model.tool.Tool
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.ops.bit.Not
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * A JSON object type alias for convenient handling of JSON data.
 *
 * You can use [obj] or [model.obj] to create a json object quickly.
 * This is commonly used for storing arbitrary JSON data in MCP messages.
 */
public typealias JsonObject<F> = Map<String, F>

/**
 * unwrap the JsonObject under [serdeJson.Value]
 *
 * # Panic
 * This will panic when the value is not a object in debug mode.
 */
public fun obj(value: Value): JsonObject {
    check(value.isObject())
    return when (value) {
        is Value.Object -> {
            val (map) = value
            map
        }
        else -> JsonObject.default()
    }
}

/**
 * This is commonly used for representing empty objects in MCP messages.
 *
 * without returning any specific data.
 */
public open class EmptyObject {
    public open fun clone(): EmptyObject = EmptyObject()

    public companion object
}

public interface ConstString {
    public val VALUE: String

    public fun asStr(): String = ConstString.VALUE
}

// =============================================================================
// PROGRESS AND PAGINATION
// =============================================================================
// =============================================================================
// RESOURCE MANAGEMENT
// =============================================================================
// =============================================================================
// PROMPT MANAGEMENT
// =============================================================================
// =============================================================================
// SAMPLING (LLM INTERACTION)
// =============================================================================
// =============================================================================
// ELICITATION (INTERACTIVE USER INPUT)
// =============================================================================
// Method constants for elicitation operations.
// Elicitation allows servers to request interactive input from users during tool execution.
// =============================================================================
// TASK MANAGEMENT
// =============================================================================
public open class JsonRpcVersion20 : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): JsonRpcVersion20 = JsonRpcVersion20()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "2.0".serialize(serializer)

    public companion object {
        public val VALUE: String = "2.0"

        public fun <D> deserialize(deserializer: D): Result<JsonRpcVersion20, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<JsonRpcVersion20, Error>(tryResult.errValue()) }
            return if (s == "2.0") {
                Result.Ok<JsonRpcVersion20, Error>(JsonRpcVersion20())
            } else {
                Result.Err<JsonRpcVersion20, Error>(Error.custom("expect const string value \"2.0\""))
            }
        }

        public fun schemaName(): String = "JsonRpcVersion2_0"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("2.0"))
            return Schema.from(schemaMap)
        }
    }
}

// =============================================================================
// CORE PROTOCOL TYPES
// =============================================================================

/**
 * Represents the MCP protocol version used for communication.
 *
 * This ensures compatibility between clients and servers by specifying
 * which version of the Model Context Protocol is being used.
 */
public open class ProtocolVersion(
    public var value: String,
) : Serialize, Deserialize {
    public var field0: String
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): ProtocolVersion = ProtocolVersion(value)

    public open fun fmt(f: StringBuilder) {
        f.append(this.value)
    }

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = this.value.serialize(serializer)

    public companion object {
        public fun default(): ProtocolVersion = ProtocolVersion.LATEST

        public val V_2025_06_18: ProtocolVersion = ProtocolVersion("2025-06-18")

        public val V_2025_03_26: ProtocolVersion = ProtocolVersion("2025-03-26")

        public val V_2024_11_05: ProtocolVersion = ProtocolVersion("2024-11-05")

        // Keep LATEST at 2025-03-26 until full 2025-06-18 compliance and automated testing are in place.
        public val LATEST: ProtocolVersion = ProtocolVersion.V_2025_03_26

        public fun <D> deserialize(deserializer: D): Result<ProtocolVersion, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ProtocolVersion, Error>(tryResult.errValue()) }
            when (s) {
                "2024-11-05" -> { return Result.Ok<ProtocolVersion, Error>(ProtocolVersion.V_2024_11_05) }
                "2025-03-26" -> { return Result.Ok<ProtocolVersion, Error>(ProtocolVersion.V_2025_03_26) }
                "2025-06-18" -> { return Result.Ok<ProtocolVersion, Error>(ProtocolVersion.V_2025_06_18) }
                else -> {}
            }
            return Result.Ok<ProtocolVersion, Error>(ProtocolVersion(s))
        }
    }
}

/**
 * A flexible identifier type that can be either a number or a string.
 *
 * This is commonly used for request IDs and other identifiers in JSON-RPC
 * where the specification allows both numeric and string values.
 */
public sealed class NumberOrString : Serialize, Deserialize, JsonSchema {
    /**
     * A numeric identifier
     */
    public data class Number(public var value: Long) : NumberOrString()
    /**
     * A string identifier
     */
    public data class String(public var value: kotlin.String) : NumberOrString()

    public fun rustEquals(other: NumberOrString): Boolean = this == other

    public open fun intoJsonValue(): Value =
        when (this) {
            is NumberOrString.Number -> {
                val (n) = this as NumberOrString.Number
                Value.Number(Number.from(n))
            }
            is NumberOrString.String -> {
                val (s) = this as NumberOrString.String
                Value.String(s.toString())
            }
        }

    public open fun fmt(f: StringBuilder) {
        when (this) {
            is NumberOrString.Number -> {
                val (n) = this as NumberOrString.Number
                n.fmt(f)
            }
            is NumberOrString.String -> {
                val (s) = this as NumberOrString.String
                s.fmt(f)
            }
        }
    }

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer =
        when (this) {
            is NumberOrString.Number -> {
                val (n) = this as NumberOrString.Number
                n.serialize(serializer)
            }
            is NumberOrString.String -> {
                val (s) = this as NumberOrString.String
                s.serialize(serializer)
            }
        }

    public companion object {
        public fun <D> deserialize(deserializer: D): Result<NumberOrString, Error> where D : Deserializer {
            val value: Value = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<NumberOrString, Error>(tryResult.errValue()) }
            return when (value) {
                is Value.Number -> {
                    val (n) = value
                    when (val matchVal1 = n.asI64()) {
                        null -> {
                            when (val matchVal = n.asU64()) {
                                null -> {
                                    Result.Err<NumberOrString, Error>(Error.custom("Expected an integer"))
                                }
                                else -> {
                                    val u = matchVal
                                    // Handle large unsigned numbers that fit in i64
                                    if (u <= Long.MAX_VALUE.toULong()) {
                                        Result.Ok<NumberOrString, Error>(NumberOrString.Number(u.toLong()))
                                    } else {
                                        Result.Err<NumberOrString, Error>(Error.custom("Number too large for i64"))
                                    }
                                }
                            }
                        }
                        else -> {
                            val i = matchVal1
                            Result.Ok<NumberOrString, Error>(NumberOrString.Number(i))
                        }
                    }
                }
                is Value.String -> {
                    val (s) = value
                    Result.Ok<NumberOrString, Error>(NumberOrString.String(s.into()))
                }
                else -> Result.Err<NumberOrString, Error>(Error.custom("Expect number or string"))
            }
        }

        public fun schemaName(): kotlin.String = "NumberOrString"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val numberSchema = Map.new()
            numberSchema.insert("type".toString(), json("number"))
            val stringSchema = Map.new()
            stringSchema.insert("type".toString(), json("string"))
            val schemaMap = Map.new()
            schemaMap.insert("oneOf".toString(), json(listOf(numberSchema, stringSchema)))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Type alias for request identifiers used in JSON-RPC communication.
 */
public typealias RequestId = NumberOrString

/**
 * A token used to track the progress of long-running operations.
 *
 * Progress tokens allow clients and servers to associate progress notifications
 * with specific requests, enabling real-time updates on operation status.
 */
public open class ProgressToken(
    public var value: NumberOrString,
) {
    public var field0: NumberOrString
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): ProgressToken = ProgressToken(value)

    public companion object
}

// =============================================================================
// JSON-RPC MESSAGE STRUCTURES
// =============================================================================

/**
 * Represents a JSON-RPC request with method, parameters, and extensions.
 *
 * This is the core structure for all MCP requests, containing:
 * - `method`: The name of the method being called
 * - `params`: The parameters for the method
 * - `extensions`: Additional context data (similar to HTTP headers)
 */
public open class Request<M, P>(
    public var method: M,
    public var params: P,
    /**
     * extensions will carry anything possible in the context, including [Meta]
     *
     * this is similar with the Extensions in `http` crate
     */
    public var extensions: Extensions,
) : GetExtensions {
    public open fun clone(): Request<M, P> = Request(method, params, extensions)

    public override fun extensions(): Extensions = this.extensions

    public override fun extensionsMut(): Extensions = this.extensions

    public companion object {
        public fun <M, P> new(params: P, defaultMFn: () -> M): Request<M, P> = Request(method = defaultMFn(), params = params, extensions = Extensions.default())
    }
}

public open class RequestOptionalParam<M, P>(
    public var method: M,
    // @serde(skipSerializingIf = "Option.isNone")
    public var params: P?,
    /**
     * extensions will carry anything possible in the context, including [Meta]
     *
     * this is similar with the Extensions in `http` crate
     */
    public var extensions: Extensions,
) {
    public open fun clone(): RequestOptionalParam<M, P> = RequestOptionalParam(method, params, extensions)

    public companion object {
        public fun <M, P> withParam(params: P, defaultMFn: () -> M): RequestOptionalParam<M, P> = RequestOptionalParam(method = defaultMFn(), params = params, extensions = Extensions.default())
    }
}

public open class RequestNoParam<M>(
    public var method: M,
    /**
     * extensions will carry anything possible in the context, including [Meta]
     *
     * this is similar with the Extensions in `http` crate
     */
    public var extensions: Extensions,
) : GetExtensions {
    public open fun clone(): RequestNoParam<M> = RequestNoParam(method, extensions)

    public override fun extensions(): Extensions = this.extensions

    public override fun extensionsMut(): Extensions = this.extensions

    public companion object
}

public open class Notification<M, P>(
    public var method: M,
    public var params: P,
    /**
     * extensions will carry anything possible in the context, including [Meta]
     *
     * this is similar with the Extensions in `http` crate
     */
    public var extensions: Extensions,
) {
    public open fun clone(): Notification<M, P> = Notification(method, params, extensions)

    public companion object {
        public fun <M, P> new(params: P, defaultMFn: () -> M): Notification<M, P> = Notification(method = defaultMFn(), params = params, extensions = Extensions.default())
    }
}

public open class NotificationNoParam<M>(
    public var method: M,
    /**
     * extensions will carry anything possible in the context, including [Meta]
     *
     * this is similar with the Extensions in `http` crate
     */
    public var extensions: Extensions,
) {
    public open fun clone(): NotificationNoParam<M> = NotificationNoParam(method, extensions)

    public companion object
}

public open class JsonRpcRequest<R>(
    public var jsonrpc: JsonRpcVersion20,
    public var id: RequestId,
    public var request: R,
) {
    public open fun clone(): JsonRpcRequest<R> = JsonRpcRequest(jsonrpc, id, request)

    public companion object
}

public typealias DefaultResponse = JsonObject

public open class JsonRpcResponse<R>(
    public var jsonrpc: JsonRpcVersion20,
    public var id: RequestId,
    public var result: R,
) {
    public open fun clone(): JsonRpcResponse<R> = JsonRpcResponse(jsonrpc, id, result)

    public companion object
}

public open class JsonRpcError(
    public var jsonrpc: JsonRpcVersion20,
    public var id: RequestId,
    public var error: ErrorData,
) {
    public open fun clone(): JsonRpcError = JsonRpcError(jsonrpc, id, error)

    public companion object
}

public open class JsonRpcNotification<N>(
    public var jsonrpc: JsonRpcVersion20,
    public var notification: N,
) {
    public open fun clone(): JsonRpcNotification<N> = JsonRpcNotification(jsonrpc, notification)

    public companion object
}

/**
 * Standard JSON-RPC error codes used throughout the MCP protocol.
 *
 * These codes follow the JSON-RPC 2.0 specification and provide
 * standardized error reporting across all MCP implementations.
 */
public open class ErrorCode(
    public var value: Int,
) {
    public var field0: Int
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): ErrorCode = ErrorCode(value)

    public companion object {
        public val RESOURCE_NOT_FOUND: ErrorCode = ErrorCode(-32002)

        public val INVALID_REQUEST: ErrorCode = ErrorCode(-32600)

        public val METHOD_NOT_FOUND: ErrorCode = ErrorCode(-32601)

        public val INVALID_PARAMS: ErrorCode = ErrorCode(-32602)

        public val INTERNAL_ERROR: ErrorCode = ErrorCode(-32603)

        public val PARSE_ERROR: ErrorCode = ErrorCode(-32700)

        public val URL_ELICITATION_REQUIRED: ErrorCode = ErrorCode(-32042)
    }
}

/**
 * Error information for JSON-RPC error responses.
 *
 * This structure follows the JSON-RPC 2.0 specification for error reporting,
 * providing a standardized way to communicate errors between clients and servers.
 */
public open class ErrorData(
    /**
     * The error type that occurred (using standard JSON-RPC error codes)
     */
    public var code: ErrorCode,
    /**
     * A short description of the error. The message SHOULD be limited to a concise single sentence.
     */
    public var message: String,
    /**
     * Additional information about the error. The value of this member is defined by the
     * sender (e.g. detailed error information, nested errors etc.).
     */
    public var data: Value?,
) {
    public open fun clone(): ErrorData = ErrorData(code, message, data)

    public companion object {
        public fun new(code: ErrorCode, message: Any, data: Value?): ErrorData = ErrorData(code = code, message = message.into(), data = data)

        public fun resourceNotFound(message: Any, data: Value?): ErrorData = ErrorData.new(ErrorCode.RESOURCE_NOT_FOUND, message, data)

        public fun parseError(message: Any, data: Value?): ErrorData = ErrorData.new(ErrorCode.PARSE_ERROR, message, data)

        public fun invalidRequest(message: Any, data: Value?): ErrorData = ErrorData.new(ErrorCode.INVALID_REQUEST, message, data)

        public fun <M : ConstString> methodNotFound(): ErrorData = ErrorData.new(ErrorCode.METHOD_NOT_FOUND, M.VALUE, null)

        public fun invalidParams(message: Any, data: Value?): ErrorData = ErrorData.new(ErrorCode.INVALID_PARAMS, message, data)

        public fun internalError(message: Any, data: Value?): ErrorData = ErrorData.new(ErrorCode.INTERNAL_ERROR, message, data)

        public fun urlElicitationRequired(message: Any, data: Value?): ErrorData = ErrorData.new(ErrorCode.URL_ELICITATION_REQUIRED, message, data)
    }
}

/**
 * Represents any JSON-RPC message that can be sent or received.
 *
 * This enum covers all possible message types in the JSON-RPC protocol:
 * individual requests/responses, notifications, and errors.
 * It serves as the top-level message container for MCP communication.
 */
public sealed class JsonRpcMessage<Req, Resp, Noti> {
    /**
     * A single request expecting a response
     */
    public data class Request<Req, Resp, Noti>(public var value: JsonRpcRequest<Req>) : JsonRpcMessage<Req, Resp, Noti>()
    /**
     * A response to a previous request
     */
    public data class Response<Req, Resp, Noti>(public var value: JsonRpcResponse<Resp>) : JsonRpcMessage<Req, Resp, Noti>()
    /**
     * A one-way notification (no response expected)
     */
    public data class Notification<Req, Resp, Noti>(public var value: JsonRpcNotification<Noti>) : JsonRpcMessage<Req, Resp, Noti>()
    /**
     * An error response
     */
    public data class Error<Req, Resp, Noti>(public var value: JsonRpcError) : JsonRpcMessage<Req, Resp, Noti>()

    public fun rustEquals(other: JsonRpcMessage<Req, Resp, Noti>): Boolean = this == other

    public companion object
}

public fun <Req, Resp, Not> JsonRpcMessage.Companion.request(request: Req, id: RequestId): JsonRpcMessage<Req, Resp, Not<Any?>> = JsonRpcMessage.Request(JsonRpcRequest(jsonrpc = JsonRpcVersion20(), id = id, request = request))

public fun <Req, Resp, Not> JsonRpcMessage.Companion.response(response: Resp, id: RequestId): JsonRpcMessage<Req, Resp, Not<Any?>> = JsonRpcMessage.Response(JsonRpcResponse(jsonrpc = JsonRpcVersion20(), id = id, result = response))

public fun <Req, Resp, Not> JsonRpcMessage.Companion.error(error: ErrorData, id: RequestId): JsonRpcMessage<Req, Resp, Not<Any?>> = JsonRpcMessage.Error(JsonRpcError(jsonrpc = JsonRpcVersion20(), id = id, error = error))

public fun <Req, Resp, Not> JsonRpcMessage.Companion.notification(notification: Not<Any?>): JsonRpcMessage<Req, Resp, Not<Any?>> = JsonRpcMessage.Notification(JsonRpcNotification(jsonrpc = JsonRpcVersion20(), notification = notification))

public fun <Req, Resp, Not> JsonRpcMessage<Req, Resp, Not<Any?>>.intoRequest(): Pair<Req, RequestId>? =
    when (this) {
        is JsonRpcMessage.Request<*, *, *> -> {
            val (r) = this as JsonRpcMessage.Request<*, *, *>
            Pair(r.request, r.id)
        }
        else -> null
    }

public fun <Req, Resp, Not> JsonRpcMessage<Req, Resp, Not<Any?>>.intoResponse(): Pair<Resp, RequestId>? =
    when (this) {
        is JsonRpcMessage.Response<*, *, *> -> {
            val (r) = this as JsonRpcMessage.Response<*, *, *>
            Pair(r.result, r.id)
        }
        else -> null
    }

public fun <Req, Resp, Not> JsonRpcMessage<Req, Resp, Not<Any?>>.intoNotification(): Not<Any?>? =
    when (this) {
        is JsonRpcMessage.Notification<*, *, *> -> {
            val (n) = this as JsonRpcMessage.Notification<*, *, *>
            n.notification
        }
        else -> null
    }

public fun <Req, Resp, Not> JsonRpcMessage<Req, Resp, Not<Any?>>.intoError(): Pair<ErrorData, RequestId>? =
    when (this) {
        is JsonRpcMessage.Error<*, *, *> -> {
            val (e) = this as JsonRpcMessage.Error<*, *, *>
            Pair(e.error, e.id)
        }
        else -> null
    }

public fun <Req, Resp, Not> JsonRpcMessage<Req, Resp, Not<Any?>>.intoResult(): Pair<Result<Resp, ErrorData>, RequestId>? =
    when (this) {
        is JsonRpcMessage.Response<*, *, *> -> {
            val (r) = this as JsonRpcMessage.Response<*, *, *>
            Pair(Result.Ok(r.result), r.id)
        }
        is JsonRpcMessage.Error<*, *, *> -> {
            val (e) = this as JsonRpcMessage.Error<*, *, *>
            Pair(Result.Err(e.error), e.id)
        }
        else -> null
    }

// =============================================================================
// INITIALIZATION AND CONNECTION SETUP
// =============================================================================

/**
 * # Empty result
 * A response that indicates success but carries no data.
 */
public typealias EmptyResult = EmptyObject

public fun fromEmptyResult(value: Unit): EmptyResult = EmptyResult()

public fun from(value: EmptyResult) {}

/**
 * A catch-all response either side can use for custom requests.
 */
public open class CustomResult(
    public var value: Value,
) {
    public var field0: Value
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): CustomResult = CustomResult(value)

    /**
     * Deserialize the result into a strongly-typed structure.
     */
    public open fun <T : DeserializeOwned> resultAs(): Result<T, Error> = fromValue(this.value.clone())

    public companion object {
        public fun new(result: Value): CustomResult = CustomResult(result)
    }
}

public open class CancelledNotificationParam(
    public var requestId: RequestId,
    public var reason: String?,
) {
    public open fun clone(): CancelledNotificationParam = CancelledNotificationParam(requestId, reason)

    public companion object
}

public open class CancelledNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): CancelledNotificationMethod = CancelledNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/cancelled".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/cancelled"

        public fun <D> deserialize(deserializer: D): Result<CancelledNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CancelledNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/cancelled") {
                Result.Ok<CancelledNotificationMethod, Error>(CancelledNotificationMethod())
            } else {
                Result.Err<CancelledNotificationMethod, Error>(Error.custom("expect const string value \"notifications/cancelled\""))
            }
        }

        public fun schemaName(): String = "CancelledNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/cancelled"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * # Cancellation
 * This notification can be sent by either side to indicate that it is cancelling a previously-issued request.
 *
 * The request SHOULD still be in-flight, but due to communication latency, it is always possible that this notification MAY arrive after the request has already finished.
 *
 * This notification indicates that the result will be unused, so any associated processing SHOULD cease.
 *
 * A client MUST NOT attempt to cancel its `initialize` request.
 */
public typealias CancelledNotification = Notification<CancelledNotificationMethod, CancelledNotificationParam>

/**
 * A catch-all notification either side can use to send custom messages to its peer.
 *
 * This preserves the raw `method` name and `params` payload so handlers can
 * deserialize them into domain-specific types.
 */
public open class CustomNotification(
    public var method: String,
    public var params: Value?,
    /**
     * extensions will carry anything possible in the context, including [Meta]
     *
     * this is similar with the Extensions in `http` crate
     */
    public var extensions: Extensions,
) {
    public open fun clone(): CustomNotification = CustomNotification(method, params, extensions)

    /**
     * Deserialize `params` into a strongly-typed structure.
     */
    public open fun <T : DeserializeOwned> paramsAs(): Result<T?, Error> = this.params?.let({ params -> fromValue(params.clone()) }).transpose()

    public companion object {
        public fun new(method: Any, params: Value?): CustomNotification = CustomNotification(method = method.into(), params = params, extensions = Extensions.default())
    }
}

/**
 * A catch-all request either side can use to send custom messages to its peer.
 *
 * This preserves the raw `method` name and `params` payload so handlers can
 * deserialize them into domain-specific types.
 */
public open class CustomRequest(
    public var method: String,
    public var params: Value?,
    /**
     * extensions will carry anything possible in the context, including [Meta]
     *
     * this is similar with the Extensions in `http` crate
     */
    public var extensions: Extensions,
) {
    public open fun clone(): CustomRequest = CustomRequest(method, params, extensions)

    /**
     * Deserialize `params` into a strongly-typed structure.
     */
    public open fun <T : DeserializeOwned> paramsAs(): Result<T?, Error> = this.params?.let({ params -> fromValue(params.clone()) }).transpose()

    public companion object {
        public fun new(method: Any, params: Value?): CustomRequest = CustomRequest(method = method.into(), params = params, extensions = Extensions.default())
    }
}

public open class InitializeResultMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): InitializeResultMethod = InitializeResultMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "initialize".serialize(serializer)

    public companion object {
        public val VALUE: String = "initialize"

        public fun <D> deserialize(deserializer: D): Result<InitializeResultMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<InitializeResultMethod, Error>(tryResult.errValue()) }
            return if (s == "initialize") {
                Result.Ok<InitializeResultMethod, Error>(InitializeResultMethod())
            } else {
                Result.Err<InitializeResultMethod, Error>(Error.custom("expect const string value \"initialize\""))
            }
        }

        public fun schemaName(): String = "InitializeResultMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("initialize"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * # Initialization
 * This request is sent from the client to the server when it first connects, asking it to begin initialization.
 */
public typealias InitializeRequest = Request<InitializeResultMethod, InitializeRequestParams>

public open class InitializedNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): InitializedNotificationMethod = InitializedNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/initialized".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/initialized"

        public fun <D> deserialize(deserializer: D): Result<InitializedNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<InitializedNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/initialized") {
                Result.Ok<InitializedNotificationMethod, Error>(InitializedNotificationMethod())
            } else {
                Result.Err<InitializedNotificationMethod, Error>(Error.custom("expect const string value \"notifications/initialized\""))
            }
        }

        public fun schemaName(): String = "InitializedNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/initialized"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * This notification is sent from the client to the server after initialization has finished.
 */
public typealias InitializedNotification = NotificationNoParam<InitializedNotificationMethod>

/**
 * Parameters sent by a client when initializing a connection to an MCP server.
 *
 * This contains the client's protocol version, capabilities, and implementation
 * information, allowing the server to understand what the client supports.
 */
public open class InitializeRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    /**
     * The MCP protocol version this client supports
     */
    public var protocolVersion: ProtocolVersion,
    /**
     * The capabilities this client supports (sampling, roots, etc.)
     */
    public var capabilities: ClientCapabilities,
    /**
     * Information about the client implementation
     */
    public var clientInfo: Implementation,
) : RequestParamsMeta {
    public open fun clone(): InitializeRequestParams = InitializeRequestParams(meta, protocolVersion, capabilities, clientInfo)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [InitializeRequestParams] instead (SEP-1319 compliance).
 */
public typealias InitializeRequestParam = InitializeRequestParams

/**
 * The server's response to an initialization request.
 *
 * Contains the server's protocol version, capabilities, and implementation
 * information, along with optional instructions for the client.
 */
public open class InitializeResult(
    /**
     * The MCP protocol version this server supports
     */
    public var protocolVersion: ProtocolVersion,
    /**
     * The capabilities this server provides (tools, resources, prompts, etc.)
     */
    public var capabilities: ServerCapabilities,
    /**
     * Information about the server implementation
     */
    public var serverInfo: Implementation,
    /**
     * Optional human-readable instructions about using this server
     */
    public var instructions: String?,
) {
    public open fun clone(): InitializeResult = InitializeResult(protocolVersion, capabilities, serverInfo, instructions)

    public companion object
}

public typealias ServerInfo = InitializeResult

public typealias ClientInfo = InitializeRequestParams

public fun defaultServerInfo(): ServerInfo = ServerInfo(protocolVersion = ProtocolVersion.default(), capabilities = ServerCapabilities.default(), serverInfo = Implementation.fromBuildEnv(), instructions = null)

public fun defaultClientInfo(): ClientInfo = ClientInfo(meta = null, protocolVersion = ProtocolVersion.default(), capabilities = ClientCapabilities.default(), clientInfo = Implementation.fromBuildEnv())

/**
 * A URL pointing to an icon resource or a base64-encoded data URI.
 *
 * Clients that support rendering icons MUST support at least the following MIME types:
 * - image/png - PNG images (safe, universal compatibility)
 * - image/jpeg (and image/jpg) - JPEG images (safe, universal compatibility)
 *
 * Clients that support rendering icons SHOULD also support:
 * - image/svg+xml - SVG images (scalable but requires security precautions)
 * - image/webp - WebP images (modern, efficient format)
 */
public open class Icon(
    /**
     * A standard URI pointing to an icon resource
     */
    public var src: String,
    /**
     * Optional override if the server's MIME type is missing or generic
     */
    public var mimeType: String?,
    /**
     * Size specification, each string should be in WxH format (e.g., `\"48x48\"`, `\"96x96\"`) or `\"any\"` for scalable formats like SVG
     */
    public var sizes: List<String>?,
) {
    public open fun clone(): Icon = Icon(src, mimeType, sizes)

    public companion object
}

public open class Implementation(
    public var name: String,
    public var title: String?,
    public var version: String,
    public var description: String?,
    public var icons: List<Icon>?,
    public var websiteUrl: String?,
) {
    public open fun clone(): Implementation = Implementation(name, title, version, description, icons, websiteUrl)

    public companion object {
        public fun default(): Implementation = Implementation.fromBuildEnv()

        public fun fromBuildEnv(): Implementation = Implementation(name = env("CARGO_CRATE_NAME").toOwned(), title = null, version = env("CARGO_PKG_VERSION").toOwned(), description = null, icons = null, websiteUrl = null)
    }
}

public open class PaginatedRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    public var cursor: String?,
) : RequestParamsMeta {
    public open fun clone(): PaginatedRequestParams = PaginatedRequestParams(meta, cursor)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [PaginatedRequestParams] instead (SEP-1319 compliance).
 */
public typealias PaginatedRequestParam = PaginatedRequestParams

public open class PingRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): PingRequestMethod = PingRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "ping".serialize(serializer)

    public companion object {
        public val VALUE: String = "ping"

        public fun <D> deserialize(deserializer: D): Result<PingRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<PingRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "ping") {
                Result.Ok<PingRequestMethod, Error>(PingRequestMethod())
            } else {
                Result.Err<PingRequestMethod, Error>(Error.custom("expect const string value \"ping\""))
            }
        }

        public fun schemaName(): String = "PingRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("ping"))
            return Schema.from(schemaMap)
        }
    }
}

public typealias PingRequest = RequestNoParam<PingRequestMethod>

public open class ProgressNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ProgressNotificationMethod = ProgressNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/progress".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/progress"

        public fun <D> deserialize(deserializer: D): Result<ProgressNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ProgressNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/progress") {
                Result.Ok<ProgressNotificationMethod, Error>(ProgressNotificationMethod())
            } else {
                Result.Err<ProgressNotificationMethod, Error>(Error.custom("expect const string value \"notifications/progress\""))
            }
        }

        public fun schemaName(): String = "ProgressNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/progress"))
            return Schema.from(schemaMap)
        }
    }
}

public open class ProgressNotificationParam(
    public var progressToken: ProgressToken,
    /**
     * The progress thus far. This should increase every time progress is made, even if the total is unknown.
     */
    public var progress: Double,
    /**
     * Total number of items to process (or total progress required), if known
     */
    public var total: Double?,
    /**
     * An optional message describing the current progress.
     */
    public var message: String?,
) {
    public open fun clone(): ProgressNotificationParam = ProgressNotificationParam(progressToken, progress, total, message)

    public companion object
}

public typealias ProgressNotification = Notification<ProgressNotificationMethod, ProgressNotificationParam>

public typealias Cursor = String

public open class ListResourcesRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ListResourcesRequestMethod = ListResourcesRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "resources/list".serialize(serializer)

    public companion object {
        public val VALUE: String = "resources/list"

        public fun <D> deserialize(deserializer: D): Result<ListResourcesRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListResourcesRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "resources/list") {
                Result.Ok<ListResourcesRequestMethod, Error>(ListResourcesRequestMethod())
            } else {
                Result.Err<ListResourcesRequestMethod, Error>(Error.custom("expect const string value \"resources/list\""))
            }
        }

        public fun schemaName(): String = "ListResourcesRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("resources/list"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Request to list all available resources from a server
 */
public typealias ListResourcesRequest = RequestOptionalParam<ListResourcesRequestMethod, PaginatedRequestParams>

public open class ListResourcesResult(
    public var meta: Meta?,
    public var nextCursor: Cursor?,
    public var resources: List<Resource>,
) {
    public open fun clone(): ListResourcesResult = ListResourcesResult(meta, nextCursor, resources)

    public companion object {
        public fun withAllItems(items: List<Resource>): ListResourcesResult = ListResourcesResult(meta = null, nextCursor = null, resources = items)
    }
}

public open class ListResourceTemplatesRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ListResourceTemplatesRequestMethod = ListResourceTemplatesRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "resources/templates/list".serialize(serializer)

    public companion object {
        public val VALUE: String = "resources/templates/list"

        public fun <D> deserialize(deserializer: D): Result<ListResourceTemplatesRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListResourceTemplatesRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "resources/templates/list") {
                Result.Ok<ListResourceTemplatesRequestMethod, Error>(ListResourceTemplatesRequestMethod())
            } else {
                Result.Err<ListResourceTemplatesRequestMethod, Error>(Error.custom("expect const string value \"resources/templates/list\""))
            }
        }

        public fun schemaName(): String = "ListResourceTemplatesRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("resources/templates/list"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Request to list all available resource templates from a server
 */
public typealias ListResourceTemplatesRequest = RequestOptionalParam<ListResourceTemplatesRequestMethod, PaginatedRequestParams>

public open class ListResourceTemplatesResult(
    public var meta: Meta?,
    public var nextCursor: Cursor?,
    public var resourceTemplates: List<ResourceTemplate>,
) {
    public open fun clone(): ListResourceTemplatesResult = ListResourceTemplatesResult(meta, nextCursor, resourceTemplates)

    public companion object {
        public fun withAllItems(items: List<ResourceTemplate>): ListResourceTemplatesResult = ListResourceTemplatesResult(meta = null, nextCursor = null, resourceTemplates = items)
    }
}

public open class ReadResourceRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ReadResourceRequestMethod = ReadResourceRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "resources/read".serialize(serializer)

    public companion object {
        public val VALUE: String = "resources/read"

        public fun <D> deserialize(deserializer: D): Result<ReadResourceRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ReadResourceRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "resources/read") {
                Result.Ok<ReadResourceRequestMethod, Error>(ReadResourceRequestMethod())
            } else {
                Result.Err<ReadResourceRequestMethod, Error>(Error.custom("expect const string value \"resources/read\""))
            }
        }

        public fun schemaName(): String = "ReadResourceRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("resources/read"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Parameters for reading a specific resource
 */
public open class ReadResourceRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    /**
     * The URI of the resource to read
     */
    public var uri: String,
) : RequestParamsMeta {
    public open fun clone(): ReadResourceRequestParams = ReadResourceRequestParams(meta, uri)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [ReadResourceRequestParams] instead (SEP-1319 compliance).
 */
public typealias ReadResourceRequestParam = ReadResourceRequestParams

/**
 * Result containing the contents of a read resource
 */
public open class ReadResourceResult(
    /**
     * The actual content of the resource
     */
    public var contents: List<ResourceContents>,
) {
    public open fun clone(): ReadResourceResult = ReadResourceResult(contents)

    public companion object
}

/**
 * Request to read a specific resource
 */
public typealias ReadResourceRequest = Request<ReadResourceRequestMethod, ReadResourceRequestParams>

public open class ResourceListChangedNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ResourceListChangedNotificationMethod = ResourceListChangedNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/resources/list_changed".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/resources/list_changed"

        public fun <D> deserialize(deserializer: D): Result<ResourceListChangedNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ResourceListChangedNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/resources/list_changed") {
                Result.Ok<ResourceListChangedNotificationMethod, Error>(ResourceListChangedNotificationMethod())
            } else {
                Result.Err<ResourceListChangedNotificationMethod, Error>(Error.custom("expect const string value \"notifications/resources/list_changed\""))
            }
        }

        public fun schemaName(): String = "ResourceListChangedNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/resources/list_changed"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Notification sent when the list of available resources changes
 */
public typealias ResourceListChangedNotification = NotificationNoParam<ResourceListChangedNotificationMethod>

public open class SubscribeRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): SubscribeRequestMethod = SubscribeRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "resources/subscribe".serialize(serializer)

    public companion object {
        public val VALUE: String = "resources/subscribe"

        public fun <D> deserialize(deserializer: D): Result<SubscribeRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<SubscribeRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "resources/subscribe") {
                Result.Ok<SubscribeRequestMethod, Error>(SubscribeRequestMethod())
            } else {
                Result.Err<SubscribeRequestMethod, Error>(Error.custom("expect const string value \"resources/subscribe\""))
            }
        }

        public fun schemaName(): String = "SubscribeRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("resources/subscribe"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Parameters for subscribing to resource updates
 */
public open class SubscribeRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    /**
     * The URI of the resource to subscribe to
     */
    public var uri: String,
) : RequestParamsMeta {
    public open fun clone(): SubscribeRequestParams = SubscribeRequestParams(meta, uri)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [SubscribeRequestParams] instead (SEP-1319 compliance).
 */
public typealias SubscribeRequestParam = SubscribeRequestParams

/**
 * Request to subscribe to resource updates
 */
public typealias SubscribeRequest = Request<SubscribeRequestMethod, SubscribeRequestParams>

public open class UnsubscribeRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): UnsubscribeRequestMethod = UnsubscribeRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "resources/unsubscribe".serialize(serializer)

    public companion object {
        public val VALUE: String = "resources/unsubscribe"

        public fun <D> deserialize(deserializer: D): Result<UnsubscribeRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<UnsubscribeRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "resources/unsubscribe") {
                Result.Ok<UnsubscribeRequestMethod, Error>(UnsubscribeRequestMethod())
            } else {
                Result.Err<UnsubscribeRequestMethod, Error>(Error.custom("expect const string value \"resources/unsubscribe\""))
            }
        }

        public fun schemaName(): String = "UnsubscribeRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("resources/unsubscribe"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Parameters for unsubscribing from resource updates
 */
public open class UnsubscribeRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    /**
     * The URI of the resource to unsubscribe from
     */
    public var uri: String,
) : RequestParamsMeta {
    public open fun clone(): UnsubscribeRequestParams = UnsubscribeRequestParams(meta, uri)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [UnsubscribeRequestParams] instead (SEP-1319 compliance).
 */
public typealias UnsubscribeRequestParam = UnsubscribeRequestParams

/**
 * Request to unsubscribe from resource updates
 */
public typealias UnsubscribeRequest = Request<UnsubscribeRequestMethod, UnsubscribeRequestParams>

public open class ResourceUpdatedNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ResourceUpdatedNotificationMethod = ResourceUpdatedNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/resources/updated".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/resources/updated"

        public fun <D> deserialize(deserializer: D): Result<ResourceUpdatedNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ResourceUpdatedNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/resources/updated") {
                Result.Ok<ResourceUpdatedNotificationMethod, Error>(ResourceUpdatedNotificationMethod())
            } else {
                Result.Err<ResourceUpdatedNotificationMethod, Error>(Error.custom("expect const string value \"notifications/resources/updated\""))
            }
        }

        public fun schemaName(): String = "ResourceUpdatedNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/resources/updated"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Parameters for a resource update notification
 */
public open class ResourceUpdatedNotificationParam(
    /**
     * The URI of the resource that was updated
     */
    public var uri: String,
) {
    public open fun clone(): ResourceUpdatedNotificationParam = ResourceUpdatedNotificationParam(uri)

    public companion object
}

/**
 * Notification sent when a subscribed resource is updated
 */
public typealias ResourceUpdatedNotification = Notification<ResourceUpdatedNotificationMethod, ResourceUpdatedNotificationParam>

public open class ListPromptsRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ListPromptsRequestMethod = ListPromptsRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "prompts/list".serialize(serializer)

    public companion object {
        public val VALUE: String = "prompts/list"

        public fun <D> deserialize(deserializer: D): Result<ListPromptsRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListPromptsRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "prompts/list") {
                Result.Ok<ListPromptsRequestMethod, Error>(ListPromptsRequestMethod())
            } else {
                Result.Err<ListPromptsRequestMethod, Error>(Error.custom("expect const string value \"prompts/list\""))
            }
        }

        public fun schemaName(): String = "ListPromptsRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("prompts/list"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Request to list all available prompts from a server
 */
public typealias ListPromptsRequest = RequestOptionalParam<ListPromptsRequestMethod, PaginatedRequestParams>

public open class ListPromptsResult(
    public var meta: Meta?,
    public var nextCursor: Cursor?,
    public var prompts: List<Prompt>,
) {
    public open fun clone(): ListPromptsResult = ListPromptsResult(meta, nextCursor, prompts)

    public companion object {
        public fun withAllItems(items: List<Prompt>): ListPromptsResult = ListPromptsResult(meta = null, nextCursor = null, prompts = items)
    }
}

public open class GetPromptRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): GetPromptRequestMethod = GetPromptRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "prompts/get".serialize(serializer)

    public companion object {
        public val VALUE: String = "prompts/get"

        public fun <D> deserialize(deserializer: D): Result<GetPromptRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<GetPromptRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "prompts/get") {
                Result.Ok<GetPromptRequestMethod, Error>(GetPromptRequestMethod())
            } else {
                Result.Err<GetPromptRequestMethod, Error>(Error.custom("expect const string value \"prompts/get\""))
            }
        }

        public fun schemaName(): String = "GetPromptRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("prompts/get"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Parameters for retrieving a specific prompt
 */
public open class GetPromptRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    public var name: String,
    public var arguments: JsonObject?,
) : RequestParamsMeta {
    public open fun clone(): GetPromptRequestParams = GetPromptRequestParams(meta, name, arguments)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [GetPromptRequestParams] instead (SEP-1319 compliance).
 */
public typealias GetPromptRequestParam = GetPromptRequestParams

/**
 * Request to get a specific prompt
 */
public typealias GetPromptRequest = Request<GetPromptRequestMethod, GetPromptRequestParams>

public open class PromptListChangedNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): PromptListChangedNotificationMethod = PromptListChangedNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/prompts/list_changed".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/prompts/list_changed"

        public fun <D> deserialize(deserializer: D): Result<PromptListChangedNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<PromptListChangedNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/prompts/list_changed") {
                Result.Ok<PromptListChangedNotificationMethod, Error>(PromptListChangedNotificationMethod())
            } else {
                Result.Err<PromptListChangedNotificationMethod, Error>(Error.custom("expect const string value \"notifications/prompts/list_changed\""))
            }
        }

        public fun schemaName(): String = "PromptListChangedNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/prompts/list_changed"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Notification sent when the list of available prompts changes
 */
public typealias PromptListChangedNotification = NotificationNoParam<PromptListChangedNotificationMethod>

public open class ToolListChangedNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ToolListChangedNotificationMethod = ToolListChangedNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/tools/list_changed".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/tools/list_changed"

        public fun <D> deserialize(deserializer: D): Result<ToolListChangedNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ToolListChangedNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/tools/list_changed") {
                Result.Ok<ToolListChangedNotificationMethod, Error>(ToolListChangedNotificationMethod())
            } else {
                Result.Err<ToolListChangedNotificationMethod, Error>(Error.custom("expect const string value \"notifications/tools/list_changed\""))
            }
        }

        public fun schemaName(): String = "ToolListChangedNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/tools/list_changed"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Notification sent when the list of available tools changes
 */
public typealias ToolListChangedNotification = NotificationNoParam<ToolListChangedNotificationMethod>

// =============================================================================
// LOGGING
// =============================================================================
// match spec

/**
 * Logging levels supported by the MCP protocol
 */
public sealed class LoggingLevel {
    public data object Debug : LoggingLevel()
    public data object Info : LoggingLevel()
    public data object Notice : LoggingLevel()
    public data object Warning : LoggingLevel()
    public data object Error : LoggingLevel()
    public data object Critical : LoggingLevel()
    public data object Alert : LoggingLevel()
    public data object Emergency : LoggingLevel()

    public fun rustEquals(other: LoggingLevel): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Debug -> 0
        Info -> 1
        Notice -> 2
        Warning -> 3
        Error -> 4
        Critical -> 5
        Alert -> 6
        Emergency -> 7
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

public open class SetLevelRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): SetLevelRequestMethod = SetLevelRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "logging/setLevel".serialize(serializer)

    public companion object {
        public val VALUE: String = "logging/setLevel"

        public fun <D> deserialize(deserializer: D): Result<SetLevelRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<SetLevelRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "logging/setLevel") {
                Result.Ok<SetLevelRequestMethod, Error>(SetLevelRequestMethod())
            } else {
                Result.Err<SetLevelRequestMethod, Error>(Error.custom("expect const string value \"logging/setLevel\""))
            }
        }

        public fun schemaName(): String = "SetLevelRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("logging/setLevel"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Parameters for setting the logging level
 */
public open class SetLevelRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    /**
     * The desired logging level
     */
    public var level: LoggingLevel,
) : RequestParamsMeta {
    public open fun clone(): SetLevelRequestParams = SetLevelRequestParams(meta, level)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [SetLevelRequestParams] instead (SEP-1319 compliance).
 */
public typealias SetLevelRequestParam = SetLevelRequestParams

/**
 * Request to set the logging level
 */
public typealias SetLevelRequest = Request<SetLevelRequestMethod, SetLevelRequestParams>

public open class LoggingMessageNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): LoggingMessageNotificationMethod = LoggingMessageNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/message".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/message"

        public fun <D> deserialize(deserializer: D): Result<LoggingMessageNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<LoggingMessageNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/message") {
                Result.Ok<LoggingMessageNotificationMethod, Error>(LoggingMessageNotificationMethod())
            } else {
                Result.Err<LoggingMessageNotificationMethod, Error>(Error.custom("expect const string value \"notifications/message\""))
            }
        }

        public fun schemaName(): String = "LoggingMessageNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/message"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Parameters for a logging message notification
 */
public open class LoggingMessageNotificationParam(
    /**
     * The severity level of this log message
     */
    public var level: LoggingLevel,
    /**
     * Optional logger name that generated this message
     */
    public var logger: String?,
    /**
     * The actual log data
     */
    public var data: Value,
) {
    public open fun clone(): LoggingMessageNotificationParam = LoggingMessageNotificationParam(level, logger, data)

    public companion object
}

/**
 * Notification containing a log message
 */
public typealias LoggingMessageNotification = Notification<LoggingMessageNotificationMethod, LoggingMessageNotificationParam>

public open class CreateMessageRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): CreateMessageRequestMethod = CreateMessageRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "sampling/createMessage".serialize(serializer)

    public companion object {
        public val VALUE: String = "sampling/createMessage"

        public fun <D> deserialize(deserializer: D): Result<CreateMessageRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CreateMessageRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "sampling/createMessage") {
                Result.Ok<CreateMessageRequestMethod, Error>(CreateMessageRequestMethod())
            } else {
                Result.Err<CreateMessageRequestMethod, Error>(Error.custom("expect const string value \"sampling/createMessage\""))
            }
        }

        public fun schemaName(): String = "CreateMessageRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("sampling/createMessage"))
            return Schema.from(schemaMap)
        }
    }
}

public typealias CreateMessageRequest = Request<CreateMessageRequestMethod, CreateMessageRequestParams>

/**
 * Represents the role of a participant in a conversation or message exchange.
 *
 * Used in sampling and chat contexts to distinguish between different
 * types of message senders in the conversation flow.
 */
public sealed class Role {
    /**
     * A human user or client making a request
     */
    public data object User : Role()
    /**
     * An AI assistant or server providing a response
     */
    public data object Assistant : Role()

    public fun rustEquals(other: Role): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        User -> 0
        Assistant -> 1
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

/**
 * Tool selection mode (SEP-1577).
 */
public sealed class ToolChoiceMode {
    /**
     * Model decides whether to use tools
     */
    public data object Auto : ToolChoiceMode()
    /**
     * Model must use at least one tool
     */
    public data object Required : ToolChoiceMode()
    /**
     * Model must not use tools
     */
    public data object None : ToolChoiceMode()

    public fun rustEquals(other: ToolChoiceMode): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Auto -> 0
        Required -> 1
        None -> 2
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()

    public companion object {
        public fun default(): ToolChoiceMode = ToolChoiceMode.Auto
    }
}

/**
 * Tool choice configuration (SEP-1577).
 */
public open class ToolChoice(
    public var mode: ToolChoiceMode?,
) {
    public open fun clone(): ToolChoice = ToolChoice(mode)

    public companion object {
        public fun auto(): ToolChoice = ToolChoice(mode = ToolChoiceMode.Auto)

        public fun required(): ToolChoice = ToolChoice(mode = ToolChoiceMode.Required)

        public fun none(): ToolChoice = ToolChoice(mode = ToolChoiceMode.None)
    }
}

/**
 * Single or array content wrapper (SEP-1577).
 */
public sealed class SamplingContent<T> {
    public data class Single<T>(public var value: T) : SamplingContent<T>()
    public data class Multiple<T>(public var value: List<T>) : SamplingContent<T>()

    public fun rustEquals(other: SamplingContent<T>): Boolean = this == other

    /**
     * Convert to a Vec regardless of whether it's single or multiple
     */
    public open fun intoVec(): List<T> =
        when (this) {
            is SamplingContent.Single<*> -> {
                val (item) = this as SamplingContent.Single<T>
                mutableListOf(item)
            }
            is SamplingContent.Multiple<*> -> {
                val (items) = this as SamplingContent.Multiple<T>
                items
            }
        }

    /**
     * Check if the content is empty
     */
    public open fun isEmpty(): Boolean =
        when (this) {
            is SamplingContent.Single<*> -> false
            is SamplingContent.Multiple<*> -> {
                val (items) = this as SamplingContent.Multiple<T>
                items.isEmpty()
            }
        }

    /**
     * Get the number of content items
     */
    public open fun len(): Int =
        when (this) {
            is SamplingContent.Single<*> -> 1
            is SamplingContent.Multiple<*> -> {
                val (items) = this as SamplingContent.Multiple<T>
                items.size
            }
        }

    /**
     * Get the first item if present
     */
    public open fun first(): T? =
        when (this) {
            is SamplingContent.Single<*> -> {
                val (item) = this as SamplingContent.Single<T>
                item
            }
            is SamplingContent.Multiple<*> -> {
                val (items) = this as SamplingContent.Multiple<T>
                items.first()
            }
        }

    /**
     * Iterate over all content items
     */
    public open fun iter(): Any {
        val items1: List<T> =
            when (this) {
                is SamplingContent.Single<*> -> {
                    val (item) = this as SamplingContent.Single<T>
                    mutableListOf(item)
                }
                is SamplingContent.Multiple<*> -> {
                    val (items) = this as SamplingContent.Multiple<T>
                    items.iter().toMutableList()
                }
            }
        return ArrayDeque((items1).toList())
    }

    public companion object {
        public fun <T> default(): SamplingContent<T> = SamplingContent.Multiple(mutableListOf())

        public fun <T> from(item: T): SamplingContent<T> = SamplingContent.Single(item)

        public fun <T> from(items: List<T>): SamplingContent<T> = SamplingContent.Multiple(items)
    }
}

/**
 * A message in a sampling conversation, containing a role and content.
 *
 * This represents a single message in a conversation flow, used primarily
 * in LLM sampling requests where the conversation history is important
 * for generating appropriate responses.
 */
public open class SamplingMessage internal constructor(
    /**
     * The role of the message sender (User or Assistant)
     */
    public var role: Role,
    contentCtorArg: SamplingContent<SamplingMessageContent>,
    public var meta: Meta?,
) {
    /**
     * The actual content of the message (text, image, audio, tool use, or tool result)
     */
    public var content: SamplingContent<SamplingMessageContent> = contentCtorArg
        internal set

    public open fun clone(): SamplingMessage = SamplingMessage(role, content, meta)

    public companion object {
        public operator fun invoke(
            role: Role,
            content: SamplingContent<SamplingMessageContent>,
            meta: Meta?,
        ): SamplingMessage = SamplingMessage(
            role = role,
            contentCtorArg = content,
            meta = meta,
        )

        public fun new(role: Role, content: Any): SamplingMessage = SamplingMessage(role = role, content = SamplingContent.Single(content.into()), meta = null)

        public fun newMultiple(role: Role, contents: List<SamplingMessageContent>): SamplingMessage = SamplingMessage(role = role, content = SamplingContent.Multiple(contents), meta = null)

        public fun userText(text: Any): SamplingMessage = SamplingMessage.new(Role.User, SamplingMessageContent.Text(text))

        public fun assistantText(text: Any): SamplingMessage = SamplingMessage.new(Role.Assistant, SamplingMessageContent.Text(text))

        public fun userToolResult(toolUseId: Any, content: List<Content>): SamplingMessage = SamplingMessage.new(Role.User, SamplingMessageContent.ToolResult(toolUseId, content))

        public fun assistantToolUse(id: Any, name: Any, input: JsonObject): SamplingMessage = SamplingMessage.new(Role.Assistant, SamplingMessageContent.ToolUse(id, name, input))
    }
}

/**
 * Content types for sampling messages (SEP-1577).
 */
public sealed class SamplingMessageContent {
    public data class Text(public var value: RawTextContent) : SamplingMessageContent()
    public data class Image(public var value: RawImageContent) : SamplingMessageContent()
    public data class Audio(public var value: RawAudioContent) : SamplingMessageContent()
    /**
     * Assistant only
     */
    public data class ToolUse(public var value: ToolUseContent) : SamplingMessageContent()
    /**
     * User only
     */
    public data class ToolResult(public var value: ToolResultContent) : SamplingMessageContent()

    public fun rustEquals(other: SamplingMessageContent): Boolean = this == other

    /**
     * Get the text content if this is a Text variant
     */
    public open fun asText(): RawTextContent? =
        when (this) {
            is SamplingMessageContent.Text -> {
                val (text) = this as SamplingMessageContent.Text
                text
            }
            else -> null
        }

    /**
     * Get the tool use content if this is a ToolUse variant
     */
    public open fun asToolUse(): ToolUseContent? =
        when (this) {
            is SamplingMessageContent.ToolUse -> {
                val (toolUse) = this as SamplingMessageContent.ToolUse
                toolUse
            }
            else -> null
        }

    /**
     * Get the tool result content if this is a ToolResult variant
     */
    public open fun asToolResult(): ToolResultContent? =
        when (this) {
            is SamplingMessageContent.ToolResult -> {
                val (toolResult) = this as SamplingMessageContent.ToolResult
                toolResult
            }
            else -> null
        }

    public companion object {
        /**
         * Create a text content
         */
        public fun text(text: Any): SamplingMessageContent = SamplingMessageContent.Text(RawTextContent(text = text.into(), meta = null))

        public fun toolUse(id: Any, name: Any, input: JsonObject): SamplingMessageContent = SamplingMessageContent.ToolUse(ToolUseContent.new(id, name, input))

        public fun toolResult(toolUseId: Any, content: List<Content>): SamplingMessageContent = SamplingMessageContent.ToolResult(ToolResultContent.new(toolUseId, content))

        // Conversion from RawTextContent to SamplingMessageContent
        public fun from(text: RawTextContent): SamplingMessageContent = SamplingMessageContent.Text(text)

        // Conversion from String to SamplingMessageContent (as text)
        public fun from(text: String): SamplingMessageContent = SamplingMessageContent.Text(text)

        public fun fromString(text: String): SamplingMessageContent = SamplingMessageContent.Text(text)

        // Backward compatibility: Convert Content to SamplingMessageContent
        // Note: Resource and ResourceLink variants are not supported in sampling messages
        public fun tryFrom(content: Content): Result<SamplingMessageContent, String> =
            when (val matchVal = content.raw) {
                is RawContent.Text -> {
                    val (text) = matchVal
                    Result.Ok<SamplingMessageContent, String>(SamplingMessageContent.Text(text))
                }
                is RawContent.Image -> {
                    val (image) = matchVal
                    Result.Ok<SamplingMessageContent, String>(SamplingMessageContent.Image(image))
                }
                is RawContent.Audio -> {
                    val (audio) = matchVal
                    Result.Ok<SamplingMessageContent, String>(SamplingMessageContent.Audio(audio))
                }
                is RawContent.Resource -> {
                    Result.Err<SamplingMessageContent, String>("Resource content is not supported in sampling messages")
                }
                is RawContent.ResourceLink -> {
                    Result.Err<SamplingMessageContent, String>("ResourceLink content is not supported in sampling messages")
                }
            }
    }
}

// Backward compatibility: Convert Content to SamplingContent<SamplingMessageContent>
public fun tryFromSamplingContentSamplingMessageContent(content: Content): Result<SamplingContent<SamplingMessageContent>, String> {
    return Result.Ok<SamplingContent<SamplingMessageContent>, String>(SamplingContent.Single(when (val tryResult = content.tryInto()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<SamplingContent<SamplingMessageContent>, String>(tryResult.errValue()) }))
}

/**
 * Specifies how much context should be included in sampling requests.
 *
 * This allows clients to control what additional context information
 * should be provided to the LLM when processing sampling requests.
 */
public sealed class ContextInclusion {
    /**
     * Include context from all connected MCP servers
     */
    public data object AllServers : ContextInclusion()
    /**
     * Include no additional context
     */
    public data object None : ContextInclusion()
    /**
     * Include context only from the requesting server
     */
    public data object ThisServer : ContextInclusion()

    public fun rustEquals(other: ContextInclusion): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        AllServers -> 0
        None -> 1
        ThisServer -> 2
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

/**
 * Parameters for creating a message through LLM sampling.
 *
 * This structure contains all the necessary information for a client to
 * generate an LLM response, including conversation history, model preferences,
 * and generation parameters.
 *
 * This implements `TaskAugmentedRequestParamsMeta` as sampling requests can be
 * long-running and may benefit from task-based execution.
 */
public open class CreateMessageRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    /**
     * Task metadata for async task management (SEP-1319)
     */
    public var task: JsonObject?,
    /**
     * The conversation history and current messages
     */
    public var messages: List<SamplingMessage>,
    /**
     * Preferences for model selection and behavior
     */
    public var modelPreferences: ModelPreferences?,
    /**
     * System prompt to guide the model's behavior
     */
    public var systemPrompt: String?,
    /**
     * How much context to include from MCP servers
     */
    public var includeContext: ContextInclusion?,
    /**
     * Temperature for controlling randomness (0.0 to 1.0)
     */
    public var temperature: Float?,
    /**
     * Maximum number of tokens to generate
     */
    public var maxTokens: UInt,
    /**
     * Sequences that should stop generation
     */
    public var stopSequences: List<String>?,
    /**
     * Additional metadata for the request
     */
    public var metadata: Value?,
    /**
     * Tools available for the model to call (SEP-1577)
     */
    public var tools: List<Tool>?,
    /**
     * Tool selection behavior (SEP-1577)
     */
    public var toolChoice: ToolChoice?,
) : RequestParamsMeta, TaskAugmentedRequestParamsMeta {
    public open fun clone(): CreateMessageRequestParams = CreateMessageRequestParams(meta, task, messages, modelPreferences, systemPrompt, includeContext, temperature, maxTokens, stopSequences, metadata, tools, toolChoice)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public override fun task(): JsonObject? = this.task

    public override fun taskMut(): JsonObject? = this.task

    /**
     * Validate the sampling request parameters per SEP-1577 spec requirements.
     *
     * Checks:
     * - ToolUse content is only allowed in assistant messages
     * - ToolResult content is only allowed in user messages
     * - Messages with tool result content MUST NOT contain other content types
     * - Every assistant ToolUse must be balanced with a corresponding user ToolResult
     */
    public open fun validate(): Result<Unit, String> {
        for (msg in this.messages) {
            for (content in msg.content.iter()) {
                // ToolUse only in assistant messages, ToolResult only in user messages
                when {
                    content is SamplingMessageContent.ToolUse && msg.role != Role.Assistant -> {
                        return Result.Err<Unit, String>("ToolUse content is only allowed in assistant messages".into())
                    }
                    content is SamplingMessageContent.ToolResult && msg.role != Role.User -> {
                        return Result.Err<Unit, String>("ToolResult content is only allowed in user messages".into())
                    }
                    else -> {}
                }
            }
            // Tool result messages MUST NOT contain other content types
            val contents: Vec = msg.content.iter().collect()
            val hasToolResult =
                contents.iter().any({ c -> when (c) {
                    is SamplingMessageContent.ToolResult -> true
                    else -> false
                } })
            if (hasToolResult &&
                contents.iter().any({ c -> !when (c) {
                    is SamplingMessageContent.ToolResult -> true
                    else -> false
                } })) {
                return Result.Err<Unit, String>("SamplingMessage with tool result content MUST NOT contain other content types".into())
            }
        }
        // Every assistant ToolUse must be balanced with a user ToolResult
        when (val tryResult = this.validateToolUseResultBalance()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, String>(tryResult.errValue()) }
        return Result.Ok<Unit, String>(Unit)
    }

    public open fun validateToolUseResultBalance(): Result<Unit, String> {
        val pendingToolUseIds: List<String> = mutableListOf()
        for (msg in this.messages) {
            if (msg.role == Role.Assistant) {
                for (content in msg.content.iter()) {
                    if (content is SamplingMessageContent.ToolUse) {
                        val (tu) = content
                        pendingToolUseIds.add(tu.id.clone())
                    }
                }
            } else if (msg.role == Role.User) {
                for (content1 in msg.content.iter()) {
                    if (content1 is SamplingMessageContent.ToolResult) {
                        val (tr) = content1
                        if (!pendingToolUseIds.contains(tr.toolUseId)) {
                            return Result.Err<Unit, String>("ToolResult with toolUseId '${tr.toolUseId}' has no matching ToolUse")
                        }
                        pendingToolUseIds.retain({ id -> id != tr.toolUseId })
                    }
                }
            }
        }
        if (!pendingToolUseIds.isEmpty()) {
            return Result.Err<Unit, String>("ToolUse with id(s) $pendingToolUseIds not balanced with ToolResult")
        }
        return Result.Ok<Unit, String>(Unit)
    }

    public companion object
}

/**
 * Deprecated: Use [CreateMessageRequestParams] instead (SEP-1319 compliance).
 */
public typealias CreateMessageRequestParam = CreateMessageRequestParams

/**
 * Preferences for model selection and behavior in sampling requests.
 *
 * This allows servers to express their preferences for which model to use
 * and how to balance different priorities when the client has multiple
 * model options available.
 */
public open class ModelPreferences(
    /**
     * Specific model names or families to prefer (e.g., "claude", "gpt")
     */
    public var hints: List<ModelHint>?,
    /**
     * Priority for cost optimization (0.0 to 1.0, higher = prefer cheaper models)
     */
    public var costPriority: Float?,
    /**
     * Priority for speed/latency (0.0 to 1.0, higher = prefer faster models)
     */
    public var speedPriority: Float?,
    /**
     * Priority for intelligence/capability (0.0 to 1.0, higher = prefer more capable models)
     */
    public var intelligencePriority: Float?,
) {
    public open fun clone(): ModelPreferences = ModelPreferences(hints, costPriority, speedPriority, intelligencePriority)

    public companion object
}

/**
 * A hint suggesting a preferred model name or family.
 *
 * Model hints are advisory suggestions that help clients choose appropriate
 * models. They can be specific model names or general families like "claude" or "gpt".
 */
public open class ModelHint(
    /**
     * The suggested model name or family identifier
     */
    public var name: String?,
) {
    public open fun clone(): ModelHint = ModelHint(name)

    public companion object
}

// =============================================================================
// COMPLETION AND AUTOCOMPLETE
// =============================================================================

/**
 * Context for completion requests providing previously resolved arguments.
 *
 * This enables context-aware completion where subsequent argument completions
 * can take into account the values of previously resolved arguments.
 */
public open class CompletionContext(
    /**
     * Previously resolved argument values that can inform completion suggestions
     */
    public var arguments: MutableMap<String, String>?,
) {
    public open fun clone(): CompletionContext = CompletionContext(arguments)

    /**
     * Get a specific argument value by name
     */
    public open fun getArgument(name: String): String? {
        return ((this.arguments ?: return null)).get(name)
    }

    /**
     * Check if the context has any arguments
     */
    public open fun hasArguments(): Boolean = this.arguments.isSomeAnd({ args -> !args.isEmpty() })

    /**
     * Get all argument names
     */
    public open fun argumentNames(): Any = ArrayDeque((ArrayDeque(listOfNotNull(this.arguments)).flatMap({ args -> args.keys() })).map({ k -> k }))

    public companion object {
        /**
         * Create a new empty completion context
         */
        public fun new(): CompletionContext = CompletionContext.default()

        /**
         * Create a completion context with the given arguments
         */
        public fun withArguments(arguments: MutableMap<String, String>): CompletionContext = CompletionContext(arguments = arguments)
    }
}

public open class CompleteRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    public var ref: Reference,
    public var argument: ArgumentInfo,
    /**
     * Optional context containing previously resolved argument values
     */
    public var context: CompletionContext?,
) : RequestParamsMeta {
    public open fun clone(): CompleteRequestParams = CompleteRequestParams(meta, ref, argument, context)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [CompleteRequestParams] instead (SEP-1319 compliance).
 */
public typealias CompleteRequestParam = CompleteRequestParams

public typealias CompleteRequest = Request<CompleteRequestMethod, CompleteRequestParams>

public open class CompletionInfo(
    public var values: List<String>,
    public var total: UInt?,
    public var hasMore: Boolean?,
) {
    public open fun clone(): CompletionInfo = CompletionInfo(values, total, hasMore)

    /**
     * Check if this completion response indicates more results are available
     */
    public open fun hasMoreResults(): Boolean = (this.hasMore ?: false)

    /**
     * Get the total number of available completions, if known
     */
    public open fun totalAvailable(): UInt? = this.total

    /**
     * Validate that the completion info complies with MCP specification
     */
    public open fun validate(): Result<Unit, String> {
        if (this.values.size > CompletionInfo.MAX_VALUES) {
            return Result.Err<Unit, String>("Too many completion values: ${this.values.size} (max: ${CompletionInfo.MAX_VALUES})")
        }
        return Result.Ok<Unit, String>(Unit)
    }

    public companion object {
        /**
         * Maximum number of completion values allowed per response according to MCP specification
         */
        public val MAX_VALUES: Int = 100

        /**
         * Create a new CompletionInfo with validation for maximum values
         */
        public fun new(values: List<String>): Result<CompletionInfo, String> {
            if (values.size > CompletionInfo.MAX_VALUES) {
                return Result.Err<CompletionInfo, String>("Too many completion values: ${values.size} (max: ${CompletionInfo.MAX_VALUES})")
            }
            return Result.Ok<CompletionInfo, String>(CompletionInfo(values = values, total = null, hasMore = null))
        }

        /**
         * Create CompletionInfo with all values and no pagination
         */
        public fun withAllValues(values: List<String>): Result<CompletionInfo, String> {
            val completion = when (val tryResult = CompletionInfo.new(values)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CompletionInfo, String>(tryResult.errValue()) }
            return Result.Ok<CompletionInfo, String>(completion.copy(total = completion.values.size.toUInt(), hasMore = false))
        }

        /**
         * Create CompletionInfo with pagination information
         */
        public fun withPagination(values: List<String>, total: UInt?, hasMore: Boolean): Result<CompletionInfo, String> {
            val completion = when (val tryResult = CompletionInfo.new(values)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CompletionInfo, String>(tryResult.errValue()) }
            return Result.Ok<CompletionInfo, String>(completion.copy(total = total, hasMore = hasMore))
        }
    }
}

public open class CompleteResult(
    public var completion: CompletionInfo,
) {
    public open fun clone(): CompleteResult = CompleteResult(completion)

    public companion object
}

public sealed class Reference {
    public data class Resource(public var value: ResourceReference) : Reference()
    public data class Prompt(public var value: PromptReference) : Reference()

    public fun rustEquals(other: Reference): Boolean = this == other

    /**
     * Get the reference type as a string
     */
    public open fun referenceType(): String =
        when (this) {
            is Prompt -> "ref/prompt"
            is Resource -> "ref/resource"
        }

    /**
     * Extract prompt name if this is a prompt reference
     */
    public open fun asPromptName(): String? =
        when (this) {
            is Prompt -> {
                val (promptRef) = this as Prompt
                promptRef.name
            }
            else -> null
        }

    /**
     * Extract resource URI if this is a resource reference
     */
    public open fun asResourceUri(): String? =
        when (this) {
            is Resource -> {
                val (resourceRef) = this as Resource
                resourceRef.uri
            }
            else -> null
        }

    public companion object {
        /**
         * Create a prompt reference
         */
        public fun forPrompt(name: Any): Reference {
            // Not accepting `title` currently as it'll break the API
            // Until further decision, keep it `None`, modify later
            // if required, add `title` to the API
            return Reference.Prompt(PromptReference(name = name.into(), title = null))
        }

        /**
         * Create a resource reference
         */
        public fun forResource(uri: Any): Reference = Reference.Resource(ResourceReference(uri = uri.into()))
    }
}

public open class ResourceReference(
    public var uri: String,
) {
    public open fun clone(): ResourceReference = ResourceReference(uri)

    public companion object
}

public open class PromptReference(
    public var name: String,
    public var title: String?,
) {
    public open fun clone(): PromptReference = PromptReference(name, title)

    public companion object
}

public open class CompleteRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): CompleteRequestMethod = CompleteRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "completion/complete".serialize(serializer)

    public companion object {
        public val VALUE: String = "completion/complete"

        public fun <D> deserialize(deserializer: D): Result<CompleteRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CompleteRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "completion/complete") {
                Result.Ok<CompleteRequestMethod, Error>(CompleteRequestMethod())
            } else {
                Result.Err<CompleteRequestMethod, Error>(Error.custom("expect const string value \"completion/complete\""))
            }
        }

        public fun schemaName(): String = "CompleteRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("completion/complete"))
            return Schema.from(schemaMap)
        }
    }
}

public open class ArgumentInfo(
    public var name: String,
    public var value: String,
) {
    public open fun clone(): ArgumentInfo = ArgumentInfo(name, value)

    public companion object
}

// =============================================================================
// ROOTS AND WORKSPACE MANAGEMENT
// =============================================================================
public open class Root(
    public var uri: String,
    public var name: String?,
) {
    public open fun clone(): Root = Root(uri, name)

    public companion object
}

public open class ListRootsRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ListRootsRequestMethod = ListRootsRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "roots/list".serialize(serializer)

    public companion object {
        public val VALUE: String = "roots/list"

        public fun <D> deserialize(deserializer: D): Result<ListRootsRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListRootsRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "roots/list") {
                Result.Ok<ListRootsRequestMethod, Error>(ListRootsRequestMethod())
            } else {
                Result.Err<ListRootsRequestMethod, Error>(Error.custom("expect const string value \"roots/list\""))
            }
        }

        public fun schemaName(): String = "ListRootsRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("roots/list"))
            return Schema.from(schemaMap)
        }
    }
}

public typealias ListRootsRequest = RequestNoParam<ListRootsRequestMethod>

public open class ListRootsResult(
    public var roots: List<Root>,
) {
    public open fun clone(): ListRootsResult = ListRootsResult(roots)

    public companion object
}

public open class RootsListChangedNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): RootsListChangedNotificationMethod = RootsListChangedNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/roots/list_changed".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/roots/list_changed"

        public fun <D> deserialize(deserializer: D): Result<RootsListChangedNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RootsListChangedNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/roots/list_changed") {
                Result.Ok<RootsListChangedNotificationMethod, Error>(RootsListChangedNotificationMethod())
            } else {
                Result.Err<RootsListChangedNotificationMethod, Error>(Error.custom("expect const string value \"notifications/roots/list_changed\""))
            }
        }

        public fun schemaName(): String = "RootsListChangedNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/roots/list_changed"))
            return Schema.from(schemaMap)
        }
    }
}

public typealias RootsListChangedNotification = NotificationNoParam<RootsListChangedNotificationMethod>

public open class ElicitationCreateRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ElicitationCreateRequestMethod = ElicitationCreateRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "elicitation/create".serialize(serializer)

    public companion object {
        public val VALUE: String = "elicitation/create"

        public fun <D> deserialize(deserializer: D): Result<ElicitationCreateRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ElicitationCreateRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "elicitation/create") {
                Result.Ok<ElicitationCreateRequestMethod, Error>(ElicitationCreateRequestMethod())
            } else {
                Result.Err<ElicitationCreateRequestMethod, Error>(Error.custom("expect const string value \"elicitation/create\""))
            }
        }

        public fun schemaName(): String = "ElicitationCreateRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("elicitation/create"))
            return Schema.from(schemaMap)
        }
    }
}

public open class ElicitationResponseNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ElicitationResponseNotificationMethod = ElicitationResponseNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/elicitation/response".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/elicitation/response"

        public fun <D> deserialize(deserializer: D): Result<ElicitationResponseNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ElicitationResponseNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/elicitation/response") {
                Result.Ok<ElicitationResponseNotificationMethod, Error>(ElicitationResponseNotificationMethod())
            } else {
                Result.Err<ElicitationResponseNotificationMethod, Error>(Error.custom("expect const string value \"notifications/elicitation/response\""))
            }
        }

        public fun schemaName(): String = "ElicitationResponseNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/elicitation/response"))
            return Schema.from(schemaMap)
        }
    }
}

public open class ElicitationCompletionNotificationMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ElicitationCompletionNotificationMethod = ElicitationCompletionNotificationMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "notifications/elicitation/complete".serialize(serializer)

    public companion object {
        public val VALUE: String = "notifications/elicitation/complete"

        public fun <D> deserialize(deserializer: D): Result<ElicitationCompletionNotificationMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ElicitationCompletionNotificationMethod, Error>(tryResult.errValue()) }
            return if (s == "notifications/elicitation/complete") {
                Result.Ok<ElicitationCompletionNotificationMethod, Error>(ElicitationCompletionNotificationMethod())
            } else {
                Result.Err<ElicitationCompletionNotificationMethod, Error>(Error.custom("expect const string value \"notifications/elicitation/complete\""))
            }
        }

        public fun schemaName(): String = "ElicitationCompletionNotificationMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("notifications/elicitation/complete"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Represents the possible actions a user can take in response to an elicitation request.
 *
 * When a server requests user input through elicitation, the user can:
 * - Accept: Provide the requested information and continue
 * - Decline: Refuse to provide the information but continue the operation
 * - Cancel: Stop the entire operation
 */
public sealed class ElicitationAction {
    /**
     * User accepts the request and provides the requested information
     */
    public data object Accept : ElicitationAction()
    /**
     * User declines to provide the information but allows the operation to continue
     */
    public data object Decline : ElicitationAction()
    /**
     * User cancels the entire operation
     */
    public data object Cancel : ElicitationAction()

    public fun rustEquals(other: ElicitationAction): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Accept -> 0
        Decline -> 1
        Cancel -> 2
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

/**
 * Helper enum for deserializing CreateElicitationRequestParam with backward compatibility.
 * When mode is missing, it defaults to FormElicitationParam.
 */
public sealed class CreateElicitationRequestParamDeserializeHelper {
    public data class FormElicitationParam(public var meta: Meta?, public var message: String, public var requestedSchema: ElicitationSchema) : CreateElicitationRequestParamDeserializeHelper()
    public data class UrlElicitationParam(public var meta: Meta?, public var message: String, public var url: String, public var elicitationId: String) : CreateElicitationRequestParamDeserializeHelper()
    public data class FormElicitationParamBackwardsCompat(public var meta: Meta?, public var message: String, public var requestedSchema: ElicitationSchema) : CreateElicitationRequestParamDeserializeHelper()

    public fun rustEquals(other: CreateElicitationRequestParamDeserializeHelper): Boolean = this == other
}

/**
 * Parameters for creating an elicitation request to gather user input.
 *
 * This structure contains everything needed to request interactive input from a user:
 * - A human-readable message explaining what information is needed
 * - A type-safe schema defining the expected structure of the response
 *
 * # Example
 * 1. Form-based elicitation request
 * ```kotlin
 * import rmcp.model.*
 *
 * val params = CreateElicitationRequestParams.FormElicitationParams(meta = null, message = "Please provide your email".toString(), requestedSchema = ElicitationSchema.builder().requiredEmail("email").build().unwrap())
 * ```
 * 2. URL-based elicitation request
 * ```kotlin
 * import rmcp.model.*
 *
 * val params = CreateElicitationRequestParams.UrlElicitationParams(meta = null, message = "Please provide your feedback at the following URL".toString(), url = "https://example.com/feedback".toString(), elicitationId = "unique-id-123".toString())
 * ```
 */
public sealed class CreateElicitationRequestParams : RequestParamsMeta {
    public data class FormElicitationParams(public var meta: Meta?, public var message: String, public var requestedSchema: ElicitationSchema) : CreateElicitationRequestParams()
    public data class UrlElicitationParams(public var meta: Meta?, public var message: String, public var url: String, public var elicitationId: String) : CreateElicitationRequestParams()

    public fun rustEquals(other: CreateElicitationRequestParams): Boolean = this == other

    public override fun meta(): Meta? =
        when (this) {
            is CreateElicitationRequestParams.FormElicitationParams -> {
                val meta = (this as CreateElicitationRequestParams.FormElicitationParams).meta
                meta.asRef()
            }
            is CreateElicitationRequestParams.UrlElicitationParams -> {
                val meta1 = (this as CreateElicitationRequestParams.UrlElicitationParams).meta
                meta1.asRef()
            }
        }

    public override fun metaMut(): Meta? =
        when (this) {
            is CreateElicitationRequestParams.FormElicitationParams -> {
                val meta = (this as CreateElicitationRequestParams.FormElicitationParams).meta
                meta
            }
            is CreateElicitationRequestParams.UrlElicitationParams -> {
                val meta1 = (this as CreateElicitationRequestParams.UrlElicitationParams).meta
                meta1
            }
        }

    public companion object {
        public fun tryFrom(value: CreateElicitationRequestParamDeserializeHelper): Result<CreateElicitationRequestParams, Error> =
            when (value) {
                is CreateElicitationRequestParamDeserializeHelper.FormElicitationParam -> {
                    val meta = value.meta
                    val message = value.message
                    val requestedSchema = value.requestedSchema
                    Result.Ok<CreateElicitationRequestParams, Error>(CreateElicitationRequestParams.FormElicitationParams(meta = meta, message = message, requestedSchema = requestedSchema))
                }
                is CreateElicitationRequestParamDeserializeHelper.FormElicitationParamBackwardsCompat -> {
                    val meta1 = value.meta
                    val message1 = value.message
                    val requestedSchema1 = value.requestedSchema
                    Result.Ok<CreateElicitationRequestParams, Error>(CreateElicitationRequestParams.FormElicitationParams(meta = meta1, message = message1, requestedSchema = requestedSchema1))
                }
                is CreateElicitationRequestParamDeserializeHelper.UrlElicitationParam -> {
                    val meta2 = value.meta
                    val message2 = value.message
                    val url = value.url
                    val elicitationId = value.elicitationId
                    Result.Ok<CreateElicitationRequestParams, Error>(CreateElicitationRequestParams.UrlElicitationParams(meta = meta2, message = message2, url = url, elicitationId = elicitationId))
                }
            }
    }
}

/**
 * Deprecated: Use [CreateElicitationRequestParams] instead (SEP-1319 compliance).
 */
public typealias CreateElicitationRequestParam = CreateElicitationRequestParams

/**
 * The result returned by a client in response to an elicitation request.
 *
 * Contains the user's decision (accept/decline/cancel) and optionally their input data
 * if they chose to accept the request.
 */
public open class CreateElicitationResult(
    /**
     * The user's decision on how to handle the elicitation request
     */
    public var action: ElicitationAction,
    /**
     * The actual data provided by the user, if they accepted the request.
     * Must conform to the JSON schema specified in the original request.
     * Only present when action is Accept.
     */
    public var content: Value?,
) {
    public open fun clone(): CreateElicitationResult = CreateElicitationResult(action, content)

    public companion object
}

/**
 * Request type for creating an elicitation to gather user input
 */
public typealias CreateElicitationRequest = Request<ElicitationCreateRequestMethod, CreateElicitationRequestParams>

/**
 * Notification parameters for an url elicitation completion notification.
 */
public open class ElicitationResponseNotificationParam(
    public var elicitationId: String,
) {
    public open fun clone(): ElicitationResponseNotificationParam = ElicitationResponseNotificationParam(elicitationId)

    public companion object
}

/**
 * Notification sent when an url elicitation process is completed.
 */
public typealias ElicitationCompletionNotification = Notification<ElicitationCompletionNotificationMethod, ElicitationResponseNotificationParam>

// =============================================================================
// TOOL EXECUTION RESULTS
// =============================================================================

/**
 * The result of a tool call operation.
 *
 * Contains the content returned by the tool execution and an optional
 * flag indicating whether the operation resulted in an error.
 */
public open class CallToolResult(
    /**
     * The content returned by the tool (text, images, etc.)
     */
    public var content: List<Content>,
    /**
     * An optional JSON object that represents the structured result of the tool call
     */
    public var structuredContent: Value?,
    /**
     * Whether this result represents an error condition
     */
    public var isError: Boolean?,
    /**
     * Optional protocol-level metadata for this result
     */
    public var meta: Meta?,
) : Deserialize {
    public open fun clone(): CallToolResult = CallToolResult(content, structuredContent, isError, meta)

    /**
     * Convert the `structuredContent` part of response into a certain type.
     *
     * # About json schema validation
     * Since rust is a strong type language, we don't need to do json schema validation here.
     *
     * But if you do have to validate the response data, you can use [`jsonschema`](https://crates.io/crates/jsonschema) crate.
     */
    public open fun <T> intoTyped(): Result<T, Error> where T : DeserializeOwned {
        val rawText =
            run {
                val matchVal = Pair(this.structuredContent, this.content.first())
                when {
                    matchVal.first != null -> {
                        val value = matchVal.first
                        return fromValue(value)
                    }
                    matchVal.first == null && matchVal.second != null -> {
                        val contents = matchVal.second
                        when (val matchVal1 = contents.asText()) {
                            null -> {
                                null
                            }
                            else -> {
                                val text = matchVal1
                                val text1 = text.text
                                text1
                            }
                        }
                    }
                    else -> null
                }
            }
        if (rawText != null) {
            val text2 = rawText
            return fromStr(text2)
        }
        return fromValue(Value.Null)
    }

    public companion object {
        /**
         * Create a successful tool result with unstructured content
         */
        public fun success(content: List<Content>): CallToolResult = CallToolResult(content = content, structuredContent = null, isError = false, meta = null)

        /**
         * Create an error tool result with unstructured content
         */
        public fun error(content: List<Content>): CallToolResult = CallToolResult(content = content, structuredContent = null, isError = true, meta = null)

        /**
         * Create a successful tool result with structured content
         *
         * # Example
         *
         * ```rust,ignore
         * use rmcp.model.CallToolResult;
         * use serdeJson.json;
         *
         * let result = CallToolResult.structured(json({
         *     "temperature": 22.5,
         *     "humidity": 65,
         *     "description": "Partly cloudy"
         * }));
         * ```
         */
        public fun structured(value: Value): CallToolResult = CallToolResult(content = mutableListOf(Content.text(value.toString())), structuredContent = value, isError = false, meta = null)

        /**
         * Create an error tool result with structured content
         *
         * # Example
         *
         * ```rust,ignore
         * use rmcp.model.CallToolResult;
         * use serdeJson.json;
         *
         * let result = CallToolResult.structuredError(json({
         *     "errorCode": "INVALID_INPUT",
         *     "message": "Temperature value out of range",
         *     "details": {
         *         "min": -50,
         *         "max": 50,
         *         "provided": 100
         *     }
         * }));
         * ```
         */
        public fun structuredError(value: Value): CallToolResult = CallToolResult(content = mutableListOf(Content.text(value.toString())), structuredContent = value, isError = true, meta = null)

        // Custom deserialize implementation to validate mutual exclusivity
        public fun <D> deserialize(deserializer: D): Result<CallToolResult, Error> where D : Deserializer {
            open class CallToolResultHelper(
                public var content: List<Content>?,
                public var structuredContent: Value?,
                public var isError: Boolean?,
                /**
                 * Accept `_meta` during deserialization
                 */
                public var meta: Meta?,
            )
            val helper = when (val tryResult = CallToolResultHelper.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CallToolResult, Error>(tryResult.errValue()) }
            val result = CallToolResult(content = helper.content.unwrapOrDefault(), structuredContent = helper.structuredContent, isError = helper.isError, meta = helper.meta)
            // Validate mutual exclusivity
            if (result.content.isEmpty() && result.structuredContent == null) {
                return Result.Err<CallToolResult, Error>(Error.custom("CallToolResult must have either content or structured_content"))
            }
            return Result.Ok<CallToolResult, Error>(result)
        }
    }
}

public open class ListToolsRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ListToolsRequestMethod = ListToolsRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "tools/list".serialize(serializer)

    public companion object {
        public val VALUE: String = "tools/list"

        public fun <D> deserialize(deserializer: D): Result<ListToolsRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListToolsRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "tools/list") {
                Result.Ok<ListToolsRequestMethod, Error>(ListToolsRequestMethod())
            } else {
                Result.Err<ListToolsRequestMethod, Error>(Error.custom("expect const string value \"tools/list\""))
            }
        }

        public fun schemaName(): String = "ListToolsRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("tools/list"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Request to list all available tools from a server
 */
public typealias ListToolsRequest = RequestOptionalParam<ListToolsRequestMethod, PaginatedRequestParams>

public open class ListToolsResult(
    public var meta: Meta?,
    public var nextCursor: Cursor?,
    public var tools: List<Tool>,
) {
    public open fun clone(): ListToolsResult = ListToolsResult(meta, nextCursor, tools)

    public companion object {
        public fun withAllItems(items: List<Tool>): ListToolsResult = ListToolsResult(meta = null, nextCursor = null, tools = items)
    }
}

public open class CallToolRequestMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): CallToolRequestMethod = CallToolRequestMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "tools/call".serialize(serializer)

    public companion object {
        public val VALUE: String = "tools/call"

        public fun <D> deserialize(deserializer: D): Result<CallToolRequestMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CallToolRequestMethod, Error>(tryResult.errValue()) }
            return if (s == "tools/call") {
                Result.Ok<CallToolRequestMethod, Error>(CallToolRequestMethod())
            } else {
                Result.Err<CallToolRequestMethod, Error>(Error.custom("expect const string value \"tools/call\""))
            }
        }

        public fun schemaName(): String = "CallToolRequestMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("tools/call"))
            return Schema.from(schemaMap)
        }
    }
}

/**
 * Parameters for calling a tool provided by an MCP server.
 *
 * Contains the tool name and optional arguments needed to execute
 * the tool operation.
 *
 * This implements `TaskAugmentedRequestParamsMeta` as tool calls can be
 * long-running and may benefit from task-based execution.
 */
public open class CallToolRequestParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    /**
     * The name of the tool to call
     */
    public var name: String,
    /**
     * Arguments to pass to the tool (must match the tool's input schema)
     */
    public var arguments: JsonObject?,
    /**
     * Task metadata for async task management (SEP-1319)
     */
    public var task: JsonObject?,
) : RequestParamsMeta, TaskAugmentedRequestParamsMeta {
    public open fun clone(): CallToolRequestParams = CallToolRequestParams(meta, name, arguments, task)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public override fun task(): JsonObject? = this.task

    public override fun taskMut(): JsonObject? = this.task

    public companion object
}

/**
 * Deprecated: Use [CallToolRequestParams] instead (SEP-1319 compliance).
 */
public typealias CallToolRequestParam = CallToolRequestParams

/**
 * Request to call a specific tool
 */
public typealias CallToolRequest = Request<CallToolRequestMethod, CallToolRequestParams>

/**
 * Result of sampling/createMessage (SEP-1577).
 * The result of a sampling/createMessage request containing the generated response.
 *
 * This structure contains the generated message along with metadata about
 * how the generation was performed and why it stopped.
 */
public open class CreateMessageResult(
    /**
     * The identifier of the model that generated the response
     */
    public var model: String,
    /**
     * The reason why generation stopped (e.g., "endTurn", "maxTokens")
     */
    public var stopReason: String?,
    /**
     * The generated message with role and content
     */
    public var message: SamplingMessage,
) {
    public open fun clone(): CreateMessageResult = CreateMessageResult(model, stopReason, message)

    /**
     * Validate the result per SEP-1577: role must be "assistant".
     */
    public open fun validate(): Result<Unit, String> {
        if (this.message.role != Role.Assistant) {
            return Result.Err<Unit, String>("CreateMessageResult role must be 'assistant'".into())
        }
        return Result.Ok<Unit, String>(Unit)
    }

    public companion object {
        public val STOP_REASON_END_TURN: String = "endTurn"

        public val STOP_REASON_END_SEQUENCE: String = "stopSequence"

        public val STOP_REASON_END_MAX_TOKEN: String = "maxTokens"

        public val STOP_REASON_TOOL_USE: String = "toolUse"
    }
}

public open class GetPromptResult(
    public var description: String?,
    public var messages: List<PromptMessage>,
) {
    public open fun clone(): GetPromptResult = GetPromptResult(description, messages)

    public companion object
}

public open class GetTaskInfoMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): GetTaskInfoMethod = GetTaskInfoMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "tasks/get".serialize(serializer)

    public companion object {
        public val VALUE: String = "tasks/get"

        public fun <D> deserialize(deserializer: D): Result<GetTaskInfoMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<GetTaskInfoMethod, Error>(tryResult.errValue()) }
            return if (s == "tasks/get") {
                Result.Ok<GetTaskInfoMethod, Error>(GetTaskInfoMethod())
            } else {
                Result.Err<GetTaskInfoMethod, Error>(Error.custom("expect const string value \"tasks/get\""))
            }
        }

        public fun schemaName(): String = "GetTaskInfoMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("tasks/get"))
            return Schema.from(schemaMap)
        }
    }
}

public typealias GetTaskInfoRequest = Request<GetTaskInfoMethod, GetTaskInfoParams>

public open class GetTaskInfoParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    public var taskId: String,
) : RequestParamsMeta {
    public open fun clone(): GetTaskInfoParams = GetTaskInfoParams(meta, taskId)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [GetTaskInfoParams] instead (SEP-1319 compliance).
 */
public typealias GetTaskInfoParam = GetTaskInfoParams

public open class ListTasksMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): ListTasksMethod = ListTasksMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "tasks/list".serialize(serializer)

    public companion object {
        public val VALUE: String = "tasks/list"

        public fun <D> deserialize(deserializer: D): Result<ListTasksMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ListTasksMethod, Error>(tryResult.errValue()) }
            return if (s == "tasks/list") {
                Result.Ok<ListTasksMethod, Error>(ListTasksMethod())
            } else {
                Result.Err<ListTasksMethod, Error>(Error.custom("expect const string value \"tasks/list\""))
            }
        }

        public fun schemaName(): String = "ListTasksMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("tasks/list"))
            return Schema.from(schemaMap)
        }
    }
}

public typealias ListTasksRequest = RequestOptionalParam<ListTasksMethod, PaginatedRequestParams>

public open class GetTaskResultMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): GetTaskResultMethod = GetTaskResultMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "tasks/result".serialize(serializer)

    public companion object {
        public val VALUE: String = "tasks/result"

        public fun <D> deserialize(deserializer: D): Result<GetTaskResultMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<GetTaskResultMethod, Error>(tryResult.errValue()) }
            return if (s == "tasks/result") {
                Result.Ok<GetTaskResultMethod, Error>(GetTaskResultMethod())
            } else {
                Result.Err<GetTaskResultMethod, Error>(Error.custom("expect const string value \"tasks/result\""))
            }
        }

        public fun schemaName(): String = "GetTaskResultMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("tasks/result"))
            return Schema.from(schemaMap)
        }
    }
}

public typealias GetTaskResultRequest = Request<GetTaskResultMethod, GetTaskResultParams>

public open class GetTaskResultParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    public var taskId: String,
) : RequestParamsMeta {
    public open fun clone(): GetTaskResultParams = GetTaskResultParams(meta, taskId)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [GetTaskResultParams] instead (SEP-1319 compliance).
 */
public typealias GetTaskResultParam = GetTaskResultParams

public open class CancelTaskMethod : ConstString, Serialize, Deserialize, JsonSchema {
    public open fun clone(): CancelTaskMethod = CancelTaskMethod()

    public open fun <S> serialize(serializer: S): Result<Ok, Error> where S : Serializer = "tasks/cancel".serialize(serializer)

    public companion object {
        public val VALUE: String = "tasks/cancel"

        public fun <D> deserialize(deserializer: D): Result<CancelTaskMethod, Error> where D : Deserializer {
            val s: String = when (val tryResult = Deserialize.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CancelTaskMethod, Error>(tryResult.errValue()) }
            return if (s == "tasks/cancel") {
                Result.Ok<CancelTaskMethod, Error>(CancelTaskMethod())
            } else {
                Result.Err<CancelTaskMethod, Error>(Error.custom("expect const string value \"tasks/cancel\""))
            }
        }

        public fun schemaName(): String = "CancelTaskMethod"

        public fun jsonSchema(arg0: SchemaGenerator): Schema {
            val schemaMap = Map.new()
            schemaMap.insert("type".toString(), json("string"))
            schemaMap.insert("format".toString(), json("const"))
            schemaMap.insert("const".toString(), json("tasks/cancel"))
            return Schema.from(schemaMap)
        }
    }
}

public typealias CancelTaskRequest = Request<CancelTaskMethod, CancelTaskParams>

public open class CancelTaskParams(
    /**
     * Protocol-level metadata for this request (SEP-1319)
     */
    public var meta: Meta?,
    public var taskId: String,
) : RequestParamsMeta {
    public open fun clone(): CancelTaskParams = CancelTaskParams(meta, taskId)

    public override fun meta(): Meta? = this.meta

    public override fun metaMut(): Meta? = this.meta

    public companion object
}

/**
 * Deprecated: Use [CancelTaskParams] instead (SEP-1319 compliance).
 */
public typealias CancelTaskParam = CancelTaskParams

public open class GetTaskInfoResult(
    public var task: Task?,
) {
    public open fun clone(): GetTaskInfoResult = GetTaskInfoResult(task)

    public companion object
}

public open class ListTasksResult(
    public var tasks: List<Task>,
    public var nextCursor: String?,
    public var total: ULong?,
) {
    public open fun clone(): ListTasksResult = ListTasksResult(tasks, nextCursor, total)

    public companion object
}

public sealed class ClientRequest {
    public data class PingRequest(public var value: io.github.kotlinmania.rmcp.model.PingRequest) : ClientRequest()
    public data class InitializeRequest(public var value: io.github.kotlinmania.rmcp.model.InitializeRequest) : ClientRequest()
    public data class CompleteRequest(public var value: io.github.kotlinmania.rmcp.model.CompleteRequest) : ClientRequest()
    public data class SetLevelRequest(public var value: io.github.kotlinmania.rmcp.model.SetLevelRequest) : ClientRequest()
    public data class GetPromptRequest(public var value: io.github.kotlinmania.rmcp.model.GetPromptRequest) : ClientRequest()
    public data class ListPromptsRequest(public var value: io.github.kotlinmania.rmcp.model.ListPromptsRequest) : ClientRequest()
    public data class ListResourcesRequest(public var value: io.github.kotlinmania.rmcp.model.ListResourcesRequest) : ClientRequest()
    public data class ListResourceTemplatesRequest(public var value: io.github.kotlinmania.rmcp.model.ListResourceTemplatesRequest) : ClientRequest()
    public data class ReadResourceRequest(public var value: io.github.kotlinmania.rmcp.model.ReadResourceRequest) : ClientRequest()
    public data class SubscribeRequest(public var value: io.github.kotlinmania.rmcp.model.SubscribeRequest) : ClientRequest()
    public data class UnsubscribeRequest(public var value: io.github.kotlinmania.rmcp.model.UnsubscribeRequest) : ClientRequest()
    public data class CallToolRequest(public var value: io.github.kotlinmania.rmcp.model.CallToolRequest) : ClientRequest()
    public data class ListToolsRequest(public var value: io.github.kotlinmania.rmcp.model.ListToolsRequest) : ClientRequest()
    public data class GetTaskInfoRequest(public var value: io.github.kotlinmania.rmcp.model.GetTaskInfoRequest) : ClientRequest()
    public data class ListTasksRequest(public var value: io.github.kotlinmania.rmcp.model.ListTasksRequest) : ClientRequest()
    public data class GetTaskResultRequest(public var value: io.github.kotlinmania.rmcp.model.GetTaskResultRequest) : ClientRequest()
    public data class CancelTaskRequest(public var value: io.github.kotlinmania.rmcp.model.CancelTaskRequest) : ClientRequest()
    public data class CustomRequest(public var value: io.github.kotlinmania.rmcp.model.CustomRequest) : ClientRequest()

    public open fun method(): String =
        when (this) {
            is ClientRequest.PingRequest -> {
                val (r) = this as ClientRequest.PingRequest
                r.method.asStr()
            }
            is ClientRequest.InitializeRequest -> {
                val (r1) = this as ClientRequest.InitializeRequest
                r1.method.asStr()
            }
            is ClientRequest.CompleteRequest -> {
                val (r2) = this as ClientRequest.CompleteRequest
                r2.method.asStr()
            }
            is ClientRequest.SetLevelRequest -> {
                val (r3) = this as ClientRequest.SetLevelRequest
                r3.method.asStr()
            }
            is ClientRequest.GetPromptRequest -> {
                val (r4) = this as ClientRequest.GetPromptRequest
                r4.method.asStr()
            }
            is ClientRequest.ListPromptsRequest -> {
                val (r5) = this as ClientRequest.ListPromptsRequest
                r5.method.asStr()
            }
            is ClientRequest.ListResourcesRequest -> {
                val (r6) = this as ClientRequest.ListResourcesRequest
                r6.method.asStr()
            }
            is ClientRequest.ListResourceTemplatesRequest -> {
                val (r7) = this as ClientRequest.ListResourceTemplatesRequest
                r7.method.asStr()
            }
            is ClientRequest.ReadResourceRequest -> {
                val (r8) = this as ClientRequest.ReadResourceRequest
                r8.method.asStr()
            }
            is ClientRequest.SubscribeRequest -> {
                val (r9) = this as ClientRequest.SubscribeRequest
                r9.method.asStr()
            }
            is ClientRequest.UnsubscribeRequest -> {
                val (r10) = this as ClientRequest.UnsubscribeRequest
                r10.method.asStr()
            }
            is ClientRequest.CallToolRequest -> {
                val (r11) = this as ClientRequest.CallToolRequest
                r11.method.asStr()
            }
            is ClientRequest.ListToolsRequest -> {
                val (r12) = this as ClientRequest.ListToolsRequest
                r12.method.asStr()
            }
            is ClientRequest.GetTaskInfoRequest -> {
                val (r13) = this as ClientRequest.GetTaskInfoRequest
                r13.method.asStr()
            }
            is ClientRequest.ListTasksRequest -> {
                val (r14) = this as ClientRequest.ListTasksRequest
                r14.method.asStr()
            }
            is ClientRequest.GetTaskResultRequest -> {
                val (r15) = this as ClientRequest.GetTaskResultRequest
                r15.method.asStr()
            }
            is ClientRequest.CancelTaskRequest -> {
                val (r16) = this as ClientRequest.CancelTaskRequest
                r16.method.asStr()
            }
            is ClientRequest.CustomRequest -> {
                val (r17) = this as ClientRequest.CustomRequest
                r17.method
            }
        }

    public companion object {
        public fun from(value: io.github.kotlinmania.rmcp.model.PingRequest): ClientRequest = ClientRequest.PingRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.InitializeRequest): ClientRequest = ClientRequest.InitializeRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CompleteRequest): ClientRequest = ClientRequest.CompleteRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.SetLevelRequest): ClientRequest = ClientRequest.SetLevelRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.GetPromptRequest): ClientRequest = ClientRequest.GetPromptRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListPromptsRequest): ClientRequest = ClientRequest.ListPromptsRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListResourcesRequest): ClientRequest = ClientRequest.ListResourcesRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListResourceTemplatesRequest): ClientRequest = ClientRequest.ListResourceTemplatesRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ReadResourceRequest): ClientRequest = ClientRequest.ReadResourceRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.SubscribeRequest): ClientRequest = ClientRequest.SubscribeRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.UnsubscribeRequest): ClientRequest = ClientRequest.UnsubscribeRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CallToolRequest): ClientRequest = ClientRequest.CallToolRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListToolsRequest): ClientRequest = ClientRequest.ListToolsRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.GetTaskInfoRequest): ClientRequest = ClientRequest.GetTaskInfoRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListTasksRequest): ClientRequest = ClientRequest.ListTasksRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.GetTaskResultRequest): ClientRequest = ClientRequest.GetTaskResultRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CancelTaskRequest): ClientRequest = ClientRequest.CancelTaskRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CustomRequest): ClientRequest = ClientRequest.CustomRequest(value)
    }
}

public sealed class ClientNotification {
    public data class CancelledNotification(public var value: io.github.kotlinmania.rmcp.model.CancelledNotification) : ClientNotification()
    public data class ProgressNotification(public var value: io.github.kotlinmania.rmcp.model.ProgressNotification) : ClientNotification()
    public data class InitializedNotification(public var value: io.github.kotlinmania.rmcp.model.InitializedNotification) : ClientNotification()
    public data class RootsListChangedNotification(public var value: io.github.kotlinmania.rmcp.model.RootsListChangedNotification) : ClientNotification()
    public data class CustomNotification(public var value: io.github.kotlinmania.rmcp.model.CustomNotification) : ClientNotification()

    public open fun tryInto(): Result<io.github.kotlinmania.rmcp.model.CancelledNotification, ClientNotification> =
        if (this is ClientNotification.CancelledNotification) {
            val (t) = this
            Result.Ok<io.github.kotlinmania.rmcp.model.CancelledNotification, ClientNotification>(t)
        } else {
            Result.Err<io.github.kotlinmania.rmcp.model.CancelledNotification, ClientNotification>(this)
        }

    public companion object {
        public fun from(value: io.github.kotlinmania.rmcp.model.CancelledNotification): ClientNotification = ClientNotification.CancelledNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ProgressNotification): ClientNotification = ClientNotification.ProgressNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.InitializedNotification): ClientNotification = ClientNotification.InitializedNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.RootsListChangedNotification): ClientNotification = ClientNotification.RootsListChangedNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CustomNotification): ClientNotification = ClientNotification.CustomNotification(value)
    }
}

public sealed class ClientResult {
    public data class CreateMessageResult(public var value: io.github.kotlinmania.rmcp.model.CreateMessageResult) : ClientResult()
    public data class ListRootsResult(public var value: io.github.kotlinmania.rmcp.model.ListRootsResult) : ClientResult()
    public data class CreateElicitationResult(public var value: io.github.kotlinmania.rmcp.model.CreateElicitationResult) : ClientResult()
    public data class EmptyResult(public var value: io.github.kotlinmania.rmcp.model.EmptyResult) : ClientResult()
    public data class CustomResult(public var value: io.github.kotlinmania.rmcp.model.CustomResult) : ClientResult()

    public companion object {
        public fun from(value: io.github.kotlinmania.rmcp.model.CreateMessageResult): ClientResult = ClientResult.CreateMessageResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListRootsResult): ClientResult = ClientResult.ListRootsResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CreateElicitationResult): ClientResult = ClientResult.CreateElicitationResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.EmptyResult): ClientResult = ClientResult.EmptyResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CustomResult): ClientResult = ClientResult.CustomResult(value)

        public fun empty(arg0: Unit): ClientResult = ClientResult.EmptyResult(EmptyResult())
    }
}

public typealias ClientJsonRpcMessage = JsonRpcMessage<ClientRequest, ClientResult, ClientNotification>

public sealed class ServerRequest {
    public data class PingRequest(public var value: io.github.kotlinmania.rmcp.model.PingRequest) : ServerRequest()
    public data class CreateMessageRequest(public var value: io.github.kotlinmania.rmcp.model.CreateMessageRequest) : ServerRequest()
    public data class ListRootsRequest(public var value: io.github.kotlinmania.rmcp.model.ListRootsRequest) : ServerRequest()
    public data class CreateElicitationRequest(public var value: io.github.kotlinmania.rmcp.model.CreateElicitationRequest) : ServerRequest()
    public data class CustomRequest(public var value: io.github.kotlinmania.rmcp.model.CustomRequest) : ServerRequest()

    public companion object {
        public fun from(value: io.github.kotlinmania.rmcp.model.PingRequest): ServerRequest = ServerRequest.PingRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CreateMessageRequest): ServerRequest = ServerRequest.CreateMessageRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListRootsRequest): ServerRequest = ServerRequest.ListRootsRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CreateElicitationRequest): ServerRequest = ServerRequest.CreateElicitationRequest(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CustomRequest): ServerRequest = ServerRequest.CustomRequest(value)
    }
}

public sealed class ServerNotification {
    public data class CancelledNotification(public var value: io.github.kotlinmania.rmcp.model.CancelledNotification) : ServerNotification()
    public data class ProgressNotification(public var value: io.github.kotlinmania.rmcp.model.ProgressNotification) : ServerNotification()
    public data class LoggingMessageNotification(public var value: io.github.kotlinmania.rmcp.model.LoggingMessageNotification) : ServerNotification()
    public data class ResourceUpdatedNotification(public var value: io.github.kotlinmania.rmcp.model.ResourceUpdatedNotification) : ServerNotification()
    public data class ResourceListChangedNotification(public var value: io.github.kotlinmania.rmcp.model.ResourceListChangedNotification) : ServerNotification()
    public data class ToolListChangedNotification(public var value: io.github.kotlinmania.rmcp.model.ToolListChangedNotification) : ServerNotification()
    public data class PromptListChangedNotification(public var value: io.github.kotlinmania.rmcp.model.PromptListChangedNotification) : ServerNotification()
    public data class ElicitationCompletionNotification(public var value: io.github.kotlinmania.rmcp.model.ElicitationCompletionNotification) : ServerNotification()
    public data class CustomNotification(public var value: io.github.kotlinmania.rmcp.model.CustomNotification) : ServerNotification()

    public open fun tryInto(): Result<io.github.kotlinmania.rmcp.model.CancelledNotification, ServerNotification> =
        if (this is ServerNotification.CancelledNotification) {
            val (t) = this
            Result.Ok<io.github.kotlinmania.rmcp.model.CancelledNotification, ServerNotification>(t)
        } else {
            Result.Err<io.github.kotlinmania.rmcp.model.CancelledNotification, ServerNotification>(this)
        }

    public companion object {
        public fun from(value: io.github.kotlinmania.rmcp.model.CancelledNotification): ServerNotification = ServerNotification.CancelledNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ProgressNotification): ServerNotification = ServerNotification.ProgressNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.LoggingMessageNotification): ServerNotification = ServerNotification.LoggingMessageNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ResourceUpdatedNotification): ServerNotification = ServerNotification.ResourceUpdatedNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ResourceListChangedNotification): ServerNotification = ServerNotification.ResourceListChangedNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ToolListChangedNotification): ServerNotification = ServerNotification.ToolListChangedNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.PromptListChangedNotification): ServerNotification = ServerNotification.PromptListChangedNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ElicitationCompletionNotification): ServerNotification = ServerNotification.ElicitationCompletionNotification(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CustomNotification): ServerNotification = ServerNotification.CustomNotification(value)
    }
}

public sealed class ServerResult {
    public data class InitializeResult(public var value: io.github.kotlinmania.rmcp.model.InitializeResult) : ServerResult()
    public data class CompleteResult(public var value: io.github.kotlinmania.rmcp.model.CompleteResult) : ServerResult()
    public data class GetPromptResult(public var value: io.github.kotlinmania.rmcp.model.GetPromptResult) : ServerResult()
    public data class ListPromptsResult(public var value: io.github.kotlinmania.rmcp.model.ListPromptsResult) : ServerResult()
    public data class ListResourcesResult(public var value: io.github.kotlinmania.rmcp.model.ListResourcesResult) : ServerResult()
    public data class ListResourceTemplatesResult(public var value: io.github.kotlinmania.rmcp.model.ListResourceTemplatesResult) : ServerResult()
    public data class ReadResourceResult(public var value: io.github.kotlinmania.rmcp.model.ReadResourceResult) : ServerResult()
    public data class CallToolResult(public var value: io.github.kotlinmania.rmcp.model.CallToolResult) : ServerResult()
    public data class ListToolsResult(public var value: io.github.kotlinmania.rmcp.model.ListToolsResult) : ServerResult()
    public data class CreateElicitationResult(public var value: io.github.kotlinmania.rmcp.model.CreateElicitationResult) : ServerResult()
    public data class EmptyResult(public var value: io.github.kotlinmania.rmcp.model.EmptyResult) : ServerResult()
    public data class CreateTaskResult(public var value: io.github.kotlinmania.rmcp.model.task.CreateTaskResult) : ServerResult()
    public data class ListTasksResult(public var value: io.github.kotlinmania.rmcp.model.ListTasksResult) : ServerResult()
    public data class GetTaskInfoResult(public var value: io.github.kotlinmania.rmcp.model.GetTaskInfoResult) : ServerResult()
    public data class TaskResult(public var value: io.github.kotlinmania.rmcp.model.task.TaskResult) : ServerResult()
    public data class CustomResult(public var value: io.github.kotlinmania.rmcp.model.CustomResult) : ServerResult()

    public companion object {
        public fun from(value: io.github.kotlinmania.rmcp.model.InitializeResult): ServerResult = ServerResult.InitializeResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CompleteResult): ServerResult = ServerResult.CompleteResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.GetPromptResult): ServerResult = ServerResult.GetPromptResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListPromptsResult): ServerResult = ServerResult.ListPromptsResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListResourcesResult): ServerResult = ServerResult.ListResourcesResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListResourceTemplatesResult): ServerResult = ServerResult.ListResourceTemplatesResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ReadResourceResult): ServerResult = ServerResult.ReadResourceResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CallToolResult): ServerResult = ServerResult.CallToolResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListToolsResult): ServerResult = ServerResult.ListToolsResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CreateElicitationResult): ServerResult = ServerResult.CreateElicitationResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.EmptyResult): ServerResult = ServerResult.EmptyResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.task.CreateTaskResult): ServerResult = ServerResult.CreateTaskResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.ListTasksResult): ServerResult = ServerResult.ListTasksResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.GetTaskInfoResult): ServerResult = ServerResult.GetTaskInfoResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.task.TaskResult): ServerResult = ServerResult.TaskResult(value)

        public fun from(value: io.github.kotlinmania.rmcp.model.CustomResult): ServerResult = ServerResult.CustomResult(value)

        public fun empty(arg0: Unit): ServerResult = ServerResult.EmptyResult(EmptyResult())
    }
}

public typealias ServerJsonRpcMessage = JsonRpcMessage<ServerRequest, ServerResult, ServerNotification>

public const val CFG_FEATURE_MACROS: Boolean = true

private const val OBJECT_TEMPLATE: String = "model.obj(serdeJson.json { { \$(\$tt) * } })"

private const val CONST_STRING_TEMPLATE: String = "public class \$name; class ConstString forLoop \$name { const Value: str = \$value; } class serde.Serialize forLoop \$name { fun serialize<S>(this, serializer: S) -> Result<S.Ok, S.Error> where S: serde.Serializer, { \$value.serialize(serializer) } } class<> serde.Deserialize<> forLoop \$name { fun deserialize<D>(deserializer: D) -> Result<\$name, D.Error> where D: serde.Deserializer<>, { val s: String = serde.Deserialize.deserialize(deserializer) ?; ifBranch s == \$value { Ok(\$name) } elseBranch { Err(serde.de.Error.custom(format(concat(\"expect const string value \\\"\", \$value, \"\\\"\")))) } } } class schemars.JsonSchema forLoop \$name { fun schemaName() -> Cow<str> { Cow.Borrowed(stringify(\$name)) } fun jsonSchema(unused: schemars.SchemaGenerator) -> schemars.Schema { import serdeJson.{ Map, json }; val var schemaMap = Map.new(); schemaMap.insert(\"type\".toString(), json(\"string\")); schemaMap.insert(\"format\".toString(), json(\"const\")); schemaMap.insert(\"const\".toString(), json(\$value)); schemars.Schema.from(schemaMap) } }"

/**
 * Use this macro just like [serdeJson.json]
 */

public fun objMacro(tt: String = ""): String =
    if (CFG_FEATURE_MACROS) {
        OBJECT_TEMPLATE.replace("\$tt", tt)
    } else {
        ""
    }

public fun constString(name: String = "", value: String = ""): String =
    arrayOf("\$name" to name, "\$value" to value).fold(CONST_STRING_TEMPLATE) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
