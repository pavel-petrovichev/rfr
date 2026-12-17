package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Page;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.config.TestConfig.FRONT_URL;

public final class MyTravelsPage {

  public static final String URL = FRONT_URL + "/my-travels";

  private final Page page;
  private final io.student.rangiffler.ui.component.Header header;

  public MyTravelsPage(Page page) {
    this.page = page;
    this.header = new io.student.rangiffler.ui.component.Header(page);
  }

  @Step("Проверить успешный вход на страницу /my-travels")
  public MyTravelsPage checkThatLoggedIn() {
    assertThat(page).hasURL(URL);
    header.checkThatLoggedIn();
    return this;
  }
}
