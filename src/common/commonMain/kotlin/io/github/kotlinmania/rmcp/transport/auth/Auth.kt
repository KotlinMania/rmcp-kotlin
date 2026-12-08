// port-lint: source transport/auth.rs
package io.github.kotlinmania.rmcp.transport.auth

import io.github.kotlinmania.rmcp.error.Error
import io.github.kotlinmania.rmcp.reqwest.IntoUrl
import io.github.kotlinmania.rmcp.reqwest.Method
import io.github.kotlinmania.rmcp.reqwest.RequestBuilder
import io.github.kotlinmania.rmcp.reqwest.Response
import io.github.kotlinmania.rmcp.reqwest.StatusCode
import io.github.kotlinmania.rmcp.reqwest.Url
import io.github.kotlinmania.rmcp.reqwest.header.AUTHORIZATION
import io.github.kotlinmania.rmcp.reqwest.header.WWW_AUTHENTICATE
import io.github.kotlinmania.rustlang.core.char.methods.toAsciiLowercase
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.mem.get
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.rustlang.core.time.Duration
import io.github.kotlinmania.rmcp.reqwest.Client as HttpClient

public val DEFAULT_EXCHANGE_URL: String = "http://localhost"

/**
 * Stored credentials for OAuth2 authorization
 */
public open class StoredCredentials internal constructor(
    public var clientId: String,
    tokenResponseCtorArg: OAuthTokenResponse?,
) {
    public var tokenResponse: OAuthTokenResponse? = tokenResponseCtorArg
        internal set

    public open fun clone(): StoredCredentials = StoredCredentials(clientId, tokenResponse)

    public companion object {
        public operator fun invoke(
            clientId: String,
            tokenResponse: OAuthTokenResponse?,
        ): StoredCredentials = StoredCredentials(
            clientId = clientId,
            tokenResponseCtorArg = tokenResponse,
        )
    }
}

/**
 * Trait for storing and retrieving OAuth2 credentials
 *
 * Implementations of this trait can provide custom storage backends
 * for OAuth2 credentials, such as file-based storage, keychain integration,
 * or database storage.
 */
public interface CredentialStore {
    public fun load(): Result<StoredCredentials?, AuthError>

    public fun save(credentials: StoredCredentials): Result<Unit, AuthError>

    public fun clear(): Result<Unit, AuthError>
}

/**
 * In-memory credential store (default implementation)
 *
 * This store keeps credentials in memory only and does not persist them
 * between application restarts. This is the default behavior when no
 * custom credential store is provided.
 */
public open class InMemoryCredentialStore internal constructor(
    credentialsCtorArg: RwLock<StoredCredentials?>,
) : CredentialStore {
    public var credentials: RwLock<StoredCredentials?> = credentialsCtorArg
        internal set

    public open fun clone(): InMemoryCredentialStore = InMemoryCredentialStore(credentials)

    public override fun load(): Result<StoredCredentials?, AuthError> = Result.Ok<StoredCredentials?, AuthError>(this.credentials.read().clone())

    public override fun save(credentials: StoredCredentials): Result<Unit, AuthError> {
        this.credentials.write() = credentials
        return Result.Ok<Unit, AuthError>(Unit)
    }

    public override fun clear(): Result<Unit, AuthError> {
        this.credentials.write() = null
        return Result.Ok<Unit, AuthError>(Unit)
    }

    public companion object {
        public operator fun invoke(
            credentials: RwLock<StoredCredentials?>,
        ): InMemoryCredentialStore = InMemoryCredentialStore(
            credentialsCtorArg = credentials,
        )

        public fun new(): InMemoryCredentialStore = InMemoryCredentialStore(credentials = RwLock.new(null))
    }
}

/**
 * Stored authorization state for OAuth2 PKCE flow
 */
public open class StoredAuthorizationState(
    public var pkceVerifier: String,
    public var csrfToken: String,
    public var createdAt: ULong,
) {
    public open fun clone(): StoredAuthorizationState = StoredAuthorizationState(pkceVerifier, csrfToken, createdAt)

    public open fun intoPkceVerifier(): PkceCodeVerifier = PkceCodeVerifier.new(this.pkceVerifier)

    public companion object {
        public fun new(pkceVerifier: PkceCodeVerifier, csrfToken: CsrfToken): StoredAuthorizationState = StoredAuthorizationState(pkceVerifier = pkceVerifier.secret().toString(), csrfToken = csrfToken.secret().toString(), createdAt = SystemTime.now().durationSince(UNIX_EPOCH).map({ d -> d.asSecs() }).unwrapOr(0))
    }
}

/**
 * Trait for storing and retrieving OAuth2 authorization state
 *
 * Implementations of this trait can provide custom storage backends
 * for OAuth2 PKCE flow state, such as Redis or database storage.
 *
 * Implementors are responsible for expiring stale states (e.g., abandoned
 * authorization flows). Use [StoredAuthorizationState.createdAt] for
 * TTL-based expiration.
 */
public interface StateStore {
    public fun save(csrfToken: String, state: StoredAuthorizationState): Result<Unit, AuthError>

    public fun load(csrfToken: String): Result<StoredAuthorizationState?, AuthError>

    public fun delete(csrfToken: String): Result<Unit, AuthError>
}

/**
 * In-memory state store (default implementation)
 *
 * This store keeps authorization state in memory only and does not persist
 * between application restarts or across multiple server instances.
 */
public open class InMemoryStateStore internal constructor(
    statesCtorArg: RwLock<MutableMap<String, StoredAuthorizationState>>,
) : StateStore {
    public var states: RwLock<MutableMap<String, StoredAuthorizationState>> = statesCtorArg
        internal set

    public open fun clone(): InMemoryStateStore = InMemoryStateStore(states)

    public override fun save(csrfToken: String, state: StoredAuthorizationState): Result<Unit, AuthError> {
        this.states.write().insert(csrfToken.toString(), state)
        return Result.Ok<Unit, AuthError>(Unit)
    }

    public override fun load(csrfToken: String): Result<StoredAuthorizationState?, AuthError> = Result.Ok<StoredAuthorizationState?, AuthError>(this.states.read().get(csrfToken))

    public override fun delete(csrfToken: String): Result<Unit, AuthError> {
        this.states.write().remove(csrfToken)
        return Result.Ok<Unit, AuthError>(Unit)
    }

    public companion object {
        public operator fun invoke(
            states: RwLock<MutableMap<String, StoredAuthorizationState>>,
        ): InMemoryStateStore = InMemoryStateStore(
            statesCtorArg = states,
        )

        public fun new(): InMemoryStateStore = InMemoryStateStore(states = RwLock.new(mutableMapOf()))
    }
}

/**
 * HTTP client with OAuth 2.0 authorization
 */
