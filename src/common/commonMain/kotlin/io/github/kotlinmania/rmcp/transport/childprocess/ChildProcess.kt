// port-lint: source transport/child_process.rs
package io.github.kotlinmania.rmcp.transport.childprocess

import io.github.kotlinmania.rmcp.service.RxJsonRpcMessage
import io.github.kotlinmania.rmcp.service.TxJsonRpcMessage
import io.github.kotlinmania.rmcp.service.client.RoleClient
import io.github.kotlinmania.rmcp.transport.Transport
import io.github.kotlinmania.rmcp.transport.asyncrw.AsyncRwTransport
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

public val MAX_WAIT_ON_DROP_SECS: ULong = 3uL

/**
 * The parts of a child process.
 */
public typealias ChildProcessParts = List<Any?>

/**
 * Extract the stdio handles from a spawned child.
 * Returns `(child, stdout, stdin, stderr)` where `stderr` is `Some` only
 * if the process was spawned with `Stdio.piped()`.
 */
public fun childProcess(child: ChildWrapper): Result<ChildProcessParts, Error> {
    val childStdin =
        when (val matchVal = child.innerMut().stdin().take()) {
            null -> { return Result.Err<ChildProcessParts, Error>(Error.other("stdin was already taken")) }
            else -> {
                val stdin = matchVal
                stdin
            }
        }
    val childStdout =
        when (val matchVal1 = child.innerMut().stdout().take()) {
            null -> { return Result.Err<ChildProcessParts, Error>(Error.other("stdout was already taken")) }
            else -> {
                val stdout = matchVal1
                stdout
            }
        }
    val childStderr = child.innerMut().stderr().take()
    return Result.Ok<ChildProcessParts, Error>(listOf(child, childStdout, childStdin, childStderr))
}

public open class TokioChildProcess internal constructor(
    public var child: ChildWithCleanup,
    transportCtorArg: AsyncRwTransport<RoleClient, ChildStdout, ChildStdin>,
) : Transport<RoleClient, Error> {
    public var transport: AsyncRwTransport<RoleClient, ChildStdout, ChildStdin> = transportCtorArg
        internal set

    /**
     * Get the process ID of the child process.
     */
    public open fun id(): UInt? {
        return (this.child.inner ?: return null).id()
    }

    /**
     * Gracefully shutdown the child process
     *
     * This will first close the transport to the child process (the server),
     * and wait for the child process to exit normally with a timeout.
     * If the child process doesn't exit within the timeout, it will be killed.
     */
    public open fun gracefulShutdown(): Result<Unit, Error> {
        when (val matchVal = this.child.inner.also { this.child.inner = null }) {
            null -> {}
            else -> {
                val child = matchVal
                when (val tryResult = this.transport.close()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, Error>(tryResult.errValue()) }
                val waitFut = child.wait()
                select(tokio, time, sleep, std, time, Duration, fromSecs, MAX_WAIT_ON_DROP_SECS, Err, e, Box, intoPin, child, kill, tracing, warn, "Error killing child: {e}", Err, e, res, waitFut, res, Ok, status, tracing, info, "Child exited gracefully {}", status, Err, e, tracing, warn, "Error waiting for child: {e}", Err, e)
            }
        }
        return Result.Ok<Unit, Error>(Unit)
    }

    /**
     * Take ownership of the inner child process
     */
    public open fun intoInner(): ChildWrapper? = this.child.inner.also { this.child.inner = null }

    /**
     * Split this helper into a reader (stdout) and writer (stdin).
     */
    public open fun split(): Pair<TokioChildProcessOut, ChildStdin> {
        error("This method is deprecated, use the Transport trait implementation instead")
    }

    public override fun send(item: TxJsonRpcMessage<RoleClient>): Future<Result<Unit, Error>> = this.transport.send(item)

    public override fun receive(): Future<RxJsonRpcMessage<RoleClient>?> = this.transport.receive()

    public override fun close(): Future<Result<Unit, Error>> = this.gracefulShutdown()

    public companion object {
        public operator fun invoke(
            child: ChildWithCleanup,
            transport: AsyncRwTransport<RoleClient, ChildStdout, ChildStdin>,
        ): TokioChildProcess = TokioChildProcess(
            child = child,
            transportCtorArg = transport,
        )

        /**
         * Convenience: spawn with default `piped` stdio
         */
        public fun new(command: Any): Result<TokioChildProcess, Error> {
            val (proc, ignored) = when (val tryResult = TokioChildProcessBuilder.new(command).spawn()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<TokioChildProcess, Error>(tryResult.errValue()) }
            return Result.Ok<TokioChildProcess, Error>(proc)
        }

        /**
         * Builder entry-point allowing fine-grained stdio control.
         */
        public fun builder(command: Any): TokioChildProcessBuilder = TokioChildProcessBuilder.new(command)
    }
}

