package io.student.rangiffler.test;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.student.rangiffler.pages.LandingPage;
import io.student.rangiffler.pages.MyTravelsPage;
import io.student.rangiffler.pages.RegisterPage;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ThreadLocalRandom;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.setDefaultAssertionTimeout;

@Feature("Аутентификация")
@Story("Регистрация и последующий вход")
@UsePlaywright
public class RegistrationTest {

  /**
   * Сценарий: зарегистрировать нового пользователя на rfr-auth, затем войти под ним
   * через фронтенд Rangiffler и убедиться, что вход успешен (редирект на /my-travels).
   */
  @Test
  void shouldRegisterAndThenLogin(Page page) {
    page.setDefaultTimeout(15_000);
    setDefaultAssertionTimeout(15_000);

    // Уникальный username, чтобы не коллизировать с уже существующими в БД.
    String username = "e2e_" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999);
    String password = "Secret123"; // валиден: 3..12 символов, без пробелов, пароли совпадают

    // 1. Регистрация на rfr-auth.
    new RegisterPage(page)
        .register(username, password)
        .expectRegistered();

    // 2. Вход через фронтенд: Landing "Login" -> форма rfr-auth -> consent -> возврат на фронт.
    new LandingPage(page)
        .open()
        .clickLogin()
        .login(username, password);

    // 3. Проверка успешного входа.
    new MyTravelsPage(page).expectLoggedIn();
  }
}
