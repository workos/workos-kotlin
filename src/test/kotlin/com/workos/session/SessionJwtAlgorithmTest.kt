// @oagen-ignore-file
package com.workos.session

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.JWSSigner
import com.nimbusds.jose.crypto.ECDSASigner
import com.nimbusds.jose.crypto.MACSigner
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.jose.jwk.JWK
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.ECKeyGenerator
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.util.Base64URL
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.workos.WorkOS
import com.workos.common.http.RetryConfig
import com.workos.common.json.ObjectMapperFactory
import com.workos.test.TestBase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.util.Base64
import java.util.Date
import java.util.HexFormat
import java.util.UUID

/**
 * Tests for the signature algorithms and the JWKS entries that
 * [SessionCookie.authenticate] accepts. The SDK has no list of algorithms. The
 * key that the JWKS publishes decides the algorithm. The tests make every key
 * at run time.
 */
class SessionJwtAlgorithmTest : TestBase() {
  private val cookiePassword = "this-is-at-least-thirty-two-chars!"
  private val mapper = ObjectMapperFactory.create()

  @Test
  fun `authenticate accepts an RS256 token`() {
    assertAuthenticated(authenticate(jwks(rsaJwk()), rs256Token()))
  }

  @Test
  fun `authenticate accepts an ES256 token`() {
    val token = es256Token(claims = claims(extraClaims = mapOf("org_id" to "org_1")))
    assertEquals(64, signatureOf(token).size)

    val success = authenticate(jwks(ecJwk()), token) as AuthenticateSessionResult.Success
    assertEquals("sess_alg", success.sessionId)
    assertEquals("org_1", success.organizationId)
    assertEquals(token, success.accessToken)
    assertTrue(success.authenticated)
  }

  @Test
  fun `authenticate accepts an RS256 token for RSA keys of 2048, 3072 and 4096 bits`() {
    listOf(2048, 3072, 4096).forEach { bits ->
      val key = RSAKeyGenerator(bits).keyID("rsa_$bits").generate()
      assertEquals(bits, key.size())
      assertAuthenticated(authenticate(jwks(publicJwk(key) + mapOf("alg" to "RS256", "use" to "sig")), rs256Token(key)))
      assertAuthenticated(authenticate(jwks(publicJwk(key)), rs256Token(key)))
    }
  }

  @Test
  fun `authenticate accepts an ES384 token`() {
    val token = sign(JWSAlgorithm.ES384, p384Key.keyID, ECDSASigner(p384Key))
    assertEquals(96, signatureOf(token).size)

    assertAuthenticated(authenticate(jwks(publicJwk(p384Key) + mapOf("alg" to "ES384", "use" to "sig")), token))
    assertAuthenticated(authenticate(jwks(publicJwk(p384Key)), token))
  }

  @Test
  fun `authenticate accepts an ES512 token`() {
    val token = sign(JWSAlgorithm.ES512, p521Key.keyID, ECDSASigner(p521Key))
    assertEquals(132, signatureOf(token).size)

    assertAuthenticated(authenticate(jwks(publicJwk(p521Key) + mapOf("alg" to "ES512", "use" to "sig")), token))
    assertAuthenticated(authenticate(jwks(publicJwk(p521Key)), token))
  }

  @Test
  fun `authenticate accepts only the algorithm that the alg member of the key names`() {
    val keySet =
      jwks(
        publicJwk(rsaKey) + ("alg" to "PS384"),
        publicJwk(p384Key) + ("alg" to "ES384"),
        publicJwk(p521Key) + ("alg" to "ES512")
      )
    val workos = workOSWithJwks(keySet)
    assertAuthenticated(authenticate(workos, sign(JWSAlgorithm.PS384, rsaKey.keyID, RSASSASigner(rsaKey))))
    assertAuthenticated(authenticate(workos, sign(JWSAlgorithm.ES384, p384Key.keyID, ECDSASigner(p384Key))))
    assertAuthenticated(authenticate(workos, sign(JWSAlgorithm.ES512, p521Key.keyID, ECDSASigner(p521Key))))

    // The RSA key made these signatures. Only the alg member of the key stops them.
    listOf(
      JWSAlgorithm.RS256,
      JWSAlgorithm.RS384,
      JWSAlgorithm.RS512,
      JWSAlgorithm.PS256,
      JWSAlgorithm.PS512
    ).forEach { algorithm ->
      assertInvalidJwt(authenticate(workos, sign(algorithm, rsaKey.keyID, RSASSASigner(rsaKey))))
    }
    // The RSA key of the WorkOS JWKS has the alg member RS256.
    listOf(
      JWSAlgorithm.RS384,
      JWSAlgorithm.RS512,
      JWSAlgorithm.PS256,
      JWSAlgorithm.PS384,
      JWSAlgorithm.PS512
    ).forEach { algorithm ->
      assertInvalidJwt(authenticate(jwks(rsaJwk()), sign(algorithm, rsaKey.keyID, RSASSASigner(rsaKey))))
    }
  }

  @Test
  fun `authenticate returns INVALID_JWT for an algorithm name that has the wrong case`() {
    val rsaPrivateKey = rsaKey.toRSAPrivateKey()
    val ecPrivateKey = ecKey.toECPrivateKey()

    // The keys in the JWKS made these signatures. Only the case of the name is wrong.
    val keySet = jwks(publicJwk(rsaKey), publicJwk(ecKey))
    listOf("rs256", "Rs256", "rS256").forEach { algorithm ->
      val header = mapOf("alg" to algorithm, "kid" to rsaKey.keyID)
      assertInvalidJwt(authenticate(keySet, signedBy(rsaPrivateKey, "SHA256withRSA", header)))
    }
    listOf("es256", "Es256", "eS256").forEach { algorithm ->
      val header = mapOf("alg" to algorithm, "kid" to ecKey.keyID)
      assertInvalidJwt(authenticate(keySet, signedBy(ecPrivateKey, "SHA256withECDSAinP1363Format", header)))
    }
    // The alg member of the key has the wrong case.
    assertInvalidJwt(authenticate(jwks(publicJwk(rsaKey) + ("alg" to "rs256")), rs256Token()))
    assertInvalidJwt(authenticate(jwks(publicJwk(ecKey) + ("alg" to "es256")), es256Token()))
  }

  @Test
  fun `authenticate accepts RS256 and ES256 tokens when the JWKS lists the RSA key first`() {
    val workos = workOSWithJwks(jwks(rsaJwk(), ecJwk()))
    assertAuthenticated(authenticate(workos, rs256Token()))
    assertAuthenticated(authenticate(workos, es256Token()))
  }

