# AGENTS.md — rfr-e2e

E2E-тесты: JUnit 6 + Playwright Java + Allure 3. Здесь только неочевидное про запуск и отчёты: архитектура
фикстур, доступ к БД и конвенции тестов — в `../AGENTS.md` (раздел «Модуль E2E») и в скиллах
`.opencode/skills/rfr-page-object`, `.opencode/skills/rfr-ui-test`.

## Команды

Все из корня репозитория. Тестам нужен живой стенд: `./localenv.sh` (MySQL), `./gradlew runAll` (оба бэкенда)
и фронт на 3001 (`cd rfr-gql-client && npm run dev`).

| Команда | Что делает |
|---|---|
| `./gradlew e2e` | весь прогон, всегда заново (`outputs.upToDateWhen { false }` на `test`) |
| `./gradlew e2eReport` | `e2e` + Allure-отчёт; отчёт строится и при упавших тестах |
| `./gradlew :rfr-e2e:test --tests <FQCN>` | один тест или один класс |
| `./gradlew :rfr-e2e:allureReport` | только отчёт из уже имеющихся `build/allure-results` |
| `./gradlew :rfr-e2e:allureServe` | отчёт на локальном HTTP-сервере |
| `./gradlew :rfr-e2e:clean e2eReport` | отчёт ровно по одному прогону (см. «Накопление результатов») |

Отчёт — `rfr-e2e/build/reports/allure-report/allureReport/index.html`, его сырьё —
`rfr-e2e/build/allure-results/*-result.json`. Задач `cleanAllureResults`/`cleanAllureReport` в плагине нет,
убирается только `clean` всего каталога сборки.

## Отчёт при упавших тестах — почему `finalizedBy` на двух задачах

`finalizedBy` срабатывает только у задачи, которая начала выполняться. Если `:rfr-e2e:test` упал, задачи `e2e`
и `e2eReport` не выполняются вовсе (их зависимость упала), и их собственный `finalizedBy` не запускается.
Поэтому `allureReport` объявлен `finalizedBy` и у самой задачи `test` — иначе «отчёт после падения» не работает.
Проверено на Gradle 9.7.1 (стенд без фронта, 9 упавших UI-тестов):

```
> Task :rfr-e2e:test FAILED
> Task :rfr-e2e:allureReport
BUILD FAILED in 20s        # exit code 1
```

Ошибочный код возврата сохраняется: `summary.json` отчёта — `{"total":13,"passed":4,"broken":9}`, отчёт не
превращает красный прогон в зелёный. Побочный эффект того же `finalizedBy` — отчёт строится и после простого
`./gradlew e2e` или `:rfr-e2e:test --tests …`.

## Накопление результатов

`build/allure-results` между прогонами НЕ очищается: тесты предыдущих прогонов попадают в отчёт как `retries`,
а тесты, удалённые из исходников, продолжают жить в отчёте, пока каталог не удалён (в этом репозитории так
висел результат несуществующего `test.fake.SimpleTest`). Признак — раздувшийся `summary.json`
(например `{"total":30,"retries":26}` вместо 13 тестов). Для отчёта по одному прогону —
`./gradlew :rfr-e2e:clean e2eReport` (после `clean` заново выполняются `downloadNode`, `downloadAllure`,
`installAllure3`, первые прогоны медленнее).

## Прогон в CI

Job `e2e-stand` в `.github/workflows/build.yml`: MySQL в `services` с healthcheck, `./gradlew runAll` и
`npm run dev` подняты фоном, порты 9001/8081/3001 дожидаются циклом с дедлайном. Конфигурацию тестам CI
не задаёт — работают дефолты `TestProperties` (`http://localhost:9001`, `http://localhost:3001`,
`jdbc:mysql://localhost:3306/rangiffler-<auth|api>`, root/`secret`), поэтому порты сервисов обязаны им
соответствовать. Браузер Playwright скачивается сам при первом `Playwright.create()`, отдельного шага
установки нет; headless по умолчанию — Xvfb не нужен.
