// port-lint: source task_manager.rs
package io.github.kotlinmania.rmcp.taskmanager

import io.github.kotlinmania.rmcp.model.CallToolResult
import io.github.kotlinmania.rmcp.model.ClientRequest
import io.github.kotlinmania.rmcp.service.RequestContext
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rustlang.core.RustAny
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.pin.Pin
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rmcp.error.RmcpError as Error
import io.github.kotlinmania.rmcp.model.ErrorData as McpError

/**
 * Boxed future that represents an asynchronous operation managed by the processor.
 */
public typealias OperationFuture = Pin<Future<Result<OperationResultTransport, Error>>>

/**
 * Describes metadata associated with an enqueued task.
 */
public open class OperationDescriptor internal constructor(
    public var operationId: String,
    public var name: String,
    public var clientRequest: ClientRequest?,
    contextCtorArg: RequestContext<RoleServer>?,
    public var ttl: ULong?,
) {
    public var context: RequestContext<RoleServer>? = contextCtorArg
        internal set

    public open fun clone(): OperationDescriptor = OperationDescriptor(operationId, name, clientRequest, context, ttl)

    public open fun withClientRequest(request: ClientRequest): OperationDescriptor {
        this.clientRequest = request
        return this
    }

    public open fun withContext(context: RequestContext<RoleServer>): OperationDescriptor {
        this.context = context
        return this
    }

    public open fun withTtl(ttl: ULong): OperationDescriptor {
        this.ttl = ttl
        return this
    }

    public companion object {
        public operator fun invoke(
            operationId: String,
            name: String,
            clientRequest: ClientRequest?,
            context: RequestContext<RoleServer>?,
            ttl: ULong?,
        ): OperationDescriptor = OperationDescriptor(
            operationId = operationId,
            name = name,
            clientRequest = clientRequest,
            contextCtorArg = context,
            ttl = ttl,
        )

        public fun new(operationId: Any, name: Any): OperationDescriptor = OperationDescriptor(operationId = operationId.into(), name = name.into(), clientRequest = null, context = null, ttl = null)
    }
}

/**
 * Operation message describing a unit of asynchronous work.
 */
public open class OperationMessage internal constructor(
    public var descriptor: OperationDescriptor,
    futureCtorArg: OperationFuture,
) {
    public var future: OperationFuture = futureCtorArg
        internal set

    public companion object {
        public operator fun invoke(
            descriptor: OperationDescriptor,
            future: OperationFuture,
        ): OperationMessage = OperationMessage(
            descriptor = descriptor,
            futureCtorArg = future,
        )

        public fun new(descriptor: OperationDescriptor, future: OperationFuture): OperationMessage = OperationMessage(descriptor = descriptor, future = future)
    }
}

/**
 * Trait for operation result transport
 */
public interface OperationResultTransport {
    public fun operationId(): String

    public fun asAny(): RustAny
}

// ===== Operation Processor =====
public val DEFAULT_TASK_TIMEOUT_SECS: ULong = 300uL

// 5 minutes

/**
 * Operation processor that coordinates extractors and handlers
 */
