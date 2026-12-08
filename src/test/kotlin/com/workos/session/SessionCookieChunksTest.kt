// @oagen-ignore-file
package com.workos.session

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTimeout
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.lang.reflect.InvocationTargetException
import java.security.MessageDigest
import java.time.Duration
import java.util.Random

/**
 * Tests for [splitSessionCookie], [joinSessionCookie] and [sessionCookieNames].
 *
 * The file `session-cookie-chunks-cases.json` has the table cases. The member
 * `fn` of a case is the function. A case with the function `split`, `join` or
 * `names` has the arguments in the member `in`. It has the result in the
 * member `expect`, or the member `error` if the function must throw. A case
 * with the function `scenario` has the members `scenario` and `expect`. It is
 * a full sequence: read, write and logout.
 *
 * Some of the other tests make their inputs with a generator that has a fixed seed.
 * No test makes a network call.
 */
class SessionCookieChunksTest {
  // ---------------------------------------------------------------------
  // Table cases
  // ---------------------------------------------------------------------

  @TestFactory
  fun `table cases`(): List<DynamicTest> {
    val cases = loadCases()
    assertEquals(TABLE_CASE_COUNT, cases.size)
    assertEquals(cases.size, cases.map { it["id"].textValue() }.toSet().size)
    return cases.map { case -> DynamicTest.dynamicTest(case["id"].textValue()) { runCase(case) } }
  }

  private fun loadCases(): List<JsonNode> {
    val stream =
      checkNotNull(javaClass.getResourceAsStream("session-cookie-chunks-cases.json")) {
        "the test resource session-cookie-chunks-cases.json is not on the class path"
      }
    return stream.use { ObjectMapper().readTree(it).toList() }
  }

  private fun runCase(case: JsonNode) {
    when (val function = case["fn"].textValue()) {
      "split" -> runSplitCase(case)
      "join" -> runJoinCase(case)
      "names" -> runNamesCase(case)
      "scenario" -> runScenario(case)
      else -> error("unknown function: $function")
    }
  }

  private fun runSplitCase(case: JsonNode) {
    val input = case["in"]
    val name = input["name"].textValue()
    val value = text(input["value"])
    val maxTotalSize = input["max_total_size"].intValue()
    // A case with no max_cookie_size shows the default.
    val maxCookieSize = input["max_cookie_size"]?.intValue()
    val existing = input["existing_names"]
    if (existing.isNull) {
      // Only Java code can give null in place of the names.
      assertTrue(case.has("error"))
      assertNullArgumentFails {
        if (maxCookieSize == null) {
          invokeFacade("splitSessionCookie", SPLIT_DEFAULT_TYPES, name, value, null, maxTotalSize)
        } else {
          invokeFacade("splitSessionCookie", SPLIT_TYPES, name, value, null, maxTotalSize, maxCookieSize)
        }
      }
      return
    }
    val existingNames = names(existing)
    val split = {
      if (maxCookieSize == null) {
        splitSessionCookie(name, value, existingNames, maxTotalSize)
      } else {
        splitSessionCookie(name, value, existingNames, maxTotalSize, maxCookieSize)
      }
    }
    if (case.has("error")) {
      assertThrows(IllegalArgumentException::class.java) { split() }
      return
    }
    val result = split()
    assertEquals(pairs(case["expect"]["cookies"]), result.cookies)
    assertEquals(case["expect"]["stale_names"].map { it.textValue() }, result.staleNames)
  }

  private fun runJoinCase(case: JsonNode) {
    val input = case["in"]
    val name = input["name"].textValue()
    if (input["cookies"].isNull) {
      // Only Java code can give null in place of the cookies.
      assertTrue(case.has("error"))
      assertNullArgumentFails { invokeFacade("joinSessionCookie", JOIN_MAP_TYPES, name, null) }
      assertNullArgumentFails { invokeFacade("joinSessionCookie", JOIN_FUNCTION_TYPES, name, null) }
      return
    }
    val cookies = cookies(input["cookies"])
    if (case.has("error")) {
      assertThrows(IllegalArgumentException::class.java) { joinSessionCookie(name, cookies) }
      assertThrows(IllegalArgumentException::class.java) { joinSessionCookie(name) { cookieName -> cookies[cookieName] } }
      return
    }
    val expected = case["expect"].let { if (it.isNull) null else text(it) }
    assertEquals(expected, join(name, cookies))
  }

  private fun runNamesCase(case: JsonNode) {
    val input = case["in"]
    val name = input["name"].textValue()
    if (input["existing_names"].isNull) {
      // Only Java code can give null in place of the names.
      assertTrue(case.has("error"))
      assertNullArgumentFails { invokeFacade("sessionCookieNames", NAMES_TYPES, name, null) }
      return
    }
    val existingNames = names(input["existing_names"])
    if (case.has("error")) {
      assertThrows(IllegalArgumentException::class.java) { sessionCookieNames(name, existingNames) }
      return
    }
    assertEquals(case["expect"].map { it.textValue() }, sessionCookieNames(name, existingNames))
  }

  // A scenario is the full sequence: read, write with and without the
  // deletion of the stale cookies, and logout.
  private fun runScenario(case: JsonNode) {
    val scenario = case["scenario"]
    val expect = case["expect"]
    val name = scenario["name"].textValue()
    val start = LinkedHashMap<String, String>()
    for (pair in scenario["jar"]) start[pair[0].textValue()] = text(pair[1])
    val value = text(scenario["value"])
    val maxTotalSize = scenario["max_total_size"].intValue()

    assertEquals(expect["join_before"].let { if (it.isNull) null else text(it) }, join(name, start))

    val existingNames = start.keys.toList()
    val result =
      if (scenario.has("max_cookie_size")) {
        splitSessionCookie(name, value, existingNames, maxTotalSize, scenario["max_cookie_size"].intValue())
      } else {
        splitSessionCookie(name, value, existingNames, maxTotalSize)
      }
    assertEquals(pairs(expect["cookies"]), result.cookies)
    assertEquals(expect["stale_names"].map { it.textValue() }, result.staleNames)

    val withoutDelete = LinkedHashMap(start)
    withoutDelete.putAll(result.cookies)
    assertEquals(jar(expect["jar_without_delete"]), withoutDelete)
    assertEquals(text(expect["join"]), join(name, withoutDelete))

    val withDelete = LinkedHashMap(start)
    withDelete.keys.removeAll(result.staleNames.toSet())
    withDelete.putAll(result.cookies)
    assertEquals(jar(expect["jar_with_delete"]), withDelete)
    assertEquals(text(expect["join"]), join(name, withDelete))
    assertEquals(result.cookies.map { it.first }.toSet(), sessionCookieNames(name, withDelete.keys).toSet())

    for (jar in listOf(withoutDelete, withDelete)) {
      val afterLogout = LinkedHashMap(jar)
      afterLogout.keys.removeAll(sessionCookieNames(name, jar.keys).toSet())
      assertEquals(jar(expect["jar_after_logout"]), afterLogout)
      assertNull(join(name, afterLogout))
    }
  }

