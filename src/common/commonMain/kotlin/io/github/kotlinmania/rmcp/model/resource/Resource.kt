// port-lint: source model/resource.rs
package io.github.kotlinmania.rmcp.model.resource

import io.github.kotlinmania.rmcp.model.Icon
import io.github.kotlinmania.rmcp.model.annotated.Annotated
import io.github.kotlinmania.rmcp.model.meta.Meta

/**
 * Represents a resource in the extension with metadata
 */
public open class RawResource(
    /**
     * URI representing the resource location (e.g., "file:///path/to/file" or "str:///content")
     */
    public var uri: String,
    /**
     * Name of the resource
     */
    public var name: String,
    /**
     * Human-readable title of the resource
     */
    public var title: String?,
    /**
     * Optional description of the resource
     */
    public var description: String?,
    /**
     * MIME type of the resource content ("text" or "blob")
     */
    public var mimeType: String?,
    /**
     * The size of the raw resource content, in bytes (i.e., before base64 encoding or any tokenization), if known.
     *
     * This can be used by Hosts to display file sizes and estimate context window us
     */
    public var size: UInt?,
    /**
     * Optional list of icons for the resource
     */
    public var icons: List<Icon>?,
    /**
     * Optional additional metadata for this resource
     */
    public var meta: Meta?,
) {
    public open fun clone(): RawResource = RawResource(uri, name, title, description, mimeType, size, icons, meta)

    public companion object {
        /**
         * Creates a new Resource from a URI with explicit mime type
         */
        public fun new(uri: Any, name: Any): RawResource = RawResource(uri = uri.into(), name = name.into(), title = null, description = null, mimeType = null, size = null, icons = null, meta = null)
    }
}

public typealias Resource = Annotated<RawResource>

public open class RawResourceTemplate(
    public var uriTemplate: String,
    public var name: String,
    public var title: String?,
    public var description: String?,
    public var mimeType: String?,
    /**
     * Optional list of icons for the resource template
     */
    public var icons: List<Icon>?,
) {
    public open fun clone(): RawResourceTemplate = RawResourceTemplate(uriTemplate, name, title, description, mimeType, icons)

    public companion object
}

public typealias ResourceTemplate = Annotated<RawResourceTemplate>

public sealed class ResourceContents {
    public data class TextResourceContents(public var uri: String, public var mimeType: String?, public var text: String, public var meta: Meta?) : ResourceContents()
    public data class BlobResourceContents(public var uri: String, public var mimeType: String?, public var blob: String, public var meta: Meta?) : ResourceContents()

    public fun rustEquals(other: ResourceContents): Boolean = this == other

    public companion object {
        public fun text(text: Any, uri: Any): ResourceContents = ResourceContents.TextResourceContents(uri = uri.into(), mimeType = "text".into(), text = text.into(), meta = null)
    }
}
