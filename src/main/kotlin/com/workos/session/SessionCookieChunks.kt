// @oagen-ignore-file
// Hand-maintained helpers that keep one sealed session in more than one
// cookie. The functions are pure: they do no I/O, and they need no client.
package com.workos.session

import java.nio.CharBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.util.Collections

/**
 * The default for the `maxCookieSize` parameter of [splitSessionCookie], in
 * bytes.
 *
 * A browser does not store a cookie that is larger than 4096 bytes. The
 * default keeps 160 bytes for the attributes of the cookie.
 */
const val DEFAULT_MAX_COOKIE_SIZE: Int = 3936

/**
 * The result of [splitSessionCookie].
 *
 * Write each cookie of [cookies]. Delete each cookie of [staleNames] in the
 * same response.
 */
data class SplitSessionCookieResult(
  /**
   * The cookies to write. Each pair has the name and the value of one cookie.
   * The chunk cookies come first, and the head cookie is the last element.
   */
  val cookies: List<Pair<String, String>>,
  /**
   * The names of the cookies to delete. The request has these cookies of the
   * session, and the new session does not use them.
   */
  val staleNames: List<String>
)

/**
 * Splits a sealed session into cookies that a browser can store.
 *
 * A browser does not store a cookie that is larger than 4096 bytes. A sealed
 * session with a large access token (for example, a token with many claims)
 * can be larger. This function gives the cookies that hold one sealed session.
 * The function is pure: it does no I/O, and it needs no client. It does not
 * seal, unseal or verify the session.
 *
 * The head cookie has the name [name]. A valid name is not empty. Each
 * character of a valid name is an ASCII letter, an ASCII digit or one of
 * ``!#&'*+-.^_`|~``.
 *
 * If the session fits in one cookie, the head cookie has [value], and it is
 * the only cookie. If the session does not fit, the chunk cookies `name_0`,
 * `name_1` and so on have the parts of [value]. The head cookie then has the
 * marker `chunks-N-T`. `N` is the count of the chunk cookies. `T` is the
 * first 16 hexadecimal characters of the SHA-256 digest of [value].
 *
 * The size of a cookie is the size of its name, the `=` and its value. A
 * character that is not an ASCII letter, an ASCII digit, `-`, `_` or `.`
 * counts as 3 bytes. A framework can write such a character in the
 * percent-encoded form. The size is thus an upper limit.
 *
 * Example of the write path with Ktor, after a sign-in:
 *
 * ```kotlin
 * val sealed = workos.session.sealAuthResponse(response, cookiePassword)
 * val existingNames = call.request.cookies.rawCookies.keys
 * val split =
 *   try {
 *     splitSessionCookie("wos-session", sealed, existingNames, maxTotalSize = 6000)
 *   } catch (_: IllegalArgumentException) {
 *     null
 *   }
 * // If the function throws, write no session cookie.
 * // After a sign-in, delete the cookies of the earlier session.
 * val deleteNames = split?.staleNames ?: sessionCookieNames("wos-session", existingNames)
 * for (deleteName in deleteNames) {
 *   call.response.cookies.append(Cookie(deleteName, "", expires = GMTDate.START, path = "/", secure = true))
 * }
 * val sameSite = mapOf("SameSite" to "Lax")
 * for ((cookieName, cookieValue) in split?.cookies.orEmpty()) {
 *   call.response.cookies.append(
 *     Cookie(cookieName, cookieValue, path = "/", secure = true, httpOnly = true, extensions = sameSite)
 *   )
 * }
 * ```
 *
 * From Java, the functions are static methods of the class
 * `SessionCookieChunksKt`. A `null` argument from Java gives a
 * `NullPointerException`.
 *
 * **Limits.** This function does not make the session smaller. The browser
 * sends all cookies of the session in one `Cookie` request header. The server
 * sends each cookie in one `Set-Cookie` response header. A server or a proxy
 * can have a limit for the size of these headers.
 *
 * A request above the limit fails before the application runs. The
 * application then cannot delete the cookies. The check of [maxTotalSize]
 * prevents this condition.
 *
 * **How to find [maxTotalSize].** Use the smaller of these two numbers:
 * - The request limit. This is the limit of the server and of each proxy for
 *   the request headers, minus the size of the other request headers and
 *   cookies. Subtract 2 bytes for the separator between the session cookies
 *   and the other cookies. If the limit counts the full header line, also
 *   subtract the 8 bytes of `Cookie: `. In that case, subtract the 2 bytes
 *   of the line end too.
 * - The response limit. This is the limit of the server and of each proxy for
 *   the response headers, minus the size of the other response headers.
 *   Subtract 174 bytes more for each cookie of the session: `Set-Cookie: `,
 *   the line end and 160 bytes of attributes. Each cookie that the response
 *   deletes adds one more `Set-Cookie` header. The count of the stale names
 *   follows the cookies of the request.
 *
 * Get each limit from the documentation of the server: the name of the
 * setting and its default. Do not get a limit from a quick test on one
 * machine. For example, the Netty engine of Ktor 3.6.2 has the setting
 * `maxHeaderSize`. Its default is 8192 bytes for all header lines of one
 * request. The cookie size is an upper limit. Do not increase [maxTotalSize]
 * for that reason.
 *
 * **Stale cookies.** Delete each cookie of
 * [SplitSessionCookieResult.staleNames] in the same response that writes the
 * cookies. There are two reasons:
 * - Size. The check of [maxTotalSize] counts only the cookies of the result.
 *   If stale chunk cookies stay, the next `Cookie` header can be larger than
 *   the limit of the server.
 * - An earlier session. Stale chunk cookies can be a full copy of the earlier
 *   sealed session. If the browser later has a head cookie with the marker
 *   of that session, [joinSessionCookie] then gives the earlier session.
 *
 * **Errors.** When this function throws, write no session cookie. The browser
 * then keeps the cookies of the earlier session, and [joinSessionCookie]
 * gives the earlier value.
 *
 * After a new sign-in, delete the cookies that [sessionCookieNames] gives. The
 * earlier session can be the session of a different user. In each other case,
 * the application must keep the earlier session or delete those cookies.
 * After the deletion, the user must sign in again.
 *
 * **Cookie attributes.** This function sets no cookie attributes. Write each
 * cookie of the session with the same attributes: `Path`, `Domain`, `Secure`,
 * `HttpOnly`, `SameSite` and the lifetime. Delete a stale cookie with the
 * same `Path` and `Domain`. Set `Secure` in each deletion too. A browser
 * ignores a deletion with no `Secure` attribute if the cookie name starts
 * with `__Host-` or `__Secure-`.
 *
 * The attributes of one cookie must fit in 160 bytes. If they are larger,
 * decrease [maxCookieSize] by the difference.
 *
 * Do not use other cookies with the names `name_0`, `name_1` and so on.
 *
 * If the browser has two full sets of session cookies with different `Path`
 * or `Domain` attributes, it can send each name two times. The framework then
 * selects one value for each name, as it does for one cookie.
 *
 * **Two responses at the same time.** Two responses to requests that the
 * browser sent at the same time can leave cookies of two sessions.
 * [joinSessionCookie] then gives one full session or `null`. It never gives a
 * mix of two sessions. If the result is `null`, the user must sign in again.
 *
 * **Deploy sequence** for an application with more than one instance:
 * 1. Deploy a version that reads with [joinSessionCookie] and that writes one
 *    cookie only. In each response that writes or deletes the session
 *    cookie, this version also deletes each other cookie that
 *    [sessionCookieNames] gives for the request. The logout is such a
 *    response.
 * 2. When each instance runs that version, deploy the version that writes
 *    with [splitSessionCookie].
 *
 * An instance of an earlier version cannot read a session in chunk cookies.
 * It reads the marker as the sealed session, and the unseal function refuses
 * the marker.
 *
 * **Rollback hazard.** A version that does not delete the chunk cookies
 * writes the head cookie and leaves them. The `Cookie` header can then be
 * larger than the limit of the server. Roll back only to the version of
 * step 1. That version deletes the chunk cookies when it writes the head
 * cookie.
 *
 * @param name the name of the head cookie. It must be a valid name.
 * @param value the sealed session, as [Session.sealAuthResponse],
 *   [Session.sealData] or [Iron.seal] gives it. It must not be empty. Each
 *   character must be a cookie-value character of RFC 6265. It must not have
 *   the form of a marker.
 * @param existingNames the names of all cookies of the request. An element
 *   that is `null` or that is not a `String` has no effect. Java code can
 *   give such an element.
 * @param maxTotalSize the largest size, in bytes, that all cookies of the
 *   session can have together in one `Cookie` header. The size includes
 *   2 bytes for the separator between two cookies.
 * @param maxCookieSize the largest size of one cookie, in bytes. The
 *   function accepts a number above 4096, but a browser does not store a
 *   cookie of that size.
 * @return the cookies to write and the names of the cookies to delete.
 * @throws IllegalArgumentException if [name] or [value] is not valid. The
 *   same exception occurs if [maxCookieSize] is too small or if [value] needs
 *   more than 999 chunk cookies. It also occurs if the cookies together are
 *   larger than [maxTotalSize].
 */
