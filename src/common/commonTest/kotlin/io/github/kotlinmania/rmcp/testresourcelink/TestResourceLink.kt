// port-lint: tests tests/test_resource_link.rs
package io.github.kotlinmania.rmcp.testresourcelink

import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public class TestResourceLinkTests {
    @kotlin.test.Test
    public fun testResourceLinkInToolResult() {
        // Test creating a tool result with resource links
        val resource = RawResource.new("file:///test/file.txt", "test.txt")
        // Create a tool result with a resource link
        val result = CallToolResult.success(mutableListOf(Content.text("Found a file"), Content.resourceLink(resource)))
        // Serialize to JSON to verify format
        val json = toStringPretty(result).unwrap()
        println("Tool result with resource link:\n$json")
        // Verify JSON contains expected structure
        check(json.contains("\"type\":\"resource_link\"") || json.contains("\"type\": \"resource_link\""))
        check(json.contains("\"uri\":\"file:///test/file.txt\"") || json.contains("\"uri\": \"file:///test/file.txt\""))
        check(json.contains("\"name\":\"test.txt\"") || json.contains("\"name\": \"test.txt\""))
        // Test deserialization
        val deserialized: CallToolResult = fromStr(json).unwrap()
        check(deserialized.content.len() == 2)
        // Check the text content
        check(deserialized.content[0].asText() != null)
        // Check the resource link
        val resourceLink = deserialized.content[1].asResourceLink().expect("Expected resource link in content[1]")
        check(resourceLink.uri == "file:///test/file.txt")
        check(resourceLink.name == "test.txt")
    }

    @kotlin.test.Test
    public fun testResourceLinkWithFullMetadata() {
        val resource = RawResource.new("https://example.com/data.json", "API Data")
        resource.description = "JSON data from external API".toString()
        resource.mimeType = "application/json".toString()
        resource.size = 1024
        val result = CallToolResult.success(mutableListOf(Content.resourceLink(resource)))
        val json = toString(result).unwrap()
        val deserialized: CallToolResult = fromStr(json).unwrap()
        val resourceLink = deserialized.content[0].asResourceLink().expect("Expected resource link")
        check(resourceLink.uri == "https://example.com/data.json")
        check(resourceLink.name == "API Data")
        check(resourceLink.description == "JSON data from external API".toString())
        check(resourceLink.mimeType == "application/json".toString())
        check(resourceLink.size == 1024)
    }

    @kotlin.test.Test
    public fun testMixedContentTypes() {
        // Test that resource links can be mixed with other content types
        val resource = RawResource.new("file:///doc.pdf", "Document")
        val result = CallToolResult.success(mutableListOf(Content.text("Processing complete"), Content.resourceLink(resource), Content.embeddedText("memo://result", "Analysis results here")))
        check(result.content.len() == 3)
        check(result.content[0].asText() != null)
        check(result.content[1].asResourceLink() != null)
        check(result.content[2].asResource() != null)
    }
}
