package io.student.rangiffler.test;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.RegisterPage;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ThreadLocalRandom;

@Feature("Аутентификация")
@Story("Регистрация и последующий вход")
@UsePlaywright(TestConfig.class)
public class RegistrationTest {

  @Test
  void shouldRegisterAndThenLogin(Page page) {
    String username = "e2e_" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999);
    String password = "Secret123";

    new RegisterPage(page)
        .open()
        .fillRegistrationForm(username, password)
        .submit()
        .checkThatRegistered();

    new LandingPage(page)
        .open()
        .clickLogin()
        .login(username, password)
        .checkThatLoggedIn();
  }
}
