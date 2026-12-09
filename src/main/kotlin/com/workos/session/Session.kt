// @oagen-ignore-file
// Hand-maintained session-cookie helpers. These are client-side conveniences
// layered on top of generated UserManagement endpoints + JWKS verification.
package com.workos.session

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.jwk.JWK
import com.nimbusds.jose.jwk.JWKMatcher
import com.nimbusds.jose.jwk.JWKSelector
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyConverter
import com.nimbusds.jose.jwk.KeyType
import com.nimbusds.jose.jwk.source.JWKSetCacheRefreshEvaluator
import com.nimbusds.jose.jwk.source.JWKSetParseException
import com.nimbusds.jose.jwk.source.JWKSetRetrievalException
import com.nimbusds.jose.jwk.source.JWKSetSource
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.jwk.source.JWKSourceBuilder
import com.nimbusds.jose.proc.JWSKeySelector
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jose.util.DefaultResourceRetriever
import com.nimbusds.jose.util.JSONObjectUtils
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier
import com.nimbusds.jwt.proc.DefaultJWTProcessor
import com.workos.WorkOS
import com.workos.clientSecret
import com.workos.common.json.ObjectMapperFactory
import com.workos.models.AuthenticateResponse
import com.workos.models.AuthenticateResponseImpersonator
import com.workos.models.User
import com.workos.usermanagement.AuthKitLogoutUrlOptions
import com.workos.usermanagement.UserManagement
import com.workos.usermanagement.getLogoutUrl
import java.io.IOException
import java.net.URL
import java.security.PublicKey
import java.util.concurrent.ConcurrentHashMap

/** Reason an `authenticate()` call failed. */
enum class AuthenticateSessionFailureReason {
  /** No sealed session cookie was provided by the caller. */
  NO_SESSION_COOKIE_PROVIDED,

  /** The cookie was missing, malformed, expired, or could not be unsealed. */
  INVALID_SESSION_COOKIE,

  /** The access token inside the cookie failed JWKS verification. */
  INVALID_JWT
}

/** Reason a `refresh()` call failed. */
enum class RefreshSessionFailureReason {
  /** The cookie was missing, malformed, expired, or could not be unsealed. */
  INVALID_SESSION_COOKIE,

  /** The refresh token exchange was rejected by WorkOS as invalid. */
  INVALID_GRANT,

  /** The refresh flow requires the user to complete MFA enrollment first. */
  MFA_ENROLLMENT,

  /** The refresh flow requires an SSO re-authentication step. */
  SSO_REQUIRED
}

/**
 * Payload persisted in a sealed session cookie.
 *
 * Wire format: serialized via the SDK's shared Jackson mapper. The `user` and
 * `impersonator` fields are typed [User] and [AuthenticateResponseImpersonator]
 * models whose JSON shape matches the WorkOS API (snake_case, via
 * [com.fasterxml.jackson.annotation.JsonProperty] on each model field). This
 * mirrors the cross-SDK semantics shared with the Node SDK.
 *
 * NOTE: The on-disk shape of the typed objects is identical to what the
 * previous untyped-`Map` representation produced — both routed through the
 * same [com.fasterxml.jackson.databind.ObjectMapper.convertValue] /
 * `writeValueAsString` path. Existing sealed cookies remain readable.
 * If the cookie shape ever needs to change in a way that is incompatible
 * with sealed cookies already in the wild, bump a cookie-format version
 * field here and gate deserialization on it.
 */
data class SessionCookieData(
  /** JWT access token for authenticating API requests. */
  val accessToken: String,
  /** Refresh token used to obtain a new access token. */
  val refreshToken: String,
  /** User profile data associated with this session. */
  val user: User? = null,
  /** Method used to authenticate the user (e.g. `"SSO"`, `"Password"`). */
  val authenticationMethod: String? = null,
  /** Details of the admin impersonating this user, if any. */
  val impersonator: AuthenticateResponseImpersonator? = null
)