  // ---------------------------------------------------------------------
  // Properties. Most of these tests use a generator that has a fixed seed.
  // ---------------------------------------------------------------------

  @Test
  fun `round trip - join gives the value that split got`() {
    val seen =
      forEachSplit { sample, result ->
        assertEquals(sample.value, join(sample.name, result.cookies.toMap()), sample.toString())
      }
    assertEnoughSamples(seen)
  }

  @Test
  fun `no earlier session - join gives the new value when the stale cookies stay`() {
    val seen =
      forEachSplit { sample, result ->
        val jar = LinkedHashMap(sample.jar)
        jar.putAll(result.cookies)
        assertEquals(sample.value, join(sample.name, jar), sample.toString())
      }
    assertEnoughSamples(seen)
  }

  @Test
  fun `cleanup - the session cookie names in the jar are the names of the written cookies`() {
    val seen =
      forEachSplit { sample, result ->
        val jar = LinkedHashMap(sample.jar)
        jar.keys.removeAll(result.staleNames.toSet())
        jar.putAll(result.cookies)
        val written = result.cookies.map { it.first }.toSet()
        assertEquals(written, jar.keys.filter { isSessionCookieName(sample.name, it) }.toSet(), sample.toString())
        assertEquals(written, sessionCookieNames(sample.name, jar.keys).toSet(), sample.toString())
        // Each other cookie has no change.
        val others = sample.jar.filterKeys { !isSessionCookieName(sample.name, it) }
        assertEquals(others, jar.filterKeys { it !in written }, sample.toString())
        assertEquals(sample.value, join(sample.name, jar), sample.toString())
      }
    assertEnoughSamples(seen)
  }

  @Test
  fun `size - each cookie and all cookies together obey the limits`() {
    val seen =
      forEachSplit { sample, result ->
        var total = 0L
        for ((index, cookie) in result.cookies.withIndex()) {
          val size = weight(cookie.first) + 1 + weight(cookie.second)
          assertTrue(size <= sample.maxCookieSize, sample.toString())
          total += size + if (index == 0) 0 else 2
        }
        assertTrue(total <= sample.maxTotalSize, sample.toString())
        // The head cookie is the last element, and the chunk cookies have the names name_0, name_1 and so on.
        assertEquals(sample.name, result.cookies.last().first, sample.toString())
        val chunkNames = result.cookies.dropLast(1).map { it.first }
        assertEquals(chunkNames.indices.map { "${sample.name}_$it" }, chunkNames, sample.toString())
      }
    assertEnoughSamples(seen)
  }

  @Test
  fun `small session - a value that fits gives one cookie with the full value`() {
    var fits = 0
    val seen =
      forEachSplit { sample, result ->
        if (weight(sample.name) + 1 + weight(sample.value) <= sample.maxCookieSize) {
          fits++
          assertEquals(listOf(sample.name to sample.value), result.cookies, sample.toString())
        } else {
          assertTrue(result.cookies.size >= 2, sample.toString())
          assertEquals(sample.value, result.cookies.dropLast(1).joinToString("") { it.second }, sample.toString())
        }
      }
    assertEnoughSamples(seen)
    assertTrue(fits >= 200, "only $fits values fit in one cookie")
  }

  @Test
  fun `logout - join gives null after the deletion of the session cookie names`() {
    val seen =
      forEachSplit { sample, result ->
        val withoutDelete = LinkedHashMap(sample.jar)
        withoutDelete.putAll(result.cookies)
        val withDelete = LinkedHashMap(withoutDelete)
        withDelete.keys.removeAll(result.staleNames.toSet())
        for (jar in listOf(sample.jar, withoutDelete, withDelete)) {
          val afterLogout = LinkedHashMap(jar)
          afterLogout.keys.removeAll(sessionCookieNames(sample.name, jar.keys).toSet())
          assertNull(join(sample.name, afterLogout), sample.toString())
          assertEquals(sample.jar.filterKeys { !isSessionCookieName(sample.name, it) }, afterLogout, sample.toString())
        }
      }
    assertEnoughSamples(seen)
  }

  @Test
  fun `split gives a result or an exception for each generated input`() {
    val generator = Generator(SEED)
    var refused = 0
    repeat(SAMPLES) {
      val sample = generator.sample()
      try {
        splitSessionCookie(sample.name, sample.value, sample.existingNames, sample.maxTotalSize, sample.maxCookieSize)
      } catch (_: IllegalArgumentException) {
        refused++
      }
    }
    assertTrue(refused >= 200, "only $refused inputs give the exception")
  }

