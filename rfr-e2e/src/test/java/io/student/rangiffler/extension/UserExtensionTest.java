package io.student.rangiffler.extension;

import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.student.rangiffler.annotation.User;
import io.student.rangiffler.fixture.UserFixture;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Feature("Тестовый фреймворк")
@Story("Тестовый пользователь через UserExtension")
@ExtendWith(UserExtension.class)
public class UserExtensionTest {

  private static final Set<UserFixture> CREATED = ConcurrentHashMap.newKeySet();

  @Test
  @DisplayName("Фикстура создаёт пользователя в БД rfr-auth с паролем и правами read/write")
  void shouldCreateUserInAuthDatabase(@User UserFixture fixture) {
    CREATED.add(fixture);

    assertTrue(fixture.exists());
    assertTrue(fixture.authenticates());
    assertEquals(Set.of("read", "write"), fixture.authorities());
  }

  @Test
  @DisplayName("Каждый параметр получает отдельного пользователя")
  void shouldProvideIndependentUsers(@User UserFixture first, @User UserFixture second) {
    CREATED.add(first);
    CREATED.add(second);

    assertNotEquals(first.user().id(), second.user().id());
    assertNotEquals(first.user().username(), second.user().username());
    assertTrue(second.exists());
  }

  @Test
  @DisplayName("Фикстура доступна как параметр и удаляет пользователя в close()")
  void shouldDeleteUserOnClose(@User UserFixture fixture) {
    fixture.close();

    assertFalse(fixture.exists());
  }

  @AfterAll
  static void shouldDeleteUsersAfterTests() {
    assertFalse(CREATED.isEmpty());
    assertTrue(CREATED.stream().noneMatch(UserFixture::exists));
  }
}