/** Sum type returned by [SessionCookie.authenticate]. */
sealed class AuthenticateSessionResult {
  /** A successful authentication containing decoded JWT claims. */
  data class Success(
    /** Unique session identifier from the JWT `sid` claim. */
    val sessionId: String,
    /** Organization the user authenticated into, if any. */
    val organizationId: String? = null,
    /** Primary role slug for the user in this organization. */
    val role: String? = null,
    /** All role slugs assigned to the user. */
    val roles: List<String>? = null,
    /** Permission slugs granted to the user. */
    val permissions: List<String>? = null,
    /** Entitlement slugs the user holds. */
    val entitlements: List<String>? = null,
    /** Feature flag keys enabled for the user. */
    val featureFlags: List<String>? = null,
    /** User profile data from the session cookie. */
    val user: User? = null,
    /** Method used to authenticate the user. */
    val authenticationMethod: String? = null,
    /** Details of the admin impersonating this user, if any. */
    val impersonator: AuthenticateResponseImpersonator? = null,
    /** Raw JWT access token. */
    val accessToken: String
  ) : AuthenticateSessionResult()

  /** A failed authentication attempt. */
  data class Failure(
    /** Why authentication failed. */
    val reason: AuthenticateSessionFailureReason
  ) : AuthenticateSessionResult()

  /** `true` when this result is a [Success]. */
  val authenticated: Boolean
    get() = this is Success
}

/** Sum type returned by [SessionCookie.refresh]. */
sealed class RefreshSessionResult {
  /** A successful refresh containing the new sealed session and decoded claims. */
  data class Success(
    /** Newly sealed session cookie value to persist on the client. */
    val sealedSession: String,
    /** Unique session identifier from the refreshed JWT `sid` claim. */
    val sessionId: String,
    /** Organization the user is authenticated into, if any. */
    val organizationId: String? = null,
    /** Primary role slug for the user in this organization. */
    val role: String? = null,
    /** All role slugs assigned to the user. */
    val roles: List<String>? = null,
    /** Permission slugs granted to the user. */
    val permissions: List<String>? = null,
    /** Entitlement slugs the user holds. */
    val entitlements: List<String>? = null,
    /** Feature flag keys enabled for the user. */
    val featureFlags: List<String>? = null,
    /** User profile data from the session cookie. */
    val user: User? = null,
    /** Method used to authenticate the user. */
    val authenticationMethod: String? = null,
    /** Details of the admin impersonating this user, if any. */
    val impersonator: AuthenticateResponseImpersonator? = null
  ) : RefreshSessionResult()

  /** A failed refresh attempt. */
  data class Failure(
    /** Why the refresh failed. */
    val reason: RefreshSessionFailureReason
  ) : RefreshSessionResult()

  /** `true` when this result is a [Success]. */
  val authenticated: Boolean
    get() = this is Success
}

/**
 * Stateful session-cookie helper (H04). Construct one per request with the
 * inbound sealed cookie + the password used to seal it. Use
 * [authenticate] to validate the cookie and decode claims; [refresh] to
 * exchange the embedded refresh token for a new sealed session;
 * [getLogoutUrl] to derive the logout URL.
 *
 * [authenticate] has no list of signature algorithms. WorkOS decides which
 * algorithms are valid when it publishes keys in the JWKS. The algorithm of
 * the access token must agree with the JWKS key that the `kid` of the token
 * names. Only a public key verifies a token. An unsigned token and a token
 * with a MAC algorithm are never valid. Nimbus JOSE + JWT and the JDK verify
 * the signature, thus they decide which algorithms this SDK can verify. A
 * token that they cannot verify gives
 * [AuthenticateSessionFailureReason.INVALID_JWT].
 *
 * Pass [issuers] to additionally require the access token's `iss` claim to
 * match one of the given values. When null (the default) the issuer is not
 * checked. The match is exact (case-sensitive string equality). The `iss`
 * value WorkOS mints varies by environment — `https://api.workos.com`,
 * `https://api.workos.com/user_management/<clientId>`, or a custom auth
 * domain — so pass the precise value(s) your tokens actually carry. The
 * issuer policy is applied by [authenticate] only; [refresh] does not
 * validate the access token.
 */
