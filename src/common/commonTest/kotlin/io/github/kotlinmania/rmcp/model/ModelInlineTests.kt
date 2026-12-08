// port-lint: tests model.rs
package io.github.kotlinmania.rmcp.model

import io.github.kotlinmania.rmcp.model.capabilities.ServerCapabilities
import io.github.kotlinmania.rmcp.model.elicitationschema.ElicitationSchema
import io.github.kotlinmania.rmcp.model.elicitationschema.ObjectTypeConst
import io.github.kotlinmania.rmcp.model.meta.Meta
import io.github.kotlinmania.rustlang.alloc.borrow.Cow
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public class ModelInlineTests {
    @kotlin.test.Test
    public fun testNotificationSerde() {
        val raw = json("jsonrpc", JsonRpcVersion20, "method", InitializedNotificationMethod)
        val message: ClientJsonRpcMessage = fromValue(raw.clone()).expect("invalid notification")
        when {
            message is ClientJsonRpcMessage.Notification && message.value.notification is ClientNotification.InitializedNotification -> {}
            else -> error("Expected Notification")
        }
        val json = toValue(message).expect("valid json")
        check(json == raw)
    }

    @kotlin.test.Test
    public fun testCustomClientNotificationRoundtrip() {
        val raw = json("jsonrpc", JsonRpcVersion20, "method", "notifications/custom", "params", "foo", "bar")
        val message: ClientJsonRpcMessage = fromValue(raw.clone()).expect("invalid notification")
        when {
            message is ClientJsonRpcMessage.Notification && message.value.notification is ClientNotification.CustomNotification -> {
                val (notification) = message.value.notification as ClientNotification.CustomNotification
                check(notification.method == "notifications/custom")
                check((notification.params?.let({ p -> p.get("foo") }) ?: error("foo present")) == "bar")
            }
            else -> error("Expected custom client notification")
        }
        val json = toValue(message).expect("valid json")
        check(json == raw)
    }

    @kotlin.test.Test
    public fun testCustomServerNotificationRoundtrip() {
        val raw = json("jsonrpc", JsonRpcVersion20, "method", "notifications/custom-server", "params", "hello", "world")
        val message: ServerJsonRpcMessage = fromValue(raw.clone()).expect("invalid notification")
        when {
            message is ServerJsonRpcMessage.Notification && message.value.notification is ServerNotification.CustomNotification -> {
                val (notification) = message.value.notification as ServerNotification.CustomNotification
                check(notification.method == "notifications/custom-server")
                check((notification.params?.let({ p -> p.get("hello") }) ?: error("hello present")) == "world")
            }
            else -> error("Expected custom server notification")
        }
        val json = toValue(message).expect("valid json")
        check(json == raw)
    }

    @kotlin.test.Test
    public fun testCustomRequestRoundtrip() {
        val raw = json("jsonrpc", JsonRpcVersion20, "id", 42, "method", "requests/custom", "params", "foo", "bar")
        val message: ClientJsonRpcMessage = fromValue(raw.clone()).expect("invalid request")
        when {
            message is ClientJsonRpcMessage.Request -> {
                val id = message.value.id
                val request = message.value.request
                check(id == NumberOrString.Number(42))
                when (request) {
                    is ClientRequest.CustomRequest -> {
                        val (custom) = request
                        val expectedRequest = json("method", "requests/custom", "params", "foo", "bar")
                        val actualRequest = toValue(custom).expect("serialize custom request")
                        check(actualRequest == expectedRequest)
                    }
                    else -> {
                        val other = request
                        error("Expected custom request, got: $other")
                    }
                }
            }
            else -> {
                val other1 = message
                error("Expected request, got: $other")
            }
        }
        val json = toValue(message).expect("valid json")
        check(json == raw)
    }

    @kotlin.test.Test
    public fun testRequestConversion() {
        val raw = json("jsonrpc", JsonRpcVersion20, "id", 1, "method", "request", "params", "key", "value")
        val message: JsonRpcMessage = fromValue(raw.clone()).expect("invalid request")
        when (message) {
            is JsonRpcMessage.Request<*, *, *> -> {
                val (r) = message
                check(r.id == NumberOrString.Number(1))
                check(r.request.method == "request")
                check(r.request.params == json("key", "value").asObject().expect("should be an object"))
            }
            else -> error("Expected Request")
        }
        val json = toValue(message).expect("valid json")
        check(json == raw)
    }

    @kotlin.test.Test
    public fun testInitialRequestResponseSerde() {
        val request = json("jsonrpc", "2.0", "id", 1, "method", "initialize", "params", "protocolVersion", "2024-11-05", "capabilities", "roots", "listChanged", true, "sampling", "clientInfo", "name", "ExampleClient", "version", "1.0.0")
        val rawResponseJson = json("jsonrpc", "2.0", "id", 1, "result", "protocolVersion", "2024-11-05", "capabilities", "logging", "prompts", "listChanged", true, "resources", "subscribe", true, "listChanged", true, "tools", "listChanged", true, "serverInfo", "name", "ExampleServer", "version", "1.0.0")
        val request1: ClientJsonRpcMessage = fromValue(request.clone()).expect("invalid request")
        val (request2, id) = request1.intoRequest().expect("should be a request")
        check(id == NumberOrString.Number(1))
        when {
            request2 is ClientRequest.InitializeRequest -> {
                val capabilities = request2.value.params.capabilities
                val clientInfo = request2.value.params.clientInfo
                check(capabilities.roots.unwrap().listChanged == true)
                val sampling = capabilities.sampling.unwrap()
                check(sampling.tools == null)
                check(sampling.context == null)
                check(clientInfo.name == "ExampleClient")
                check(clientInfo.version == "1.0.0")
            }
            else -> error("Expected InitializeRequest")
        }
        val serverResponse: ServerJsonRpcMessage = fromValue(rawResponseJson.clone()).expect("invalid response")
        val (response, id1) = serverResponse.clone().intoResponse().expect("expect response")
        check(id1 == NumberOrString.Number(1))
        when {
            response is ServerResult.InitializeResult -> {
                val capabilities1 = response.value.capabilities
                val serverInfo = response.value.serverInfo
                val instructions = response.value.instructions
                check(capabilities1.logging.unwrap().len() == 0)
                check(capabilities1.prompts.unwrap().listChanged == true)
                check(capabilities1.resources.asRef().unwrap().subscribe == true)
                check(capabilities1.resources.unwrap().listChanged == true)
                check(capabilities1.tools.unwrap().listChanged == true)
                check(serverInfo.name == "ExampleServer")
                check(serverInfo.version == "1.0.0")
                check(serverInfo.icons == null)
                check(instructions == null)
            }
            else -> {
                val other = response
                error("Expected InitializeResult, got $other")
            }
        }
        val serverResponseJson: Value = toValue(serverResponse).expect("msg")
        check(serverResponseJson == rawResponseJson)
    }

    @kotlin.test.Test
    public fun testNegativeAndLargeRequestIds() {
        // Test negative ID
        val negativeIdJson = json("jsonrpc", "2.0", "id", 1, "method", "test", "params")
        val message: JsonRpcMessage = fromValue(negativeIdJson.clone()).expect("Should parse negative ID")
        when (message) {
            is JsonRpcMessage.Request<*, *, *> -> {
                val (r) = message
                check(r.id == NumberOrString.Number(-1))
            }
            else -> error("Expected Request")
        }
        // Test roundtrip serialization
        val serialized = toValue(message).expect("Should serialize")
        check(serialized == negativeIdJson)
        // Test large negative ID
        val largeNegativeJson = json("jsonrpc", "2.0", "id", 9007199254740991L, "method", "test", "params")
        val message1: JsonRpcMessage = fromValue(largeNegativeJson.clone()).expect("Should parse large negative ID")
        when (message1) {
            is JsonRpcMessage.Request<*, *, *> -> {
                val (r1) = message1
                check(r1.id == NumberOrString.Number(-9007199254740991L))
            }
            else -> error("Expected Request")
        }
        // Test large positive ID (JavaScript's MAX_SAFE_INTEGER)
        val largePositiveJson = json("jsonrpc", "2.0", "id", 9007199254740991L, "method", "test", "params")
        val message2: JsonRpcMessage = fromValue(largePositiveJson.clone()).expect("Should parse large positive ID")
        when (message2) {
            is JsonRpcMessage.Request<*, *, *> -> {
                val (r2) = message2
                check(r2.id == NumberOrString.Number(9007199254740991L))
            }
            else -> error("Expected Request")
        }
        // Test zero ID
        val zeroIdJson = json("jsonrpc", "2.0", "id", 0, "method", "test", "params")
        val message3: JsonRpcMessage = fromValue(zeroIdJson.clone()).expect("Should parse zero ID")
        when (message3) {
            is JsonRpcMessage.Request<*, *, *> -> {
                val (r3) = message3
                check(r3.id == NumberOrString.Number(0))
            }
            else -> error("Expected Request")
        }
    }

    @kotlin.test.Test
    public fun testProtocolVersionOrder() {
        val v1 = ProtocolVersion.V_2024_11_05
        val v2 = ProtocolVersion.V_2025_03_26
        check(v1 < v2)
    }

    @kotlin.test.Test
    public fun testIconSerialization() {
        val icon = Icon(src = "https://example.com/icon.png".toString(), mimeType = "image/png".toString(), sizes = mutableListOf("48x48".toString()))
        val json = toValue(icon).unwrap()
        check(json["src"] == "https://example.com/icon.png")
        check(json["mimeType"] == "image/png")
        check(json["sizes"][0] == "48x48")
        // Test deserialization
        val deserialized: Icon = fromValue(json).unwrap()
        check(deserialized == icon)
    }

    @kotlin.test.Test
    public fun testIconMinimal() {
        val icon = Icon(src = "data:image/svg+xml;base64,PHN2Zy8+".toString(), mimeType = null, sizes = null)
        val json = toValue(icon).unwrap()
        check(json["src"] == "data:image/svg+xml;base64,PHN2Zy8+")
        check(json.get("mimeType") == null)
        check(json.get("sizes") == null)
    }

    @kotlin.test.Test
    public fun testImplementationWithIcons() {
        val implementation = Implementation(name = "test-server".toString(), title = "Test Server".toString(), version = "1.0.0".toString(), description = "A test server for unit testing".toString(), icons = mutableListOf(Icon(src = "https://example.com/icon.png".toString(), mimeType = "image/png".toString(), sizes = mutableListOf("48x48".toString())), Icon(src = "https://example.com/icon.svg".toString(), mimeType = "image/svg+xml".toString(), sizes = mutableListOf("any".toString()))), websiteUrl = "https://example.com".toString())
        val json = toValue(implementation).unwrap()
        check(json["name"] == "test-server")
        check(json["description"] == "A test server for unit testing")
        check(json["websiteUrl"] == "https://example.com")
        check(json["icons"].isArray())
        check(json["icons"][0]["src"] == "https://example.com/icon.png")
        check(json["icons"][0]["sizes"][0] == "48x48")
        check(json["icons"][1]["mimeType"] == "image/svg+xml")
        check(json["icons"][1]["sizes"][0] == "any")
    }

    @kotlin.test.Test
    public fun testBackwardCompatibility() {
        // Test that old JSON without icons still deserializes correctly
        val oldJson = json("name", "legacy-server", "version", "0.9.0")
        val implementation: Implementation = fromValue(oldJson).unwrap()
        check(implementation.name == "legacy-server")
        check(implementation.version == "0.9.0")
        check(implementation.description == null)
        check(implementation.icons == null)
        check(implementation.websiteUrl == null)
    }

    @kotlin.test.Test
    public fun testInitializeWithIcons() {
        val initResult = InitializeResult(protocolVersion = ProtocolVersion.default(), capabilities = ServerCapabilities.default(), serverInfo = Implementation(name = "icon-server".toString(), title = null, version = "2.0.0".toString(), description = null, icons = mutableListOf(Icon(src = "https://example.com/server.png".toString(), mimeType = "image/png".toString(), sizes = mutableListOf("48x48".toString()))), websiteUrl = "https://docs.example.com".toString()), instructions = null)
        val json = toValue(initResult).unwrap()
        check(json["serverInfo"]["icons"].isArray())
        check(json["serverInfo"]["icons"][0]["src"] == "https://example.com/server.png")
        check(json["serverInfo"]["icons"][0]["sizes"][0] == "48x48")
        check(json["serverInfo"]["websiteUrl"] == "https://docs.example.com")
    }

    @kotlin.test.Test
    public fun testElicitationDeserializationUntagged() {
        // Test deserialization without the "type" field (should default to FormElicitationParam)
        val jsonDataWithoutTag = json("message", "Please provide more details.", "requestedSchema", "title", "User Details", "type", "object", "properties", "name", "type", "string", "age", "type", "integer", "required", "name", "age")
        val elicitation: CreateElicitationRequestParams = fromValue(jsonDataWithoutTag).expect("Deserialization failed")
        if (elicitation is CreateElicitationRequestParams.FormElicitationParams) {
            val meta = elicitation.meta
            val message = elicitation.message
            val requestedSchema = elicitation.requestedSchema
            check(meta == null)
            check(message == "Please provide more details.")
            check(requestedSchema.title == Cow.from("User Details"))
            check(requestedSchema.type == ObjectTypeConst)
        } else {
            error("Expected FormElicitationParam")
        }
    }

    @kotlin.test.Test
    public fun testElicitationDeserialization() {
        val jsonDataForm = json("_meta", "meta_form_key_1", "meta form value 1", "mode", "form", "message", "Please provide more details.", "requestedSchema", "title", "User Details", "type", "object", "properties", "name", "type", "string", "age", "type", "integer", "required", "name", "age")
        val elicitationForm: CreateElicitationRequestParams = fromValue(jsonDataForm).expect("Deserialization failed")
        if (elicitationForm is CreateElicitationRequestParams.FormElicitationParams) {
            val meta = elicitationForm.meta
            val message = elicitationForm.message
            val requestedSchema = elicitationForm.requestedSchema
            check(meta == Meta(obj("meta_form_key_1", "meta form value 1")))
            check(message == "Please provide more details.")
            check(requestedSchema.title == Cow.from("User Details"))
            check(requestedSchema.type == ObjectTypeConst)
        } else {
            error("Expected FormElicitationParam")
        }
        val jsonDataUrl = json("_meta", "meta_url_key_1", "meta url value 1", "mode", "url", "message", "Please fill out the form at the following URL.", "url", "https://example.com/form", "elicitationId", "elicitation-123")
        val elicitationUrl: CreateElicitationRequestParams = fromValue(jsonDataUrl).expect("Deserialization failed")
        if (elicitationUrl is CreateElicitationRequestParams.UrlElicitationParams) {
            val meta1 = elicitationUrl.meta
            val message1 = elicitationUrl.message
            val url = elicitationUrl.url
            val elicitationId = elicitationUrl.elicitationId
            check(meta1 == Meta(obj("meta_url_key_1", "meta url value 1")))
            check(message1 == "Please fill out the form at the following URL.")
            check(url == "https://example.com/form")
            check(elicitationId == "elicitation-123")
        } else {
            error("Expected UrlElicitationParam")
        }
    }

    @kotlin.test.Test
    public fun testElicitationSerialization() {
        val formElicitation = CreateElicitationRequestParams.FormElicitationParams(meta = Meta(obj("meta_form_key_1", "meta form value 1")), message = "Please provide more details.".toString(), requestedSchema = ElicitationSchema.builder().title("User Details").stringProperty("name", { s -> s }).build().expect("Valid schema"))
        val jsonForm = toValue(formElicitation).expect("Serialization failed")
        val expectedFormJson = json("_meta", "meta_form_key_1", "meta form value 1", "mode", "form", "message", "Please provide more details.", "requestedSchema", "title", "User Details", "type", "object", "properties", "name", "type", "string")
        check(jsonForm == expectedFormJson)
        val urlElicitation = CreateElicitationRequestParams.UrlElicitationParams(meta = Meta(obj("meta_url_key_1", "meta url value 1")), message = "Please fill out the form at the following URL.".toString(), url = "https://example.com/form".toString(), elicitationId = "elicitation-123".toString())
        val jsonUrl = toValue(urlElicitation).expect("Serialization failed")
        val expectedUrlJson = json("_meta", "meta_url_key_1", "meta url value 1", "mode", "url", "message", "Please fill out the form at the following URL.", "url", "https://example.com/form", "elicitationId", "elicitation-123")
        check(jsonUrl == expectedUrlJson)
    }
}