public open class AuthClient<C> internal constructor(
    public var httpClient: C,
    authManagerCtorArg: Mutex<AuthorizationManager>,
) {
    public var authManager: Mutex<AuthorizationManager> = authManagerCtorArg
        internal set

    public open fun clone(): AuthClient<C> = AuthClient(httpClient, authManager)

    public open fun fmt(f: StringBuilder) {
        DebugStruct(f, "AuthorizedClient").field("http_client", this.httpClient).field("auth_manager", "...").finish()
    }

    public open fun getAccessToken(): Future<Result<String, AuthError>> {
        val authManager = this.authManager.clone()
        return authManager.lock().getAccessToken()
    }

    public companion object {
        public operator fun <C> invoke(
            httpClient: C,
            authManager: Mutex<AuthorizationManager>,
        ): AuthClient<C> = AuthClient<C>(
            httpClient = httpClient,
            authManagerCtorArg = authManager,
        )

        /**
         * Create a new authorized HTTP client
         */
        public fun <C> new(httpClient: C, authManager: AuthorizationManager): AuthClient<C> = AuthClient(httpClient = httpClient, authManager = Mutex.new(authManager))
    }
}

/**
 * Auth error
 */
public sealed class AuthError {
    public data object AuthorizationRequired : AuthError()
    public data class AuthorizationFailed(public var value: String) : AuthError()
    public data class TokenExchangeFailed(public var value: String) : AuthError()
    public data class TokenRefreshFailed(public var value: String) : AuthError()
    public data class HttpError(public var value: Error) : AuthError()
    public data class OAuthError(public var value: String) : AuthError()
    public data class MetadataError(public var value: String) : AuthError()
    public data class UrlError(public var value: ParseError) : AuthError()
    public data object NoAuthorizationSupport : AuthError()
    public data class InternalError(public var value: String) : AuthError()
    public data class InvalidTokenType(public var value: String) : AuthError()
    public data object TokenExpired : AuthError()
    public data class InvalidScope(public var value: String) : AuthError()
    public data class RegistrationFailed(public var value: String) : AuthError()
}

/**
 * oauth2 metadata
 */
public open class AuthorizationMetadata(
    public var authorizationEndpoint: String,
    public var tokenEndpoint: String,
    public var registrationEndpoint: String?,
    public var issuer: String?,
    public var jwksUri: String?,
    public var scopesSupported: List<String>?,
    public var responseTypesSupported: List<String>?,
    // allow additional fields
    public var additionalFields: MutableMap<String, Value>,
) {
    public open fun clone(): AuthorizationMetadata = AuthorizationMetadata(authorizationEndpoint, tokenEndpoint, registrationEndpoint, issuer, jwksUri, scopesSupported, responseTypesSupported, additionalFields)

    public companion object
}

public open class ResourceServerMetadata(
    public var authorizationServer: String?,
    public var authorizationServers: List<String>?,
) {
    public open fun clone(): ResourceServerMetadata = ResourceServerMetadata(authorizationServer, authorizationServers)

    public companion object
}

/**
 * oauth2 client config
 */
public open class OAuthClientConfig(
    public var clientId: String,
    public var clientSecret: String?,
    public var scopes: List<String>,
    public var redirectUri: String,
) {
    public open fun clone(): OAuthClientConfig = OAuthClientConfig(clientId, clientSecret, scopes, redirectUri)

    public companion object
}

// add type aliases for oauth2 types
public typealias OAuthErrorResponse = StandardErrorResponse<BasicErrorResponseType>

public typealias OAuthTokenResponse = StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>

public typealias OAuthTokenIntrospection = StandardTokenIntrospectionResponse<EmptyExtraTokenFields, BasicTokenType>

public typealias OAuthRevocableToken = StandardRevocableToken

public typealias OAuthRevocationError = StandardErrorResponse<RevocationErrorResponseType>

public typealias OAuthClient = Client<OAuthErrorResponse, OAuthTokenResponse, OAuthTokenIntrospection, OAuthRevocableToken, OAuthRevocationError, EndpointSet, EndpointNotSet, EndpointNotSet, EndpointNotSet, EndpointSet>

public typealias Credentials = Pair<String, OAuthTokenResponse?>

/**
 * oauth2 auth manager
 */