  @Test
  fun `hostile input - join gives null and does not read more cookies than the marker names`() {
    val tag = tagOf("abc")
    // A marker with no chunk cookie, and a marker with too few chunk cookies.
    assertNull(join("s", mapOf("s" to "chunks-3-$tag")))
    assertNull(join("s", mapOf("s" to "chunks-3-$tag", "s_0" to "a", "s_2" to "c")))

    // 10,000 chunk cookies with no head cookie.
    val orphans = HashMap<String, String>()
    for (index in 0 until 10_000) orphans["s_$index"] = "x"
    assertTimeout(TIME_LIMIT) { assertNull(join("s", orphans)) }
    assertTimeout(TIME_LIMIT) { assertEquals(10_000, sessionCookieNames("s", orphans.keys).size) }

    // The largest count in a marker, with one chunk cookie. The function stops at the first absent chunk cookie.
    val reads = ArrayList<String>()
    val oneChunk = mapOf("s" to "chunks-999-$tag", "s_0" to "abc")
    assertNull(
      joinSessionCookie("s") { cookieName ->
        reads.add(cookieName)
        oneChunk[cookieName]
      }
    )
    assertEquals(listOf("s", "s_0", "s_1"), reads)

    // The largest count with all chunk cookies and a tag of a different value.
    val allChunks = HashMap<String, String>()
    for (index in 0 until 999) allChunks["s_$index"] = "x".repeat(4_000)
    allChunks["s"] = "chunks-999-$tag"
    assertTimeout(TIME_LIMIT) { assertNull(join("s", allChunks)) }

    // Very long names and values.
    val longName = "n".repeat(100_000)
    val longValue = "v".repeat(2_000_000)
    assertTimeout(TIME_LIMIT) {
      assertEquals(longValue, join(longName, mapOf(longName to longValue)))
      assertNull(join("s", mapOf("s" to "chunks-1-$tag", "s_0" to longValue)))
      assertEquals(listOf("s"), sessionCookieNames("s", listOf(longName, "s", longName + "_0")))
      val marker = "chunks-2-" + tagOf(longValue + longValue)
      assertEquals(longValue + longValue, join("s", mapOf("s" to marker, "s_0" to longValue, "s_1" to longValue)))
    }

    // A head value that has the start of a marker and then a long text is a plain value.
    val notMarker = "chunks-" + "9".repeat(1_000_000) + "-$tag"
    assertTimeout(TIME_LIMIT) { assertEquals(notMarker, join("s", mapOf("s" to notMarker))) }
  }

  @Test
  fun `hostile input - a value that is not a String is the same as an absent cookie`() {
    val tag = tagOf("abc")
    for (hostile in listOf<Any?>(null, 7, 1.5, true, listOf("a"), mapOf("k" to "v"), charArrayOf('a'), StringBuilder("a"))) {
      assertNull(join("s", unchecked(mapOf("s" to hostile))))
      assertNull(join("s", unchecked(mapOf("s" to hostile, "s_0" to "abc"))))
      assertNull(join("s", unchecked(mapOf("s" to "chunks-1-$tag", "s_0" to hostile))))
      assertNull(join("s", unchecked(mapOf("s" to "chunks-3-$tag", "s_0" to "a", "s_1" to hostile, "s_2" to "c"))))
      // A cookie that the function does not read has no effect.
      assertEquals("abc", join("s", unchecked(mapOf("s" to "chunks-1-$tag", "s_0" to "abc", "s_1" to hostile))))
      assertEquals("abc", join("s", unchecked(mapOf("s" to "abc", "theme" to hostile))))
    }
  }

  @Test
  fun `orphans - chunk cookies with no head cookie give null`() {
    val generator = Generator(SEED)
    repeat(500) {
      val name = generator.name()
      val jar = LinkedHashMap<String, String>()
      repeat(generator.int(1, 6)) { index -> jar["${name}_$index"] = generator.value(40) }
      assertNull(join(name, jar), jar.toString())
      jar[name] = ""
      assertNull(join(name, jar), jar.toString())
    }
  }

  @Test
  fun `orphans - a head cookie with a plain value and earlier chunk cookies gives the plain value`() {
    val generator = Generator(SEED)
    repeat(500) {
      val name = generator.name()
      val plain = generator.value(60)
      val jar = LinkedHashMap<String, String>()
      repeat(generator.int(1, 6)) { index -> jar["${name}_$index"] = generator.value(40) }
      jar[name] = plain
      assertEquals(plain, join(name, jar), jar.toString())
    }
  }

  @Test
  fun `a name with characters that are special in a regular expression is plain text`() {
    val value = "abcdefghijklmnopqrstuvwxyz0123456789"
    for (name in listOf("a.b", "a*b", "a+b", "^a", "a|b", ".*", ".+", "a.b*c+d^e|f", "s.", "^", "|", "a.*")) {
      // The same name with another character in place of each special character.
      val similar = name.map { if (it in ".*+^|") 'x' else it }.joinToString("")
      val similarNames = listOf(similar, "${similar}_0", "${similar}_1", "x$name", "${name}x_0")
      val result = splitSessionCookie(name, value, similarNames + listOf("${name}_7", name), 1_000_000, weight(name).toInt() + 30)
      assertTrue(result.cookies.size > 2, name)
      assertEquals(listOf("${name}_7"), result.staleNames, name)
      assertEquals(value, join(name, result.cookies.toMap()), name)

      val jar = result.cookies.toMap() + similarNames.associateWith { "other" }
      assertEquals(value, join(name, jar), name)
      assertEquals(result.cookies.map { it.first }.toSet(), sessionCookieNames(name, jar.keys).toSet(), name)
      assertEquals(emptyList<String>(), sessionCookieNames(name, similarNames), name)
      // The chunk cookies of the similar name are not chunk cookies of the name.
      val head = result.cookies.last()
      val wrongChunks = result.cookies.dropLast(1).associate { similar + it.first.substring(name.length) to it.second }
      assertEquals(setOf("${similar}_0", "${similar}_1"), wrongChunks.keys, name)
      assertNull(join(name, wrongChunks + head), name)
    }
  }

