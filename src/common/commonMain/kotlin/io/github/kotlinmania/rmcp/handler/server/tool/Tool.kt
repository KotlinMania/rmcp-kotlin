// port-lint: source handler/server/tool.rs
package io.github.kotlinmania.rmcp.handler.server.tool

import io.github.kotlinmania.rmcp.handler.server.common.AsRequestContext
import io.github.kotlinmania.rmcp.handler.server.common.FromContextPart
import io.github.kotlinmania.rmcp.handler.server.wrapper.parameters.Parameters
import io.github.kotlinmania.rmcp.model.CallToolRequestParams
import io.github.kotlinmania.rmcp.model.CallToolResult
import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.model.JsonObject
import io.github.kotlinmania.rmcp.model.content.IntoContents
import io.github.kotlinmania.rmcp.model.content.intoContents
import io.github.kotlinmania.rmcp.service.RequestContext
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.future.future.Future
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Deserialize a JSON object into a type
 */
public fun <T : DeserializeOwned> parseJsonObject(input: JsonObject): Result<T, ErrorData> =
    fromValue(Value.Object(input)).mapErr({ e ->
        ErrorData.invalidParams("failed to deserialize parameters: $e", null)
    })

public open class ToolCallContext<S> internal constructor(
    requestContextCtorArg: RequestContext<RoleServer>,
    public var service: S,
    public var name: String,
    public var arguments: JsonObject?,
    public var task: JsonObject?,
) : AsRequestContext {
    public var requestContext: RequestContext<RoleServer> = requestContextCtorArg
        internal set

    public open fun name(): String = this.name

    public open fun requestContext(): RequestContext<RoleServer> = this.requestContext

    public override fun asRequestContext(): RequestContext<RoleServer> = this.requestContext

    public override fun asRequestContextMut(): RequestContext<RoleServer> = this.requestContext

    public open fun <H, A> invoke(h: H): BoxFuture<Result<CallToolResult, ErrorData>> where H : CallToolHandler<S, A> = h.call(this)

    public companion object {
        public operator fun <S> invoke(
            requestContext: RequestContext<RoleServer>,
            service: S,
            name: String,
            arguments: JsonObject?,
            task: JsonObject?,
        ): ToolCallContext<S> = ToolCallContext<S>(
            requestContextCtorArg = requestContext,
            service = service,
            name = name,
            arguments = arguments,
            task = task,
        )

        public fun <S> new(service: S, structArg1: CallToolRequestParams, requestContext: RequestContext<RoleServer>): ToolCallContext<S> {
            val name = structArg1.name
            val arguments = structArg1.arguments
            val task = structArg1.task
            return ToolCallContext(requestContext = requestContext, service = service, name = name, arguments = arguments, task = task)
        }
    }
}

public interface IntoCallToolResult {
    public fun intoCallToolResult(): Result<CallToolResult, ErrorData>
}

public fun <T : IntoContents> T.intoCallToolResult(): Result<CallToolResult, ErrorData> = Result.Ok<CallToolResult, ErrorData>(CallToolResult.success(this.intoContents()))

public fun <T : IntoContents, E : IntoContents> Result<T, E>.intoCallToolResult(): Result<CallToolResult, ErrorData> =
    when (this) { is Result.Ok<*, *> -> {
        val value = this.okValue()
        Result.Ok<CallToolResult, ErrorData>(CallToolResult.success(value.intoContents()))
    }; is Result.Err<*, *> -> {
        val error = this.errValue()
        Result.Ok<CallToolResult, ErrorData>(CallToolResult.error(error.intoContents()))
    } }

public fun <F, R> IntoCallToolResultFut<F, R>.poll(cx: Context): Poll<Result<CallToolResult, ErrorData>> where F : Future<R>, R : IntoCallToolResult =
    when (val matchVal = this.project()) {
        is IntoCallToolResultFutProj.Pending<*, *> -> {
            val fut = matchVal.fut
            fut.poll(cx).map({ IntoCallToolResult.intoCallToolResult(it) })
        }
        is IntoCallToolResultFutProj.Ready<*, *> -> {
            val result = matchVal.result
            result.poll(cx)
        }
    }

public interface CallToolHandler<S, A> {
    public fun call(context: ToolCallContext<S>): BoxFuture<Result<CallToolResult, ErrorData>>
}

public typealias DynCallToolHandler<S> = (ToolCallContext<S>) -> BoxFuture<Result<CallToolResult, ErrorData>>

