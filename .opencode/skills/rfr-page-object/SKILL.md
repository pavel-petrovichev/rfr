---
name: Page Object
description: Создание и модификация Page Object (PO) и Component для UI-тестов Rangiffler (Playwright Java). Использовать при добавлении/правке классов в ui/page и ui/component.
---

# Page Object (Playwright Java)

Конвенции для всех Page Object и Component в модуле `rfr-e2e`. Применять при создании нового PO и при любой правке существующего.

## Расположение

- Страницы — пакет `io.student.rangiffler.ui.page`, каталог `.../ui/page`.
- Переиспользуемые куски UI (шапка, форма, таблица) — пакет `io.student.rangiffler.ui.component`, каталог `.../ui/component`.
- Общая логика, повторяющаяся на нескольких страницах, выносится в `Component`, а НЕ в базовый класс страницы.

## Обязательные правила класса

1. Класс — `public final`. Никакого наследования между PO/Component: только композиция (страница composition'ом владеет компонентами и локаторами).
2. У каждого PO есть адрес: `public static final String URL = <полный путь>;` (единственное `public static final` поле класса). Для Component url не требуется. Исключение: если на страницу запрещён прямой переход (попасть можно только переходом с другой страницы, например форма логина OAuth-провайдера открывается только по редиректу) — `URL` не объявляется, а метод `open()` отсутствует; страница создаётся только через переход с предыдущей страницы (`return new SomePage(page)`).
3. Все поля — `private final`. Исключение — только `URL` (`public static final`).
4. Каждый локатор — это `private final Locator` (или другой `private final` элемент Playwright), инициализируемый в конструкторе из переданного `Page`. Не хранить строковые селекторы как поля и не создавать локаторы внутри методов.
5. Конструктор принимает ровно один параметр — `Page page` — и присваивает поля. Иных параметров нет.

## Обязательные правила методов

6. Метод действия возвращает `this` (цепочка на той же странице) либо `new SomeOtherPage(page)` (или `new SomeComponent(page)`), если действие ведёт на другую страницу/компонент. Метод `open()` (переход по `URL`) обязателен только когда на страницу разрешён прямой переход; для страниц без прямого перехода `open()` не заводится (см. правило 2).
7. Проверки инкапсулированы в методах, имя начинается с `checkThat...` (например `checkThatRegistered`). Тело такого метода содержит ТОЛЬКО web-first assertions (`PlaywrightAssertions.assertThat(...)`), без прочей логики (без if/циклов/навигации/чтений).
8. Если PO содержит набор действий с одним бизнес-смыслом (например заполнение всех полей формы регистрации), добавить составной метод `fill<Entity>Form(...)` (например `fillRegistrationForm`), вызывающий атомарные методы — чтобы тест не вызывал горсть атомарных методов подряд.
9. Каждый публичный метод помечен `@Step("...")` с описанием шага на русском языке. Исключение: простые геттеры/аксессоры (возвращают вложенный компонент или значение, например `new Header(page)`, `getSomeValue()`) — без `@Step`, потому что не выполняют пользовательского действия и не должны попадать в отчёт как шаг.
10. В `@Step` (и в его параметрах интерполяции `'{...}'`) нельзя печатать секреты: пароли, токены авторизации (access/refresh/id), cookies, значения полей пароля и подтверждений. В текст шага подставляют только не секреты — `'{username}'`, `'{country}'`. Метод, который принимает пароль, описывает действие без значения: `@Step("Ввести пароль")`, `@Step("Войти под тестовым пользователем")`. Значение пароля, попавшее в `@Step`, попадает в Allure-отчёт и в лог запуска.
11. Ожидание — только web-first assertions (`assertThat(...)`) и точечные `waitFor`/`waitForURL` на конкретное состояние. `Thread.sleep`, `TimeUnit.…sleep(...)`, `page.waitForTimeout(...)` и любые «паузы на всякий случай» запрещены (в том числе в приватных методах PO): фиксированная пауза не ждёт состояние — на медленной машине шаг всё равно не успеет, на быстрой тест просто тормозит прогон.
12. Значение комбобокса из справочника (`<div role="combobox">` вместо `<select>`) появляется только после подгрузки данных — до этого внутри заглушка. Проверять его нужно web-first ассертом (`assertThat(select).hasText(country)`), который сам дождётся значения; проверять «посмотрели сразу» или читать `inputValue()`/`hasValue()` нельзя — узла `<input>` у такого виджета нет. `selectOption()` на нём тоже не работает: вариант выбирают кликом по `option`.
13. Открытый список вариантов ищут внутри его контейнера, а не по всему документу: `page.getByRole(AriaRole.LISTBOX, new Page.GetByRoleOptions().setName("<имя поля>"))` → `.getByRole(AriaRole.OPTION)`. Иначе при втором открытом списке (или другом виджете с `option`) найдутся чужие варианты. Вариант с флагом/иконкой выбирают по точному имени картинки, а не по тексту: имя такой `option` склеивается из `alt` и подписи («France France»), поэтому `setName(country).setExact(true)` для `OPTION` не срабатывает, а `filter(setHas(page.getByRole(AriaRole.IMG, …setName(country).setExact(true))))` — срабатывает и различает похожие названия («Congo» и «Congo, the Democratic Republic of the»).

## Явный запрет

PO/Component работает ИСКЛЮЧИТЕЛЬНО с `Page` и `Locator` (и производными объектами Playwright UI). Запрещено внутри PO:
- работа с сетью/HTTP (API-клиенты, запросы в обход UI);
- работа с БД;
- чтение файлов/настроек ради данных, файловые операции;
- любой другой side-effect, кроме управления браузером через `Page`/`Locator`.

Такие вещи выносятся в тест/фикстуры/API-хелперы вне пакетов `ui.*`.

## Комментарии

По правилу проекта (`AGENTS.md` → «Стиль кода») комментарии и Javadoc не пишутся. Намерение выражают имена.

## Шаблон страницы

```java
package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.student.rangiffler.config.TestConfig.AUTH_URL;

public final class RegisterPage {

  public static final String URL = AUTH_URL + "/register";

  private final Page page;
  private final Locator usernameInput;
  private final Locator passwordInput;
  private final Locator passwordSubmitInput;
  private final Locator submitButton;
  private final Locator successMessage;

  public RegisterPage(Page page) {
    this.page = page;
    this.usernameInput = page.locator("#username");
    this.passwordInput = page.locator("#password");
    this.passwordSubmitInput = page.locator("#passwordSubmit");
    this.submitButton = page.locator("button.form__submit");
    this.successMessage = page.locator(".form__paragraph_success");
  }

  @Step("Открыть страницу регистрации")
  public RegisterPage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Ввести имя пользователя '{username}'")
  public RegisterPage enterUsername(String username) {
    usernameInput.fill(username);
    return this;
  }

  @Step("Ввести пароль")
  public RegisterPage enterPassword(String password) {
    passwordInput.fill(password);
    passwordSubmitInput.fill(password);
    return this;
  }

  @Step("Заполнить форму регистрации")
  public RegisterPage fillRegistrationForm(String username, String password) {
    return enterUsername(username).enterPassword(password);
  }

  @Step("Отправить форму регистрации")
  public RegisterPage submit() {
    submitButton.click();
    return this;
  }

  @Step("Проверить успешную регистрацию")
  public RegisterPage checkThatRegistered() {
    assertThat(successMessage).containsText("Congratulations! You've registered!");
    return this;
  }
}
```

## Шаблон компонента (композиция вместо наследования)

```java
package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class Header {

  private final Locator logoutButton;

  public Header(Page page) {
    this.logoutButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Logout"));
  }

  @Step("Проверить, что шапка авторизована")
  public Header checkThatLoggedIn() {
    assertThat(logoutButton).isVisible();
    return this;
  }
}
```

Страница владеет компонентом как полем: `private final Header header;` → `this.header = new Header(page);`, и при необходимости делегирует: `@Step(...) public MyTravelsPage checkThatLoggedIn() { header.checkThatLoggedIn(); return this; }`.

## Чек-лист перед сдачей PO

- [ ] `public final`, наследования нет, переиспользование — через Component.
- [ ] `public static final String URL` + `open()`, остальные поля `private final`. Нет прямого перехода на страницу → `URL`/`open()` не заводить.
- [ ] Все локаторы — поля, инициализированы в конструкторе из `Page`.
- [ ] Конструктор: только параметр `Page`.
- [ ] Методы: `return this` или `new OtherPage/Component(page)` при переходе.
- [ ] Проверки только в `checkThat...`, тело — только web-first assertions.
- [ ] Есть `fill...Form` для наборов действий с одним бизнес-смыслом.
- [ ] Каждый метод под `@Step` (русский текст); геттеры — без `@Step`.
- [ ] В `@Step` нет паролей, токенов и cookies — интерполируют только не секреты (см. правило 10).
- [ ] Нет сети/БД/файлов — только `Page`/`Locator`.
- [ ] Нет `Thread.sleep` / `page.waitForTimeout` — ожидание только состоянием (правило 11).
- [ ] Комбобокс из справочника: значение проверено `hasText`, вариант выбран кликом по `option` внутри `listbox` (правила 12–13).
- [ ] Нет комментариев/Javadoc.
