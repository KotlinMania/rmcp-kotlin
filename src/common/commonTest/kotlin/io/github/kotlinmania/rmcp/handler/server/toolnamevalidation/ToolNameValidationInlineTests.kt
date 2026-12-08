// port-lint: tests handler/server/tool_name_validation.rs
package io.github.kotlinmania.rmcp.handler.server.toolnamevalidation

// Tool name validation utilities according to SEP: Specify Format for Tool Names
//
// Tool names SHOULD be between 1 and 128 characters in length (inclusive).
// Tool names are case-sensitive.
// Allowed characters: uppercase and lowercase ASCII letters (A-Z, a-z), digits
// (0-9), underscore (_), dash (-), and dot (.).
// Tool names SHOULD NOT contain spaces, commas, or other special characters.

public class ToolNameValidationInlineTests {
    @kotlin.test.Test
    public fun testValidToolNames() {
        val maxLengthName = "a".repeat(128)
        val validNames = mutableListOf("my_tool", "MyTool", "my-tool", "my.tool", "tool123", "a", maxLengthName)
        for (name in validNames) {
            val result = validateToolName(name)
            check(result.isValid) { "Tool name '$name' should be valid" }
        }
    }

    @kotlin.test.Test
    public fun testEmptyToolName() {
        val result = validateToolName("")
        check(!result.isValid)
        check(result.warnings.contains("Tool name cannot be empty".toString()))
    }

    @kotlin.test.Test
    public fun testTooLongToolName() {
        val name = "a".repeat(129)
        val result = validateToolName(name)
        check(!result.isValid)
        check(result.warnings[0].contains("exceeds maximum length"))
    }

    @kotlin.test.Test
    public fun testToolNameWithSpaces() {
        val result = validateToolName("my tool")
        check(!result.isValid)
        check(result.warnings.any({ w -> w.contains("contains spaces") }))
    }

    @kotlin.test.Test
    public fun testToolNameWithCommas() {
        val result = validateToolName("my,tool")
        check(!result.isValid)
        check(result.warnings.any({ w -> w.contains("contains commas") }))
    }

    @kotlin.test.Test
    public fun testToolNameStartingWithDash() {
        val result = validateToolName("-tool")
        check(result.isValid)
        // Still valid, but has warning
        check(result.warnings.any({ w -> w.contains("starts or ends with a dash") }))
    }

    @kotlin.test.Test
    public fun testToolNameEndingWithDot() {
        val result = validateToolName("tool.")
        check(result.isValid)
        // Still valid, but has warning
        check(result.warnings.any({ w -> w.contains("starts or ends with a dot") }))
    }

    @kotlin.test.Test
    public fun testToolNameWithInvalidCharacters() {
        val result = validateToolName("my@tool")
        check(!result.isValid)
        check(result.warnings.any({ w -> w.contains("contains invalid characters") }))
    }

    @kotlin.test.Test
    public fun testToolNameAllSpecialCharactersAllowed() {
        val validChars = mutableListOf('_', '-', '.')
        for (ch in validChars) {
            val name = "tool$ch"
            val result = validateToolName(name)
            check(result.isValid) { "Tool name with character '$ch' should be valid" }
        }
    }

    @kotlin.test.Test
    public fun testMinimumLength() {
        val result = validateToolName("a")
        check(result.isValid)
    }

    @kotlin.test.Test
    public fun testMaximumLength() {
        val name = "a".repeat(128)
        val result = validateToolName(name)
        check(result.isValid)
    }
}