public open class OperationProcessor internal constructor(
    /**
     * Currently running tasks keyed by id
     */
    public var runningTasks: MutableMap<String, RunningTask>,
    /**
     * Completed results waiting to be collected
     */
    public var completedResults: MutableList<TaskResult>,
    taskResultReceiverCtorArg: mpsc.UnboundedReceiver<TaskResult>,
    taskResultSenderCtorArg: mpsc.UnboundedSender<TaskResult>,
) {
    public var taskResultReceiver: mpsc.UnboundedReceiver<TaskResult> = taskResultReceiverCtorArg
        internal set

    public var taskResultSender: mpsc.UnboundedSender<TaskResult> = taskResultSenderCtorArg
        internal set

    /**
     * Submit an operation for asynchronous execution.
     */
    public open fun submitOperation(message: OperationMessage): Result<Unit, Error> {
        if (this.runningTasks.containsKey(message.descriptor.operationId)) {
            return Result.Err<Unit, Error>(Error.TaskError("Operation with id ${message.descriptor.operationId} is already running"))
        }
        this.spawnAsyncTask(message)
        return Result.Ok<Unit, Error>(Unit)
    }

    public open fun spawnAsyncTask(message: OperationMessage) {
        val descriptor = message.descriptor
        val future = message.future
        val taskId = descriptor.operationId.clone()
        val timeoutSecs = run { val optRecv0 = descriptor.ttl; val optDefault0 = DEFAULT_TASK_TIMEOUT_SECS; optRecv0 ?: optDefault0 }
        val sender = this.taskResultSender.clone()
        val descriptorForResult = descriptor.clone()
        val timedFuture =
            if (timeoutSecs != null) {
                val secs = timeoutSecs
                run {
                    val matchVal = timeout(Duration.fromSecs(secs), future)
                    when (matchVal) { is Result.Ok<*, *> -> {
                        val result = matchVal.okValue()
                        result
                    }; is Result.Err<*, *> -> {
                        Result.Err(Error.TaskError("Operation timed out".toString()))
                    } }
                }
            } else {
                future
            }
        val handle =
            spawn(run {
                val result1 = timedFuture
                val taskResult = TaskResult(descriptor = descriptorForResult, result = result1)
                sender.send(taskResult)
            })
        val runningTask = RunningTask(taskHandle = handle, startedAt = Instant.now(), timeout = timeoutSecs, descriptor = descriptor)
        this.runningTasks.put(taskId, runningTask)
    }

    /**
     * Collect completed results from running tasks and remove them from the running tasks map.
     */
    public open fun collectCompletedResults() {
        while (true) {
            val matchVal = this.taskResultReceiver.tryRecv()
            if (matchVal !is Result.Ok<*, *>) break
            val result = matchVal.okValue()
            this.runningTasks.remove(result.descriptor.operationId)
            this.completedResults.add(result)
        }
    }

    /**
     * Check for tasks that have exceeded their timeout and handle them appropriately.
     */
    public open fun checkTimeouts() {
        this.collectCompletedResults()
        val now = Instant.now()
        val timedOutTasks = mutableListOf()
        for ((taskId, task) in this.runningTasks) {
            when (val matchVal = task.timeout) {
                null -> {}
                else -> {
                    val timeoutDuration = matchVal
                    if (now.durationSince(task.startedAt).asSecs() > timeoutDuration) {
                        task.taskHandle.abort()
                        timedOutTasks.add(taskId.clone())
                    }
                }
            }
        }
        for (taskId1 in timedOutTasks) {
            when (val matchVal1 = this.runningTasks.remove(taskId1)) {
                null -> {}
                else -> {
                    val task1 = matchVal1
                    val timeoutResult = TaskResult(descriptor = task1.descriptor, result = Result.Err<OperationResultTransport, Error>(Error.TaskError("Operation timed out".toString())))
                    this.completedResults.add(timeoutResult)
                }
            }
        }
    }

    /**
     * Get the number of running tasks.
     */
    public open fun runningTaskCount(): Int {
        this.collectCompletedResults()
        return this.runningTasks.size
    }

    /**
     * Cancel all running tasks.
     */
    public open fun cancelAllTasks() {
        for ((_, task) in this.runningTasks.drain()) {
            task.taskHandle.abort()
        }
        while (this.taskResultReceiver.tryRecv().isOk()) {}
        this.completedResults.clear()
    }

    /**
     * List running task ids.
     */
    public open fun listRunning(): List<String> {
        this.collectCompletedResults()
        return this.runningTasks.keys().cloned().toMutableList()
    }

    /**
     * Returns a snapshot of completed task results.
     */
    public open fun peekCompleted(): List<TaskResult> {
        this.collectCompletedResults()
        return this.completedResults
    }

    /**
     * Fetch the metadata for a running or recently completed task.
     */
    public open fun taskDescriptor(taskId: String): OperationDescriptor? {
        when (val matchVal = this.runningTasks.get(taskId)) {
            null -> {}
            else -> {
                val task = matchVal
                return task.descriptor
            }
        }
        return (ArrayDeque(this.completedResults).rev().indexOf({ result -> result.descriptor.operationId == taskId }).takeIf { it >= 0 })?.let({ result -> result.descriptor })
    }

    /**
     * Attempt to cancel a running task.
     */
    public open fun cancelTask(taskId: String): Boolean {
        this.collectCompletedResults()
        when (val matchVal = this.runningTasks.remove(taskId)) {
            null -> {}
            else -> {
                val task = matchVal
                task.taskHandle.abort()
                // Insert a cancelled result so callers can observe the terminal state.
                val cancelResult = TaskResult(descriptor = task.descriptor, result = Result.Err<OperationResultTransport, Error>(Error.TaskError("Operation cancelled".toString())))
                this.completedResults.add(cancelResult)
                return true
            }
        }
        return false
    }

    /**
     * Retrieve a completed task result if available.
     */
    public open fun takeCompletedResult(taskId: String): TaskResult? {
        this.collectCompletedResults()
        return when (val matchVal = this.completedResults.indexOfFirst({ result -> result.descriptor.operationId == taskId }).takeIf { it >= 0 }) {
            null -> {
                null
            }
            else -> {
                val position = matchVal
                this.completedResults.remove(position)
            }
        }
    }

    public companion object {
        public operator fun invoke(
            runningTasks: MutableMap<String, RunningTask>,
            completedResults: MutableList<TaskResult>,
            taskResultReceiver: mpsc.UnboundedReceiver<TaskResult>,
            taskResultSender: mpsc.UnboundedSender<TaskResult>,
        ): OperationProcessor = OperationProcessor(
            runningTasks = runningTasks,
            completedResults = completedResults,
            taskResultReceiverCtorArg = taskResultReceiver,
            taskResultSenderCtorArg = taskResultSender,
        )

        public fun default(): OperationProcessor = OperationProcessor.new()

        public fun new(): OperationProcessor {
            val (taskResultSender, taskResultReceiver) = mpsc.unboundedChannel()
            return OperationProcessor(runningTasks = mutableMapOf(), completedResults = mutableListOf(), taskResultReceiver = taskResultReceiver, taskResultSender = taskResultSender)
        }
    }
}

