// port-lint: tests tests/test_tool_macro_annotations.rs
package io.github.kotlinmania.rmcp.testtoolmacroannotations

public open class AnnotatedServer internal constructor(
    toolRouterCtorArg: ToolRouter<AnnotatedServer>,
) : ServerHandler {
    public var toolRouter: ToolRouter<AnnotatedServer> = toolRouterCtorArg
        internal set

    public open fun clone(): AnnotatedServer = AnnotatedServer(toolRouter)

    // Tool with inline comments for documentation

    /**
     * Direct annotation test tool
     * This is used to test tool annotations
     */
    public open fun directAnnotatedTool(input: String): String = "Direct: $input"

    public companion object {
        public operator fun invoke(
            toolRouter: ToolRouter<AnnotatedServer>,
        ): AnnotatedServer = AnnotatedServer(
            toolRouterCtorArg = toolRouter,
        )
    }
}

public class TestToolMacroAnnotationsTests {
    @kotlin.test.Test
    public fun testDirectToolAttributes() {
        // Get the tool definition
        val tool = AnnotatedServer.directAnnotatedToolToolAttr()
        // Verify basic properties
        check(tool.name == "direct-annotated-tool")
        // Verify description is extracted from doc comments
        check(tool.description != null)
        check(tool.description.asRef().unwrap().contains("Direct annotation test tool"))
        val annotations = tool.annotations.unwrap()
        check(annotations.title.asRef().unwrap() == "Annotated Tool")
        check(annotations.readOnlyHint == true)
    }
}