class SessionCookie
  @JvmOverloads
  constructor(
    private val userManagement: UserManagement,
    sessionData: String?,
    private var cookiePassword: String,
    private val objectMapper: ObjectMapper = defaultObjectMapper(),
    issuers: List<String>?
  ) {
    @JvmOverloads
    constructor(
      userManagement: UserManagement,
      sessionData: String?,
      cookiePassword: String,
      objectMapper: ObjectMapper = defaultObjectMapper()
    ) : this(userManagement, sessionData, cookiePassword, objectMapper, null)

    init {
      require(cookiePassword.isNotEmpty()) { "cookiePassword is required" }
    }

    private val issuers: List<String>? = issuers?.toList()

    private var sessionData: String? = sessionData

    /** Validate the sealed cookie and, if valid, decode its JWT access-token claims. */
    fun authenticate(): AuthenticateSessionResult {
      val data = sessionData
      if (data.isNullOrEmpty()) {
        return AuthenticateSessionResult.Failure(AuthenticateSessionFailureReason.NO_SESSION_COOKIE_PROVIDED)
      }

      val session =
        try {
          unsealSessionData(data, cookiePassword, objectMapper)
        } catch (_: IronException) {
          return AuthenticateSessionResult.Failure(AuthenticateSessionFailureReason.INVALID_SESSION_COOKIE)
        }

      if (session.accessToken.isEmpty()) {
        return AuthenticateSessionResult.Failure(AuthenticateSessionFailureReason.INVALID_SESSION_COOKIE)
      }

      if (!Jwks.isValidJwt(userManagement.workos, session.accessToken, issuers)) {
        return AuthenticateSessionResult.Failure(AuthenticateSessionFailureReason.INVALID_JWT)
      }

      val claims = SignedJWT.parse(session.accessToken).jwtClaimsSet
      @Suppress("UNCHECKED_CAST")
      return AuthenticateSessionResult.Success(
        sessionId = claims.getStringClaim("sid") ?: "",
        organizationId = claims.getStringClaim("org_id"),
        role = claims.getStringClaim("role"),
        roles = claims.getStringListClaim("roles"),
        permissions = claims.getStringListClaim("permissions"),
        entitlements = claims.getStringListClaim("entitlements"),
        featureFlags = claims.getStringListClaim("feature_flags"),
        user = session.user,
        authenticationMethod = session.authenticationMethod,
        impersonator = session.impersonator,
        accessToken = session.accessToken
      )
    }

    /**
     * Exchange the embedded refresh token for a new access token, reseal the
     * updated session, and update this helper's state so subsequent
     * [authenticate] calls see the new token. The issuer policy is not
     * applied here; it is enforced on [authenticate].
     *
     * The exchange sends the API key as the client secret, so it needs a
     * client built with one.
     *
     * @throws IllegalStateException when the client authenticates with
     *   workload identity credentials and has no API key. Nothing is sent.
     */
    @JvmOverloads
    fun refresh(
      organizationId: String? = null,
      newCookiePassword: String? = null
    ): RefreshSessionResult {
      // Asked first, so a client that can never refresh fails the same way
      // whatever the cookie holds, before any request is sent.
      userManagement.workos.clientSecret("refresh")
      val data =
        sessionData
          ?: return RefreshSessionResult.Failure(RefreshSessionFailureReason.INVALID_SESSION_COOKIE)
      val session =
        try {
          unsealSessionData(data, cookiePassword, objectMapper)
        } catch (_: IronException) {
          return RefreshSessionResult.Failure(RefreshSessionFailureReason.INVALID_SESSION_COOKIE)
        }
      if (session.refreshToken.isEmpty()) {
        return RefreshSessionResult.Failure(RefreshSessionFailureReason.INVALID_SESSION_COOKIE)
      }

      val effectiveOrgId =
        organizationId
          ?: runCatching { SignedJWT.parse(session.accessToken).jwtClaimsSet.getStringClaim("org_id") }.getOrNull()

      val response =
        try {
          userManagement.authenticateWithRefreshToken(
            refreshToken = session.refreshToken,
            organizationId = effectiveOrgId
          )
        } catch (e: com.workos.common.exceptions.WorkOSException) {
          return mapOauthError(e) ?: throw e
        }

      val newPassword = newCookiePassword ?: cookiePassword
      val newSession =
        SessionCookieData(
          accessToken = response.accessToken,
          refreshToken = response.refreshToken,
          user = response.user,
          authenticationMethod = response.authenticationMethod?.value ?: session.authenticationMethod,
          impersonator = response.impersonator
        )
      val sealed = Iron.seal(objectMapper.writeValueAsString(newSession), newPassword)
      this.sessionData = sealed
      this.cookiePassword = newPassword

      val claims = SignedJWT.parse(response.accessToken).jwtClaimsSet
      return RefreshSessionResult.Success(
        sealedSession = sealed,
        sessionId = claims.getStringClaim("sid") ?: "",
        organizationId = claims.getStringClaim("org_id"),
        role = claims.getStringClaim("role"),
        roles = claims.getStringListClaim("roles"),
        permissions = claims.getStringListClaim("permissions"),
        entitlements = claims.getStringListClaim("entitlements"),
        featureFlags = claims.getStringListClaim("feature_flags"),
        user = newSession.user,
        authenticationMethod = newSession.authenticationMethod,
        impersonator = newSession.impersonator
      )
    }

    /** Build the AuthKit logout URL for the current session. */
    @JvmOverloads
    fun getLogoutUrl(returnTo: String? = null): String {
      val auth = authenticate()
      val success =
        when (auth) {
          is AuthenticateSessionResult.Success -> auth
          is AuthenticateSessionResult.Failure ->
            throw IllegalStateException("Failed to extract session ID for logout URL: ${auth.reason}")
        }
      return userManagement.getLogoutUrl(
        AuthKitLogoutUrlOptions(sessionId = success.sessionId, returnTo = returnTo)
      )
    }

    private fun mapOauthError(e: com.workos.common.exceptions.WorkOSException): RefreshSessionResult.Failure? {
      val code = e.code ?: return null
      val reason =
        when (code) {
          "invalid_grant" -> RefreshSessionFailureReason.INVALID_GRANT
          "mfa_enrollment" -> RefreshSessionFailureReason.MFA_ENROLLMENT
          "sso_required" -> RefreshSessionFailureReason.SSO_REQUIRED
          else -> return null
        }
      return RefreshSessionResult.Failure(reason)
    }
  }

