// port-lint: tests tests/test_message_protocol.rs
package io.github.kotlinmania.rmcp.testmessageprotocol

import io.github.kotlinmania.rmcp.testmessageprotocol.common.handlers.TestClientHandler
import io.github.kotlinmania.rmcp.testmessageprotocol.common.handlers.TestServer
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public class TestMessageProtocolTests {
    // Tests start here
    @kotlin.test.Test
    public fun testMessageRoles() {
        val messages = mutableListOf(SamplingMessage.userText("user message"), SamplingMessage.assistantText("assistant message"))
        // Verify all roles can be serialized/deserialized correctly
        val json = toString(messages).unwrap()
        val deserialized: List<SamplingMessage> = fromStr(json).unwrap()
        check(messages == deserialized)
    }

    @kotlin.test.Test
    public fun testContextInclusionIntegration(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        // Start server
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        // Start client that honors context requests
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.clone().serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Test ThisServer context inclusion
        val request = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("test message")), includeContext = ContextInclusion.ThisServer, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result = when (val tryResult = handler.handleRequest(request.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(1), meta = Result.default(), extensions = Result.default()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        if (result is ClientResult.CreateMessageResult) {
            val (result1) = result
            val text = result1.message.content.first()!!.asText().unwrap().text
            check(text.contains("test context")) { "Response should include context for ThisServer" }
        } else {
            error("Expected CreateMessageResult")
        }
        // Test AllServers context inclusion
        val request1 = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("test message")), includeContext = ContextInclusion.AllServers, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result2 = when (val tryResult = handler.handleRequest(request1.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(2), meta = Result.default(), extensions = Result.default()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        if (result2 is ClientResult.CreateMessageResult) {
            val (result3) = result2
            val text1 = result3.message.content.first()!!.asText().unwrap().text
            check(text1.contains("test context")) { "Response should include context for AllServers" }
        } else {
            error("Expected CreateMessageResult")
        }
        // Test No context inclusion
        val request2 = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("test message")), includeContext = ContextInclusion.None, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result4 = when (val tryResult = handler.handleRequest(request2.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(3), meta = Result.default(), extensions = Result.default()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        if (result4 is ClientResult.CreateMessageResult) {
            val (result5) = result4
            val text2 = result5.message.content.first()!!.asText().unwrap().text
            check(!text2.contains("test context")) { "Response should not include context for None" }
        } else {
            error("Expected CreateMessageResult")
        }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testContextInclusionIgnoredIntegration(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        // Start server
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        // Start client that ignores context requests
        val handler = TestClientHandler.new(false, false)
        val client = when (val tryResult = handler.clone().serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Test that context requests are ignored
        val request = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("test message")), includeContext = ContextInclusion.ThisServer, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result = when (val tryResult = handler.handleRequest(request.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(1), meta = Meta.default(), extensions = Result.default()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        if (result is ClientResult.CreateMessageResult) {
            val (result1) = result
            val text = result1.message.content.first()!!.asText().unwrap().text
            check(!text.contains("test context")) { "Context should be ignored when client chooses not to honor requests" }
        } else {
            error("Expected CreateMessageResult")
        }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testMessageSequenceIntegration(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        // Start server
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        // Start client
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.clone().serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val request = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("first message"), SamplingMessage.assistantText("second message")), includeContext = ContextInclusion.ThisServer, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result = when (val tryResult = handler.handleRequest(request.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(1), meta = Meta.default(), extensions = Result.default()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        if (result is ClientResult.CreateMessageResult) {
            val (result1) = result
            val text = result1.message.content.first()!!.asText().unwrap().text
            check(text.contains("test context")) { "Response should include context when ThisServer is specified" }
            check(result1.model == "test-model")
            check(result1.stopReason == CreateMessageResult.STOP_REASON_END_TURN.toString())
        } else {
            error("Expected CreateMessageResult")
        }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testMessageSequenceValidationIntegration(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.clone().serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Test valid sequence: User -> Assistant -> User
        val request = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("first user message"), SamplingMessage.assistantText("first assistant response"), SamplingMessage.userText("second user message")), includeContext = null, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result = when (val tryResult = handler.handleRequest(request.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(1), meta = Meta.default(), extensions = Result.default()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        check(when (result) {
            is ClientResult.CreateMessageResult -> true
            else -> false
        })
        // Test invalid: No user message
        val request1 = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.assistantText("assistant message")), includeContext = null, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result1 = handler.handleRequest(request1.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(2), meta = Meta.default(), extensions = Result.default()))
        check(result1.isErr())
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testSelectiveContextHandlingIntegration(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        // Client that only honors ThisServer but ignores AllServers
        val handler = TestClientHandler.new(true, false)
        val client = when (val tryResult = handler.clone().serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Test ThisServer is honored
        val request = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("test message")), includeContext = ContextInclusion.ThisServer, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result = when (val tryResult = handler.handleRequest(request.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(1), meta = Meta.default(), extensions = Result.default()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        if (result is ClientResult.CreateMessageResult) {
            val (result1) = result
            val text = result1.message.content.first()!!.asText().unwrap().text
            check(text.contains("test context")) { "ThisServer context request should be honored" }
        }
        // Test AllServers is ignored
        val request1 = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("test message")), includeContext = ContextInclusion.AllServers, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result2 = when (val tryResult = handler.handleRequest(request1.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(2), meta = Meta.default(), extensions = Result.default()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        if (result2 is ClientResult.CreateMessageResult) {
            val (result3) = result2
            val text1 = result3.message.content.first()!!.asText().unwrap().text
            check(!text1.contains("test context")) { "AllServers context request should be ignored" }
        }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testContextInclusion(): Result<Unit> {
        val (serverTransport, clientTransport) = duplex(4096)
        val serverHandle =
            spawn(run {
                val server = when (val tryResult = TestServer.new().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        val handler = TestClientHandler.new(true, true)
        val client = when (val tryResult = handler.clone().serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        // Test context handling
        val request = ServerRequest.CreateMessageRequest(CreateMessageRequest(method = Result.default(), params = CreateMessageRequestParams(meta = null, task = null, messages = mutableListOf(SamplingMessage.userText("test")), includeContext = ContextInclusion.ThisServer, modelPreferences = null, systemPrompt = null, temperature = null, maxTokens = 100, stopSequences = null, metadata = null, tools = null, toolChoice = null), extensions = Result.default()))
        val result = when (val tryResult = handler.handleRequest(request.clone(), RequestContext(peer = client.peer().clone(), ct = CancellationToken.new(), id = NumberOrString.Number(1), meta = Meta.default(), extensions = Result.default()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        if (result is ClientResult.CreateMessageResult) {
            val (result1) = result
            val text = result1.message.content.first()!!.asText().unwrap().text
            check(text.contains("test context"))
        }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = when (val tryResult = serverHandle) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }
}
