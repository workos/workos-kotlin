// @oagen-ignore-file
package com.workos.session

import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.JWSObject
import com.nimbusds.jose.Payload
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.workos.WorkOS
import com.workos.common.http.RetryConfig
import com.workos.common.json.ObjectMapperFactory
import com.workos.models.AuthenticateResponse
import com.workos.models.AuthenticateResponseImpersonator
import com.workos.test.TestBase
import com.workos.usermanagement.UserManagement
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Date
import java.util.UUID
import java.util.concurrent.TimeUnit

class SessionTest : TestBase() {
  private val cookiePassword = "this-is-at-least-thirty-two-chars!"
  private val mapper = ObjectMapperFactory.create()

  /**
   * Distinct client ID per test so the [Jwks] processor cache keyed on
   * `(baseUrl, clientId)` doesn't smear state across tests that stub a
   * different JWKS body.
   */
  private fun workOSForTest(): WorkOS {
    val clientId = "client_${UUID.randomUUID().toString().replace("-", "").take(10)}"
    val http =
      OkHttpClient
        .Builder()
        .callTimeout(5, TimeUnit.SECONDS)
        .build()
    return WorkOS(
      apiKey = "sk_test_example",
      clientId = clientId,
      apiBaseUrl = wireMockRule.baseUrl(),
      httpClient = http,
      retryConfig = RetryConfig.DISABLED
    )
  }

  private fun clientIdOf(workos: WorkOS): String = workos.clientId!!

  @Test
  fun `authenticate returns NO_SESSION_COOKIE_PROVIDED when cookie is empty`() {
    val workos = workOSForTest()
    val result = workos.session.authenticateWithSessionCookie(null, cookiePassword)
    val failure = result as AuthenticateSessionResult.Failure
    assertEquals(AuthenticateSessionFailureReason.NO_SESSION_COOKIE_PROVIDED, failure.reason)
  }

  @Test
  fun `authenticate returns INVALID_SESSION_COOKIE for a malformed seal`() {
    val workos = workOSForTest()
    val result = workos.session.authenticateWithSessionCookie("not-a-seal", cookiePassword)
    val failure = result as AuthenticateSessionResult.Failure
    assertEquals(AuthenticateSessionFailureReason.INVALID_SESSION_COOKIE, failure.reason)
  }

  @Test
  fun `authenticate returns INVALID_SESSION_COOKIE for malformed base64`() {
    val workos = workOSForTest()
    val result = workos.session.authenticateWithSessionCookie("Fe26.2*1*aa*bb*cc**dd*!!", cookiePassword)
    val failure = result as AuthenticateSessionResult.Failure
    assertEquals(AuthenticateSessionFailureReason.INVALID_SESSION_COOKIE, failure.reason)
  }

  @Test
  fun `refresh returns INVALID_SESSION_COOKIE for malformed base64`() {
    val workos = workOSForTest()
    val helper = workos.session.loadSealedSession("Fe26.2*1*aa*bb*cc**dd*!!", cookiePassword)
    val failure = helper.refresh() as RefreshSessionResult.Failure
    assertEquals(RefreshSessionFailureReason.INVALID_SESSION_COOKIE, failure.reason)
  }

  @Test
  fun `unsealData returns an empty map for malformed base64`() {
    val workos = workOSForTest()
    val out = workos.session.unsealData("Fe26.2*1*aa*bb*cc**dd*!!", cookiePassword)
    assertTrue(out.isEmpty())
  }

  @Test
  fun `authenticate succeeds for a valid session cookie against a real JWKS`() {
    val workos = workOSForTest()
    val rsaKey = RSAKeyGenerator(2048).keyID("k1").keyUse(KeyUse.SIGNATURE).generate()
    stubJwks(clientIdOf(workos), jwksJson(rsaKey))

    val accessToken = signJwt(rsaKey, sessionId = "sess_123", orgId = "org_1")
    val cookieJson =
      mapper.writeValueAsString(
        mapOf(
          "accessToken" to accessToken,
          "refreshToken" to "refresh_1",
          "user" to
            mapOf(
              "object" to "user",
              "id" to "user_1",
              "email" to "u@e.com",
              "first_name" to null,
              "last_name" to null,
              "email_verified" to true,
              "profile_picture_url" to null,
              "external_id" to null,
              "last_sign_in_at" to null,
              "created_at" to "2024-01-01T00:00:00Z",
              "updated_at" to "2024-01-01T00:00:00Z",
              "metadata" to emptyMap<String, Any>()
            )
        )
      )
    val sealed = Iron.seal(cookieJson, cookiePassword)

    val result = workos.session.authenticateWithSessionCookie(sealed, cookiePassword)
    val success = result as AuthenticateSessionResult.Success
    assertEquals("sess_123", success.sessionId)
    assertEquals("org_1", success.organizationId)
    assertEquals(accessToken, success.accessToken)
    assertEquals("user_1", success.user?.id)
    assertTrue(success.authenticated)
  }

