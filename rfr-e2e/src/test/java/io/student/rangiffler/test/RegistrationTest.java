package io.student.rangiffler.test;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.student.rangiffler.config.PlaywrightOptions;
import io.student.rangiffler.pages.LandingPage;
import io.student.rangiffler.pages.MyTravelsPage;
import io.student.rangiffler.pages.RegisterPage;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ThreadLocalRandom;

@Feature("Аутентификация")
@Story("Регистрация и последующий вход")
@UsePlaywright(PlaywrightOptions.class)
public class RegistrationTest {

  @Test
  void shouldRegisterAndThenLogin(Page page) {
    String username = "e2e_" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999);
    String password = "Secret123";

    new RegisterPage(page)
        .register(username, password)
        .expectRegistered();

    new LandingPage(page)
        .open()
        .clickLogin()
        .login(username, password);

    new MyTravelsPage(page).expectLoggedIn();
  }
}
