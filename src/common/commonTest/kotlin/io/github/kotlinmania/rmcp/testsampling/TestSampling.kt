// port-lint: tests tests/test_sampling.rs
package io.github.kotlinmania.rmcp.testsampling

import io.github.kotlinmania.rmcp.testsampling.common.handlers.TestClientHandler
import io.github.kotlinmania.rmcp.testsampling.common.handlers.TestServer
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

public class TestSamplingTests {
    @kotlin.test.Test
    public fun testBasicSamplingMessageCreation(): Result<Unit> {
        val message = SamplingMessage.userText("What is the capital of France?")
        val json = when (val tryResult = toString(message)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: SamplingMessage = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(message == deserialized)
        check(message.role == Role.User)
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingRequestParams(): Result<Unit> {
        val params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("Hello, world!")), modelPreferences = ModelPreferences(hints = mutableListOf(ModelHint(name = "claude".toString())), costPriority = 0.5, speedPriority = 0.8, intelligencePriority = 0.7), systemPrompt = "You are a helpful assistant.".toString(), temperature = 0.7, maxTokens = 100, stopSequences = mutableListOf("STOP".toString()), includeContext = ContextInclusion.None, metadata = json("test", "value"), tools = null, toolChoice = null)
        val json = when (val tryResult = toString(params)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: CreateMessageRequestParams = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(params == deserialized)
        check(params.messages.len() == 1)
        check(params.maxTokens == 100)
        check(params.temperature == 0.7)
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingResultStructure(): Result<Unit> {
        val result = CreateMessageResult(message = SamplingMessage.assistantText("The capital of France is Paris."), model = "test-model".toString(), stopReason = CreateMessageResult.STOP_REASON_END_TURN.toString())
        val json = when (val tryResult = toString(result)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: CreateMessageResult = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(result == deserialized)
        check(result.message.role == Role.Assistant)
        check(result.model == "test-model")
        check(result.stopReason == CreateMessageResult.STOP_REASON_END_TURN.toString())
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingContextInclusionEnum(): Result<Unit> {
        val testCases = mutableListOf(Pair(ContextInclusion.None, "none"), Pair(ContextInclusion.ThisServer, "thisServer"), Pair(ContextInclusion.AllServers, "allServers"))
        for ((context, expectedJson) in testCases) {
            val json = when (val tryResult = toString(context)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
            check(json == "\"$expectedJson\"")
            val deserialized: ContextInclusion = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
            check(context == deserialized)
        }
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingIntegrationWithTestHandlers(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
                RustResult.Ok(Unit)
            })
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.clone().serve(clientTransport)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        sleep(Duration.fromMillis(100))
        val request = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("What is the capital of France?")), includeContext = ContextInclusion.ThisServer, modelPreferences = ModelPreferences(hints = mutableListOf(ModelHint(name = "test-model".toString())), costPriority = 0.5, speedPriority = 0.8, intelligencePriority = 0.7), systemPrompt = "You are a helpful assistant.".toString(), temperature = 0.7, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result = when (val tryResult = handler.handleRequest(request.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(1), meta = Result.default(), extensions = Result.default()))) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        if (result is ClientResult.CreateMessageResult) {
            val (result1) = result
            check(result1.message.role == Role.Assistant)
            check(result1.model == "test-model")
            check(result1.stopReason == CreateMessageResult.STOP_REASON_END_TURN.toString())
            val responseText = result1.message.content.first()!!.asText().unwrap().text
            check(responseText.contains("test context")) { "Response should include context for ThisServer inclusion" }
        } else {
            error("Expected CreateMessageResult")
        }
        when (val tryResult = client.cancel()) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingNoContextInclusion(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
                RustResult.Ok(Unit)
            })
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.clone().serve(clientTransport)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        sleep(Duration.fromMillis(100))
        val request = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("Hello")), includeContext = ContextInclusion.None, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 50, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result = when (val tryResult = handler.handleRequest(request.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(2), meta = Result.default(), extensions = Result.default()))) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        if (result is ClientResult.CreateMessageResult) {
            val (result1) = result
            check(result1.message.role == Role.Assistant)
            check(result1.model == "test-model")
            val responseText = result1.message.content.first()!!.asText().unwrap().text
            check(!responseText.contains("test context")) { "Response should not include context for None inclusion" }
        } else {
            error("Expected CreateMessageResult")
        }
        when (val tryResult = client.cancel()) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingErrorInvalidMessageSequence(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
                RustResult.Ok(Unit)
            })
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.clone().serve(clientTransport)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        sleep(Duration.fromMillis(100))
        val request = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.assistantText("I'm an assistant message without a user message")), includeContext = ContextInclusion.None, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 50, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result = handler.handleRequest(request.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(3), meta = Result.default(), extensions = Result.default()))
        check(result.isErr())
        when (val tryResult = client.cancel()) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testToolChoiceSerialization(): Result<Unit> {
        val auto = ToolChoice.auto()
        val json = when (val tryResult = toString(auto)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json.contains("auto"))
        val deserialized: ToolChoice = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(auto == deserialized)
        val required = ToolChoice.required()
        val json1 = when (val tryResult = toString(required)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json1.contains("required"))
        val deserialized1: ToolChoice = when (val tryResult = fromStr(json1)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(required == deserialized1)
        val none = ToolChoice.none()
        val json2 = when (val tryResult = toString(none)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(json2.contains("none"))
        val deserialized2: ToolChoice = when (val tryResult = fromStr(json2)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(none == deserialized2)
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingWithTools(): Result<Unit> {
        val tool = Tool.new("get_weather", "Get the current weather for a location", json("type", "object", "properties", "location", "type", "string", "description", "The city and state, e.g. San Francisco, CA", "required", "location").asObject().unwrap().clone())
        val params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("What's the weather in San Francisco?")), modelPreferences = null, systemPrompt = null, includeContext = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = mutableListOf(tool), toolChoice = ToolChoice.auto())
        val json = when (val tryResult = toString(params)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: CreateMessageRequestParams = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(deserialized.tools != null)
        check(deserialized.tools.asRef().unwrap().len() == 1)
        check(deserialized.tools.asRef().unwrap()[0].name == "get_weather")
        check(deserialized.toolChoice != null)
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testToolUseContentSerialization(): Result<Unit> {
        val toolUse = ToolUseContent.new("call_123", "get_weather", json("location", "San Francisco, CA").asObject().unwrap().clone())
        val json = when (val tryResult = toString(toolUse)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: ToolUseContent = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(toolUse == deserialized)
        check(deserialized.id == "call_123")
        check(deserialized.name == "get_weather")
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testToolResultContentSerialization(): Result<Unit> {
        val toolResult = ToolResultContent.new("call_123", mutableListOf(Content.text("The weather in San Francisco is 72°F and sunny.")))
        val json = when (val tryResult = toString(toolResult)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: ToolResultContent = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(toolResult == deserialized)
        check(deserialized.toolUseId == "call_123")
        check(!deserialized.content.isEmpty())
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingMessageWithToolUse(): Result<Unit> {
        val message = SamplingMessage.assistantToolUse("call_123", "get_weather", json("location", "San Francisco, CA").asObject().unwrap().clone())
        val json = when (val tryResult = toString(message)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: SamplingMessage = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(message == deserialized)
        check(deserialized.role == Role.Assistant)
        val toolUse = deserialized.content.first()!!.asToolUse().unwrap()
        check(toolUse.name == "get_weather")
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingMessageWithToolResult(): Result<Unit> {
        val message = SamplingMessage.userToolResult("call_123", mutableListOf(Content.text("72°F and sunny")))
        val json = when (val tryResult = toString(message)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: SamplingMessage = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(message == deserialized)
        check(deserialized.role == Role.User)
        val toolResult = deserialized.content.first()!!.asToolResult().unwrap()
        check(toolResult.toolUseId == "call_123")
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testCreateMessageResultToolUseStopReason(): Result<Unit> {
        val result = CreateMessageResult(message = SamplingMessage.assistantToolUse("call_123", "get_weather", json("location", "San Francisco").asObject().unwrap().clone()), model = "test-model".toString(), stopReason = CreateMessageResult.STOP_REASON_TOOL_USE.toString())
        val json = when (val tryResult = toString(result)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: CreateMessageResult = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(result == deserialized)
        check(deserialized.stopReason == "toolUse".toString())
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSamplingCapability(): Result<Unit> {
        val cap = SamplingCapability(tools = JsonObject.default(), context = null)
        val json = when (val tryResult = toString(cap)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        val deserialized: SamplingCapability = when (val tryResult = fromStr(json)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(cap == deserialized)
        check(deserialized.tools != null)
        check(deserialized.context == null)
        val clientCap = ClientCapabilities.builder().enableSampling().enableSamplingTools().build()
        check(clientCap.sampling != null)
        check(clientCap.sampling.asRef().unwrap().tools != null)
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testBackwardCompatSamplingMessageDeserialization(): Result<Unit> {
        val oldFormatJson = "{\n        \"role\": \"user\",\n        \"content\": {\n            \"type\": \"text\",\n            \"text\": \"Hello, world!\"\n        }\n    }"
        val message: SamplingMessage = when (val tryResult = fromStr(oldFormatJson)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(message.role == Role.User)
        val text = message.content.first()!!.asText().unwrap()
        check(text.text == "Hello, world!")
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testBackwardCompatSamplingMessageWithImage(): Result<Unit> {
        val oldFormatJson = "{\n        \"role\": \"user\",\n        \"content\": {\n            \"type\": \"image\",\n            \"data\": \"base64data\",\n            \"mimeType\": \"image/png\"\n        }\n    }"
        val message: SamplingMessage = when (val tryResult = fromStr(oldFormatJson)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(message.role == Role.User)
        check(message.content.len() == 1)
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testBackwardCompatSamplingCapabilityEmptyObject(): Result<Unit> {
        val emptyJson = "{}"
        val cap: SamplingCapability = when (val tryResult = fromStr(emptyJson)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(cap.tools == null)
        check(cap.context == null)
        val clientCapJson = "{\"sampling\": {}}"
        val clientCap: ClientCapabilities = when (val tryResult = fromStr(clientCapJson)) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(clientCap.sampling != null)
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testContentToSamplingMessageContentConversion(): Result<Unit> {
        val content = Content.text("Hello")
        val samplingContent: SamplingMessageContent = when (val tryResult = content.tryInto().mapErr({ e: String -> anyhow(e) })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(samplingContent.asText() != null)
        check(samplingContent.asText().unwrap().text == "Hello")
        val content1 = Content.image("base64data", "image/png")
        val samplingContent1: SamplingMessageContent = when (val tryResult = content1.tryInto().mapErr({ e: String -> anyhow(e) })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(when (samplingContent1) {
            is SamplingMessageContent.Image -> true
            else -> false
        })
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testContentToSamplingContentConversion(): Result<Unit> {
        val content = Content.text("Hello")
        val samplingContent: SamplingContent<SamplingMessageContent> = when (val tryResult = content.tryInto().mapErr({ e: String -> anyhow(e) })) { is RustResult.Ok<*, *> -> tryResult.okValue(); is RustResult.Err<*, *> -> return RustResult.Err(tryResult.errValue()) }
        check(samplingContent.len() == 1)
        check(samplingContent.first()!!.asText() != null)
        return RustResult.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testContentConversionUnsupportedVariants() {
        val resourceContent = Content.resource(ResourceContents.TextResourceContents(uri = "file:///test.txt".toString(), mimeType = "text/plain".toString(), text = "test".toString(), meta = null))
        val result: Result<SamplingMessageContent> = resourceContent.tryInto()
        check(result.isErr())
        check(result.unwrapErr() == "Resource content is not supported in sampling messages")
    }

    @kotlin.test.Test
    public fun testValidateRejectsToolUseInUserMessage() {
        val params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.new(Role.User, SamplingMessageContent.toolUse("call_1", "some_tool", Unit))), modelPreferences = null, systemPrompt = null, includeContext = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null)
        val err = params.validate().unwrapErr()
        check(err.contains("ToolUse content is only allowed in assistant messages")) { "unexpected error: $err" }
    }

    @kotlin.test.Test
    public fun testValidateRejectsToolResultInAssistantMessage() {
        val params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.new(Role.Assistant, SamplingMessageContent.toolResult("call_1", mutableListOf(Content.text("result"))))), modelPreferences = null, systemPrompt = null, includeContext = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null)
        val err = params.validate().unwrapErr()
        check(err.contains("ToolResult content is only allowed in user messages")) { "unexpected error: $err" }
    }

    @kotlin.test.Test
    public fun testValidateRejectsMixedContentWithToolResult() {
        val params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.newMultiple(Role.User, mutableListOf(SamplingMessageContent.toolResult("call_1", mutableListOf(Content.text("result"))), SamplingMessageContent.text("some extra text")))), modelPreferences = null, systemPrompt = null, includeContext = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null)
        val err = params.validate().unwrapErr()
        check(err.contains("MUST NOT contain other content types")) { "unexpected error: $err" }
    }

    @kotlin.test.Test
    public fun testValidateRejectsUnbalancedToolUseResult() {
        val params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("Hello"), SamplingMessage.assistantToolUse("call_1", "some_tool", Unit)), modelPreferences = null, systemPrompt = null, includeContext = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null)
        val err = params.validate().unwrapErr()
        check(err.contains("not balanced with ToolResult")) { "unexpected error: $err" }
    }

    @kotlin.test.Test
    public fun testValidateRejectsToolResultWithoutMatchingUse() {
        val params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("Hello"), SamplingMessage.userToolResult("nonexistent_call", mutableListOf(Content.text("result")))), modelPreferences = null, systemPrompt = null, includeContext = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null)
        val err = params.validate().unwrapErr()
        check(err.contains("has no matching ToolUse")) { "unexpected error: $err" }
    }

    @kotlin.test.Test
    public fun testValidateAcceptsValidToolConversation() {
        val params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("What's the weather?"), SamplingMessage.assistantToolUse("call_1", "get_weather", json("location", "SF").asObject().unwrap().clone()), SamplingMessage.userToolResult("call_1", mutableListOf(Content.text("72°F and sunny"))), SamplingMessage.assistantText("It's 72°F and sunny in SF.")), modelPreferences = null, systemPrompt = null, includeContext = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null)
        check(params.validate().isOk())
    }

    @kotlin.test.Test
    public fun testCreateMessageResultValidateRejectsUserRole() {
        val result = CreateMessageResult(message = SamplingMessage.userText("This should not be a user message"), model = "test-model".toString(), stopReason = CreateMessageResult.STOP_REASON_END_TURN.toString())
        val err = result.validate().unwrapErr()
        check(err.contains("role must be 'assistant'")) { "unexpected error: $err" }
    }

    @kotlin.test.Test
    public fun testCreateMessageResultValidateAcceptsAssistantRole() {
        val result = CreateMessageResult(message = SamplingMessage.assistantText("Hello!"), model = "test-model".toString(), stopReason = CreateMessageResult.STOP_REASON_END_TURN.toString())
        check(result.validate().isOk())
    }
}
