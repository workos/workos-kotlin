// @oagen-ignore-file
package com.workos.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kotlin.Pair;
import kotlin.jvm.functions.Function1;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** Calls the session cookie functions as an application in Java calls them. */
class SessionCookieChunksJavaTest {
  private static final String NAME = "wos-session";

  @Test
  void theFunctionsAreStaticMethodsWithJavaTypes() {
    String value = "abcdefghijklmnopqrstuvwxyz".repeat(200);
    List<String> existingNames = Arrays.asList(NAME, NAME + "_7", "theme");

    // The overload with 4 parameters uses the default of maxCookieSize.
    SplitSessionCookieResult result =
        SessionCookieChunksKt.splitSessionCookie(NAME, value, existingNames, 100_000);
    assertEquals(3, result.getCookies().size());
    assertEquals(List.of(NAME + "_7"), result.getStaleNames());
    assertEquals(
        result,
        SessionCookieChunksKt.splitSessionCookie(
            NAME, value, existingNames, 100_000, SessionCookieChunksKt.DEFAULT_MAX_COOKIE_SIZE));
    assertEquals(3936, SessionCookieChunksKt.DEFAULT_MAX_COOKIE_SIZE);

    Map<String, String> jar = new LinkedHashMap<>();
    for (Pair<String, String> cookie : result.getCookies()) {
      jar.put(cookie.getFirst(), cookie.getSecond());
    }
    assertEquals(List.of(NAME + "_0", NAME + "_1", NAME), new ArrayList<>(jar.keySet()));
    assertEquals(value, SessionCookieChunksKt.joinSessionCookie(NAME, jar));
    assertEquals(value, SessionCookieChunksKt.joinSessionCookie(NAME, cookieName -> jar.get(cookieName)));
    assertEquals(value, SessionCookieChunksKt.joinSessionCookie(NAME, jar::get));
    assertEquals(
        List.of(NAME + "_0", NAME + "_1", NAME),
        SessionCookieChunksKt.sessionCookieNames(NAME, jar.keySet()));

    SplitSessionCookieResult one =
        SessionCookieChunksKt.splitSessionCookie(NAME, value, jar.keySet(), 100_000, 100_000);
    assertEquals(List.of(new Pair<>(NAME, value)), one.getCookies());
    assertEquals(List.of(NAME + "_0", NAME + "_1"), one.getStaleNames());
  }

  @Test
  void aRequestWithNoCookieGivesNoSession() {
    // HttpServletRequest.getCookies() gives null for a request with no cookie.
    // The application then gives an empty map and an empty list.
    assertNull(SessionCookieChunksKt.joinSessionCookie(NAME, Map.of()));
    assertNull(SessionCookieChunksKt.joinSessionCookie(NAME, cookieName -> null));
    assertEquals(List.of(), SessionCookieChunksKt.sessionCookieNames(NAME, List.of()));
    assertEquals(
        List.of(),
        SessionCookieChunksKt.splitSessionCookie(NAME, "abc", List.of(), 100_000).getStaleNames());
  }

  @Test
  void aNullArgumentGivesNullPointerException() {
    assertNullPointer(() -> SessionCookieChunksKt.splitSessionCookie("s", "abc", null, 100_000));
    assertNullPointer(() -> SessionCookieChunksKt.splitSessionCookie("s", "abc", null, 100_000, 100));
    assertNullPointer(() -> SessionCookieChunksKt.sessionCookieNames("s", null));
    assertNullPointer(() -> SessionCookieChunksKt.joinSessionCookie("s", (Map<String, String>) null));
    assertNullPointer(
        () -> SessionCookieChunksKt.joinSessionCookie("s", (Function1<String, String>) null));
    assertNullPointer(() -> SessionCookieChunksKt.splitSessionCookie(null, "abc", List.of(), 100_000));
    assertNullPointer(() -> SessionCookieChunksKt.splitSessionCookie("s", null, List.of(), 100_000));
    assertNullPointer(() -> SessionCookieChunksKt.sessionCookieNames(null, List.of()));
    assertNullPointer(() -> SessionCookieChunksKt.joinSessionCookie(null, Map.of()));
  }

