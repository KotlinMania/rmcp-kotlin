// port-lint: source handler/server/prompt.rs
package io.github.kotlinmania.rmcp.handler.server.prompt

import io.github.kotlinmania.rmcp.handler.server.common.AsRequestContext
import io.github.kotlinmania.rmcp.handler.server.common.FromContextPart
import io.github.kotlinmania.rmcp.handler.server.common.schemaForType
import io.github.kotlinmania.rmcp.handler.server.wrapper.parameters.Parameters
import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.model.GetPromptResult
import io.github.kotlinmania.rmcp.model.prompt.PromptArgument
import io.github.kotlinmania.rmcp.model.prompt.PromptMessage
import io.github.kotlinmania.rmcp.service.RequestContext
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.future.future.Future
import io.github.kotlinmania.rustlang.core.result.Result

// Prompt handling infrastructure for MCP servers
//
// This module provides the core types and traits for implementing prompt handlers
// in MCP servers. Prompts allow servers to provide reusable templates for LLM
// interactions with customizable arguments.

/**
 * Context for prompt retrieval operations
 */
public open class PromptContext<S> internal constructor(
    public var server: S,
    public var name: String,
    public var arguments: Map<String, Value>?,
    contextCtorArg: RequestContext<RoleServer>,
) : AsRequestContext {
    public var context: RequestContext<RoleServer> = contextCtorArg
        internal set

    public override fun asRequestContext(): RequestContext<RoleServer> = this.context

    public override fun asRequestContextMut(): RequestContext<RoleServer> = this.context

    public companion object {
        public operator fun <S> invoke(
            server: S,
            name: String,
            arguments: Map<String, Value>?,
            context: RequestContext<RoleServer>,
        ): PromptContext<S> = PromptContext<S>(
            server = server,
            name = name,
            arguments = arguments,
            contextCtorArg = context,
        )

        public fun <S> new(server: S, name: String, arguments: Map<String, Value>?, context: RequestContext<RoleServer>): PromptContext<S> = PromptContext(server = server, name = name, arguments = arguments, context = context)
    }
}

/**
 * Trait for handling prompt retrieval
 */
public interface GetPromptHandler<S, A> {
    public fun handle(context: PromptContext<S>): BoxFuture<Result<GetPromptResult, ErrorData>>
}

/**
 * Type alias for dynamic prompt handlers
 */
public typealias DynGetPromptHandler<S> = (PromptContext<S>) -> BoxFuture<Result<GetPromptResult, ErrorData>>

/**
 * Adapter type for async methods that return `List<PromptMessage>`
 */
public open class AsyncMethodAdapter<T>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

/**
 * Adapter type for async methods with parameters that return `List<PromptMessage>`
 */
public open class AsyncMethodWithArgsAdapter<T>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

/**
 * Adapter types for macro-generated implementations
 */
public open class AsyncPromptAdapter<P, Fut, R>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public open class SyncPromptAdapter<P, R>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public open class AsyncPromptMethodAdapter<P, R>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public open class SyncPromptMethodAdapter<P, R>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

/**
 * Trait for types that can be converted into GetPromptResult
 */
public interface IntoGetPromptResult {
    public fun intoGetPromptResult(): Result<GetPromptResult, ErrorData>
}

public fun GetPromptResult.intoGetPromptResult(): Result<GetPromptResult, ErrorData> = Result.Ok<GetPromptResult, ErrorData>(this)

public fun List<PromptMessage>.intoGetPromptResult(): Result<GetPromptResult, ErrorData> = Result.Ok<GetPromptResult, ErrorData>(GetPromptResult(description = null, messages = this))

public fun <T : IntoGetPromptResult> Result<T, ErrorData>.intoGetPromptResult(): Result<GetPromptResult, ErrorData> = this.andThen({ v -> v.intoGetPromptResult() })

