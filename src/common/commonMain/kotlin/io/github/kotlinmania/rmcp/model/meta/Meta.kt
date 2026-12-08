// port-lint: source model/meta.rs
package io.github.kotlinmania.rmcp.model.meta

import io.github.kotlinmania.rmcp.model.ClientNotification
import io.github.kotlinmania.rmcp.model.ClientRequest
import io.github.kotlinmania.rmcp.model.CustomNotification
import io.github.kotlinmania.rmcp.model.CustomRequest
import io.github.kotlinmania.rmcp.model.JsonObject
import io.github.kotlinmania.rmcp.model.JsonRpcMessage
import io.github.kotlinmania.rmcp.model.NumberOrString
import io.github.kotlinmania.rmcp.model.ProgressToken
import io.github.kotlinmania.rmcp.model.ServerNotification
import io.github.kotlinmania.rmcp.model.ServerRequest
import io.github.kotlinmania.rmcp.model.extension.Extensions

public interface GetMeta {
    public fun getMetaMut(): Meta

    public fun getMeta(): Meta
}

public interface GetExtensions {
    public fun extensions(): Extensions

    public fun extensionsMut(): Extensions
}

/**
 * Trait for request params that contain the `_meta` field.
 *
 * Per the MCP 2025-11-25 spec, all request params should have an optional `_meta`
 * field that can contain a `progressToken` for tracking long-running operations.
 */
public interface RequestParamsMeta {
    /**
     * Get a reference to the meta field
     */
    public fun meta(): Meta?

    /**
     * Get a mutable reference to the meta field
     */
    public fun metaMut(): Meta?

    /**
     * Set the meta field
     */
    public fun setMeta(meta: Meta) {
        this.metaMut() = meta
    }

    /**
     * Get the progress token from meta, if present
     */
    public fun progressToken(): ProgressToken? = this.meta().andThen({ m -> m.getProgressToken() })

    /**
     * Set a progress token in meta
     */
    public fun setProgressToken(token: ProgressToken) {
        run {
            val matchVal = this.metaMut()
            when {
                matchVal != null -> {
                    val meta = matchVal
                    meta.setProgressToken(token)
                }
                else -> {
                    val none = matchVal
                    var meta1 = Meta.new()
                    meta1.setProgressToken(token)
                    none = meta1
                }
            }
        }
    }
}

/**
 * Trait for task-augmented request params that contain both `_meta` and `task` fields.
 *
 * Per the MCP 2025-11-25 spec, certain requests (like `tools / call` and `sampling / createMessage`)
 * can include a `task` field to signal that the caller wants task-augmented execution.
 */
public interface TaskAugmentedRequestParamsMeta : RequestParamsMeta {
    /**
     * Get a reference to the task field
     */
    public fun task(): JsonObject?

    /**
     * Get a mutable reference to the task field
     */
    public fun taskMut(): JsonObject?

    /**
     * Set the task field
     */
    public fun setTask(task: JsonObject) {
        this.taskMut() = task
    }
}

public fun CustomNotification.extensions(): Extensions = this.extensions

public fun CustomNotification.extensionsMut(): Extensions = this.extensions

public fun CustomNotification.getMetaMut(): Meta = this.extensionsMut().getOrInsertDefault()

public fun CustomNotification.getMeta(): Meta = run { val optRecv0 = this.extensions().get<Meta>(); val optDefault0 = Meta.staticEmpty(); optRecv0 ?: optDefault0 }

public fun CustomRequest.extensions(): Extensions = this.extensions

public fun CustomRequest.extensionsMut(): Extensions = this.extensions

public fun CustomRequest.getMetaMut(): Meta = this.extensionsMut().getOrInsertDefault()

public fun CustomRequest.getMeta(): Meta = run { val optRecv1 = this.extensions().get<Meta>(); val optDefault1 = Meta.staticEmpty(); optRecv1 ?: optDefault1 }