// Tool-specific extractor for tool name
public open class ToolName(
    public var value: String,
) {
    public var field0: String
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public fun <S> fromContextPartToolName(context: ToolCallContext<S>): Result<ToolName, ErrorData> = Result.Ok<ToolName, ErrorData>(ToolName(context.name.clone()))

// Special implementation for Parameters that handles tool arguments
public fun <S, P> fromContextPartParametersP(context: ToolCallContext<S>): Result<Parameters<P>, ErrorData> where P : DeserializeOwned {
    val arguments = context.arguments.also { context.arguments = null }.unwrapOrDefault()
    val value: P =
        when (val tryResult = fromValue(Value.Object(arguments)).mapErr({ e ->
            ErrorData.invalidParams("failed to deserialize parameters: $e", null)
        })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Parameters<P>, ErrorData>(tryResult.errValue()) }
    return Result.Ok<Parameters<P>, ErrorData>(Parameters(value))
}

// Special implementation for JsonObject that takes tool arguments
public fun <S> fromContextPartJsonObject(context: ToolCallContext<S>): Result<JsonObject, ErrorData> {
    val obj = context.arguments.also { context.arguments = null }.unwrapOrDefault()
    return Result.Ok<JsonObject, ErrorData>(obj)
}

public open class AsyncAdapter<P, Fut, R>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public open class SyncAdapter<P, R>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

// @allow(clippy.typeComplexity)
public open class AsyncMethodAdapter<P, R>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public open class SyncMethodAdapter<P, R>(
    public var value: Unit,
) {
    public var field0: Unit
        get() = value
        set(v) {
            value = v
        }

    public companion object
}

public fun <S, R> ((S) -> BoxFuture<R>).call(context: ToolCallContext<S>): BoxFuture<Result<CallToolResult, ErrorData>> where R : IntoCallToolResult {
    val service = context.service
    val fut = this(service)
    return run {
        val result = fut
        result.intoCallToolResult()
    }.boxed()
}

public fun <S, Fut, R> (() -> Fut).call(context: ToolCallContext<S>): BoxFuture<Result<CallToolResult, ErrorData>> where Fut : Future<R>, R : IntoCallToolResult {
    val fut = this()
    return run {
        val result = fut
        result.intoCallToolResult()
    }.boxed()
}

public fun <S, R> ((S) -> R).call(context: ToolCallContext<S>): BoxFuture<Result<CallToolResult, ErrorData>> where R : IntoCallToolResult = ready(this(context.service).intoCallToolResult()).boxed()

public fun <S, R> (() -> R).call(context: ToolCallContext<S>): BoxFuture<Result<CallToolResult, ErrorData>> where R : IntoCallToolResult = ready(this().intoCallToolResult()).boxed()

public fun <T0, S, R> ((S, T0) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, R : IntoCallToolResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val service = context.service
    val fut = this(service, T0)
    return run {
        val result1 = fut
        result1.intoCallToolResult()
    }.boxed()
}

public fun <T0, S, Fut, R> ((T0) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, Fut : Future<R>, R : IntoCallToolResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    val fut = this(T0)
    return run {
        val result1 = fut
        result1.intoCallToolResult()
    }.boxed()
}

public fun <T0, S, R> ((S, T0) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, R : IntoCallToolResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    return ready(this(context.service, T0).intoCallToolResult()).boxed()
}

public fun <T0, S, R> ((T0) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, R : IntoCallToolResult {
    val result = fromContextPartT0Fn(context)
    val t0 =
        when (result) { is Result.Ok<*, *> -> {
            val value = result.okValue()
            value
        }; is Result.Err<*, *> -> {
            val e = result.errValue()
            return ready(Result.Err(e)).boxed()
        } }
    return ready(this(T0).intoCallToolResult()).boxed()
}

public fun <T0, T1, S, R> ((S, T0, T1) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1)
    return run {
        val result2 = fut
        result2.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, S, Fut, R> ((T0, T1) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1)
    return run {
        val result2 = fut
        result2.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, S, R> ((S, T0, T1) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1).intoCallToolResult()).boxed()
}

public fun <T0, T1, S, R> ((T0, T1) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, R : IntoCallToolResult {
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
    return ready(this(T0, T1).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, S, R> ((S, T0, T1, T2) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2)
    return run {
        val result3 = fut
        result3.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, S, Fut, R> ((T0, T1, T2) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2)
    return run {
        val result3 = fut
        result3.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, S, R> ((S, T0, T1, T2) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, S, R> ((T0, T1, T2) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, S, R> ((S, T0, T1, T2, T3) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3)
    return run {
        val result4 = fut
        result4.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, S, Fut, R> ((T0, T1, T2, T3) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3)
    return run {
        val result4 = fut
        result4.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, S, R> ((S, T0, T1, T2, T3) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, S, R> ((T0, T1, T2, T3) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, S, R> ((S, T0, T1, T2, T3, T4) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4)
    return run {
        val result5 = fut
        result5.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, S, Fut, R> ((T0, T1, T2, T3, T4) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4)
    return run {
        val result5 = fut
        result5.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, S, R> ((S, T0, T1, T2, T3, T4) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, S, R> ((T0, T1, T2, T3, T4) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, S, R> ((S, T0, T1, T2, T3, T4, T5) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5)
    return run {
        val result6 = fut
        result6.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, S, Fut, R> ((T0, T1, T2, T3, T4, T5) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5)
    return run {
        val result6 = fut
        result6.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, S, R> ((S, T0, T1, T2, T3, T4, T5) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, S, R> ((T0, T1, T2, T3, T4, T5) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, S, R> ((S, T0, T1, T2, T3, T4, T5, T6) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6)
    return run {
        val result7 = fut
        result7.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6)
    return run {
        val result7 = fut
        result7.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, S, R> ((S, T0, T1, T2, T3, T4, T5, T6) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, S, R> ((T0, T1, T2, T3, T4, T5, T6) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7)
    return run {
        val result8 = fut
        result8.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6, T7)
    return run {
        val result8 = fut
        result8.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6, T7).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6, T7).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8)
    return run {
        val result9 = fut
        result9.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6, T7, T8)
    return run {
        val result9 = fut
        result9.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6, T7, T8).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6, T7, T8).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9)
    return run {
        val result10 = fut
        result10.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9)
    return run {
        val result10 = fut
        result10.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10)
    return run {
        val result11 = fut
        result11.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10)
    return run {
        val result11 = fut
        result11.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11)
    return run {
        val result12 = fut
        result12.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11)
    return run {
        val result12 = fut
        result12.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12)
    return run {
        val result13 = fut
        result13.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12)
    return run {
        val result13 = fut
        result13.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13)
    return run {
        val result14 = fut
        result14.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13)
    return run {
        val result14 = fut
        result14.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, T14 : FromContextPart<ToolCallContext<S>, T14>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14)
    return run {
        val result15 = fut
        result15.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, T14 : FromContextPart<ToolCallContext<S>, T14>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14)
    return run {
        val result15 = fut
        result15.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, T14 : FromContextPart<ToolCallContext<S>, T14>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, T14 : FromContextPart<ToolCallContext<S>, T14>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15) -> BoxFuture<R>).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>, fromContextPartT15Fn: (C) -> Result<T15, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, T14 : FromContextPart<ToolCallContext<S>, T14>, T15 : FromContextPart<ToolCallContext<S>, T15>, R : IntoCallToolResult {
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
    val service = context.service
    val fut = this(service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15)
    return run {
        val result16 = fut
        result16.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, S, Fut, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15) -> Fut).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>, fromContextPartT15Fn: (C) -> Result<T15, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, T14 : FromContextPart<ToolCallContext<S>, T14>, T15 : FromContextPart<ToolCallContext<S>, T15>, Fut : Future<R>, R : IntoCallToolResult {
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
    val fut = this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15)
    return run {
        val result16 = fut
        result16.intoCallToolResult()
    }.boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, S, R> ((S, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>, fromContextPartT15Fn: (C) -> Result<T15, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, T14 : FromContextPart<ToolCallContext<S>, T14>, T15 : FromContextPart<ToolCallContext<S>, T15>, R : IntoCallToolResult {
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
    return ready(this(context.service, T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15).intoCallToolResult()).boxed()
}

public fun <T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15, S, R> ((T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15) -> R).call(context: ToolCallContext<S>, fromContextPartT0Fn: (C) -> Result<T0, ErrorData>, fromContextPartT1Fn: (C) -> Result<T1, ErrorData>, fromContextPartT2Fn: (C) -> Result<T2, ErrorData>, fromContextPartT3Fn: (C) -> Result<T3, ErrorData>, fromContextPartT4Fn: (C) -> Result<T4, ErrorData>, fromContextPartT5Fn: (C) -> Result<T5, ErrorData>, fromContextPartT6Fn: (C) -> Result<T6, ErrorData>, fromContextPartT7Fn: (C) -> Result<T7, ErrorData>, fromContextPartT8Fn: (C) -> Result<T8, ErrorData>, fromContextPartT9Fn: (C) -> Result<T9, ErrorData>, fromContextPartT10Fn: (C) -> Result<T10, ErrorData>, fromContextPartT11Fn: (C) -> Result<T11, ErrorData>, fromContextPartT12Fn: (C) -> Result<T12, ErrorData>, fromContextPartT13Fn: (C) -> Result<T13, ErrorData>, fromContextPartT14Fn: (C) -> Result<T14, ErrorData>, fromContextPartT15Fn: (C) -> Result<T15, ErrorData>): BoxFuture<Result<CallToolResult, ErrorData>> where T0 : FromContextPart<ToolCallContext<S>, T0>, T1 : FromContextPart<ToolCallContext<S>, T1>, T2 : FromContextPart<ToolCallContext<S>, T2>, T3 : FromContextPart<ToolCallContext<S>, T3>, T4 : FromContextPart<ToolCallContext<S>, T4>, T5 : FromContextPart<ToolCallContext<S>, T5>, T6 : FromContextPart<ToolCallContext<S>, T6>, T7 : FromContextPart<ToolCallContext<S>, T7>, T8 : FromContextPart<ToolCallContext<S>, T8>, T9 : FromContextPart<ToolCallContext<S>, T9>, T10 : FromContextPart<ToolCallContext<S>, T10>, T11 : FromContextPart<ToolCallContext<S>, T11>, T12 : FromContextPart<ToolCallContext<S>, T12>, T13 : FromContextPart<ToolCallContext<S>, T13>, T14 : FromContextPart<ToolCallContext<S>, T14>, T15 : FromContextPart<ToolCallContext<S>, T15>, R : IntoCallToolResult {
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
    return ready(this(T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, T13, T14, T15).intoCallToolResult()).boxed()
}
