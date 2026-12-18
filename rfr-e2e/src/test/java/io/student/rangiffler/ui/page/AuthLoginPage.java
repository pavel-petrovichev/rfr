package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.qameta.allure.Step;
import io.student.rangiffler.model.TestUser;

import static io.student.rangiffler.config.TestConfig.FRONT_URL;

public final class AuthLoginPage {

  private final Page page;
  private final Locator usernameInput;
  private final Locator passwordInput;
  private final Locator submitButton;
  private final Locator consentScopes;
  private final Locator consentSubmitButton;

  public AuthLoginPage(Page page) {
    this.page = page;
    this.usernameInput = page.locator("input[name='username']");
    this.passwordInput = page.locator("input[name='password']");
    this.submitButton = page.locator("button.form__submit");
    this.consentScopes = page.locator("input[name='scope']");
    this.consentSubmitButton = page.locator("#submit-consent");
  }

  @Step("Войти под тестовым пользователем")
  public MyTravelsPage login(TestUser user) {
    return login(user.username(), user.password());
  }

  @Step("Войти как '{username}' и подтвердить доступ (consent)")
  public MyTravelsPage login(String username, String password) {
    usernameInput.fill(username);
    passwordInput.fill(password);
    submitButton.click();
    approveConsentIfPresent();
    page.waitForURL(url -> url.startsWith(FRONT_URL),
        new Page.WaitForURLOptions().setTimeout(15_000));
    return new MyTravelsPage(page);
  }

  private void approveConsentIfPresent() {
    try {
      consentSubmitButton.waitFor(
          new Locator.WaitForOptions()
              .setState(WaitForSelectorState.VISIBLE)
              .setTimeout(4_000));
    } catch (TimeoutError e) {
      return;
    }
    int scopeCount = consentScopes.count();
    for (int i = 0; i < scopeCount; i++) {
      consentScopes.nth(i).check();
    }
    consentSubmitButton.click();
  }
}