public fun ClientRequest.extensions(): Extensions =
    when (this) {
        is ClientRequest.PingRequest -> {
            val (v) = this as ClientRequest.PingRequest
            v.extensions
        }
        is ClientRequest.InitializeRequest -> {
            val (v1) = this as ClientRequest.InitializeRequest
            v1.extensions
        }
        is ClientRequest.CompleteRequest -> {
            val (v2) = this as ClientRequest.CompleteRequest
            v2.extensions
        }
        is ClientRequest.SetLevelRequest -> {
            val (v3) = this as ClientRequest.SetLevelRequest
            v3.extensions
        }
        is ClientRequest.GetPromptRequest -> {
            val (v4) = this as ClientRequest.GetPromptRequest
            v4.extensions
        }
        is ClientRequest.ListPromptsRequest -> {
            val (v5) = this as ClientRequest.ListPromptsRequest
            v5.extensions
        }
        is ClientRequest.ListResourcesRequest -> {
            val (v6) = this as ClientRequest.ListResourcesRequest
            v6.extensions
        }
        is ClientRequest.ListResourceTemplatesRequest -> {
            val (v7) = this as ClientRequest.ListResourceTemplatesRequest
            v7.extensions
        }
        is ClientRequest.ReadResourceRequest -> {
            val (v8) = this as ClientRequest.ReadResourceRequest
            v8.extensions
        }
        is ClientRequest.SubscribeRequest -> {
            val (v9) = this as ClientRequest.SubscribeRequest
            v9.extensions
        }
        is ClientRequest.UnsubscribeRequest -> {
            val (v10) = this as ClientRequest.UnsubscribeRequest
            v10.extensions
        }
        is ClientRequest.CallToolRequest -> {
            val (v11) = this as ClientRequest.CallToolRequest
            v11.extensions
        }
        is ClientRequest.ListToolsRequest -> {
            val (v12) = this as ClientRequest.ListToolsRequest
            v12.extensions
        }
        is ClientRequest.CustomRequest -> {
            val (v13) = this as ClientRequest.CustomRequest
            v13.extensions
        }
        is ClientRequest.GetTaskInfoRequest -> {
            val (v14) = this as ClientRequest.GetTaskInfoRequest
            v14.extensions
        }
        is ClientRequest.ListTasksRequest -> {
            val (v15) = this as ClientRequest.ListTasksRequest
            v15.extensions
        }
        is ClientRequest.GetTaskResultRequest -> {
            val (v16) = this as ClientRequest.GetTaskResultRequest
            v16.extensions
        }
        is ClientRequest.CancelTaskRequest -> {
            val (v17) = this as ClientRequest.CancelTaskRequest
            v17.extensions
        }
    }