  @Test
  void aNullElementAndANullValueHaveNoEffect() {
    List<String> existingNames = Arrays.asList("s", null, "s_0", null, "other", "s_1");
    assertEquals(List.of("s", "s_0", "s_1"), SessionCookieChunksKt.sessionCookieNames("s", existingNames));
    assertEquals(
        List.of("s_0", "s_1"),
        SessionCookieChunksKt.splitSessionCookie("s", "abc", existingNames, 100_000).getStaleNames());
    assertEquals(
        List.of(), SessionCookieChunksKt.sessionCookieNames("s", Arrays.asList(null, null)));

    Map<String, String> jar = new HashMap<>();
    jar.put("s", null);
    jar.put("s_0", "a");
    assertNull(SessionCookieChunksKt.joinSessionCookie("s", jar));
    assertNull(SessionCookieChunksKt.joinSessionCookie("s", jar::get));

    // The marker names 2 chunk cookies. The value of the second one is null.
    jar.put("s", "chunks-2-fb8e20fc2e4c3f24");
    jar.put("s_1", null);
    assertNull(SessionCookieChunksKt.joinSessionCookie("s", jar));
    jar.put("s_1", "b");
    jar.put("s_2", null);
    assertEquals("ab", SessionCookieChunksKt.joinSessionCookie("s", jar));
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void anElementAndAValueThatAreNotStringsHaveNoEffect() {
    List rawNames = new ArrayList();
    rawNames.add(7);
    rawNames.add("s");
    rawNames.add(List.of("s_0"));
    rawNames.add("s_1");
    assertEquals(List.of("s", "s_1"), SessionCookieChunksKt.sessionCookieNames("s", (List<String>) rawNames));
    assertEquals(
        List.of("s_1"),
        SessionCookieChunksKt.splitSessionCookie("s", "abc", (List<String>) rawNames, 100_000)
            .getStaleNames());

    Map rawJar = new HashMap();
    rawJar.put("s", 7);
    rawJar.put("s_0", "a");
    assertNull(SessionCookieChunksKt.joinSessionCookie("s", (Map<String, String>) rawJar));
    Function1 rawRead = cookieName -> rawJar.get(cookieName);
    assertNull(SessionCookieChunksKt.joinSessionCookie("s", (Function1<String, String>) rawRead));
  }

  @Test
  void anArgumentThatIsNotValidGivesIllegalArgumentException() {
    List<String> none = List.of();
    assertThrows(
        IllegalArgumentException.class,
        () -> SessionCookieChunksKt.splitSessionCookie("", "abc", none, 100_000));
    assertThrows(
        IllegalArgumentException.class,
        () -> SessionCookieChunksKt.splitSessionCookie("s", "a b", none, 100_000));
    assertThrows(
        IllegalArgumentException.class,
        () -> SessionCookieChunksKt.splitSessionCookie("s", "abc", none, 4));
    assertThrows(
        IllegalArgumentException.class,
        () -> SessionCookieChunksKt.splitSessionCookie("s", "abc", none, 100_000, 4));
    assertThrows(
        IllegalArgumentException.class,
        () -> SessionCookieChunksKt.joinSessionCookie("a b", Map.of()));
    assertThrows(
        IllegalArgumentException.class,
        () -> SessionCookieChunksKt.joinSessionCookie("a b", cookieName -> "x"));
    assertThrows(
        IllegalArgumentException.class,
        () -> SessionCookieChunksKt.sessionCookieNames("a b", none));
  }

  // The parameter types cannot be null in Kotlin. For null from Java code, the
  // check that the Kotlin compiler adds throws NullPointerException.
  private static void assertNullPointer(Executable call) {
    assertThrows(NullPointerException.class, call);
  }
}
