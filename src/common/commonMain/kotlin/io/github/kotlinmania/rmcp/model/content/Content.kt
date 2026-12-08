// port-lint: source model/content.rs
package io.github.kotlinmania.rmcp.model.content

import io.github.kotlinmania.rmcp.model.ErrorData
import io.github.kotlinmania.rmcp.model.JsonObject
import io.github.kotlinmania.rmcp.model.annotated.Annotated
import io.github.kotlinmania.rmcp.model.meta.Meta
import io.github.kotlinmania.rmcp.model.resource.RawResource
import io.github.kotlinmania.rmcp.model.resource.ResourceContents
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

// Content sent around agents, extensions, and LLMs
// The various content types can be display to humans but also understood by models
// They include optional annotations used to help inform agent usage

public open class RawTextContent(
    public var text: String,
    /**
     * Optional protocol-level metadata for this content block
     */
    public var meta: Meta?,
) {
    public open fun clone(): RawTextContent = RawTextContent(text, meta)

    public companion object
}

public typealias TextContent = Annotated<RawTextContent>

public open class RawImageContent(
    /**
     * The base64-encoded image
     */
    public var data: String,
    public var mimeType: String,
    /**
     * Optional protocol-level metadata for this content block
     */
    public var meta: Meta?,
) {
    public open fun clone(): RawImageContent = RawImageContent(data, mimeType, meta)

    public companion object
}

public typealias ImageContent = Annotated<RawImageContent>

public open class RawEmbeddedResource(
    /**
     * Optional protocol-level metadata for this content block
     */
    public var meta: Meta?,
    public var resource: ResourceContents,
) {
    public open fun clone(): RawEmbeddedResource = RawEmbeddedResource(meta, resource)

    public companion object
}

public typealias EmbeddedResource = Annotated<RawEmbeddedResource>

public fun EmbeddedResource.getText(): String =
    when (val matchVal = this.resource) {
        is ResourceContents.TextResourceContents -> {
            val text = matchVal.text
            text.clone()
        }
        else -> ""
    }

public open class RawAudioContent(
    public var data: String,
    public var mimeType: String,
) {
    public open fun clone(): RawAudioContent = RawAudioContent(data, mimeType)

    public companion object
}

public typealias AudioContent = Annotated<RawAudioContent>

/**
 * Tool call request from assistant (SEP-1577).
 */
public open class ToolUseContent(
    /**
     * Unique identifier for this tool call
     */
    public var id: String,
    /**
     * Name of the tool to call
     */
    public var name: String,
    /**
     * Input arguments for the tool
     */
    public var input: JsonObject,
    /**
     * Optional metadata (preserved for caching)
     */
    public var meta: Meta?,
) {
    public open fun clone(): ToolUseContent = ToolUseContent(id, name, input, meta)

    public companion object {
        public fun new(id: Any, name: Any, input: JsonObject): ToolUseContent = ToolUseContent(id = id.into(), name = name.into(), input = input, meta = null)
    }
}

/**
 * Tool execution result in user message (SEP-1577).
 */
public open class ToolResultContent internal constructor(
    /**
     * Optional metadata
     */
    public var meta: Meta?,
    /**
     * ID of the corresponding tool use
     */
    public var toolUseId: String,
    contentCtorArg: List<Content>,
    /**
     * Optional structured result
     */
    public var structuredContent: JsonObject?,
    /**
     * Whether tool execution failed
     */
    public var isError: Boolean?,
) {
    /**
     * Content blocks returned by the tool
     */
    public var content: List<Content> = contentCtorArg
        internal set

    public open fun clone(): ToolResultContent = ToolResultContent(meta, toolUseId, content, structuredContent, isError)

    public companion object {
        public operator fun invoke(
            meta: Meta?,
            toolUseId: String,
            content: List<Content>,
            structuredContent: JsonObject?,
            isError: Boolean?,
        ): ToolResultContent = ToolResultContent(
            meta = meta,
            toolUseId = toolUseId,
            contentCtorArg = content,
            structuredContent = structuredContent,
            isError = isError,
        )

        public fun new(toolUseId: Any, content: List<Content>): ToolResultContent = ToolResultContent(meta = null, toolUseId = toolUseId.into(), content = content, structuredContent = null, isError = null)

        public fun error(toolUseId: Any, content: List<Content>): ToolResultContent = ToolResultContent(meta = null, toolUseId = toolUseId.into(), content = content, structuredContent = null, isError = true)
    }
}

