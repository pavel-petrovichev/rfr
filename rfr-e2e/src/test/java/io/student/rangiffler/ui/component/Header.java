package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class Header {

  private final Locator logoutButton;

  public Header(Page page) {
    this.logoutButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Logout"));
  }

  @Step("Проверить, что шапка авторизована (кнопка Logout видна)")
  public Header checkThatLoggedIn() {
    assertThat(logoutButton).isVisible();
    return this;
  }
}
