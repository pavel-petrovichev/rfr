package io.student.rangiffler.pages;

import com.microsoft.playwright.Page;

public abstract class AbstractPage {

  protected final Page page;

  protected AbstractPage(Page page) {
    this.page = page;
  }

  protected abstract String url();

  public AbstractPage open() {
    page.navigate(url());
    return this;
  }
}