public open class ChildWithCleanup(
    public var inner: ChildWrapper?,
) : AutoCloseable {
    override fun close() {
        this.drop()
    }

    public open fun drop() {
        // We should not use startKill(), instead we should use kill() to avoid zombies
        when (val matchVal = this.inner.also { this.inner = null }) {
            null -> {}
            else -> {
                val inner = matchVal
                // We don't care about the result, just try to kill it
                spawn(when (val matchVal1 = Box.intoPin(inner.kill())) {
                    is Result.Err<*, *> -> {
                        val e = matchVal1.errValue()
                        warn("Error killing child process: {}", e)
                    }
                    else -> {}
                })
            }
        }
    }

    public companion object
}

/**
 * Get the process ID of the child process.
 */
public fun TokioChildProcessOut.id(): UInt? {
    return (this.child.inner ?: return null).id()
}

public fun TokioChildProcessOut.pollRead(cx: Context, buf: ReadBuf): Poll<Result<Unit, Error>> = this.project().childStdout.pollRead(cx, buf)

/**
 * Builder for `TokioChildProcess` allowing custom `Stdio` configuration.
 */
public open class TokioChildProcessBuilder(
    public var cmd: CommandWrap,
    public var stdin: Stdio,
    public var stdout: Stdio,
    public var stderr: Stdio,
) {
    /**
     * Override the child stdin configuration.
     */
    public open fun stdin(io: Any): TokioChildProcessBuilder {
        this.stdin = io.into()
        return this
    }

    /**
     * Override the child stdout configuration.
     */
    public open fun stdout(io: Any): TokioChildProcessBuilder {
        this.stdout = io.into()
        return this
    }

    /**
     * Override the child stderr configuration.
     */
    public open fun stderr(io: Any): TokioChildProcessBuilder {
        this.stderr = io.into()
        return this
    }

    /**
     * Spawn the child process. Returns the transport plus an optional captured stderr handle.
     */
    public open fun spawn(): Result<Pair<TokioChildProcess, ChildStderr?>, Error> {
        this.cmd.commandMut().stdin(this.stdin).stdout(this.stdout).stderr(this.stderr)
        val (child, stdout, stdin, stderrOpt) = when (val tryResult = childProcess(when (val tryResult = this.cmd.spawn()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Pair<TokioChildProcess, ChildStderr?>, Error>(tryResult.errValue()) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Pair<TokioChildProcess, ChildStderr?>, Error>(tryResult.errValue()) }
        val transport = AsyncRwTransport.new(stdout, stdin)
        val proc = TokioChildProcess(child = ChildWithCleanup(inner = child), transport = transport)
        return Result.Ok<Pair<TokioChildProcess, ChildStderr?>, Error>(Pair(proc, stderrOpt))
    }

    public companion object {
        public fun new(cmd: Any): TokioChildProcessBuilder = TokioChildProcessBuilder(cmd = cmd.into(), stdin = Stdio.piped(), stdout = Stdio.piped(), stderr = Stdio.inherit())
    }
}

public interface ConfigureCommandExt<T> {
    public fun configure(f: (T) -> Unit): T
}

public fun Command.configure(f: (Command) -> Unit): Command {
    f(this)
    return this
}
