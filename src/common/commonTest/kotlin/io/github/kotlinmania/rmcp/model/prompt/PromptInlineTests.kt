// port-lint: tests model/prompt.rs
package io.github.kotlinmania.rmcp.model.prompt

import io.github.kotlinmania.rmcp.model.content.RawImageContent
import io.github.kotlinmania.rmcp.resource.RawResource
import io.github.kotlinmania.rustlang.core.result.Result

public class PromptInlineTests {
    @kotlin.test.Test
    public fun testPromptMessageImageSerialization() {
        val imageContent = RawImageContent(data = "base64data".toString(), mimeType = "image/png".toString(), meta = null)
        val json = serdejson.toString(imageContent).unwrap()
        println("PromptMessage ImageContent JSON: $json")
        // Verify it contains mimeType (camelCase) not mimeType (snakeCase)
        check(json.contains("mimeType"))
        check(!json.contains("mime_type"))
    }

    @kotlin.test.Test
    public fun testPromptMessageResourceLinkSerialization() {
        val resource = RawResource.new("file:///test.txt", "test.txt")
        val message = PromptMessage.newResourceLink(PromptMessageRole.User, resource.noAnnotation())
        val json = serdejson.toString(message).unwrap()
        println("PromptMessage with ResourceLink JSON: $json")
        // Verify it contains the correct type tag
        check(json.contains("\"type\":\"resource_link\""))
        check(json.contains("\"uri\":\"file:///test.txt\""))
        check(json.contains("\"name\":\"test.txt\""))
    }

    @kotlin.test.Test
    public fun testPromptMessageContentResourceLinkDeserialization() {
        val json = "{\n            \"type\": \"resource_link\",\n            \"uri\": \"file:///example.txt\",\n            \"name\": \"example.txt\",\n            \"description\": \"Example file\",\n            \"mimeType\": \"text/plain\"\n        }"
        val content: PromptMessageContent = serdejson.fromStr(json).unwrap()
        if (content is PromptMessageContent.ResourceLink) {
            val link = content.link
            check(link.uri == "file:///example.txt")
            check(link.name == "example.txt")
            check(link.description == "Example file".toString())
            check(link.mimeType == "text/plain".toString())
        } else {
            error("Expected ResourceLink variant")
        }
    }
}
