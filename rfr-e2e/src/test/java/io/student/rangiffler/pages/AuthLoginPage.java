package io.student.rangiffler.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.qameta.allure.Step;

import static io.student.rangiffler.config.TestConfig.FRONT_URL;

/**
 * Форма входа rfr-auth (formLogin). После успешной аутентификации Spring Authorization
 * Server показывает страницу подтверждения доступа (consent), т.к. у клиента
 * require-authorization-consent=true. После подтверждения редирект возвращается на фронт (:3001).
 */
public class AuthLoginPage extends AbstractPage {

  private static final String USERNAME_INPUT = "input[name='username']";
  private static final String PASSWORD_INPUT = "input[name='password']";
  private static final String SUBMIT_BUTTON = "button.form__submit";
  // Стандартная страница consent Spring Authorization Server.
  private static final String CONSENT_SCOPE = "input[name='scope']";
  private static final String CONSENT_SUBMIT = "#submit-consent";

  public AuthLoginPage(Page page) {
    super(page);
  }

  @Override
  protected String url() {
    return page.url();
  }

  @Step("Войти как '{username}' и подтвердить доступ (consent)")
  public AuthLoginPage login(String username, String password) {
    page.waitForSelector(USERNAME_INPUT);
    page.fill(USERNAME_INPUT, username);
    page.fill(PASSWORD_INPUT, password);
    page.click(SUBMIT_BUTTON);
    approveConsentIfPresent();
    // Возврат на фронт после обмена authorization code (redirect_uri = :3001/authorized).
    page.waitForURL(url -> url.startsWith(FRONT_URL),
        new Page.WaitForURLOptions().setTimeout(15_000));
    return this;
  }

  /**
   * Spring Authorization Server при require-consent=true отдаёт страницу /oauth2/authorize
   * с чекбоксами скоупов и кнопкой «Submit Consent». Отмечаем запрошенные скоупы и подтверждаем.
   * Если страницы нет (consent уже дан ранее) — просто выходим.
   */
  private void approveConsentIfPresent() {
    try {
      page.waitForSelector(CONSENT_SUBMIT,
          new Page.WaitForSelectorOptions()
              .setState(WaitForSelectorState.VISIBLE)
              .setTimeout(4_000));
    } catch (TimeoutError e) {
      return;
    }
    Locator scopes = page.locator(CONSENT_SCOPE);
    for (int i = 0; i < scopes.count(); i++) {
      if (!scopes.nth(i).isChecked()) {
        scopes.nth(i).check();
      }
    }
    page.click(CONSENT_SUBMIT);
  }
}
