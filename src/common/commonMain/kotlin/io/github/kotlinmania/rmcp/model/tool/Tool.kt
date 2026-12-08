// port-lint: source model/tool.rs
package io.github.kotlinmania.rmcp.model.tool

import io.github.kotlinmania.rmcp.handler.server.common.schemaForOutput
import io.github.kotlinmania.rmcp.handler.server.common.schemaForType
import io.github.kotlinmania.rmcp.model.Icon
import io.github.kotlinmania.rmcp.model.JsonObject
import io.github.kotlinmania.rmcp.model.meta.Meta
import io.github.kotlinmania.rustlang.core.clone.clone

/**
 * A tool that can be used by a model.
 */
public open class Tool(
    /**
     * The name of the tool
     */
    public var name: String,
    /**
     * A human-readable title for the tool
     */
    public var title: String?,
    /**
     * A description of what the tool does
     */
    public var description: String?,
    /**
     * A JSON Schema object defining the expected parameters for the tool
     */
    public var inputSchema: JsonObject,
    /**
     * An optional JSON Schema object defining the structure of the tool's output
     */
    public var outputSchema: JsonObject?,
    /**
     * Optional additional tool information.
     */
    public var annotations: ToolAnnotations?,
    /**
     * Execution-related configuration including task support mode.
     */
    public var execution: ToolExecution?,
    /**
     * Optional list of icons for the tool
     */
    public var icons: List<Icon>?,
    /**
     * Optional additional metadata for this tool
     */
    public var meta: Meta?,
) {
    public open fun clone(): Tool = Tool(name, title, description, inputSchema, outputSchema, annotations, execution, icons, meta)

    public open fun annotate(annotations: ToolAnnotations): Tool = this.copy(annotations = annotations)

    /**
     * Set the execution configuration for this tool.
     */
    public open fun withExecution(execution: ToolExecution): Tool = this.copy(execution = execution)

    /**
     * Returns the task support mode for this tool.
     *
     * Returns `TaskSupport.Forbidden` if not explicitly set.
     */
    public open fun taskSupport(): TaskSupport = this.execution?.let({ e -> e.taskSupport }).unwrapOrDefault()

    /**
     * Set the output schema using a type that implements JsonSchema
     *
     * # Panics
     *
     * Panics if the generated schema does not have root type "object" as required by MCP specification.
     */
    public open fun <T : JsonSchema> withOutputSchema(): Tool {
        val schema = schemaForOutput<T>().unwrapOrElse({ e -> error("Invalid output schema for tool '${this.name}': $e") })
        this.outputSchema = schema
        return this
    }

    /**
     * Set the input schema using a type that implements JsonSchema
     */
    public open fun <T : JsonSchema> withInputSchema(): Tool {
        this.inputSchema = schemaForType<T>()
        return this
    }

    /**
     * Get the schema as json value
     */
    public open fun schemaAsJsonValue(): Value = Value.Object(this.inputSchema.asRef().clone())

    public companion object {
        /**
         * Create a new tool with the given name and description
         */
        public fun new(name: String, description: String, inputSchema: JsonObject): Tool = Tool(name = name, title = null, description = description, inputSchema = inputSchema, outputSchema = null, annotations = null, execution = null, icons = null, meta = null)
    }
}

/**
 * Per-tool task support mode as defined in the MCP specification.
 *
 * This enum indicates whether a tool supports task-based invocation,
 * allowing clients to know how to properly call the tool.
 *
 * See [Tool-Level Negotiation](https://modelcontextprotocol.io/specification/2025-11-25/basic/utilities/tasks#tool-level-negotiation).
 */
public sealed class TaskSupport {
    /**
     * Clients MUST NOT invoke this tool as a task (default behavior).
     */
    public data object Forbidden : TaskSupport()
    /**
     * Clients MAY invoke this tool as either a task or a normal call.
     */
    public data object Optional : TaskSupport()
    /**
     * Clients MUST invoke this tool as a task.
     */
    public data object Required : TaskSupport()

    public fun rustEquals(other: TaskSupport): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Forbidden -> 0
        Optional -> 1
        Required -> 2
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
 * Execution-related configuration for a tool.
 *
 * This struct contains settings that control how a tool should be executed,
 * including task support configuration.
 */
public open class ToolExecution(
    /**
     * Indicates whether this tool supports task-based invocation.
     *
     * When not present or set to `Forbidden`, clients MUST NOT invoke this tool as a task.
     * When set to `Optional`, clients MAY invoke this tool as a task or normal call.
     * When set to `Required`, clients MUST invoke this tool as a task.
     */
    public var taskSupport: TaskSupport?,
) {
    public open fun clone(): ToolExecution = ToolExecution(taskSupport)

    /**
     * Set the task support mode.
     */
    public open fun withTaskSupport(taskSupport: TaskSupport): ToolExecution {
        this.taskSupport = taskSupport
        return this
    }

    public companion object {
        /**
         * Create a new empty ToolExecution configuration.
         */
        public fun new(): ToolExecution = ToolExecution.default()
    }
}

/**
 * Additional properties describing a Tool to clients.
 *
 * NOTE: all properties in ToolAnnotations are **hints**.
 * They are not guaranteed to provide a faithful description of
 * tool behavior (including descriptive properties like `title`).
 *
 * Clients should never make tool use decisions based on ToolAnnotations
 * received from untrusted servers.
 */
public open class ToolAnnotations(
    /**
     * A human-readable title for the tool.
     */
    public var title: String?,
    /**
     * If true, the tool does not modify its environment.
     *
     * Default: false
     */
    public var readOnlyHint: Boolean?,
    /**
     * If true, the tool may perform destructive updates to its environment.
     * If false, the tool performs only additive updates.
     *
     * (This property is meaningful only when `readOnlyHint == false`)
     *
     * Default: true
     * A human-readable description of the tool's purpose.
     */
    public var destructiveHint: Boolean?,
    /**
     * If true, calling the tool repeatedly with the same arguments
     * will have no additional effect on the its environment.
     *
     * (This property is meaningful only when `readOnlyHint == false`)
     *
     * Default: false.
     */
    public var idempotentHint: Boolean?,
    /**
     * If true, this tool may interact with an "open world" of external
     * entities. If false, the tool's domain of interaction is closed.
     * For example, the world of a web search tool is open, whereas that
     * of a memory tool is not.
     *
     * Default: true
     */
    public var openWorldHint: Boolean?,
) {
    public open fun clone(): ToolAnnotations = ToolAnnotations(title, readOnlyHint, destructiveHint, idempotentHint, openWorldHint)

    public open fun readOnly(readOnly: Boolean): ToolAnnotations = this.copy(readOnlyHint = readOnly)

    public open fun destructive(destructive: Boolean): ToolAnnotations = this.copy(destructiveHint = destructive)

    public open fun idempotent(idempotent: Boolean): ToolAnnotations = this.copy(idempotentHint = idempotent)

    public open fun openWorld(openWorld: Boolean): ToolAnnotations = this.copy(openWorldHint = openWorld)

    /**
     * If not set, defaults to true.
     */
    public open fun isDestructive(): Boolean = (this.destructiveHint ?: true)

    /**
     * If not set, defaults to false.
     */
    public open fun isIdempotent(): Boolean = (this.idempotentHint ?: false)

    public companion object {
        public fun new(): ToolAnnotations = ToolAnnotations.default()

        public fun withTitle(title: String): ToolAnnotations = ToolAnnotations.default().copy(title = title)
    }
}
