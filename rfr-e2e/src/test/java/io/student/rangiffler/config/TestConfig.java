package io.student.rangiffler.config;

import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.junit.Options;
import com.microsoft.playwright.junit.OptionsFactory;

import java.util.List;

public class TestConfig implements OptionsFactory {

  public static final String AUTH_URL = TestProperties.get("auth.url", "http://localhost:9001");
  public static final String FRONT_URL = TestProperties.get("front.url", "http://localhost:3001");
  private static final boolean HEADLESS = Boolean.parseBoolean(TestProperties.get("headless", "true"));

  @Override
  public Options getOptions() {
    return new Options()
        .setHeadless(HEADLESS)
        .setLaunchOptions(new BrowserType.LaunchOptions()
            .setArgs(List.of("--no-sandbox", "--disable-dev-shm-usage")));
  }
}
