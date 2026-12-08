// port-lint: tests tests/test_resource_link_integration.rs
package io.github.kotlinmania.rmcp.testresourcelinkintegration

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public class TestResourceLinkIntegrationTests {
    @kotlin.test.Test
    public fun testToolAndPromptResourceLinkCompatibility() {
        // Create a resource that can be used in both tools and prompts
        val resource = RawResource.new("file:///shared/data.json", "Shared Data")
        val resourceAnnotated: Resource = resource.clone().noAnnotation()
        // Test 1: Tool returning a resource link
        val toolResult = CallToolResult.success(mutableListOf(Content.text("Found shared data"), Content.resourceLink(resource.clone())))
        val toolJson = toString(toolResult).unwrap()
        check(toolJson.contains("\"type\":\"resource_link\""))
        // Test 2: Prompt returning a resource link
        val promptMessage = PromptMessage.newResourceLink(PromptMessageRole.Assistant, resourceAnnotated.clone())
        val promptJson = toString(promptMessage).unwrap()
        check(promptJson.contains("\"type\":\"resource_link\""))
        // Test 3: Verify both serialize to the same resource link structure
        val toolContent = toolResult.content[1]
        val promptContent = promptMessage.content
        // Extract just the resource link parts
        val toolResourceJson = toValue(toolContent).unwrap()
        val promptResourceJson = toValue(promptContent).unwrap()
        // Both should have the same structure
        check(toolResourceJson.get("type")!! == promptResourceJson.get("type")!!)
        check(toolResourceJson.get("uri")!! == promptResourceJson.get("uri")!!)
        check(toolResourceJson.get("name")!! == promptResourceJson.get("name")!!)
    }

    @kotlin.test.Test
    public fun testResourceLinkRoundtrip() {
        // Test that resource links can be serialized and deserialized correctly
        // in both tool results and prompt messages
        val resource = RawResource.new("https://api.example.com/resource", "API Resource")
        resource.description = "External API resource".toString()
        resource.mimeType = "application/json".toString()
        resource.size = 2048
        // Test with tool result
        val toolResult = CallToolResult.success(mutableListOf(Content.resourceLink(resource.clone())))
        val toolJson = toString(toolResult).unwrap()
        val toolDeserialized: CallToolResult = fromStr(toolJson).unwrap()
        when (val matchVal = toolDeserialized.content[0].asResourceLink()) {
            null -> {
                error("Expected resource link in tool result")
            }
            else -> {
                val resourceLink = matchVal
                check(resourceLink.uri == "https://api.example.com/resource")
                check(resourceLink.name == "API Resource")
                check(resourceLink.description == "External API resource".toString())
                check(resourceLink.mimeType == "application/json".toString())
                check(resourceLink.size == 2048)
            }
        }
        // Test with prompt message
        val promptMessage = PromptMessage(role = PromptMessageRole.User, content = PromptMessageContent.resourceLink(resource.noAnnotation()))
        val promptJson = toString(promptMessage).unwrap()
        val promptDeserialized: PromptMessage = fromStr(promptJson).unwrap()
        when (val matchVal1 = promptDeserialized.content) {
            is PromptMessageContent.ResourceLink -> {
                val link = matchVal1.link
                check(link.uri == "https://api.example.com/resource")
                check(link.name == "API Resource")
                check(link.description == "External API resource".toString())
                check(link.mimeType == "application/json".toString())
                check(link.size == 2048)
            }
            else -> {
                error("Expected resource link in prompt message")
            }
        }
    }

    @kotlin.test.Test
    public fun testMixedContentInPromptsAndTools() {
        // Test that resource links can be mixed with other content types
        // in both prompts and tools
        val resource1 = RawResource.new("file:///doc1.md", "Document 1")
        val resource2 = RawResource.new("file:///doc2.md", "Document 2")
        // Tool with mixed content
        val toolResult = CallToolResult.success(mutableListOf(Content.text("Processing complete. Found documents:"), Content.resourceLink(resource1.clone()), Content.resourceLink(resource2.clone()), Content.embeddedText("summary://result", "Both documents processed successfully")))
        check(toolResult.content.len() == 4)
        check(toolResult.content[0].asText() != null)
        check(toolResult.content[1].asResourceLink() != null)
        check(toolResult.content[2].asResourceLink() != null)
        check(toolResult.content[3].asResource() != null)
        // Verify serialization includes all types
        val json = toString(toolResult).unwrap()
        check(json.contains("\"type\":\"text\""))
        check(json.contains("\"type\":\"resource_link\""))
        check(json.contains("\"type\":\"resource\""))
    }
}
