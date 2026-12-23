package io.student.rangiffler.test.profile;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.student.rangiffler.annotation.User;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.extension.UserExtension;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.ProfilePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.file.Path;
import java.util.Objects;

@Feature("Профиль")
@Story("Сохранение и отмена изменений в профиле")
@ExtendWith(UserExtension.class)
@UsePlaywright(TestConfig.class)
public class ProfileTest {

  private static final Path AVATAR_IMAGE = Path.of(Objects.requireNonNull(
      ProfileTest.class.getResource("/images/avatar.png")).getPath());
  private static final String DEFAULT_COUNTRY = "Russian Federation";
  private static final String FIRST_COUNTRY = "France";
  private static final String SECOND_COUNTRY = "Germany";

  @Test
  @DisplayName("Имя пользователя в профиле совпадает с учётными данными и недоступно для правки")
  void shouldShowOwnUsernameAsReadOnly(@User TestUser user, Page page) {
    openProfile(user, page)
        .checkThatUsername(user.username());
  }

  @Test
  @DisplayName("Имя сохраняется и читается после перезагрузки")
  void shouldSaveFirstNameAndReadAfterReload(@User TestUser user, Page page) {
    openProfile(user, page)
        .checkThatFirstName("")
        .enterFirstName("Ada")
        .save()
        .checkThatSaved()
        .reload()
        .checkThatFirstName("Ada");
  }

  @Test
  @DisplayName("Фамилия сохраняется и читается после перезагрузки")
  void shouldSaveSurnameAndReadAfterReload(@User TestUser user, Page page) {
    openProfile(user, page)
        .checkThatSurname("")
        .enterSurname("Lovelace")
        .save()
        .checkThatSaved()
        .reload()
        .checkThatSurname("Lovelace");
  }

  @Test
  @DisplayName("Аватар сохраняется и читается после перезагрузки")
  void shouldSaveAvatarAndReadAfterReload(@User TestUser user, Page page) {
    openProfile(user, page)
        .uploadAvatar(AVATAR_IMAGE)
        .checkThatAvatarUpdated()
        .save()
        .checkThatSaved()
        .reload()
        .checkThatAvatarUpdated();
  }

  @Test
  @DisplayName("Страна меняется и читается после перезагрузки")
  void shouldChangeCountryAndReadAfterReload(@User TestUser user, Page page) {
    openProfile(user, page)
        .checkThatLocation(DEFAULT_COUNTRY)
        .chooseLocation(FIRST_COUNTRY)
        .checkThatLocation(FIRST_COUNTRY)
        .save()
        .checkThatSaved()
        .reload()
        .checkThatLocation(FIRST_COUNTRY)
        .chooseLocation(SECOND_COUNTRY)
        .checkThatLocation(SECOND_COUNTRY)
        .save()
        .checkThatSaved()
        .reload()
        .checkThatLocation(SECOND_COUNTRY);
  }

  @Test
  @DisplayName("Reset возвращает сохранённые значения, но ничего не сохраняет")
  void shouldResetToSavedValues(@User TestUser user, Page page) {
    ProfilePage profile = openProfile(user, page);

    profile.enterFirstName("Ada")
        .enterSurname("Lovelace")
        .chooseLocation(FIRST_COUNTRY)
        .save()
        .checkThatSaved();

    profile.reload()
        .enterFirstName("Grace")
        .enterSurname("Hopper")
        .chooseLocation(SECOND_COUNTRY)
        .reset()
        .checkThatFormReverted("Ada", "Lovelace", FIRST_COUNTRY);

    profile.reload()
        .checkThatFirstName("Ada")
        .checkThatSurname("Lovelace")
        .checkThatLocation(FIRST_COUNTRY);
  }

  private ProfilePage openProfile(TestUser user, Page page) {
    return new LandingPage(page)
        .open()
        .clickLogin()
        .login(user)
        .checkThatLoggedIn()
        .goToProfile();
  }
}
