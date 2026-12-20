package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.qameta.allure.Step;

import java.nio.file.Path;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.config.TestConfig.FRONT_URL;

public final class ProfilePage {

  public static final String URL = FRONT_URL + "/profile";

  private final Page page;
  private final Locator avatarInput;
  private final Locator avatarImage;
  private final Locator firstNameInput;
  private final Locator surnameInput;
  private final Locator usernameInput;
  private final Locator locationSelect;
  private final Locator locationOptions;
  private final Locator resetButton;
  private final Locator saveButton;
  private final Locator savedMessage;

  public ProfilePage(Page page) {
    this.page = page;
    this.avatarInput = page.locator("main #image__input");
    this.avatarImage = page.locator("main img.MuiAvatar-img");
    this.firstNameInput = page.getByRole(AriaRole.TEXTBOX,
        new Page.GetByRoleOptions().setName("First Name").setExact(true));
    this.surnameInput = page.getByRole(AriaRole.TEXTBOX,
        new Page.GetByRoleOptions().setName("Surname").setExact(true));
    this.usernameInput = page.getByRole(AriaRole.TEXTBOX,
        new Page.GetByRoleOptions().setName("Username").setExact(true));
    this.locationSelect = page.getByRole(AriaRole.COMBOBOX,
        new Page.GetByRoleOptions().setName("Location").setExact(true));
    this.locationOptions = page.getByRole(AriaRole.LISTBOX,
        new Page.GetByRoleOptions().setName("Location").setExact(true)).getByRole(AriaRole.OPTION);
    this.resetButton = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("Reset").setExact(true));
    this.saveButton = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("Save").setExact(true));
    this.savedMessage = page.getByRole(AriaRole.ALERT);
  }

  @Step("Открыть страницу профиля")
  public ProfilePage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Перезагрузить страницу профиля")
  public ProfilePage reload() {
    page.reload();
    return this;
  }

  @Step("Ввести имя '{firstName}'")
  public ProfilePage enterFirstName(String firstName) {
    firstNameInput.fill(firstName);
    return this;
  }

  @Step("Ввести фамилию '{surname}'")
  public ProfilePage enterSurname(String surname) {
    surnameInput.fill(surname);
    return this;
  }

  @Step("Выбрать страну '{country}'")
  public ProfilePage chooseLocation(String country) {
    locationSelect.click();
    locationOptions.filter(new Locator.FilterOptions().setHas(
        page.getByRole(AriaRole.IMG, new Page.GetByRoleOptions().setName(country).setExact(true)))).click();
    return this;
  }

  @Step("Загрузить аватар из файла '{file}'")
  public ProfilePage uploadAvatar(Path file) {
    avatarInput.setInputFiles(new Path[0]);
    avatarInput.setInputFiles(file);
    avatarImage.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
    return this;
  }

  @Step("Заполнить профиль")
  public ProfilePage fillProfileForm(String firstName, String surname, String country, Path avatar) {
    return enterFirstName(firstName).enterSurname(surname).chooseLocation(country).uploadAvatar(avatar);
  }

  @Step("Отменить изменения профиля")
  public ProfilePage reset() {
    resetButton.click();
    return this;
  }

  @Step("Сохранить профиль")
  public ProfilePage save() {
    saveButton.click();
    return this;
  }

  @Step("Проверить имя в профиле: '{firstName}'")
  public ProfilePage checkThatFirstName(String firstName) {
    assertThat(firstNameInput).hasValue(firstName);
    return this;
  }

  @Step("Проверить фамилию в профиле: '{surname}'")
  public ProfilePage checkThatSurname(String surname) {
    assertThat(surnameInput).hasValue(surname);
    return this;
  }

  @Step("Проверить имя пользователя '{username}' и недоступность его правки")
  public ProfilePage checkThatUsername(String username) {
    assertThat(usernameInput).hasValue(username);
    assertThat(usernameInput).isDisabled();
    return this;
  }

  @Step("Проверить выбранную страну: '{country}'")
  public ProfilePage checkThatLocation(String country) {
    assertThat(locationSelect).hasText(country);
    return this;
  }

  @Step("Проверить, что аватар загружен")
  public ProfilePage checkThatAvatarUpdated() {
    assertThat(avatarImage).hasAttribute("src", Pattern.compile("^data:image/"));
    return this;
  }

  @Step("Проверить, что изменения профиля отменены")
  public ProfilePage checkThatFormReverted(String firstName, String surname, String country) {
    assertThat(firstNameInput).hasValue(firstName);
    assertThat(surnameInput).hasValue(surname);
    assertThat(locationSelect).hasText(country);
    return this;
  }

  @Step("Проверить уведомление об успешном сохранении профиля")
  public ProfilePage checkThatSaved() {
    assertThat(savedMessage).containsText("Your profile is successfully updated");
    return this;
  }
}
