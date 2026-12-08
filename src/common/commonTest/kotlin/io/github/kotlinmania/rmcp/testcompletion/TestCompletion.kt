// port-lint: tests tests/test_completion.rs
package io.github.kotlinmania.rmcp.testcompletion

import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public class TestCompletionTests {
    @kotlin.test.Test
    public fun testCompletionContextSerialization() {
        val args = mutableMapOf()
        args.put("key1".toString(), "value1".toString())
        args.put("key2".toString(), "value2".toString())
        val context = CompletionContext.withArguments(args)
        // Test serialization
        val json = toValue(context).unwrap()
        val expected = json("arguments", "key1", "value1", "key2", "value2")
        check(json == expected)
        // Test deserialization
        val deserialized: CompletionContext = fromValue(expected).unwrap()
        check(deserialized == context)
    }

    @kotlin.test.Test
    public fun testCompletionContextMethods() {
        val args = mutableMapOf()
        args.put("city".toString(), "San Francisco".toString())
        args.put("country".toString(), "USA".toString())
        val context = CompletionContext.withArguments(args)
        check(context.hasArguments())
        check(context.getArgument("city") == "San Francisco".toString())
        check(context.getArgument("missing") == null)
        val names: List<String> = context.argumentNames().toMutableList()
        check(names.contains("city"))
        check(names.contains("country"))
        check(names.size == 2)
    }

    @kotlin.test.Test
    public fun testCompleteRequestParamSerialization() {
        val args = mutableMapOf()
        args.put("previous_input".toString(), "test".toString())
        val request = CompleteRequestParams(meta = null, ref = Reference.forPrompt("weather_prompt"), argument = ArgumentInfo(name = "location".toString(), value = "San".toString()), context = CompletionContext.withArguments(args))
        val json = toValue(request).unwrap()
        check(json["ref"]["name"].unwrap() == "weather_prompt")
        check(json["argument"]["name"].unwrap() == "location")
        check(json["argument"]["value"].unwrap() == "San")
        check(json["context"]["arguments"]["previous_input"].unwrap() == "test")
    }

    @kotlin.test.Test
    public fun testCompletionInfoValidation() {
        // Valid completion with less than max values
        val values = mutableListOf("option1".toString(), "option2".toString())
        val completion = CompletionInfo.new(values.toMutableList()).unwrap()
        check(completion.values == values)
        check(completion.validate().isOk())
        // Test max values limit
        val manyValues: List<String> = (0..CompletionInfo.MAX_VALUES).map({ i -> "option_$i" }).toMutableList()
        val result = CompletionInfo.new(manyValues)
        check(result.isErr())
    }

    @kotlin.test.Test
    public fun testCompletionInfoHelperMethods() {
        val values = mutableListOf("test1".toString(), "test2".toString())
        // Test withAllValues
        val completion = CompletionInfo.withAllValues(values.toMutableList()).unwrap()
        check(completion.values == values)
        check(completion.total == 2)
        check(completion.hasMore == false)
        check(!completion.hasMoreResults())
        check(completion.totalAvailable() == 2)
        // Test withPagination
        val paginated = CompletionInfo.withPagination(values.toMutableList(), 10, true).unwrap()
        check(paginated.values == values)
        check(paginated.total == 10)
        check(paginated.hasMore == true)
        check(paginated.hasMoreResults())
        check(paginated.totalAvailable() == 10)
    }

    @kotlin.test.Test
    public fun testCompletionInfoBounds() {
        // Test exactly at the limit
        val maxValues: List<String> = (0 until CompletionInfo.MAX_VALUES).map({ i -> "value_$i" }).toMutableList()
        check(CompletionInfo.new(maxValues).isOk())
        // Test over the limit
        val overLimit: List<String> = (0..CompletionInfo.MAX_VALUES).map({ i -> "value_$i" }).toMutableList()
        check(CompletionInfo.new(overLimit).isErr())
    }

    @kotlin.test.Test
    public fun testReferenceConvenienceMethods() {
        val promptRef = Reference.forPrompt("test_prompt")
        check(promptRef.referenceType() == "ref/prompt")
        check(promptRef.asPromptName() == "test_prompt")
        check(promptRef.asResourceUri() == null)
        val resourceRef = Reference.forResource("file://path/to/resource")
        check(resourceRef.referenceType() == "ref/resource")
        check(resourceRef.asResourceUri() == "file://path/to/resource")
        check(resourceRef.asPromptName() == null)
    }

    @kotlin.test.Test
    public fun testCompletionSerializationFormat() {
        // Test that completion follows MCP 2025-06-18 specification format
        val completion = CompletionInfo(values = mutableListOf("value1".toString(), "value2".toString()), total = 2, hasMore = false)
        val json = toValue(completion).unwrap()
        // Verify JSON structure matches specification
        check(json.isObject())
        check(json["values"].isArray())
        check(json["values"].asArray().unwrap().len() == 2)
        check(json["total"].asU64().unwrap() == 2)
        check(!json["hasMore"].asBool().unwrap())
    }

    @kotlin.test.Test
    public fun testResourceReference() {
        // Test that ResourceReference works correctly
        val resourceRef = ResourceReference(uri = "test://uri".toString())
        // Test that ResourceReference works correctly
        val anotherRef = ResourceReference(uri = "test://uri".toString())
        // They should be equivalent
        check(resourceRef.uri == anotherRef.uri)
    }

    @kotlin.test.Test
    public fun testCompleteResultDefault() {
        val result = CompleteResult.default()
        check(result.completion.values.isEmpty())
        check(result.completion.total == null)
        check(result.completion.hasMore == null)
    }

    @kotlin.test.Test
    public fun testCompletionContextEmpty() {
        val context = CompletionContext.new()
        check(!context.hasArguments())
        check(context.getArgument("any") == null)
        check(context.argumentNames().count() == 0)
    }

    @kotlin.test.Test
    public fun testMcpSchemaCompliance() {
        // Test that our types serialize correctly according to MCP specification
        val request = CompleteRequestParams(meta = null, ref = Reference.forResource("file://{path}"), argument = ArgumentInfo(name = "path".toString(), value = "src/".toString()), context = null)
        val jsonStr = toString(request).unwrap()
        val parsed: Value = fromStr(jsonStr).unwrap()
        // Verify key structure matches MCP spec
        check(parsed["ref"].isObject())
        check(parsed["argument"].isObject())
        check(parsed["argument"]["name"].isString())
        check(parsed["argument"]["value"].isString())
        // Verify type tag is correct
        check(parsed["ref"]["type"].unwrap() == "ref/resource")
    }
}
