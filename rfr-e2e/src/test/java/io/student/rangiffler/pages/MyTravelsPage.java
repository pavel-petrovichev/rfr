package io.student.rangiffler.pages;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class MyTravelsPage extends AbstractPage {

  public MyTravelsPage(Page page) {
    super(page);
  }

  @Override
  protected String url() {
    return page.url();
  }

  @Step("Проверить, что пользователь вошёл (страница /my-travels)")
  public MyTravelsPage expectLoggedIn() {
    page.waitForURL(url -> url.contains("/my-travels"),
        new Page.WaitForURLOptions().setTimeout(15_000));
    assertThat(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Logout")))
        .isVisible();
    return this;
  }
}
