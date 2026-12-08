// @oagen-ignore-file
// Hand-maintained. `WorkOS.kt` is generated, so this accessor is an extension
// function in a file of its own instead of a member of the class.
package com.workos

/**
 * The API key of this client, for a request that sends it as `client_secret`:
 * the sign-in calls on `/user_management/authenticate` and the SSO token
 * exchange on `/sso/token`. Generated code that fills `client_secret` calls
 * this instead of reading [WorkOS.apiKey].
 *
 * A client built with an API key gets the key. A client with no API key,
 * such as a [PublicClient], gets `null`: it has no secret, and a request body
 * leaves out a `null` value, so the request has no `client_secret` field. An
 * empty string would be sent as the secret.
 *
 * Hidden from Java.
 *
 * @param method the name of the calling method.
 * @return the API key, or `null` when the client has none to send.
 */
@JvmSynthetic
@Suppress("UNUSED_PARAMETER")
internal fun WorkOS.clientSecret(method: String): String? = if (apiKey.isNotBlank()) apiKey else null