public open class RunningTask internal constructor(
    taskHandleCtorArg: JoinHandle<Unit>,
    public var startedAt: Instant,
    public var timeout: ULong?,
    public var descriptor: OperationDescriptor,
) {
    public var taskHandle: JoinHandle<Unit> = taskHandleCtorArg
        internal set

    public companion object {
        public operator fun invoke(
            taskHandle: JoinHandle<Unit>,
            startedAt: Instant,
            timeout: ULong?,
            descriptor: OperationDescriptor,
        ): RunningTask = RunningTask(
            taskHandleCtorArg = taskHandle,
            startedAt = startedAt,
            timeout = timeout,
            descriptor = descriptor,
        )
    }
}

public open class TaskResult internal constructor(
    public var descriptor: OperationDescriptor,
    resultCtorArg: Result<OperationResultTransport, Error>,
) {
    public var result: Result<OperationResultTransport, Error> = resultCtorArg
        internal set

    public companion object {
        public operator fun invoke(
            descriptor: OperationDescriptor,
            result: Result<OperationResultTransport, Error>,
        ): TaskResult = TaskResult(
            descriptor = descriptor,
            resultCtorArg = result,
        )
    }
}

/**
 * Helper to generate an ISO 8601 timestamp for task metadata.
 */
public fun currentTimestamp(): String = Utc.now().toRfc3339()

/**
 * Result transport for tool calls executed as tasks.
 */
public open class ToolCallTaskResult internal constructor(
    public var id: String,
    resultCtorArg: Result<CallToolResult, McpError>,
) : OperationResultTransport {
    public var result: Result<CallToolResult, McpError> = resultCtorArg
        internal set

    public override fun operationId(): String = this.id

    public override fun asAny(): RustAny = this

    public companion object {
        public operator fun invoke(
            id: String,
            result: Result<CallToolResult, McpError>,
        ): ToolCallTaskResult = ToolCallTaskResult(
            id = id,
            resultCtorArg = result,
        )

        public fun new(id: Any, result: Result<CallToolResult, McpError>): ToolCallTaskResult = ToolCallTaskResult(id = id.into(), result = result)
    }
}
