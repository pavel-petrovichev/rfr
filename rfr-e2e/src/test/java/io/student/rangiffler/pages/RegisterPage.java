package io.student.rangiffler.pages;

import com.microsoft.playwright.Page;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.config.TestConfig.AUTH_URL;

/**
 * Страница регистрации rfr-auth: GET/POST {auth}/register.
 * Успешная регистрация отображает блок .form__paragraph_success.
 */
public class RegisterPage extends AbstractPage {

  private static final String USERNAME_INPUT = "#username";
  private static final String PASSWORD_INPUT = "#password";
  private static final String PASSWORD_SUBMIT_INPUT = "#passwordSubmit";
  private static final String SUBMIT_BUTTON = "button.form__submit";
  private static final String SUCCESS_MESSAGE = ".form__paragraph_success";

  public RegisterPage(Page page) {
    super(page);
  }

  @Override
  protected String url() {
    return AUTH_URL + "/register";
  }

  @Step("Открыть страницу регистрации")
  public RegisterPage open() {
    page.navigate(url());
    page.waitForSelector(SUBMIT_BUTTON);
    return this;
  }

  @Step("Заполнить форму регистрации пользователем '{username}'")
  public RegisterPage fillRegistrationForm(String username, String password, String passwordSubmit) {
    page.fill(USERNAME_INPUT, username);
    page.fill(PASSWORD_INPUT, password);
    page.fill(PASSWORD_SUBMIT_INPUT, passwordSubmit);
    return this;
  }

  @Step("Отправить форму регистрации")
  public RegisterPage submit() {
    page.click(SUBMIT_BUTTON);
    return this;
  }

  @Step("Проверить сообщение об успешной регистрации")
  public RegisterPage expectRegistered() {
    assertThat(page.locator(SUCCESS_MESSAGE))
        .containsText("Congratulations! You've registered!");
    return this;
  }

  /** Открыть форму, заполнить и отправить — полный цикл регистрации. */
  public RegisterPage register(String username, String password) {
    return open()
        .fillRegistrationForm(username, password, password)
        .submit();
  }
}
