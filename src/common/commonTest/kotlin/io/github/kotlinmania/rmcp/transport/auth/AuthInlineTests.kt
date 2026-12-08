// port-lint: tests transport/auth.rs
package io.github.kotlinmania.rmcp.transport.auth

import io.github.kotlinmania.rmcp.reqwest.Url
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.sync.atomic.AtomicUsize
import io.github.kotlinmania.rustlang.core.sync.atomic.Ordering
import io.github.kotlinmania.rustlang.core.sync.atomic.fetchAdd
import io.github.kotlinmania.rustlang.core.sync.atomic.load

public class AuthInlineTests {
    // SEP-991: URL-based Client IDs
    // Tests adapted from the TypeScript SDK's isHttpsUrl test suite
    @kotlin.test.Test
    public fun testIsHttpsUrlScenarios() {
        // Returns true for valid https url with path
        check(isHttpsUrl("https://example.com/client-metadata.json"))
        // Returns true for https url with query params
        check(isHttpsUrl("https://example.com/metadata?version=1"))
        // Returns false for https url without path
        check(!isHttpsUrl("https://example.com"))
        check(!isHttpsUrl("https://example.com/"))
        check(!isHttpsUrl("https://"))
        // Returns false for http url
        check(!isHttpsUrl("http://example.com/metadata"))
        // Returns false for non-url strings
        check(!isHttpsUrl("not a url"))
        // Returns false for empty string
        check(!isHttpsUrl(""))
        // Returns false for javascript scheme
        check(!isHttpsUrl("javascript:alert(1)"))
        // Returns false for data scheme
        check(!isHttpsUrl("data:text/html,<script>alert(1)</script>"))
    }

    @kotlin.test.Test
    public fun parsesResourceMetadataParameter() {
        val header = "Bearer error=\"invalid_request\", error_description=\"missing token\", resource_metadata=\"https://example.com/.well-known/oauth-protected-resource/api\""
        val base = Url.parse("https://example.com/api").unwrap()
        val parsed = AuthorizationManager.extractResourceMetadataUrlFromHeader(header, base)
        check(parsed!!.asStr() == "https://example.com/.well-known/oauth-protected-resource/api")
    }

    @kotlin.test.Test
    public fun parsesRelativeResourceMetadataParameter() {
        val header = "Bearer error=\"invalid_request\", resource_metadata=\"/.well-known/oauth-protected-resource/api\""
        val base = Url.parse("https://example.com/api").unwrap()
        val parsed = AuthorizationManager.extractResourceMetadataUrlFromHeader(header, base)
        check(parsed!!.asStr() == "https://example.com/.well-known/oauth-protected-resource/api")
    }

    @kotlin.test.Test
    public fun parseAuthParamValueHandlesQuotedString() {
        val fragment = "\"example\", realm=\"foo\""
        val parsed = AuthorizationManager.parseNextHeaderValue(fragment)!!
        check(parsed.first == "example")
        check(parsed.second == 9)
    }

    @kotlin.test.Test
    public fun parseAuthParamValueHandlesEscapedQuotesAndWhitespace() {
        val fragment = "   \"a\\\"b\\\\c\" ,next=value"
        val parsed = AuthorizationManager.parseNextHeaderValue(fragment)!!
        check(parsed.first == "a\"b\\c")
        check(parsed.second == 12)
    }

    @kotlin.test.Test
    public fun parseAuthParamValueHandlesTokenValues() {
        val fragment = "  token,next"
        val parsed = AuthorizationManager.parseNextHeaderValue(fragment)!!
        check(parsed.first == "token")
        check(parsed.second == 7)
    }

    @kotlin.test.Test
    public fun parseAuthParamValueHandlesSemicolonSeparatedTokens() {
        val fragment = "  https://example.com/meta; error=\"invalid_token\""
        val parsed = AuthorizationManager.parseNextHeaderValue(fragment)!!
        check(parsed.first == "https://example.com/meta")
        check(fragment[0 until parsed.second] == "  https://example.com/meta")
    }

