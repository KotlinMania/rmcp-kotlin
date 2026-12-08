// port-lint: tests tests/test_tool_builder_methods.rs
package io.github.kotlinmania.rmcp.testtoolbuildermethods

public open class InputData(
    public var name: String,
    public var age: UInt,
) {
    public companion object
}

public open class OutputData(
    public var greeting: String,
    public var isAdult: Boolean,
) {
    public companion object
}

public class TestToolBuilderMethodsTests {
    @kotlin.test.Test
    public fun testWithOutputSchema() {
        val tool = Tool.new("test", "Test tool", JsonObject.new()).withOutputSchema<OutputData>()
        check(tool.outputSchema != null)
        // Verify the schema contains expected fields
        val schemaStr = toString(tool.outputSchema.asRef().unwrap()).unwrap()
        check(schemaStr.contains("greeting"))
        check(schemaStr.contains("is_adult"))
    }

    @kotlin.test.Test
    public fun testWithInputSchema() {
        val tool = Tool.new("test", "Test tool", JsonObject.new()).withInputSchema<InputData>()
        // Verify the schema contains expected fields
        val schemaStr = toString(tool.inputSchema).unwrap()
        check(schemaStr.contains("name"))
        check(schemaStr.contains("age"))
    }

    @kotlin.test.Test
    public fun testChainedBuilderMethods() {
        val tool = Tool.new("test", "Test tool", JsonObject.new()).withInputSchema<InputData>().withOutputSchema<OutputData>().annotate(ToolAnnotations.new().readOnly(true))
        check(tool.outputSchema != null)
        check(tool.annotations != null)
        check(tool.annotations.asRef().unwrap().readOnlyHint == true)
        // Verify both schemas are set correctly
        val inputSchemaStr = toString(tool.inputSchema).unwrap()
        check(inputSchemaStr.contains("name"))
        check(inputSchemaStr.contains("age"))
        val outputSchemaStr = toString(tool.outputSchema.asRef().unwrap()).unwrap()
        check(outputSchemaStr.contains("greeting"))
        check(outputSchemaStr.contains("is_adult"))
    }
}
