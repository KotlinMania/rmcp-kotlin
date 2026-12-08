// port-lint: source transport/common/client_side_sse.rs
package io.github.kotlinmania.rmcp.transport.common.clientsidesse

import io.github.kotlinmania.rmcp.model.ServerJsonRpcMessage
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.cmp.max
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.num.pow
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.task.poll.Poll
import io.github.kotlinmania.rustlang.core.time.Duration

public typealias Future = Ready<Result<BoxedSseResponse, Error>>

public typealias Item<R> = Result<ServerJsonRpcMessage, R.Error>

public typealias BoxedSseResponse = BoxStream<Result<Sse, SseError>>

public interface SseRetryPolicy {
    public fun retry(currentTimes: Int): Duration?
}

public open class FixedInterval(
    public var maxTimes: Int?,
    public var duration: Duration,
) : SseRetryPolicy {
    public open fun clone(): FixedInterval = FixedInterval(maxTimes, duration)

    public override fun retry(currentTimes: Int): Duration? {
        when (val matchVal = this.maxTimes) {
            null -> {}
            else -> {
                val maxTimes = matchVal
                if (currentTimes >= maxTimes) {
                    return null
                }
            }
        }
        return this.duration
    }

    public companion object {
        public val DEFAULT_MIN_DURATION: Duration = Duration.fromMillis(1000)

        public fun default(): FixedInterval = FixedInterval(maxTimes = null, duration = FixedInterval.DEFAULT_MIN_DURATION)
    }
}

public open class ExponentialBackoff(
    public var maxTimes: Int?,
    public var baseDuration: Duration,
) : SseRetryPolicy {
    public open fun clone(): ExponentialBackoff = ExponentialBackoff(maxTimes, baseDuration)

    public override fun retry(currentTimes: Int): Duration? {
        when (val matchVal = this.maxTimes) {
            null -> {}
            else -> {
                val maxTimes = matchVal
                if (currentTimes >= maxTimes) {
                    return null
                }
            }
        }
        return this.baseDuration * (2u.pow(currentTimes.toUInt()))
    }

    public companion object {
        public val DEFAULT_DURATION: Duration = Duration.fromMillis(1000)

        public fun default(): ExponentialBackoff = ExponentialBackoff(maxTimes = null, baseDuration = ExponentialBackoff.DEFAULT_DURATION)
    }
}

public open class NeverRetry : SseRetryPolicy {
    public open fun clone(): NeverRetry = NeverRetry()

    public override fun retry(currentTimes: Int): Duration? = null

    public companion object
}

public open class NeverReconnect<E>(
    public var error: E?,
) {
    public companion object
}

public fun <E : Error> NeverReconnect<E>.retryConnection(lastEventId: String?): Ready<Result<BoxedSseResponse, E>> = Future.ready(Result.Err((this.error.also { this.error = null } ?: error("should not be called again"))))

/**
 * Abstraction for SSE reconnection logic. Implementors can hook into
 * [`handleControlEvent`](Self.handleControlEvent) to consume control
 * frames (e.g. `event: endpoint`) that arrive when a server restarts an SSE
 * stream. The default implementation is a no-op, keeping existing behaviour
 * intact.
 */
public interface SseStreamReconnect<Error, out Future> {
    public fun retryConnection(lastEventId: String?): Future

    public fun handleControlEvent(event: Sse): Result<Unit, Error> = Result.Ok<Unit, Error>(Unit)

    public fun handleStreamError(error: Error, lastEventId: String?) {
        if (lastEventId != null) {
            val id = lastEventId
            warn(id, "sse stream error: {error}")
        } else {
            warn("sse stream error: {error}")
        }
    }
}

public fun <Error, Future, R : SseStreamReconnect<Error, Future>> SseAutoReconnectStream.Companion.new(stream: BoxedSseResponse, connector: R, retryPolicy: SseRetryPolicy): SseAutoReconnectStream<R> = SseAutoReconnectStream(retryPolicy = retryPolicy, lastEventId = null, serverRetryInterval = null, connector = connector, state = SseAutoReconnectStreamState.Connected(stream = stream))

public fun <E : Error> SseAutoReconnectStream.Companion.neverReconnect(stream: BoxedSseResponse, errorWhenReconnect: E): SseAutoReconnectStream<NeverReconnect<E>> = SseAutoReconnectStream(retryPolicy = NeverRetry(), lastEventId = null, serverRetryInterval = null, connector = NeverReconnect(error = errorWhenReconnect), state = SseAutoReconnectStreamState.Connected(stream = stream))

