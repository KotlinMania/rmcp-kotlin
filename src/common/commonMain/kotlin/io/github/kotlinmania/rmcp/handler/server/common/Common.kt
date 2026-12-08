// port-lint: source handler/server/common.rs
package io.github.kotlinmania.rmcp.handler.server.common

import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.model.JsonObject
import io.github.kotlinmania.rmcp.model.extension.Extensions
import io.github.kotlinmania.rmcp.model.meta.Meta
import io.github.kotlinmania.rmcp.schemars.generate.SchemaSettings
import io.github.kotlinmania.rmcp.service.Peer
import io.github.kotlinmania.rmcp.service.RequestContext
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rustlang.core.RustTypeId
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

// Common utilities shared between tool and prompt handlers

/**
 * Generates a JSON schema for a type
 */
public fun <T : JsonSchema> schemaForType(): JsonObject {
    threadLocal(CACHE_FOR_TYPE, std, sync, RwLock, HashMap, TypeId, Arc, JsonObject, Default)
    return CACHE_FOR_TYPE.with({ cache ->
        when (val matchVal = cache.read().expect("schema cache lock poisoned").get(RustTypeId.of<T>())) {
            null -> {
                // explicitly to align json schema version to official specifications.
                // refer to https://github.com/modelcontextprotocol/modelcontextprotocol/pull/655 for details.
                val settings = SchemaSettings.draft202012()
                settings.transforms = mutableListOf(AddNullable.default())
                val generator = settings.intoGenerator()
                val schema = generator.intoRootSchemaFor<T>()
                val obj = toValue(schema).expect("failed to serialize schema")
                val obj2 =
                    when (obj) {
                        is Value.Object -> {
                            val (obj1) = obj
                            obj1
                        }
                        else -> error("Schema serialization produced non-object value: expected JSON object but got $obj")
                    }
                val schema1 = obj2
                cache.write().expect("schema cache lock poisoned").insert(RustTypeId.of<T>(), schema1.clone())
                schema1
            }
            else -> {
                val x = matchVal
                x.clone()
            }
        }
    })
}

/**
 * Generate and validate a JSON schema for outputSchema (must have root type "object").
 */
public fun <T : JsonSchema> schemaForOutput(): Result<JsonObject, String> {
    threadLocal(CACHE_FOR_OUTPUT, std, sync, RwLock, HashMap, TypeId, Result, Arc, JsonObject, String, Default)
    return CACHE_FOR_OUTPUT.with(closure@{ cache ->
        // Try to get from cache first
        when (val matchVal = cache.read().expect("output schema cache lock poisoned").get(RustTypeId.of<T>())) {
            null -> {}
            else -> {
                val result = matchVal
                return@closure result.clone()
            }
        }
        // Generate and validate schema
        val schema = schemaForType<T>()
        val result1 =
            run {
                val matchVal1 = schema.get("type")
                when {
                    matchVal1 != null && matchVal1 is Value.String && matchVal1.value == "object" -> {
                        val (t) = matchVal1 as Value.String
                        Result.Ok(schema.clone())
                    }
                    matchVal1 != null && matchVal1 is Value.String -> {
                        val (t1) = matchVal1 as Value.String
                        Result.Err("MCP specification requires tool outputSchema to have root type 'object', but found '$t1'.")
                    }
                    matchVal1 == null -> Result.Err("Schema is missing 'type' field. MCP specification requires outputSchema to have root type 'object'.".toString())
                    else -> {
                        val other = matchVal1
                        Result.Err("Schema 'type' field has unexpected format: $other. Expected \"object\".")
                    }
                }
            }
        // Cache the result (both success and error cases)
        cache.write().expect("output schema cache lock poisoned").insert(RustTypeId.of<T>(), result1.clone())
        result1
    })
}

/**
 * Trait for extracting parts from a context, unifying tool and prompt extraction
 */
public interface FromContextPart<C, T> {
    public fun fromContextPart(context: C): Result<T, ErrorData>
}

/**
 * Common extractors that can be used by both tool and prompt handlers
 */
public fun <C> fromContextPartRequestContextRoleServer(context: C): Result<RequestContext<RoleServer>, ErrorData> where C : AsRequestContext = Result.Ok<RequestContext<RoleServer>, ErrorData>(context.asRequestContext().clone())

public fun <C> fromContextPartCancellationToken(context: C): Result<CancellationToken, ErrorData> where C : AsRequestContext = Result.Ok<CancellationToken, ErrorData>(context.asRequestContext().ct.clone())

public fun <C> fromContextPartExtensions(context: C): Result<Extensions, ErrorData> where C : AsRequestContext = Result.Ok<Extensions, ErrorData>(context.asRequestContext().extensions.clone())

public open class Extension<T>(
    public var value: T,
) {
    public var field0: T
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public fun <C, T> fromContextPartExtensionT(context: C): Result<Extension<T>, ErrorData> where C : AsRequestContext {
    val extension = when (val tryResult = (context.asRequestContext().extensions.get<T>()?.let { Result.Ok<Any, ErrorData>(it) } ?: Result.Err<Any, ErrorData>(ErrorData.invalidParams("missing extension " + ("Extension").toString(), null)))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Extension<T>, ErrorData>(tryResult.errValue()) }
    return Result.Ok<Extension<T>, ErrorData>(Extension(extension))
}

public fun <C> fromContextPartPeerRoleServer(context: C): Result<Peer<RoleServer>, ErrorData> where C : AsRequestContext = Result.Ok<Peer<RoleServer>, ErrorData>(context.asRequestContext().peer.clone())

public fun <C> fromContextPartMeta(context: C): Result<Meta, ErrorData> where C : AsRequestContext {
    val requestContext = context.asRequestContextMut()
    val meta = Meta.default()
    swap(meta, requestContext.meta)
    return Result.Ok<Meta, ErrorData>(meta)
}

public open class RequestId(
    public var value: io.github.kotlinmania.rmcp.model.RequestId,
) {
    public var field0: io.github.kotlinmania.rmcp.model.RequestId
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public fun <C> fromContextPartRequestId(context: C): Result<RequestId, ErrorData> where C : AsRequestContext = Result.Ok<RequestId, ErrorData>(RequestId(context.asRequestContext().id.clone()))

/**
 * Trait for types that can provide access to RequestContext
 */
public interface AsRequestContext {
    public fun asRequestContext(): RequestContext<RoleServer>

    public fun asRequestContextMut(): RequestContext<RoleServer>
}
