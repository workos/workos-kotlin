// @oagen-ignore-file
package com.workos.workloadidentity

import com.workos.WorkOS
import com.workos.common.http.CredentialRecovery
import com.workos.common.http.CredentialSnapshot
import com.workos.common.http.Credentials
import com.workos.common.http.RetryConfig
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** The time a request gets on any client: the call timeout of the default client of [WorkOS]. */
private const val REQUEST_TIMEOUT_MILLIS = 30_000L

/**
 * Call timeout of the default client. A call on this client can wait for a
 * token exchange first, and OkHttp's call timeout includes that wait. The
 * default is therefore the deadline of an exchange and then the time a
 * request gets on any client.
 *
 * With a call timeout equal to the deadline, a caller that starts an exchange
 * stops a moment before the exchange fails, because the clock of the call
 * starts first. The caller then gets a timeout, which says nothing about the
 * exchange and which the API client tries again. With this default, an
 * exchange that stalls ends at its own deadline, and the caller gets its
 * error.
 */
private const val DEFAULT_CALL_TIMEOUT_MILLIS = EXCHANGE_DEADLINE_MILLIS + REQUEST_TIMEOUT_MILLIS

/**
 * Entry point for clients that authenticate with workload identity instead
 * of an API key.
 */
object WorkloadIdentity {
  /**
   * Build a [WorkOS] client that authenticates every request with
   * [credentials].
   *
   * Kotlin usage:
   * ```kotlin
   * val workos = WorkloadIdentity.client(credentials)
   * ```
   *
   * Java usage:
   * ```java
   * WorkOS workos = WorkloadIdentity.client(credentials);
   * ```
   *
   * The factory takes no API key, and the client never sends one: its
   * `apiKey` is empty, and `WORKOS_API_KEY` is not read. A failure to obtain
   * a credential surfaces as an error; nothing falls back to a key. Methods
   * that send the API key as a `client_secret`, such as the SSO and User
   * Management code exchanges, therefore cannot be used on this client.
   *
   * A request that passes its own key or access token through
   * [com.workos.common.http.RequestOptions.apiKey] or a per-operation access
   * token is sent with that value, as on any client.
   *
   * @param credentials the credentials to authenticate with, normally a [WorkloadIdentityCredentials].
   * @param clientId optional WorkOS client ID, as on [WorkOS].
   * @param apiBaseUrl base URL for all API requests.
   * @param httpClient the OkHttp client to build on. Its settings and interceptors are kept;
   *   the credentials are added to a copy, so the client passed in is not changed. The token
   *   exchange does not use it: if the token endpoint needs the same proxy or TLS settings,
   *   also pass the client as the `httpClient` of [WorkloadIdentityCredentials]. When left out,
   *   a call gets 60 seconds: 30 for a token exchange, when the call must wait for one, and the
   *   30 that a request gets on any client. A client passed in keeps its own call timeout, which
   *   includes the wait for a token exchange. If that timeout is 30 seconds or less, a call can
   *   end with a timeout before an exchange that stalls reports its own error.
   * @param retryConfig retry policy applied to transient HTTP failures.
   */
  @JvmStatic
  @JvmOverloads
  fun client(
    credentials: Credentials,
    clientId: String? = null,
    apiBaseUrl: String = WorkOS.DEFAULT_BASE_URL,
    httpClient: OkHttpClient? = null,
    retryConfig: RetryConfig = RetryConfig.DEFAULT
  ): WorkOS {
    val base =
      httpClient
        ?: OkHttpClient
          .Builder()
          .callTimeout(DEFAULT_CALL_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
          .build()
    return WorkOS(
      apiKey = "",
      clientId = clientId,
      apiBaseUrl = apiBaseUrl,
      httpClient = base.newBuilder().addInterceptor(CredentialsInterceptor(credentials)).build(),
      retryConfig = retryConfig
    )
  }
}

/**
 * Sets the credential headers on every HTTP attempt and recovers once from a
 * 401.
 *
 * [com.workos.common.http.BaseClient] makes a new OkHttp call for each retry
 * attempt, so this interceptor runs once per attempt. The single recovery a
 * logical request is allowed lives in the [CredentialRecovery] tag that
 * `BaseClient` attaches to every attempt, not here.
 */
internal class CredentialsInterceptor(
  private val credentials: Credentials
) : Interceptor {
  override fun intercept(chain: Interceptor.Chain): Response {
    val request = chain.request()
    val recovery = request.tag(CredentialRecovery::class.java) ?: CredentialRecovery(authorizationOverridden = false)
    // A per-request key or access token keeps its precedence and is not
    // recoverable: the request goes out exactly as it was built.
    if (recovery.authorizationOverridden) return chain.proceed(request)

    val startedAt = System.nanoTime()
    val call = chain.call()

    val snapshot = resolve(call, startedAt)
    val response = chain.proceed(request.with(snapshot))
    val recoverable =
      response.code == 401 &&
        snapshot.recoverable &&
        !recovery.used &&
        request.body?.isOneShot() != true
    if (!recoverable) return response

    // Invalidate the generation this attempt used, never "the current one",
    // then send the same request again: same body, same idempotency key.
    recovery.used = true
    response.close()
    credentials.invalidate(snapshot.generation)
    return chain.proceed(request.with(resolve(call, startedAt)))
  }

  /**
   * Resolve within the time that the call has left. OkHttp cancels the call
   * at the end of that time but cannot wake a thread that waits for an
   * exchange, so the wait has its limit here. A timeout or an interrupt
   * becomes the I/O failure OkHttp itself raises for them.
   *
   * The wait is never longer than the time that the call has left, also when
   * the exchange is about to reach its own deadline.
   */
  private fun resolve(
    call: Call,
    startedAt: Long
  ): CredentialSnapshot {
    val timeoutMillis = nanosLeft(call, startedAt)?.let { TimeUnit.NANOSECONDS.toMillis(it).coerceAtLeast(0L) }
    return try {
      credentials.resolve(timeoutMillis)
    } catch (e: TimeoutException) {
      throw InterruptedIOException("timeout waiting for workload identity credentials").apply { initCause(e) }
    } catch (e: InterruptedException) {
      Thread.currentThread().interrupt()
      throw InterruptedIOException("interrupted waiting for workload identity credentials").apply { initCause(e) }
    }
  }
}

/**
 * The time that [call] has left, or `null` when it has no limit.
 *
 * A call can have two limits, and OkHttp cancels it at the earlier one. The
 * timeout is a length of time from the start of the call. The deadline is a
 * fixed point in time. [com.workos.common.http.BaseClient] sets the deadline
 * on each retry attempt of a request that has its own timeout, so that all
 * the attempts together get that timeout. The timeout of a retry attempt
 * starts again, thus the deadline is the earlier limit there.
 */
private fun nanosLeft(
  call: Call,
  startedAt: Long
): Long? {
  val limits = call.timeout()
  val now = System.nanoTime()
  val ofTimeout = limits.timeoutNanos().takeIf { it > 0L }?.let { it - (now - startedAt) }
  val ofDeadline = if (limits.hasDeadline()) limits.deadlineNanoTime() - now else null
  return when {
    ofTimeout == null -> ofDeadline
    ofDeadline == null -> ofTimeout
    else -> minOf(ofTimeout, ofDeadline)
  }
}

/** Copy of the request with the snapshot's headers, which replace any header of the same name. */
private fun Request.with(snapshot: CredentialSnapshot): Request {
  val builder = newBuilder()
  snapshot.headers.forEach { (name, value) -> builder.header(name, value) }
  return builder.build()
}
