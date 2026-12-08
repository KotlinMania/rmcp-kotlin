// port-lint: source model/capabilities.rs
package io.github.kotlinmania.rmcp.model.capabilities

import io.github.kotlinmania.rmcp.model.JsonObject

public typealias ExperimentalCapabilities = MutableMap<String, JsonObject>

/**
 * MCP extension capabilities map.
 *
 * Keys are extension identifiers in the format `( vendor - prefix ) / ( extension - name )`
 * (e.g., `io.modelcontextprotocol / ui`, `io.modelcontextprotocol / oauth - client - credentials`).
 * Values are per-extension settings objects. An empty object indicates support with no settings.
 *
 * # Example
 *
 * ```kotlin
 * import rmcp.model.ExtensionCapabilities
 * import serdejson.json
 *
 * var extensions = ExtensionCapabilities.new()
 * extensions.insert("io.modelcontextprotocol/ui".toString(), fromValue(json("mimeTypes", "text/html;profile=mcp-app")).unwrap())
 * ```
 */
public typealias ExtensionCapabilities = MutableMap<String, JsonObject>

public open class PromptsCapability(
    public var listChanged: Boolean?,
) {
    public open fun clone(): PromptsCapability = PromptsCapability(listChanged)

    public companion object
}

public open class ResourcesCapability(
    public var subscribe: Boolean?,
    public var listChanged: Boolean?,
) {
    public open fun clone(): ResourcesCapability = ResourcesCapability(subscribe, listChanged)

    public companion object
}

public open class ToolsCapability(
    public var listChanged: Boolean?,
) {
    public open fun clone(): ToolsCapability = ToolsCapability(listChanged)

    public companion object
}

public open class RootsCapabilities(
    public var listChanged: Boolean?,
) {
    public open fun clone(): RootsCapabilities = RootsCapabilities(listChanged)

    public companion object
}

/**
 * Task capabilities shared by client and server.
 */
public open class TasksCapability(
    public var requests: TaskRequestsCapability?,
    public var list: JsonObject?,
    public var cancel: JsonObject?,
) {
    public open fun clone(): TasksCapability = TasksCapability(requests, list, cancel)

    public open fun supportsList(): Boolean = this.list != null

    public open fun supportsCancel(): Boolean = this.cancel != null

    public open fun supportsToolsCall(): Boolean = this.requests?.let({ r -> r.tools.asRef() })?.let({ t -> t.call.asRef() }) != null

    public open fun supportsSamplingCreateMessage(): Boolean = this.requests?.let({ r -> r.sampling.asRef() })?.let({ s -> s.createMessage.asRef() }) != null

    public open fun supportsElicitationCreate(): Boolean = this.requests?.let({ r -> r.elicitation.asRef() })?.let({ e -> e.create.asRef() }) != null

    public companion object {
        /**
         * Default client tasks capability with sampling and elicitation support.
         */
        public fun clientDefault(): TasksCapability = TasksCapability(list = JsonObject.new(), cancel = JsonObject.new(), requests = TaskRequestsCapability(sampling = SamplingTaskCapability(createMessage = JsonObject.new()), elicitation = ElicitationTaskCapability(create = JsonObject.new()), tools = null))

        /**
         * Default server tasks capability with tools/call support.
         */
        public fun serverDefault(): TasksCapability = TasksCapability(list = JsonObject.new(), cancel = JsonObject.new(), requests = TaskRequestsCapability(sampling = null, elicitation = null, tools = ToolsTaskCapability(call = JsonObject.new())))
    }
}

/**
 * Request types that support task-augmented execution.
 */
public open class TaskRequestsCapability(
    public var sampling: SamplingTaskCapability?,
    public var elicitation: ElicitationTaskCapability?,
    public var tools: ToolsTaskCapability?,
) {
    public open fun clone(): TaskRequestsCapability = TaskRequestsCapability(sampling, elicitation, tools)

    public companion object
}

public open class SamplingTaskCapability(
    public var createMessage: JsonObject?,
) {
    public open fun clone(): SamplingTaskCapability = SamplingTaskCapability(createMessage)

    public companion object
}

public open class ElicitationTaskCapability(
    public var create: JsonObject?,
) {
    public open fun clone(): ElicitationTaskCapability = ElicitationTaskCapability(create)

    public companion object
}

