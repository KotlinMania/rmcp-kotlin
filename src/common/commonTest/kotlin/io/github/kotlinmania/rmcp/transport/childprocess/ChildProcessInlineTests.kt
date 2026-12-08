// port-lint: tests transport/child_process.rs
package io.github.kotlinmania.rmcp.transport.childprocess

import io.github.kotlinmania.rustlang.core.result.Result

public class ChildProcessInlineTests {
    @kotlin.test.Test
    public fun testTokioChildProcessDrop() {
        val r =
            TokioChildProcess.new(Command.new("sleep").configure({ cmd ->
                cmd.arg("30")
            }))
        check(r.isOk())
        val childProcess = r.unwrap()
        val id = childProcess.id()
        check(id != null)
        val id1 = id.unwrap()
        // Drop the child process
        (childProcess).let { }
        // Wait a moment to allow the cleanup task to run
        sleep(Duration.fromSecs(MAX_WAIT_ON_DROP_SECS + 1uL))
        // Check if the process is still running
        val status = Command.new("ps").arg("-p").arg(id1.toString()).status()
        when (status) { is Result.Ok<*, *> -> {
            val status1 = status.okValue()
            check(!status1.success()) { "Process with PID $id1 is still running" }
        }; is Result.Err<*, *> -> {
            val e = status.errValue()
            error("Failed to check process status: $e")
        } }
    }

    @kotlin.test.Test
    public fun testTokioChildProcessGracefulShutdown() {
        val r =
            TokioChildProcess.new(Command.new("sleep").configure({ cmd ->
                cmd.arg("30")
            }))
        check(r.isOk())
        val childProcess = r.unwrap()
        val id = childProcess.id()
        check(id != null)
        val id1 = id.unwrap()
        childProcess.gracefulShutdown().unwrap()
        // Wait a moment to allow the cleanup task to run
        sleep(Duration.fromSecs(MAX_WAIT_ON_DROP_SECS + 1uL))
        // Check if the process is still running
        val status = Command.new("ps").arg("-p").arg(id1.toString()).status()
        when (status) { is Result.Ok<*, *> -> {
            val status1 = status.okValue()
            check(!status1.success()) { "Process with PID $id1 is still running" }
        }; is Result.Err<*, *> -> {
            val e = status.errValue()
            error("Failed to check process status: $e")
        } }
    }
}
