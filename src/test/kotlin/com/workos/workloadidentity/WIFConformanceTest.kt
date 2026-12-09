// @oagen-ignore-file
package com.workos.workloadidentity

import com.github.tomakehurst.wiremock.client.MappingBuilder
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.any
import com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.anyUrl
import com.github.tomakehurst.wiremock.client.WireMock.containing
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig
import com.github.tomakehurst.wiremock.extension.ResponseTransformerV2
import com.github.tomakehurst.wiremock.http.Fault
import com.github.tomakehurst.wiremock.http.Response
import com.github.tomakehurst.wiremock.junit5.WireMockExtension
import com.github.tomakehurst.wiremock.stubbing.Scenario
import com.github.tomakehurst.wiremock.stubbing.ServeEvent
import com.github.tomakehurst.wiremock.verification.LoggedRequest
import com.workos.WorkOS
import com.workos.common.exceptions.TransportException
import com.workos.common.exceptions.UnauthorizedException
import com.workos.common.exceptions.WorkOSException
import com.workos.common.exceptions.WorkloadIdentityException
import com.workos.common.http.CredentialSnapshot
import com.workos.common.http.Credentials
import com.workos.common.http.RequestConfig
import com.workos.common.http.RequestOptions
import com.workos.common.http.RetryConfig
import okhttp3.Call
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.EventListener
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.io.PrintWriter
import java.io.StringWriter
import java.net.InetAddress
import java.net.Proxy
import java.net.URLDecoder
import java.net.UnknownHostException
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * The workload identity conformance cases, WIF-01 to WIF-24. Each case ID is
 * in the name of at least one test here; the cases themselves are defined
 * once for all nine backend SDKs.
 *
 * Everything runs against local mocks: one WireMock server stands in for
 * both the token endpoint (`/oauth2/token`) and the WorkOS API (`/things`).
 * The token endpoint is reached over https, because the credentials accept
 * no other scheme; the credentials under test get a client that trusts the
 * mock's certificate through their `httpClient` setting. That certificate
 * names the hosts the tests reach the mock by, so the host name is checked
 * as in any other client. Time comes from an
 * injected clock and backoff waits from an injected sleeper, so no test
 * sleeps to make time pass.
 */
class WIFConformanceTest {
  private val clock = AtomicLong(0)
  private val sleeps = CopyOnWriteArrayList<Long>()

  @AfterEach
  fun releaseHeldResponses() {
    hold.release()
  }

  // ---------------------------------------------------------------- fixtures

  private fun tokenUrl(): String = "${api.runtimeInfo.httpsBaseUrl}$TOKEN_PATH"

  /** The WorkOS API stays on http. `api.baseUrl()` would name the https port. */
  private fun apiBaseUrl(): String = api.runtimeInfo.httpBaseUrl

  /**
   * A client builder that can reach the mocks over https, for the `httpClient` setting. The mocks' certificate is
   * signed by no authority, so the client trusts that one certificate. The host name check is the default one: the
   * certificate names every host the tests use.
   */
  private fun trustingTheMock(): OkHttpClient.Builder = OkHttpClient.Builder().sslSocketFactory(mockSocketFactory, mockTrustManager)

  private fun credentials(
    provider: IdentityTokenProvider = IdentityTokenProvider { "assertion-1" },
    clientId: String? = CLIENT_ID,
    tokenUrl: String? = tokenUrl(),
    environmentId: String? = ENVIRONMENT_ID,
    resource: String? = null,
    scope: String? = null,
    httpClient: OkHttpClient? = trustingTheMock().build(),
    exchangeDeadlineMillis: Long = 30_000,
    exchangeAttemptTimeoutMillis: Long = 10_000
  ): WorkloadIdentityCredentials =
    WorkloadIdentityCredentials(
      identityTokenProvider = provider,
      clientId = clientId,
      tokenUrl = tokenUrl,
      environmentId = environmentId,
      resource = resource,
      scope = scope,
      httpClient = httpClient,
      nanoTime = { clock.get() },
      sleeper = { sleeps += it },
      exchangeDeadlineMillis = exchangeDeadlineMillis,
      exchangeAttemptTimeoutMillis = exchangeAttemptTimeoutMillis
    )

  private fun client(
    credentials: Credentials,
    retryConfig: RetryConfig = RetryConfig.DISABLED
  ): WorkOS =
    WorkloadIdentity.client(
      credentials = credentials,
      apiBaseUrl = apiBaseUrl(),
      httpClient = OkHttpClient.Builder().callTimeout(10, TimeUnit.SECONDS).build(),
      retryConfig = retryConfig
    )

  private fun getThings(
    workos: WorkOS,
    requestOptions: RequestOptions? = null
  ): Map<*, *> = workos.baseClient.request(RequestConfig("GET", API_PATH, requestOptions = requestOptions), Map::class.java)

  private fun advanceClockTo(seconds: Long) {
    clock.set(TimeUnit.SECONDS.toNanos(seconds))
  }

  /** A JVM cannot set its own environment, so the Gradle test task starts the test JVM with [name] set to [value]. */
  private fun assertInEnvironment(
    name: String,
    value: String
  ) {
    assertEquals(value, System.getenv(name), "the test JVM must run with $name set")
  }

  // ------------------------------------------------------------------- stubs

  private fun tokenSuccess(
    accessToken: String,
    expiresIn: Int? = 300
  ): ResponseDefinitionBuilder {
    val expiry = if (expiresIn == null) "" else """, "expires_in": $expiresIn"""
    return aResponse()
      .withStatus(200)
      .withHeader("Content-Type", "application/json")
      .withBody("""{"access_token": "$accessToken", "token_type": "Bearer"$expiry}""")
  }

  private fun oauthError(
    code: String,
    description: String = "description for $code"
  ): ResponseDefinitionBuilder =
    aResponse()
      .withStatus(400)
      .withHeader("Content-Type", "application/json")
      .withBody("""{"error": "$code", "error_description": "$description"}""")

  private fun apiOk(): ResponseDefinitionBuilder =
    aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody("""{"id": "t_1"}""")

  private fun apiStatus(status: Int): ResponseDefinitionBuilder =
    aResponse().withStatus(status).withHeader("Content-Type", "application/json").withBody("""{"message": "status $status"}""")

  /** Answer successive matching requests with [responses] in order; the last one repeats. */
  private fun stubSequence(
    name: String,
    mapping: () -> MappingBuilder,
    vararg responses: ResponseDefinitionBuilder
  ) {
    responses.forEachIndexed { index, response ->
      val state = if (index == 0) Scenario.STARTED else "$name-$index"
      val stub = mapping().inScenario(name).whenScenarioStateIs(state).willReturn(response)
      if (index < responses.lastIndex) stub.willSetStateTo("$name-${index + 1}")
      api.stubFor(stub)
    }
  }

  private fun stubTokenEndpoint(vararg responses: ResponseDefinitionBuilder) {
    stubSequence("token", { post(urlPathEqualTo(TOKEN_PATH)) }, *responses)
  }

  /** The token endpoint issues `access-1`, `access-2` and so on, one per exchange. */
  private fun stubTokens(expiresIn: Int? = 300) {
    stubTokenEndpoint(*(1..6).map { tokenSuccess("access-$it", expiresIn) }.toTypedArray())
  }

  private fun stubApi(vararg responses: ResponseDefinitionBuilder) {
    stubSequence("api", { any(urlPathEqualTo(API_PATH)) }, *responses)
  }

  // ------------------------------------------------------------ observations

  private fun exchanges(): List<LoggedRequest> = api.findAll(postRequestedFor(urlPathEqualTo(TOKEN_PATH)))

  private fun exchangeCount(): Int = exchanges().size

  private fun apiAttempts(): List<LoggedRequest> = api.findAll(anyRequestedFor(urlPathEqualTo(API_PATH)))

  private fun apiAttemptsWith(accessToken: String): Int =
    api
      .findAll(
        anyRequestedFor(urlPathEqualTo(API_PATH)).withHeader("Authorization", equalTo("Bearer $accessToken"))
      ).size

