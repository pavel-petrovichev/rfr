package io.student.rangiffler.test;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.student.rangiffler.annotation.User;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.extension.UserExtension;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@Feature("Аутентификация")
@Story("Вход под пользователем, созданным UserExtension")
@ExtendWith(UserExtension.class)
@UsePlaywright(TestConfig.class)
public class LoginTest {

  @Test
  @DisplayName("Созданный расширением пользователь входит через rfr-auth и попадает в /my-travels")
  void shouldLoginPreparedUser(@User TestUser user, Page page) {
    new LandingPage(page)
        .open()
        .clickLogin()
        .login(user)
        .checkThatLoggedIn();
  }
}