/**
 * Top-level session helpers (H05, H06, H07). Available as `workos.session`.
 */
class Session internal constructor(
  private val workos: WorkOS
) {
  private val objectMapper = defaultObjectMapper()

  /**
   * Build a [SessionCookie] handler for an inbound sealed-cookie value.
   *
   * @param issuers accepted values for the access token's `iss` claim; when
   *   null (the default) the issuer is not checked. The match is exact
   *   (case-sensitive). The `iss` value WorkOS mints varies by environment —
   *   `https://api.workos.com`, `https://api.workos.com/user_management/<clientId>`,
   *   or a custom auth domain — so pass the precise value(s) your tokens
   *   actually carry.
   */
  @JvmOverloads
  fun loadSealedSession(
    sessionData: String?,
    cookiePassword: String,
    issuers: List<String>? = null
  ): SessionCookie = SessionCookie(UserManagement(workos), sessionData, cookiePassword, objectMapper, issuers)

  /**
   * Convenience: authenticate a sealed cookie in one call.
   *
   * @param issuers accepted values for the access token's `iss` claim; when
   *   null (the default) the issuer is not checked. The match is exact
   *   (case-sensitive). The `iss` value WorkOS mints varies by environment —
   *   `https://api.workos.com`, `https://api.workos.com/user_management/<clientId>`,
   *   or a custom auth domain — so pass the precise value(s) your tokens
   *   actually carry.
   */
  @JvmOverloads
  fun authenticateWithSessionCookie(
    sessionData: String?,
    cookiePassword: String,
    issuers: List<String>? = null
  ): AuthenticateSessionResult = loadSealedSession(sessionData, cookiePassword, issuers).authenticate()

  /** Convenience: refresh a sealed cookie in one call. */
  @JvmOverloads
  fun refreshSession(
    sessionData: String?,
    cookiePassword: String,
    organizationId: String? = null,
    newCookiePassword: String? = null
  ): RefreshSessionResult = loadSealedSession(sessionData, cookiePassword).refresh(organizationId, newCookiePassword)

  /** Raw Iron seal of an arbitrary JSON-serializable map (H06). */
  fun sealData(
    data: Map<String, Any?>,
    cookiePassword: String
  ): String = Iron.seal(objectMapper.writeValueAsString(data), cookiePassword)

  /** Raw Iron unseal. Returns an empty map when the seal is bad/expired (matches Node semantics). */
  fun unsealData(
    sealedData: String,
    cookiePassword: String
  ): Map<String, Any?> =
    try {
      val json = Iron.unseal(sealedData, cookiePassword)
      @Suppress("UNCHECKED_CAST")
      objectMapper.readValue<Map<String, Any?>>(json)
    } catch (_: IronException) {
      emptyMap()
    }

  /** Seal an [AuthenticateResponse] directly into a session cookie (H07). */
  fun sealAuthResponse(
    response: AuthenticateResponse,
    cookiePassword: String
  ): String {
    val payload =
      SessionCookieData(
        accessToken = response.accessToken,
        refreshToken = response.refreshToken,
        user = response.user,
        authenticationMethod = response.authenticationMethod?.value,
        impersonator = response.impersonator
      )
    return Iron.seal(objectMapper.writeValueAsString(payload), cookiePassword)
  }
}