  @Test
  fun `a marker and chunk cookies of another value give null`() {
    val generator = Generator(SEED)
    var checked = 0
    repeat(SAMPLES) {
      val name = generator.name()
      val maxCookieSize = weight(name).toInt() + generator.int(30, 60)
      val value = generator.value(300)
      val other = generator.value(300)
      val first = splitOrNull(name, value, maxCookieSize)
      val second = splitOrNull(name, other, maxCookieSize)
      if (first == null || second == null || first.cookies.size < 3 || second.cookies.size < 3 || value == other) return@repeat
      checked++
      val jar = LinkedHashMap(first.cookies.toMap())
      val count = first.cookies.size - 1
      val otherCount = second.cookies.size - 1

      // The head cookie of one session and each chunk cookie of another session.
      val otherChunks = LinkedHashMap(second.cookies.toMap())
      otherChunks[name] = jar.getValue(name)
      assertNull(join(name, otherChunks), "$name $value $other")

      // Chunk cookies of two sessions together.
      val index = generator.int(0, minOf(count, otherCount) - 1)
      val mixed = LinkedHashMap(jar)
      mixed["${name}_$index"] = second.cookies[index].second
      if (mixed != jar) assertNull(join(name, mixed), "$name $value $other $index")

      // One chunk cookie with one different character.
      val changed = LinkedHashMap(jar)
      val chunk = jar.getValue("${name}_$index")
      val position = generator.int(0, chunk.length - 1)
      val replacement = if (chunk[position] == 'A') 'B' else 'A'
      changed["${name}_$index"] = chunk.substring(0, position) + replacement + chunk.substring(position + 1)
      assertNull(join(name, changed), "$name $value $index $position")

      // The correct count with the tag of another value.
      val wrongTag = LinkedHashMap(jar)
      wrongTag[name] = "chunks-$count-${tagOf(other)}"
      assertNull(join(name, wrongTag), "$name $value $other")

      // The correct tag with a count that is too small or too large.
      val tag = tagOf(value)
      if (count > 1) assertNull(join(name, jar + (name to "chunks-${count - 1}-$tag")), "$name $value")
      assertNull(join(name, jar + (name to "chunks-${count + 1}-$tag")), "$name $value")
      assertNull(join(name, jar + (name to "chunks-${count + 1}-$tag") + ("${name}_$count" to "x")), "$name $value")

      // Two chunk cookies in the wrong sequence.
      val swapped = jar + ("${name}_0" to jar.getValue("${name}_1")) + ("${name}_1" to jar.getValue("${name}_0"))
      val swappedValue = (0 until count).joinToString("") { swapped.getValue("${name}_$it") }
      if (swappedValue != value) assertNull(join(name, swapped), "$name $value")

      // The full value and the tag of that value give the value.
      assertEquals(value, join(name, jar), "$name $value")
    }
    assertTrue(checked >= 500, "only $checked samples have chunk cookies")
  }

  // ---------------------------------------------------------------------
  // Texts with no UTF-8 form
  // ---------------------------------------------------------------------

  @Test
  fun `join gives null for a chunk value that has a surrogate with no pair`() {
    val high = "\uD800"
    val low = "\uDC00"
    for (value in listOf(high, low, "ab${high}cd", "$low$high", "\uD83D\uDE00$high", "${high}a", "a$low")) {
      // The tags that an encoder gives when it does not refuse the surrogate.
      val lenient =
        listOf(
          // String.toByteArray writes "?" for a surrogate with no pair.
          sha256Tag(value.toByteArray(Charsets.UTF_8)),
          sha256Tag(value.replace(high, "\uFFFD").replace(low, "\uFFFD").toByteArray(Charsets.UTF_8)),
          sha256Tag(value.replace(high, "").replace(low, "").toByteArray(Charsets.UTF_8)),
          sha256Tag(value.toByteArray(Charsets.UTF_16LE)),
          "0000000000000000"
        )
      for (tag in lenient) {
        assertNull(join("s", mapOf("s" to "chunks-1-$tag", "s_0" to value)), "$tag ${value.length}")
        if (value.length > 1) {
          val jar = mapOf("s" to "chunks-2-$tag", "s_0" to value.substring(0, 1), "s_1" to value.substring(1))
          assertNull(join("s", jar), "$tag ${value.length}")
        }
      }
    }
  }

  @Test
  fun `join examines the full value - a surrogate pair in two chunk cookies gives the value`() {
    val smile = "\uD83D\uDE00"
    val marker = "chunks-2-${tagOf(smile)}"
    assertEquals(smile, join("s", mapOf("s" to marker, "s_0" to smile.substring(0, 1), "s_1" to smile.substring(1))))
    // The same two code units in the other sequence are not a pair.
    assertNull(join("s", mapOf("s" to marker, "s_0" to smile.substring(1), "s_1" to smile.substring(0, 1))))
    // A full value that is not ASCII.
    val text = "\u00E9\u4E2D$smile"
    assertEquals(text, join("s", mapOf("s" to "chunks-3-${tagOf(text)}", "s_0" to "\u00E9", "s_1" to "\u4E2D", "s_2" to smile)))
  }

  @Test
  fun `a plain head value and a name with no UTF-8 form give no exception`() {
    val surrogate = "\uD800"
    assertEquals("a${surrogate}b", join("s", mapOf("s" to "a${surrogate}b")))
    assertEquals(surrogate, join("s", mapOf("s" to surrogate, "s_0" to "a")))
    // A cookie name with no UTF-8 form, with a valid session next to it.
    assertEquals("abc", join("s", mapOf(surrogate to "x", "s_$surrogate" to "y", "s" to "chunks-1-${tagOf("abc")}", "s_0" to "abc")))
    val existingNames = listOf("s_$surrogate", "s_0$surrogate", surrogate, "s_0", "s")
    assertEquals(listOf("s_0", "s"), sessionCookieNames("s", existingNames))
    assertEquals(listOf("s_0"), splitSessionCookie("s", "abc", existingNames, 1_000_000).staleNames)
    // A value with a surrogate is not a valid value for split.
    assertThrows(IllegalArgumentException::class.java) { splitSessionCookie("s", "a$surrogate", emptyList(), 1_000_000) }
  }

  @Test
  fun `a digit that is not ASCII is not a part of a session cookie name or of a marker`() {
    // U+0661 is the Arabic-Indic digit one, and U+FF11 is the fullwidth digit one.
    assertEquals(listOf("s", "s_1"), sessionCookieNames("s", listOf("s", "s_\u0661", "s_\uFF11", "s_1")))
    val notMarker = "chunks-\u0661-${tagOf("a")}"
    assertEquals(notMarker, join("s", mapOf("s" to notMarker, "s_0" to "a")))
  }

  // ---------------------------------------------------------------------
  // Null and elements that are not a String, as Java code can give them
  // ---------------------------------------------------------------------

  @Test
  fun `a null container from Java code fails`() {
    assertNullArgumentFails { invokeFacade("splitSessionCookie", SPLIT_TYPES, "s", "abc", null, 1_000_000, 100) }
    assertNullArgumentFails { invokeFacade("splitSessionCookie", SPLIT_DEFAULT_TYPES, "s", "abc", null, 1_000_000) }
    assertNullArgumentFails { invokeFacade("sessionCookieNames", NAMES_TYPES, "s", null) }
    assertNullArgumentFails { invokeFacade("joinSessionCookie", JOIN_MAP_TYPES, "s", null) }
    assertNullArgumentFails { invokeFacade("joinSessionCookie", JOIN_FUNCTION_TYPES, "s", null) }
    // The same calls with a container give a result.
    val result = invokeFacade("splitSessionCookie", SPLIT_DEFAULT_TYPES, "s", "abc", listOf("s_0"), 1_000_000)
    assertEquals(SplitSessionCookieResult(listOf("s" to "abc"), listOf("s_0")), result)
    assertEquals(listOf("s"), invokeFacade("sessionCookieNames", NAMES_TYPES, "s", listOf("s", "t")))
    assertEquals("abc", invokeFacade("joinSessionCookie", JOIN_MAP_TYPES, "s", mapOf("s" to "abc")))
  }

