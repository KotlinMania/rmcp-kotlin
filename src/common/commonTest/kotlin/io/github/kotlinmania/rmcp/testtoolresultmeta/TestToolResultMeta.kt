// port-lint: tests tests/test_tool_result_meta.rs
package io.github.kotlinmania.rmcp.testtoolresultmeta

import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public class TestToolResultMetaTests {
    @kotlin.test.Test
    public fun serializeToolResultWithMeta() {
        val content = mutableListOf(Content.text("ok"))
        var meta = Meta.new()
        meta.insert("foo".toString(), json("bar"))
        val result = CallToolResult(content = content, structuredContent = null, isError = false, meta = meta)
        val v = toValue(result).unwrap()
        val expected = json("content", "type", "text", "text", "ok", "isError", false, "_meta", "foo", "bar")
        check(v == expected)
    }

    @kotlin.test.Test
    public fun deserializeToolResultWithMeta() {
        val raw: Value = json("content", "type", "text", "text", "hello", "isError", true, "_meta", "a", 1, "b", "two")
        val result: CallToolResult = fromValue(raw).unwrap()
        check(result.isError == true)
        check(result.content.len() == 1)
        val meta = result.meta.expect("meta should exist")
        check(meta.get("a")!! == json(1))
        check(meta.get("b")!! == json("two"))
    }

    @kotlin.test.Test
    public fun serializeToolResultWithoutMetaOmitsField() {
        val result = CallToolResult.success(mutableListOf(Content.text("no meta")))
        val v = toValue(result).unwrap()
        // Ensure _meta is omitted
        check(v.get("_meta") == null)
    }
}