@JvmOverloads
fun splitSessionCookie(
  name: String,
  value: String,
  existingNames: Iterable<String>,
  maxTotalSize: Int,
  maxCookieSize: Int = DEFAULT_MAX_COOKIE_SIZE
): SplitSessionCookieResult {
  requireCookieName(name)
  requireSealedValue(value)
  // The sizes are Long values, so that no Int argument causes an overflow.
  val nameWeight = weightOf(name)
  val cookies = ArrayList<Pair<String, String>>()
  var totalSize = nameWeight + 1 + weightOf(value)
  if (totalSize <= maxCookieSize) {
    cookies.add(name to value)
  } else {
    totalSize = 0
    var position = 0
    while (position < value.length) {
      val index = cookies.size
      require(index < MAX_CHUNKS) { "value needs more than $MAX_CHUNKS chunk cookies" }
      val chunkName = name + CHUNK_SEPARATOR + index
      val capacity = maxCookieSize - weightOf(chunkName) - 1
      var used = 0L
      var end = position
      while (end < value.length) {
        val step = weightOf(value[end])
        if (used + step > capacity) break
        used += step
        end++
      }
      require(end > position) { "maxCookieSize is too small for a chunk cookie" }
      cookies.add(chunkName to value.substring(position, end))
      totalSize += weightOf(chunkName) + 1 + used + COOKIE_SEPARATOR_SIZE
      position = end
    }
    val marker = MARKER_PREFIX + cookies.size + "-" + tagOf(value.toByteArray(Charsets.US_ASCII))
    val headSize = nameWeight + 1 + weightOf(marker)
    require(headSize <= maxCookieSize) { "maxCookieSize is too small for the head cookie" }
    cookies.add(name to marker)
    totalSize += headSize
  }
  require(totalSize <= maxTotalSize) { "the cookies of the session are larger than maxTotalSize" }
  val written = cookies.mapTo(HashSet()) { it.first }
  return SplitSessionCookieResult(
    cookies = Collections.unmodifiableList(cookies),
    staleNames = sessionNames(name, existingNames, written)
  )
}

