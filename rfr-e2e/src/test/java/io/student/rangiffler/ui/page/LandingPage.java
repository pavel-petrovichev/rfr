package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

import static io.student.rangiffler.config.TestConfig.FRONT_URL;

public final class LandingPage {

  public static final String URL = FRONT_URL + "/";

  private final Page page;
  private final Locator loginButton;

  public LandingPage(Page page) {
    this.page = page;
    this.loginButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Login"));
  }

  @Step("Открыть фронтенд Rangiffler")
  public LandingPage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Нажать «Login» (переход в rfr-auth)")
  public AuthLoginPage clickLogin() {
    loginButton.click();
    return new AuthLoginPage(page);
  }
}