public fun <Error, Future, R> SseAutoReconnectStream<R>.pollNextStream(cx: Context): Poll<Result<ServerJsonRpcMessage, Error>?> where R : SseStreamReconnect<Error, Future> {
    val thisRef = this.asMut().project()
    // let thisState = this.state.asMut().project()
    val state = thisRef.state.asMut().project()
    val nextState =
        when (state) {
            is SseAutoReconnectStreamStateProj.Connected<*> -> {
                val stream = state.stream
                when (val matchVal = ready(stream.pollNext(cx))) {
                    is Result.Ok<*, *> -> {
                        val sse = matchVal.okValue()
                        when (val matchVal1 = sse.retry) {
                            null -> {}
                            else -> {
                                val newServerRetry = matchVal1
                                thisRef.serverRetryInterval = Duration.fromMillis(newServerRetry)
                            }
                        }
                        when (val matchVal2 = sse.id) {
                            null -> {}
                            else -> {
                                val eventId = matchVal2
                                thisRef.lastEventId = eventId.clone()
                            }
                        }
                        // Only treat blank/`message` events as JSON-RPC payloads.
                        // Other control frames (endpoint, ping, etc.) are passed to
                        // the reconnection handler.
                        val isMessageEvent =
                            when (val matchVal3 = sse.event.asDeref()) {
                                null -> true
                                "" -> true
                                "message" -> true
                                else -> false
                            }
                        if (!isMessageEvent) {
                            run {
                                val matchVal4 = thisRef.connector.handleControlEvent(sse)
                                when (matchVal4) { is Result.Ok<*, *> -> {
                                    return this.pollNext(cx)
                                }; is Result.Err<*, *> -> {
                                    val e = matchVal4.errValue()
                                    thisRef.state.set(SseAutoReconnectStreamState.Terminated())
                                    return Poll.Ready(Result.Err(e))
                                } }
                            }
                        }
                        when (val matchVal5 = sse.data) {
                            null -> {
                                return this.pollNext(cx)
                            }
                            else -> {
                                val data = matchVal5
                                run {
                                    val matchVal6 = fromStr<ServerJsonRpcMessage>(data)
                                    when (matchVal6) { is Result.Ok<*, *> -> {
                                        val message = matchVal6.okValue()
                                        return Poll.Ready(Result.Ok(message))
                                    }; is Result.Err<*, *> -> {
                                        val e1 = matchVal6.errValue()
                                        // Downgrade to debug to avoid noisy logs when servers emit
                                        // non-JSON payloads as message frames. Include lastEventId
                                        // to aid troubleshooting while keeping default behaviour.
                                        val lastId = thisRef.lastEventId.asDeref().unwrapOr("")
                                        debug(lastEventId, lastId, "failed to deserialize server message: {e}")
                                        return this.pollNext(cx)
                                    } }
                                }
                            }
                        }
                    }
                    is Result.Err<*, *> -> {
                        val e2 = matchVal.errValue()
                        thisRef.connector.handleStreamError(e2, thisRef.lastEventId.asDeref())
                        val retrying = thisRef.connector.retryConnection(thisRef.lastEventId.asDeref())
                        SseAutoReconnectStreamState.Retrying(retryTimes = 0, retrying = retrying)
                    }
                    null -> {
                        debug("sse stream terminated")
                        return Poll.Ready(null)
                    }
                }
            }
            is SseAutoReconnectStreamStateProj.Retrying<*> -> {
                val retryTimes = state.retryTimes
                val retrying1 = state.retrying
                val retryResult = ready(retrying1.poll(cx))
                when (retryResult) { is Result.Ok<*, *> -> {
                    val newStream = retryResult.okValue()
                    SseAutoReconnectStreamState.Connected(stream = newStream)
                }; is Result.Err<*, *> -> {
                    val e3 = retryResult.errValue()
                    debug("retry sse stream error: {e}")
                    retryTimes += 1
                    when (val matchVal7 = thisRef.retryPolicy.retry(retryTimes)) {
                        null -> {
                            error("sse stream error: {e}, max retry times reached")
                            thisRef.state.set(SseAutoReconnectStreamState.Terminated())
                            return Poll.Ready(Result.Err(e3))
                        }
                        else -> {
                            val interval = matchVal7
                            val interval1 = thisRef.serverRetryInterval.map({ serverRetryInterval -> serverRetryInterval.max(interval) }).unwrapOr(interval)
                            val sleep = sleep(interval1)
                            SseAutoReconnectStreamState.WaitingNextRetry(sleep = sleep, retryTimes = retryTimes)
                        }
                    }
                } }
            }
            is SseAutoReconnectStreamStateProj.WaitingNextRetry<*> -> {
                val sleep1 = state.sleep
                val retryTimes1 = state.retryTimes
                ready(sleep1.poll(cx))
                val retrying2 = thisRef.connector.retryConnection(thisRef.lastEventId.asDeref())
                val retryTimes2 = retryTimes1
                SseAutoReconnectStreamState.Retrying(retryTimes = retryTimes2, retrying = retrying2)
            }
            is SseAutoReconnectStreamStateProj.Terminated<*> -> {
                return Poll.Ready(null)
            }
        }
    // update the state
    thisRef.state.set(nextState)
    return this.pollNext(cx)
}
