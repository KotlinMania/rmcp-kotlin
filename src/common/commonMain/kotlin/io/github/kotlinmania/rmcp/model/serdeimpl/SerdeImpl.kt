// port-lint: source model/serde_impl.rs
package io.github.kotlinmania.rmcp.model.serdeimpl

import io.github.kotlinmania.rmcp.model.CustomNotification
import io.github.kotlinmania.rmcp.model.CustomRequest
import io.github.kotlinmania.rmcp.model.Notification
import io.github.kotlinmania.rmcp.model.NotificationNoParam
import io.github.kotlinmania.rmcp.model.Request
import io.github.kotlinmania.rmcp.model.RequestNoParam
import io.github.kotlinmania.rmcp.model.RequestOptionalParam
import io.github.kotlinmania.rmcp.model.extension.Extensions
import io.github.kotlinmania.rmcp.model.meta.Meta
import io.github.kotlinmania.rustlang.alloc.borrow.Cow
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

public open class WithMeta<P>(
    public var meta: Meta?,
    public var rest: P,
) {
    public companion object
}

public open class Proxy<M, P>(
    public var method: M,
    public var params: WithMeta<P>,
) {
    public companion object
}

public open class ProxyOptionalParam<M, P>(
    public var method: M,
    public var params: WithMeta<P>?,
) {
    public companion object
}

public open class ProxyNoParam<M>(
    public var method: M,
) {
    public companion object
}

public fun <M, R, S> Request<M, R>.serialize(serializer: S): Result<Ok, Error> where M : Serialize, R : Serialize, S : Serializer {
    val extensions = this.extensions
    val meta = extensions.get<Meta>()?.let({ Cow.Borrowed(it) })
    return Proxy.serialize(Proxy(method = this.method, params = WithMeta(rest = this.params, meta = meta)), serializer)
}

public fun <M, R, D> deserializeRequestMR(deserializer: D): Result<Request<M, R>, Error> where M : Deserialize, R : Deserialize, D : Deserializer {
    val body = when (val tryResult = Proxy.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Request<M, R>, Error>(tryResult.errValue()) }
    val meta = body.params.meta.map({ m -> m.intoOwned() })
    var extensions = Extensions.new()
    if (meta != null) {
        extensions.insert(meta)
    }
    return Result.Ok<Request<M, R>, Error>(Request(extensions = extensions, method = body.method, params = body.params.rest))
}

public fun <M, R, S> RequestOptionalParam<M, R>.serialize(serializer: S): Result<Ok, Error> where M : Serialize, R : Serialize, S : Serializer {
    val extensions = this.extensions
    val meta = extensions.get<Meta>()?.let({ Cow.Borrowed(it) })
    return Proxy.serialize(Proxy(method = this.method, params = WithMeta(rest = this.params, meta = meta)), serializer)
}

public fun <M, R, D> deserializeRequestOptionalParamMR(deserializer: D): Result<RequestOptionalParam<M, R>, Error> where M : Deserialize, R : Deserialize, D : Deserializer {
    val body = when (val tryResult = ProxyOptionalParam.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RequestOptionalParam<M, R>, Error>(tryResult.errValue()) }
    var params = null
    var meta = null
    when (val matchVal = body.params) {
        null -> {}
        else -> {
            val bodyParams = matchVal
            params = bodyParams.rest
            meta = bodyParams.meta.map({ m -> m.intoOwned() })
        }
    }
    var extensions = Extensions.new()
    if (meta != null) {
        extensions.insert(meta)
    }
    return Result.Ok<RequestOptionalParam<M, R>, Error>(RequestOptionalParam(extensions = extensions, method = body.method, params = params))
}

public fun <M, S> RequestNoParam<M>.serialize(serializer: S): Result<Ok, Error> where M : Serialize, S : Serializer = ProxyNoParam.serialize(ProxyNoParam(method = this.method), serializer)

public fun <M, D> deserializeRequestNoParamM(deserializer: D): Result<RequestNoParam<M>, Error> where M : Deserialize, D : Deserializer {
    val body = when (val tryResult = ProxyNoParam.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RequestNoParam<M>, Error>(tryResult.errValue()) }
    val extensions = Extensions.new()
    return Result.Ok<RequestNoParam<M>, Error>(RequestNoParam(extensions = extensions, method = body.method))
}