public fun ClientRequest.extensionsMut(): Extensions =
    when (this) {
        is ClientRequest.PingRequest -> {
            val (v) = this as ClientRequest.PingRequest
            v.extensions
        }
        is ClientRequest.InitializeRequest -> {
            val (v1) = this as ClientRequest.InitializeRequest
            v1.extensions
        }
        is ClientRequest.CompleteRequest -> {
            val (v2) = this as ClientRequest.CompleteRequest
            v2.extensions
        }
        is ClientRequest.SetLevelRequest -> {
            val (v3) = this as ClientRequest.SetLevelRequest
            v3.extensions
        }
        is ClientRequest.GetPromptRequest -> {
            val (v4) = this as ClientRequest.GetPromptRequest
            v4.extensions
        }
        is ClientRequest.ListPromptsRequest -> {
            val (v5) = this as ClientRequest.ListPromptsRequest
            v5.extensions
        }
        is ClientRequest.ListResourcesRequest -> {
            val (v6) = this as ClientRequest.ListResourcesRequest
            v6.extensions
        }
        is ClientRequest.ListResourceTemplatesRequest -> {
            val (v7) = this as ClientRequest.ListResourceTemplatesRequest
            v7.extensions
        }
        is ClientRequest.ReadResourceRequest -> {
            val (v8) = this as ClientRequest.ReadResourceRequest
            v8.extensions
        }
        is ClientRequest.SubscribeRequest -> {
            val (v9) = this as ClientRequest.SubscribeRequest
            v9.extensions
        }
        is ClientRequest.UnsubscribeRequest -> {
            val (v10) = this as ClientRequest.UnsubscribeRequest
            v10.extensions
        }
        is ClientRequest.CallToolRequest -> {
            val (v11) = this as ClientRequest.CallToolRequest
            v11.extensions
        }
        is ClientRequest.ListToolsRequest -> {
            val (v12) = this as ClientRequest.ListToolsRequest
            v12.extensions
        }
        is ClientRequest.CustomRequest -> {
            val (v13) = this as ClientRequest.CustomRequest
            v13.extensions
        }
        is ClientRequest.GetTaskInfoRequest -> {
            val (v14) = this as ClientRequest.GetTaskInfoRequest
            v14.extensions
        }
        is ClientRequest.ListTasksRequest -> {
            val (v15) = this as ClientRequest.ListTasksRequest
            v15.extensions
        }
        is ClientRequest.GetTaskResultRequest -> {
            val (v16) = this as ClientRequest.GetTaskResultRequest
            v16.extensions
        }
        is ClientRequest.CancelTaskRequest -> {
            val (v17) = this as ClientRequest.CancelTaskRequest
            v17.extensions
        }
    }

public fun ClientRequest.getMetaMut(): Meta = this.extensionsMut().getOrInsertDefault()

public fun ClientRequest.getMeta(): Meta = run { val optRecv2 = this.extensions().get<Meta>(); val optDefault2 = Meta.staticEmpty(); optRecv2 ?: optDefault2 }

public fun ServerRequest.extensions(): Extensions =
    when (this) {
        is ServerRequest.PingRequest -> {
            val (v) = this as ServerRequest.PingRequest
            v.extensions
        }
        is ServerRequest.CreateMessageRequest -> {
            val (v1) = this as ServerRequest.CreateMessageRequest
            v1.extensions
        }
        is ServerRequest.ListRootsRequest -> {
            val (v2) = this as ServerRequest.ListRootsRequest
            v2.extensions
        }
        is ServerRequest.CreateElicitationRequest -> {
            val (v3) = this as ServerRequest.CreateElicitationRequest
            v3.extensions
        }
        is ServerRequest.CustomRequest -> {
            val (v4) = this as ServerRequest.CustomRequest
            v4.extensions
        }
    }

public fun ServerRequest.extensionsMut(): Extensions =
    when (this) {
        is ServerRequest.PingRequest -> {
            val (v) = this as ServerRequest.PingRequest
            v.extensions
        }
        is ServerRequest.CreateMessageRequest -> {
            val (v1) = this as ServerRequest.CreateMessageRequest
            v1.extensions
        }
        is ServerRequest.ListRootsRequest -> {
            val (v2) = this as ServerRequest.ListRootsRequest
            v2.extensions
        }
        is ServerRequest.CreateElicitationRequest -> {
            val (v3) = this as ServerRequest.CreateElicitationRequest
            v3.extensions
        }
        is ServerRequest.CustomRequest -> {
            val (v4) = this as ServerRequest.CustomRequest
            v4.extensions
        }
    }

public fun ServerRequest.getMetaMut(): Meta = this.extensionsMut().getOrInsertDefault()

public fun ServerRequest.getMeta(): Meta = run { val optRecv3 = this.extensions().get<Meta>(); val optDefault3 = Meta.staticEmpty(); optRecv3 ?: optDefault3 }