    @kotlin.test.Test
    public fun parseAuthParamValueHandlesSemicolonAfterQuotedValue() {
        val fragment = "  \"https://example.com/meta\"; error=\"invalid_token\""
        val parsed = AuthorizationManager.parseNextHeaderValue(fragment)!!
        check(parsed.first == "https://example.com/meta")
        check(fragment[0 until parsed.second] == "  \"https://example.com/meta\"")
    }

    @kotlin.test.Test
    public fun parseAuthParamValueReturnsNoneForUnterminatedQuotes() {
        val fragment = "\"unterminated,value"
        check(AuthorizationManager.parseNextHeaderValue(fragment) == null)
    }

    @kotlin.test.Test
    public fun wellKnownPathsRoot() {
        val paths = AuthorizationManager.wellKnownPaths("/", "oauth-authorization-server")
        check(paths == mutableListOf("/.well-known/oauth-authorization-server".toString()))
    }

    @kotlin.test.Test
    public fun wellKnownPathsWithSuffix() {
        val paths = AuthorizationManager.wellKnownPaths("/mcp", "oauth-authorization-server")
        check(paths == mutableListOf("/.well-known/oauth-authorization-server/mcp".toString(), "/mcp/.well-known/oauth-authorization-server".toString(), "/.well-known/oauth-authorization-server".toString()))
    }

    @kotlin.test.Test
    public fun wellKnownPathsTrailingSlash() {
        val paths = AuthorizationManager.wellKnownPaths("/v1/mcp/", "oauth-authorization-server")
        check(paths == mutableListOf("/.well-known/oauth-authorization-server/v1/mcp".toString(), "/v1/mcp/.well-known/oauth-authorization-server".toString(), "/.well-known/oauth-authorization-server".toString()))
    }

    @kotlin.test.Test
    public fun generateDiscoveryUrls() {
        // Test root URL (no path components): OAuth first, then OpenID Connect
        val baseUrl = Url.parse("https://auth.example.com").unwrap()
        val urls = AuthorizationManager.generateDiscoveryUrls(baseUrl)
        check(urls.size == 2)
        check(urls[0].asStr() == "https://auth.example.com/.well-known/oauth-authorization-server")
        check(urls[1].asStr() == "https://auth.example.com/.well-known/openid-configuration")
        // Test URL with single path segment: follow spec priority order
        val baseUrl1 = Url.parse("https://auth.example.com/tenant1").unwrap()
        val urls1 = AuthorizationManager.generateDiscoveryUrls(baseUrl1)
        check(urls1.size == 4)
        check(urls1[0].asStr() == "https://auth.example.com/.well-known/oauth-authorization-server/tenant1")
        check(urls1[1].asStr() == "https://auth.example.com/.well-known/openid-configuration/tenant1")
        check(urls1[2].asStr() == "https://auth.example.com/tenant1/.well-known/openid-configuration")
        check(urls1[3].asStr() == "https://auth.example.com/.well-known/oauth-authorization-server")
        // Test URL with path and trailing slash
        val baseUrl2 = Url.parse("https://auth.example.com/v1/mcp/").unwrap()
        val urls2 = AuthorizationManager.generateDiscoveryUrls(baseUrl2)
        check(urls2.size == 4)
        check(urls2[0].asStr() == "https://auth.example.com/.well-known/oauth-authorization-server/v1/mcp")
        check(urls2[1].asStr() == "https://auth.example.com/.well-known/openid-configuration/v1/mcp")
        check(urls2[2].asStr() == "https://auth.example.com/v1/mcp/.well-known/openid-configuration")
        check(urls2[3].asStr() == "https://auth.example.com/.well-known/oauth-authorization-server")
        // Test URL with multiple path segments
        val baseUrl3 = Url.parse("https://auth.example.com/tenant1/subtenant").unwrap()
        val urls3 = AuthorizationManager.generateDiscoveryUrls(baseUrl3)
        check(urls3.size == 4)
        check(urls3[0].asStr() == "https://auth.example.com/.well-known/oauth-authorization-server/tenant1/subtenant")
        check(urls3[1].asStr() == "https://auth.example.com/.well-known/openid-configuration/tenant1/subtenant")
        check(urls3[2].asStr() == "https://auth.example.com/tenant1/subtenant/.well-known/openid-configuration")
        check(urls3[3].asStr() == "https://auth.example.com/.well-known/oauth-authorization-server")
    }

