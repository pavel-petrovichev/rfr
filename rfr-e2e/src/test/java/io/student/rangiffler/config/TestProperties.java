package io.student.rangiffler.config;

public final class TestProperties {

  private TestProperties() {
  }

  public static String get(String key, String defaultValue) {
    String value = System.getProperty("rfr." + key);
    if (value == null || value.isBlank()) {
      value = System.getenv("RFR_" + key.replace('.', '_').toUpperCase());
    }
    return (value == null || value.isBlank()) ? defaultValue : value;
  }
}