  @Test
  fun `authenticate accepts RS256 and ES256 tokens when the JWKS lists the EC key first`() {
    val workos = workOSWithJwks(jwks(ecJwk(), rsaJwk()))
    assertAuthenticated(authenticate(workos, es256Token()))
    assertAuthenticated(authenticate(workos, rs256Token()))
  }

  @Test
  fun `authenticate accepts RS256 and ES256 tokens when the JWKS has OKP, AKP and unknown key types`() {
    val otherKeys = listOf(okpJwk(), akpJwk(), unknownJwk())
    val keyLists =
      listOf(
        otherKeys + listOf(rsaJwk(), ecJwk()),
        listOf(rsaJwk(), ecJwk()) + otherKeys,
        listOf(okpJwk(), ecJwk(), akpJwk(), rsaJwk(), unknownJwk())
      )
    keyLists.forEach { keys ->
      val workos = workOSWithJwks(jwks(*keys.toTypedArray()))
      assertAuthenticated(authenticate(workos, rs256Token()))
      assertAuthenticated(authenticate(workos, es256Token()))
      // Nimbus skips the AKP entry and the unknown entry. A token that names one of them is not valid.
      mapOf("akp_key" to "ML-DSA-44", "future_key" to "FUTURE-512").forEach { (kid, algorithm) ->
        val header = mapOf("alg" to algorithm, "kid" to kid)
        assertInvalidJwt(authenticate(workos, signedBy(rsaKey.toRSAPrivateKey(), "SHA256withRSA", header)))
      }
    }
  }

  @Test
  fun `authenticate accepts RS256 and ES256 tokens when the JWKS has P-384 and P-521 keys`() {
    val workos = workOSWithJwks(jwks(publicJwk(p384Key), publicJwk(p521Key), rsaJwk(), ecJwk()))
    assertAuthenticated(authenticate(workos, rs256Token()))
    assertAuthenticated(authenticate(workos, es256Token()))
  }

  @Test
  fun `authenticate returns INVALID_JWT, and does not throw, for an EdDSA token`() {
    // Nimbus reads an OKP entry, but it gives no Java key for the entry. Thus no
    // key verifies an EdDSA token. The SDK has no verifier of its own.
    listOf(okpJwk(), okpJwk() - "alg").forEach { okp ->
      val workos = workOSWithJwks(jwks(rsaJwk(), okp, ecJwk()))
      listOf("EdDSA", "Ed25519").forEach { algorithm ->
        val header = mapOf("alg" to algorithm, "kid" to "okp_key")
        assertInvalidJwt(authenticate(workos, signedBy(okpKeyPair.private, "Ed25519", header)))
      }
      // The OKP key does not stop the other keys.
      assertAuthenticated(authenticate(workos, rs256Token()))
      assertAuthenticated(authenticate(workos, es256Token()))
    }
  }

  @Test
  fun `authenticate uses only the public part of a JWKS entry that has private members`() {
    val otherKey = RSAKeyGenerator(2048).keyID(rsaKey.keyID).generate()
    val otherEntry = otherKey.toJSONObject()
    assertTrue(otherEntry.containsKey("d"))

    // The two entries have the same kid. Nimbus tries the keys in the order of the JWKS.
    val workos = workOSWithJwks(jwks(otherEntry, publicJwk(rsaKey)))
    assertAuthenticated(authenticate(workos, rs256Token(otherKey)))
    assertAuthenticated(authenticate(workos, rs256Token()))
    // The private members are not a MAC secret.
    hmacAlgorithms.forEach { algorithm ->
      assertInvalidJwt(authenticate(workos, sign(algorithm, rsaKey.keyID, MACSigner(otherKey.privateExponent.decode()))))
    }
  }

  @Test
  fun `authenticate accepts an RS256 token when the RSA key has no x5c and no x5t#S256 member`() {
    val rsa = rsaJwk()
    assertFalse(rsa.containsKey("x5c"))
    assertFalse(rsa.containsKey("x5t#S256"))
    assertAuthenticated(authenticate(jwks(rsa, ecJwk()), rs256Token()))
  }

  @Test
  fun `authenticate accepts keys that have no alg and no use member`() {
    val rsa = publicJwk(rsaKey)
    val ec = publicJwk(ecKey)
    listOf(rsa, ec).forEach { key ->
      assertFalse(key.containsKey("alg"))
      assertFalse(key.containsKey("use"))
    }

    val workos = workOSWithJwks(jwks(rsa, ec))
    assertAuthenticated(authenticate(workos, rs256Token()))
    assertAuthenticated(authenticate(workos, es256Token()))
  }

  @Test
  fun `authenticate finds a key that the JWKS gets after the first fetch`() {
    val workos = workOSWithJwks(jwks(rsaJwk()))
    assertAuthenticated(authenticate(workos, rs256Token()))

    stubJwks(workos.clientId!!, jwks(rsaJwk(), ecJwk()))
    assertAuthenticated(authenticate(workos, es256Token()))
    assertAuthenticated(authenticate(workos, rs256Token()))
    wireMockRule.verify(2, getRequestedFor(urlPathEqualTo("/sso/jwks/${workos.clientId}")))
  }

  @Test
  fun `getLogoutUrl reads the session ID from an ES256 token`() {
    val workos = workOSWithJwks(jwks(rsaJwk(), ecJwk()))
    val url = workos.session.loadSealedSession(seal(es256Token()), cookiePassword).getLogoutUrl()
    assertTrue(url.contains("session_id=sess_alg"), url)
  }

