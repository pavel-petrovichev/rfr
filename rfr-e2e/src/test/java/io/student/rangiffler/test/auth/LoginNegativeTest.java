package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.student.rangiffler.annotation.User;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.extension.UserExtension;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.utils.RandomDataUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Аутентификация")
@Story("Неудачный вход")
@ExtendWith(UserExtension.class)
@UsePlaywright(TestConfig.class)
public class LoginNegativeTest {

  private static final String BAD_CREDENTIALS = "Bad credentials";
  private static final String WRONG_PASSWORD = "WrongSecret123";

  @Test
  @DisplayName("Неверный пароль существующего пользователя отклонён с Bad credentials")
  void shouldRejectWrongPassword(@User TestUser user, Page page) {
    new LandingPage(page)
        .open()
        .clickLogin()
        .enterUsername(user.username())
        .enterPassword(WRONG_PASSWORD)
        .submit()
        .checkThatLoginFailed(BAD_CREDENTIALS);
  }

  @Test
  @DisplayName("Несуществующий пользователь отклонён с сообщением Bad credentials")
  void shouldRejectUnknownUser(Page page) {
    new LandingPage(page)
        .open()
        .clickLogin()
        .enterUsername(RandomDataUtils.username())
        .enterPassword(WRONG_PASSWORD)
        .submit()
        .checkThatLoginFailed(BAD_CREDENTIALS);
  }
}
