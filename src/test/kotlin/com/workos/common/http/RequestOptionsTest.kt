// @oagen-ignore-file
package com.workos.common.http

import com.github.tomakehurst.wiremock.client.WireMock
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig
import com.github.tomakehurst.wiremock.junit5.WireMockExtension
import com.github.tomakehurst.wiremock.stubbing.Scenario
import com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED
import com.workos.WorkOS
import com.workos.common.exceptions.RateLimitException
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.concurrent.TimeUnit

class RequestOptionsTest {
  data class Thing(
    val id: String
  )

  @Test
  fun `additional headers reach the wire`() {
    wireMockRule.stubFor(
      post(urlPathEqualTo("/things"))
        .withHeader("X-Trace-Id", equalTo("abc-123"))
        .willReturn(aResponse().withStatus(200).withBody("{\"id\": \"t_1\"}"))
    )
    val workos = buildClient()
    val options = RequestOptions.builder().header("X-Trace-Id", "abc-123").build()
    val result =
      workos.baseClient.request(
        RequestConfig("POST", "/things", body = mapOf("name" to "thing"), requestOptions = options),
        Thing::class.java
      )
    assertEquals("t_1", result.id)
  }

  @Test
  fun `Kotlin named-argument constructor remains callable`() {
    val options =
      RequestOptions(
        idempotencyKey = "constructor-key",
        maxRetries = 0,
        additionalHeaders = mapOf("X-Trace-Id" to "from-constructor")
      )

    assertEquals("constructor-key", options.idempotencyKey)
    assertEquals(0, options.maxRetries)
    assertEquals("from-constructor", options.additionalHeaders["X-Trace-Id"])
  }

  @Test
  fun `idempotencyKey override is honored`() {
    wireMockRule.stubFor(
      post(urlPathEqualTo("/things"))
        .willReturn(aResponse().withStatus(200).withBody("{\"id\": \"t_2\"}"))
    )
    val workos = buildClient(retryConfig = RetryConfig(maxRetries = 1))
    val options = RequestOptions.builder().idempotencyKey("my-key").build()
    workos.baseClient.request(
      RequestConfig("POST", "/things", body = mapOf("name" to "thing"), requestOptions = options),
      Thing::class.java
    )
    wireMockRule.verify(
      postRequestedFor(urlPathEqualTo("/things")).withHeader("Idempotency-Key", equalTo("my-key"))
    )
  }

  @Test
  fun `per-request apiKey override goes into Authorization header`() {
    wireMockRule.stubFor(
      post(urlPathEqualTo("/things"))
        .withHeader("Authorization", equalTo("Bearer sk_override"))
        .willReturn(aResponse().withStatus(200).withBody("{\"id\": \"t_3\"}"))
    )
    val workos = buildClient()
    val options = RequestOptions.builder().apiKey("sk_override").build()
    val result =
      workos.baseClient.request(
        RequestConfig("POST", "/things", body = emptyMap<String, Any>(), requestOptions = options),
        Thing::class.java
      )
    assertEquals("t_3", result.id)
  }

  @Test
  fun `baseUrl override redirects the request`() {
    // Stub on a different path — if baseUrl override works, WireMock is still the same host but the host comes from options
    wireMockRule.stubFor(
      post(urlPathEqualTo("/things"))
        .willReturn(aResponse().withStatus(200).withBody("{\"id\": \"t_4\"}"))
    )
    val workos = buildClient(apiBaseUrl = "http://localhost:1/not-real")
    val options = RequestOptions.builder().baseUrl(wireMockRule.baseUrl()).build()
    val result =
      workos.baseClient.request(
        RequestConfig("POST", "/things", body = emptyMap<String, Any>(), requestOptions = options),
        Thing::class.java
      )
    assertEquals("t_4", result.id)
  }