public fun ClientNotification.extensions(): Extensions =
    when (this) {
        is ClientNotification.CancelledNotification -> {
            val (v) = this as ClientNotification.CancelledNotification
            v.extensions
        }
        is ClientNotification.ProgressNotification -> {
            val (v1) = this as ClientNotification.ProgressNotification
            v1.extensions
        }
        is ClientNotification.InitializedNotification -> {
            val (v2) = this as ClientNotification.InitializedNotification
            v2.extensions
        }
        is ClientNotification.RootsListChangedNotification -> {
            val (v3) = this as ClientNotification.RootsListChangedNotification
            v3.extensions
        }
        is ClientNotification.CustomNotification -> {
            val (v4) = this as ClientNotification.CustomNotification
            v4.extensions
        }
    }

public fun ClientNotification.extensionsMut(): Extensions =
    when (this) {
        is ClientNotification.CancelledNotification -> {
            val (v) = this as ClientNotification.CancelledNotification
            v.extensions
        }
        is ClientNotification.ProgressNotification -> {
            val (v1) = this as ClientNotification.ProgressNotification
            v1.extensions
        }
        is ClientNotification.InitializedNotification -> {
            val (v2) = this as ClientNotification.InitializedNotification
            v2.extensions
        }
        is ClientNotification.RootsListChangedNotification -> {
            val (v3) = this as ClientNotification.RootsListChangedNotification
            v3.extensions
        }
        is ClientNotification.CustomNotification -> {
            val (v4) = this as ClientNotification.CustomNotification
            v4.extensions
        }
    }

public fun ClientNotification.getMetaMut(): Meta = this.extensionsMut().getOrInsertDefault()

public fun ClientNotification.getMeta(): Meta = run { val optRecv4 = this.extensions().get<Meta>(); val optDefault4 = Meta.staticEmpty(); optRecv4 ?: optDefault4 }

public fun ServerNotification.extensions(): Extensions =
    when (this) {
        is ServerNotification.CancelledNotification -> {
            val (v) = this as ServerNotification.CancelledNotification
            v.extensions
        }
        is ServerNotification.ProgressNotification -> {
            val (v1) = this as ServerNotification.ProgressNotification
            v1.extensions
        }
        is ServerNotification.LoggingMessageNotification -> {
            val (v2) = this as ServerNotification.LoggingMessageNotification
            v2.extensions
        }
        is ServerNotification.ResourceUpdatedNotification -> {
            val (v3) = this as ServerNotification.ResourceUpdatedNotification
            v3.extensions
        }
        is ServerNotification.ResourceListChangedNotification -> {
            val (v4) = this as ServerNotification.ResourceListChangedNotification
            v4.extensions
        }
        is ServerNotification.ToolListChangedNotification -> {
            val (v5) = this as ServerNotification.ToolListChangedNotification
            v5.extensions
        }
        is ServerNotification.PromptListChangedNotification -> {
            val (v6) = this as ServerNotification.PromptListChangedNotification
            v6.extensions
        }
        is ServerNotification.ElicitationCompletionNotification -> {
            val (v7) = this as ServerNotification.ElicitationCompletionNotification
            v7.extensions
        }
        is ServerNotification.CustomNotification -> {
            val (v8) = this as ServerNotification.CustomNotification
            v8.extensions
        }
    }

public fun ServerNotification.extensionsMut(): Extensions =
    when (this) {
        is ServerNotification.CancelledNotification -> {
            val (v) = this as ServerNotification.CancelledNotification
            v.extensions
        }
        is ServerNotification.ProgressNotification -> {
            val (v1) = this as ServerNotification.ProgressNotification
            v1.extensions
        }
        is ServerNotification.LoggingMessageNotification -> {
            val (v2) = this as ServerNotification.LoggingMessageNotification
            v2.extensions
        }
        is ServerNotification.ResourceUpdatedNotification -> {
            val (v3) = this as ServerNotification.ResourceUpdatedNotification
            v3.extensions
        }
        is ServerNotification.ResourceListChangedNotification -> {
            val (v4) = this as ServerNotification.ResourceListChangedNotification
            v4.extensions
        }
        is ServerNotification.ToolListChangedNotification -> {
            val (v5) = this as ServerNotification.ToolListChangedNotification
            v5.extensions
        }
        is ServerNotification.PromptListChangedNotification -> {
            val (v6) = this as ServerNotification.PromptListChangedNotification
            v6.extensions
        }
        is ServerNotification.ElicitationCompletionNotification -> {
            val (v7) = this as ServerNotification.ElicitationCompletionNotification
            v7.extensions
        }
        is ServerNotification.CustomNotification -> {
            val (v8) = this as ServerNotification.CustomNotification
            v8.extensions
        }
    }