/** Hand-maintained accessor on the WorkOS client. */
val WorkOS.session: Session
  get() = service(Session::class) { Session(this) }

internal fun defaultObjectMapper(): ObjectMapper = ObjectMapperFactory.default

internal fun unsealSessionData(
  sealed: String,
  password: String,
  mapper: ObjectMapper
): SessionCookieData {
  val json = Iron.unseal(sealed, password)
  return mapper.readValue(json, SessionCookieData::class.java)
}

/**
 * Tiny wrapper around Nimbus JOSE + cached JWKS per WorkOS client.
 *
 * This object has no list of signature algorithms. WorkOS decides which
 * algorithms are valid when it publishes keys in the JWKS. Do not add a list
 * of algorithm names here. A new algorithm needs a newer version of Nimbus or
 * of the JDK, and no change of this code.
 *
 * Nimbus selects the key by the `kid` and the algorithm of the token. The key
 * verifies the token only when its type and its curve agree with that
 * algorithm. If the key has an `alg` member, it must be equal to that
 * algorithm. If the key has a `use` member, it must be `sig`.
 *
 * Only a public key verifies a token. An unsigned token and a token with a MAC
 * algorithm are thus never valid.
 *
 * The JWKS must be a JSON document that Nimbus can parse. Nimbus has a limit
 * for the size of the document and a limit for the depth of its arrays and
 * objects. If one entry makes the document larger or deeper than a limit, no
 * entry is a key.
 *
 * In a document that Nimbus can parse, an entry that Nimbus cannot read as a
 * key is not a key. It does not stop the other entries. The generated
 * `JwksResponse` model is not in this path.
 */
internal object Jwks {
  private val caches = ConcurrentHashMap<String, DefaultJWTProcessor<SecurityContext>>()

  fun isValidJwt(
    workos: WorkOS,
    accessToken: String,
    issuers: List<String>? = null
  ): Boolean {
    val clientId = workos.clientId ?: error("Missing client ID. Did you provide it when initializing WorkOS?")
    val processor =
      caches.computeIfAbsent("${workos.apiBaseUrl}|$clientId") {
        val url = URL("${workos.apiBaseUrl.trimEnd('/')}/sso/jwks/$clientId")
        val jwkSource = JWKSourceBuilder.create(PerEntryJwkSetSource(url)).build()
        DefaultJWTProcessor<SecurityContext>().apply {
          jwsKeySelector = JWSKeySelector { header, context -> verificationKeys(header, jwkSource, context) }
          // The default verifier of Nimbus checks `exp` only when the token has it.
          // This verifier also rejects a token that has no `exp` member.
          jwtClaimsSetVerifier = DefaultJWTClaimsVerifier(null, setOf("exp"))
        }
      }
    return try {
      val jwt = SignedJWT.parse(accessToken)
      if (hasCritHeader(jwt)) return false
      val claims = processor.process(jwt, null)
      // The verifier accepts an `exp` member that is null. Reject that token.
      if (claims.expirationTime == null) return false
      if (!isUserAccessToken(claims)) return false
      if (issuers == null) return true
      val iss = claims.issuer
      iss != null && iss in issuers
    } catch (_: Exception) {
      false
    }
  }