  @Test
  fun `a null element and an element that is not a String have no effect`() {
    val elements: List<Any?> = listOf(null, 7, "s_0", listOf("s_1"), mapOf("s" to "s"), true, null, "s", "s_1", 1.5, 's')
    val existingNames = uncheckedNames(elements)
    assertEquals(listOf("s_0", "s", "s_1"), sessionCookieNames("s", existingNames))
    assertEquals(listOf("s_0", "s_1"), splitSessionCookie("s", "abc", existingNames, 1_000_000).staleNames)
    assertEquals(emptyList<String>(), sessionCookieNames("s", uncheckedNames(listOf(null, null))))
  }

  @Test
  fun `the function overload reads the head cookie and then the chunk cookies in sequence`() {
    val reads = ArrayList<String>()
    val jar = mapOf("s" to "chunks-3-${tagOf("abc")}", "s_0" to "a", "s_1" to "b", "s_2" to "c", "s_3" to "d", "t" to "x")
    val read = { cookieName: String ->
      reads.add(cookieName)
      jar[cookieName]
    }
    assertEquals("abc", joinSessionCookie("s", read))
    assertEquals(listOf("s", "s_0", "s_1", "s_2"), reads)

    reads.clear()
    assertEquals("plain", joinSessionCookie("s") { cookieName -> reads.add(cookieName).let { "plain" } })
    assertEquals(listOf("s"), reads)

    // A function whose result is not a String, as Java code can give it.
    val notStrings: (String) -> Any? = { cookieName -> if (cookieName == "s") 7 else "a" }
    @Suppress("UNCHECKED_CAST")
    assertNull(joinSessionCookie("s", notStrings as (String) -> String?))
  }

  @Test
  fun `the function overload does not catch an exception of the function that reads a cookie`() {
    val names = listOf("s", "s_0", "s_1", "s_2")
    val jar = mapOf("s" to "chunks-3-${tagOf("abc")}", "s_0" to "a", "s_1" to "b", "s_2" to "c", "s_3" to "d")
    for ((index, failName) in names.withIndex()) {
      val reads = ArrayList<String>()
      // A function that throws for one cookie, as a cookie reader does for a value that it cannot decode.
      val read = { cookieName: String ->
        reads.add(cookieName)
        if (cookieName == failName) throw DecodeFailure(cookieName)
        jar[cookieName]
      }
      val thrown = assertThrows(DecodeFailure::class.java) { joinSessionCookie("s", read) }
      assertEquals(failName, thrown.message)
      // The function reads no cookie after the exception.
      assertEquals(names.take(index + 1), reads)

      // A function that catches the exception and gives null. The cookie is then the same as an absent cookie.
      reads.clear()
      val result =
        joinSessionCookie("s") { cookieName ->
          try {
            read(cookieName)
          } catch (_: DecodeFailure) {
            null
          }
        }
      assertNull(result, failName)
      assertEquals(names.take(index + 1), reads)
    }

    // An exception for a cookie that the function does not read has no effect.
    val unread = { cookieName: String -> if (cookieName == "s_3") throw DecodeFailure(cookieName) else jar[cookieName] }
    assertEquals("abc", joinSessionCookie("s", unread))

    // Each kind of exception goes to the caller as it is.
    for (failure in listOf(IllegalStateException("read"), IllegalArgumentException("read"), DecodeFailure("read"))) {
      assertSame(failure, assertThrows(Exception::class.java) { joinSessionCookie("s") { throw failure } })
    }

    // The check of the name comes before the first read.
    val reads = ArrayList<String>()
    assertThrows(IllegalArgumentException::class.java) {
      joinSessionCookie("a b") { cookieName ->
        reads.add(cookieName)
        throw DecodeFailure(cookieName)
      }
    }
    assertEquals(emptyList<String>(), reads)
  }

  // ---------------------------------------------------------------------
  // Arguments
  // ---------------------------------------------------------------------

  @Test
  fun `the default of maxCookieSize is 3936`() {
    assertEquals(3936, DEFAULT_MAX_COOKIE_SIZE)
    val name = "wos-session"
    // The name has 11 bytes, and the "=" has 1 byte.
    val fits = "a".repeat(3936 - 12)
    assertEquals(listOf(name to fits), splitSessionCookie(name, fits, emptyList(), 1_000_000).cookies)
    val tooLarge = fits + "a"
    val result = splitSessionCookie(name, tooLarge, emptyList(), 1_000_000)
    assertEquals(listOf("${name}_0", "${name}_1", name), result.cookies.map { it.first })
    assertEquals(result, splitSessionCookie(name, tooLarge, emptyList(), 1_000_000, DEFAULT_MAX_COOKIE_SIZE))
    assertEquals(4, FACADE.getMethod("splitSessionCookie", *SPLIT_DEFAULT_TYPES).parameterCount)
  }