  private fun form(request: LoggedRequest): Map<String, String> =
    request.bodyAsString
      .split("&")
      .filter { it.isNotEmpty() }
      .associate { pair ->
        val (name, value) = pair.split("=", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        URLDecoder.decode(name, Charsets.UTF_8) to URLDecoder.decode(value, Charsets.UTF_8)
      }

  private fun exchangeForms(): List<Map<String, String>> = exchanges().map { form(it) }

  /** Wait until every thread is parked, which here means waiting on the shared exchange. */
  private fun awaitParked(threads: List<Thread>) {
    val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
    while (!threads.all { it.state == Thread.State.WAITING || it.state == Thread.State.TIMED_WAITING }) {
      check(System.nanoTime() < deadline) { "callers did not reach the shared exchange in time" }
      Thread.sleep(5)
    }
  }

  // ------------------------------------------------------- exchange and cache

  @Test
  fun `WIF-01 the first request sends one exchange POST with the right shape`() {
    stubTokens()
    stubApi(apiOk())

    getThings(client(credentials()))

    assertEquals(1, exchangeCount())
    val post = exchanges().single()
    assertEquals("application/x-www-form-urlencoded", post.getHeader("Content-Type"))
    assertFalse(post.containsHeader("Authorization"))
    val form = form(post)
    assertEquals("urn:ietf:params:oauth:grant-type:jwt-bearer", form["grant_type"])
    assertEquals("assertion-1", form["assertion"])
    assertEquals(CLIENT_ID, form["client_id"])
    assertEquals("https://api.workos.com", form["resource"])
    assertFalse(form.containsKey("scope"))
    assertFalse(form.containsKey("client_secret"))

    // A new instance with a scope sends it.
    api.resetRequests()
    getThings(client(credentials(scope = "orgs:write")))

    assertEquals(1, exchangeCount())
    val scoped = form(exchanges().single())
    assertEquals("orgs:write", scoped["scope"])
    assertFalse(scoped.containsKey("client_secret"))
    assertFalse(exchanges().single().containsHeader("Authorization"))
  }

  @Test
  fun `WIF-02 the API request carries the access token and the environment header`() {
    stubTokens()
    stubApi(apiOk())

    getThings(client(credentials()))

    val attempt = apiAttempts().single()
    assertEquals("Bearer access-1", attempt.getHeader("Authorization"))
    assertEquals(ENVIRONMENT_ID, attempt.getHeader("x-url-environment-id"))
  }

  @Test
  fun `WIF-02 without an environment ID the API request carries the access token and no environment header`() {
    stubTokens()
    stubApi(apiOk())

    // WORKOS_ENVIRONMENT_ID is in the environment and no environment ID is passed. The SDK does not read the
    // variable, so constructing the credentials is not an error and no environment ID is set.
    assertInEnvironment("WORKOS_ENVIRONMENT_ID", "environment_env")
    val unset = credentials(environmentId = null)
    assertNull(unset.environmentId)
    getThings(client(unset))

    val attempt = apiAttempts().single()
    assertEquals("Bearer access-1", attempt.getHeader("Authorization"))
    assertFalse(attempt.containsHeader("x-url-environment-id"))

    // An empty string counts as not set, like leaving the environment ID out.
    api.resetRequests()
    val empty = credentials(environmentId = "")
    assertNull(empty.environmentId)
    getThings(client(empty))

    assertFalse(apiAttempts().single().containsHeader("x-url-environment-id"))
  }

  @Test
  fun `WIF-03 a second request within the token lifetime reuses the cached token`() {
    stubTokens()
    stubApi(apiOk())
    val workos = client(credentials())

    getThings(workos)
    getThings(workos)

    assertEquals(1, exchangeCount())
    assertEquals(2, apiAttemptsWith("access-1"))
  }

  @Test
  fun `WIF-04 a 300 second token is refreshed when less than 60 seconds remain`() {
    stubTokens(expiresIn = 300)
    stubApi(apiOk())
    val workos = client(credentials())

    getThings(workos)
    advanceClockTo(239)
    getThings(workos)
    assertEquals(1, exchangeCount())

    advanceClockTo(241)
    getThings(workos)
    assertEquals(2, exchangeCount())
    assertEquals(2, apiAttemptsWith("access-1"))
    assertEquals(1, apiAttemptsWith("access-2"))
  }

  @Test
  fun `WIF-05 a 100 second token is refreshed when less than 20 seconds remain`() {
    stubTokens(expiresIn = 100)
    stubApi(apiOk())
    val workos = client(credentials())

    getThings(workos)
    advanceClockTo(79)
    getThings(workos)
    assertEquals(1, exchangeCount())

    advanceClockTo(81)
    getThings(workos)
    assertEquals(2, exchangeCount())
    assertEquals(1, apiAttemptsWith("access-2"))
  }

  @Test
  fun `WIF-06 a response with no expires_in is treated as 300 seconds`() {
    stubTokens(expiresIn = null)
    stubApi(apiOk())
    val workos = client(credentials())

    getThings(workos)
    advanceClockTo(239)
    getThings(workos)
    assertEquals(1, exchangeCount())

    advanceClockTo(241)
    getThings(workos)
    assertEquals(2, exchangeCount())
    assertEquals(1, apiAttemptsWith("access-2"))
  }

  @Test
  fun `WIF-07 two credentials instances never share a cached token`() {
    stubTokens()
    stubApi(apiOk())
    val first = client(credentials())
    val second = client(credentials())

    getThings(first)
    assertEquals(1, apiAttemptsWith("access-1"))
    getThings(second)

    assertEquals(2, exchangeCount())
    assertEquals(1, apiAttemptsWith("access-1"))
    assertEquals(1, apiAttemptsWith("access-2"))
  }

  @Test
  fun `WIF-08 twenty concurrent first requests on one instance produce exactly one exchange`() {
    hold.arm()
    stubTokenEndpoint(tokenSuccess("access-1").withTransformers(HoldUntilReleased.NAME), tokenSuccess("access-2"))
    stubApi(apiOk())
    val providerCalls = AtomicInteger()
    val workos =
      client(
        credentials(
          provider = {
            providerCalls.incrementAndGet()
            "assertion-1"
          }
        )
      )
    val failures = CopyOnWriteArrayList<Throwable>()
    val callers =
      (1..20).map {
        Thread {
          try {
            getThings(workos)
          } catch (e: Throwable) {
            failures += e
          }
        }
      }

    callers.forEach { it.start() }
    // The token endpoint holds its response until all twenty are waiting.
    assertTrue(hold.awaitEntered(), "the exchange never reached the token endpoint")
    awaitParked(callers)
    hold.release()
    callers.forEach { it.join(TimeUnit.SECONDS.toMillis(10)) }

    assertEquals(emptyList<Throwable>(), failures.toList())
    assertEquals(1, exchangeCount())
    assertEquals(1, providerCalls.get())
    assertEquals(20, apiAttemptsWith("access-1"))
    assertEquals(20, apiAttempts().size)
  }

  // ------------------------------------------------------------ 401 recovery

  @Test
  fun `WIF-09 a 401 invalidates that token generation and exchanges again and retries once`() {
    stubTokens()
    // The stubs pin the order: only access-1 can get the 401, only access-2 the 200.
    api.stubFor(
      get(urlPathEqualTo(API_PATH)).withHeader("Authorization", equalTo("Bearer access-1")).willReturn(apiStatus(401))
    )
    api.stubFor(
      get(urlPathEqualTo(API_PATH)).withHeader("Authorization", equalTo("Bearer access-2")).willReturn(apiOk())
    )

    val result = getThings(client(credentials()))

    assertEquals("t_1", result["id"])
    assertEquals(2, exchangeCount())
    assertEquals(2, apiAttempts().size)
    assertEquals(1, apiAttemptsWith("access-1"))
    assertEquals(1, apiAttemptsWith("access-2"))
  }

  @Test
  fun `WIF-10 a second 401 after recovery is returned to the caller`() {
    stubTokens()
    stubApi(apiStatus(401))

    assertThrows(UnauthorizedException::class.java) { getThings(client(credentials())) }

    assertEquals(2, exchangeCount())
    assertEquals(2, apiAttempts().size)
  }

  @Test
  fun `WIF-11 a late 401 for an old generation does not discard a newer token`() {
    stubTokens()
    stubApi(apiOk())
    val credentials = credentials()

    val first = credentials.resolve(null)
    assertEquals("Bearer access-1", first.headers["Authorization"])
    credentials.invalidate(first.generation)
    val second = credentials.resolve(null)
    assertEquals("Bearer access-2", second.headers["Authorization"])
    assertNotEquals(first.generation, second.generation)

    // A late 401 for the first token arrives after the second is cached.
    credentials.invalidate(first.generation)
    getThings(client(credentials))

    assertEquals(second.generation, credentials.resolve(null).generation)
    assertEquals(2, exchangeCount())
    assertEquals("Bearer access-2", apiAttempts().single().getHeader("Authorization"))
  }

  @Test
  fun `WIF-12 transport retries inside one logical request do not reset the single 401 recovery`() {
    stubTokens()
    // The 503 carries no Retry-After on purpose: OkHttp itself resends a 503 that says `Retry-After: 0`,
    // below the interceptor, and the SDK's retry loop would never run. A zero backoff keeps the test fast.
    stubApi(apiStatus(401), apiStatus(503), apiStatus(401), apiOk())
    val immediateRetries = RetryConfig(baseDelayMs = 0, maxDelayMs = 0, jitter = 0.0)

    assertThrows(UnauthorizedException::class.java) {
      getThings(client(credentials(), retryConfig = immediateRetries))
    }

    assertEquals(2, exchangeCount())
    assertEquals(3, apiAttempts().size)
  }

  @Test
  fun `WIF-13 the 401 retry sends the same request body and the same idempotency key`() {
    stubTokens()
    stubApi(apiStatus(401), apiOk())
    // Retries must be on for the SDK to generate an idempotency key for a POST that has none.
    val workos = client(credentials(), retryConfig = RetryConfig.DEFAULT)

    workos.baseClient.request(
      RequestConfig("POST", API_PATH, body = mapOf("name" to "thing", "tags" to listOf("a", "b"))),
      Map::class.java
    )

    val attempts = api.findAll(postRequestedFor(urlPathEqualTo(API_PATH)))
    assertEquals(2, attempts.size)
    assertTrue(attempts[0].body.isNotEmpty())
    assertArrayEquals(attempts[0].body, attempts[1].body)
    val key = attempts[0].getHeader("Idempotency-Key")
    assertFalse(key.isNullOrEmpty())
    assertEquals(key, attempts[1].getHeader("Idempotency-Key"))
    assertEquals(2, exchangeCount())
  }

  // --------------------------------------------------------- exchange retries

  @Test
  fun `WIF-14 the exchange is retried on 503 and 429 and calls the provider again each attempt`() {
    stubTokenEndpoint(
      aResponse().withStatus(503),
      aResponse().withStatus(429).withHeader("Retry-After", "0"),
      tokenSuccess("access-1")
    )
    stubApi(apiOk())
    val providerCalls = AtomicInteger()

    getThings(client(credentials(provider = { "assertion-${providerCalls.incrementAndGet()}" })))

    assertEquals(3, exchangeCount())
    assertEquals(3, providerCalls.get())
    assertEquals(1, apiAttemptsWith("access-1"))
    // The body is rebuilt for every attempt.
    assertEquals(setOf("assertion-1", "assertion-2", "assertion-3"), exchangeForms().map { it["assertion"] }.toSet())
  }

  @Test
  fun `WIF-14 the exchange is retried after a connection failure`() {
    stubTokenEndpoint(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER), tokenSuccess("access-1"))
    stubApi(apiOk())
    val providerCalls = AtomicInteger()

    getThings(client(credentials(provider = { "assertion-${providerCalls.incrementAndGet()}" })))

    assertEquals(2, providerCalls.get())
    assertEquals(1, apiAttemptsWith("access-1"))
  }