public fun <F, R> IntoGetPromptResultFut<F, R>.poll(cx: Context): Poll<Result<GetPromptResult, ErrorData>> where F : Future<R>, R : IntoGetPromptResult =
    when (val matchVal = this.project()) {
        is IntoGetPromptResultFutProj.Pending<*, *> -> {
            val fut = matchVal.fut
            fut.poll(cx).map({ IntoGetPromptResult.intoGetPromptResult(it) })
        }
        is IntoGetPromptResultFutProj.Ready<*, *> -> {
            val result = matchVal.result
            result.poll(cx)
        }
    }

// Prompt-specific extractor for prompt name
public open class PromptName(
    public var value: String,
) {
    public var field0: String
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public fun <S> fromContextPartPromptName(context: PromptContext<S>): Result<PromptName, ErrorData> = Result.Ok<PromptName, ErrorData>(PromptName(context.name.clone()))

// Special implementation for Parameters that handles prompt arguments
public fun <S, P> fromContextPartParametersP(context: PromptContext<S>): Result<Parameters<P>, ErrorData> where P : DeserializeOwned {
    val params =
        when (val matchVal = context.arguments.also { context.arguments = null }) {
            null -> {
                // Try to deserialize from empty object for optional fields
                when (val tryResult = fromValue<P>(json(Unit)).mapErr({ e ->
                    ErrorData.invalidParams("Missing required parameters: $e", null)
                })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Parameters<P>, ErrorData>(tryResult.errValue()) }
            }
            else -> {
                val argsMap = matchVal
                val argsValue = Value.Object(argsMap)
                when (val tryResult = fromValue<P>(argsValue).mapErr({ e ->
                    ErrorData.invalidParams("Failed to parse parameters: $e", null)
                })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Parameters<P>, ErrorData>(tryResult.errValue()) }
            }
        }
    return Result.Ok<Parameters<P>, ErrorData>(Parameters(params))
}

// Invoke the macro to generate implementations for up to 16 parameters
public fun <S, R> ((S) -> BoxFuture<R>).handle(context: PromptContext<S>): BoxFuture<Result<GetPromptResult, ErrorData>> where R : IntoGetPromptResult {
    val service = context.server
    val fut = this(service)
    return run {
        val result = fut
        result.intoGetPromptResult()
    }.boxed()
}

public fun <S, R> ((S) -> R).handle(context: PromptContext<S>): BoxFuture<Result<GetPromptResult, ErrorData>> where R : IntoGetPromptResult {
    val service = context.server
    val result = this(service)
    return ready(result.intoGetPromptResult()).boxed()
}

public fun <S, Fut, R> (() -> Fut).handle(context: PromptContext<S>): BoxFuture<Result<GetPromptResult, ErrorData>> where Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    return Box.pin(run {
        val result = when (val tryResult = this()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result.intoGetPromptResult()
    })
}

public fun <S, R> (() -> Result<R, ErrorData>).handle(context: PromptContext<S>): BoxFuture<Result<GetPromptResult, ErrorData>> where R : IntoGetPromptResult {
    val result = this()
    return ready(result.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, S, R> ((S, T0) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0)
    return run {
        val result1 = fut
        result1.intoGetPromptResult()
    }.boxed()
}

public fun <T0, S, R> ((S, T0) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val service = context.server
    val result1 = this(service, T0)
    return ready(result1.intoGetPromptResult()).boxed()
}

public fun <T0, S, Fut, R> ((T0) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    return Box.pin(run {
        val result1 = when (val tryResult = this(T0)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result1.intoGetPromptResult()
    })
}

public fun <T0, S, R> ((T0) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = this(T0)
    return ready(result1.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, S, R> ((S, T0, T1) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1)
    return run {
        val result2 = fut
        result2.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, S, R> ((S, T0, T1) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val service = context.server
    val result2 = this(service, T0, T1)
    return ready(result2.intoGetPromptResult()).boxed()
}

public fun <T0, T1, S, Fut, R> ((T0, T1) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    return Box.pin(run {
        val result2 = when (val tryResult = this(T0, T1)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result2.intoGetPromptResult()
    })
}

public fun <T0, T1, S, R> ((T0, T1) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = this(T0, T1)
    return ready(result2.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, S, R> ((S, T0, T1, T2) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2)
    return run {
        val result3 = fut
        result3.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, S, R> ((S, T0, T1, T2) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val service = context.server
    val result3 = this(service, T0, T1, T2)
    return ready(result3.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, S, Fut, R> ((T0, T1, T2) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    return Box.pin(run {
        val result3 = when (val tryResult = this(T0, T1, T2)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result3.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, S, R> ((T0, T1, T2) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = this(T0, T1, T2)
    return ready(result3.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, S, R> ((S, T0, T1, T2, T3) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3)
    return run {
        val result4 = fut
        result4.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, S, R> ((S, T0, T1, T2, T3) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val service = context.server
    val result4 = this(service, T0, T1, T2, T3)
    return ready(result4.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, S, Fut, R> ((T0, T1, T2, T3) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    return Box.pin(run {
        val result4 = when (val tryResult = this(T0, T1, T2, T3)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result4.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, S, R> ((T0, T1, T2, T3) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = this(T0, T1, T2, T3)
    return ready(result4.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, S, R> ((S, T0, T1, T2, T3, T4) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4)
    return run {
        val result5 = fut
        result5.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, S, R> ((S, T0, T1, T2, T3, T4) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val service = context.server
    val result5 = this(service, T0, T1, T2, T3, T4)
    return ready(result5.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, S, Fut, R> ((T0, T1, T2, T3, T4) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    return Box.pin(run {
        val result5 = when (val tryResult = this(T0, T1, T2, T3, T4)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result5.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, S, R> ((T0, T1, T2, T3, T4) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = this(T0, T1, T2, T3, T4)
    return ready(result5.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, S, R> ((S, T0, T1, T2, T3, T4, T5) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5)
    return run {
        val result6 = fut
        result6.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, S, R> ((S, T0, T1, T2, T3, T4, T5) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val service = context.server
    val result6 = this(service, T0, T1, T2, T3, T4, T5)
    return ready(result6.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, S, Fut, R> ((T0, T1, T2, T3, T4, T5) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    return Box.pin(run {
        val result6 = when (val tryResult = this(T0, T1, T2, T3, T4, T5)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result6.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, S, R> ((T0, T1, T2, T3, T4, T5) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = this(T0, T1, T2, T3, T4, T5)
    return ready(result6.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, S, R> ((S, T0, T1, T2, T3, T4, T5, T6) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6)
    return run {
        val result7 = fut
        result7.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, S, R> ((S, T0, T1, T2, T3, T4, T5, T6) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val service = context.server
    val result7 = this(service, T0, T1, T2, T3, T4, T5, T6)
    return ready(result7.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    return Box.pin(run {
        val result7 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result7.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, S, R> ((T0, T1, T2, T3, T4, T5, T6) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = this(T0, T1, T2, T3, T4, T5, T6)
    return ready(result7.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7)
    return run {
        val result8 = fut
        result8.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val service = context.server
    val result8 = this(service, T0, T1, T2, T3, T4, T5, T6, T7)
    return ready(result8.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    return Box.pin(run {
        val result8 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6, T7)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result8.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = this(T0, T1, T2, T3, T4, T5, T6, T7)
    return ready(result8.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8)
    return run {
        val result9 = fut
        result9.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val service = context.server
    val result9 = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8)
    return ready(result9.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    return Box.pin(run {
        val result9 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6, T7, T8)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result9.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = this(T0, T1, T2, T3, T4, T5, T6, T7, T8)
    return ready(result9.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9)
    return run {
        val result10 = fut
        result10.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val service = context.server
    val result10 = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9)
    return ready(result10.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    return Box.pin(run {
        val result10 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result10.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9)
    return ready(result10.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10)
    return run {
        val result11 = fut
        result11.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val service = context.server
    val result11 = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10)
    return ready(result11.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    return Box.pin(run {
        val result11 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result11.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10)
    return ready(result11.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11)
    return run {
        val result12 = fut
        result12.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val service = context.server
    val result12 = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11)
    return ready(result12.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    return Box.pin(run {
        val result12 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result12.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11)
    return ready(result12.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12)
    return run {
        val result13 = fut
        result13.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val service = context.server
    val result13 = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12)
    return ready(result13.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    return Box.pin(run {
        val result13 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result13.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12)
    return ready(result13.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13)
    return run {
        val result14 = fut
        result14.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val service = context.server
    val result14 = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13)
    return ready(result14.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    return Box.pin(run {
        val result14 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result14.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val result14 = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13)
    return ready(result14.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, T14 : FromContextPart<PromptContext<S>, T14>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val result14 = fromContextPartT14Fn(context)
    val t14 =
        when (result14) { is Result.Ok<*, *> -> {
            val value14 = result14.okValue()
            value14
        }; is Result.Err<*, *> -> {
            val e14 = result14.errValue()
            return ready(Result.Err(e14)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14)
    return run {
        val result15 = fut
        result15.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, T14 : FromContextPart<PromptContext<S>, T14>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val result14 = fromContextPartT14Fn(context)
    val t14 =
        when (result14) { is Result.Ok<*, *> -> {
            val value14 = result14.okValue()
            value14
        }; is Result.Err<*, *> -> {
            val e14 = result14.errValue()
            return ready(Result.Err(e14)).boxed()
        } }
    val service = context.server
    val result15 = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14)
    return ready(result15.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, T14 : FromContextPart<PromptContext<S>, T14>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val result14 = fromContextPartT14Fn(context)
    val t14 =
        when (result14) { is Result.Ok<*, *> -> {
            val value14 = result14.okValue()
            value14
        }; is Result.Err<*, *> -> {
            val e14 = result14.errValue()
            return ready(Result.Err(e14)).boxed()
        } }
    return Box.pin(run {
        val result15 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result15.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, T14 : FromContextPart<PromptContext<S>, T14>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val result14 = fromContextPartT14Fn(context)
    val t14 =
        when (result14) { is Result.Ok<*, *> -> {
            val value14 = result14.okValue()
            value14
        }; is Result.Err<*, *> -> {
            val e14 = result14.errValue()
            return ready(Result.Err(e14)).boxed()
        } }
    val result15 = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14)
    return ready(result15.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15) -> BoxFuture<R>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>, fromContextPartT15Fn: (C) -> Result<T15, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, T14 : FromContextPart<PromptContext<S>, T14>, T15 : FromContextPart<PromptContext<S>, T15>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val result14 = fromContextPartT14Fn(context)
    val t14 =
        when (result14) { is Result.Ok<*, *> -> {
            val value14 = result14.okValue()
            value14
        }; is Result.Err<*, *> -> {
            val e14 = result14.errValue()
            return ready(Result.Err(e14)).boxed()
        } }
    val result15 = fromContextPartT15Fn(context)
    val t15 =
        when (result15) { is Result.Ok<*, *> -> {
            val value15 = result15.okValue()
            value15
        }; is Result.Err<*, *> -> {
            val e15 = result15.errValue()
            return ready(Result.Err(e15)).boxed()
        } }
    val service = context.server
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15)
    return run {
        val result16 = fut
        result16.intoGetPromptResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15) -> R).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>, fromContextPartT15Fn: (C) -> Result<T15, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, T14 : FromContextPart<PromptContext<S>, T14>, T15 : FromContextPart<PromptContext<S>, T15>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val result14 = fromContextPartT14Fn(context)
    val t14 =
        when (result14) { is Result.Ok<*, *> -> {
            val value14 = result14.okValue()
            value14
        }; is Result.Err<*, *> -> {
            val e14 = result14.errValue()
            return ready(Result.Err(e14)).boxed()
        } }
    val result15 = fromContextPartT15Fn(context)
    val t15 =
        when (result15) { is Result.Ok<*, *> -> {
            val value15 = result15.okValue()
            value15
        }; is Result.Err<*, *> -> {
            val e15 = result15.errValue()
            return ready(Result.Err(e15)).boxed()
        } }
    val service = context.server
    val result16 = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15)
    return ready(result16.intoGetPromptResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15) -> Fut).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>, fromContextPartT15Fn: (C) -> Result<T15, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, T14 : FromContextPart<PromptContext<S>, T14>, T15 : FromContextPart<PromptContext<S>, T15>, Fut : Future<Result<R, ErrorData>>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val result14 = fromContextPartT14Fn(context)
    val t14 =
        when (result14) { is Result.Ok<*, *> -> {
            val value14 = result14.okValue()
            value14
        }; is Result.Err<*, *> -> {
            val e14 = result14.errValue()
            return ready(Result.Err(e14)).boxed()
        } }
    val result15 = fromContextPartT15Fn(context)
    val t15 =
        when (result15) { is Result.Ok<*, *> -> {
            val value15 = result15.okValue()
            value15
        }; is Result.Err<*, *> -> {
            val e15 = result15.errValue()
            return ready(Result.Err(e15)).boxed()
        } }
    return Box.pin(run {
        val result16 = when (val tryResult = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        result16.intoGetPromptResult()
    })
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15) -> Result<R, ErrorData>).handle(context: PromptContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>, fromContextPartT15Fn: (C) -> Result<T15, ErrorData>): BoxFuture<Result<GetPromptResult, ErrorData>> where T0 : FromContextPart<PromptContext<S>, T0>, T1 : FromContextPart<PromptContext<S>, T1>, T2 : FromContextPart<PromptContext<S>, T2>, T3 : FromContextPart<PromptContext<S>, T3>, T4 : FromContextPart<PromptContext<S>, T4>, T5 : FromContextPart<PromptContext<S>, T5>, T6 : FromContextPart<PromptContext<S>, T6>, T7 : FromContextPart<PromptContext<S>, T7>, T8 : FromContextPart<PromptContext<S>, T8>, T9 : FromContextPart<PromptContext<S>, T9>, T10 : FromContextPart<PromptContext<S>, T10>, T11 : FromContextPart<PromptContext<S>, T11>, T12 : FromContextPart<PromptContext<S>, T12>, T13 : FromContextPart<PromptContext<S>, T13>, T14 : FromContextPart<PromptContext<S>, T14>, T15 : FromContextPart<PromptContext<S>, T15>, R : IntoGetPromptResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val result1 = fromContextPartT1Fn(context)
    val t1 =
        when (result1) { is Result.Ok<*, *> -> {
            val value1 = result1.okValue()
            value1
        }; is Result.Err<*, *> -> {
            val e1 = result1.errValue()
            return ready(Result.Err(e1)).boxed()
        } }
    val result2 = fromContextPartT2Fn(context)
    val t2 =
        when (result2) { is Result.Ok<*, *> -> {
            val value2 = result2.okValue()
            value2
        }; is Result.Err<*, *> -> {
            val e2 = result2.errValue()
            return ready(Result.Err(e2)).boxed()
        } }
    val result3 = fromContextPartT3Fn(context)
    val t3 =
        when (result3) { is Result.Ok<*, *> -> {
            val value3 = result3.okValue()
            value3
        }; is Result.Err<*, *> -> {
            val e3 = result3.errValue()
            return ready(Result.Err(e3)).boxed()
        } }
    val result4 = fromContextPartT4Fn(context)
    val t4 =
        when (result4) { is Result.Ok<*, *> -> {
            val value4 = result4.okValue()
            value4
        }; is Result.Err<*, *> -> {
            val e4 = result4.errValue()
            return ready(Result.Err(e4)).boxed()
        } }
    val result5 = fromContextPartT5Fn(context)
    val t5 =
        when (result5) { is Result.Ok<*, *> -> {
            val value5 = result5.okValue()
            value5
        }; is Result.Err<*, *> -> {
            val e5 = result5.errValue()
            return ready(Result.Err(e5)).boxed()
        } }
    val result6 = fromContextPartT6Fn(context)
    val t6 =
        when (result6) { is Result.Ok<*, *> -> {
            val value6 = result6.okValue()
            value6
        }; is Result.Err<*, *> -> {
            val e6 = result6.errValue()
            return ready(Result.Err(e6)).boxed()
        } }
    val result7 = fromContextPartT7Fn(context)
    val t7 =
        when (result7) { is Result.Ok<*, *> -> {
            val value7 = result7.okValue()
            value7
        }; is Result.Err<*, *> -> {
            val e7 = result7.errValue()
            return ready(Result.Err(e7)).boxed()
        } }
    val result8 = fromContextPartT8Fn(context)
    val t8 =
        when (result8) { is Result.Ok<*, *> -> {
            val value8 = result8.okValue()
            value8
        }; is Result.Err<*, *> -> {
            val e8 = result8.errValue()
            return ready(Result.Err(e8)).boxed()
        } }
    val result9 = fromContextPartT9Fn(context)
    val t9 =
        when (result9) { is Result.Ok<*, *> -> {
            val value9 = result9.okValue()
            value9
        }; is Result.Err<*, *> -> {
            val e9 = result9.errValue()
            return ready(Result.Err(e9)).boxed()
        } }
    val result10 = fromContextPartT10Fn(context)
    val t10 =
        when (result10) { is Result.Ok<*, *> -> {
            val value10 = result10.okValue()
            value10
        }; is Result.Err<*, *> -> {
            val e10 = result10.errValue()
            return ready(Result.Err(e10)).boxed()
        } }
    val result11 = fromContextPartT11Fn(context)
    val t11 =
        when (result11) { is Result.Ok<*, *> -> {
            val value11 = result11.okValue()
            value11
        }; is Result.Err<*, *> -> {
            val e11 = result11.errValue()
            return ready(Result.Err(e11)).boxed()
        } }
    val result12 = fromContextPartT12Fn(context)
    val t12 =
        when (result12) { is Result.Ok<*, *> -> {
            val value12 = result12.okValue()
            value12
        }; is Result.Err<*, *> -> {
            val e12 = result12.errValue()
            return ready(Result.Err(e12)).boxed()
        } }
    val result13 = fromContextPartT13Fn(context)
    val t13 =
        when (result13) { is Result.Ok<*, *> -> {
            val value13 = result13.okValue()
            value13
        }; is Result.Err<*, *> -> {
            val e13 = result13.errValue()
            return ready(Result.Err(e13)).boxed()
        } }
    val result14 = fromContextPartT14Fn(context)
    val t14 =
        when (result14) { is Result.Ok<*, *> -> {
            val value14 = result14.okValue()
            value14
        }; is Result.Err<*, *> -> {
            val e14 = result14.errValue()
            return ready(Result.Err(e14)).boxed()
        } }
    val result15 = fromContextPartT15Fn(context)
    val t15 =
        when (result15) { is Result.Ok<*, *> -> {
            val value15 = result15.okValue()
            value15
        }; is Result.Err<*, *> -> {
            val e15 = result15.errValue()
            return ready(Result.Err(e15)).boxed()
        } }
    val result16 = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15)
    return ready(result16.andThen({ r -> r.intoGetPromptResult() })).boxed()
}

/**
 * Extract prompt arguments from a type's JSON schema
 * This function analyzes the schema of a type and extracts the properties
 * as PromptArgument entries with name, description, and required status
 */
public fun <T : JsonSchema> cachedArgumentsFromSchema(): List<PromptArgument>? {
    val schema = schemaForType<T>()
    val schemaValue = Value.Object(schema.clone())
    val properties = schemaValue.get("properties")?.let({ p -> p.asObject() })
    return if (properties != null) {
        val props = properties
        val required =
            schemaValue.get("required")?.let({ r -> r.asArray() })?.let({ arr ->
                arr.iter().mapNotNull({ v -> v }).collect<HashSet>()
            }).unwrapOrDefault()
        val arguments = mutableListOf<PromptArgument>()
        for ((name, propSchema) in props) {
            val description = propSchema.get("description")?.let({ d -> d })?.let({ s -> s.toString() })
            arguments.add(PromptArgument(name = name.clone(), title = null, description = description, required = required.contains(name)))
        }
        if (arguments.isEmpty()) {
            null
        } else {
            arguments
        }
    } else {
        null
    }
}
