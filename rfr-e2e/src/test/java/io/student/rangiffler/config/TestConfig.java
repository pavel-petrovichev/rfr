package io.student.rangiffler.config;

/**
 * Адреса запущенных сервисов Rangiffler для E2E-тестов.
 * Можно переопределить системными свойствами (./gradlew test -Dauth.url=... -Dfront.url=...).
 */
public final class TestConfig {

  public static final String AUTH_URL = property("auth.url", "http://localhost:9001");
  public static final String FRONT_URL = property("front.url", "http://localhost:3001");

  private TestConfig() {
  }

  private static String property(String key, String defaultValue) {
    String value = System.getProperty(key);
    return (value == null || value.isBlank()) ? defaultValue : value;
  }
}
