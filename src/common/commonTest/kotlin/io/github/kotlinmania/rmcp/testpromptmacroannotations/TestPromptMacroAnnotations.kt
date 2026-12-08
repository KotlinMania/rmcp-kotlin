// port-lint: tests tests/test_prompt_macro_annotations.rs
package io.github.kotlinmania.rmcp.testpromptmacroannotations

import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public open class TestServer : ServerHandler {
    public open fun clone(): TestServer = TestServer()

    public companion object
}

public open class TestArgs(
    /**
     * The input text to process
     */
    public var input: String,
    /**
     * Optional configuration
     */
    public var config: String?,
) {
    public companion object
}

public open class ComplexArgs(
    /**
     * Required field
     */
    public var requiredField: String,
    /**
     * Optional string field
     */
    public var optionalString: String?,
    /**
     * Optional number field
     */
    public var optionalNumber: Long?,
    /**
     * Array field
     */
    public var items: List<String>,
) {
    public companion object
}

// Test basic prompt attribute generation
public fun basicPrompt(server: TestServer): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Basic response"))

// Test prompt with custom name
public fun namedPrompt(server: TestServer): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Named response"))

// Test prompt with custom description
public fun describedPrompt(server: TestServer): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Described response"))

// Test prompt with both name and description
public fun fullyCustomPrompt(server: TestServer): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Fully custom response"))

// Test prompt with doc comments

/**
 * This is a doc comment description
 * that spans multiple lines
 */
public fun docCommentPrompt(server: TestServer): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Doc comment response"))

// Test prompt with doc comments and explicit description (explicit wins)

/**
 * This is a doc comment
 */
public fun overrideDocPrompt(server: TestServer): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Override response"))

// Test prompt with arguments
public fun argsPrompt(server: TestServer, args: Parameters<TestArgs>): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Args response"))

// Test prompt with complex arguments
public fun complexArgsPrompt(server: TestServer, args: Parameters<ComplexArgs>): GetPromptResult = GetPromptResult(description = "Complex args result".toString(), messages = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Complex response")))

// Test sync prompt
public fun syncPrompt(server: TestServer): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Sync response"))

// Test generic prompts
public open class GenericServer<T>(
    public var marker: Unit,
) : ServerHandler {
    public open fun clone(): GenericServer<T> = GenericServer(marker)

    public companion object
}

public fun <T> genericPrompt(server: GenericServer<T>): List<PromptMessage> = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Generic response"))

public class TestPromptMacroAnnotationsTests {
    @kotlin.test.Test
    public fun testBasicPromptAttr() {
        val attr = basicPromptPromptAttr()
        check(attr.name == "basic_prompt")
        check(attr.description == null)
        check(attr.arguments == null)
    }

    @kotlin.test.Test
    public fun testNamedPromptAttr() {
        val attr = namedPromptPromptAttr()
        check(attr.name == "custom_name")
        check(attr.description == null)
        check(attr.arguments == null)
    }

    @kotlin.test.Test
    public fun testDescribedPromptAttr() {
        val attr = describedPromptPromptAttr()
        check(attr.name == "described_prompt")
        check(attr.description.asDeref() == "This is a custom description")
        check(attr.arguments == null)
    }

    @kotlin.test.Test
    public fun testFullyCustomPromptAttr() {
        val attr = fullyCustomPromptPromptAttr()
        check(attr.name == "full_custom")
        check(attr.description.asDeref() == "Fully customized prompt")
        check(attr.arguments == null)
    }

    @kotlin.test.Test
    public fun testDocCommentPromptAttr() {
        val attr = docCommentPromptPromptAttr()
        check(attr.name == "doc_comment_prompt")
        check(attr.description != null)
        val desc = attr.description.unwrap()
        check(desc.contains("This is a doc comment description"))
        check(desc.contains("that spans multiple lines"))
    }

    @kotlin.test.Test
    public fun testOverrideDocPromptAttr() {
        val attr = overrideDocPromptPromptAttr()
        check(attr.name == "override_doc_prompt")
        check(attr.description.asDeref() == "This overrides the doc comment")
    }

    @kotlin.test.Test
    public fun testArgsPromptAttr() {
        val attr = argsPromptPromptAttr()
        check(attr.name == "args_prompt")
        val args = attr.arguments.asRef().unwrap()
        check(args.len() == 2)
        // Check input field
        val inputArg = (args.iter().indexOf({ a -> a.name == "input" }).takeIf { it >= 0 })!!
        check(inputArg.required == true)
        check(inputArg.description.asDeref() == "The input text to process")
        // Check config field
        val configArg = (args.iter().indexOf({ a -> a.name == "config" }).takeIf { it >= 0 })!!
        check(configArg.required == false)
        check(configArg.description.asDeref() == "Optional configuration")
    }

    @kotlin.test.Test
    public fun testComplexArgsPromptAttr() {
        val attr = complexArgsPromptPromptAttr()
        check(attr.name == "complex_args_prompt")
        val args = attr.arguments.asRef().unwrap()
        check(args.len() == 4)
        // Check requiredField
        val requiredArg = (args.iter().indexOf({ a -> a.name == "required_field" }).takeIf { it >= 0 })!!
        check(requiredArg.required == true)
        check(requiredArg.description.asDeref() == "Required field")
        // Check optionalString
        val optionalStringArg = (args.iter().indexOf({ a -> a.name == "optional_string" }).takeIf { it >= 0 })!!
        check(optionalStringArg.required == false)
        check(optionalStringArg.description.asDeref() == "An optional string parameter")
        // Check optionalNumber
        val optionalNumberArg = (args.iter().indexOf({ a -> a.name == "optional_number" }).takeIf { it >= 0 })!!
        check(optionalNumberArg.required == false)
        check(optionalNumberArg.description.asDeref() == "Optional number field")
        // Check items
        val itemsArg = (args.iter().indexOf({ a -> a.name == "items" }).takeIf { it >= 0 })!!
        check(itemsArg.required == true)
        check(itemsArg.description.asDeref() == "Array field")
    }

    @kotlin.test.Test
    public fun testSyncPromptAttr() {
        val attr = syncPromptPromptAttr()
        check(attr.name == "sync_prompt")
        check(attr.arguments == null)
    }

    @kotlin.test.Test
    public fun testPromptAttrFunctionType() {
        // Test that the generated function returns the correct type
        fun assertPromptAttrFn(arg0: () -> Prompt) {}
        assertPromptAttrFn(basicPromptPromptAttr)
        assertPromptAttrFn(namedPromptPromptAttr)
        assertPromptAttrFn(describedPromptPromptAttr)
        assertPromptAttrFn(fullyCustomPromptPromptAttr)
        assertPromptAttrFn(docCommentPromptPromptAttr)
        assertPromptAttrFn(overrideDocPromptPromptAttr)
        assertPromptAttrFn(argsPromptPromptAttr)
        assertPromptAttrFn(complexArgsPromptPromptAttr)
        assertPromptAttrFn(syncPromptPromptAttr)
    }

    @kotlin.test.Test
    public fun testGenericPromptAttr() {
        val attr = genericPromptPromptAttr()
        check(attr.name == "generic_prompt")
        check(attr.arguments == null)
    }
}
