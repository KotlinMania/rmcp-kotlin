// port-lint: source handler/client/progress.rs
package io.github.kotlinmania.rmcp.handler.client.progress

import io.github.kotlinmania.rmcp.model.ProgressNotificationParam
import io.github.kotlinmania.rmcp.model.ProgressToken
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public typealias Item = ProgressNotificationParam

public typealias Dispatcher = RwLock<MutableMap<ProgressToken, Sender<ProgressNotificationParam>>>

/**
 * A dispatcher for progress notifications.
 */
public open class ProgressDispatcher internal constructor(
    dispatcherCtorArg: Dispatcher,
) {
    public var dispatcher: Dispatcher = dispatcherCtorArg
        internal set

    public open fun clone(): ProgressDispatcher = ProgressDispatcher(dispatcher)

    /**
     * Handle a progress notification by sending it to the appropriate subscriber
     */
    public open fun handleNotification(notification: ProgressNotificationParam) {
        val token = notification.progressToken
        when (val matchVal = this.dispatcher.read().get(token)) {
            null -> {}
            else -> {
                val sender = matchVal
                val sendResult = sender.send(notification)
                if (sendResult is Result.Err<*, *>) {
                    warn("Failed to send progress notification: {e}")
                }
            }
        }
    }

    /**
     * Subscribe to progress notifications for a specific token.
     *
     * If you drop the returned `ProgressSubscriber`, it will automatically unsubscribe from notifications for that token.
     */
    public open fun subscribe(progressToken: ProgressToken): ProgressSubscriber {
        val (sender, receiver) = channel(ProgressDispatcher.CHANNEL_SIZE)
        this.dispatcher.write().insert(progressToken.clone(), sender)
        val receiver1 = ReceiverStream.new(receiver)
        return ProgressSubscriber(progressToken = progressToken, receiver = receiver1, dispatcher = this.dispatcher.clone())
    }

    /**
     * Unsubscribe from progress notifications for a specific token.
     */
    public open fun unsubscribe(token: ProgressToken) {
        this.dispatcher.write().remove(token)
    }

    /**
     * Clear all dispatcher.
     */
    public open fun clear() {
        val dispatcher = this.dispatcher.write()
        dispatcher.clear()
    }

    public companion object {
        public operator fun invoke(
            dispatcher: Dispatcher,
        ): ProgressDispatcher = ProgressDispatcher(
            dispatcherCtorArg = dispatcher,
        )

        public val CHANNEL_SIZE: Int = 16

        public fun new(): ProgressDispatcher = ProgressDispatcher.default()
    }
}

public open class ProgressSubscriber internal constructor(
    public var progressToken: ProgressToken,
    receiverCtorArg: ReceiverStream<ProgressNotificationParam>,
    dispatcherCtorArg: Dispatcher,
) : Stream, AutoCloseable {
    public var receiver: ReceiverStream<ProgressNotificationParam> = receiverCtorArg
        internal set

    public var dispatcher: Dispatcher = dispatcherCtorArg
        internal set

    override fun close() {
        this.drop()
    }

    public open fun progressToken(): ProgressToken = this.progressToken

    public open fun pollNext(cx: Context): Poll<ProgressNotificationParam?> = this.receiver.pollNextUnpin(cx)

    public open fun sizeHint(): Pair<Int, Int?> = this.receiver.sizeHint()

    public open fun drop() {
        val token = this.progressToken.clone()
        this.receiver.close()
        val dispatcher = this.dispatcher.clone()
        spawn(run {
            val dispatcher1 = dispatcher.writeOwned()
            dispatcher1.remove(token)
        })
    }

    public companion object {
        public operator fun invoke(
            progressToken: ProgressToken,
            receiver: ReceiverStream<ProgressNotificationParam>,
            dispatcher: Dispatcher,
        ): ProgressSubscriber = ProgressSubscriber(
            progressToken = progressToken,
            receiverCtorArg = receiver,
            dispatcherCtorArg = dispatcher,
        )
    }
}