  @Test
  fun `WIF-14 a provider failure is retried by calling the provider again`() {
    stubTokens()
    stubApi(apiOk())
    val providerCalls = AtomicInteger()
    val provider =
      IdentityTokenProvider {
        if (providerCalls.incrementAndGet() == 1) error("the platform was not ready")
        "assertion-2"
      }

    getThings(client(credentials(provider = provider)))

    assertEquals(2, providerCalls.get())
    assertEquals(1, exchangeCount())
    assertEquals("assertion-2", exchangeForms().single()["assertion"])
    assertEquals(1, apiAttemptsWith("access-1"))
  }

  @Test
  fun `WIF-14 the exchange honors Retry-After before the next attempt`() {
    stubTokenEndpoint(aResponse().withStatus(429).withHeader("Retry-After", "1"), tokenSuccess("access-1"))
    stubApi(apiOk())

    getThings(client(credentials()))

    assertEquals(2, exchangeCount())
    assertEquals(1, sleeps.size)
    assertTrue(sleeps.single() >= 1000, "expected a wait of at least one second, got ${sleeps.single()} ms")
  }

  @Test
  fun `WIF-14 an attempt that stalls is given up after its own limit so a retry runs inside the deadline`() {
    // The first answer comes long after the limit of one attempt, and well inside the deadline of the exchange.
    stubTokenEndpoint(tokenSuccess("access-1").withFixedDelay(5_000), tokenSuccess("access-2"))
    stubApi(apiOk())
    val providerCalls = AtomicInteger()
    val provider = IdentityTokenProvider { "assertion-${providerCalls.incrementAndGet()}" }

    getThings(client(credentials(provider = provider, exchangeAttemptTimeoutMillis = 1_000)))

    // The stalled attempt counted as a transport failure: one backoff wait, then a new assertion.
    assertEquals(2, providerCalls.get())
    assertEquals(1, sleeps.size)
    assertEquals(listOf("assertion-1", "assertion-2"), exchangeForms().map { it["assertion"] })
    assertEquals(1, apiAttemptsWith("access-2"))
    assertEquals(0, apiAttemptsWith("access-1"))
  }

  @Test
  fun `WIF-15 a final OAuth error is not sent again by the retries of the API client`() {
    // The API client retries with its default settings. An error from the exchange is not one of its transport
    // failures, so it must not run the request, and with it the exchange, again.
    stubTokenEndpoint(oauthError("invalid_grant", "the token is not valid"), tokenSuccess("access-1"))
    stubApi(apiOk())
    val providerCalls = AtomicInteger()
    val provider = IdentityTokenProvider { "assertion-${providerCalls.incrementAndGet()}" }
    val workos = client(credentials(provider = provider), retryConfig = RetryConfig.DEFAULT)

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(workos) }

