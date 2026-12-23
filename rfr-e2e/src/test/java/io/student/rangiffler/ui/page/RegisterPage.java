package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.config.TestConfig.AUTH_URL;

public final class RegisterPage {

  public static final String URL = AUTH_URL + "/register";

  private final Page page;
  private final Locator usernameInput;
  private final Locator passwordInput;
  private final Locator passwordSubmitInput;
  private final Locator submitButton;
  private final Locator successMessage;

  public RegisterPage(Page page) {
    this.page = page;
    this.usernameInput = page.locator("#username");
    this.passwordInput = page.locator("#password");
    this.passwordSubmitInput = page.locator("#passwordSubmit");
    this.submitButton = page.locator("button.form__submit");
    this.successMessage = page.locator(".form__paragraph_success");
  }

  @Step("Открыть страницу регистрации")
  public RegisterPage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Ввести имя пользователя '{username}'")
  public RegisterPage enterUsername(String username) {
    usernameInput.fill(username);
    return this;
  }

  @Step("Ввести пароль и подтверждение пароля")
  public RegisterPage enterPassword(String password) {
    passwordInput.fill(password);
    passwordSubmitInput.fill(password);
    return this;
  }

  @Step("Заполнить форму регистрации")
  public RegisterPage fillRegistrationForm(String username, String password) {
    return enterUsername(username).enterPassword(password);
  }

  @Step("Отправить форму регистрации")
  public RegisterPage submit() {
    submitButton.click();
    return this;
  }

  @Step("Проверить успешную регистрацию")
  public RegisterPage checkThatRegistered() {
    assertThat(successMessage).containsText("Congratulations! You've registered!");
    return this;
  }
}
