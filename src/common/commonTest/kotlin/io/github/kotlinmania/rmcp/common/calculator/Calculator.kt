// port-lint: tests tests/common/calculator.rs
package io.github.kotlinmania.rmcp.common.calculator

public open class SumRequest(
    public var a: Int,
    public var b: Int,
) {
    public companion object
}

public open class SubRequest(
    public var a: Int,
    public var b: Int,
) {
    public companion object
}

public open class Calculator internal constructor(
    toolRouterCtorArg: ToolRouter<Calculator>,
) : ServerHandler {
    public var toolRouter: ToolRouter<Calculator> = toolRouterCtorArg
        internal set

    public open fun clone(): Calculator = Calculator(toolRouter)

    public open fun sum(destructuredArg0: Parameters<SumRequest>): String {
        val (a, b) = destructuredArg0
        return (a + b).toString()
    }

    public open fun sub(destructuredArg0: Parameters<SubRequest>): String {
        val (a, b) = destructuredArg0
        return (a - b).toString()
    }

    public open fun getInfo(): ServerInfo = Default.default().copy(instructions = "A simple calculator".into(), capabilities = ServerCapabilities.builder().enableTools().build())

    public companion object {
        public operator fun invoke(
            toolRouter: ToolRouter<Calculator>,
        ): Calculator = Calculator(
            toolRouterCtorArg = toolRouter,
        )

        public fun new(): Calculator = Calculator(toolRouter = Calculator.toolRouter())

        public fun default(): Calculator = Calculator.new()
    }
}