    assertEquals("invalid_grant", error.code)
    assertEquals("the token is not valid", error.description)
    assertEquals(400, error.status)
    assertEquals(1, exchangeCount())
    assertEquals(1, providerCalls.get())
    assertTrue(sleeps.isEmpty(), "the exchange must not wait for a retry: $sleeps")
    assertEquals(0, apiAttempts().size)
  }

  // ------------------------------------------------------------------ errors

  @Test
  fun `WIF-15 an OAuth error response is not retried and surfaces as a typed error with the code`() {
    val codes =
      listOf("invalid_grant", "invalid_target", "invalid_client", "unauthorized_client", "invalid_scope", "invalid_request")
    val hints = mutableSetOf<String>()
    for (code in codes) {
      api.resetAll()
      stubTokenEndpoint(oauthError(code, "the server says $code"))
      stubApi(apiOk())

      val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials())) }

      assertEquals(code, error.code)
      assertEquals("the server says $code", error.description)
      assertTrue(error.hint.isNotEmpty())
      assertEquals("$code: ${error.hint} the server says $code", error.message)
      assertEquals(1, exchangeCount(), "exchange count for $code")
      assertEquals(0, apiAttempts().size)
      hints += error.hint
    }
    // Each of the six codes has its own hint.
    assertEquals(codes.size, hints.size)
  }

  @Test
  fun `WIF-15 the invalid_grant hint names the audience that the server requires`() {
    stubTokenEndpoint(oauthError("invalid_grant"))
    stubApi(apiOk())

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials())) }

    assertTrue(error.hint.contains("`urn:workos:client:<client_id>`"), "unexpected hint: ${error.hint}")
    // The server refuses the audience that earlier versions of this text named.
    assertFalse(error.hint.contains("api.workos.com"), "unexpected hint: ${error.hint}")
  }

  @Test
  fun `WIF-15 an OAuth error code that the SDK does not know gets the general hint`() {
    stubTokenEndpoint(oauthError("server_misconfigured", "ask the operator"))
    stubApi(apiOk())

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials())) }

    assertEquals("server_misconfigured", error.code)
    assertEquals("ask the operator", error.description)
    assertEquals("The token endpoint rejected the exchange.", error.hint)
    assertEquals(1, exchangeCount())
  }

  @Test
  fun `WIF-16 after a failed exchange the next request attempts a fresh exchange`() {
    stubTokenEndpoint(oauthError("invalid_grant"), tokenSuccess("access-1"))
    stubApi(apiOk())
    val workos = client(credentials())

    assertThrows(WorkloadIdentityException::class.java) { getThings(workos) }
    getThings(workos)

    assertEquals(2, exchangeCount())
    assertEquals(1, apiAttemptsWith("access-1"))
  }

  @Test
  fun `WIF-17 neither the assertion nor the access token appears in any error or output`() {
    val assertion = "SECRET-ASSERTION-VALUE"
    val accessToken = "SECRET-ACCESS-VALUE"
    val errors = mutableListOf<Throwable>()
    val originalOut = System.out
    val originalErr = System.err
    val captured = ByteArrayOutputStream()
    System.setOut(PrintStream(captured, true))
    System.setErr(PrintStream(captured, true))
    try {
      // An exchange the token endpoint refuses.
      stubTokenEndpoint(oauthError("invalid_grant"))
      stubApi(apiOk())
      errors += assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = { assertion }))) }

      // A token endpoint that fails until the retries run out.
      api.resetAll()
      stubTokenEndpoint(aResponse().withStatus(500).withBody("""{"echo": "$assertion"}"""))
      stubApi(apiOk())
      errors += assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = { assertion }))) }
      assertEquals(RetryConfig.DEFAULT.maxRetries + 1, exchangeCount())

      // A provider that raises.
      api.resetAll()
      stubTokens()
      stubApi(apiOk())
      val failing = IdentityTokenProvider { error("the platform refused to issue a token") }
      errors += assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = failing))) }
      assertEquals(0, exchangeCount())

      // A second 401 from the API.
      api.resetAll()
      stubTokenEndpoint(tokenSuccess(accessToken))
      stubApi(apiStatus(401))
      errors += assertThrows(UnauthorizedException::class.java) { getThings(client(credentials(provider = { assertion }))) }
      assertEquals(2, apiAttemptsWith(accessToken))

      // A token endpoint that repeats the assertion in the description of an error that is not retried.
      api.resetAll()
      stubTokenEndpoint(oauthError("invalid_grant", "JWT $assertion failed validation"))
      stubApi(apiOk())
      val refused =
        assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = { assertion }))) }
      assertEquals("invalid_grant", refused.code)
      assertEquals("JWT [redacted] failed validation", refused.description)
      assertEquals(1, exchangeCount())
      errors += refused

      // The same body on a 503, until the retries run out. The description of the last failure is kept.
      api.resetAll()
      stubTokenEndpoint(oauthError("invalid_grant", "JWT $assertion failed validation").withStatus(503))
      stubApi(apiOk())
      val exhausted =
        assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = { assertion }))) }
      assertEquals(RetryConfig.DEFAULT.maxRetries + 1, exchangeCount())
      assertEquals("invalid_grant", exhausted.code)
      assertEquals("JWT [redacted] failed validation", exhausted.description)
      errors += exhausted

      // A token endpoint that repeats the assertion in the error code itself.
      api.resetAll()
      stubTokenEndpoint(oauthError(assertion, "the code above is the token"))
      stubApi(apiOk())
      val echoedCode =
        assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = { assertion }))) }
      assertEquals("[redacted]", echoedCode.code)
      errors += echoedCode
    } finally {
      System.setOut(originalOut)
      System.setErr(originalErr)
    }

    assertEquals(7, errors.size)
    val texts = errors.flatMap { representations(it) } + captured.toString(Charsets.UTF_8)
    for (text in texts) {
      assertFalse(text.contains(assertion), "the assertion leaked into: $text")
      assertFalse(text.contains(accessToken), "the access token leaked into: $text")
    }
  }

  @Test
  fun `WIF-17 the assertion is taken out of a description before the description is cut to its limit`() {
    val assertion = "SECRET-ASSERTION-VALUE"
    // Cut first, the 500 characters would end with the first five characters of the assertion.
    val padding = "x".repeat(495)
    stubTokenEndpoint(oauthError("invalid_grant", padding + assertion))
    stubApi(apiOk())

    val error =
      assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = { assertion }))) }

    assertEquals(padding + "[reda", error.description)
    for (text in representations(error)) {
      assertFalse(text.contains("SECRE"), "the start of the assertion leaked into: $text")
    }
  }

  @Test
  fun `WIF-17 the assertion taken out of an error is the one sent in that attempt`() {
    // Every attempt sends a new assertion, and each response repeats the one it was sent.
    val providerCalls = AtomicInteger()
    val provider = IdentityTokenProvider { "SECRET-ASSERTION-${providerCalls.incrementAndGet()}" }
    stubTokenEndpoint(
      oauthError("temporarily_unavailable", "JWT SECRET-ASSERTION-1 was not read").withStatus(503),
      oauthError("invalid_grant", "JWT SECRET-ASSERTION-2 failed validation")
    )
    stubApi(apiOk())

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = provider))) }

    assertEquals(2, providerCalls.get())
    assertEquals(listOf("SECRET-ASSERTION-1", "SECRET-ASSERTION-2"), exchangeForms().map { it["assertion"] })
    assertEquals("invalid_grant", error.code)
    assertEquals("JWT [redacted] failed validation", error.description)
    for (text in representations(error)) {
      assertFalse(text.contains("SECRET-ASSERTION"), "an assertion leaked into: $text")
    }
  }

  @Test
  fun `WIF-17 the identity token is trimmed before it is sent and the trimmed token is what an error redacts`() {
    // The token endpoint repeats the token it read, which has no whitespace around it.
    stubTokenEndpoint(oauthError("invalid_grant", "not SECRET-ASSERTION"))
    stubApi(apiOk())

    // A provider that reads a file or a response body often returns a final newline.
    val error =
      assertThrows(WorkloadIdentityException::class.java) {
        getThings(client(credentials(provider = { "  SECRET-ASSERTION\r\n" })))
      }

    assertEquals("SECRET-ASSERTION", exchangeForms().single()["assertion"])
    assertEquals("not [redacted]", error.description)
    for (text in representations(error)) {
      assertFalse(text.contains("SECRET-ASSERTION"), "the assertion leaked into: $text")
    }
  }

  @Test
  fun `WIF-17 a token of only whitespace is an empty token and nothing is sent`() {
    stubTokens()
    stubApi(apiOk())
    val providerCalls = AtomicInteger()
    val provider =
      IdentityTokenProvider {
        providerCalls.incrementAndGet()
        " \n\t"
      }

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = provider))) }

    assertEquals(WorkloadIdentityException.PROVIDER_FAILED, error.code)
    assertEquals("The identity token provider returned an empty token.", error.description)
    // An empty token is a provider failure, which is retried by calling the provider again.
    assertEquals(RetryConfig.DEFAULT.maxRetries + 1, providerCalls.get())
    assertEquals(0, exchangeCount())
  }

  @Test
  fun `WIF-17 taking the assertion out of an error code does not change the hint`() {
    // Contrived: the assertion is part of a code the SDK has a hint for. The code that is kept has it taken out, and
    // the hint is still the one for the code the server sent.
    stubTokenEndpoint(oauthError("invalid_grant"))
    stubApi(apiOk())
    val expected = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials())) }
    api.resetAll()
    stubTokenEndpoint(oauthError("invalid_grant"))
    stubApi(apiOk())

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(provider = { "grant" }))) }

    assertEquals("invalid_[redacted]", error.code)
    assertEquals(expected.hint, error.hint)
    assertTrue(error.message.orEmpty().startsWith("invalid_[redacted]: ${expected.hint}"), "unexpected message: ${error.message}")
  }

  /** Every way an error is likely to be printed: message, string form, fields and the full stack trace with causes. */
  private fun representations(error: Throwable): List<String> {
    val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
    val fields =
      when (error) {
        is WorkloadIdentityException -> listOf(error.code.orEmpty(), error.description, error.hint, error.rawBody.orEmpty())
        is WorkOSException -> listOf(error.code.orEmpty(), error.rawBody.orEmpty())
        else -> emptyList()
      }
    return listOf(error.message.orEmpty(), error.toString(), trace) + fields
  }

  @Test
  fun `WIF-18 the exchange request does not follow redirects`() {
    stubTokenEndpoint(
      aResponse().withStatus(307).withHeader("Location", "${elsewhere.runtimeInfo.httpsBaseUrl}$TOKEN_PATH")
    )
    stubApi(apiOk())
    elsewhere.stubFor(any(anyUrl()).willReturn(tokenSuccess("access-from-elsewhere")))

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials())) }

    assertEquals(WorkloadIdentityException.EXCHANGE_FAILED, error.code)
    assertEquals(0, elsewhere.findAll(anyRequestedFor(anyUrl())).size)
    assertEquals(1, exchangeCount())
    assertEquals(0, apiAttempts().size)
  }

  // -------------------------------------------------------------- precedence

  @Test
  fun `WIF-19 the credentials factory accepts no API key and its client never sends a static key`() {
    // The factory has no parameter a key could be passed through, so a key and credentials cannot conflict.
    val parameters = WorkloadIdentity::client.parameters.mapNotNull { it.name }
    assertEquals(listOf("credentials", "clientId", "apiBaseUrl", "httpClient", "retryConfig"), parameters)
    assertEquals(ENV_API_KEY, System.getenv("WORKOS_API_KEY"), "the test JVM must run with WORKOS_API_KEY set")
    stubTokens()
    stubApi(apiOk())

    val workos = client(credentials())
    getThings(workos)

    assertEquals("", workos.apiKey)
    assertEquals("Bearer access-1", apiAttempts().single().getHeader("Authorization"))
    assertNeverSent(ENV_API_KEY)
  }

  @Test
  fun `WIF-20 explicit credentials win over WORKOS_API_KEY and a failing configuration never falls back to it`() {
    assertEquals(ENV_API_KEY, System.getenv("WORKOS_API_KEY"), "the test JVM must run with WORKOS_API_KEY set")

    // (a) Valid credentials: the API sees the access token, never the environment key.
    stubTokens()
    stubApi(apiOk())
    getThings(client(credentials()))
    assertEquals("Bearer access-1", apiAttempts().single().getHeader("Authorization"))
    assertNeverSent(ENV_API_KEY)

    // (b) No client ID: constructing the credentials is an error.
    val missing =
      assertThrows(WorkloadIdentityException::class.java) { credentials(clientId = null) }
    assertEquals(WorkloadIdentityException.INVALID_CONFIGURATION, missing.code)
    assertEquals("clientId is required", missing.description)

    // (c) An exchange that fails: the request fails, and nothing falls back to the environment key.
    api.resetAll()
    stubTokenEndpoint(oauthError("invalid_client"))
    stubApi(apiOk())
    val refused =
      assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials())) }
    assertEquals("invalid_client", refused.code)
    assertEquals(0, apiAttempts().size)
    assertNeverSent(ENV_API_KEY)
  }

  private fun assertNeverSent(secret: String) {
    val leaked = api.findAll(anyRequestedFor(anyUrl()).withHeader("Authorization", containing(secret)))
    assertEquals(0, leaked.size, "a request carried $secret")
    assertTrue(api.findAll(anyRequestedFor(anyUrl())).none { it.bodyAsString.contains(secret) })
  }

  // --------------------------------------------------------------- providers

  @Test
  fun `WIF-21 tokenFile re-reads the file on every exchange`(
    @TempDir directory: Path
  ) {
    val file = directory.resolve("identity-token")
    Files.writeString(file, "assertion-1\n")
    // The stubs pin the order: each assertion is answered with its own access token.
    api.stubFor(
      post(urlPathEqualTo(TOKEN_PATH)).withRequestBody(containing("assertion=assertion-1")).willReturn(tokenSuccess("access-1"))
    )
    api.stubFor(
      post(urlPathEqualTo(TOKEN_PATH)).withRequestBody(containing("assertion=assertion-2")).willReturn(tokenSuccess("access-2"))
    )
    stubApi(apiOk())
    val workos = client(credentials(provider = tokenFile(file.toString())))

    getThings(workos)
    assertEquals(1, apiAttemptsWith("access-1"))

    Files.writeString(file, "  assertion-2\n\n")
    advanceClockTo(300)
    getThings(workos)

    assertEquals(listOf("assertion-1", "assertion-2"), exchangeForms().map { it.getValue("assertion") }.sorted())
    assertEquals(1, apiAttemptsWith("access-2"))
  }

  @Test
  fun `WIF-21 tokenFile fails for a missing or empty file`(
    @TempDir directory: Path
  ) {
    val empty = directory.resolve("empty")
    Files.writeString(empty, " \n")

    assertThrows(IllegalStateException::class.java) { tokenFile(directory.resolve("missing").toString()).getToken(AUDIENCE) }
    assertThrows(IllegalStateException::class.java) { tokenFile(empty.toString()).getToken(AUDIENCE) }
  }

  @Test
  fun `WIF-22 tokenEnv and callback providers supply the assertion`() {
    stubTokens()
    stubApi(apiOk())

    // (a) tokenEnv reads the variable on every call.
    val variables = mutableMapOf("MY_JWT" to "assertion-env")
    val fromEnvironment = tokenEnv("MY_JWT") { variables[it] }
    getThings(client(credentials(provider = fromEnvironment)))
    assertEquals("assertion-env", exchangeForms().single()["assertion"])
    // Whitespace around the value is trimmed, as tokenFile does, and a value of only whitespace is empty.
    variables["MY_JWT"] = "  assertion-env\n"
    assertEquals("assertion-env", fromEnvironment.getToken(AUDIENCE))
    variables["MY_JWT"] = " \n"
    assertThrows(IllegalStateException::class.java) { fromEnvironment.getToken(AUDIENCE) }
    variables.remove("MY_JWT")
    assertThrows(IllegalStateException::class.java) { fromEnvironment.getToken(AUDIENCE) }
    assertThrows(IllegalStateException::class.java) { tokenEnv("WORKOS_WIF_TEST_UNSET_VARIABLE").getToken(AUDIENCE) }

    // (b) A callback is any lambda of the provider type.
    api.resetRequests()
    getThings(client(credentials(provider = { "assertion-cb" })))
    assertEquals("assertion-cb", exchangeForms().single()["assertion"])
  }

  @Test
  fun `WIF-22 no setting defaults from the environment, the client ID is required and the token URL has a default`() {
    stubTokens()
    stubApi(apiOk())
    // The environment holds all three. The SDK reads none of them.
    assertInEnvironment("WORKOS_CLIENT_ID", "client_env")
    assertInEnvironment("WORKOS_WIF_TOKEN_URL", "https://ignored.example.test/oauth2/token")
    assertInEnvironment("WORKOS_WIF_SCOPE", "scope_env")

    // (c) A provider, the mock's token URL and a client ID are passed. The client ID passed is sent, the POST
    // goes to the mock, and the form has no scope field.
    val explicit = credentials(clientId = "client_explicit", environmentId = null)
    assertEquals(tokenUrl(), explicit.tokenUrl)
    assertNull(explicit.scope)
    getThings(client(explicit))
    val form = exchangeForms().single()
    assertEquals("client_explicit", form["client_id"])
    assertFalse(form.containsKey("scope"))

    // (d) Same environment, no client ID passed (left out, or empty): constructing the credentials is an error.
    for (absent in listOf(null, "")) {
      val missing =
        assertThrows(WorkloadIdentityException::class.java) { credentials(clientId = absent, environmentId = null) }
      assertEquals(WorkloadIdentityException.INVALID_CONFIGURATION, missing.code)
      assertEquals("clientId is required", missing.description)
    }
    // The Java builder goes through the public constructor and fails the same way.
    val fromBuilder =
      assertThrows(WorkloadIdentityException::class.java) {
        WorkloadIdentityCredentials
          .builder()
          .identityTokenProvider { "assertion-1" }
          .tokenUrl(tokenUrl())
          .build()
      }
    assertEquals(WorkloadIdentityException.INVALID_CONFIGURATION, fromBuilder.code)
    assertEquals("clientId is required", fromBuilder.description)

    // (e) Same environment, no token URL passed (left out, or empty): the token URL is the token endpoint of
    // WorkOS, and not the URL in the environment.
    for (absent in listOf(null, "")) {
      assertEquals(DEFAULT_TOKEN_URL, credentials(tokenUrl = absent, environmentId = null).tokenUrl)
    }
    // The Java builder with no token URL gives the same default.
    val built =
      WorkloadIdentityCredentials
        .builder()
        .identityTokenProvider { "assertion-1" }
        .clientId(CLIENT_ID)
        .build()
    assertEquals(DEFAULT_TOKEN_URL, built.tokenUrl)
  }

  @Test
  fun `with no token URL the exchange goes to the token endpoint of WorkOS`() {
    // Nothing leaves this machine: the DNS of this client records each host name and resolves none.
    val lookups = CopyOnWriteArrayList<String>()
    val dns =
      object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
          lookups += hostname
          throw UnknownHostException(hostname)
        }
      }
    val credentials =
      credentials(
        tokenUrl = null,
        httpClient =
          OkHttpClient
            .Builder()
            .dns(dns)
            .proxy(Proxy.NO_PROXY)
            .build()
      )

    val error = assertThrows(WorkloadIdentityException::class.java) { credentials.resolve(null) }

    assertEquals(WorkloadIdentityException.EXCHANGE_FAILED, error.code)
    assertEquals(setOf("signin.workos.com"), lookups.toSet())
    assertEquals(0, exchangeCount())
  }

  @Test
  fun `the audience of the client comes from the client ID and goes to the provider on every attempt`() {
    // WorkOS sets the audience of a client to urn:workos:client:<client_id> and refuses a token that has any other
    // audience. The credentials make the value, so the caller does not write it.
    stubTokenEndpoint(aResponse().withStatus(503), tokenSuccess("access-1"))
    stubApi(apiOk())
    val audiences = CopyOnWriteArrayList<String>()
    val provider =
      IdentityTokenProvider { audience ->
        audiences += audience
        "assertion-${audiences.size}"
      }
    val credentials = credentials(provider = provider, clientId = "client_01EXAMPLE")

    getThings(client(credentials))

    assertEquals("urn:workos:client:client_01EXAMPLE", credentials.audience)
    // The first attempt got a 503, so the provider ran two times, each time with the audience.
    assertEquals(List(2) { "urn:workos:client:client_01EXAMPLE" }, audiences.toList())
    assertEquals(listOf("assertion-1", "assertion-2"), exchangeForms().map { it.getValue("assertion") })
    // The audience is for the provider. The exchange form does not carry it.
    assertFalse(exchangeForms().any { it.containsKey("audience") })
  }

  // ------------------------------------------------------------- cancellation

  @Test
  fun `WIF-23 a caller that times out does not cancel the shared exchange for other callers`() {
    hold.arm()
    stubTokenEndpoint(tokenSuccess("access-1").withTransformers(HoldUntilReleased.NAME), tokenSuccess("access-2"))
    stubApi(apiOk())
    val workos = client(credentials())
    val outcomeA = AtomicReference<Throwable>()
    val outcomeB = AtomicReference<Any>()
    val callerA =
      Thread {
        try {
          getThings(workos, RequestOptions(timeoutMillis = 300))
        } catch (e: Throwable) {
          outcomeA.set(e)
        }
      }
    val callerB =
      Thread {
        try {
          outcomeB.set(getThings(workos))
        } catch (e: Throwable) {
          outcomeB.set(e)
        }
      }

    callerA.start()
    callerB.start()
    assertTrue(hold.awaitEntered(), "the exchange never reached the token endpoint")
    // A gives up while the token endpoint is still holding its response.
    callerA.join(TimeUnit.SECONDS.toMillis(10))
    assertFalse(callerA.isAlive)
    awaitParked(listOf(callerB))
    hold.release()
    callerB.join(TimeUnit.SECONDS.toMillis(10))

    val failure = assertInstanceOf(TransportException::class.java, outcomeA.get())
    assertTrue(failure.message.orEmpty().contains("timeout", ignoreCase = true), "A should fail with a timeout: ${failure.message}")
    // OkHttp's own call timeout can fire first and wrap ours, so look down the cause chain for what timed out.
    assertTrue(
      generateSequence<Throwable>(failure) { it.cause }.any { it.message.orEmpty().contains("workload identity credentials") },
      "the failure should say it was waiting for credentials"
    )
    assertEquals("t_1", assertInstanceOf(Map::class.java, outcomeB.get())["id"])
    assertEquals(1, exchangeCount())
    assertEquals(1, apiAttemptsWith("access-1"))
    assertEquals(1, apiAttempts().size)
  }

  @Test
  fun `WIF-23 an interrupted caller does not cancel the shared exchange for other callers`() {
    hold.arm()
    stubTokenEndpoint(tokenSuccess("access-1").withTransformers(HoldUntilReleased.NAME), tokenSuccess("access-2"))
    val credentials = credentials()
    val outcomeA = AtomicReference<Any>()
    val outcomeB = AtomicReference<Any>()
    val callerA =
      Thread {
        try {
          outcomeA.set(credentials.resolve(null))
        } catch (e: Throwable) {
          outcomeA.set(e)
        }
      }
    val callerB =
      Thread {
        try {
          outcomeB.set(credentials.resolve(null).headers["Authorization"])
        } catch (e: Throwable) {
          outcomeB.set(e)
        }
      }

    callerA.start()
    callerB.start()
    assertTrue(hold.awaitEntered(), "the exchange never reached the token endpoint")
    awaitParked(listOf(callerA, callerB))
    callerA.interrupt()
    callerA.join(TimeUnit.SECONDS.toMillis(10))
    assertInstanceOf(InterruptedException::class.java, outcomeA.get())

    hold.release()
    callerB.join(TimeUnit.SECONDS.toMillis(10))

    assertEquals("Bearer access-1", outcomeB.get())
    assertEquals(1, exchangeCount())
  }

  // --------------------------------------------------------------- static key

  @Test
  fun `WIF-24 static API-key clients are unchanged`() {
    stubTokens()
    api.stubFor(get(urlPathEqualTo(API_PATH)).willReturn(apiOk()))
    api.stubFor(get(urlPathEqualTo("/denied")).willReturn(apiStatus(401)))
    val workos =
      WorkOS(
        apiKey = "sk_test_static",
        apiBaseUrl = apiBaseUrl(),
        httpClient = OkHttpClient.Builder().callTimeout(10, TimeUnit.SECONDS).build(),
        retryConfig = RetryConfig.DEFAULT
      )

    getThings(workos)

    val attempt = apiAttempts().single()
    assertEquals("Bearer sk_test_static", attempt.getHeader("Authorization"))
    assertFalse(attempt.containsHeader("x-url-environment-id"))

    assertThrows(UnauthorizedException::class.java) {
      workos.baseClient.request(RequestConfig("GET", "/denied"), Map::class.java)
    }

    val denied = api.findAll(getRequestedFor(urlPathEqualTo("/denied")))
    assertEquals(1, denied.size)
    assertEquals("Bearer sk_test_static", denied.single().getHeader("Authorization"))
    assertEquals(0, exchangeCount())
  }

  // ------------------------------------------- seam details beyond the cases

  @Test
  fun `a per-request API key keeps its precedence on a credentials client and is not recovered`() {
    stubTokens()
    stubApi(apiStatus(401))
    val workos = client(credentials())

    assertThrows(UnauthorizedException::class.java) {
      getThings(workos, RequestOptions(apiKey = "sk_test_override"))
    }

    val attempt = apiAttempts().single()
    assertEquals("Bearer sk_test_override", attempt.getHeader("Authorization"))
    assertFalse(attempt.containsHeader("x-url-environment-id"))
    assertEquals(0, exchangeCount())
  }

  @Test
  fun `the credential headers replace an Authorization header passed as an additional header`() {
    stubTokens()
    stubApi(apiOk())

    getThings(client(credentials()), RequestOptions(additionalHeaders = mapOf("Authorization" to "Bearer from-a-header")))

    assertEquals("Bearer access-1", apiAttempts().single().getHeader("Authorization"))
  }

  @Test
  fun `the Java builder produces the same credentials as the constructor`() {
    stubTokens()
    stubApi(apiOk())
    val credentials =
      WorkloadIdentityCredentials
        .builder()
        .identityTokenProvider { "assertion-builder" }
        .clientId(CLIENT_ID)
        .tokenUrl(tokenUrl())
        .environmentId(ENVIRONMENT_ID)
        .resource("https://resource.example.com")
        .scope("organizations:read")
        .httpClient(trustingTheMock().build())
        .build()

    getThings(client(credentials))

    val form = exchangeForms().single()
    assertEquals("assertion-builder", form["assertion"])
    assertEquals("https://resource.example.com", form["resource"])
    assertEquals("organizations:read", form["scope"])
    val unset = assertThrows(WorkloadIdentityException::class.java) { WorkloadIdentityCredentials.builder().build() }
    assertEquals(WorkloadIdentityException.INVALID_CONFIGURATION, unset.code)
  }

  // -------------------------------------------------------- token URL scheme

  /**
   * Constructs through the public constructor and through the Java builder, the second time with an `httpClient`.
   * Neither has a setting that relaxes the rule. Returns the two errors.
   */
  private fun assertTokenUrlRejected(
    tokenUrl: String,
    description: String = "tokenUrl must be an absolute https URL"
  ): List<WorkloadIdentityException> {
    val providerCalls = AtomicInteger()
    val provider = IdentityTokenProvider { "assertion-${providerCalls.incrementAndGet()}" }
    val constructions: List<() -> WorkloadIdentityCredentials> =
      listOf(
        { WorkloadIdentityCredentials(identityTokenProvider = provider, clientId = CLIENT_ID, tokenUrl = tokenUrl) },
        {
          WorkloadIdentityCredentials
            .builder()
            .identityTokenProvider(provider)
            .clientId(CLIENT_ID)
            .tokenUrl(tokenUrl)
            .httpClient(trustingTheMock().build())
            .build()
        }
      )
    val errors =
      constructions.map { construct ->
        val error = assertThrows(WorkloadIdentityException::class.java, { construct() }, "accepted <$tokenUrl>")
        assertEquals(WorkloadIdentityException.INVALID_CONFIGURATION, error.code, "<$tokenUrl>")
        assertEquals(description, error.description, "<$tokenUrl>")
        error
      }
    assertEquals(0, providerCalls.get(), "<$tokenUrl>")
    return errors
  }

  @Test
  fun `an http token URL is rejected with no exception for localhost or a loopback address`() {
    stubTokens()

    listOf(
      "http://example.com/oauth2/token",
      "http://localhost:8080/oauth2/token",
      "http://127.0.0.1/oauth2/token",
      "http://[::1]/oauth2/token",
      "HTTP://example.com/oauth2/token",
      // The mock's own http port, where the token endpoint would answer.
      "http://localhost:${api.port}$TOKEN_PATH",
      "http://127.0.0.1:${api.port}$TOKEN_PATH"
    ).forEach { assertTokenUrlRejected(it) }

    // Rejected when the credentials are constructed: nothing was sent.
    assertEquals(0, api.findAll(anyRequestedFor(anyUrl())).size)
  }

  @Test
  fun `a token URL of only whitespace is rejected and the default does not replace it`() {
    // Only null and an empty string count as not set. A value of only whitespace is a value that the caller set,
    // such as a template that gave no URL.
    listOf(" ", "  ", "\t", " \n").forEach { assertTokenUrlRejected(it) }
  }

  @Test
  fun `a token URL with no host or no scheme or another scheme is rejected`() {
    listOf(
      // No host.
      "https://",
      "https:///oauth2/token",
      "https://:443/oauth2/token",
      "https://?audience=workos",
      // Not absolute. OkHttp reads a URL the way a browser does and would find a host in each of these.
      "https:/example.com/oauth2/token",
      "https:example.com/oauth2/token",
      "https:\\\\example.com\\oauth2\\token",
      " https://example.com/oauth2/token",
      // No scheme.
      "example.com/oauth2/token",
      "localhost:8080/oauth2/token",
      "//example.com/oauth2/token",
      "/oauth2/token",
      // Another scheme.
      "ftp://example.com/oauth2/token",
      "ws://example.com/oauth2/token",
      "wss://example.com/oauth2/token",
      "file:///oauth2/token"
    ).forEach { assertTokenUrlRejected(it) }
  }

  @Test
  fun `a token URL that carries a user name or a password is rejected and the error does not repeat it`() {
    stubTokens()

    listOf(
      "https://deploy-user@example.com/oauth2/token",
      "https://deploy-user:s3cr3t-pass@example.com/oauth2/token",
      "https://:s3cr3t-pass@example.com/oauth2/token",
      // Percent-encoded, and with the scheme in upper case.
      "https://deploy%2Duser:s3cr3t%2Dpass@example.com/oauth2/token",
      "HTTPS://deploy-user:s3cr3t-pass@example.com/oauth2/token",
      // The mock's own https port, where the token endpoint would answer.
      "https://deploy-user:s3cr3t-pass@localhost:${api.httpsPort}$TOKEN_PATH"
    ).forEach { tokenUrl ->
      val errors = assertTokenUrlRejected(tokenUrl, "tokenUrl must not contain a user name or password")
      for (text in errors.flatMap { representations(it) }) {
        assertFalse(text.contains("deploy"), "the user name of <$tokenUrl> leaked into: $text")
        assertFalse(text.contains("s3cr3t"), "the password of <$tokenUrl> leaked into: $text")
      }
    }

    // Rejected when the credentials are constructed: nothing was sent.
    assertEquals(0, api.findAll(anyRequestedFor(anyUrl())).size)
  }

  @Test
  fun `a token URL with an empty user name and no password is accepted`() {
    // `https://@host/` carries no credential: there is nothing to refuse and nothing to keep.
    val credentials =
      WorkloadIdentityCredentials(
        identityTokenProvider = { "assertion-1" },
        clientId = CLIENT_ID,
        tokenUrl = "https://@example.com/oauth2/token"
      )

    assertEquals("https://@example.com/oauth2/token", credentials.tokenUrl)
  }

  @Test
  fun `the https scheme of the token URL is accepted in any letter case and the exchange is sent over https`() {
    stubTokens()
    stubApi(apiOk())

    for (scheme in listOf("HTTPS", "hTtPs")) {
      api.resetRequests()
      val tokenUrl = tokenUrl().replaceFirst("https", scheme)
      val credentials =
        WorkloadIdentityCredentials
          .builder()
          .identityTokenProvider { "assertion-1" }
          .clientId(CLIENT_ID)
          .tokenUrl(tokenUrl)
          .httpClient(trustingTheMock().build())
          .build()

      getThings(client(credentials))

      assertEquals(tokenUrl, credentials.tokenUrl)
      assertEquals("https", exchanges().single().scheme)
      assertEquals(1, apiAttempts().size)
    }
  }

  @Test
  fun `without the httpClient setting the exchange does not trust a certificate that the JVM does not trust`() {
    stubTokens()
    stubApi(apiOk())

    val error =
      assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(httpClient = null))) }

    assertEquals(WorkloadIdentityException.EXCHANGE_FAILED, error.code)
    assertInstanceOf(SSLHandshakeException::class.java, error.cause)
    assertEquals(0, exchangeCount())
    assertEquals(0, apiAttempts().size)
  }

  // ------------------------------------------------------ httpClient setting

  @Test
  fun `the exchange uses the connection settings of the httpClient setting`() {
    stubTokens()
    stubApi(apiOk())
    // Only this client's DNS can resolve the token endpoint's host name, so
    // the exchange succeeds only if it is made with this client's settings.
    val host = CUSTOM_DNS_HOST
    val lookups = CopyOnWriteArrayList<String>()
    val dns = resolvingToTheMock(host, lookups)
    val credentials =
      WorkloadIdentityCredentials
        .builder()
        .identityTokenProvider { "assertion-1" }
        .clientId(CLIENT_ID)
        .tokenUrl("https://$host:${api.httpsPort}$TOKEN_PATH")
        .environmentId(ENVIRONMENT_ID)
        .httpClient(
          trustingTheMock()
            .dns(dns)
            .proxy(Proxy.NO_PROXY)
            .build()
        ).build()

    getThings(client(credentials))

    assertEquals(listOf(host), lookups.toList())
    assertEquals("assertion-1", exchangeForms().single()["assertion"])
    assertEquals(1, apiAttemptsWith("access-1"))
  }

  @Test
  fun `the client that trusts the certificate of the mock still checks the host name`() {
    stubTokens()
    stubApi(apiOk())
    // The mock answers for this host name, but its certificate does not name it.
    val host = "not-in-the-certificate.invalid"
    val lookups = CopyOnWriteArrayList<String>()
    val httpClient =
      trustingTheMock()
        .dns(resolvingToTheMock(host, lookups))
        .proxy(Proxy.NO_PROXY)
        .build()
    val workos =
      client(credentials(tokenUrl = "https://$host:${api.httpsPort}$TOKEN_PATH", httpClient = httpClient))

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(workos) }

    assertEquals(WorkloadIdentityException.EXCHANGE_FAILED, error.code)
    assertInstanceOf(SSLPeerUnverifiedException::class.java, error.cause)
    assertTrue(lookups.contains(host))
    assertEquals(0, exchangeCount())
    assertEquals(0, apiAttempts().size)
  }

  /** A DNS that resolves [host] to the loopback address, where the mocks listen, and records every name it is asked. */
  private fun resolvingToTheMock(
    host: String,
    lookups: MutableList<String>
  ): Dns =
    object : Dns {
      override fun lookup(hostname: String): List<InetAddress> {
        lookups += hostname
        return if (hostname == host) listOf(InetAddress.getLoopbackAddress()) else Dns.SYSTEM.lookup(hostname)
      }
    }

  @Test
  fun `the exchange does not run the interceptors or event listener or authenticator or cookie jar of the httpClient setting`() {
    stubTokenEndpoint(
      aResponse().withStatus(401).withHeader("Content-Type", "application/json").withBody("""{"error": "invalid_client"}""")
    )
    stubApi(apiOk())
    val ran = CopyOnWriteArrayList<String>()
    val eventListener =
      object : EventListener() {
        override fun callStart(call: Call) {
          ran += "event listener"
        }
      }
    val cookieJar =
      object : CookieJar {
        override fun loadForRequest(url: HttpUrl): List<Cookie> {
          ran += "cookie jar"
          return listOf(
            Cookie
              .Builder()
              .name("session")
              .value("from-cookie-jar")
              .domain(url.host)
              .build()
          )
        }

        override fun saveFromResponse(
          url: HttpUrl,
          cookies: List<Cookie>
        ) {
          ran += "cookie jar"
        }
      }
    val httpClient =
      trustingTheMock()
        .eventListener(eventListener)
        .cookieJar(cookieJar)
        .addInterceptor { chain ->
          ran += "interceptor"
          chain.proceed(
            chain
              .request()
              .newBuilder()
              .header("Authorization", "Bearer sk_from_interceptor")
              .build()
          )
        }.addNetworkInterceptor { chain ->
          ran += "network interceptor"
          chain.proceed(chain.request())
        }.authenticator { _, response ->
          ran += "authenticator"
          if (response.request.header("Authorization") != null) {
            null
          } else {
            response.request
              .newBuilder()
              .header("Authorization", "Bearer sk_from_authenticator")
              .build()
          }
        }.build()

    val error =
      assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials(httpClient = httpClient))) }

    assertEquals("invalid_client", error.code)
    assertEquals(emptyList<String>(), ran.toList())
    val exchange = exchanges().single()
    assertFalse(exchange.containsHeader("Authorization"))
    assertFalse(exchange.containsHeader("Cookie"))
    assertEquals(0, apiAttempts().size)
  }

  @Test
  fun `the exchange keeps its own redirect and retry rules with the httpClient setting`() {
    // An OkHttpClient follows redirects by default, and silently resends a request
    // when the pooled connection it used fails. The exchange must do neither,
    // whichever client it is given. The first exchange leaves a connection in
    // the pool, so the reset hits a connection that has already served a call:
    // the case OkHttp resends on every machine. The numeric address keeps the
    // number of routes at one.
    stubTokenEndpoint(
      tokenSuccess("access-1"),
      aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER),
      aResponse().withStatus(307).withHeader("Location", "${elsewhere.runtimeInfo.httpsBaseUrl}$TOKEN_PATH")
    )
    stubApi(apiOk())
    elsewhere.stubFor(any(anyUrl()).willReturn(tokenSuccess("access-from-elsewhere")))
    val providerCalls = AtomicInteger()
    val workos =
      client(
        credentials(
          provider = { "assertion-${providerCalls.incrementAndGet()}" },
          tokenUrl = "https://127.0.0.1:${api.httpsPort}$TOKEN_PATH",
          httpClient = trustingTheMock().build()
        )
      )
    getThings(workos)
    advanceClockTo(300)

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(workos) }

    assertEquals(WorkloadIdentityException.EXCHANGE_FAILED, error.code)
    assertEquals(3, providerCalls.get())
    assertEquals(0, elsewhere.findAll(anyRequestedFor(anyUrl())).size)
    assertEquals(1, apiAttempts().size)
  }

  @Test
  fun `an exchange that outlives its deadline fails every waiter and the next request starts a fresh exchange`() {
    stubTokens()
    stubApi(apiOk())
    val providerCalls = AtomicInteger()
    val interrupted = CountDownLatch(1)
    val provider =
      IdentityTokenProvider {
        if (providerCalls.incrementAndGet() == 1) {
          // The first call never returns by itself; only the deadline's interrupt ends it.
          try {
            Thread.sleep(TimeUnit.SECONDS.toMillis(30))
          } catch (e: InterruptedException) {
            interrupted.countDown()
            throw e
          }
        }
        "assertion-1"
      }
    // Long enough that the second, healthy exchange is never near it on a slow machine.
    val workos = client(credentials(provider = provider, exchangeDeadlineMillis = 1_500))

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(workos) }

    assertEquals(WorkloadIdentityException.EXCHANGE_FAILED, error.code)
    assertTrue(error.description.contains("did not finish"), "unexpected description: ${error.description}")
    assertTrue(interrupted.await(5, TimeUnit.SECONDS), "the stuck exchange was not interrupted")
    assertEquals(0, exchangeCount())

    // Nothing is left behind: the next request runs its own exchange and succeeds.
    getThings(workos)

    assertEquals(2, providerCalls.get())
    assertEquals(1, exchangeCount())
    assertEquals(1, apiAttemptsWith("access-1"))
  }

  @Test
  fun `the default client gives a call the deadline of an exchange and then the time of a request`() {
    // OkHttp's call timeout includes the wait for a token exchange. With a call timeout equal to the deadline
    // of an exchange (both were 30 seconds), a caller that starts an exchange stops a moment before the exchange
    // fails, and gets a timeout in place of the error of the exchange.
    val requestTimeoutMillis = WorkOS(apiKey = "sk_test_example").httpClient.callTimeoutMillis
    val workos = WorkloadIdentity.client(credentials())

    assertEquals(30_000, requestTimeoutMillis)
    assertEquals(30_000 + requestTimeoutMillis, workos.httpClient.callTimeoutMillis)
    // A client that the caller passes keeps its own call timeout.
    assertEquals(10_000, client(credentials()).httpClient.callTimeoutMillis)
  }

  @Test
  fun `a caller with a short limit stops at its own limit when the exchange is near its deadline`() {
    stubTokens()
    stubApi(apiOk())
    val providerCalls = AtomicInteger()
    // Every call hangs; only the deadline's interrupt ends it.
    val provider =
      IdentityTokenProvider {
        providerCalls.incrementAndGet()
        Thread.sleep(TimeUnit.SECONDS.toMillis(30))
        "assertion-1"
      }
    // The exchange has less than one second in all, so every caller joins it near its deadline.
    val credentials = credentials(provider = provider, exchangeDeadlineMillis = 800)
    val outcomeA = AtomicReference<Any>()
    val callerA =
      Thread {
        try {
          outcomeA.set(credentials.resolve(null))
        } catch (e: Throwable) {
          outcomeA.set(e)
        }
      }
    callerA.start()
    awaitParked(listOf(callerA))

    // B joins the exchange with a limit of 50 ms. It must stop then, not when the exchange does.
    val startedAt = System.nanoTime()
    assertThrows(TimeoutException::class.java) { credentials.resolve(50) }
    val waitedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)

    assertTrue(waitedMillis < 400, "B waited $waitedMillis ms with a limit of 50 ms")
    // B did not cancel the shared exchange: A waits to its deadline and gets its error.
    callerA.join(TimeUnit.SECONDS.toMillis(10))
    val failure = assertInstanceOf(WorkloadIdentityException::class.java, outcomeA.get())
    assertEquals(WorkloadIdentityException.EXCHANGE_FAILED, failure.code)
    assertTrue(failure.description.contains("did not finish within 800 ms"), "unexpected description: ${failure.description}")
    assertEquals(1, providerCalls.get())
  }

  /** Credentials that give a token at once and record the limit of each wait that a caller asked for. */
  private fun recordingCredentials(limits: MutableList<Long?>): Credentials =
    object : Credentials {
      override fun resolve(timeoutMillis: Long?): CredentialSnapshot {
        limits += timeoutMillis
        return CredentialSnapshot(mapOf("Authorization" to "Bearer access-1"), generation = 1, recoverable = true)
      }

      override fun invalidate(generation: Long) = Unit
    }

  @Test
  fun `the wait for credentials ends at the earlier limit of the call, its timeout or its deadline`() {
    // A call can have a timeout and a deadline, and OkHttp cancels it at the earlier one. OkHttp cannot wake a
    // caller that waits for an exchange, so the wait must have the same limit.
    stubApi(apiOk())
    val limits = CopyOnWriteArrayList<Long?>()
    val http = OkHttpClient.Builder().addInterceptor(CredentialsInterceptor(recordingCredentials(limits)))

    fun limitOf(
      callTimeoutMillis: Long,
      deadlineMillis: Long?
    ): Long? {
      limits.clear()
      val call =
        http
          .callTimeout(callTimeoutMillis, TimeUnit.MILLISECONDS)
          .build()
          .newCall(Request.Builder().url(apiBaseUrl() + API_PATH).build())
      if (deadlineMillis != null) {
        call.timeout().deadlineNanoTime(System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(deadlineMillis))
      }
      call.execute().close()
      return limits.single()
    }

    // The deadline is earlier than the timeout.
    assertTrue(limitOf(callTimeoutMillis = 30_000, deadlineMillis = 2_000)!! in 1..2_000)
    // There is a deadline and no timeout.
    assertTrue(limitOf(callTimeoutMillis = 0, deadlineMillis = 2_000)!! in 1..2_000)
    // The timeout is earlier than the deadline.
    assertTrue(limitOf(callTimeoutMillis = 2_000, deadlineMillis = 30_000)!! in 1..2_000)
    // A call with no timeout and no deadline has no limit.
    assertNull(limitOf(callTimeoutMillis = 0, deadlineMillis = null))
  }

  @Test
  fun `a retry attempt waits for credentials only for what is left of the timeout of the request`() {
    // BaseClient gives all the attempts of one request the same deadline. The call timeout starts again on
    // each attempt, so on a retry the deadline is the earlier limit.
    stubApi(apiStatus(503), apiOk())
    val limits = CopyOnWriteArrayList<Long?>()
    val retryOnce = RetryConfig(maxRetries = 1, baseDelayMs = 400, jitter = 0.0)
    val workos = client(recordingCredentials(limits), retryConfig = retryOnce)

    getThings(workos, RequestOptions(timeoutMillis = 5_000))

    assertEquals(2, limits.size)
    // The retry starts 400 ms after the first attempt at the earliest, and its wait must end with the request.
    assertTrue(limits[1]!! <= 4_600, "the retry got ${limits[1]} ms of a 5000 ms request that had used 400 ms")
  }

  @Test
  fun `a 429 or 5xx is retried even when its body is an OAuth error and the code surfaces when retries run out`() {
    stubTokenEndpoint(
      aResponse()
        .withStatus(503)
        .withHeader("Content-Type", "application/json")
        .withBody("""{"error": "temporarily_unavailable", "error_description": "try again later"}""")
    )
    stubApi(apiOk())

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials())) }

    assertEquals(RetryConfig.DEFAULT.maxRetries + 1, exchangeCount())
    assertEquals("temporarily_unavailable", error.code)
    assertEquals("try again later", error.description)
    assertEquals(503, error.status)
    // The server's 503 has a hint of its own, not the general one.
    assertEquals(
      "The token endpoint could not reach a service it depends on. The request itself was not at fault, and " +
        "each retry sent a new identity token. Try again later.",
      error.hint
    )
  }

  @Test
  fun `a response that is not a token response is an invalid_response error and is not retried`() {
    val unreadable =
      listOf(
        aResponse().withStatus(200).withBody("<html>not json</html>"),
        aResponse().withStatus(200).withBody("""["access_token"]"""),
        aResponse().withStatus(200).withBody("""{"token_type": "Bearer", "expires_in": 300}"""),
        aResponse().withStatus(200).withBody("""{"access_token": "", "expires_in": 300}"""),
        aResponse().withStatus(404).withBody("not found"),
        aResponse().withStatus(400).withBody("""{"message": "no error field"}""")
      )
    for (response in unreadable) {
      api.resetAll()
      stubTokenEndpoint(response)
      stubApi(apiOk())

      val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials())) }

      assertEquals(WorkloadIdentityException.INVALID_RESPONSE, error.code)
      assertEquals(1, exchangeCount())
      assertEquals(0, apiAttempts().size)
    }
  }

  @Test
  fun `an expires_in that is not a positive number is treated as 300 seconds`() {
    for (expiresIn in listOf(""""soon"""", "0", "-5", "null")) {
      api.resetAll()
      clock.set(0)
      stubTokenEndpoint(
        aResponse().withStatus(200).withBody("""{"access_token": "access-1", "expires_in": $expiresIn}"""),
        tokenSuccess("access-2")
      )
      stubApi(apiOk())
      val workos = client(credentials())

      getThings(workos)
      advanceClockTo(239)
      getThings(workos)
      assertEquals(1, exchangeCount(), "expires_in $expiresIn")

      advanceClockTo(241)
      getThings(workos)
      assertEquals(2, exchangeCount(), "expires_in $expiresIn")
    }
  }

  @Test
  fun `the description from the token endpoint is cut to 500 characters`() {
    stubTokenEndpoint(oauthError("invalid_grant", "d".repeat(900)))
    stubApi(apiOk())

    val error = assertThrows(WorkloadIdentityException::class.java) { getThings(client(credentials())) }

    assertEquals("d".repeat(500), error.description)
    assertEquals("invalid_grant: ${error.hint} ${"d".repeat(500)}", error.message)
  }

  /** Holds a response inside WireMock until the test releases it, so an exchange stays in flight on demand. */
  class HoldUntilReleased : ResponseTransformerV2 {
    @Volatile
    private var gate = CountDownLatch(0)

    @Volatile
    private var entered = CountDownLatch(0)

    /** Make the next response that uses this transformer wait for [release]. */
    fun arm() {
      gate = CountDownLatch(1)
      entered = CountDownLatch(1)
    }

    fun release() {
      gate.countDown()
    }

    /** Wait until a held response has reached the server. */
    fun awaitEntered(): Boolean = entered.await(10, TimeUnit.SECONDS)

    override fun getName(): String = NAME

    override fun applyGlobally(): Boolean = false

    override fun transform(
      response: Response,
      serveEvent: ServeEvent
    ): Response {
      entered.countDown()
      gate.await(30, TimeUnit.SECONDS)
      return response
    }

    companion object {
      const val NAME = "hold-until-released"
    }
  }

  companion object {
    private const val CLIENT_ID = "client_wif_test"

    /** The audience of the client: what the credentials pass to the provider. */
    private const val AUDIENCE = "urn:workos:client:$CLIENT_ID"

    /** The token URL of credentials that set none. */
    private const val DEFAULT_TOKEN_URL = "https://signin.workos.com/oauth2/token"
    private const val ENVIRONMENT_ID = "environment_wif_test"
    private const val TOKEN_PATH = "/oauth2/token"
    private const val API_PATH = "/things"

    /** Set on the test JVM by the Gradle test task. */
    private const val ENV_API_KEY = "sk_test_env"

    /** A host name that only a DNS supplied by a test resolves. The mocks' certificate names it. */
    private const val CUSTOM_DNS_HOST = "token-endpoint.invalid"

    /** Protects a keystore that holds only the throwaway key below. */
    private const val MOCK_KEYSTORE_PASSWORD = "mock-keystore"

    private val hold = HoldUntilReleased()

    /**
     * The key and certificate the mocks serve https with, made for this test run by the JDK's own `keytool` and
     * deleted when the JVM exits. The certificate names every host the tests reach a mock by: `localhost`,
     * `127.0.0.1` and [CUSTOM_DNS_HOST]. WireMock's built-in certificate names none of them, and a client could
     * only accept it with the host name check switched off.
     */
    private val mockKeyStore: Path =
      run {
        val directory = Files.createTempDirectory("workos-wif-mock")
        val keyStore = directory.resolve("mock.p12")
        keyStore.toFile().deleteOnExit()
        directory.toFile().deleteOnExit()
        val keytool =
          ProcessBuilder(
            Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
            "-genkeypair",
            "-alias",
            "mock",
            "-keyalg",
            "RSA",
            "-keysize",
            "2048",
            "-validity",
            "7",
            "-dname",
            "CN=workos-kotlin test mock",
            "-ext",
            "SAN=DNS:localhost,IP:127.0.0.1,DNS:$CUSTOM_DNS_HOST",
            "-storetype",
            "PKCS12",
            "-keystore",
            keyStore.toString(),
            "-storepass",
            MOCK_KEYSTORE_PASSWORD,
            "-keypass",
            MOCK_KEYSTORE_PASSWORD
          ).redirectErrorStream(true).start()
        val output = keytool.inputStream.bufferedReader().readText()
        check(keytool.waitFor() == 0) { "keytool could not make the mocks' certificate: $output" }
        keyStore
      }

    /**
     * Each mock listens on an http port and an https port, and serves https with [mockKeyStore]. HTTP/2 is off, so
     * every exchange is HTTP/1.1 over TLS, the protocol the connection-failure tests are written for.
     */
    private fun mockOptions(): WireMockConfiguration =
      wireMockConfig()
        .dynamicPort()
        .dynamicHttpsPort()
        .http2TlsDisabled(true)
        .keystorePath(mockKeyStore.toString())
        .keystoreType("PKCS12")
        .keystorePassword(MOCK_KEYSTORE_PASSWORD)
        .keyManagerPassword(MOCK_KEYSTORE_PASSWORD)

    /** Trusts the certificate the mocks present over https, and no other. */
    private val mockTrustManager: X509TrustManager =
      run {
        val served =
          mockOptions()
            .httpsSettings()
            .keyStore()
            .loadStore()
        val trusted = KeyStore.getInstance(KeyStore.getDefaultType())
        trusted.load(null, null)
        served.aliases().toList().forEach { alias -> trusted.setCertificateEntry(alias, served.getCertificate(alias)) }
        TrustManagerFactory
          .getInstance(TrustManagerFactory.getDefaultAlgorithm())
          .apply { init(trusted) }
          .trustManagers
          .filterIsInstance<X509TrustManager>()
          .single()
      }

    private val mockSocketFactory: SSLSocketFactory =
      SSLContext
        .getInstance("TLS")
        .apply { init(null, arrayOf(mockTrustManager), null) }
        .socketFactory

    /** The token endpoint (over https) and the WorkOS API (over http). */
    @RegisterExtension
    @JvmField
    val api: WireMockExtension =
      WireMockExtension
        .newInstance()
        .options(mockOptions().extensions(hold))
        .build()

    /** A second server that must never be contacted: the target of the token endpoint's redirect. */
    @RegisterExtension
    @JvmField
    val elsewhere: WireMockExtension =
      WireMockExtension
        .newInstance()
        .options(mockOptions())
        .build()
  }
}