public open class ToolsTaskCapability(
    public var call: JsonObject?,
) {
    public open fun clone(): ToolsTaskCapability = ToolsTaskCapability(call)

    public companion object
}

/**
 * Capability for handling elicitation requests from servers.
 * Elicitation allows servers to request interactive input from users during tool execution.
 * This capability indicates that a client can handle elicitation requests and present
 * appropriate UI to users for collecting the requested information.
 *
 * Capability for form mode elicitation.
 */
public open class FormElicitationCapability(
    /**
     * Whether the client supports JSON Schema validation for elicitation responses.
     * When true, the client will validate user input against the requestedSchema
     * before sending the response back to the server.
     */
    public var schemaValidation: Boolean?,
) {
    public open fun clone(): FormElicitationCapability = FormElicitationCapability(schemaValidation)

    public companion object
}

/**
 * Capability for URL mode elicitation.
 */
public open class UrlElicitationCapability {
    public open fun clone(): UrlElicitationCapability = UrlElicitationCapability()

    public companion object
}

/**
 * Elicitation allows servers to request interactive input from users during tool execution.
 * This capability indicates that a client can handle elicitation requests and present
 * appropriate UI to users for collecting the requested information.
 */
public open class ElicitationCapability(
    /**
     * Whether client supports form-based elicitation.
     */
    public var form: FormElicitationCapability?,
    /**
     * Whether client supports URL-based elicitation.
     */
    public var url: UrlElicitationCapability?,
) {
    public open fun clone(): ElicitationCapability = ElicitationCapability(form, url)

    public companion object
}

/**
 * Sampling capability with optional sub-capabilities (SEP-1577).
 */
public open class SamplingCapability(
    /**
     * Support for `tools` and `toolChoice` parameters
     */
    public var tools: JsonObject?,
    /**
     * Support for `includeContext` (soft-deprecated)
     */
    public var context: JsonObject?,
) {
    public open fun clone(): SamplingCapability = SamplingCapability(tools, context)

    public companion object
}

/**
 * # Builder
 * ```kotlin
 * val cap = ClientCapabilities.builder().enableExperimental().enableRoots().enableRootsListChanged().build()
 * ```
 */
public open class ClientCapabilities(
    public var experimental: ExperimentalCapabilities?,
    /**
     * Optional MCP extensions that the client supports (SEP-1724).
     * Keys are extension identifiers (e.g., `"io.modelcontextprotocol/ui"`),
     * values are per-extension settings objects. An empty object indicates
     * support with no settings.
     */
    public var extensions: ExtensionCapabilities?,
    public var roots: RootsCapabilities?,
    /**
     * Capability for LLM sampling requests (SEP-1577)
     */
    public var sampling: SamplingCapability?,
    /**
     * Capability to handle elicitation requests from servers for interactive user input
     */
    public var elicitation: ElicitationCapability?,
    public var tasks: TasksCapability?,
) {
    public open fun clone(): ClientCapabilities = ClientCapabilities(experimental, extensions, roots, sampling, elicitation, tasks)

    public companion object
}

/**
 * ## Builder
 * ```kotlin
 * val cap = ServerCapabilities.builder().enableLogging().enableExperimental().enablePrompts().enableResources().enableTools().enableToolListChanged().build()
 * ```
 */
public open class ServerCapabilities(
    public var experimental: ExperimentalCapabilities?,
    /**
     * Optional MCP extensions that the server supports (SEP-1724).
     * Keys are extension identifiers (e.g., `"io.modelcontextprotocol/apps"`),
     * values are per-extension settings objects. An empty object indicates
     * support with no settings.
     */
    public var extensions: ExtensionCapabilities?,
    public var logging: JsonObject?,
    public var completions: JsonObject?,
    public var prompts: PromptsCapability?,
    public var resources: ResourcesCapability?,
    public var tools: ToolsCapability?,
    public var tasks: TasksCapability?,
) {
    public open fun clone(): ServerCapabilities = ServerCapabilities(experimental, extensions, logging, completions, prompts, resources, tools, tasks)

    public companion object
}

