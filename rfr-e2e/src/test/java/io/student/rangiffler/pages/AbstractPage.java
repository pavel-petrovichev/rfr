package io.student.rangiffler.pages;

import com.microsoft.playwright.Page;

/**
 * Базовый Page Object: хранит {@link Page} и умеет открывать страницу.
 * Экземпляр Page внедряет расширение {@code @UsePlaywright} параметром в тест-метод.
 */
public abstract class AbstractPage {

  protected final Page page;

  protected AbstractPage(Page page) {
    this.page = page;
  }

  /** Полный URL страницы. */
  protected abstract String url();

  /** Перейти на страницу. */
  public AbstractPage open() {
    page.navigate(url());
    return this;
  }
}
