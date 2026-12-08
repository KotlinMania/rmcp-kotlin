// port-lint: source handler/server/tool_name_validation.rs
package io.github.kotlinmania.rmcp.handler.server.toolnamevalidation

import io.github.kotlinmania.rustlang.core.str.chars

// Tool name validation utilities according to SEP: Specify Format for Tool Names
//
// Tool names SHOULD be between 1 and 128 characters in length (inclusive).
// Tool names are case-sensitive.
// Allowed characters: uppercase and lowercase ASCII letters (A-Z, a-z), digits
// (0-9), underscore (_), dash (-), and dot (.).
// Tool names SHOULD NOT contain spaces, commas, or other special characters.

/**
 * Result of tool name validation containing validation status and warnings.
 */
public open class ToolNameValidationResult(
    /**
     * Whether the tool name is valid according to the specification
     */
    public var isValid: Boolean,
    /**
     * Array of warning messages about non-conforming aspects of the tool name
     */
    public var warnings: List<String>,
) {
    public open fun clone(): ToolNameValidationResult = ToolNameValidationResult(isValid, warnings)

    public companion object {
        /**
         * Create a new validation result
         */
        public fun new(isValid: Boolean, warnings: List<String>): ToolNameValidationResult = ToolNameValidationResult(isValid = isValid, warnings = warnings)
    }
}

/**
 * Validates a tool name according to the SEP specification.
 */
public fun validateToolName(name: String): ToolNameValidationResult {
    val warnings = mutableListOf()
    // Check length
    if (name.isEmpty()) {
        return ToolNameValidationResult.new(false, mutableListOf("Tool name cannot be empty".toString()))
    }
    if (name.length > 128) {
        return ToolNameValidationResult.new(false, mutableListOf("Tool name exceeds maximum length of 128 characters (current: ${name.length})"))
    }
    // Check for specific problematic patterns (these are warnings, not validation failures)
    if (name.contains(' ')) {
        warnings.add("Tool name contains spaces, which may cause parsing issues".toString())
    }
    if (name.contains(',')) {
        warnings.add("Tool name contains commas, which may cause parsing issues".toString())
    }
    // Check for potentially confusing patterns (leading/trailing dashes, dots, slashes)
    if (name.startsWith('-') || name.endsWith('-')) {
        warnings.add("Tool name starts or ends with a dash, which may cause parsing issues in some contexts".toString())
    }
    if (name.startsWith('.') || name.endsWith('.')) {
        warnings.add("Tool name starts or ends with a dot, which may cause parsing issues in some contexts".toString())
    }
    // Check for invalid characters
    val invalidChars = mutableSetOf()
    val validChars: MutableSet<Char> = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789._-".chars().toMutableSet()
    for (ch in name.chars()) {
        if (!validChars.contains(ch)) {
            invalidChars.add(ch)
        }
    }
    if (!invalidChars.isEmpty()) {
        val invalidCharsList: List<String> = invalidChars.iter().map({ c -> "\"$c\"" }).toMutableList()
        warnings.add("Tool name contains invalid characters: " + (invalidCharsList.join(", ")).toString())
        warnings.add("Allowed characters are: A-Z, a-z, 0-9, underscore (_), dash (-), and dot (.)".toString())
        return ToolNameValidationResult.new(false, warnings)
    }
    // Verify the pattern matches (double check with character-by-character validation)
    // We've already validated characters above, just need to verify length is within bounds
    if (name.isEmpty() || name.length > 128) {
        return ToolNameValidationResult.new(false, mutableListOf("Tool name length must be between 1 and 128 characters".toString()))
    }
    return ToolNameValidationResult.new(true, warnings)
}

/**
 * Issues warnings for non-conforming tool names.
 */
public fun issueToolNameWarning(name: String, warnings: List<String>) {
    warn("Tool name validation warning for \"{}\":", name)
    for (warning in warnings) {
        warn("  - {}", warning)
    }
    warn("Tool registration will proceed, but this may cause compatibility issues.")
    warn("Consider updating the tool name to conform to the MCP tool naming standard.")
    warn("See SEP: Specify Format for Tool Names (https://github.com/modelcontextprotocol/modelcontextprotocol/issues/986) for more details.")
}

/**
 * Validates a tool name and issues warnings for non-conforming names.
 */
public fun validateAndWarnToolName(name: String): Boolean {
    val result = validateToolName(name)
    if (!result.warnings.isEmpty()) {
        issueToolNameWarning(name, result.warnings)
    }
    return result.isValid
}
