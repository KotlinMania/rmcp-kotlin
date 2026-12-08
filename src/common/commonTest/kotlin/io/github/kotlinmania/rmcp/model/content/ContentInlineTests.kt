// port-lint: tests model/content.rs
package io.github.kotlinmania.rmcp.model.content

import io.github.kotlinmania.rmcp.resource.RawResource
import io.github.kotlinmania.rustlang.core.result.Result

// Content sent around agents, extensions, and LLMs
// The various content types can be display to humans but also understood by models
// They include optional annotations used to help inform agent usage

public class ContentInlineTests {
    @kotlin.test.Test
    public fun testImageContentSerialization() {
        val imageContent = RawImageContent(data = "base64data".toString(), mimeType = "image/png".toString(), meta = null)
        val json = serdejson.toString(imageContent).unwrap()
        println("ImageContent JSON: $json")
        // Verify it contains mimeType (camelCase) not mimeType (snakeCase)
        check(json.contains("mimeType"))
        check(!json.contains("mime_type"))
    }

    @kotlin.test.Test
    public fun testAudioContentSerialization() {
        val audioContent = RawAudioContent(data = "base64audiodata".toString(), mimeType = "audio/wav".toString())
        val json = serdejson.toString(audioContent).unwrap()
        println("AudioContent JSON: $json")
        // Verify it contains mimeType (camelCase) not mimeType (snakeCase)
        check(json.contains("mimeType"))
        check(!json.contains("mime_type"))
    }

    @kotlin.test.Test
    public fun testResourceLinkSerialization() {
        val resourceLink = RawContent.ResourceLink(RawResource(uri = "file:///test.txt".toString(), name = "test.txt".toString(), title = null, description = "A test file".toString(), mimeType = "text/plain".toString(), size = 100, icons = null, meta = null))
        val json = serdejson.toString(resourceLink).unwrap()
        println("ResourceLink JSON: $json")
        // Verify it contains the correct type tag
        check(json.contains("\"type\":\"resource_link\""))
        check(json.contains("\"uri\":\"file:///test.txt\""))
        check(json.contains("\"name\":\"test.txt\""))
    }

    @kotlin.test.Test
    public fun testResourceLinkDeserialization() {
        val json = "{\n            \"type\": \"resource_link\",\n            \"uri\": \"file:///example.txt\",\n            \"name\": \"example.txt\",\n            \"description\": \"Example file\",\n            \"mimeType\": \"text/plain\"\n        }"
        val content: RawContent = serdejson.fromStr(json).unwrap()
        if (content is RawContent.ResourceLink) {
            val (resource) = content
            check(resource.uri == "file:///example.txt")
            check(resource.name == "example.txt")
            check(resource.description == "Example file".toString())
            check(resource.mimeType == "text/plain".toString())
        } else {
            error("Expected ResourceLink variant")
        }
    }
}
