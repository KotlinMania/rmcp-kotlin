// port-lint: tests model/resource.rs
package io.github.kotlinmania.rmcp.model.resource

import io.github.kotlinmania.rmcp.model.Icon

public class ResourceInlineTests {
    @kotlin.test.Test
    public fun testResourceSerialization() {
        val resource = RawResource(uri = "file:///test.txt".toString(), title = null, name = "test".toString(), description = "Test resource".toString(), mimeType = "text/plain".toString(), size = 100, icons = null, meta = null)
        val json = serdejson.toString(resource).unwrap()
        println("Serialized JSON: $json")
        // Verify it contains mimeType (camelCase) not mimeType (snakeCase)
        check(json.contains("mimeType"))
        check(!json.contains("mime_type"))
    }

    @kotlin.test.Test
    public fun testResourceContentsSerialization() {
        val textContents = ResourceContents.TextResourceContents(uri = "file:///test.txt".toString(), mimeType = "text/plain".toString(), text = "Hello world".toString(), meta = null)
        val json = serdejson.toString(textContents).unwrap()
        println("ResourceContents JSON: $json")
        // Verify it contains mimeType (camelCase) not mimeType (snakeCase)
        check(json.contains("mimeType"))
        check(!json.contains("mime_type"))
    }

    @kotlin.test.Test
    public fun testResourceTemplateWithIcons() {
        val resourceTemplate = RawResourceTemplate(uriTemplate = "file:///{path}".toString(), name = "template".toString(), title = "Test Template".toString(), description = "A test resource template".toString(), mimeType = "text/plain".toString(), icons = mutableListOf(Icon(src = "https://example.com/icon.png".toString(), mimeType = "image/png".toString(), sizes = mutableListOf("48x48".toString()))))
        val json = serdejson.toValue(resourceTemplate).unwrap()
        check(json["icons"].isArray())
        check(json["icons"][0]["src"] == "https://example.com/icon.png")
        check(json["icons"][0]["sizes"][0] == "48x48")
    }

    @kotlin.test.Test
    public fun testResourceTemplateWithoutIcons() {
        val resourceTemplate = RawResourceTemplate(uriTemplate = "file:///{path}".toString(), name = "template".toString(), title = null, description = null, mimeType = null, icons = null)
        val json = serdejson.toValue(resourceTemplate).unwrap()
        check(json.get("icons") == null)
    }
}
