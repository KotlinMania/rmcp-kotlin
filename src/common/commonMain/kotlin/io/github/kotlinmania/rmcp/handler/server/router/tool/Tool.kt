// port-lint: source handler/server/router/tool.rs
package io.github.kotlinmania.rmcp.handler.server.router.tool

import io.github.kotlinmania.rmcp.handler.server.common.schemaForType
import io.github.kotlinmania.rmcp.handler.server.tool.CallToolHandler
import io.github.kotlinmania.rmcp.handler.server.tool.DynCallToolHandler
import io.github.kotlinmania.rmcp.handler.server.tool.ToolCallContext
import io.github.kotlinmania.rmcp.handler.server.toolnamevalidation.validateAndWarnToolName
import io.github.kotlinmania.rmcp.model.CallToolResult
import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.model.JsonObject
import io.github.kotlinmania.rmcp.model.obj
import io.github.kotlinmania.rmcp.model.tool.Tool
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.ops.arith.Add
import io.github.kotlinmania.rustlang.core.ops.arith.AddAssign
import io.github.kotlinmania.rustlang.core.result.Result

public typealias Item<S> = ToolRoute<S>

public typealias Output = Any

public open class ToolRoute<S>(
    public var call: DynCallToolHandler<S>,
    public var attr: Tool,
) : IntoToolRoute<S, Unit> {
    public open fun fmt(f: StringBuilder) {
        DebugStruct(f, "ToolRoute").field("name", this.attr.name).field("description", this.attr.description).field("input_schema", this.attr.inputSchema).finish()
    }

    public open fun clone(): ToolRoute<S> = ToolRoute(call = this.call.clone(), attr = this.attr.clone())

    public open fun name(): String = this.attr.name

    public override fun intoToolRoute(): ToolRoute<S> = this

    public companion object {
        public fun <S, C, A> new(attr: Any, call: C, cloneCFn: (C) -> C = { it }): ToolRoute<S> where C : CallToolHandler<S, A> =
            ToolRoute(call = { context: ToolCallContext<S> ->
                val call1 = cloneCFn(call)
                context.invoke(call1).boxed()
            }, attr = attr.into())

        public fun <S> newDyn(attr: Any, call: (ToolCallContext<S>) -> BoxFuture<Result<CallToolResult, ErrorData>>): ToolRoute<S> = ToolRoute(call = call, attr = attr.into())
    }
}

public interface IntoToolRoute<S, A> {
    public fun intoToolRoute(): ToolRoute<S>
}

public fun <S, C, A> Pair<T, C>.intoToolRoute(): ToolRoute<S> where C : CallToolHandler<S, A> = ToolRoute.new(this.first.into(), this.second)

public open class ToolAttrGenerateFunctionAdapter {
    public companion object
}

public fun <S> (() -> ToolRoute<S>).intoToolRoute(): ToolRoute<S> = (this)()

public interface CallToolHandlerExt<S, A, T> where T : CallToolHandler<S, A> {
    public fun name(name: Any): WithToolAttr<T, S, A>
}

public fun <C, S, A> C.name(name: Any): WithToolAttr<C, S, A> where C : CallToolHandler<S, A> = WithToolAttr(attr = Tool.new(name.into(), "", schemaForType<JsonObject>()), call = this, marker = Unit)

public open class WithToolAttr<C, S, A>(
    public var attr: Tool,
    public var call: C,
    public var marker: Unit,
) : IntoToolRoute<S, A> where C : CallToolHandler<S, A> {
    public override fun intoToolRoute(): ToolRoute<S> = ToolRoute.new(this.attr, this.call)

    public open fun description(description: Any): WithToolAttr<C, S, A> {
        this.attr.description = description.into()
        return this
    }

    public open fun <T : JsonSchema> parameters(): WithToolAttr<C, S, A> {
        this.attr.inputSchema = schemaForType<T>()
        return this
    }

    public open fun parametersValue(schema: Value): WithToolAttr<C, S, A> {
        this.attr.inputSchema = obj(schema).into()
        return this
    }

    public open fun annotation(annotation: Any): WithToolAttr<C, S, A> {
        this.attr.annotations = annotation.into()
        return this
    }

    public companion object
}

public open class ToolRouter<S>(
    public var map: MutableMap<String, ToolRoute<S>>,
    public var transparentWhenNotFound: Boolean,
) : Add<ToolRouter<S>, ToolRouter<S>>, AddAssign<ToolRouter<S>>, Iterable<ToolRoute<S>> {
    override fun iterator(): Iterator<ToolRoute<S>> = this.intoIter().iterator()

    public open fun clone(): ToolRouter<S> = ToolRouter(map = this.map.toMutableMap(), transparentWhenNotFound = this.transparentWhenNotFound)

    public open fun intoIter(): IntoValues<String, ToolRoute<S>> = this.map.intoValues()

    public open fun <R, A> withRoute(route: R): ToolRouter<S> where R : IntoToolRoute<S, A> {
        this.addRoute(route.intoToolRoute())
        return this
    }

    public open fun addRoute(item: ToolRoute<S>) {
        val newName = item.attr.name
        validateAndWarnToolName(newName)
        this.map.put(newName.clone(), item)
    }

    public open fun merge(other: ToolRouter<S>) {
        for (item in other.map.intoValues()) {
            this.addRoute(item)
        }
    }

    public open fun removeRoute(name: String) {
        this.map.remove(name)
    }

    public open fun hasRoute(name: String): Boolean = this.map.containsKey(name)

    public open fun call(context: ToolCallContext<S>): Result<CallToolResult, ErrorData> {
        val item = when (val tryResult = (this.map.get(context.name())?.let { Result.Ok<ToolRoute<S>, ErrorData>(it) } ?: Result.Err<ToolRoute<S>, ErrorData>(ErrorData.invalidParams("tool not found", null)))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CallToolResult, ErrorData>(tryResult.errValue()) }
        val result = when (val tryResult = (item.call)(context)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CallToolResult, ErrorData>(tryResult.errValue()) }
        return Result.Ok<CallToolResult, ErrorData>(result)
    }

    public open fun listAll(): List<Tool> = this.map.values().map({ item -> item.attr.clone() }).toMutableList()

    /**
     * Get a tool definition by name.
     *
     * Returns the tool if found, or `None` if no tool with the given name exists.
     */
    public open fun get(name: String): Tool? = this.map.get(name)?.let({ r -> r.attr })

    public override fun add(other: ToolRouter<S>): ToolRouter<S> {
        this.merge(other)
        return this
    }

    public open fun addAssign(other: ToolRouter<S>) {
        this.merge(other)
    }

    public companion object {
        public fun <S> default(): ToolRouter<S> = ToolRouter(map = mutableMapOf(), transparentWhenNotFound = false)

        public fun <S> new(): ToolRouter<S> = ToolRouter(map = mutableMapOf(), transparentWhenNotFound = false)
    }
}
