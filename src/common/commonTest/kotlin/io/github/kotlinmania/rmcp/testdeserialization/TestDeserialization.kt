// port-lint: tests tests/test_deserialization.rs
package io.github.kotlinmania.rmcp.testdeserialization

import io.github.kotlinmania.rustlang.core.result.Result

public class TestDeserializationTests {
    @kotlin.test.Test
    public fun testToolListResult() {
        val json = read("tests/test_deserialization/tool_list_result.json").unwrap()
        val result: ServerJsonRpcMessage = fromSlice(json).unwrap()
        println("$result")
        check(when {
            result is ServerJsonRpcMessage.Response && result.value.result is ServerResult.ListToolsResult -> true
            else -> false
        })
    }
}