  // This function gives the public keys that can verify a token with this
  // header. Nimbus derives the key type from the algorithm of the token. Nimbus
  // then matches the `kid`, the `use` member and the `alg` member of each JWKS
  // key.
  private fun verificationKeys(
    header: JWSHeader,
    jwkSource: JWKSource<SecurityContext>,
    context: SecurityContext?
  ): List<PublicKey> {
    // Nimbus gives the symmetric key type for a MAC algorithm. A symmetric key
    // is never a verification key for a WorkOS token, thus no JWKS request is
    // necessary.
    if (KeyType.forAlgorithm(header.algorithm) == KeyType.OCT) return emptyList()
    // Nimbus has no matcher for an algorithm that it does not know.
    val matcher = JWKMatcher.forJWSHeader(header) ?: return emptyList()
    // Only a public key is a verification key. For an entry that has private
    // members, Nimbus also gives the private key.
    return KeyConverter.toJavaKeys(jwkSource.get(JWKSelector(matcher), context)).filterIsInstance<PublicKey>()
  }

  // RFC 7515 section 4.1.11: a recipient must reject a token when it does not
  // understand a header extension that `crit` names. This SDK understands no
  // extension, thus a token that has a `crit` header member is not valid.
  private fun hasCritHeader(jwt: SignedJWT): Boolean =
    JSONObjectUtils.parse(jwt.header.parsedBase64URL.decodeToString()).containsKey("crit")

  // Other token types signed by the same environment key (agent and widget
  // tokens) must not authenticate a session cookie.
  private fun isUserAccessToken(claims: JWTClaimsSet): Boolean {
    val subProfile = claims.getClaim("sub_profile")
    return claims.getClaim("sid") is String &&
      claims.getClaim("auth_time") is Number &&
      (subProfile == null || subProfile == "user") &&
      claims.getClaim("sub_type") == null
  }

  /**
   * Reads the JWKS for Nimbus. The Nimbus key set parser rejects the full key
   * set when it cannot read one entry as a key. This source gives each entry to
   * Nimbus by itself, and skips an entry that Nimbus cannot read as a key.
   *
   * Nimbus parses the response as one JSON document before this source gets the
   * entries. The size limit and the depth limit of Nimbus thus apply to the full
   * document. One entry that makes the document larger or deeper than a limit
   * stops the full key set. The timeouts and the limits are the Nimbus defaults.
   */
  private class PerEntryJwkSetSource(
    private val url: URL
  ) : JWKSetSource<SecurityContext> {
    private val retriever =
      DefaultResourceRetriever(
        JWKSourceBuilder.DEFAULT_HTTP_CONNECT_TIMEOUT,
        JWKSourceBuilder.DEFAULT_HTTP_READ_TIMEOUT,
        JWKSourceBuilder.DEFAULT_HTTP_SIZE_LIMIT
      )

    override fun getJWKSet(
      refreshEvaluator: JWKSetCacheRefreshEvaluator?,
      currentTime: Long,
      context: SecurityContext?
    ): JWKSet {
      // The two failures have the exception types that the Nimbus URL source gives.
      val content =
        try {
          retriever.retrieveResource(url).content
        } catch (e: IOException) {
          throw JWKSetRetrievalException("Couldn't retrieve JWK set from URL: ${e.message}", e)
        }
      val entries =
        try {
          checkNotNull(JSONObjectUtils.getJSONArray(JSONObjectUtils.parse(content), "keys"))
        } catch (e: Exception) {
          throw JWKSetParseException("Unable to parse JWK set", e)
        }
      return JWKSet(entries.mapNotNull(::parseEntry))
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseEntry(entry: Any?): JWK? =
      try {
        JWK.parse(entry as Map<String, Any?>)
      } catch (_: Exception) {
        null
      }

    override fun close() {}
  }
}