    // StateStore and StoredAuthorizationState tests
    @kotlin.test.Test
    public fun testInMemoryStateStoreSaveAndLoad() {
        val store = InMemoryStateStore.new()
        val pkce = PkceCodeVerifier.new("test-verifier".toString())
        val csrf = CsrfToken.new("test-csrf".toString())
        val state = StoredAuthorizationState.new(pkce, csrf)
        // Save state
        store.save("test-csrf", state).unwrap()
        // Load state
        val loaded = store.load("test-csrf").unwrap()
        check(loaded != null)
        val loaded1 = loaded.unwrap()
        check(loaded1.csrfToken == "test-csrf")
        check(loaded1.pkceVerifier == "test-verifier")
    }

    @kotlin.test.Test
    public fun testInMemoryStateStoreLoadNonexistent() {
        val store = InMemoryStateStore.new()
        val result = store.load("nonexistent").unwrap()
        check(result == null)
    }

    @kotlin.test.Test
    public fun testInMemoryStateStoreDelete() {
        val store = InMemoryStateStore.new()
        val pkce = PkceCodeVerifier.new("verifier".toString())
        val csrf = CsrfToken.new("csrf".toString())
        val state = StoredAuthorizationState.new(pkce, csrf)
        store.save("csrf", state).unwrap()
        store.delete("csrf").unwrap()
        val result = store.load("csrf").unwrap()
        check(result == null)
    }

    @kotlin.test.Test
    public fun testStoredAuthorizationStateSerialization() {
        val pkce = PkceCodeVerifier.new("my-verifier".toString())
        val csrf = CsrfToken.new("my-csrf".toString())
        val state = StoredAuthorizationState.new(pkce, csrf)
        // Serialize to JSON
        val json = toString(state).unwrap()
        // Deserialize back
        val deserialized: StoredAuthorizationState = fromStr(json).unwrap()
        check(deserialized.pkceVerifier == "my-verifier")
        check(deserialized.csrfToken == "my-csrf")
    }

    @kotlin.test.Test
    public fun testStoredAuthorizationStateIntoPkceVerifier() {
        val pkce = PkceCodeVerifier.new("original-verifier".toString())
        val csrf = CsrfToken.new("csrf-token".toString())
        val state = StoredAuthorizationState.new(pkce, csrf)
        val recovered = state.intoPkceVerifier()
        check(recovered.secret() == "original-verifier")
    }

    @kotlin.test.Test
    public fun testStoredAuthorizationStateCreatedAt() {
        val pkce = PkceCodeVerifier.new("verifier".toString())
        val csrf = CsrfToken.new("csrf".toString())
        val state = StoredAuthorizationState.new(pkce, csrf)
        // createdAt should be a reasonable timestamp (after year 2020)
        check(state.createdAt > 1577836800uL)
        // Jan 1, 2020
    }

    @kotlin.test.Test
    public fun testInMemoryStateStoreOverwrite() {
        val store = InMemoryStateStore.new()
        val csrfKey = "same-csrf"
        // Save first state
        val pkce1 = PkceCodeVerifier.new("verifier-1".toString())
        val csrf1 = CsrfToken.new(csrfKey.toString())
        val state1 = StoredAuthorizationState.new(pkce1, csrf1)
        store.save(csrfKey, state1).unwrap()
        // Overwrite with second state
        val pkce2 = PkceCodeVerifier.new("verifier-2".toString())
        val csrf2 = CsrfToken.new(csrfKey.toString())
        val state2 = StoredAuthorizationState.new(pkce2, csrf2)
        store.save(csrfKey, state2).unwrap()
        // Should get the second state
        val loaded = store.load(csrfKey).unwrap().unwrap()
        check(loaded.pkceVerifier == "verifier-2")
    }