public sealed class RawContent {
    public data class Text(public var value: RawTextContent) : RawContent()
    public data class Image(public var value: RawImageContent) : RawContent()
    public data class Resource(public var value: RawEmbeddedResource) : RawContent()
    public data class Audio(public var value: RawAudioContent) : RawContent()
    public data class ResourceLink(public var value: RawResource) : RawContent()

    public fun rustEquals(other: RawContent): Boolean = this == other

    /**
     * Get the text content if this is a TextContent variant
     */
    public open fun asText(): RawTextContent? =
        when (this) {
            is RawContent.Text -> {
                val (text) = this as RawContent.Text
                text
            }
            else -> null
        }

    /**
     * Get the image content if this is an ImageContent variant
     */
    public open fun asImage(): RawImageContent? =
        when (this) {
            is RawContent.Image -> {
                val (image) = this as RawContent.Image
                image
            }
            else -> null
        }

    /**
     * Get the resource content if this is an ImageContent variant
     */
    public open fun asResource(): RawEmbeddedResource? =
        when (this) {
            is RawContent.Resource -> {
                val (resource) = this as RawContent.Resource
                resource
            }
            else -> null
        }

    /**
     * Get the resource link if this is a ResourceLink variant
     */
    public open fun asResourceLink(): RawResource? =
        when (this) {
            is RawContent.ResourceLink -> {
                val (link) = this as RawContent.ResourceLink
                link
            }
            else -> null
        }

    public companion object {
        public fun <S : Serialize> json(json: S): Result<RawContent, ErrorData> {
            val json1 =
                when (val tryResult = toString(json).mapErr({ e ->
                    ErrorData.internalError("fail to serialize response to json", json("reason", e, toString))
                })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RawContent, ErrorData>(tryResult.errValue()) }
            return Result.Ok<RawContent, ErrorData>(RawContent.Text(json1))
        }

        public fun text(text: String): RawContent = RawContent.Text(RawTextContent(text = text, meta = null))

        public fun image(data: String, mimeType: String): RawContent = RawContent.Image(RawImageContent(data = data, mimeType = mimeType, meta = null))

        public fun resource(resource: ResourceContents): RawContent = RawContent.Resource(RawEmbeddedResource(meta = null, resource = resource))

        public fun embeddedText(uri: String, content: String): RawContent = RawContent.Resource(RawEmbeddedResource(meta = null, resource = ResourceContents.TextResourceContents(uri = uri, mimeType = "text".toString(), text = content, meta = null)))

        /**
         * Create a resource link content
         */
        public fun resourceLink(resource: RawResource): RawContent = RawContent.ResourceLink(resource)
    }
}

public typealias Content = Annotated<RawContent>

public fun Content.Companion.text(text: String): Content = RawContent.Text(text).noAnnotation()

public fun Content.Companion.image(data: String, mimeType: String): Content = RawContent.Image(data, mimeType).noAnnotation()

public fun Content.Companion.resource(resource: ResourceContents): Content = RawContent.Resource(resource).noAnnotation()

public fun Content.Companion.embeddedText(uri: String, content: String): Content = RawContent.embeddedText(uri, content).noAnnotation()

public fun <S : Serialize> Content.Companion.json(json: S): Result<Content, ErrorData> = RawContent.json(json).map({ c -> c.noAnnotation() })

/**
 * Create a resource link content
 */
public fun Content.Companion.resourceLink(resource: RawResource): Content = RawContent.ResourceLink(resource).noAnnotation()

public open class JsonContent<S : Serialize>(
    public var value: S,
) {
    public var field0: S
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): JsonContent<S> = JsonContent(value)

    public companion object
}

/**
 * Types that can be converted into a list of contents
 */
public interface IntoContents {
    public fun intoContents(): List<Content>
}

public fun Content.intoContents(): List<Content> = mutableListOf(this)

public fun String.intoContents(): List<Content> = mutableListOf(Annotated.text(this))

public fun Unit.intoContents(): List<Content> = mutableListOf()