/**
 * Gives the sealed session that the cookies of a request hold.
 *
 * This function reads the head cookie [name]. If its value is a marker
 * `chunks-N-T`, the function reads the chunk cookies `name_0` to `name_N-1`
 * and puts their values together. The result is `null` if the head cookie or
 * one of these chunk cookies is absent or empty. The result is also `null` if
 * the digest of the full value does not agree with `T`. If the head value is
 * not a marker, the head value is the result.
 *
 * [cookies] must have the decoded cookie values. This function cannot detect
 * a value that is in the percent-encoded form. Write and read the cookies
 * with the cookie functions of one framework. The write and the read then
 * use the same encoding.
 *
 * With Ktor, `call.request.cookies[name]` gives the decoded value. The map
 * `call.request.cookies.rawCookies` has the values as the browser sent them.
 * Do not give that map to this function. With Ktor, use the overload that
 * takes a function.
 *
 * In Ktor 3.6.2, `call.request.cookies[name]` throws
 * `io.ktor.http.URLDecodeException` for a value with a percent sequence that
 * is not valid (for example, `%zz`). A cookie value comes from the browser,
 * so a request can have such a value. Catch that exception in the function
 * that reads the cookie. Give `null` for that cookie.
 *
 * Example of the read path with Ktor:
 *
 * ```kotlin
 * val sealed =
 *   joinSessionCookie("wos-session") { cookieName ->
 *     try {
 *       call.request.cookies[cookieName]
 *     } catch (_: URLDecodeException) {
 *       null
 *     }
 *   }
 * val result = workos.session.authenticateWithSessionCookie(sealed, cookiePassword)
 * ```
 *
 * This function does not unseal or verify the session. The digest `T` is not
 * a signature. It only shows that the chunk cookies and the head cookie are
 * of one session.
 *
 * Give the result to [Session.authenticateWithSessionCookie]. That function
 * unseals the session and verifies the access token: its signature and its
 * expiration. [Session.unsealData] and [Iron.unseal] only unseal. They do not
 * verify the access token.
 *
 * The content of [cookies] comes from the browser. This overload throws no
 * exception for any content of [cookies]. A value that is `null` or that is
 * not a `String` is the same as an absent cookie. Java code can give such a
 * value. The overload that takes a function does not catch an exception of
 * that function.
 *
 * From Java, `HttpServletRequest.getCookies()` gives `null` for a request
 * with no cookie. Give an empty map for such a request.
 *
 * @param name the name of the head cookie. It must be a valid name, as
 *   [splitSessionCookie] defines it.
 * @param cookies the decoded cookies of the request: each key is a cookie
 *   name, and its value is the cookie value.
 * @return the sealed session, or `null` if the cookies do not hold one full
 *   session.
 * @throws IllegalArgumentException if [name] is not valid.
 */
