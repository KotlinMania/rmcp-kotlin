// port-lint: tests tests/test_message_schema.rs
package io.github.kotlinmania.rmcp.testmessageschema

import io.github.kotlinmania.rustlang.core.result.Result

public fun compareSchemas(name: String, actual: String, expectedFile: String) {
    val expected =
        run {
            val matchVal = readToString(expectedFile)
            when (matchVal) { is Result.Ok<*, *> -> {
                val content = matchVal.okValue()
                content
            }; is Result.Err<*, *> -> {
                val e = matchVal.errValue()
                error("Failed to read expected schema file $expectedFile: $e")
            } }
        }
    val actualJson: Value = fromStr(actual).expect("Failed to parse actual schema as JSON")
    val expectedJson: Value = fromStr(expected).expect("Failed to parse expected schema as JSON")
    if (actualJson == expectedJson) {
        println("$name schema matches expected")
        return
    }
    // Write current schema to file for comparison
    val currentFile = expectedFile.replace(".json", "_current.json")
    write(currentFile, actual).expect("Failed to write current schema")
    println("$name schema differs from expected")
    println("Expected: $expectedFile")
    println("Current: $currentFile")
    println("Run 'diff $expectedFile $currentFile' to see differences")
    // UPDATE_SCHEMA=1 cargo test -p rmcp --test testMessageSchema --features="server client schemars"
    if (variable("UPDATE_SCHEMA").isOk()) {
        println("UPDATE_SCHEMA is set, updating expected file")
        write(expectedFile, actual).expect("Failed to update expected schema file")
        println("Updated $expectedFile")
    } else {
        println("Set UPDATE_SCHEMA=1 to auto-update expected schemas")
        error("Schema validation failed")
    }
}

public class TestMessageSchemaTests {
    @kotlin.test.Test
    public fun testClientJsonRpcMessageSchema() {
        val settings = SchemaSettings.draft07()
        val schema = settings.intoGenerator().intoRootSchemaFor<ClientJsonRpcMessage>()
        val schemaStr = toStringPretty(schema).expect("Failed to serialize schema")
        compareSchemas("ClientJsonRpcMessage", schemaStr, "tests/test_message_schema/client_json_rpc_message_schema.json")
    }

    @kotlin.test.Test
    public fun testServerJsonRpcMessageSchema() {
        val settings = SchemaSettings.draft07()
        val schema = settings.intoGenerator().intoRootSchemaFor<ServerJsonRpcMessage>()
        val schemaStr = toStringPretty(schema).expect("Failed to serialize schema")
        compareSchemas("ServerJsonRpcMessage", schemaStr, "tests/test_message_schema/server_json_rpc_message_schema.json")
    }
}