  @Test
  fun `authenticate returns INVALID_JWT when JWKS rejects the token`() {
    val workos = workOSForTest()
    val rsaKey = RSAKeyGenerator(2048).keyID("k1").keyUse(KeyUse.SIGNATURE).generate()
    val otherKey = RSAKeyGenerator(2048).keyID("k1").keyUse(KeyUse.SIGNATURE).generate()
    stubJwks(clientIdOf(workos), jwksJson(otherKey))

    val accessToken = signJwt(rsaKey, sessionId = "sess_x", orgId = null)
    val cookieJson =
      mapper.writeValueAsString(
        mapOf("accessToken" to accessToken, "refreshToken" to "r")
      )
    val sealed = Iron.seal(cookieJson, cookiePassword)
    val result = workos.session.authenticateWithSessionCookie(sealed, cookiePassword)
    val failure = result as AuthenticateSessionResult.Failure
    assertEquals(AuthenticateSessionFailureReason.INVALID_JWT, failure.reason)
    assertFalse(failure.authenticated)
  }

  @Test
  fun `authenticate rejects tokens without user access token claims`() {
    listOf(
      mapOf("sub_profile" to "ai_agent"),
      mapOf("sub_type" to "authkit"),
      mapOf("auth_time" to null),
      mapOf("auth_time" to "1700000000"),
      mapOf("sid" to null),
      mapOf("sid" to 123)
    ).forEach { claims ->
      val result = authenticateWithClaims(claims)
      val failure = result as? AuthenticateSessionResult.Failure ?: error("expected failure for $claims")
      assertEquals(AuthenticateSessionFailureReason.INVALID_JWT, failure.reason)
    }
  }

  @Test
  fun `authenticate accepts a user sub_profile`() {
    assertTrue(authenticateWithClaims(mapOf("sub_profile" to "user")) is AuthenticateSessionResult.Success)
  }

  @Test
  fun `authenticate returns INVALID_JWT for a token that has no exp claim`() {
    assertEquals(AuthenticateSessionResult.Failure(AuthenticateSessionFailureReason.INVALID_JWT), authenticateWithExp(null))
  }

  @Test
  fun `authenticate returns INVALID_JWT for a token whose exp claim is null`() {
    assertEquals(AuthenticateSessionResult.Failure(AuthenticateSessionFailureReason.INVALID_JWT), authenticateWithExp("null"))
  }

  @Test
  fun `authenticate accepts a token whose exp claim is a future time`() {
    val result = authenticateWithExp("${System.currentTimeMillis() / 1000 + 60}")
    assertTrue(result is AuthenticateSessionResult.Success, "expected Success, got $result")
  }

  @Test
  fun `authenticate ignores the issuer when none is configured`() {
    val result = authenticateWithIssuers(issuers = null, iss = "https://issuer.example")
    assertTrue(result is AuthenticateSessionResult.Success)
  }

  @Test
  fun `authenticate accepts a token whose iss matches a configured issuer`() {
    val result = authenticateWithIssuers(listOf("https://issuer.example"), iss = "https://issuer.example")
    assertTrue(result is AuthenticateSessionResult.Success)
  }

  @Test
  fun `authenticate returns INVALID_JWT when iss does not match the configured issuer`() {
    val result = authenticateWithIssuers(listOf("https://issuer.example"), iss = "https://other.example")
    val failure = result as AuthenticateSessionResult.Failure
    assertEquals(AuthenticateSessionFailureReason.INVALID_JWT, failure.reason)
  }

  @Test
  fun `authenticate returns INVALID_JWT when iss is absent and an issuer is configured`() {
    val result = authenticateWithIssuers(listOf("https://issuer.example"), iss = null)
    val failure = result as AuthenticateSessionResult.Failure
    assertEquals(AuthenticateSessionFailureReason.INVALID_JWT, failure.reason)
  }

  @Test
  fun `authenticate accepts any issuer in the configured list`() {
    val issuers = listOf("https://api.workos.com", "https://api.workos.com/user_management/client_123")
    assertTrue(authenticateWithIssuers(issuers, iss = issuers[0]) is AuthenticateSessionResult.Success)
    assertTrue(authenticateWithIssuers(issuers, iss = issuers[1]) is AuthenticateSessionResult.Success)
  }

  @Test
  fun `authenticate rejects every token when the issuer list is empty`() {
    val result = authenticateWithIssuers(emptyList(), iss = "https://issuer.example")
    val failure = result as AuthenticateSessionResult.Failure
    assertEquals(AuthenticateSessionFailureReason.INVALID_JWT, failure.reason)
  }