  @Test
  fun `authenticate accepts the ES256 token that refresh puts in a session with an RS256 token`() {
    val workos = workOSWithJwks(jwks(rsaJwk(), ecJwk()))
    val newAccessToken = es256Token(claims = claims(extraClaims = mapOf("sid" to "sess_new")))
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
          "refresh_token" to "refresh_new"
        )
      )
    wireMockRule.stubFor(
      post(urlPathEqualTo("/user_management/authenticate"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(responseJson)
        )
    )

    val helper = workos.session.loadSealedSession(seal(rs256Token()), cookiePassword)
    assertAuthenticated(helper.authenticate())
    val refreshed = helper.refresh() as RefreshSessionResult.Success
    assertEquals("sess_new", refreshed.sessionId)

    val success = helper.authenticate() as AuthenticateSessionResult.Success
    assertEquals("sess_new", success.sessionId)
    assertEquals(newAccessToken, success.accessToken)
  }

  @Test
  fun `authenticate returns INVALID_JWT for an RS256 header whose kid names the EC key`() {
    // The keys have no alg member. Only the key type can stop these tokens.
    val keySet = jwks(publicJwk(rsaKey), publicJwk(ecKey))
    val header = mapOf("alg" to "RS256", "kid" to ecKey.keyID)

    // The RSA key in the JWKS made this signature.
    assertInvalidJwt(authenticate(keySet, rs256Token(kid = ecKey.keyID)))
    // The EC key made these signatures: one in the raw form, one in the DER form.
    assertInvalidJwt(authenticate(keySet, signedBy(ecKey.toECPrivateKey(), "SHA256withECDSAinP1363Format", header)))
    assertInvalidJwt(authenticate(keySet, signedBy(ecKey.toECPrivateKey(), "SHA256withECDSA", header)))
    // The keys have their alg member.
    assertInvalidJwt(authenticate(jwks(rsaJwk(), ecJwk()), rs256Token(kid = ecKey.keyID)))
  }

  @Test
  fun `authenticate returns INVALID_JWT for an ES256 header whose kid names the RSA key`() {
    // The keys have no alg member. Only the key type can stop these tokens.
    val keySet = jwks(publicJwk(rsaKey), publicJwk(ecKey))
    val header = mapOf("alg" to "ES256", "kid" to rsaKey.keyID)

    // The EC key in the JWKS made this signature.
    assertInvalidJwt(authenticate(keySet, es256Token(kid = rsaKey.keyID)))
    // The RSA key made this signature.
    assertInvalidJwt(authenticate(keySet, signedBy(rsaKey.toRSAPrivateKey(), "SHA256withRSA", header)))
    // The keys have their alg member.
    assertInvalidJwt(authenticate(jwks(rsaJwk(), ecJwk()), es256Token(kid = rsaKey.keyID)))
  }

  @Test
  fun `authenticate returns INVALID_JWT for an HMAC token that uses a public key as the secret`() {
    val keySet = jwks(publicJwk(rsaKey), publicJwk(ecKey))
    val rsaDer = rsaKey.toRSAPublicKey().encoded
    val ecDer = ecKey.toECPublicKey().encoded
    val secrets =
      listOf(
        rsaKey.keyID to rsaDer,
        rsaKey.keyID to pem(rsaDer),
        rsaKey.keyID to rsaKey.modulus.decode(),
        ecKey.keyID to ecDer,
        ecKey.keyID to pem(ecDer)
      )
    secrets.forEach { (kid, secret) ->
      hmacAlgorithms.forEach { algorithm ->
        assertInvalidJwt(authenticate(keySet, sign(algorithm, kid, MACSigner(secret))))
      }
    }
  }

  @Test
  fun `authenticate returns INVALID_JWT for an HMAC token when the JWKS holds the secret`() {
    val secret = randomBytes(64)
    val octJwk = mapOf("kty" to "oct", "kid" to "oct_key", "k" to Base64URL.encode(secret).toString())
    val keySet = jwks(rsaJwk(), octJwk, ecJwk())

    hmacAlgorithms.forEach { algorithm ->
      assertInvalidJwt(authenticate(keySet, sign(algorithm, "oct_key", MACSigner(secret))))
    }
    // The symmetric key does not stop the other keys.
    val workos = workOSWithJwks(keySet)
    assertAuthenticated(authenticate(workos, rs256Token()))
    assertAuthenticated(authenticate(workos, es256Token()))

    // The oct entry has the kid of the RSA key, and the alg and use members of a signature key.
    hmacAlgorithms.forEach { algorithm ->
      val sameKid = octJwk + mapOf("kid" to rsaKey.keyID, "alg" to algorithm.name, "use" to "sig")
      listOf(jwks(sameKid, rsaJwk(), ecJwk()), jwks(sameKid)).forEach { sameKidSet ->
        assertInvalidJwt(authenticate(sameKidSet, sign(algorithm, rsaKey.keyID, MACSigner(secret))))
      }
      assertAuthenticated(authenticate(jwks(sameKid, rsaJwk(), ecJwk()), rs256Token()))
    }
  }

  @Test
  fun `authenticate makes no JWKS request for an unsigned token or an HMAC token`() {
    val secret = randomBytes(64)
    val octJwk = mapOf("kty" to "oct", "kid" to "oct_key", "k" to Base64URL.encode(secret).toString())
    val workos = workOSWithJwks(jwks(rsaJwk(), octJwk, ecJwk()))
    val jwksRequest = getRequestedFor(urlPathEqualTo("/sso/jwks/${workos.clientId}"))

    assertInvalidJwt(authenticate(workos, "${unsignedToken(mapOf("alg" to "none", "kid" to rsaKey.keyID))}."))
    hmacAlgorithms.forEach { algorithm ->
      assertInvalidJwt(authenticate(workos, sign(algorithm, "oct_key", MACSigner(secret))))
      assertInvalidJwt(authenticate(workos, sign(algorithm, rsaKey.keyID, MACSigner(secret))))
    }
    wireMockRule.verify(0, jwksRequest)

    // A token with a signature algorithm causes the first request.
    assertAuthenticated(authenticate(workos, rs256Token()))
    wireMockRule.verify(1, jwksRequest)
  }

  @Test
  fun `authenticate returns INVALID_JWT for an algorithm that Nimbus does not know`() {
    val workos = workOSWithJwks(jwks(publicJwk(rsaKey), publicJwk(ecKey)))
    val rsaPrivateKey = rsaKey.toRSAPrivateKey()

    // The RSA key in the JWKS made these signatures. Only the algorithm name is wrong.
    listOf("FUTURE-512", "RS1", "RS256 ", " RS256", "RSA-OAEP", "dir", "ML-DSA-44", "").forEach { algorithm ->
      val header = mapOf("alg" to algorithm, "kid" to rsaKey.keyID)
      assertInvalidJwt(authenticate(workos, signedBy(rsaPrivateKey, "SHA256withRSA", header)))
    }
    // The alg member is not a string, or the header has no alg member.
    listOf(
      """{"alg":null,"kid":"${rsaKey.keyID}"}""",
      """{"alg":256,"kid":"${rsaKey.keyID}"}""",
      """{"alg":["RS256"],"kid":"${rsaKey.keyID}"}""",
      """{"kid":"${rsaKey.keyID}"}"""
    ).forEach { header ->
      assertInvalidJwt(authenticate(workos, signedBy(rsaPrivateKey, "SHA256withRSA", header)))
    }
    assertAuthenticated(authenticate(workos, rs256Token()))
  }

  @Test
  fun `authenticate ignores a key that the token header supplies`() {
    val keySet = jwks(rsaJwk(), ecJwk())
    val otherKey = RSAKeyGenerator(2048).keyID(rsaKey.keyID).generate()
    wireMockRule.stubFor(get(urlPathEqualTo("/other/jwks")).willReturn(aResponse().withBody(jwks(publicJwk(otherKey)))))
    val keyMembers =
      mapOf(
        "jwk" to publicJwk(otherKey),
        "jku" to "${wireMockRule.baseUrl()}/other/jwks",
        "x5u" to "${wireMockRule.baseUrl()}/other/certificate",
        "x5c" to listOf(Base64.getEncoder().encodeToString(otherKey.toRSAPublicKey().encoded))
      )
    val header = mapOf("alg" to "RS256", "kid" to rsaKey.keyID)

    // The key that the header supplies made these signatures.
    assertInvalidJwt(authenticate(keySet, signedBy(otherKey.toRSAPrivateKey(), "SHA256withRSA", header + keyMembers)))
    keyMembers.forEach { (name, value) ->
      assertInvalidJwt(authenticate(keySet, signedBy(otherKey.toRSAPrivateKey(), "SHA256withRSA", header + (name to value))))
    }
    // The key in the JWKS made this signature. The header members have no effect.
    assertAuthenticated(authenticate(keySet, signedBy(rsaKey.toRSAPrivateKey(), "SHA256withRSA", header + keyMembers)))
    wireMockRule.verify(0, getRequestedFor(urlPathMatching("/other/.*")))
  }

  @Test
  fun `authenticate returns INVALID_JWT for a token with alg none`() {
    val keySet = jwks(publicJwk(rsaKey), publicJwk(ecKey))
    val rsaSignature = Base64URL.encode(signatureOf(rs256Token()))
    val ecSignature = Base64URL.encode(signatureOf(es256Token()))

    listOf("none", "None", "NONE", "nOnE").forEach { algorithm ->
      listOf(rsaKey.keyID, ecKey.keyID).forEach { kid ->
        val unsigned = unsignedToken(mapOf("alg" to algorithm, "kid" to kid))
        assertInvalidJwt(authenticate(keySet, "$unsigned."))
        assertInvalidJwt(authenticate(keySet, "$unsigned.$rsaSignature"))
        assertInvalidJwt(authenticate(keySet, "$unsigned.$ecSignature"))
      }
    }
  }

  @Test
  fun `authenticate returns INVALID_JWT for a token that has a crit header member`() {
    val keySet = jwks(rsaJwk(), ecJwk())
    val es256 = """"alg":"ES256","kid":"${ecKey.keyID}""""
    val rs256 = """"alg":"RS256","kid":"${rsaKey.keyID}""""
    val ecPrivateKey = ecKey.toECPrivateKey()
    val rsaPrivateKey = rsaKey.toRSAPrivateKey()

    // Without a crit member, these headers and signatures authenticate.
    assertAuthenticated(authenticate(keySet, signedBy(ecPrivateKey, "SHA256withECDSAinP1363Format", "{$es256}")))
    assertAuthenticated(authenticate(keySet, signedBy(rsaPrivateKey, "SHA256withRSA", "{$rs256}")))

    listOf(
      // An extension that Nimbus understands.
      """"crit":["b64"],"b64":true""",
      """"crit":["b64"]""",
      // An extension that is not known.
      """"crit":["urn:example:ext"],"urn:example:ext":true""",
      // Values that RFC 7515 does not permit.
      """"crit":[]""",
      """"crit":null"""
    ).forEach { crit ->
      assertInvalidJwt(authenticate(keySet, signedBy(ecPrivateKey, "SHA256withECDSAinP1363Format", "{$es256,$crit}")))
      assertInvalidJwt(authenticate(keySet, signedBy(rsaPrivateKey, "SHA256withRSA", "{$rs256,$crit}")))
    }
  }

  @Test
  fun `authenticate accepts each algorithm that the key in the JWKS can verify`() {
    // The keys have no alg member. The type and the curve of the key decide.
    val keySet =
      jwks(publicJwk(rsaKey), publicJwk(ecKey), publicJwk(p384Key), publicJwk(p521Key), okpJwk() - "alg")

    listOf(
      JWSAlgorithm.RS384,
      JWSAlgorithm.RS512,
      JWSAlgorithm.PS256,
      JWSAlgorithm.PS384,
      JWSAlgorithm.PS512
    ).forEach { algorithm ->
      assertAuthenticated(authenticate(keySet, sign(algorithm, rsaKey.keyID, RSASSASigner(rsaKey))))
    }
    assertAuthenticated(authenticate(keySet, sign(JWSAlgorithm.ES384, p384Key.keyID, ECDSASigner(p384Key))))
    assertAuthenticated(authenticate(keySet, sign(JWSAlgorithm.ES512, p521Key.keyID, ECDSASigner(p521Key))))
    // Nimbus gives no Java key for the OKP entry. Thus no key verifies this token.
    val edDsaHeader = mapOf("alg" to "EdDSA", "kid" to "okp_key")
    assertInvalidJwt(authenticate(keySet, signedBy(okpKeyPair.private, "Ed25519", edDsaHeader)))
  }

  @Test
  fun `authenticate returns INVALID_JWT for an algorithm that does not fit the type of the key`() {
    // The keys have no alg member. Only the key type can stop these tokens.
    val keySet = jwks(publicJwk(rsaKey), publicJwk(ecKey), publicJwk(p384Key), okpJwk() - "alg")

    // The RSA key made these signatures. The kid names an EC key.
    listOf(JWSAlgorithm.RS384, JWSAlgorithm.PS256, JWSAlgorithm.PS512).forEach { algorithm ->
      assertInvalidJwt(authenticate(keySet, sign(algorithm, ecKey.keyID, RSASSASigner(rsaKey))))
      assertInvalidJwt(authenticate(keySet, sign(algorithm, p384Key.keyID, RSASSASigner(rsaKey))))
    }
    // The P-384 key made this signature. The kid names the RSA key.
    assertInvalidJwt(authenticate(keySet, sign(JWSAlgorithm.ES384, rsaKey.keyID, ECDSASigner(p384Key))))
    // The header names an RSA or EC algorithm. The kid names the OKP key.
    assertInvalidJwt(authenticate(keySet, rs256Token(kid = "okp_key")))
    assertInvalidJwt(authenticate(keySet, es256Token(kid = "okp_key")))
    // The header names EdDSA. The kid names the RSA key or an EC key.
    listOf(rsaKey.keyID, ecKey.keyID).forEach { kid ->
      val header = mapOf("alg" to "EdDSA", "kid" to kid)
      assertInvalidJwt(authenticate(keySet, signedBy(okpKeyPair.private, "Ed25519", header)))
    }
  }

  @Test
  fun `authenticate returns INVALID_JWT for an ECDSA algorithm that does not fit the curve of the key`() {
    // The keys have no alg member. Only the curve can stop these tokens.
    val keySet = jwks(publicJwk(ecKey), publicJwk(p384Key), publicJwk(p521Key))
    val curves =
      listOf(
        Triple("ES256", "SHA256withECDSAinP1363Format", ecKey),
        Triple("ES384", "SHA384withECDSAinP1363Format", p384Key),
        Triple("ES512", "SHA512withECDSAinP1363Format", p521Key)
      )

    curves.forEach { (algorithm, jcaAlgorithm, _) ->
      curves.filter { it.first != algorithm }.forEach { (_, _, otherKey) ->
        // The key that the kid names made this signature, with the hash of the header algorithm.
        val header = mapOf("alg" to algorithm, "kid" to otherKey.keyID)
        assertInvalidJwt(authenticate(keySet, signedBy(otherKey.toECPrivateKey(), jcaAlgorithm, header)))
      }
    }
    // The key of the correct curve made these signatures. The kid names a different key.
    assertInvalidJwt(authenticate(keySet, sign(JWSAlgorithm.ES384, ecKey.keyID, ECDSASigner(p384Key))))
    assertInvalidJwt(authenticate(keySet, sign(JWSAlgorithm.ES512, p384Key.keyID, ECDSASigner(p521Key))))
    assertInvalidJwt(authenticate(keySet, sign(JWSAlgorithm.ES384, p521Key.keyID, ECDSASigner(p384Key))))
  }

  @Test
  fun `authenticate returns INVALID_JWT for an ES256 token whose kid names a P-384 key`() {
    val keySet = jwks(rsaJwk(), ecJwk(), publicJwk(p384Key))
    val header = mapOf("alg" to "ES256", "kid" to p384Key.keyID)

    // The P-384 key made this signature with SHA-256, in the raw form.
    val p384Token = signedBy(p384Key.toECPrivateKey(), "SHA256withECDSAinP1363Format", header)
    assertEquals(96, signatureOf(p384Token).size)
    assertInvalidJwt(authenticate(keySet, p384Token))
    // The P-256 key in the JWKS made this signature.
    assertInvalidJwt(authenticate(keySet, es256Token(kid = p384Key.keyID)))
  }

  @Test
  fun `authenticate returns INVALID_JWT when the alg member of the key is not the token algorithm`() {
    assertInvalidJwt(authenticate(jwks(publicJwk(ecKey) + ("alg" to "ES384")), es256Token()))
    assertInvalidJwt(authenticate(jwks(publicJwk(ecKey) + ("alg" to "RS256")), es256Token()))
    assertInvalidJwt(authenticate(jwks(publicJwk(rsaKey) + ("alg" to "PS256")), rs256Token()))
    assertInvalidJwt(authenticate(jwks(publicJwk(rsaKey) + ("alg" to "ES256")), rs256Token()))
  }

  @Test
  fun `authenticate returns INVALID_JWT when the use member of the key is not sig`() {
    assertInvalidJwt(authenticate(jwks(publicJwk(ecKey) + ("use" to "enc")), es256Token()))
    assertInvalidJwt(authenticate(jwks(publicJwk(rsaKey) + ("use" to "enc")), rs256Token()))
  }

  @Test
  fun `authenticate returns INVALID_JWT for an unknown kid`() {
    val keySet = jwks(rsaJwk(), ecJwk())
    // The keys in the JWKS made these signatures. Only the kid is wrong.
    assertInvalidJwt(authenticate(keySet, rs256Token(kid = "missing_key")))
    assertInvalidJwt(authenticate(keySet, es256Token(kid = "missing_key")))
  }

  @Test
  fun `authenticate fetches the JWKS one more time at most for an unknown kid`() {
    val workos = workOSWithJwks(jwks(rsaJwk(), ecJwk()))
    assertAuthenticated(authenticate(workos, es256Token()))

    repeat(3) { assertInvalidJwt(authenticate(workos, es256Token(kid = "missing_key"))) }
    wireMockRule.verify(2, getRequestedFor(urlPathEqualTo("/sso/jwks/${workos.clientId}")))
    // A token that names a known key continues to authenticate.
    assertAuthenticated(authenticate(workos, es256Token()))
    assertAuthenticated(authenticate(workos, rs256Token()))
  }

  @Test
  fun `authenticate returns INVALID_JWT for a tampered ES256 signature`() {
    val keySet = jwks(rsaJwk(), ecJwk())
    val token = es256Token()
    assertAuthenticated(authenticate(keySet, token))

    // One changed bit in r, then one changed bit in s.
    listOf(0, 31, 32, 63).forEach { index ->
      assertInvalidJwt(authenticate(keySet, withSignature(token) { flipBit(it, index) }))
    }
    // r and s in the opposite order.
    assertInvalidJwt(authenticate(keySet, withSignature(token) { it.copyOfRange(32, 64) + it.copyOfRange(0, 32) }))
    // r and s are zero.
    assertInvalidJwt(authenticate(keySet, withSignature(token) { ByteArray(64) }))
  }

  @Test
  fun `authenticate returns INVALID_JWT when the payload of an ES256 token changes`() {
    val token = es256Token()
    val otherToken = es256Token(claims = claims(extraClaims = mapOf("org_id" to "org_other")))
    val (header, payload, signature) = token.split(".")
    val otherPayload = otherToken.split(".")[1]
    assertNotEquals(payload, otherPayload)

    assertInvalidJwt(authenticate(jwks(rsaJwk(), ecJwk()), "$header.$otherPayload.$signature"))
  }

  @Test
  fun `authenticate returns INVALID_JWT for an ES256 token that a different key signed`() {
    val otherKey = ECKeyGenerator(Curve.P_256).keyID(ecKey.keyID).generate()
    assertInvalidJwt(authenticate(jwks(rsaJwk(), ecJwk()), es256Token(key = otherKey)))
  }

  @Test
  fun `authenticate returns INVALID_JWT for an ES256 signature that does not have 64 bytes`() {
    val keySet = jwks(rsaJwk(), ecJwk())
    val token = es256Token()
    assertEquals(64, signatureOf(token).size)
    assertAuthenticated(authenticate(keySet, token))

    val changes =
      listOf<Pair<Int, (ByteArray) -> ByteArray>>(
        63 to { it.copyOf(63) },
        63 to { it.copyOfRange(1, 64) },
        65 to { it + 0 },
        65 to { byteArrayOf(0) + it },
        128 to { it + it },
        0 to { ByteArray(0) }
      )
    changes.forEach { (size, change) ->
      val changed = withSignature(token, change)
      assertEquals(size, signatureOf(changed).size)
      assertInvalidJwt(authenticate(keySet, changed))
    }
  }

  @Test
  fun `authenticate returns INVALID_JWT for an ES256 signature in the DER form`() {
    val keySet = jwks(rsaJwk(), ecJwk())
    val header = mapOf("alg" to "ES256", "kid" to ecKey.keyID)

    // The raw form of the signature authenticates. The DER form does not.
    assertAuthenticated(authenticate(keySet, signedBy(ecKey.toECPrivateKey(), "SHA256withECDSAinP1363Format", header)))
    assertInvalidJwt(authenticate(keySet, signedBy(ecKey.toECPrivateKey(), "SHA256withECDSA", header)))
  }

  @Test
  fun `authenticate returns INVALID_JWT for an ES384 or ES512 signature that has a wrong length or the DER form`() {
    val workos = workOSWithJwks(jwks(publicJwk(p384Key), publicJwk(p521Key)))

    listOf(
      Triple(JWSAlgorithm.ES384, p384Key, "SHA384withECDSA"),
      Triple(JWSAlgorithm.ES512, p521Key, "SHA512withECDSA")
    ).forEach { (algorithm, key, jcaAlgorithm) ->
      val token = sign(algorithm, key.keyID, ECDSASigner(key))
      val size = signatureOf(token).size
      assertAuthenticated(authenticate(workos, token))

      // These lengths are too short, too long, or correct for a different curve only.
      val wrongSizes = listOf(0, size - 1, size + 1, 2 * size) + listOf(64, 96, 132).filter { it != size }
      wrongSizes.forEach { wrongSize ->
        val changed = withSignature(token) { it.copyOf(wrongSize) }
        assertEquals(wrongSize, signatureOf(changed).size)
        assertInvalidJwt(authenticate(workos, changed))
      }
      // The signature has one more byte at the start, or one byte less at the start.
      assertInvalidJwt(authenticate(workos, withSignature(token) { byteArrayOf(0) + it }))
      assertInvalidJwt(authenticate(workos, withSignature(token) { it.copyOfRange(1, size) }))

      // The raw form of the signature authenticates. The DER form does not.
      val header = mapOf("alg" to algorithm.name, "kid" to key.keyID)
      assertAuthenticated(authenticate(workos, signedBy(key.toECPrivateKey(), "${jcaAlgorithm}inP1363Format", header)))
      assertInvalidJwt(authenticate(workos, signedBy(key.toECPrivateKey(), jcaAlgorithm, header)))
    }
  }

  @Test
  fun `authenticate applies the claim checks to an ES256 token`() {
    val keySet = jwks(rsaJwk(), ecJwk())
    val expired = claims(expiresAt = Date(System.currentTimeMillis() - 300_000))
    assertInvalidJwt(authenticate(keySet, es256Token(claims = expired)))

    listOf(
      mapOf("sub_profile" to "ai_agent"),
      mapOf("sub_type" to "authkit"),
      mapOf("auth_time" to null),
      mapOf("sid" to null)
    ).forEach { extraClaims ->
      assertInvalidJwt(authenticate(keySet, es256Token(claims = claims(extraClaims = extraClaims))))
    }

    val issuers = listOf("https://issuer.example")
    val otherIssuer = es256Token(claims = claims(issuer = "https://other.example"))
    val sameIssuer = es256Token(claims = claims(issuer = "https://issuer.example"))
    assertInvalidJwt(authenticate(workOSWithJwks(keySet), otherIssuer, issuers))
    assertAuthenticated(authenticate(workOSWithJwks(keySet), sameIssuer, issuers))
  }

  @Test
  fun `authenticate skips a JWKS entry that Nimbus cannot read`() {
    // The SDK gives each entry to Nimbus by itself. An entry that Nimbus cannot
    // read does not stop the valid RSA key and the valid EC key of the key set.
    val ec = publicJwk(ecKey) + ("kid" to "unreadable_key")
    val rsa = publicJwk(rsaKey) + ("kid" to "unreadable_key")
    val okp = okpJwk() + ("kid" to "unreadable_key")
    val unreadableEntries =
      listOf(
        // No y coordinate.
        ec - "y",
        // A point that is not on the curve.
        ec + mapOf("x" to ec.getValue("y"), "y" to ec.getValue("x")),
        // An x coordinate that is not a string.
        ec + ("x" to 12345),
        // A curve that Nimbus does not support.
        ec + ("crv" to "brainpoolP256r1"),
        // A curve that is not known.
        ec + ("crv" to "P-999"),
        okp + ("crv" to "Ed999"),
        // An OKP entry without its public key.
        okp - "x",
        // An RSA entry without its modulus.
        rsa - "n",
        // No key type, and a key type that is not a string.
        rsa - "kty",
        rsa + ("kty" to 12345),
        // An alg member that is not a string.
        rsa + ("alg" to 12345),
        // A key operation that is not known.
        rsa + ("key_ops" to listOf("future_operation")),
        // Entries that are not a JSON object.
        "unreadable_key",
        12345,
        listOf(rsa),
        null
      )
    unreadableEntries.forEach { entry ->
      listOf(jwks(rsaJwk(), ecJwk(), entry), jwks(entry, rsaJwk(), ecJwk())).forEach { keySet ->
        val workos = workOSWithJwks(keySet)
        assertAuthenticated(authenticate(workos, rs256Token()))
        assertAuthenticated(authenticate(workos, es256Token()))
        // The skipped entry is not a key. A token that names it is not valid.
        assertInvalidJwt(authenticate(workos, rs256Token(kid = "unreadable_key")))
        assertInvalidJwt(authenticate(workos, es256Token(kid = "unreadable_key")))
      }
    }
  }

  @Test
  fun `authenticate returns INVALID_JWT, and does not throw, for a key that the JDK cannot use`() {
    // Nimbus reads this entry. The JDK has no secp256k1 curve.
    val secp256k1 =
      mapOf(
        "kty" to "EC",
        "crv" to "secp256k1",
        "kid" to "secp256k1_key",
        "x" to Base64URL.encode(hex("79be667ef9dcbbac55a06295ce870b07029bfcdb2dce28d959f2815b16f81798")).toString(),
        "y" to Base64URL.encode(hex("483ada7726a3c4655da4fbfc0e1108a8fd17b448a68554199c47d08ffb10d4b8")).toString()
      )
    listOf(jwks(rsaJwk(), ecJwk(), secp256k1), jwks(secp256k1, rsaJwk(), ecJwk())).forEach { keySet ->
      val workos = workOSWithJwks(keySet)
      val header = mapOf("alg" to "ES256K", "kid" to "secp256k1_key")
      assertInvalidJwt(authenticate(workos, signedBy(ecKey.toECPrivateKey(), "SHA256withECDSAinP1363Format", header)))
      assertInvalidJwt(authenticate(workos, es256Token(kid = "secp256k1_key")))
      // The entry does not stop the other keys.
      assertAuthenticated(authenticate(workos, rs256Token()))
      assertAuthenticated(authenticate(workos, es256Token()))
    }
  }

  @Test
  fun `authenticate returns INVALID_JWT when the JWKS response is not a key set`() {
    listOf(
      "",
      "not json",
      "null",
      "[]",
      "{}",
      """{"keys":null}""",
      """{"keys":"text"}""",
      """{"keys":{}}""",
      """{"keys":[]}"""
    ).forEach { body ->
      assertInvalidJwt(authenticate(body, rs256Token()))
    }
    listOf(404, 500).forEach { status ->
      assertInvalidJwt(authenticate(workOSWithJwks(aResponse().withStatus(status).withBody(jwks(rsaJwk()))), rs256Token()))
    }
  }

  @Test
  fun `authenticate keeps the Nimbus size limit and the Nimbus timeout for the JWKS request`() {
    // Nimbus reads 51200 bytes of the JWKS at most.
    val smallKeySet = jwks(rsaJwk(), unknownJwk() + ("padding" to "a".repeat(50_000)))
    val largeKeySet = jwks(rsaJwk(), unknownJwk() + ("padding" to "a".repeat(52_000)))
    assertTrue(smallKeySet.length < 51_200)
    assertTrue(largeKeySet.length > 51_200)
    assertAuthenticated(authenticate(smallKeySet, rs256Token()))
    assertInvalidJwt(authenticate(largeKeySet, rs256Token()))

    // Nimbus waits 500 milliseconds for the JWKS at most.
    val slowResponse = aResponse().withFixedDelay(3_000).withBody(jwks(rsaJwk()))
    assertInvalidJwt(authenticate(workOSWithJwks(slowResponse), rs256Token()))
  }

  @Test
  fun `authenticate returns INVALID_JWT when one JWKS entry is deeper than the Nimbus JSON limit`() {
    // Nimbus parses the JWKS as one JSON document before the SDK reads the
    // entries. The Nimbus JSON reader permits 255 levels of arrays and objects.
    // The key set object and the keys array are two of these levels.
    val rsa = mapper.writeValueAsString(rsaJwk())
    val deepRsa = mapper.writeValueAsString(publicJwk(rsaKey) + ("kid" to "deep_key")).dropLast(1)

    fun arrays(levels: Int): String = "[".repeat(levels) + "]".repeat(levels)

    fun keySets(entry: String): List<String> = listOf("""{"keys":[$rsa,$entry]}""", """{"keys":[$entry,$rsa]}""")

    // These entries are at the limit. Each entry has 253 levels: an object that
    // holds 252 arrays, or 253 arrays. They do not stop the valid RSA key.
    keySets("""{"kty":"FUTURE","kid":"deep_key","deep":${arrays(252)}}""").forEach { keySet ->
      assertAuthenticated(authenticate(keySet, rs256Token()))
    }
    keySets("""$deepRsa,"deep":${arrays(252)}}""").forEach { keySet ->
      val workos = workOSWithJwks(keySet)
      assertAuthenticated(authenticate(workos, rs256Token()))
      // Nimbus reads this entry as a key. It ignores the member that it does not know.
      assertAuthenticated(authenticate(workos, rs256Token(kid = "deep_key")))
    }
    keySets(arrays(253)).forEach { keySet ->
      assertAuthenticated(authenticate(keySet, rs256Token()))
    }

    // One more level in one entry stops the full key set. The SDK does not throw.
    val deeperEntries =
      listOf(
        """{"kty":"FUTURE","kid":"deep_key","deep":${arrays(253)}}""",
        """$deepRsa,"deep":${arrays(253)}}""",
        arrays(254),
        // This entry is almost as deep as the size limit permits.
        """{"kty":"FUTURE","kid":"deep_key","deep":${arrays(20_000)}}"""
      )
    deeperEntries.forEach { entry ->
      keySets(entry).forEach { keySet ->
        assertTrue(keySet.length < 51_200)
        assertInvalidJwt(authenticate(keySet, rs256Token()))
      }
    }
  }

  /** A client with its own client ID, thus each JWKS has its own cache entry. */
  private fun workOSWithJwks(jwksJson: String): WorkOS = workOSWithJwks(aResponse().withStatus(200).withBody(jwksJson))

  private fun workOSWithJwks(response: ResponseDefinitionBuilder): WorkOS {
    val clientId = "client_${UUID.randomUUID().toString().replace("-", "").take(10)}"
    stubJwks(clientId, response)
    return WorkOS(
      apiKey = "sk_test_example",
      clientId = clientId,
      apiBaseUrl = wireMockRule.baseUrl(),
      retryConfig = RetryConfig.DISABLED
    )
  }

  private fun stubJwks(
    clientId: String,
    jwksJson: String
  ) = stubJwks(clientId, aResponse().withStatus(200).withBody(jwksJson))

  private fun stubJwks(
    clientId: String,
    response: ResponseDefinitionBuilder
  ) {
    wireMockRule.stubFor(
      get(urlPathEqualTo("/sso/jwks/$clientId")).willReturn(response.withHeader("Content-Type", "application/json"))
    )
  }

  /** Authenticate [accessToken] with a new client, thus no other token changes the JWKS cache. */
  private fun authenticate(
    jwksJson: String,
    accessToken: String
  ): AuthenticateSessionResult = authenticate(workOSWithJwks(jwksJson), accessToken)

  private fun authenticate(
    workos: WorkOS,
    accessToken: String,
    issuers: List<String>? = null
  ): AuthenticateSessionResult = workos.session.authenticateWithSessionCookie(seal(accessToken), cookiePassword, issuers)

  private fun seal(accessToken: String): String =
    Iron.seal(mapper.writeValueAsString(mapOf("accessToken" to accessToken, "refreshToken" to "r")), cookiePassword)

  private fun assertAuthenticated(result: AuthenticateSessionResult) {
    assertTrue(result is AuthenticateSessionResult.Success, "expected Success, got $result")
  }

  private fun assertInvalidJwt(result: AuthenticateSessionResult) {
    assertEquals(AuthenticateSessionResult.Failure(AuthenticateSessionFailureReason.INVALID_JWT), result)
  }

  private fun claims(
    issuer: String? = null,
    expiresAt: Date = Date(System.currentTimeMillis() + 60_000),
    extraClaims: Map<String, Any?> = emptyMap()
  ): JWTClaimsSet {
    val claimsBuilder =
      JWTClaimsSet
        .Builder()
        .subject("user_1")
        .jwtID(UUID.randomUUID().toString())
        .issueTime(Date())
        .expirationTime(expiresAt)
    val authTime = System.currentTimeMillis() / 1000
    val claims = mapOf<String, Any?>("sid" to "sess_alg", "auth_time" to authTime) + extraClaims
    claims.forEach { (name, value) -> if (value != null) claimsBuilder.claim(name, value) }
    if (issuer != null) claimsBuilder.issuer(issuer)
    return claimsBuilder.build()
  }

  private fun sign(
    algorithm: JWSAlgorithm,
    kid: String,
    signer: JWSSigner,
    claims: JWTClaimsSet = claims()
  ): String {
    val jwt = SignedJWT(JWSHeader.Builder(algorithm).keyID(kid).build(), claims)
    jwt.sign(signer)
    return jwt.serialize()
  }

  private fun rs256Token(
    key: RSAKey = rsaKey,
    kid: String = key.keyID,
    claims: JWTClaimsSet = claims()
  ): String = sign(JWSAlgorithm.RS256, kid, RSASSASigner(key), claims)

  private fun es256Token(
    key: ECKey = ecKey,
    kid: String = key.keyID,
    claims: JWTClaimsSet = claims()
  ): String = sign(JWSAlgorithm.ES256, kid, ECDSASigner(key), claims)

  /** The header and the payload of a compact token, for a header that no signer makes. */
  private fun unsignedToken(header: Map<String, Any?>): String = unsignedToken(mapper.writeValueAsString(header))

  private fun unsignedToken(headerJson: String): String = "${Base64URL.encode(headerJson)}.${Base64URL.encode(claims().toString())}"

  /** A compact token with [header], signed by [key] with the JCA algorithm [jcaAlgorithm]. */
  private fun signedBy(
    key: PrivateKey,
    jcaAlgorithm: String,
    header: Map<String, Any?>
  ): String = signedBy(key, jcaAlgorithm, mapper.writeValueAsString(header))

  /** A compact token with the header text [headerJson], signed by [key] with the JCA algorithm [jcaAlgorithm]. */
  private fun signedBy(
    key: PrivateKey,
    jcaAlgorithm: String,
    headerJson: String
  ): String {
    val unsigned = unsignedToken(headerJson)
    val signature =
      Signature.getInstance(jcaAlgorithm).run {
        initSign(key)
        update(unsigned.toByteArray(Charsets.US_ASCII))
        sign()
      }
    return "$unsigned.${Base64URL.encode(signature)}"
  }

  private fun signatureOf(token: String): ByteArray = Base64URL(token.split(".")[2]).decode()

  private fun withSignature(
    token: String,
    change: (ByteArray) -> ByteArray
  ): String {
    val (header, payload) = token.split(".")
    return "$header.$payload.${Base64URL.encode(change(signatureOf(token)))}"
  }

  private fun flipBit(
    bytes: ByteArray,
    index: Int
  ): ByteArray = bytes.copyOf().also { it[index] = (it[index].toInt() xor 1).toByte() }

  private fun pem(der: ByteArray): ByteArray {
    val body = Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(der)
    return "-----BEGIN PUBLIC KEY-----\n$body\n-----END PUBLIC KEY-----\n".toByteArray()
  }

  private fun publicJwk(key: JWK): Map<String, Any?> = key.toPublicJWK().toJSONObject()

  /** The RSA key with the alg and use members that the WorkOS JWKS has. */
  private fun rsaJwk(): Map<String, Any?> = publicJwk(rsaKey) + mapOf("alg" to "RS256", "use" to "sig")

  private fun ecJwk(): Map<String, Any?> = publicJwk(ecKey) + mapOf("alg" to "ES256", "use" to "sig")

  /** An Ed25519 public key. The last 32 bytes of the X.509 form are the raw key. */
  private fun okpJwk(): Map<String, Any?> {
    val rawKey = okpKeyPair.public.encoded.let { it.copyOfRange(it.size - 32, it.size) }
    return mapOf(
      "kty" to "OKP",
      "crv" to "Ed25519",
      "kid" to "okp_key",
      "alg" to "EdDSA",
      "use" to "sig",
      "x" to Base64URL.encode(rawKey).toString()
    )
  }

  /** An ML-DSA-44 entry in the AKP form. The pub member is random bytes of the correct length. */
  private fun akpJwk(): Map<String, Any?> =
    mapOf(
      "kty" to "AKP",
      "alg" to "ML-DSA-44",
      "kid" to "akp_key",
      "use" to "sig",
      "pub" to Base64URL.encode(randomBytes(1312)).toString()
    )

  private fun unknownJwk(): Map<String, Any?> =
    mapOf(
      "kty" to "FUTURE",
      "alg" to "FUTURE-512",
      "kid" to "future_key",
      "use" to "sig",
      "n" to 12345,
      "params" to mapOf("values" to listOf(1, 2, 3))
    )

  /** A JWKS document. An entry that is not a map is not a key. */
  private fun jwks(vararg keys: Any?): String = mapper.writeValueAsString(mapOf("keys" to keys.toList()))

  private fun hex(text: String): ByteArray = HexFormat.of().parseHex(text)

  private fun randomBytes(size: Int): ByteArray = ByteArray(size).also { SecureRandom().nextBytes(it) }

  companion object {
    private val hmacAlgorithms = listOf(JWSAlgorithm.HS256, JWSAlgorithm.HS384, JWSAlgorithm.HS512)
    private val rsaKey: RSAKey = RSAKeyGenerator(2048).keyID("rsa_key").generate()
    private val ecKey: ECKey = ECKeyGenerator(Curve.P_256).keyID("ec_key").generate()
    private val p384Key: ECKey = ECKeyGenerator(Curve.P_384).keyID("p384_key").generate()
    private val p521Key: ECKey = ECKeyGenerator(Curve.P_521).keyID("p521_key").generate()
    private val okpKeyPair: KeyPair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
  }
}
