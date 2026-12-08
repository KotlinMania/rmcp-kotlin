// port-lint: source transport/async_rw.rs
package io.github.kotlinmania.rmcp.transport.asyncrw

import io.github.kotlinmania.rmcp.error.Error
import io.github.kotlinmania.rmcp.model.Role
import io.github.kotlinmania.rmcp.service.RxJsonRpcMessage
import io.github.kotlinmania.rmcp.service.ServiceRole
import io.github.kotlinmania.rmcp.service.TxJsonRpcMessage
import io.github.kotlinmania.rmcp.service.client.RoleClient
import io.github.kotlinmania.rmcp.service.server.RoleServer
import io.github.kotlinmania.rmcp.transport.Transport
import io.github.kotlinmania.rmcp.transport.intoTransport
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.mem.get
import io.github.kotlinmania.rustlang.core.num.saturatingAdd
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public open class TransportAdapterAsyncRW(
    public val handle: Long = -1L,
) {
    public val ptr: Long get() = handle
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Role, R, W> Pair<R, W>.intoTransport(): Transport<Role, Error> where Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, R : AsyncRead, W : AsyncWrite = AsyncRwTransport.new(this.first, this.second)

public open class TransportAdapterAsyncCombinedRW(
    public val handle: Long = -1L,
) {
    public val ptr: Long get() = handle
}

public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Role, S> S.intoTransport(): Transport<Role, Error> where Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, S : AsyncRead, S : AsyncWrite = split(this).intoTransport()

public typealias TransportWriter<Role, W> = FramedWrite<W, JsonRpcMessageCodec<TxJsonRpcMessage<Role>>>

public open class AsyncRwTransport<Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, R : AsyncRead, W : AsyncWrite, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> internal constructor(
    readCtorArg: FramedRead<R, JsonRpcMessageCodec<RxJsonRpcMessage<Role>>>,
    writeCtorArg: Mutex<TransportWriter<Role, W>?>,
) : Transport<Role, Error> {
    public var read: FramedRead<R, JsonRpcMessageCodec<RxJsonRpcMessage<Role>>> = readCtorArg
        internal set

    public var write: Mutex<TransportWriter<Role, W>?> = writeCtorArg
        internal set

    public override fun send(item: TxJsonRpcMessage<Role>): Future<Result<Unit, Error>> {
        val lock = this.write.clone()
        return run {
            val write = lock.lock()
            when (val matchVal = write) {
                null -> {
                    Result.Err(Error.new(ErrorKind.NotConnected, "Transport is closed"))
                }
                else -> {
                    val write1 = matchVal
                    write1.send(item).mapErr(Into::into)
                }
            }
        }
    }

    public override fun receive(): Future<RxJsonRpcMessage<Role>?> {
        val next = this.read.next()
        return next.andThen({ e ->
            e.inspectErr({ e1 ->
                error("Error reading from stream: {}", e1)
            }).ok()
        })
    }

    public override fun close(): Result<Unit, Error> {
        val write = this.write.lock()
        (write.take()).let { }
        return Result.Ok<Unit, Error>(Unit)
    }

    public companion object {
        public operator fun <Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, R : AsyncRead, W : AsyncWrite, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> invoke(
            read: FramedRead<R, JsonRpcMessageCodec<RxJsonRpcMessage<Role>>>,
            write: Mutex<TransportWriter<Role, W>?>,
        ): AsyncRwTransport<Role, R, W, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> = AsyncRwTransport<Role, R, W, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>(
            readCtorArg = read,
            writeCtorArg = write,
        )

        public fun <Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo, Role : ServiceRole<Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo>, R : AsyncRead, W : AsyncWrite> new(read: R, write: W): AsyncRwTransport<Role, R, W, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> where R : AsyncRead, W : AsyncWrite {
            val read1 = FramedRead.new(read, JsonRpcMessageCodec.default())
            val write1 = Mutex.new(FramedWrite.new(write, JsonRpcMessageCodec.default()))
            return AsyncRwTransport(read = read1, write = write1)
        }
    }
}

public fun <R, W> AsyncRwTransport.Companion.newClient(read: R, write: W): AsyncRwTransport<RoleClient, R, W, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> where R : AsyncRead, W : AsyncWrite = AsyncRwTransport.new(read, write)

public fun <R, W> AsyncRwTransport.Companion.newServer(read: R, write: W): AsyncRwTransport<RoleServer, R, W, Req, Resp, Not, PeerReq, PeerResp, PeerNot, InitializeError, Info, PeerInfo> where R : AsyncRead, W : AsyncWrite = AsyncRwTransport.new(read, write)

public open class JsonRpcMessageCodec<T>(
    public var marker: Unit,
    public var nextIndex: Int,
    public var maxLength: Int,
    public var isDiscarding: Boolean,
) {
    public open fun clone(): JsonRpcMessageCodec<T> = JsonRpcMessageCodec(marker, nextIndex, maxLength, isDiscarding)

    public open fun maxLength(): Int = this.maxLength

    public companion object {
        public fun <T> default(): JsonRpcMessageCodec<T> = JsonRpcMessageCodec.new()

        public fun <T> new(): JsonRpcMessageCodec<T> = JsonRpcMessageCodec(marker = Unit, nextIndex = 0, maxLength = Int.MAX_VALUE, isDiscarding = false)

        public fun <T> newWithMaxLength(maxLength: Int): JsonRpcMessageCodec<T> = JsonRpcMessageCodec.new().copy(maxLength = maxLength)
    }
}

public fun withoutCarriageReturn(s: List<UByte>): List<UByte> =
    when (val matchVal = s.last()) {
        is Some<*> -> {
            ((s).subList(0, s.size - 1))
        }
        else -> {
            s
        }
    }

/**
 * Check if a method is a standard MCP method (request, response, or notification).
 * This includes both requests and notifications defined in the MCP specification.
 *
 * Based on MCP specification 2025-06-18: https://modelcontextprotocol.io/specification/2025-06-18
 */
public fun isStandardMethod(method: String): Boolean =
    when (method) {
        "initialize", "ping", "prompts/get", "prompts/list", "resources/list", "resources/read", "resources/subscribe", "resources/unsubscribe", "resources/templates/list", "tools/call", "tools/list", "completion/complete", "logging/setLevel", "roots/list", "sampling/createMessage" -> true
        else -> false
    } || isStandardNotification(method)

public fun isStandardNotification(method: String): Boolean =
    when (method) {
        "notifications/cancelled", "notifications/initialized", "notifications/message", "notifications/progress", "notifications/prompts/list_changed", "notifications/resources/list_changed", "notifications/resources/updated", "notifications/roots/list_changed", "notifications/tools/list_changed" -> true
        else -> false
    }

/**
 * Determines if a notification should be ignored for compatibility.
 */
public fun shouldIgnoreNotification(jsonValue: Value, method: String): Boolean {
    val isNotification = jsonValue.get("id") == null
    // Ignore non-MCP notifications (like LSP messages) for compatibility
    if (isNotification && !isStandardMethod(method)) {
        trace("Ignoring non-MCP notification '{}' for compatibility", method)
        return true
    }
    // Ignore non-standard MCP notifications
    return run {
        val matchVal = Pair(method.startsWith("notifications/"), isStandardNotification(method))
        when {
            matchVal.first == true && matchVal.second == false -> true
            else -> false
        }
    }
}

/**
 * Try to parse a message with compatibility handling for non-standard notifications
 */
public fun <T : DeserializeOwned> tryParseWithCompatibility(line: List<UByte>, context: String): Result<T?, JsonRpcMessageCodecError> {
    return when (val matchVal = String.fromUtf8(line)) {
        is Result.Ok<*, *> -> {
            val lineStr = matchVal.okValue()
            run {
                val matchVal1 = fromSlice(line)
                when (matchVal1) { is Result.Ok<*, *> -> {
                    val item = matchVal1.okValue()
                    Result.Ok<T?, JsonRpcMessageCodecError>(item)
                }; is Result.Err<*, *> -> {
                    val e = matchVal1.errValue()
                    // Check if this is a notification that should be ignored for compatibility
                    when (val matchVal2 = fromStr<Value>(lineStr)) {
                        is Result.Ok<*, *> -> {
                            val jsonValue = matchVal2.okValue()
                            when (val matchVal3 = jsonValue.get("method")?.let(Value::asStr)) {
                                null -> {}
                                else -> {
                                    val method = matchVal3
                                    if (shouldIgnoreNotification(jsonValue, method)) {
                                        return Result.Ok<T?, JsonRpcMessageCodecError>(null)
                                    }
                                }
                            }
                        }
                        else -> {}
                    }
                    debug("Failed to parse message {}: {} | Error: {}", context, lineStr, e)
                    Result.Err<T?, JsonRpcMessageCodecError>(JsonRpcMessageCodecError.Serde(e))
                } }
            }
        }
        else -> {
            fromSlice(line).map({ it }).mapErr({ JsonRpcMessageCodecError.Serde(it) })
        }
    }
}

public sealed class JsonRpcMessageCodecError {
    public data object MaxLineLengthExceeded : JsonRpcMessageCodecError()
    public data class Serde(public var value: Error) : JsonRpcMessageCodecError()
    public data class Io(public var value: Error) : JsonRpcMessageCodecError()
}

public fun fromError(value: JsonRpcMessageCodecError): Error =
    when (value) {
        JsonRpcMessageCodecError.MaxLineLengthExceeded -> {
            Error.new(ErrorKind.InvalidData, value)
        }
        is JsonRpcMessageCodecError.Serde -> {
            val (e) = value
            e.into()
        }
        is JsonRpcMessageCodecError.Io -> {
            val (e1) = value
            e1
        }
    }

public fun <T : DeserializeOwned> JsonRpcMessageCodec<T>.decode(buf: BytesMut): Result<T?, JsonRpcMessageCodecError> {
    while (true) {
        // Determine how far into the buffer we'll search for a newline. If
        // there's no maxLength set, we'll read to the end of the buffer.
        val readTo = minOf(this.maxLength.saturatingAdd(1), buf.len())
        val newlineOffset = buf[this.nextIndex until readTo].indexOfFirst({ b -> b == 10u.toUByte() }).takeIf { it >= 0 }
        run {
            val matchVal = Pair(this.isDiscarding, newlineOffset)
            when {
                matchVal.first == true && matchVal.second != null -> {
                    val offset = matchVal.second
                    // If we found a newline, discard up to that offset and
                    // then stop discarding. On the next iteration, we'll try
                    // to read a line normally.
                    buf.advance(offset + this.nextIndex + 1)
                    this.isDiscarding = false
                    this.nextIndex = 0
                }
                matchVal.first == true && matchVal.second == null -> {
                    // Otherwise, we didn't find a newline, so we'll discard
                    // everything we read. On the next iteration, we'll continue
                    // discarding up to maxLen bytes unless we find a newline.
                    buf.advance(readTo)
                    this.nextIndex = 0
                    if (buf.isEmpty()) {
                        return Result.Ok<T?, JsonRpcMessageCodecError>(null)
                    }
                }
                matchVal.first == false && matchVal.second != null -> {
                    val offset1 = matchVal.second
                    // Found a line
                    val newlineIndex = offset1 + this.nextIndex
                    this.nextIndex = 0
                    val line = buf.splitTo(newlineIndex + 1)
                    val line1 = line[0 until line.len() - 1]
                    val line2 = withoutCarriageReturn(line1)
                    // Use compatibility handling function
                    val item1 =
                        when (val matchVal1 = when (val tryResult = tryParseWithCompatibility(line2, "decode")) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<T?, JsonRpcMessageCodecError>(tryResult.errValue()) }) {
                            null -> { return Result.Ok<T?, JsonRpcMessageCodecError>(null) }
                            else -> {
                                val item = matchVal1
                                item
                            }
                        }
                    return Result.Ok<T?, JsonRpcMessageCodecError>(item1)
                }
                matchVal.first == false && matchVal.second == null && buf.len() > this.maxLength -> {
                    // Reached the maximum length without finding a
                    // newline, return an error and start discarding on the
                    // next call.
                    this.isDiscarding = true
                    return Result.Err<T?, JsonRpcMessageCodecError>(JsonRpcMessageCodecError.MaxLineLengthExceeded)
                }
                else -> {
                    // We didn't find a line or reach the length limit, so the next
                    // call will resume searching at the current offset.
                    this.nextIndex = readTo
                    return Result.Ok<T?, JsonRpcMessageCodecError>(null)
                }
            }
        }
    }
}

