package io.student.rangiffler.config;

import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.junit.Options;
import com.microsoft.playwright.junit.OptionsFactory;

import java.util.List;

public class PlaywrightOptions implements OptionsFactory {

  @Override
  public Options getOptions() {
    return new Options()
        .setHeadless(Boolean.parseBoolean(System.getProperty("headless", "true")))
        .setLaunchOptions(new BrowserType.LaunchOptions()
            .setArgs(List.of("--no-sandbox", "--disable-dev-shm-usage")));
  }
}