public fun ServerNotification.getMetaMut(): Meta = this.extensionsMut().getOrInsertDefault()

public fun ServerNotification.getMeta(): Meta = run { val optRecv5 = this.extensions().get<Meta>(); val optDefault5 = Meta.staticEmpty(); optRecv5 ?: optDefault5 }

public open class Meta(
    public var value: JsonObject,
) {
    public var field0: JsonObject
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): Meta = Meta(value)

    public open fun getProgressToken(): ProgressToken? =
        this.value.get(PROGRESS_TOKEN_FIELD)?.let({ v -> when (v) {
            is Value.String -> {
                val (s) = v
                ProgressToken(NumberOrString.String(s.toString().into()))
            }
            is Value.Number -> {
                val (n) = v
                when (val matchVal1 = n.asI64()) {
                    null -> {
                        when (val matchVal = n.asU64()) {
                            null -> {
                                null
                            }
                            else -> {
                                val u = matchVal
                                if (u <= Long.MAX_VALUE.toULong()) {
                                    ProgressToken(NumberOrString.Number(u.toLong()))
                                } else {
                                    null
                                }
                            }
                        }
                    }
                    else -> {
                        val i = matchVal1
                        ProgressToken(NumberOrString.Number(i))
                    }
                }
            }
            else -> null
        } })

    public open fun setProgressToken(token: ProgressToken) {
        when (val matchVal = token.value) {
            is NumberOrString.String -> {
                val (s) = matchVal
                this.value.insert(PROGRESS_TOKEN_FIELD.toString(), Value.String(s.toString()))
            }
            is NumberOrString.Number -> {
                val (n) = matchVal
                this.value.insert(PROGRESS_TOKEN_FIELD.toString(), Value.Number(n.into()))
            }
        }
    }

    public open fun extend(other: Meta) {
        for ((k, v) in other.value.intoIter()) {
            this.value.insert(k, v)
        }
    }

    public open fun deref(): JsonObject = this.value

    public open fun derefMut(): JsonObject = this.value

    public companion object {
        public fun new(): Meta = Meta(JsonObject.new())

        /**
         * Create a new Meta with a progress token set
         */
        public fun withProgressToken(token: ProgressToken): Meta {
            val meta = Meta.new()
            meta.setProgressToken(token)
            return meta
        }

        public fun staticEmpty(): Meta {
            val EMPTY: OnceLock<Meta> = OnceLock.new()
            return EMPTY.getOrInit(Default::default)
        }
    }
}

public val PROGRESS_TOKEN_FIELD: String = "progressToken"

public fun <Req, Resp, Noti, T> JsonRpcMessage<Req, Resp, Noti>.insertExtension(value: T) where Req : GetExtensions, Noti : GetExtensions {
    when (this) {
        is JsonRpcMessage.Request<*, *, *> -> {
            val (jsonRpcRequest) = this as JsonRpcMessage.Request<*, *, *>
            jsonRpcRequest.request.extensionsMut().insert(value)
        }
        is JsonRpcMessage.Notification<*, *, *> -> {
            val (jsonRpcNotification) = this as JsonRpcMessage.Notification<*, *, *>
            jsonRpcNotification.notification.extensionsMut().insert(value)
        }
        else -> {}
    }
}