public open class AuthorizationManager internal constructor(
    public var httpClient: HttpClient,
    public var metadata: AuthorizationMetadata?,
    oauthClientCtorArg: OAuthClient?,
    public var credentialStore: CredentialStore,
    public var stateStore: StateStore,
    public var baseUrl: Url,
) {
    public var oauthClient: OAuthClient? = oauthClientCtorArg
        internal set

    /**
     * Set a custom credential store
     *
     * This allows you to provide your own implementation of credential storage,
     * such as file-based storage, keychain integration, or database storage.
     * This should be called before any operations that need credentials.
     */
    public open fun <S : CredentialStore> setCredentialStore(store: S) {
        this.credentialStore = store
    }

    /**
     * Set a custom state store for OAuth2 authorization flow state
     *
     * This should be called before initiating the authorization flow.
     */
    public open fun <S : StateStore> setStateStore(store: S) {
        this.stateStore = store
    }

    /**
     * Set OAuth2 authorization metadata
     *
     * This should be called after discovering metadata via `discoverMetadata()`
     * and before creating an `AuthorizationSession`.
     */
    public open fun setMetadata(metadata: AuthorizationMetadata) {
        this.metadata = metadata
    }

    /**
     * Initialize from stored credentials if available
     *
     * This will load credentials from the credential store and configure
     * the client if credentials are found.
     */
    public open fun initializeFromStore(): Result<Boolean, AuthError> {
        when (val matchVal = when (val tryResult = this.credentialStore.load()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Boolean, AuthError>(tryResult.errValue()) }) {
            null -> {}
            else -> {
                val stored = matchVal
                if (stored.tokenResponse != null) {
                    if (this.metadata == null) {
                        val metadata = when (val tryResult = this.discoverMetadata()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Boolean, AuthError>(tryResult.errValue()) }
                        this.metadata = metadata
                    }
                    when (val tryResult = this.configureClientId(stored.clientId)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Boolean, AuthError>(tryResult.errValue()) }
                    return Result.Ok<Boolean, AuthError>(true)
                }
            }
        }
        return Result.Ok<Boolean, AuthError>(false)
    }

    public open fun withClient(httpClient: HttpClient): Result<Unit, AuthError> {
        this.httpClient = httpClient
        return Result.Ok<Unit, AuthError>(Unit)
    }

    /**
     * discover oauth2 metadata
     */
    public open fun discoverMetadata(): Result<AuthorizationMetadata, AuthError> {
        when (val matchVal = when (val tryResult = this.tryDiscoverOauthServer(this.baseUrl)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationMetadata, AuthError>(tryResult.errValue()) }) {
            null -> {}
            else -> {
                val metadata = matchVal
                return Result.Ok<AuthorizationMetadata, AuthError>(metadata)
            }
        }
        when (val matchVal1 = when (val tryResult = this.discoverOauthServerViaResourceMetadata()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationMetadata, AuthError>(tryResult.errValue()) }) {
            null -> {}
            else -> {
                val metadata1 = matchVal1
                return Result.Ok<AuthorizationMetadata, AuthError>(metadata1)
            }
        }
        // No valid authorization metadata found - return error instead of guessing
        // OAuth endpoints must be discovered from the server, not constructed by the client
        return Result.Err<AuthorizationMetadata, AuthError>(AuthError.NoAuthorizationSupport)
    }

    /**
     * get client id and credentials
     */
    public open fun getCredentials(): Result<Credentials, AuthError> {
        val clientId = when (val tryResult = (this.oauthClient?.let { Result.Ok<OAuthClient, AuthError>(it) } ?: Result.Err<OAuthClient, AuthError>(AuthError.InternalError("OAuth client not configured".toString())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Credentials, AuthError>(tryResult.errValue()) }.clientId()
        val stored = when (val tryResult = this.credentialStore.load()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Credentials, AuthError>(tryResult.errValue()) }
        val tokenResponse = stored.andThen({ s -> s.tokenResponse })
        return Result.Ok<Credentials, AuthError>(Pair(clientId.toString(), tokenResponse))
    }

    /**
     * configure oauth2 client with client credentials
     */
    public open fun configureClient(config: OAuthClientConfig): Result<Unit, AuthError> {
        if (this.metadata == null) {
            return Result.Err<Unit, AuthError>(AuthError.NoAuthorizationSupport)
        }
        val metadata = this.metadata!!
        val authUrl = when (val tryResult = AuthUrl.new(metadata.authorizationEndpoint.clone()).mapErr({ e -> AuthError.OAuthError("Invalid authorization URL: $e") })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
        val tokenUrl = when (val tryResult = TokenUrl.new(metadata.tokenEndpoint.clone()).mapErr({ e -> AuthError.OAuthError("Invalid token URL: $e") })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
        val clientId = ClientId.new(config.clientId)
        val redirectUrl = when (val tryResult = RedirectUrl.new(config.redirectUri.clone()).mapErr({ e -> AuthError.OAuthError("Invalid re URL: $e") })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
        var clientBuilder = BasicClient.new(clientId.clone()).setAuthUri(authUrl).setTokenUri(tokenUrl).setRedirectUri(redirectUrl)
        when (val matchVal = config.clientSecret) {
            null -> {}
            else -> {
                val secret = matchVal
                clientBuilder = clientBuilder.setClientSecret(ClientSecret.new(secret))
            }
        }
        this.oauthClient = clientBuilder
        return Result.Ok<Unit, AuthError>(Unit)
    }

    /**
     * validate if the server support the response type
     */
    public open fun validateResponseSupported(responseType: String): Result<Unit, AuthError> {
        when (val matchVal = this.metadata) {
            null -> {}
            else -> {
                val metadata = matchVal
                when (val matchVal1 = metadata.responseTypesSupported) {
                    null -> {}
                    else -> {
                        val responseTypesSupported = matchVal1
                        if (!responseTypesSupported.contains(responseType.toString())) {
                            return Result.Err<Unit, AuthError>(AuthError.InvalidScope(responseType.toString()))
                        }
                    }
                }
            }
        }
        return Result.Ok<Unit, AuthError>(Unit)
    }

    /**
     * dynamic register oauth2 client
     */
    public open fun registerClient(name: String, redirectUri: String): Result<OAuthClientConfig, AuthError> {
        if (this.metadata == null) {
            return Result.Err<OAuthClientConfig, AuthError>(AuthError.NoAuthorizationSupport)
        }
        val metadata = this.metadata!!
        val registrationUrl = metadata.registrationEndpoint ?: return Result.Err<OAuthClientConfig, AuthError>(AuthError.RegistrationFailed("Dynamic client registration not supported".toString()))
        // RFC 8414 RECOMMENDS responseTypesSupported in the metadata. This field is optional,
        // but if present and does not include the flow we use ("code"), bail out early with a clear error.
        when (val tryResult = this.validateResponseSupported("code")) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<OAuthClientConfig, AuthError>(tryResult.errValue()) }
        val registrationRequest = ClientRegistrationRequest(clientName = name.toString(), redirectUris = mutableListOf(redirectUri.toString()), grantTypes = mutableListOf("authorization_code".toString(), "refresh_token".toString()), tokenEndpointAuthMethod = "none".toString(), responseTypes = mutableListOf("code".toString()))
        val response1 =
            run {
                val matchVal = this.httpClient.post(registrationUrl).json(registrationRequest).send()
                when (matchVal) { is Result.Ok<*, *> -> {
                    val response = matchVal.okValue()
                    response
                }; is Result.Err<*, *> -> {
                    val e = matchVal.errValue()
                    return Result.Err<OAuthClientConfig, AuthError>(AuthError.RegistrationFailed("HTTP request error: $e"))
                } }
            }
        if (!response1.status().isSuccess()) {
            val status = response1.status()
            val errorText =
                run {
                    val matchVal1 = response1.text()
                    when (matchVal1) { is Result.Ok<*, *> -> {
                        val text = matchVal1.okValue()
                        text
                    }; is Result.Err<*, *> -> {
                        "cannot get error details".toString()
                    } }
                }
            return Result.Err<OAuthClientConfig, AuthError>(AuthError.RegistrationFailed("HTTP $status: $errorText"))
        }
        debug("registration response: {:?}", response1)
        val regResponse =
            run {
                val matchVal2 = response1.json<ClientRegistrationResponse>()
                when (matchVal2) { is Result.Ok<*, *> -> {
                    val response2 = matchVal2.okValue()
                    response2
                }; is Result.Err<*, *> -> {
                    val e1 = matchVal2.errValue()
                    return Result.Err<OAuthClientConfig, AuthError>(AuthError.RegistrationFailed("analyze response error: $e1"))
                } }
            }
        val config = OAuthClientConfig(clientId = regResponse.clientId, clientSecret = regResponse.clientSecret.filter({ s -> !s.isEmpty() }), redirectUri = redirectUri.toString(), scopes = mutableListOf())
        when (val tryResult = this.configureClient(config.clone())) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<OAuthClientConfig, AuthError>(tryResult.errValue()) }
        return Result.Ok<OAuthClientConfig, AuthError>(config)
    }

    /**
     * use provided client id to configure oauth2 client instead of dynamic registration
     * this is useful when you have a stored client id from previous registration
     */
    public open fun configureClientId(clientId: String): Result<Unit, AuthError> {
        val config = OAuthClientConfig(clientId = clientId.toString(), clientSecret = null, scopes = mutableListOf(), redirectUri = this.baseUrl.toString())
        return this.configureClient(config)
    }

    /**
     * generate authorization url
     */
    public open fun getAuthorizationUrl(scopes: List<String>): Result<String, AuthError> {
        val oauthClient = when (val tryResult = (this.oauthClient?.let { Result.Ok<OAuthClient, AuthError>(it) } ?: Result.Err<OAuthClient, AuthError>(AuthError.InternalError("OAuth client not configured".toString())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<String, AuthError>(tryResult.errValue()) }
        // ensure the server supports the response type we intend to use when metadata is available
        when (val tryResult = this.validateResponseSupported("code")) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<String, AuthError>(tryResult.errValue()) }
        // generate pkce challenge
        val (pkceChallenge, pkceVerifier) = PkceCodeChallenge.newRandomSha256()
        // build authorization request
        var authRequest = oauthClient.authorizeUrl(CsrfToken::newRandom).setPkceChallenge(pkceChallenge)
        // add request scopes
        for (scope in scopes) {
            authRequest = authRequest.addScope(Scope.new(scope.toString()))
        }
        val (authUrl, csrfToken) = authRequest.url()
        // store pkce verifier for later use via state store
        val storedState = StoredAuthorizationState.new(pkceVerifier, csrfToken)
        when (val tryResult = this.stateStore.save(csrfToken.secret(), storedState)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<String, AuthError>(tryResult.errValue()) }
        return Result.Ok<String, AuthError>(authUrl.toString())
    }

    /**
     * exchange authorization code for access token
     */
    public open fun exchangeCodeForToken(code: String, csrfToken: String): Result<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError> {
        debug("start exchange code for token: {:?}", code)
        val oauthClient = when (val tryResult = (this.oauthClient?.let { Result.Ok<OAuthClient, AuthError>(it) } ?: Result.Err<OAuthClient, AuthError>(AuthError.InternalError("OAuth client not configured".toString())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        // Load state from state store using CSRF token as key
        val storedState =
            when (val tryResult = when (val tryResult = this.stateStore.load(csrfToken)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }.okOrElse({
                AuthError.InternalError("Authorization state not found".toString())
            })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        // Delete state after retrieval (one-time use)
        when (val tryResult = this.stateStore.delete(csrfToken)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        // Reconstruct the PKCE verifier
        val pkceVerifier = storedState.intoPkceVerifier()
        val httpClient = when (val tryResult = ClientBuilder.new().redirect(Policy.none()).build().mapErr({ e -> AuthError.InternalError(e.toString()) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        debug("client_id: {:?}", oauthClient.clientId())
        // exchange token
        val tokenResult =
            run {
                val matchVal = oauthClient.exchangeCode(AuthorizationCode.new(code.toString())).setPkceVerifier(pkceVerifier).requestAsync(httpClient)
                when {
                    matchVal is Result.Ok<*, *> -> {
                        val token = matchVal.okValue()
                        token
                    }
                    matchVal is Result.Err<*, *> && matchVal.errValue() is RequestTokenError.Parse<*> -> {
                        val errValueVal = matchVal.errValue()
                        val (_, body) = errValueVal as RequestTokenError.Parse<*>
                        run {
                            val matchVal1 = fromSlice<OAuthTokenResponse>(body)
                            when (matchVal1) { is Result.Ok<*, *> -> {
                                val parsed = matchVal1.okValue()
                                warn("token exchange failed to parse completely but included a valid token response. Accepting it.")
                                parsed
                            }; is Result.Err<*, *> -> {
                                val parseErr = matchVal1.errValue()
                                return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(AuthError.TokenExchangeFailed(parseErr.toString()))
                            } }
                        }
                    }
                    else -> {
                        val e = matchVal.errValue()
                        return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(AuthError.TokenExchangeFailed(e.toString()))
                    }
                }
            }
        debug("exchange token result: {:?}", tokenResult)
        // Store credentials in the credential store
        val clientId = oauthClient.clientId().toString()
        val stored = StoredCredentials(clientId = clientId, tokenResponse = tokenResult.clone())
        when (val tryResult = this.credentialStore.save(stored)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        return Result.Ok<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tokenResult)
    }

    /**
     * get access token, if expired, refresh it automatically
     */
    public open fun getAccessToken(): Result<String, AuthError> {
        // Load credentials from store
        val stored = when (val tryResult = this.credentialStore.load()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<String, AuthError>(tryResult.errValue()) }
        val credentials = stored.andThen({ s -> s.tokenResponse })
        return when (val matchVal = credentials.asRef()) {
            null -> {
                Result.Err<String, AuthError>(AuthError.AuthorizationRequired)
            }
            else -> {
                val creds = matchVal
                // check token expiry if we have a refresh token or an expiry time
                if (creds.refreshToken() != null || creds.expiresIn() != null) {
                    val expiresIn = creds.expiresIn().unwrapOr(Duration.fromSecs(0))
                    if (expiresIn <= Duration.fromSecs(0)) {
                        info("Access token expired, refreshing.")
                        val newCreds = when (val tryResult = this.refreshToken()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<String, AuthError>(tryResult.errValue()) }
                        info("Refreshed access token.")
                        return Result.Ok<String, AuthError>(newCreds.accessToken().secret().toString())
                    }
                }
                Result.Ok<String, AuthError>(creds.accessToken().secret().toString())
            }
        }
    }

    /**
     * refresh access token
     */
    public open fun refreshToken(): Result<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError> {
        val oauthClient = when (val tryResult = (this.oauthClient?.let { Result.Ok<OAuthClient, AuthError>(it) } ?: Result.Err<OAuthClient, AuthError>(AuthError.InternalError("OAuth client not configured".toString())))) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        val stored = when (val tryResult = this.credentialStore.load()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        val currentCredentials = when (val tryResult = stored.andThen({ s -> s.tokenResponse }).okOrElse({ AuthError.AuthorizationRequired })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        val refreshToken =
            when (val tryResult = currentCredentials.refreshToken().okOrElse({
                AuthError.TokenRefreshFailed("No refresh token available".toString())
            })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        debug("refresh token: {:?}", refreshToken)
        val tokenResult = when (val tryResult = oauthClient.exchangeRefreshToken(RefreshToken.new(refreshToken.secret().toString())).requestAsync(this.httpClient).mapErr({ e -> AuthError.TokenRefreshFailed(e.toString()) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        val clientId = oauthClient.clientId().toString()
        val stored1 = StoredCredentials(clientId = clientId, tokenResponse = tokenResult.clone())
        when (val tryResult = this.credentialStore.save(stored1)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tryResult.errValue()) }
        return Result.Ok<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError>(tokenResult)
    }

    /**
     * prepare request, add authorization header
     */
    public open fun prepareRequest(request: RequestBuilder): Result<RequestBuilder, AuthError> {
        val token = when (val tryResult = this.getAccessToken()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<RequestBuilder, AuthError>(tryResult.errValue()) }
        return Result.Ok<RequestBuilder, AuthError>(request.header(AUTHORIZATION, "Bearer $token"))
    }

    /**
     * handle response, check if need to re-authorize
     */
    public open fun handleResponse(response: Response): Result<Response, AuthError> =
        if (response.status() == StatusCode.UNAUTHORIZED) {
            // 401 Unauthorized, need to re-authorize
            Result.Err<Response, AuthError>(AuthError.AuthorizationRequired)
        } else {
            Result.Ok<Response, AuthError>(response)
        }

    public open fun tryDiscoverOauthServer(baseUrl: Url): Result<AuthorizationMetadata?, AuthError> {
        for (discoveryUrl in AuthorizationManager.generateDiscoveryUrls(baseUrl)) {
            when (val matchVal = when (val tryResult = this.fetchAuthorizationMetadata(discoveryUrl)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationMetadata?, AuthError>(tryResult.errValue()) }) {
                null -> {}
                else -> {
                    val metadata = matchVal
                    return Result.Ok<AuthorizationMetadata?, AuthError>(metadata)
                }
            }
        }
        return Result.Ok<AuthorizationMetadata?, AuthError>(null)
    }

    public open fun fetchAuthorizationMetadata(discoveryUrl: Url): Result<AuthorizationMetadata?, AuthError> {
        debug("discovery url: {:?}", discoveryUrl)
        val response =
            run {
                val matchVal = this.httpClient.get(discoveryUrl.clone()).header("MCP-Protocol-Version", "2024-11-05").send()
                when (matchVal) { is Result.Ok<*, *> -> {
                    val r = matchVal.okValue()
                    r
                }; is Result.Err<*, *> -> {
                    val e = matchVal.errValue()
                    debug("discovery request failed: {}", e)
                    return Result.Ok<AuthorizationMetadata?, AuthError>(null)
                } }
            }
        if (response.status() != StatusCode.OK) {
            debug("discovery returned non-200: {}", response.status())
            return Result.Ok<AuthorizationMetadata?, AuthError>(null)
        }
        val body = when (val tryResult = response.text()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationMetadata?, AuthError>(tryResult.errValue()) }
        return run {
            val matchVal1 = fromStr<AuthorizationMetadata>(body)
            when (matchVal1) { is Result.Ok<*, *> -> {
                val metadata = matchVal1.okValue()
                Result.Ok<AuthorizationMetadata?, AuthError>(metadata)
            }; is Result.Err<*, *> -> {
                val err = matchVal1.errValue()
                debug("Failed to parse metadata for {}: {}", discoveryUrl, err)
                Result.Ok<AuthorizationMetadata?, AuthError>(null)
            } }
        }
    }

    public open fun discoverOauthServerViaResourceMetadata(): Result<AuthorizationMetadata?, AuthError> {
        val resourceMetadataUrl = when (val tryResult = this.discoverResourceMetadataUrl()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationMetadata?, AuthError>(tryResult.errValue()) } ?: return Result.Ok<AuthorizationMetadata?, AuthError>(null)
        val resourceMetadata = when (val tryResult = this.fetchResourceMetadataFromUrl(resourceMetadataUrl)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationMetadata?, AuthError>(tryResult.errValue()) } ?: return Result.Ok<AuthorizationMetadata?, AuthError>(null)
        val candidates = mutableListOf<String>()
        when (val matchVal = resourceMetadata.authorizationServer) {
            null -> {}
            else -> {
                val single = matchVal
                candidates.add(single)
            }
        }
        when (val matchVal1 = resourceMetadata.authorizationServers) {
            null -> {}
            else -> {
                val list = matchVal1
                candidates.extend(list)
            }
        }
        for (candidate in candidates) {
            val candidate1 = candidate.trim()
            if (candidate1.isEmpty()) {
                continue
            }
            val candidateUrl =
                run {
                    val matchVal2 = Url.parse(candidate1)
                    when (matchVal2) { is Result.Ok<*, *> -> {
                        val url = matchVal2.okValue()
                        url
                    }; is Result.Err<*, *> -> {
                        run {
                            val matchVal3 = resourceMetadataUrl.join(candidate1)
                            when (matchVal3) { is Result.Ok<*, *> -> {
                                val url1 = matchVal3.okValue()
                                url1
                            }; is Result.Err<*, *> -> {
                                val e = matchVal3.errValue()
                                debug("Failed to resolve authorization server URL `{candidate}`: {e}")
                                continue
                            } }
                        }
                    } }
                }
            if (candidateUrl.path().contains("/.well-known/")) {
                when (val matchVal4 = when (val tryResult = this.fetchAuthorizationMetadata(candidateUrl)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationMetadata?, AuthError>(tryResult.errValue()) }) {
                    null -> {}
                    else -> {
                        val metadata = matchVal4
                        return Result.Ok<AuthorizationMetadata?, AuthError>(metadata)
                    }
                }
                continue
            }
            when (val matchVal5 = when (val tryResult = this.tryDiscoverOauthServer(candidateUrl)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationMetadata?, AuthError>(tryResult.errValue()) }) {
                null -> {}
                else -> {
                    val metadata1 = matchVal5
                    return Result.Ok<AuthorizationMetadata?, AuthError>(metadata1)
                }
            }
        }
        return Result.Ok<AuthorizationMetadata?, AuthError>(null)
    }

    public open fun discoverResourceMetadataUrl(): Result<Url?, AuthError> {
        run {
            val matchVal = this.fetchResourceMetadataUrl(this.baseUrl)
            if (matchVal is Result.Ok<*, *> && matchVal.okValue() != null) {
                val okValueVal = matchVal.okValue()
                val resourceMetadataUrl = okValueVal
                return Result.Ok<Url?, AuthError>(resourceMetadataUrl)
            }
        }
        // If the primary URL doesn't use WWW-Authenticate, try oauth-protected-resource discovery.
        // https://www.rfc-editor.org/rfc/rfc9728.html#name-obtaining-protected-resourc
        for (candidatePath in AuthorizationManager.wellKnownPaths(this.baseUrl.path(), "oauth-protected-resource")) {
            val discoveryUrl = this.baseUrl.clone()
            discoveryUrl.setQuery(null)
            discoveryUrl.setFragment(null)
            discoveryUrl.setPath(candidatePath)
            run {
                val matchVal1 = this.fetchResourceMetadataUrl(discoveryUrl)
                if (matchVal1 is Result.Ok<*, *> && matchVal1.okValue() != null) {
                    val okValueVal1 = matchVal1.okValue()
                    val resourceMetadataUrl1 = okValueVal1
                    return Result.Ok<Url?, AuthError>(resourceMetadataUrl1)
                }
            }
        }
        return Result.Ok<Url?, AuthError>(null)
    }

    /**
     * Extract the resource metadata url from the WWW-Authenticate header value.
     * https://www.rfc-editor.org/rfc/rfc9728.html#name-use-of-www-authenticate-for
     */
    public open fun fetchResourceMetadataUrl(url: Url): Result<Url?, AuthError> {
        val response =
            run {
                val matchVal = this.httpClient.get(url.clone()).header("MCP-Protocol-Version", "2024-11-05").send()
                when (matchVal) { is Result.Ok<*, *> -> {
                    val r = matchVal.okValue()
                    r
                }; is Result.Err<*, *> -> {
                    val e = matchVal.errValue()
                    debug("resource metadata probe failed: {}", e)
                    return Result.Ok<Url?, AuthError>(null)
                } }
            }
        if (response.status() == StatusCode.OK) {
            return Result.Ok<Url?, AuthError>(url.clone())
        } else if (response.status() != StatusCode.UNAUTHORIZED) {
            debug("resource metadata probe returned unexpected status: {}", response.status())
            return Result.Ok<Url?, AuthError>(null)
        }
        var parsedUrl = null
        for (value in response.headers().getAll(WWW_AUTHENTICATE).iter()) {
            val valueStr = when (val tryResult = value.toStr()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> continue }
            when (val matchVal1 = AuthorizationManager.extractResourceMetadataUrlFromHeader(valueStr, this.baseUrl)) {
                null -> {}
                else -> {
                    val url1 = matchVal1
                    parsedUrl = url1
                    break
                }
            }
        }
        return Result.Ok<Url?, AuthError>(parsedUrl)
    }

    public open fun fetchResourceMetadataFromUrl(resourceMetadataUrl: Url): Result<ResourceServerMetadata?, AuthError> {
        debug("resource metadata discovery url: {:?}", resourceMetadataUrl)
        val response =
            run {
                val matchVal = this.httpClient.get(resourceMetadataUrl.clone()).header("MCP-Protocol-Version", "2024-11-05").send()
                when (matchVal) { is Result.Ok<*, *> -> {
                    val r = matchVal.okValue()
                    r
                }; is Result.Err<*, *> -> {
                    val e = matchVal.errValue()
                    debug("resource metadata request failed: {}", e)
                    return Result.Ok<ResourceServerMetadata?, AuthError>(null)
                } }
            }
        if (response.status() != StatusCode.OK) {
            debug("resource metadata request returned non-200: {}", response.status())
            return Result.Ok<ResourceServerMetadata?, AuthError>(null)
        }
        val metadata =
            when (val tryResult = response.json<ResourceServerMetadata>().mapErr({ e1 ->
                AuthError.MetadataError("Failed to parse resource metadata: $e1")
            })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<ResourceServerMetadata?, AuthError>(tryResult.errValue()) }
        return Result.Ok<ResourceServerMetadata?, AuthError>(metadata)
    }

    public companion object {
        public operator fun invoke(
            httpClient: HttpClient,
            metadata: AuthorizationMetadata?,
            oauthClient: OAuthClient?,
            credentialStore: CredentialStore,
            stateStore: StateStore,
            baseUrl: Url,
        ): AuthorizationManager = AuthorizationManager(
            httpClient = httpClient,
            metadata = metadata,
            oauthClientCtorArg = oauthClient,
            credentialStore = credentialStore,
            stateStore = stateStore,
            baseUrl = baseUrl,
        )

        public fun wellKnownPaths(basePath: String, resource: String): List<String> {
            val trimmed = basePath.trimStartMatches('/').trimEndMatches('/')
            val candidates = mutableListOf<String>()
            var pushCandidate =
                { candidate: String ->
                    if (!candidates.contains(candidate)) {
                        candidates.add(candidate)
                    }
                }
            val canonical = "/.well-known/$resource"
            if (trimmed.isEmpty()) {
                pushCandidate(canonical)
                return candidates
            }
            // This follows the RFC 8414 recommendation for well-known URI discovery
            pushCandidate("$canonical/$trimmed")
            // This is a common pattern used by some identity providers
            pushCandidate("/$trimmed/.well-known/$resource")
            // The canonical path should always be the last fallback
            pushCandidate(canonical)
            return candidates
        }

        /**
         * create new auth manager with base url
         */
        public fun <U : IntoUrl> new(baseUrl: U): Result<AuthorizationManager, AuthError> {
            val baseUrl1 = when (val tryResult = baseUrl.intoUrl()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationManager, AuthError>(tryResult.errValue()) }
            val httpClient = when (val tryResult = HttpClient.builder().timeout(Duration.fromSecs(30)).build().mapErr({ e -> AuthError.InternalError(e.toString()) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationManager, AuthError>(tryResult.errValue()) }
            val manager = AuthorizationManager(httpClient = httpClient, metadata = null, oauthClient = null, credentialStore = InMemoryCredentialStore.new(), stateStore = InMemoryStateStore.new(), baseUrl = baseUrl1)
            return Result.Ok<AuthorizationManager, AuthError>(manager)
        }

        /**
         * Generate discovery endpoint URLs following the priority order in spec-2025-11-25 4.3 "Authorization Server Metadata Discovery".
         */
        public fun generateDiscoveryUrls(baseUrl: Url): List<Url> {
            val candidates = mutableListOf<Url>()
            val path = baseUrl.path()
            val trimmed = path.trimStartMatches('/').trimEndMatches('/')
            var pushCandidate =
                { discoveryPath: String ->
                    var discoveryUrl = baseUrl.clone()
                    discoveryUrl.setQuery(null)
                    discoveryUrl.setFragment(null)
                    discoveryUrl.setPath(discoveryPath)
                    candidates.add(discoveryUrl)
                }
            if (trimmed.isEmpty()) {
                // No path components: try OAuth first, then OpenID Connect
                pushCandidate("/.well-known/oauth-authorization-server".toString())
                pushCandidate("/.well-known/openid-configuration".toString())
            } else {
                // Path components present: follow spec priority order
                // 1. OAuth 2.0 with path insertion
                pushCandidate("/.well-known/oauth-authorization-server/$trimmed")
                // 2. OpenID Connect with path insertion
                pushCandidate("/.well-known/openid-configuration/$trimmed")
                // 3. OpenID Connect with path appending
                pushCandidate("/$trimmed/.well-known/openid-configuration")
                // 4. Canonical OAuth fallback (without path suffix)
                pushCandidate("/.well-known/oauth-authorization-server".toString())
            }
            return candidates
        }

        /**
         * Extracts a url following `resourceMetadata =` in a header value
         */
        public fun extractResourceMetadataUrlFromHeader(header: String, baseUrl: Url): Url? {
            val headerLowercase = header.toAsciiLowercase()
            val fragmentKey = "resource_metadata="
            var searchOffset = 0
            while (true) {
                val matchVal = headerLowercase[searchOffset until headerLowercase.size].indexOf(fragmentKey).takeIf { it >= 0 }
                if (matchVal == null) break
                val pos = matchVal
                val globalPos = searchOffset + pos + fragmentKey.len()
                val valueSlice = header.substring(globalPos)
                when (val matchVal1 = AuthorizationManager.parseNextHeaderValue(valueSlice)) {
                    null -> {
                        break
                    }
                    else -> {
                        val value = matchVal1.first
                        val consumed = matchVal1.second
                        when (val matchVal2 = Url.parse(value)) {
                            is Result.Ok<*, *> -> {
                                val url = matchVal2.okValue()
                                return url
                            }
                            else -> {}
                        }
                        when (val matchVal3 = baseUrl.join(value)) {
                            is Result.Ok<*, *> -> {
                                val url1 = matchVal3.okValue()
                                return url1
                            }
                            else -> {}
                        }
                        debug("failed to parse resource metadata value `{value}` as URL")
                        searchOffset = globalPos + consumed
                        continue
                    }
                }
            }
            return null
        }

        /**
         * Parses an authentication parameter value from a `WWW - Authenticate` header fragment.
         * The header fragment should start with the header value after the `=` character and then
         * reads until the value ends.
         *
         * Returns the extracted value together with the number of bytes consumed from the provided
         * fragment. Quoted values support escaped characters (e.g. `\"`). The parser skips leading
         * whitespace before reading either a quoted or token value. If no well-formed value is found,
         * `None` is returned.
         */
        public fun parseNextHeaderValue(headerFragment: String): Pair<String, Int>? {
            val trimmed = headerFragment.trimStart()
            val leadingWs = headerFragment.length - trimmed.len()
            return when (val matchVal = trimmed.takeIf { it.startsWith('"') }?.removePrefix('"')) {
                null -> {
                    val end = run { val optRecv0 = trimmed.indexOf({ c: Char -> c == ',' || c == ';' || c.isWhitespace() }).takeIf { it >= 0 }; val optDefault0 = trimmed.len(); optRecv0 ?: optDefault0 }
                    Pair(trimmed[0 until end].toString(), leadingWs + end)
                }
                else -> {
                    val stripped = matchVal
                    var escaped = false
                    var result = ""
                    for ((idx, ch) in stripped.charIndices()) {
                        if (escaped) {
                            result += ch
                            escaped = false
                            continue
                        }
                        when (ch) {
                            '\\' -> escaped = true
                            '"' -> { return Pair(result, leadingWs + idx + 2) }
                            else -> result += ch
                        }
                    }
                    null
                }
            }
        }
    }
}

public open class ClientRegistrationRequest(
    public var clientName: String,
    public var redirectUris: List<String>,
    public var grantTypes: List<String>,
    public var tokenEndpointAuthMethod: String,
    public var responseTypes: List<String>,
) {
    public open fun clone(): ClientRegistrationRequest = ClientRegistrationRequest(clientName, redirectUris, grantTypes, tokenEndpointAuthMethod, responseTypes)

    public companion object
}

public open class ClientRegistrationResponse(
    public var clientId: String,
    public var clientSecret: String?,
    public var clientName: String?,
    public var redirectUris: List<String>,
    // allow additional fields
    public var additionalFields: MutableMap<String, Value>,
) {
    public open fun clone(): ClientRegistrationResponse = ClientRegistrationResponse(clientId, clientSecret, clientName, redirectUris, additionalFields)

    public companion object
}

/**
 * SEP-991: URL-based Client IDs
 * Validate that the clientId is a valid URL with https scheme and non-root pathname
 */
public fun isHttpsUrl(value: String): Boolean = (Url.parse(value).ok()?.let({ url -> url.scheme() == "https" && url.path() != "/" && url.hostStr() != null }) ?: false)

/**
 * oauth2 authorization session, for guiding user to complete the authorization process
 */
public open class AuthorizationSession(
    public var authManager: AuthorizationManager,
    public var authUrl: String,
    public var redirectUri: String,
) {
    /**
     * get clientId and credentials
     */
    public open fun getCredentials(): Result<Credentials, AuthError> = this.authManager.getCredentials()

    /**
     * get authorization url
     */
    public open fun getAuthorizationUrl(): String = this.authUrl

    /**
     * handle authorization code callback
     */
    public open fun handleCallback(code: String, csrfToken: String): Result<StandardTokenResponse<EmptyExtraTokenFields, BasicTokenType>, AuthError> = this.authManager.exchangeCodeForToken(code, csrfToken)

    public companion object {
        /**
         * create new authorization session
         */
        public fun new(authManager: AuthorizationManager, scopes: List<String>, redirectUri: String, clientName: String?, clientMetadataUrl: String?): Result<AuthorizationSession, AuthError> {
            val metadata = authManager.metadata
            val supportsUrlBasedClientId =
                (metadata?.let({ m ->
                    m.additionalFields.get("client_id_metadata_document_supported")
                })?.let({ v -> v.asBool() }) ?: false)
            val config1 =
                if (supportsUrlBasedClientId) {
                    if (clientMetadataUrl != null) {
                        val clientMetadataUrl1 = clientMetadataUrl
                        if (!isHttpsUrl(clientMetadataUrl1)) {
                            return Result.Err<AuthorizationSession, AuthError>(AuthError.RegistrationFailed("client_metadata_url must be a valid HTTPS URL with a non-root pathname, got: $clientMetadataUrl1"))
                        }
                        // SEP-991: URL-based Client IDs - use URL as clientId directly
                        OAuthClientConfig(clientId = clientMetadataUrl1.toString(), clientSecret = null, scopes = scopes.map({ s -> s.toString() }).toMutableList(), redirectUri = redirectUri.toString())
                    } else {
                        // Fallback to dynamic registration
                        when (val tryResult = authManager.registerClient((clientName ?: "MCP Client"), redirectUri).mapErr({ e ->
                            AuthError.RegistrationFailed("Dynamic registration failed: $e")
                        })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationSession, AuthError>(tryResult.errValue()) }
                    }
                } else {
                    // Fallback to dynamic registration
                    run {
                        val matchVal = authManager.registerClient((clientName ?: "MCP Client"), redirectUri)
                        when (matchVal) { is Result.Ok<*, *> -> {
                            val config = matchVal.okValue()
                            config
                        }; is Result.Err<*, *> -> {
                            val e = matchVal.errValue()
                            return Result.Err<AuthorizationSession, AuthError>(AuthError.RegistrationFailed("Dynamic registration failed: $e"))
                        } }
                    }
                }
            // reset client config
            when (val tryResult = authManager.configureClient(config1)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationSession, AuthError>(tryResult.errValue()) }
            val authUrl = when (val tryResult = authManager.getAuthorizationUrl(scopes)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<AuthorizationSession, AuthError>(tryResult.errValue()) }
            return Result.Ok<AuthorizationSession, AuthError>(AuthorizationSession(authManager = authManager, authUrl = authUrl, redirectUri = redirectUri.toString()))
        }
    }
}

/**
 * http client extension, automatically add authorization header
 */
public open class AuthorizedHttpClient(
    public var authManager: AuthorizationManager,
    public var innerClient: HttpClient,
) {
    /**
     * send authorized request
     */
    public open fun <U : IntoUrl> request(method: Method, url: U): Result<RequestBuilder, AuthError> {
        val request = this.innerClient.request(method, url)
        return this.authManager.prepareRequest(request)
    }

    /**
     * send get request
     */
    public open fun <U : IntoUrl> get(url: U): Result<Response, AuthError> {
        val request = when (val tryResult = this.request(Method.GET, url)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Response, AuthError>(tryResult.errValue()) }
        val response = when (val tryResult = request.send()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Response, AuthError>(tryResult.errValue()) }
        return this.authManager.handleResponse(response)
    }

    /**
     * send post request
     */
    public open fun <U : IntoUrl> post(url: U): Result<RequestBuilder, AuthError> = this.request(Method.POST, url)

    public companion object {
        /**
         * create new authorized http client
         */
        public fun new(authManager: AuthorizationManager, client: HttpClient?): AuthorizedHttpClient {
            val innerClient = client.unwrapOrDefault()
            return AuthorizedHttpClient(authManager = authManager, innerClient = innerClient)
        }
    }
}

/**
 * OAuth state machine
 * Use the OAuthState to manage the OAuth client is more recommend
 * But also you can use the AuthorizationManager,AuthorizationSession,AuthorizedHttpClient directly
 */
public sealed class OAuthState {
    /**
     * the AuthorizationManager
     */
    public data class Unauthorized(public var value: AuthorizationManager) : OAuthState()
    /**
     * the AuthorizationSession
     */
    public data class Session(public var value: AuthorizationSession) : OAuthState()
    /**
     * the authd AuthorizationManager
     */
    public data class Authorized(public var value: AuthorizationManager) : OAuthState()
    /**
     * the authd http client
     */
    public data class AuthorizedHttpClient(public var value: io.github.kotlinmania.rmcp.transport.auth.AuthorizedHttpClient) : OAuthState()

    /**
     * Get clientId and OAuth credentials
     */
    public open fun getCredentials(): Result<Credentials, AuthError> {
        // return clientId and credentials
        return when (this) {
            is OAuthState.Unauthorized -> {
                val (manager) = this as OAuthState.Unauthorized
                manager.getCredentials()
            }
            is OAuthState.Authorized -> {
                val (manager1) = this as OAuthState.Authorized
                manager1.getCredentials()
            }
            is OAuthState.Session -> {
                val (session) = this as OAuthState.Session
                session.getCredentials()
            }
            is OAuthState.AuthorizedHttpClient -> {
                val (client) = this as OAuthState.AuthorizedHttpClient
                client.authManager.getCredentials()
            }
        }
    }

    /**
     * Manually set credentials and move into authorized state
     * Useful if you're caching credentials externally and wish to reuse them
     */
    public open fun setCredentials(clientId: String, credentials: OAuthTokenResponse): Result<Unit, AuthError> {
        var selfMut = this
        return if (selfMut is OAuthState.Unauthorized) {
            val (manager) = selfMut
            val manager1 = replace(manager, when (val tryResult = AuthorizationManager.new(DEFAULT_EXCHANGE_URL)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) })
            val stored = StoredCredentials(clientId = clientId.toString(), tokenResponse = credentials)
            when (val tryResult = manager1.credentialStore.save(stored)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
            val metadata = when (val tryResult = manager1.discoverMetadata()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
            manager1.metadata = metadata
            when (val tryResult = manager1.configureClientId(clientId)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
            selfMut = OAuthState.Authorized(manager1)
            Result.Ok<Unit, AuthError>(Unit)
        } else {
            Result.Err<Unit, AuthError>(AuthError.InternalError("Cannot set credentials in this state".toString()))
        }
    }

    /**
     * start authorization
     */
    public open fun startAuthorization(scopes: List<String>, redirectUri: String, clientName: String?): Result<Unit, AuthError> = this.startAuthorizationWithMetadataUrl(scopes, redirectUri, clientName, null)

    /**
     * start authorization with optional client metadata URL (SEP-991)
     */
    public open fun startAuthorizationWithMetadataUrl(scopes: List<String>, redirectUri: String, clientName: String?, clientMetadataUrl: String?): Result<Unit, AuthError> {
        var selfMut = this
        return when (val matchVal = replace(selfMut, OAuthState.Unauthorized(when (val tryResult = AuthorizationManager.new(DEFAULT_EXCHANGE_URL)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }))) {
            is OAuthState.Unauthorized -> {
                val (manager) = matchVal
                debug("start discovery")
                val metadata = when (val tryResult = manager.discoverMetadata()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
                manager.metadata = metadata
                debug("start session")
                val session = when (val tryResult = AuthorizationSession.new(manager, scopes, redirectUri, clientName, clientMetadataUrl)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
                selfMut = OAuthState.Session(session)
                Result.Ok<Unit, AuthError>(Unit)
            }
            else -> {
                Result.Err<Unit, AuthError>(AuthError.InternalError("Already in session state".toString()))
            }
        }
    }

    /**
     * complete authorization
     */
    public open fun completeAuthorization(): Result<Unit, AuthError> {
        var selfMut = this
        return when (val matchVal = replace(selfMut, OAuthState.Unauthorized(when (val tryResult = AuthorizationManager.new(DEFAULT_EXCHANGE_URL)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }))) {
            is OAuthState.Session -> {
                val (session) = matchVal
                selfMut = OAuthState.Authorized(session.authManager)
                Result.Ok<Unit, AuthError>(Unit)
            }
            else -> {
                Result.Err<Unit, AuthError>(AuthError.InternalError("Not in session state".toString()))
            }
        }
    }

    /**
     * covert to authorized http client
     */
    public open fun toAuthorizedHttpClient(): Result<Unit, AuthError> {
        var selfMut = this
        return when (val matchVal = replace(selfMut, OAuthState.Authorized(when (val tryResult = AuthorizationManager.new(DEFAULT_EXCHANGE_URL)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }))) {
            is OAuthState.Authorized -> {
                val (manager) = matchVal
                selfMut = OAuthState.AuthorizedHttpClient(AuthorizedHttpClient.new(manager, null))
                Result.Ok<Unit, AuthError>(Unit)
            }
            else -> {
                Result.Err<Unit, AuthError>(AuthError.InternalError("Not in authorized state".toString()))
            }
        }
    }

    /**
     * get current authorization url
     */
    public open fun getAuthorizationUrl(): Result<String, AuthError> =
        when (this) {
            is OAuthState.Session -> {
                val (session) = this as OAuthState.Session
                Result.Ok<String, AuthError>(session.getAuthorizationUrl().toString())
            }
            is OAuthState.Unauthorized -> {
                Result.Err<String, AuthError>(AuthError.InternalError("Not in session state".toString()))
            }
            is OAuthState.Authorized -> {
                Result.Err<String, AuthError>(AuthError.InternalError("Already authorized".toString()))
            }
            is OAuthState.AuthorizedHttpClient -> {
                Result.Err<String, AuthError>(AuthError.InternalError("Already authorized".toString()))
            }
        }

    /**
     * handle authorization callback
     */
    public open fun handleCallback(code: String, csrfToken: String): Result<Unit, AuthError> {
        return when (this) {
            is OAuthState.Session -> {
                val (session) = this as OAuthState.Session
                when (val tryResult = session.handleCallback(code, csrfToken)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
                this.completeAuthorization()
            }
            is OAuthState.Unauthorized -> {
                Result.Err<Unit, AuthError>(AuthError.InternalError("Not in session state".toString()))
            }
            is OAuthState.Authorized -> {
                Result.Err<Unit, AuthError>(AuthError.InternalError("Already authorized".toString()))
            }
            is OAuthState.AuthorizedHttpClient -> {
                Result.Err<Unit, AuthError>(AuthError.InternalError("Already authorized".toString()))
            }
        }
    }

    /**
     * get access token
     */
    public open fun getAccessToken(): Result<String, AuthError> =
        when (this) {
            is OAuthState.Unauthorized -> {
                val (manager) = this as OAuthState.Unauthorized
                manager.getAccessToken()
            }
            is OAuthState.Session -> {
                Result.Err<String, AuthError>(AuthError.InternalError("Not in manager state".toString()))
            }
            is OAuthState.Authorized -> {
                Result.Err<String, AuthError>(AuthError.InternalError("Already authorized".toString()))
            }
            is OAuthState.AuthorizedHttpClient -> {
                Result.Err<String, AuthError>(AuthError.InternalError("Already authorized".toString()))
            }
        }

    /**
     * refresh access token
     */
    public open fun refreshToken(): Result<Unit, AuthError> {
        return when (this) {
            is OAuthState.Unauthorized -> {
                Result.Err<Unit, AuthError>(AuthError.InternalError("Not in manager state".toString()))
            }
            is OAuthState.Session -> {
                Result.Err<Unit, AuthError>(AuthError.InternalError("Not in manager state".toString()))
            }
            is OAuthState.Authorized -> {
                val (manager) = this as OAuthState.Authorized
                when (val tryResult = manager.refreshToken()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, AuthError>(tryResult.errValue()) }
                Result.Ok<Unit, AuthError>(Unit)
            }
            is OAuthState.AuthorizedHttpClient -> {
                Result.Err<Unit, AuthError>(AuthError.InternalError("Already authorized".toString()))
            }
        }
    }

    public open fun intoAuthorizationManager(): AuthorizationManager? =
        when (this) {
            is OAuthState.Authorized -> {
                val (manager) = this as OAuthState.Authorized
                manager
            }
            else -> null
        }

    public companion object {
        /**
         * Create new OAuth state machine
         */
        public fun <U : IntoUrl> new(baseUrl: U, client: HttpClient?): Result<OAuthState, AuthError> {
            val manager = when (val tryResult = AuthorizationManager.new(baseUrl)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<OAuthState, AuthError>(tryResult.errValue()) }
            if (client != null) {
                val client1 = client
                when (val tryResult = manager.withClient(client1)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<OAuthState, AuthError>(tryResult.errValue()) }
            }
            return Result.Ok<OAuthState, AuthError>(OAuthState.Unauthorized(manager))
        }
    }
}
