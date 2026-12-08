// port-lint: tests tests/test_tool_routers.rs
package io.github.kotlinmania.rmcp.testtoolrouters

import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.ptr.writeBytes
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public open class TestHandler<T>(
    public var marker: Unit,
) : ServerHandler {
    public open fun asyncMethod(destructuredArg0: Parameters<Request>) {
        val fields = destructuredArg0
        (fields).let { }
    }

    public open fun syncMethod(destructuredArg0: Parameters<Request>) {
        val fields = destructuredArg0
        (fields).let { }
    }

    public companion object
}

public open class Request(
    public var fields: MutableMap<String, String>,
) {
    public companion object
}

public open class Sum(
    public var a: Int,
    public var b: Int,
) {
    public companion object {
        public fun typeLayout(): TypeLayout<Sum> =
            object : TypeLayout<Sum> {
                override val alignBytes: Long = 4L
                override val sizeBytes: Long = 8L
                override fun readNative(addr: Long): Sum =
                    Sum(
                        (PrimitiveLayouts.I32).readNative(addr),
                        (PrimitiveLayouts.I32).readNative(addr + 4L),
                    )
                override fun writeNative(addr: Long, value: Sum) {
                    (PrimitiveLayouts.I32).writeNative(addr, value.a)
                    (PrimitiveLayouts.I32).writeNative(addr + 4L, value.b)
                }
                override fun readBytes(buf: ByteArray, offset: Int): Sum =
                    Sum(
                        (PrimitiveLayouts.I32).readBytes(buf, offset),
                        (PrimitiveLayouts.I32).readBytes(buf, offset + 4),
                    )
                override fun writeBytes(buf: ByteArray, offset: Int, value: Sum) {
                    (PrimitiveLayouts.I32).writeBytes(buf, offset, value.a)
                    (PrimitiveLayouts.I32).writeBytes(buf, offset + 4, value.b)
                }
            }
    }
}

public fun asyncFunction(destructuredArg0: Parameters<Request>) {
    val fields = destructuredArg0
    (fields).let { }
}

public fun <T> asyncFunction2(callee: TestHandler<T>): BoxFuture<Unit> = Box.pin(Unit)

public fun <S, H, A> assertHandler(handler: H) where H : CallToolHandler<S, A> {}

public class TestToolRoutersTests {
    @kotlin.test.Test
    public fun testToolRouter() {
        val testToolRouter: ToolRouter<TestHandler<Unit>> = ToolRouter.new().withRoute(Pair(asyncFunctionToolAttr(), ::asyncFunction)).withRoute(Pair(asyncFunction2ToolAttr(), ::asyncFunction2)) + TestHandler.testRouter1() + TestHandler.testRouter2()
        val tools = testToolRouter.listAll()
        check(tools.len() == 4)
        assertHandler({ it.asyncMethod() })
    }
}