public fun <M, R, S> Notification<M, R>.serialize(serializer: S): Result<Ok, Error> where M : Serialize, R : Serialize, S : Serializer {
    val extensions = this.extensions
    val meta = extensions.get<Meta>()?.let({ Cow.Borrowed(it) })
    return Proxy.serialize(Proxy(method = this.method, params = WithMeta(rest = this.params, meta = meta)), serializer)
}

public fun <M, R, D> deserializeNotificationMR(deserializer: D): Result<Notification<M, R>, Error> where M : Deserialize, R : Deserialize, D : Deserializer {
    val body = when (val tryResult = Proxy.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Notification<M, R>, Error>(tryResult.errValue()) }
    val meta = body.params.meta.map({ m -> m.intoOwned() })
    var extensions = Extensions.new()
    if (meta != null) {
        extensions.insert(meta)
    }
    return Result.Ok<Notification<M, R>, Error>(Notification(extensions = extensions, method = body.method, params = body.params.rest))
}

public fun <M, S> NotificationNoParam<M>.serialize(serializer: S): Result<Ok, Error> where M : Serialize, S : Serializer = ProxyNoParam.serialize(ProxyNoParam(method = this.method), serializer)

public fun <M, D> deserializeNotificationNoParamM(deserializer: D): Result<NotificationNoParam<M>, Error> where M : Deserialize, D : Deserializer {
    val body = when (val tryResult = ProxyNoParam.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<NotificationNoParam<M>, Error>(tryResult.errValue()) }
    val extensions = Extensions.new()
    return Result.Ok<NotificationNoParam<M>, Error>(NotificationNoParam(extensions = extensions, method = body.method))
}

public fun <S> CustomRequest.serialize(serializer: S): Result<Ok, Error> where S : Serializer {
    val extensions = this.extensions
    val meta = extensions.get<Meta>()?.let({ Cow.Borrowed(it) })
    val params = this.params.asRef()
    val params1 =
        if (meta != null || params != null) {
            WithMeta(meta = meta, rest = this.params)
        } else {
            null
        }
    return ProxyOptionalParam.serialize(ProxyOptionalParam(method = this.method, params = params1), serializer)
}

public fun <D> deserializeCustomRequest(deserializer: D): Result<CustomRequest, Error> where D : Deserializer {
    val body = when (val tryResult = ProxyOptionalParam.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CustomRequest, Error>(tryResult.errValue()) }
    var params = null
    var meta = null
    when (val matchVal = body.params) {
        null -> {}
        else -> {
            val bodyParams = matchVal
            params = bodyParams.rest
            meta = bodyParams.meta.map({ m -> m.intoOwned() })
        }
    }
    var extensions = Extensions.new()
    if (meta != null) {
        extensions.insert(meta)
    }
    return Result.Ok<CustomRequest, Error>(CustomRequest(extensions = extensions, method = body.method, params = params))
}

public fun <S> CustomNotification.serialize(serializer: S): Result<Ok, Error> where S : Serializer {
    val extensions = this.extensions
    val meta = extensions.get<Meta>()?.let({ Cow.Borrowed(it) })
    val params = this.params.asRef()
    val params1 =
        if (meta != null || params != null) {
            WithMeta(meta = meta, rest = this.params)
        } else {
            null
        }
    return ProxyOptionalParam.serialize(ProxyOptionalParam(method = this.method, params = params1), serializer)
}

public fun <D> deserializeCustomNotification(deserializer: D): Result<CustomNotification, Error> where D : Deserializer {
    val body = when (val tryResult = ProxyOptionalParam.deserialize(deserializer)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<CustomNotification, Error>(tryResult.errValue()) }
    var params = null
    var meta = null
    when (val matchVal = body.params) {
        null -> {}
        else -> {
            val bodyParams = matchVal
            params = bodyParams.rest
            meta = bodyParams.meta.map({ m -> m.intoOwned() })
        }
    }
    var extensions = Extensions.new()
    if (meta != null) {
        extensions.insert(meta)
    }
    return Result.Ok<CustomNotification, Error>(CustomNotification(extensions = extensions, method = body.method, params = params))
}