  @Test
  fun `each character of a name and of a value has a rule`() {
    val nameCharacters = ('A'..'Z') + ('a'..'z') + ('0'..'9') + "!#&'*+-.^_`|~".toList()
    val valueCharacters = (0x21..0x7E).map { it.toChar() } - "\",;\\".toSet()
    for (code in 0..0x2FF) {
      val char = code.toChar()
      val label = "character $code"
      val name = "a$char"
      if (char in nameCharacters) {
        assertEquals("v", join(name, mapOf(name to "v")), label)
        assertEquals(listOf(name), sessionCookieNames(name, listOf(name)), label)
        assertEquals(listOf(name to "v"), splitSessionCookie(name, "v", emptyList(), 1_000_000).cookies, label)
      } else {
        assertThrows(IllegalArgumentException::class.java, { joinSessionCookie(name, mapOf(name to "v")) }, label)
        assertThrows(IllegalArgumentException::class.java, { joinSessionCookie(name) { "v" } }, label)
        assertThrows(IllegalArgumentException::class.java, { sessionCookieNames(name, listOf(name)) }, label)
        assertThrows(IllegalArgumentException::class.java, { splitSessionCookie(name, "v", emptyList(), 1_000_000) }, label)
      }
      val value = "v$char"
      if (char in valueCharacters) {
        assertEquals(listOf("s" to value), splitSessionCookie("s", value, emptyList(), 1_000_000).cookies, label)
      } else {
        assertThrows(IllegalArgumentException::class.java, { splitSessionCookie("s", value, emptyList(), 1_000_000) }, label)
      }
    }
    for (function in listOf<(String) -> Any?>({ joinSessionCookie(it, emptyMap()) }, { sessionCookieNames(it, emptyList()) })) {
      assertThrows(IllegalArgumentException::class.java) { function("") }
    }
    assertThrows(IllegalArgumentException::class.java) { splitSessionCookie("", "v", emptyList(), 1_000_000) }
    assertThrows(IllegalArgumentException::class.java) { splitSessionCookie("s", "", emptyList(), 1_000_000) }
  }

  @Test
  fun `a name of more than 255 characters is valid`() {
    val name = "n".repeat(300)
    val value = "abcdefghijklmnopqrstuvwxyz".repeat(40)
    assertEquals("v", join(name, mapOf(name to "v")))
    val long = "x".repeat(300)
    assertEquals(listOf("${name}_0", name), sessionCookieNames(name, listOf(long, "${name}_0", name, "${name}_$long")))
    val result = splitSessionCookie(name, value, listOf("${name}_99", long), 1_000_000, 400)
    assertTrue(result.cookies.size > 2)
    assertEquals(listOf("${name}_99"), result.staleNames)
    assertEquals(value, join(name, result.cookies.toMap()))
    assertEquals(listOf("s_${"1".repeat(300)}", "s"), sessionCookieNames("s", listOf("s_${"1".repeat(300)}", "s", "s_${"1".repeat(300)}x")))
  }

  @Test
  fun `the sizes have no overflow`() {
    for (size in listOf(Int.MIN_VALUE, Int.MIN_VALUE + 1, -3936, -1, 0, 1, 2)) {
      assertThrows(IllegalArgumentException::class.java, { splitSessionCookie("s", "abc", emptyList(), 1_000_000, size) }, "$size")
      assertThrows(IllegalArgumentException::class.java, { splitSessionCookie("s", "abc", emptyList(), size, 100) }, "$size")
    }
    val value = "abcdefghijklmnopqrstuvwxyz"
    assertEquals(listOf("s" to value), splitSessionCookie("s", value, emptyList(), Int.MAX_VALUE, Int.MAX_VALUE).cookies)
    assertEquals(3, splitSessionCookie("s", value, emptyList(), Int.MAX_VALUE, 27).cookies.size)
    // The total size is 65: 27, 7 and 27 for the three cookies, and 4 for the two separators.
    assertEquals(3, splitSessionCookie("s", value, emptyList(), 65, 27).cookies.size)
    assertThrows(IllegalArgumentException::class.java) { splitSessionCookie("s", value, emptyList(), 64, 27) }
  }

  @Test
  fun `the result of split is the same for each kind of container`() {
    val names = listOf("s_3", "t", "s", "s_3", "s_0", "s_10")
    val expected = splitSessionCookie("s", "abcdefghijklmnopqrstuvwxyz", names, 1_000_000, 27)
    assertEquals(listOf("s_3", "s_10"), expected.staleNames)
    val containers =
      listOf<Iterable<String>>(
        LinkedHashSet(names),
        ArrayDeque(names),
        names.asSequence().asIterable(),
        Iterable { names.iterator() },
        linkedMapOf("s_3" to "x", "t" to "x", "s" to "x", "s_0" to "x", "s_10" to "x").keys
      )
    for (container in containers) {
      assertEquals(expected, splitSessionCookie("s", "abcdefghijklmnopqrstuvwxyz", container, 1_000_000, 27))
      assertEquals(listOf("s_3", "s", "s_0", "s_10"), sessionCookieNames("s", container))
    }
  }

  @Test
  fun `the text of an exception has no content of an argument`() {
    val password = "this-is-at-least-thirty-two-chars!"
    val large = Iron.seal("""{"access_token":"${"t".repeat(6_000)}","refresh_token":"r"}""", password)
    val small = Iron.seal("""{"access_token":"t","refresh_token":"r"}""", password)
    val none = emptyList<String>()
    // A sealed value has only characters that are valid in a cookie name, so it is a valid name.
    assertNull(joinSessionCookie(large, emptyMap()))
    assertEquals(none, sessionCookieNames(large, none))
    // A sealed value in double quotes is not a valid name and not a valid value.
    val quoted = "\"$small\""
    val marker = "chunks-2-${tagOf(small)}"
    val calls =
      listOf<Pair<String, () -> Any?>>(
        // The name and the value in the wrong sequence.
        large to { splitSessionCookie(large, "wos-session", none, 1_000_000) },
        small to { splitSessionCookie(small, "wos-session", none, 100) },
        quoted to { splitSessionCookie(quoted, "wos-session", none, 1_000_000) },
        // The same sequence with a size that is too small for the head cookie.
        small to { splitSessionCookie(small, "wos-session", none, 1_000_000, weight(small).toInt() + 5) },
        // A sealed value as the name, and a value that needs more than 999 chunk cookies.
        small to { splitSessionCookie(small, large, none, 1_000_000, weight(small).toInt() + 8) },
        // A sealed value in double quotes as the name.
        quoted to { joinSessionCookie(quoted, mapOf(quoted to small)) },
        quoted to { joinSessionCookie(quoted) { small } },
        quoted to { sessionCookieNames(quoted, listOf(quoted, small)) },
        // A value that is not valid, and a value that is too large for the limits.
        quoted to { splitSessionCookie("wos-session", quoted, listOf(quoted), 1_000_000) },
        marker to { splitSessionCookie("wos-session", marker, none, 1_000_000) },
        large to { splitSessionCookie("wos-session", large, none, 100) },
        large to { splitSessionCookie("wos-session", large, none, 1_000_000, 14) },
        large to { splitSessionCookie("wos-session", large, none, 1_000_000, 18) },
        small to { splitSessionCookie("wos-session", small, none, 1_000_000, 30) }
      )
    for ((index, case) in calls.withIndex()) {
      val (secret, call) = case
      val thrown = assertThrows(IllegalArgumentException::class.java, { call() }, "call $index")
      // The full text of the exception: the message, the text form and the stack trace.
      val text = listOf(thrown.message.orEmpty(), thrown.toString(), thrown.stackTraceToString()).joinToString("\n")
      for (start in 0..secret.length - 8) {
        assertFalse(text.contains(secret.substring(start, start + 8)), "call $index: the text has a part of an argument")
      }
    }
  }