  @Test
  fun `auto-generated idempotency keys are distinct per request and stable across retries`() {
    val scenario = "retry first request"
    wireMockRule.stubFor(
      post(urlPathEqualTo("/things"))
        .inScenario(scenario)
        .whenScenarioStateIs(Scenario.STARTED)
        .willReturn(aResponse().withStatus(503))
        .willSetStateTo("available")
    )
    wireMockRule.stubFor(
      post(urlPathEqualTo("/things"))
        .inScenario(scenario)
        .whenScenarioStateIs("available")
        .willReturn(aResponse().withStatus(200).withBody("{\"id\": \"t_5\"}"))
    )
    val workos = buildClient(retryConfig = RetryConfig(maxRetries = 2, baseDelayMs = 1, maxDelayMs = 1, jitter = 0.0))
    val config = RequestConfig("POST", "/things", body = mapOf("name" to "thing"))
    val requestPattern = postRequestedFor(urlPathEqualTo("/things"))

    workos.baseClient.request(config, Thing::class.java)
    val firstKeys = wireMockRule.findAll(requestPattern).map { it.getHeader("Idempotency-Key") }
    assertEquals(2, firstKeys.size)
    val firstKey = firstKeys.first()
    assertEquals(firstKey, firstKeys.last())
    wireMockRule.verify(2, requestPattern.withHeader("Idempotency-Key", WireMock.matching(".+")))

    wireMockRule.resetRequests()
    workos.baseClient.request(config, Thing::class.java)
    val secondKey = wireMockRule.findAll(requestPattern).single().getHeader("Idempotency-Key")
    wireMockRule.verify(1, requestPattern.withHeader("Idempotency-Key", WireMock.matching(".+")))
    assertNotEquals(firstKey, secondKey)
  }

  @Test
  fun `auto-generated idempotency key is not added when retries are disabled`() {
    wireMockRule.stubFor(
      post(urlPathEqualTo("/things"))
        .willReturn(aResponse().withStatus(200).withBody("{\"id\": \"t_6\"}"))
    )
    val workos = buildClient(retryConfig = RetryConfig.DISABLED)
    workos.baseClient.request(
      RequestConfig("POST", "/things", body = emptyMap<String, Any>()),
      Thing::class.java
    )
    wireMockRule.verify(
      postRequestedFor(urlPathEqualTo("/things")).withoutHeader("Idempotency-Key")
    )
  }

  @Test
  fun `retry after longer than the request timeout preserves the rate limit error`() {
    val error =
      assertThrows(RateLimitException::class.java) {
        requestWithRetryAfter("60")
      }

    assertEquals(60L, error.retryAfterSeconds)
    wireMockRule.verify(1, getRequestedFor(urlPathEqualTo("/things")))
  }

  @Test
  fun `retry after within the request timeout allows a second attempt`() {
    assertEquals("t_7", requestWithRetryAfter("0").id)
    wireMockRule.verify(2, getRequestedFor(urlPathEqualTo("/things")))
  }

  private fun requestWithRetryAfter(retryAfter: String): Thing {
    wireMockRule.stubFor(
      get(urlPathEqualTo("/things"))
        .inScenario("rate limit")
        .whenScenarioStateIs(STARTED)
        .willSetStateTo("retried")
        .willReturn(aResponse().withStatus(429).withHeader("Retry-After", retryAfter))
    )
    wireMockRule.stubFor(
      get(urlPathEqualTo("/things"))
        .inScenario("rate limit")
        .whenScenarioStateIs("retried")
        .willReturn(aResponse().withStatus(200).withBody("{\"id\": \"t_7\"}"))
    )
    val options =
      RequestOptions
        .builder()
        .timeoutMillis(1000)
        .maxRetries(1)
        .build()
    return buildClient().baseClient.request(RequestConfig("GET", "/things", requestOptions = options), Thing::class.java)
  }

  private fun buildClient(
    apiBaseUrl: String = wireMockRule.baseUrl(),
    retryConfig: RetryConfig = RetryConfig.DISABLED
  ): WorkOS =
    WorkOS(
      apiKey = "sk_test_example",
      apiBaseUrl = apiBaseUrl,
      httpClient = OkHttpClient.Builder().callTimeout(5, TimeUnit.SECONDS).build(),
      retryConfig = retryConfig
    )

  companion object {
    @RegisterExtension
    @JvmField
    val wireMockRule: WireMockExtension =
      WireMockExtension
        .newInstance()
        .options(wireMockConfig().dynamicPort())
        .build()
  }
}
