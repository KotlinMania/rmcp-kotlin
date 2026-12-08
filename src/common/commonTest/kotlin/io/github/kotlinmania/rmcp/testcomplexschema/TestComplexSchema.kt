// port-lint: tests tests/test_complex_schema.rs
package io.github.kotlinmania.rmcp.testcomplexschema

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public sealed class ChatRole {
    public data object System : ChatRole()
    public data object User : ChatRole()
    public data object Assistant : ChatRole()
    public data object Tool : ChatRole()

    private fun kmDiscriminant(): Int =
        when (this) {
        System -> 0
        User -> 1
        Assistant -> 2
        Tool -> 3
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()
}

public open class ChatMessage(
    public var role: ChatRole,
    public var content: String,
) {
    public open fun clone(): ChatMessage = ChatMessage(role, content)

    public companion object
}

public open class ChatRequest(
    public var system: String?,
    public var messages: List<ChatMessage>,
) {
    public open fun clone(): ChatRequest = ChatRequest(system, messages)

    public companion object
}

public open class Demo {
    public open fun clone(): Demo = Demo()

    public open fun chat(chatRequest: Parameters<ChatRequest>): Result<CallToolResult, McpError> {
        val content = when (val tryResult = Content.json(chatRequest.first)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CallToolResult, McpError>(tryResult.errValue()) }
        return Result.Ok<CallToolResult, McpError>(CallToolResult.success(mutableListOf(content)))
    }

    public companion object {
        public fun new(): Demo = Demo
    }
}

public fun expectedSchema(): Value = json("\$defs", "ChatMessage", "properties", "content", "type", "string", "role", "\$ref", "#/\$defs/ChatRole", "required", "role", "content", "type", "object", "ChatRole", "enum", "System", "User", "Assistant", "Tool", "type", "string", "\$schema", "https://json-schema.org/draft/2020-12/schema", "properties", "messages", "items", "\$ref", "#/\$defs/ChatMessage", "type", "array", "system", "nullable", true, "type", "string", "required", "messages", "title", "ChatRequest", "type", "object")

public class TestComplexSchemaTests {
    @kotlin.test.Test
    public fun testComplexSchema() {
        val attr = Demo.chatToolAttr()
        val inputSchema = attr.inputSchema
        val expected = expectedSchema()
        val produced = Value.Object(inputSchema.asRef().clone())
        check(produced == expected)
    }
}
