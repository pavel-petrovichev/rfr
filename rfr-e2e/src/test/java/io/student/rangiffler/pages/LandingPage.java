package io.student.rangiffler.pages;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

import static io.student.rangiffler.config.TestConfig.FRONT_URL;

/**
 * Лендинг фронтенда (rfr-gql-client): кнопки «Login» и «Register».
 * Пока идёт загрузка пользователя показывается Loader — ждём появления кнопки.
 */
public class LandingPage extends AbstractPage {

  public LandingPage(Page page) {
    super(page);
  }

  @Override
  protected String url() {
    return FRONT_URL + "/";
  }

  @Step("Открыть фронтенд Rangiffler")
  public LandingPage open() {
    page.navigate(url());
    page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Login")).waitFor();
    return this;
  }

  @Step("Нажать «Login» (переход в rfr-auth)")
  public AuthLoginPage clickLogin() {
    page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Login")).click();
    return new AuthLoginPage(page);
  }
}
