// port-lint: tests tests/test_task.rs
package io.github.kotlinmania.rmcp.testtask

import io.github.kotlinmania.rustlang.core.RustAny
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.core.time.Duration

public open class DummyTransport(
    public var id: String,
    public var value: UInt,
) : OperationResultTransport {
    public open fun operationId(): String = this.id

    public open fun asAny(): RustAny = this

    public companion object
}

public class TestTaskTests {
    @kotlin.test.Test
    public fun executesEnqueuedFuture() {
        val processor = OperationProcessor.new()
        val descriptor = OperationDescriptor.new("op1", "dummy")
        val future =
            Box.pin(run {
                sleep(Duration.fromMillis(10))
                Result.Ok(((DummyTransport(id = "op1".toString(), value = 42u) as Any?) as OperationResultTransport))
            })
        processor.submitOperation(OperationMessage.new(descriptor, future)).expect("submit operation")
        sleep(Duration.fromMillis(30))
        val results = processor.peekCompleted()
        check(results.len() == 1)
        val payload = results[0].result.asRef().unwrap().asAny().downcastRef<DummyTransport>().unwrap()
        check(payload.value == 42)
    }

    @kotlin.test.Test
    public fun rejectsDuplicateOperationIds() {
        val processor = OperationProcessor.new()
        val descriptor = OperationDescriptor.new("dup", "dummy")
        val future = Box.pin(Result.Ok(((DummyTransport(id = "dup".toString(), value = 1u) as Any?) as OperationResultTransport)))
        processor.submitOperation(OperationMessage.new(descriptor, future)).expect("first submit")
        val descriptorDup = OperationDescriptor.new("dup", "dummy")
        val futureDup = Box.pin(Result.Ok(((DummyTransport(id = "dup".toString(), value = 2u) as Any?) as OperationResultTransport)))
        val err = processor.submitOperation(OperationMessage.new(descriptorDup, futureDup)).expectErr("duplicate should fail")
        check("$err".contains("already running"))
    }
}