  // ---------------------------------------------------------------------
  // With the seal functions
  // ---------------------------------------------------------------------

  @Test
  fun `a sealed value in chunk cookies comes back and the unseal function reads it`() {
    val password = "this-is-at-least-thirty-two-chars!"
    for (length in listOf(10, 2_000, 4_000, 7_000, 20_000)) {
      val payload = """{"access_token":"${"t".repeat(length)}","refresh_token":"r"}"""
      val sealed = Iron.seal(payload, password)
      val result = splitSessionCookie("wos-session", sealed, emptyList(), 1_000_000)
      assertEquals(weight("wos-session") + 1 + weight(sealed) > DEFAULT_MAX_COOKIE_SIZE, result.cookies.size > 1, "$length")
      val joined = join("wos-session", result.cookies.toMap())
      assertEquals(sealed, joined)
      assertEquals(payload, Iron.unseal(checkNotNull(joined), password))
    }
  }

  @Test
  fun `the unseal function refuses a marker and a part of a sealed value`() {
    val password = "this-is-at-least-thirty-two-chars!"
    val sealed = Iron.seal("""{"access_token":"${"t".repeat(6_000)}"}""", password)
    val result = splitSessionCookie("wos-session", sealed, emptyList(), 1_000_000)
    assertEquals(4, result.cookies.size)
    for ((_, cookieValue) in result.cookies) {
      assertThrows(IronException::class.java) { Iron.unseal(cookieValue, password) }
    }
  }

  // ---------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------

  private data class Sample(
    val name: String,
    val value: String,
    val jar: Map<String, String>,
    val existingNames: List<String>,
    val maxTotalSize: Int,
    val maxCookieSize: Int
  )

  /** The exception of a function that reads a cookie, for a value that it cannot decode. */
  private class DecodeFailure(
    cookieName: String
  ) : Exception(cookieName)

  /** Makes names, values and request cookies. The same seed gives the same sequence. */
  private class Generator(
    seed: Long
  ) {
    private val random = Random(seed)

    fun int(
      from: Int,
      to: Int
    ): Int = from + random.nextInt(to - from + 1)

    fun chance(percent: Int): Boolean = random.nextInt(100) < percent

    private fun text(
      alphabet: String,
      length: Int
    ): String = String(CharArray(length) { alphabet[random.nextInt(alphabet.length)] })

    fun name(): String = text(NAME_ALPHABETS[random.nextInt(NAME_ALPHABETS.size)], int(1, 10))

    fun value(maxLength: Int): String {
      val value = text(VALUE_ALPHABETS[random.nextInt(VALUE_ALPHABETS.size)], int(1, maxLength))
      // A value that starts as a marker is not a subject of the generator.
      return if (value.startsWith("chunks-")) "x$value" else value
    }

    // The request cookies before the write. They have cookies of an earlier
    // session (complete or not) and cookies of other names. Some of the other
    // names are almost session cookie names.
    private fun jar(name: String): LinkedHashMap<String, String> {
      val jar = LinkedHashMap<String, String>()
      when (int(0, 3)) {
        0 -> {}
        1 -> jar[name] = value(60)
        else -> {
          val earlier = splitOrNull(name, value(300), weightOfName(name) + int(28, 70))
          earlier?.cookies?.forEach { (cookieName, cookieValue) -> jar[cookieName] = cookieValue }
        }
      }
      if (chance(40)) jar.remove("${name}_${int(0, 5)}")
      repeat(int(0, 4)) { jar["${name}_${int(0, 30)}"] = value(40) }
      if (chance(30)) jar[name] = "chunks-${int(1, 12)}-${text("0123456789abcdef", 16)}"
      if (chance(30)) jar["${name}_0${int(0, 9)}"] = value(20)
      if (chance(30)) jar["${name}_007"] = value(20)
      for (other in listOf("${name}_x", "${name}_", "${name}_1_2", "${name}X", "theme", "x$name", "${name}_-1", "$name.0", "${name}_1 ")) {
        if (chance(35)) jar[other] = value(30)
      }
      return jar
    }

    fun sample(): Sample {
      val name = name()
      val jar = jar(name)
      val existingNames = jar.keys.toMutableList()
      existingNames.shuffle(random)
      // A name can occur two times in the names of a request.
      if (existingNames.isNotEmpty() && chance(30)) existingNames.add(existingNames[random.nextInt(existingNames.size)])
      return Sample(
        name = name,
        value = value(if (chance(10)) 9_000 else 400),
        jar = jar,
        existingNames = existingNames,
        maxTotalSize = if (chance(70)) 1_000_000 else int(20, 1_500),
        maxCookieSize = if (chance(15)) DEFAULT_MAX_COOKIE_SIZE else weightOfName(name) + int(2, 120)
      )
    }

    private fun weightOfName(name: String): Int = weight(name).toInt()
  }

  // Calls the check for each generated input for which split gives a result.
  // Gives the count of the results with one cookie and with chunk cookies.
  private fun forEachSplit(check: (Sample, SplitSessionCookieResult) -> Unit): Pair<Int, Int> {
    val generator = Generator(SEED)
    var single = 0
    var chunks = 0
    repeat(SAMPLES) {
      val sample = generator.sample()
      val result =
        try {
          splitSessionCookie(sample.name, sample.value, sample.existingNames, sample.maxTotalSize, sample.maxCookieSize)
        } catch (_: IllegalArgumentException) {
          return@repeat
        }
      if (result.cookies.size == 1) single++ else chunks++
      check(sample, result)
    }
    return single to chunks
  }