  @Test
  fun `refresh exchanges the token and reseals current user and impersonator`() {
    assertRefreshedIdentity(
      mapOf("impersonator" to mapOf("email" to "new-admin@example.com", "reason" to "New support request"))
    )
  }

  @Test
  fun `refresh clears the old impersonator when omitted from the response`() {
    assertRefreshedIdentity(emptyMap())
  }

  @Test
  fun `refresh clears the old impersonator when null in the response`() {
    assertRefreshedIdentity(mapOf("impersonator" to null))
  }

  private fun assertRefreshedIdentity(impersonatorFields: Map<String, Any?>) {
    val workos = workOSForTest()
    val rsaKey = RSAKeyGenerator(2048).keyID("k1").keyUse(KeyUse.SIGNATURE).generate()
    val newAccessToken = signJwt(rsaKey, sessionId = "sess_new", orgId = "org_new")
    stubJwks(clientIdOf(workos), jwksJson(rsaKey))
    val responseJson =
      mapper.writeValueAsString(
        mapOf(
          "user" to
            mapOf(
              "object" to "user",
              "id" to "user_1",
              "email" to "user@example.com",
              "first_name" to null,
              "last_name" to null,
              "email_verified" to true,
              "profile_picture_url" to null,
              "last_sign_in_at" to null,
              "created_at" to "2024-01-01T00:00:00Z",
              "updated_at" to "2024-01-01T00:00:00Z",
              "external_id" to null,
              "metadata" to emptyMap<String, Any>()
            ),
          "access_token" to newAccessToken,
          "refresh_token" to "refresh_new",
          "organization_id" to "org_new"
        ) + impersonatorFields
      )
    val response = mapper.readValue(responseJson, AuthenticateResponse::class.java)
    wireMockRule.stubFor(
      post(urlPathEqualTo("/user_management/authenticate"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(responseJson)
        )
    )

    val oldCookieJson =
      mapper.writeValueAsString(
        SessionCookieData(
          accessToken = "old.access.token",
          refreshToken = "refresh_old",
          user = response.user.copy(email = "old@example.com", emailVerified = false),
          impersonator = AuthenticateResponseImpersonator("old-admin@example.com", "Old support request")
        )
      )
    val oldSealed = Iron.seal(oldCookieJson, cookiePassword)

    val helper = workos.session.loadSealedSession(oldSealed, cookiePassword)
    val refreshed = helper.refresh(organizationId = "org_new")
    val success = refreshed as RefreshSessionResult.Success
    assertEquals("sess_new", success.sessionId)
    assertEquals("org_new", success.organizationId)
    assertNotNull(success.sealedSession)
    assertEquals(response.user, success.user)
    assertEquals(response.impersonator, success.impersonator)

    val resealed = unsealSessionData(success.sealedSession, cookiePassword, mapper)
    assertEquals(newAccessToken, resealed.accessToken)
    assertEquals("refresh_new", resealed.refreshToken)
    assertEquals(response.user, resealed.user)
    assertEquals(response.impersonator, resealed.impersonator)

    // After refresh, authenticate should see the current identity in the helper's state.
    val reauth = helper.authenticate() as AuthenticateSessionResult.Success
    assertEquals(response.user, reauth.user)
    assertEquals(response.impersonator, reauth.impersonator)
  }

  @Test
  fun `sealData roundtrips through unsealData`() {
    val workos = workOSForTest()
    val sealed = workos.session.sealData(mapOf("a" to 1, "b" to "two"), cookiePassword)
    val out = workos.session.unsealData(sealed, cookiePassword)
    assertEquals(1, out["a"])
    assertEquals("two", out["b"])
  }

  @Test
  fun `unsealData returns an empty map for a bad seal`() {
    val workos = workOSForTest()
    val out = workos.session.unsealData("garbage", cookiePassword)
    assertTrue(out.isEmpty())
  }

  @Test
  fun `sealAuthResponse can be unsealed into SessionCookieData`() {
    val workos = workOSForTest()
    // Build an AuthenticateResponse via Jackson so we don't need to hand-build models.
    val responseJson =
      """
      {
        "user": {
          "object": "user",
          "id": "user_1",
          "email": "u@e.com",
          "first_name": null,
          "last_name": null,
          "email_verified": true,
          "profile_picture_url": null,
          "last_sign_in_at": null,
          "created_at": "2024-01-01T00:00:00Z",
          "updated_at": "2024-01-01T00:00:00Z",
          "external_id": null,
          "metadata": {}
        },
        "access_token": "a.b.c",
        "refresh_token": "r"
      }
      """.trimIndent()
    val response = mapper.readValue(responseJson, com.workos.models.AuthenticateResponse::class.java)
    val sealed = workos.session.sealAuthResponse(response, cookiePassword)
    val plain = workos.session.unsealData(sealed, cookiePassword)
    assertEquals("a.b.c", plain["accessToken"])
    assertEquals("r", plain["refreshToken"])
  }

  @Test
  fun `session accessor is cached on the WorkOS client`() {
    val workos = workOSForTest()
    assertTrue(workos.session === workos.session)
  }

  @Test
  fun `SessionCookie rejects empty passwords`() {
    try {
      SessionCookie(UserManagement(workOSForTest()), "s", "")
      error("expected IllegalArgumentException")
    } catch (e: IllegalArgumentException) {
      assertFalse(e.message.isNullOrEmpty())
    }
  }

  private fun authenticateWithClaims(claims: Map<String, Any?>): AuthenticateSessionResult {
    val workos = workOSForTest()
    val rsaKey = RSAKeyGenerator(2048).keyID("k1").keyUse(KeyUse.SIGNATURE).generate()
    stubJwks(clientIdOf(workos), jwksJson(rsaKey))
    val accessToken = signJwt(rsaKey, sessionId = "sess_claims", orgId = null, extraClaims = claims)
    val cookieJson = mapper.writeValueAsString(mapOf("accessToken" to accessToken, "refreshToken" to "r"))
    val sealed = Iron.seal(cookieJson, cookiePassword)
    return workos.session.authenticateWithSessionCookie(sealed, cookiePassword)
  }

  /**
   * Authenticate a token whose payload has [expJson] as the JSON value of the
   * `exp` member. When [expJson] is null, the payload has no `exp` member.
   */
  private fun authenticateWithExp(expJson: String?): AuthenticateSessionResult {
    val workos = workOSForTest()
    val rsaKey = RSAKeyGenerator(2048).keyID("k1").keyUse(KeyUse.SIGNATURE).generate()
    stubJwks(clientIdOf(workos), jwksJson(rsaKey))
    val expMember = if (expJson == null) "" else ""","exp":$expJson"""
    val payload = """{"sub":"user_1","sid":"sess_exp","auth_time":${System.currentTimeMillis() / 1000}$expMember}"""
    val jws = JWSObject(JWSHeader.Builder(JWSAlgorithm.RS256).keyID(rsaKey.keyID).build(), Payload(payload))
    jws.sign(RSASSASigner(rsaKey))
    val cookieJson = mapper.writeValueAsString(mapOf("accessToken" to jws.serialize(), "refreshToken" to "r"))
    val sealed = Iron.seal(cookieJson, cookiePassword)
    return workos.session.authenticateWithSessionCookie(sealed, cookiePassword)
  }

  private fun authenticateWithIssuers(
    issuers: List<String>?,
    iss: String?
  ): AuthenticateSessionResult {
    val workos = workOSForTest()
    val rsaKey = RSAKeyGenerator(2048).keyID("k1").keyUse(KeyUse.SIGNATURE).generate()
    stubJwks(clientIdOf(workos), jwksJson(rsaKey))
    val accessToken = signJwt(rsaKey, sessionId = "sess_iss", orgId = null, issuer = iss)
    val cookieJson = mapper.writeValueAsString(mapOf("accessToken" to accessToken, "refreshToken" to "r"))
    val sealed = Iron.seal(cookieJson, cookiePassword)
    return workos.session.authenticateWithSessionCookie(sealed, cookiePassword, issuers)
  }

  private fun stubJwks(
    clientId: String,
    jwksJson: String
  ) {
    wireMockRule.stubFor(
      get(urlPathEqualTo("/sso/jwks/$clientId"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(jwksJson)
        )
    )
  }

  private fun signJwt(
    key: RSAKey,
    sessionId: String,
    orgId: String?,
    issuer: String? = "https://api.workos.com/",
    extraClaims: Map<String, Any?> = emptyMap()
  ): String {
    val claimsBuilder =
      JWTClaimsSet
        .Builder()
        .subject("user_1")
        .jwtID(UUID.randomUUID().toString())
        .issueTime(Date())
        .expirationTime(Date(System.currentTimeMillis() + 60_000))
    val claims = mapOf<String, Any?>("sid" to sessionId, "auth_time" to System.currentTimeMillis() / 1000) + extraClaims
    claims.forEach { (name, value) -> if (value != null) claimsBuilder.claim(name, value) }
    if (orgId != null) claimsBuilder.claim("org_id", orgId)
    if (issuer != null) claimsBuilder.issuer(issuer)
    val jwt =
      SignedJWT(
        JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.keyID).build(),
        claimsBuilder.build()
      )
    jwt.sign(RSASSASigner(key))
    return jwt.serialize()
  }

  private fun jwksJson(key: RSAKey): String {
    val pub = key.toPublicJWK()
    return """{"keys":[${pub.toJSONString()}]}"""
  }
}
