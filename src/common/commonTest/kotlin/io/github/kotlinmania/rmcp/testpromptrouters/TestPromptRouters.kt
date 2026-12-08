// port-lint: tests tests/test_prompt_routers.rs
package io.github.kotlinmania.rmcp.testpromptrouters

import io.github.kotlinmania.rmcp.testnotification.Server
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.ptr.writeBytes
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public open class TestHandler<T>(
    public var marker: Unit,
) : ServerHandler {
    public open fun asyncMethod(destructuredArg0: Parameters<Request>): List<PromptMessage> {
        val fields = destructuredArg0
        (fields).let { }
        return mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Async method response"))
    }

    public open fun syncMethod(destructuredArg0: Parameters<Request>): List<PromptMessage> {
        val fields = destructuredArg0
        (fields).let { }
        return mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Sync method response"))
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

public fun asyncFunction(destructuredArg0: Parameters<Request>): List<PromptMessage> {
    val fields = destructuredArg0
    (fields).let { }
    return mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Async function response"))
}

public fun <T> asyncFunction2(callee: TestHandler<T>): BoxFuture<GetPromptResult> = Box.pin(GetPromptResult(description = "Async function 2".toString(), messages = mutableListOf(PromptMessage.newText(PromptMessageRole.Assistant, "Async function 2 response"))))

public class TestPromptRoutersTests {
    @kotlin.test.Test
    public fun testPromptRouter() {
        val testPromptRouter =
            TestHandler.testRouter().withRoute(Server.PromptRoute.newDyn(asyncFunctionPromptAttr(), closure@{ context ->
                Box.pin(run {
                    val params = when (val tryResult = Parameters.fromContextPart(context)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return@closure Result.Err(tryResult.errValue()) }
                    val result = asyncFunction(params)
                    result.intoGetPromptResult()
                })
            })).withRoute(Server.PromptRoute.newDyn(asyncFunction2PromptAttr(), { context ->
                Box.pin(run {
                    val result = asyncFunction2(context.server)
                    result.intoGetPromptResult()
                })
            }))
        val prompts = testPromptRouter.listAll()
        check(prompts.len() == 4)
    }
}