public fun ServerCapabilitiesBuilder<ServerCapabilitiesBuilderState>.enableToolListChanged(e: Boolean = false, ext: Boolean = false, l: Boolean = false, c: Boolean = false, p: Boolean = false, r: Boolean = false, tasks: Boolean = false): ServerCapabilitiesBuilder<ServerCapabilitiesBuilderState> {
    when (val matchVal = this.tools.asMut()) {
        null -> {}
        else -> {
            val c = matchVal
            c.listChanged = true
        }
    }
    return this
}

public fun ServerCapabilitiesBuilder<ServerCapabilitiesBuilderState>.enablePromptsListChanged(e: Boolean = false, ext: Boolean = false, l: Boolean = false, c: Boolean = false, r: Boolean = false, t: Boolean = false, tasks: Boolean = false): ServerCapabilitiesBuilder<ServerCapabilitiesBuilderState> {
    when (val matchVal = this.prompts.asMut()) {
        null -> {}
        else -> {
            val c = matchVal
            c.listChanged = true
        }
    }
    return this
}

public fun ServerCapabilitiesBuilder<ServerCapabilitiesBuilderState>.enableResourcesListChanged(e: Boolean = false, ext: Boolean = false, l: Boolean = false, c: Boolean = false, p: Boolean = false, t: Boolean = false, tasks: Boolean = false): ServerCapabilitiesBuilder<ServerCapabilitiesBuilderState> {
    when (val matchVal = this.resources.asMut()) {
        null -> {}
        else -> {
            val c = matchVal
            c.listChanged = true
        }
    }
    return this
}

public fun ServerCapabilitiesBuilder<ServerCapabilitiesBuilderState>.enableResourcesSubscribe(e: Boolean = false, ext: Boolean = false, l: Boolean = false, c: Boolean = false, p: Boolean = false, t: Boolean = false, tasks: Boolean = false): ServerCapabilitiesBuilder<ServerCapabilitiesBuilderState> {
    when (val matchVal = this.resources.asMut()) {
        null -> {}
        else -> {
            val c = matchVal
            c.subscribe = true
        }
    }
    return this
}

public fun ClientCapabilitiesBuilder<ClientCapabilitiesBuilderState>.enableRootsListChanged(e: Boolean = false, ext: Boolean = false, s: Boolean = false, el: Boolean = false, tasks: Boolean = false): ClientCapabilitiesBuilder<ClientCapabilitiesBuilderState> {
    when (val matchVal = this.roots.asMut()) {
        null -> {}
        else -> {
            val c = matchVal
            c.listChanged = true
        }
    }
    return this
}

/**
 * Enable tool calling in sampling requests
 */
public fun ClientCapabilitiesBuilder<ClientCapabilitiesBuilderState>.enableSamplingTools(e: Boolean = false, ext: Boolean = false, r: Boolean = false, el: Boolean = false, tasks: Boolean = false): ClientCapabilitiesBuilder<ClientCapabilitiesBuilderState> {
    when (val matchVal = this.sampling.asMut()) {
        null -> {}
        else -> {
            val c = matchVal
            c.tools = JsonObject.default()
        }
    }
    return this
}

/**
 * Enable context inclusion in sampling (soft-deprecated)
 */
public fun ClientCapabilitiesBuilder<ClientCapabilitiesBuilderState>.enableSamplingContext(e: Boolean = false, ext: Boolean = false, r: Boolean = false, el: Boolean = false, tasks: Boolean = false): ClientCapabilitiesBuilder<ClientCapabilitiesBuilderState> {
    when (val matchVal = this.sampling.asMut()) {
        null -> {}
        else -> {
            val c = matchVal
            c.context = JsonObject.default()
        }
    }
    return this
}

/**
 * Enable JSON Schema validation for elicitation responses in form mode.
 * When enabled, the client will validate user input against the requestedSchema
 * before sending responses back to the server.
 */
public fun ClientCapabilitiesBuilder<ClientCapabilitiesBuilderState>.enableElicitationSchemaValidation(e: Boolean = false, ext: Boolean = false, r: Boolean = false, s: Boolean = false, tasks: Boolean = false): ClientCapabilitiesBuilder<ClientCapabilitiesBuilderState> {
    when (val matchVal = this.elicitation.asMut()) {
        null -> {}
        else -> {
            val c = matchVal
            c.form = FormElicitationCapability(schemaValidation = true)
        }
    }
    return this
}
