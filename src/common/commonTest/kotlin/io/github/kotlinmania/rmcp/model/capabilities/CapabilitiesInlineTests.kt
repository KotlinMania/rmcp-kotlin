// port-lint: tests model/capabilities.rs
package io.github.kotlinmania.rmcp.model.capabilities

import io.github.kotlinmania.rmcp.model.JsonObject
import io.github.kotlinmania.rustlang.core.result.Result

public class CapabilitiesInlineTests {
    @kotlin.test.Test
    public fun testBuilder() {
        val builder = ServerCapabilitiesBuilder.default().enableLogging().enableExperimental().enablePrompts().enableResources().enableTools().enableToolListChanged()
        check(builder.logging == JsonObject.default())
        check(builder.prompts == PromptsCapability.default())
        check(builder.resources == ResourcesCapability.default())
        check(builder.tools == ToolsCapability(listChanged = true))
        check(builder.experimental == ExperimentalCapabilities.default())
        val clientBuilder = ClientCapabilitiesBuilder.default().enableExperimental().enableRoots().enableRootsListChanged().enableSampling()
        check(clientBuilder.experimental == ExperimentalCapabilities.default())
        check(clientBuilder.roots == RootsCapabilities(listChanged = true))
    }

    @kotlin.test.Test
    public fun testTaskCapabilitiesDeserialization() {
        // Test deserializing from the MCP spec format
        val json = json("list", "cancel", "requests", "tools", "call")
        val tasks: TasksCapability = fromValue(json).unwrap()
        check(tasks.list != null)
        check(tasks.cancel != null)
        check(tasks.requests != null)
        val requests = tasks.requests!!
        check(requests.tools != null)
        check(requests.tools!!.call != null)
    }

    @kotlin.test.Test
    public fun testTasksCapabilityClientDefault() {
        val tasks = TasksCapability.clientDefault()
        // Verify structure
        check(tasks.supportsList())
        check(tasks.supportsCancel())
        check(tasks.supportsSamplingCreateMessage())
        check(tasks.supportsElicitationCreate())
        check(!tasks.supportsToolsCall())
        // Verify serialization matches expected format
        val json = toValue(tasks).unwrap()
        check(json["list"] == json(Unit))
        check(json["cancel"] == json(Unit))
        check(json["requests"]["sampling"]["createMessage"] == json(Unit))
        check(json["requests"]["elicitation"]["create"] == json(Unit))
    }

    @kotlin.test.Test
    public fun testTasksCapabilityServerDefault() {
        val tasks = TasksCapability.serverDefault()
        // Verify structure
        check(tasks.supportsList())
        check(tasks.supportsCancel())
        check(tasks.supportsToolsCall())
        check(!tasks.supportsSamplingCreateMessage())
        check(!tasks.supportsElicitationCreate())
        // Verify serialization matches expected format
        val json = toValue(tasks).unwrap()
        check(json["list"] == json(Unit))
        check(json["cancel"] == json(Unit))
        check(json["requests"]["tools"]["call"] == json(Unit))
    }

    @kotlin.test.Test
    public fun testClientExtensionsCapability() {
        // Test building ClientCapabilities with extensions (MCP Apps support)
        val extensions = ExtensionCapabilities.new()
        extensions.insert("io.modelcontextprotocol/ui".toString(), fromValue(json("mimeTypes", "text/html;profile=mcp-app")).unwrap())
        val capabilities = ClientCapabilities.builder().enableExtensionsWith(extensions).enableSampling().build()
        // Verify serialization matches MCP Apps spec format
        val json = toValue(capabilities).unwrap()
        check(json["extensions"]["io.modelcontextprotocol/ui"]["mimeTypes"] == json(listOf("text/html;profile=mcp-app")))
        check(json["sampling"].isObject())
    }

    @kotlin.test.Test
    public fun testServerExtensionsCapability() {
        // Test building ServerCapabilities with extensions
        val extensions = ExtensionCapabilities.new()
        extensions.insert("io.modelcontextprotocol/apps".toString(), fromValue(json(Unit)).unwrap())
        val capabilities = ServerCapabilities.builder().enableExtensionsWith(extensions).enableTools().build()
        // Verify serialization
        val json = toValue(capabilities).unwrap()
        check(json["extensions"]["io.modelcontextprotocol/apps"].isObject())
        check(json["tools"].isObject())
    }

    @kotlin.test.Test
    public fun testExtensionsDeserialization() {
        // Test deserializing capabilities with extensions from JSON
        val json = json("extensions", "io.modelcontextprotocol/ui", "mimeTypes", "text/html;profile=mcp-app", "sampling")
        val capabilities: ClientCapabilities = fromValue(json).unwrap()
        check(capabilities.extensions != null)
        val extensions = capabilities.extensions!!
        check(extensions.containsKey("io.modelcontextprotocol/ui"))
        val uiExt = extensions.get("io.modelcontextprotocol/ui")!!
        check(uiExt.containsKey("mimeTypes"))
    }

    @kotlin.test.Test
    public fun testExtensionsEmptySettings() {
        // Test that empty extension settings work (indicates support with no settings)
        val extensions = ExtensionCapabilities.new()
        extensions.insert("io.modelcontextprotocol/oauth-client-credentials".toString(), JsonObject.new())
        val capabilities = ClientCapabilities.builder().enableExtensionsWith(extensions).build()
        val json = toValue(capabilities).unwrap()
        check(json["extensions"]["io.modelcontextprotocol/oauth-client-credentials"] == json(Unit))
    }
}