fun joinSessionCookie(
  name: String,
  cookies: Map<String, String>
): String? {
  // Java code can give a map with a value that is null or that is not a String.
  val values: Map<String, Any?> = cookies
  return joinCookies(name) { cookieName -> values[cookieName] }
}

/**
 * Gives the sealed session that the cookies of a request hold. This overload
 * reads each cookie with [readCookie].
 *
 * This function calls [readCookie] for the head cookie [name]. If the head
 * value is a marker `chunks-N-T`, it then calls [readCookie] for the chunk
 * cookies `name_0` to `name_N-1`, in this sequence. It stops at the first
 * chunk cookie that is absent or empty. For the values that [readCookie]
 * gives, each other rule is the same as for the overload that takes a map.
 *
 * This function does not catch an exception that [readCookie] throws. The
 * exception goes to the caller, and this function reads no more cookies.
 * [readCookie] must give `null` for a cookie value that it cannot decode.
 * Such a cookie is then the same as an absent cookie.
 *
 * [readCookie] must give the decoded value of a cookie. With Ktor,
 * `call.request.cookies[name]` gives the decoded value. In Ktor 3.6.2, it
 * throws `io.ktor.http.URLDecodeException` for a value with a percent
 * sequence that is not valid (for example, `%zz`). A cookie value comes from
 * the browser, so a request can have such a value. Catch that exception in
 * [readCookie]. Give `null` for that cookie.
 *
 * Example of the read path with Ktor:
 *
 * ```kotlin
 * val sealed =
 *   joinSessionCookie("wos-session") { cookieName ->
 *     try {
 *       call.request.cookies[cookieName]
 *     } catch (_: URLDecodeException) {
 *       null
 *     }
 *   }
 * val result = workos.session.authenticateWithSessionCookie(sealed, cookiePassword)
 * ```
 *
 * @param name the name of the head cookie. It must be a valid name, as
 *   [splitSessionCookie] defines it.
 * @param readCookie a function that gives the decoded value of the cookie
 *   with the given name. It gives `null` if the request does not have that
 *   cookie, or if it cannot decode the value of that cookie.
 * @return the sealed session, or `null` if the cookies do not hold one full
 *   session.
 * @throws IllegalArgumentException if [name] is not valid.
 */