    @kotlin.test.Test
    public fun testInMemoryStateStoreConcurrentAccess() {
        val store = InMemoryStateStore.new()
        val handles = mutableListOf()
        // Spawn 10 concurrent tasks that each save and load their own state
        for (i in 0 until 10) {
            val store1 = store
            val handle =
                spawn(run {
                    val csrfKey = "csrf-$i"
                    val verifier = "verifier-$i"
                    val pkce = PkceCodeVerifier.new(verifier.clone())
                    val csrf = CsrfToken.new(csrfKey.clone())
                    val state = StoredAuthorizationState.new(pkce, csrf)
                    store1.save(csrfKey, state).unwrap()
                    val loaded = store1.load(csrfKey).unwrap().unwrap()
                    check(loaded.pkceVerifier == verifier)
                    store1.delete(csrfKey).unwrap()
                    val deleted = store1.load(csrfKey).unwrap()
                    check(deleted == null)
                })
            handles.add(handle)
        }
        // Wait for all tasks to complete
        for (handle1 in handles) {
            handle1.unwrap()
        }
    }

    @kotlin.test.Test
    public fun testDiscoveryUrlsWithPathSuffix() {
        // When the base URL has a path suffix (e.g., /mcp), the discovery should
        // eventually fall back to checking /.well-known/oauth-authorization-server
        // at the root, not just /.well-known/oauth-authorization-server/(path).
        val baseUrl = Url.parse("https://mcp.example.com/mcp").unwrap()
        val urls = AuthorizationManager.generateDiscoveryUrls(baseUrl)
        val canonicalOauthFallback = "https://mcp.example.com/.well-known/oauth-authorization-server"
        check(urls.any({ u -> u == canonicalOauthFallback })) { "Expected discovery URLs to include canonical OAuth fallback '$canonicalOauthFallback', but got: ${urls.map({ u -> u }).collect<Vec>()}" }
    }

    @kotlin.test.Test
    public fun testCustomStateStoreWithAuthorizationManager() {
        // Custom state store that tracks calls
        open class TrackingStateStore(
            public var inner: InMemoryStateStore,
            public var saveCount: AtomicUsize,
            public var loadCount: AtomicUsize,
            public var deleteCount: AtomicUsize,
        ) : StateStore {
            public override fun save(csrfToken: String, state: StoredAuthorizationState): Result<Unit, AuthError> {
                this.saveCount.fetchAdd(1, Ordering.SeqCst)
                return this.inner.save(csrfToken, state)
            }

            public override fun load(csrfToken: String): Result<StoredAuthorizationState?, AuthError> {
                this.loadCount.fetchAdd(1, Ordering.SeqCst)
                return this.inner.load(csrfToken)
            }

            public override fun delete(csrfToken: String): Result<Unit, AuthError> {
                this.deleteCount.fetchAdd(1, Ordering.SeqCst)
                return this.inner.delete(csrfToken)
            }
        }
        // Verify custom store works standalone
        val store = TrackingStateStore.default()
        val pkce = PkceCodeVerifier.new("test-verifier".toString())
        val csrf = CsrfToken.new("test-csrf".toString())
        val state = StoredAuthorizationState.new(pkce, csrf)
        store.save("test-csrf", state).unwrap()
        check(store.saveCount.load(Ordering.SeqCst) == 1)
        store.load("test-csrf").unwrap()
        check(store.loadCount.load(Ordering.SeqCst) == 1)
        store.delete("test-csrf").unwrap()
        check(store.deleteCount.load(Ordering.SeqCst) == 1)
        // Verify custom store can be set on AuthorizationManager
        val manager = AuthorizationManager.new("http://localhost").unwrap()
        manager.setStateStore(TrackingStateStore.default())
    }
}
