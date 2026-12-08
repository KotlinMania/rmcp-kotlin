// port-lint: source model/prompt.rs
package io.github.kotlinmania.rmcp.model.prompt

import io.github.kotlinmania.rmcp.model.Icon
import io.github.kotlinmania.rmcp.model.annotated.Annotations
import io.github.kotlinmania.rmcp.model.content.EmbeddedResource
import io.github.kotlinmania.rmcp.model.content.ImageContent
import io.github.kotlinmania.rmcp.model.content.RawEmbeddedResource
import io.github.kotlinmania.rmcp.model.content.RawImageContent
import io.github.kotlinmania.rmcp.model.meta.Meta
import io.github.kotlinmania.rmcp.model.resource.ResourceContents

/**
 * A prompt that can be used to generate text from a model
 */
public open class Prompt(
    /**
     * The name of the prompt
     */
    public var name: String,
    public var title: String?,
    /**
     * Optional description of what the prompt does
     */
    public var description: String?,
    /**
     * Optional arguments that can be passed to customize the prompt
     */
    public var arguments: List<PromptArgument>?,
    /**
     * Optional list of icons for the prompt
     */
    public var icons: List<Icon>?,
    /**
     * Optional additional metadata for this prompt
     */
    public var meta: Meta?,
) {
    public open fun clone(): Prompt = Prompt(name, title, description, arguments, icons, meta)

    public companion object {
        /**
         * Create a new prompt with the given name, description and arguments
         */
        public fun new(name: String, description: String?, arguments: List<PromptArgument>?): Prompt = Prompt(name = name, title = null, description = description?.let(Into::into), arguments = arguments, icons = null, meta = null)
    }
}

/**
 * Represents a prompt argument that can be passed to customize the prompt
 */
public open class PromptArgument(
    /**
     * The name of the argument
     */
    public var name: String,
    /**
     * A human-readable title for the argument
     */
    public var title: String?,
    /**
     * A description of what the argument is used for
     */
    public var description: String?,
    /**
     * Whether this argument is required
     */
    public var required: Boolean?,
) {
    public open fun clone(): PromptArgument = PromptArgument(name, title, description, required)

    public companion object
}

/**
 * Represents the role of a message sender in a prompt conversation
 */
public sealed class PromptMessageRole {
    public data object User : PromptMessageRole()
    public data object Assistant : PromptMessageRole()

    public fun rustEquals(other: PromptMessageRole): Boolean = this == other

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
 * Content types that can be included in prompt messages
 */
public sealed class PromptMessageContent {
    /**
     * Plain text content
     */
    public data class Text(public var text: String) : PromptMessageContent()
    /**
     * Image content with base64-encoded data
     */
    public data class Image(public var image: ImageContent) : PromptMessageContent()
    /**
     * Embedded server-side resource
     */
    public data class Resource(public var resource: EmbeddedResource) : PromptMessageContent()
    /**
     * A link to a resource that can be fetched separately
     */
    public data class ResourceLink(public var link: io.github.kotlinmania.rmcp.model.resource.Resource) : PromptMessageContent()

    public fun rustEquals(other: PromptMessageContent): Boolean = this == other

    public companion object {
        public fun text(text: Any): PromptMessageContent = PromptMessageContent.Text(text = text.into())

        /**
         * Create a resource link content
         */
        public fun resourceLink(resource: io.github.kotlinmania.rmcp.model.resource.Resource): PromptMessageContent = PromptMessageContent.ResourceLink(link = resource)
    }
}

/**
 * A message in a prompt conversation
 */
public open class PromptMessage(
    /**
     * The role of the message sender
     */
    public var role: PromptMessageRole,
    /**
     * The content of the message
     */
    public var content: PromptMessageContent,
) {
    public open fun clone(): PromptMessage = PromptMessage(role, content)

    public companion object {
        /**
         * Create a new text message with the given role and text content
         */
        public fun newText(role: PromptMessageRole, text: String): PromptMessage = PromptMessage(role = role, content = PromptMessageContent.Text(text = text))

        /**
         * Create a new image message. `meta` and `annotations` are optional.
         */
        public fun newImage(role: PromptMessageRole, data: List<UByte>, mimeType: String, meta: Meta?, annotations: Annotations?): PromptMessage {
            val base64 = BASE64_STANDARD.encode(data)
            return PromptMessage(role = role, content = PromptMessageContent.Image(image = RawImageContent(data = base64, mimeType = mimeType.into(), meta = meta).optionalAnnotate(annotations)))
        }

        /**
         * Create a new resource message. `resourceMeta`, `resourceContentMeta`, and `annotations` are optional.
         */
        public fun newResource(role: PromptMessageRole, uri: String, mimeType: String?, text: String?, resourceMeta: Meta?, resourceContentMeta: Meta?, annotations: Annotations?): PromptMessage {
            val resourceContents =
                when (text) {
                    null -> ResourceContents.BlobResourceContents(uri = uri, mimeType = mimeType, blob = "", meta = resourceContentMeta)
                    else -> {
                        val t = text
                        ResourceContents.TextResourceContents(uri = uri, mimeType = mimeType, text = t, meta = resourceContentMeta)
                    }
                }
            return PromptMessage(role = role, content = PromptMessageContent.Resource(resource = RawEmbeddedResource(meta = resourceMeta, resource = resourceContents).optionalAnnotate(annotations)))
        }

        /**
         * Note: PromptMessage text content does not carry protocol-level _meta per current schema.
         * This function exists for API symmetry but ignores the meta parameter.
         */
        public fun newTextWithMeta(role: PromptMessageRole, text: String, meta: Meta?): PromptMessage = PromptMessage.newText(role, text)

        /**
         * Create a new resource link message
         */
        public fun newResourceLink(role: PromptMessageRole, resource: io.github.kotlinmania.rmcp.model.resource.Resource): PromptMessage = PromptMessage(role = role, content = PromptMessageContent.ResourceLink(link = resource))
    }
}