fun joinSessionCookie(
  name: String,
  readCookie: (String) -> String?
): String? {
  // Java code can give a function whose result is not a String.
  val read: (String) -> Any? = readCookie
  return joinCookies(name, read)
}

/**
 * Gives the names of all cookies of the session, for a logout.
 *
 * The result has each element of [existingNames] that is a cookie name of
 * the session. A cookie name of the session is [name], or [name], then `_`,
 * then one or more ASCII digits. The names are in the sequence of
 * [existingNames], and each name occurs one time.
 *
 * Example of the logout with Ktor:
 *
 * ```kotlin
 * for (cookieName in sessionCookieNames("wos-session", call.request.cookies.rawCookies.keys)) {
 *   call.response.cookies.append(Cookie(cookieName, "", expires = GMTDate.START, path = "/", secure = true))
 * }
 * ```
 *
 * Delete each cookie with the same `Path` and `Domain` that the application
 * used when it wrote the cookie. Set `Secure` in each deletion too.
 *
 * @param name the name of the head cookie. It must be a valid name, as
 *   [splitSessionCookie] defines it.
 * @param existingNames the names of all cookies of the request. An element
 *   that is `null` or that is not a `String` has no effect. Java code can
 *   give such an element.
 * @return the cookie names of the session that the request has.
 * @throws IllegalArgumentException if [name] is not valid.
 */
fun sessionCookieNames(
  name: String,
  existingNames: Iterable<String>
): List<String> {
  requireCookieName(name)
  return sessionNames(name, existingNames, emptySet())
}

private const val MAX_CHUNKS = 999
private const val CHUNK_SEPARATOR = "_"
private const val MARKER_PREFIX = "chunks-"
private const val MARKER_COUNT_DIGITS = 3
private const val TAG_LENGTH = 16
private const val NOT_A_MARKER = 0
private const val HEX_DIGITS = "0123456789abcdef"

// The size of the text "; " between two cookies in a `Cookie` header.
private const val COOKIE_SEPARATOR_SIZE = 2

// The cookie-name characters of RFC 6265 that are not letters or digits,
// without `$` and `%`. Some cookie readers change a name that has `$` or `%`.
private const val NAME_PUNCTUATION = "!#&'*+-.^_`|~"

private fun isAsciiLetter(char: Char): Boolean = char in 'A'..'Z' || char in 'a'..'z'

private fun isAsciiDigit(char: Char): Boolean = char in '0'..'9'

// The cookie-value characters of RFC 6265: printable ASCII without the space,
// `"`, `,`, `;` and `\`.
private fun isCookieValueChar(char: Char): Boolean =
  char == '!' || char in '#'..'+' || char in '-'..':' || char in '<'..'[' || char in ']'..'~'

// A framework can write each other character as 3 bytes (the percent-encoded form).
private fun weightOf(char: Char): Int {
  val light = isAsciiLetter(char) || isAsciiDigit(char) || char == '-' || char == '_' || char == '.'
  return if (light) 1 else 3
}

private fun weightOf(text: String): Long {
  var total = 0L
  for (char in text) total += weightOf(char)
  return total
}

private fun requireCookieName(name: String) {
  require(name.isNotEmpty()) { "name must not be empty" }
  require(name.all { isAsciiLetter(it) || isAsciiDigit(it) || NAME_PUNCTUATION.indexOf(it) >= 0 }) {
    "name has a character that is not valid in the name of a session cookie"
  }
}

private fun requireSealedValue(value: String) {
  require(value.isNotEmpty()) { "value must not be empty" }
  require(value.all(::isCookieValueChar)) { "value has a character that is not valid in a cookie value" }
  require(markerCount(value) == NOT_A_MARKER) { "value must not have the form of a chunk marker" }
}

