package io.student.rangiffler.config;

import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.junit.Options;
import com.microsoft.playwright.junit.OptionsFactory;

import java.util.List;

public class TestConfig implements OptionsFactory {

  public static final String AUTH_URL = property("auth.url", "http://localhost:9001");
  public static final String FRONT_URL = property("front.url", "http://localhost:3001");
  private static final boolean HEADLESS = Boolean.parseBoolean(property("headless", "true"));

  @Override
  public Options getOptions() {
    return new Options()
        .setHeadless(HEADLESS)
        .setLaunchOptions(new BrowserType.LaunchOptions()
            .setArgs(List.of("--no-sandbox", "--disable-dev-shm-usage")));
  }

  private static String property(String key, String defaultValue) {
    String value = System.getProperty("rfr." + key);
    if (value == null || value.isBlank()) {
      value = System.getenv("RFR_" + key.replace('.', '_').toUpperCase());
    }
    return (value == null || value.isBlank()) ? defaultValue : value;
  }
}