public fun <T : DeserializeOwned> JsonRpcMessageCodec<T>.decodeEof(buf: BytesMut): Result<T?, JsonRpcMessageCodecError> {
    return Result.Ok<T?, JsonRpcMessageCodecError>(when (val matchVal = when (val tryResult = this.decode(buf)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<T?, JsonRpcMessageCodecError>(tryResult.errValue()) }) {
        null -> {
            this.nextIndex = 0
            // No terminating newline - return remaining data, if any
            if (buf.isEmpty() || buf == "\r".encodeToByteArray()) {
                null
            } else {
                val line = buf.splitTo(buf.len())
                val line1 = withoutCarriageReturn(line)
                // Use compatibility handling function
                val item1 =
                    when (val matchVal1 = when (val tryResult = tryParseWithCompatibility(line1, "decode_eof")) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<T?, JsonRpcMessageCodecError>(tryResult.errValue()) }) {
                        null -> { return Result.Ok<T?, JsonRpcMessageCodecError>(null) }
                        else -> {
                            val item = matchVal1
                            item
                        }
                    }
                item1
            }
        }
        else -> {
            val frame = matchVal
            frame
        }
    })
}

public fun <T : Serialize> JsonRpcMessageCodec<T>.encode(item: T, buf: BytesMut): Result<Unit, JsonRpcMessageCodecError> {
    when (val tryResult = toWriter(buf.writer(), item)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, JsonRpcMessageCodecError>(tryResult.errValue()) }
    buf.putU8(10u.toUByte())
    return Result.Ok<Unit, JsonRpcMessageCodecError>(Unit)
}
