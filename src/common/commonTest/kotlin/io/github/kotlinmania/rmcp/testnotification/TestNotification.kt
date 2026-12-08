// port-lint: tests tests/test_notification.rs
package io.github.kotlinmania.rmcp.testnotification

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result

public open class Server : ServerHandler {
    public open fun getInfo(): ServerInfo = Default.default().copy(capabilities = ServerCapabilities.builder().enableResources().enableResourcesSubscribe().enableResourcesListChanged().build())

    public open fun subscribe(request: SubscribeRequestParams, context: RequestContext<RoleServer>): Result<Unit, ErrorData> {
        val uri = request.uri
        val peer = context.peer
        spawn(run {
            when (val matchVal = peer.notifyResourceUpdated(ResourceUpdatedNotificationParam(uri = uri.clone()))) {
                is Result.Err<*, *> -> {
                    val e = matchVal.errValue()
                    error("Failed to send notification: $e")
                }
                else -> {}
            }
        })
        return Result.Ok<Unit, ErrorData>(Unit)
    }

    public companion object
}

public open class Client(
    public var receiveSignal: Notify,
) : ClientHandler {
    public open fun onResourceUpdated(params: ResourceUpdatedNotificationParam, context: NotificationContext<RoleClient>) {
        val uri = params.uri
        info("Resource updated: {}", uri)
        this.receiveSignal.notifyOne()
    }

    public companion object
}

public typealias CustomNotificationPayload = Pair<String, Value?>

public open class CustomServer internal constructor(
    public var receiveSignal: Notify,
    payloadCtorArg: Mutex<CustomNotificationPayload?>,
) : ServerHandler {
    public var payload: Mutex<CustomNotificationPayload?> = payloadCtorArg
        internal set

    public open fun onCustomNotification(notification: CustomNotification, context: NotificationContext<RoleServer>) {
        val method = notification.method
        val params = notification.params
        this.payload.lock() = Pair(method, params)
        this.receiveSignal.notifyOne()
    }

    public companion object {
        public operator fun invoke(
            receiveSignal: Notify,
            payload: Mutex<CustomNotificationPayload?>,
        ): CustomServer = CustomServer(
            receiveSignal = receiveSignal,
            payloadCtorArg = payload,
        )
    }
}

public open class CustomServerNotifier : ServerHandler {
    public open fun onInitialized(context: NotificationContext<RoleServer>) {
        val peer = context.peer.clone()
        spawn(run {
            peer.sendNotification(ServerNotification.CustomNotification(CustomNotification.new("notifications/custom-test", json("hello", "world")))).expect("send custom notification")
        })
    }

    public companion object
}

public open class CustomClient internal constructor(
    public var receiveSignal: Notify,
    payloadCtorArg: Mutex<CustomNotificationPayload?>,
) : ClientHandler {
    public var payload: Mutex<CustomNotificationPayload?> = payloadCtorArg
        internal set

    public open fun onCustomNotification(notification: CustomNotification, context: NotificationContext<RoleClient>) {
        val method = notification.method
        val params = notification.params
        this.payload.lock() = Pair(method, params)
        this.receiveSignal.notifyOne()
    }

    public companion object {
        public operator fun invoke(
            receiveSignal: Notify,
            payload: Mutex<CustomNotificationPayload?>,
        ): CustomClient = CustomClient(
            receiveSignal = receiveSignal,
            payloadCtorArg = payload,
        )
    }
}

public class TestNotificationTests {
    @kotlin.test.Test
    public fun testServerNotification(): Result<Unit> {
        registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
        val (serverTransport, clientTransport) = duplex(4096)
        spawn(run {
            val server = when (val tryResult = Server().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            Result.Ok(Unit)
        })
        val receiveSignal = Notify.new()
        val client = when (val tryResult = Client(receiveSignal = receiveSignal.clone()).serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = client.subscribe(SubscribeRequestParams(meta = null, uri = "test://test-resource".toOwned()))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        receiveSignal.notified()
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testCustomClientNotificationReachesServer(): Result<Unit> {
        registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
        val (serverTransport, clientTransport) = duplex(4096)
        val receiveSignal = Notify.new()
        val payload = Mutex.new(null)
        run {
            val receiveSignal1 = receiveSignal.clone()
            val payload1 = payload.clone()
            spawn(run {
                val server = when (val tryResult = CustomServer(receiveSignal = receiveSignal1, payload = payload1).serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
                Result.Ok(Unit)
            })
        }
        val client = when (val tryResult = Unit.serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = client.sendNotification(ClientNotification.CustomNotification(CustomNotification.new("notifications/custom-test", json("foo", "bar"))))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = timeout(Duration.fromSecs(5), receiveSignal.notified())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val (method, params) = (payload.lock().take() ?: error("payload set"))
        check("notifications/custom-test" == method)
        check(json("foo", "bar") == params)
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }

    @kotlin.test.Test
    public fun testCustomServerNotificationReachesClient(): Result<Unit> {
        registry().with(EnvFilter.tryFromDefaultEnv().unwrapOrElse({ "debug".toString().into() })).with(layer()).tryInit()
        val (serverTransport, clientTransport) = duplex(4096)
        spawn(run {
            val server = when (val tryResult = CustomServerNotifier().serve(serverTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            when (val tryResult = server.waiting()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
            Result.Ok(Unit)
        })
        val receiveSignal = Notify.new()
        val payload = Mutex.new(null)
        val client = when (val tryResult = CustomClient(receiveSignal = receiveSignal.clone(), payload = payload.clone()).serve(clientTransport)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = timeout(Duration.fromSecs(5), receiveSignal.notified())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        val (method, params) = (payload.lock().take() ?: error("payload set"))
        check("notifications/custom-test" == method)
        check(json("hello", "world") == params)
        when (val tryResult = client.cancel()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        return Result.Ok(Unit)
    }
}
