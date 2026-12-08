// port-lint: tests tests/test_custom_request.rs
package io.github.kotlinmania.rmcp.testcustomrequest

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public typealias CustomRequestPayload = Pair<String, Value?>

public open class CustomRequestServer internal constructor(
    public var receiveSignal: Notify,
    payloadCtorArg: Mutex<CustomRequestPayload?>,
) : ServerHandler {
    public var payload: Mutex<CustomRequestPayload?> = payloadCtorArg
        internal set

    public open fun onCustomRequest(request: CustomRequest, context: RequestContext<RoleServer>): Result<CustomResult, ErrorData> {
        val method = request.method
        val params = request.params
        this.payload.lock() = Pair(method, params)
        this.receiveSignal.notifyOne()
        return Result.Ok<CustomResult, ErrorData>(CustomResult.new(json("status", "ok")))
    }

    public companion object {
        public operator fun invoke(
            receiveSignal: Notify,
            payload: Mutex<CustomRequestPayload?>,
        ): CustomRequestServer = CustomRequestServer(
            receiveSignal = receiveSignal,
            payloadCtorArg = payload,
        )
    }
}

public open class CustomRequestClient internal constructor(
    public var receiveSignal: Notify,
    payloadCtorArg: Mutex<CustomRequestPayload?>,
) : ClientHandler {
    public var payload: Mutex<CustomRequestPayload?> = payloadCtorArg
        internal set

    public open fun onCustomRequest(request: CustomRequest, context: RequestContext<RoleClient>): Result<CustomResult, ErrorData> {
        val method = request.method
        val params = request.params
        this.payload.lock() = Pair(method, params)
        this.receiveSignal.notifyOne()
        return Result.Ok<CustomResult, ErrorData>(CustomResult.new(json("status", "ok")))
    }

    public companion object {
        public operator fun invoke(
            receiveSignal: Notify,
            payload: Mutex<CustomRequestPayload?>,
        ): CustomRequestClient = CustomRequestClient(
            receiveSignal = receiveSignal,
            payloadCtorArg = payload,
        )
    }
}

public open class CustomRequestServerNotifier internal constructor(
    public var receiveSignal: Notify,
    responseCtorArg: Mutex<Result<Value, String>?>,
) : ServerHandler {
    public var response: Mutex<Result<Value, String>?> = responseCtorArg
        internal set

    public open fun onInitialized(context: NotificationContext<RoleServer>) {
        val peer = context.peer.clone()
        val receiveSignal = this.receiveSignal.clone()
        val response = this.response.clone()
        spawn(run {
            val result = peer.sendRequest(ServerRequest.CustomRequest(CustomRequest.new("requests/custom-server", json("ping", "pong"))))
            val payload =
                when {
                    result is Result.Ok<*, *> && result.okValue() is ClientResult.CustomResult -> {
                        val okValueVal = result.okValue()
                        val (result1) = okValueVal as ClientResult.CustomResult
                        Result.Ok(result1.first)
                    }
                    result is Result.Ok<*, *> -> {
                        val other = result.okValue()
                        Result.Err("Unexpected response: $other")
                    }
                    else -> {
                        val err = result.errValue()
                        Result.Err("Failed to send request: $err")
                    }
                }
            response.lock() = payload
            receiveSignal.notifyOne()
        })
    }

    public companion object {
        public operator fun invoke(
            receiveSignal: Notify,
            response: Mutex<Result<Value, String>?>,
        ): CustomRequestServerNotifier = CustomRequestServerNotifier(
            receiveSignal = receiveSignal,
            responseCtorArg = response,
        )
    }
}

public class TestCustomRequestTests {
    @kotlin.test.Test
    public fun testCustomClientRequestReachesServer(): Result<Unit> {
        registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
        val (serverTransport, clientTransport) = duplex(4096)
        val receiveSignal = Notify.new()
        val payload = Mutex.new(null)
        run {
            val receiveSignal1 = receiveSignal.clone()
            val payload1 = payload.clone()
            spawn(run {
                val server = when (val tryResult = CustomRequestServer(receiveSignal = receiveSignal1, payload = payload1).serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        }
        val client = when (val tryResult = Unit.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val response = when (val tryResult = client.sendRequest(ClientRequest.CustomRequest(CustomRequest.new("requests/custom-test", json("foo", "bar"))))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = timeout(Duration.fromSecs(5), receiveSignal.notified())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val (method, params) = (payload.lock().take() ?: error("payload set"))
        check("requests/custom-test" == method)
        check(json("foo", "bar") == params)
        when (response) {
            is ServerResult.CustomResult -> {
                val (result) = response
                check(result.first == json("status", "ok"))
            }
            else -> {
                val other = response
                error("Expected custom result, got: $other")
            }
        }
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testCustomServerRequestReachesClient(): Result<Unit> {
        registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
        val (serverTransport, clientTransport) = duplex(4096)
        val responseSignal = Notify.new()
        val response = Mutex.new(null)
        spawn(run {
            val responseSignal1 = responseSignal.clone()
            val response1 = response.clone()
            run {
                val server = when (val tryResult = CustomRequestServerNotifier(receiveSignal = responseSignal1, response = response1).serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            }
        })
        val receiveSignal = Notify.new()
        val payload = Mutex.new(null)
        val client = when (val tryResult = CustomRequestClient(receiveSignal = receiveSignal.clone(), payload = payload.clone()).serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = timeout(Duration.fromSecs(5), receiveSignal.notified())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = timeout(Duration.fromSecs(5), responseSignal.notified())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val (method, params) = (payload.lock().take() ?: error("payload set"))
        check("requests/custom-server" == method)
        check(json("ping", "pong") == params)
        val response2 = (response.lock().take() ?: error("response set"))
        val response3 = response2.expect("custom request response ok")
        check(response3 == json("status", "ok"))
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }
}