  private fun assertEnoughSamples(seen: Pair<Int, Int>) {
    assertTrue(seen.first >= 200, "only ${seen.first} results have one cookie")
    assertTrue(seen.second >= 500, "only ${seen.second} results have chunk cookies")
  }

  // Calls the two overloads of joinSessionCookie. They must give the same result.
  private fun join(
    name: String,
    cookies: Map<String, String>
  ): String? {
    val fromMap = joinSessionCookie(name, cookies)
    val values: Map<String, Any?> = cookies

    @Suppress("UNCHECKED_CAST")
    val read = { cookieName: String -> values[cookieName] } as (String) -> String?
    assertEquals(fromMap, joinSessionCookie(name, read))
    return fromMap
  }

  // A text of a case is a literal text, a text with a period, or a sequence
  // of UTF-16 code units. The sequence is for a surrogate with no pair.
  private fun text(node: JsonNode): String =
    when {
      node.isTextual -> node.textValue()
      node.has("utf16") -> String(CharArray(node["utf16"].size()) { node["utf16"][it].intValue().toChar() })
      else -> {
        val repeat = node["repeat"].textValue()
        val offset = node["offset"]?.intValue() ?: 0
        String(CharArray(node["bytes"].intValue()) { repeat[(offset + it) % repeat.length] })
      }
    }

  private fun isText(node: JsonNode): Boolean = node.isTextual || (node.isObject && (node.has("repeat") || node.has("utf16")))

  // A value of a case as it is: a text, or a value that is not a String.
  private fun plain(node: JsonNode): Any? =
    when {
      isText(node) -> text(node)
      node.isNull -> null
      node.isBoolean -> node.booleanValue()
      node.isIntegralNumber -> node.longValue()
      node.isNumber -> node.doubleValue()
      node.isArray -> node.map { plain(it) }
      else -> node.properties().associate { it.key to plain(it.value) }
    }

  private fun pairs(node: JsonNode): List<Pair<String, String>> = node.map { it[0].textValue() to text(it[1]) }

  private fun jar(node: JsonNode): Map<String, String> = node.properties().associate { it.key to text(it.value) }

  private fun cookies(node: JsonNode): Map<String, String> {
    assertTrue(node.isObject)
    return unchecked(node.properties().associate { it.key to plain(it.value) })
  }

  private fun names(node: JsonNode): Iterable<String> {
    assertTrue(node.isArray)
    return uncheckedNames(node.map { plain(it) })
  }

  // Java code can give a map with a value that is null or that is not a String.
  @Suppress("UNCHECKED_CAST")
  private fun unchecked(cookies: Map<String, Any?>): Map<String, String> = cookies as Map<String, String>

  // Java code can give names with an element that is null or that is not a String.
  @Suppress("UNCHECKED_CAST")
  private fun uncheckedNames(names: List<Any?>): Iterable<String> = names as Iterable<String>

  // Calls a function as Java code calls it: with no check of the arguments by the Kotlin compiler.
  private fun invokeFacade(
    function: String,
    types: Array<Class<*>>,
    vararg arguments: Any?
  ): Any? =
    try {
      FACADE.getMethod(function, *types).invoke(null, *arguments)
    } catch (e: InvocationTargetException) {
      throw e.targetException
    }

  // The parameter types cannot be null in Kotlin. For null from Java code, the
  // check that the Kotlin compiler adds throws NullPointerException.
  private fun assertNullArgumentFails(call: () -> Any?) {
    val thrown = assertThrows(RuntimeException::class.java) { call() }
    assertTrue(thrown is NullPointerException || thrown is IllegalArgumentException, thrown.toString())
  }

  private companion object {
    const val TABLE_CASE_COUNT = 1287
    const val SEED = 20261204L
    const val SAMPLES = 4_000
    val TIME_LIMIT: Duration = Duration.ofSeconds(20)
    val FACADE: Class<*> = Class.forName("com.workos.session.SessionCookieChunksKt")
    val SPLIT_TYPES: Array<Class<*>> =
      arrayOf(String::class.java, String::class.java, Iterable::class.java, Integer.TYPE, Integer.TYPE)

    // The overload for Java code that uses the default of maxCookieSize.
    val SPLIT_DEFAULT_TYPES: Array<Class<*>> = SPLIT_TYPES.copyOfRange(0, 4)
    val NAMES_TYPES: Array<Class<*>> = arrayOf(String::class.java, Iterable::class.java)
    val JOIN_MAP_TYPES: Array<Class<*>> = arrayOf(String::class.java, Map::class.java)
    val JOIN_FUNCTION_TYPES: Array<Class<*>> = arrayOf(String::class.java, Function1::class.java)

    const val LETTERS_AND_DIGITS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    val NAME_ALPHABETS = listOf("abcdefghijklmnopqrstuvwxyz", "$LETTERS_AND_DIGITS-_", "$LETTERS_AND_DIGITS!#&'*+-.^_`|~", ".*+^|a")
    val VALUE_ALPHABETS =
      listOf(
        "$LETTERS_AND_DIGITS-_",
        "$LETTERS_AND_DIGITS-_.*",
        "$LETTERS_AND_DIGITS+/=",
        "+/=*~!",
        (0x21..0x7E).map { it.toChar() }.filter { it !in "\",;\\" }.joinToString("")
      )

    fun weight(text: String): Long {
      var total = 0L
      for (char in text) {
        total += if (char in LETTERS_AND_DIGITS || char == '-' || char == '_' || char == '.') 1 else 3
      }
      return total
    }

    fun isSessionCookieName(
      name: String,
      candidate: String
    ): Boolean {
      if (candidate == name) return true
      val digits = candidate.removePrefix("${name}_")
      return candidate.startsWith("${name}_") && digits.isNotEmpty() && digits.all { it in '0'..'9' }
    }

    fun sha256Tag(bytes: ByteArray): String =
      MessageDigest
        .getInstance("SHA-256")
        .digest(bytes)
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        .take(16)

    // The tag of a text that has a UTF-8 form.
    fun tagOf(text: String): String = sha256Tag(text.toByteArray(Charsets.UTF_8))

    fun splitOrNull(
      name: String,
      value: String,
      maxCookieSize: Int
    ): SplitSessionCookieResult? =
      try {
        splitSessionCookie(name, value, emptyList(), 1_000_000, maxCookieSize)
      } catch (_: IllegalArgumentException) {
        null
      }
  }
}