// Gives N of the marker `chunks-N-T`, or NOT_A_MARKER if the text is not a
// marker. N has 1 to 3 ASCII digits and does not start with `0`. T has 16
// characters of `0` to `9` and `a` to `f`. The comparison is exact.
private fun markerCount(text: String): Int {
  val shortest = MARKER_PREFIX.length + 1 + 1 + TAG_LENGTH
  if (text.length < shortest || text.length >= shortest + MARKER_COUNT_DIGITS) return NOT_A_MARKER
  if (!text.startsWith(MARKER_PREFIX)) return NOT_A_MARKER
  val tagStart = text.length - TAG_LENGTH
  if (text[tagStart - 1] != '-') return NOT_A_MARKER
  val digits = text.substring(MARKER_PREFIX.length, tagStart - 1)
  if (digits[0] == '0' || !digits.all(::isAsciiDigit)) return NOT_A_MARKER
  for (index in tagStart until text.length) {
    if (text[index] !in '0'..'9' && text[index] !in 'a'..'f') return NOT_A_MARKER
  }
  return digits.toInt()
}

// Gives T of a marker `chunks-N-T`.
private fun markerTag(marker: String): String = marker.substring(marker.length - TAG_LENGTH)

// Gives the UTF-8 form of the text, or null if the text has no UTF-8 form (a
// surrogate with no pair).
private fun utf8OrNull(text: String): ByteArray? {
  val encoder =
    Charsets.UTF_8
      .newEncoder()
      .onMalformedInput(CodingErrorAction.REPORT)
      .onUnmappableCharacter(CodingErrorAction.REPORT)
  return try {
    val buffer = encoder.encode(CharBuffer.wrap(text))
    ByteArray(buffer.remaining()).also { buffer.get(it) }
  } catch (_: CharacterCodingException) {
    null
  }
}

// The first 16 characters of the lowercase hexadecimal SHA-256 digest.
private fun tagOf(bytes: ByteArray): String {
  val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
  val tag = StringBuilder(TAG_LENGTH)
  for (index in 0 until TAG_LENGTH / 2) {
    val byte = digest[index].toInt() and 0xff
    tag.append(HEX_DIGITS[byte ushr 4]).append(HEX_DIGITS[byte and 0x0f])
  }
  return tag.toString()
}

// True for `name`, and for `name`, then `_`, then one or more ASCII digits.
// The comparison is exact. No regular expression has the name as a part.
private fun isSessionCookieName(
  name: String,
  candidate: String
): Boolean {
  if (candidate == name) return true
  val digitsStart = name.length + CHUNK_SEPARATOR.length
  if (candidate.length <= digitsStart) return false
  if (!candidate.startsWith(name) || !candidate.startsWith(CHUNK_SEPARATOR, name.length)) return false
  for (index in digitsStart until candidate.length) {
    if (!isAsciiDigit(candidate[index])) return false
  }
  return true
}

// The cookie names of the session in `existingNames` that are not in
// `written`, in the sequence of the first occurrence, one time each.
private fun sessionNames(
  name: String,
  existingNames: Iterable<String>,
  written: Set<String>
): List<String> {
  // Java code can give an element that is null or that is not a String.
  val elements: Iterable<Any?> = existingNames
  val names = LinkedHashSet<String>()
  for (element in elements) {
    if (element is String && element !in written && isSessionCookieName(name, element)) names.add(element)
  }
  return Collections.unmodifiableList(ArrayList(names))
}

private fun joinCookies(
  name: String,
  read: (String) -> Any?
): String? {
  requireCookieName(name)
  val head = read(name) as? String
  if (head.isNullOrEmpty()) return null
  // A head value that is not a marker is the result as it is.
  val count = markerCount(head)
  if (count == NOT_A_MARKER) return head
  val joined = StringBuilder()
  for (index in 0 until count) {
    val part = read(name + CHUNK_SEPARATOR + index) as? String
    if (part.isNullOrEmpty()) return null
    joined.append(part)
  }
  val text = joined.toString()
  val bytes = utf8OrNull(text) ?: return null
  // The time of MessageDigest.isEqual does not depend on the position of the
  // first different byte.
  val expected = markerTag(head).toByteArray(Charsets.US_ASCII)
  if (!MessageDigest.isEqual(tagOf(bytes).toByteArray(Charsets.US_ASCII), expected)) return null
  return text
}
