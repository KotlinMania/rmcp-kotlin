// port-lint: source transport/common/auth/streamable_http_client.rs
package io.github.kotlinmania.rmcp.transport.common.auth.streamablehttpclient

import io.github.kotlinmania.rmcp.model.ClientJsonRpcMessage
import io.github.kotlinmania.rmcp.transport.auth.AuthClient
import io.github.kotlinmania.rmcp.transport.streamablehttpclient.StreamableHttpClient
import io.github.kotlinmania.rmcp.transport.streamablehttpclient.StreamableHttpError
import io.github.kotlinmania.rmcp.transport.streamablehttpclient.StreamableHttpPostResponse
import io.github.kotlinmania.rustlang.core.result.Result

public typealias Error<C> = C.Error

public fun <Error, C> AuthClient<C>.deleteSession(uri: String, sessionId: String, authToken: String?): Result<Unit, StreamableHttpError<Error>> where C : StreamableHttpClient<Error> {
    var authToken1 = authToken
    if (authToken1 == null) {
        authToken1 = when (val tryResult = this.getAccessToken()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, StreamableHttpError<Error>>(tryResult.errValue()) }
    }
    return this.httpClient.deleteSession(uri, sessionId, authToken1)
}

public fun <Error, C> AuthClient<C>.getStream(uri: String, sessionId: String, lastEventId: String?, authToken: String?): Result<BoxStream<Result<Sse, Error>>, StreamableHttpError<Error>> where C : StreamableHttpClient<Error> {
    var authToken1 = authToken
    if (authToken1 == null) {
        authToken1 = when (val tryResult = this.getAccessToken()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<BoxStream<Result<Sse, Error>>, StreamableHttpError<Error>>(tryResult.errValue()) }
    }
    return this.httpClient.getStream(uri, sessionId, lastEventId, authToken1)
}

public fun <Error, C> AuthClient<C>.postMessage(uri: String, message: ClientJsonRpcMessage, sessionId: String?, authToken: String?): Result<StreamableHttpPostResponse, StreamableHttpError<Error>> where C : StreamableHttpClient<Error> {
    var authToken1 = authToken
    if (authToken1 == null) {
        authToken1 = when (val tryResult = this.getAccessToken()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StreamableHttpPostResponse, StreamableHttpError<Error>>(tryResult.errValue()) }
    }
    return this.httpClient.postMessage(uri, message, sessionId, authToken1)
}
