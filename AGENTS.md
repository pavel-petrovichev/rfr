# AGENTS.md — Rangiffler (rfr)

Учебный/дипломный монорепо. Здесь только неочевидные факты, которые экономят время на старте.
Документация по модулям авторитетна и подробна: перед правкой сервиса прочитай
`README.md` (корень) плюс `rfr-api/README.md`, `rfr-auth/README.md`, `rfr-gql-client/README.md`.

## Стиль кода
- **Не писать комментарии к коду.** Никаких Javadoc, блочных или строчных комментариев —
  имя класса/метода и чистая структура должны описывать намерение сами. Если нужен комментарий —
  это сигнал переименовать или упростить. Не исключая и новых файлов: писать «как есть», без пояснений.
- Исключение — маркеры инъекции языка IDE: `//language=SQL` над каждой SQL-строкой (это директива IDE, а не текст
  для читателя). SQL в тестах — ключевые слова ЗАГЛАВНЫМИ (`INSERT INTO`, `SELECT … FROM`, `DELETE FROM`).

## Структура и раздел сборки
- Gradle (корневой `./gradlew`, wrapper лежит в корне репо) ведёт **только Java-модули**:
  `rfr-api` (GraphQL API), `rfr-auth` (OAuth-сервер), `rfr-e2e` (тесты). Перечислены в `settings.gradle`.
- `rfr-gql-client` (React SPA) — **не** Gradle-проект, это отдельное npm/Vite-приложение.
  Не жди, что `./gradlew` соберёт или протестирует фронтенд.
- Gradle запускай из папки модуля родительским wrapper'ом: `cd rfr-api && ../gradlew bootRun`.

## Ловушки тулчейна (самые частые грабли)
- **Java 25** через Gradle toolchain; **Spring Boot 4.1.1** использует **Jackson 3**
  (`tools.jackson.databind.*`, а НЕ `com.fasterxml.jackson.databind.*`).
- **Vite 8 требует Node `>=22.12`.** Если используешь не системный Node (стоит в отдельной папке),
  добавь его `bin` в начало PATH перед командами npm: `export PATH=<путь-к-папке-node>/bin:$PATH`
  (в новой сессии шелла — заново; при необходимости сбрось кэш путей: `hash -r`).
- HQL в `@Query` JPA проверяется только при **старте приложения с живой БД** — `./gradlew build`
  плохой HQL НЕ поймает. Нужно поднять сервис.

## Порядок запуска и порты (строго в этом порядке)
1. `docker compose up -d` → MySQL 8.4 на 3306 (контейнер `rfr-mysql`, root/`secret`).
2. `rfr-auth` на **9001**.
3. `rfr-api` на **8081** (при старте нужен `rfr-auth` для JWKS).
4. `rfr-gql-client` на **3001** (`npm run dev`).
Порт 3001 должен совпадать с redirect URI клиента авторизации `http://localhost:3001/authorized`.
`./ports.sh` убивает всё, что занимает 9001/8081/3001.

## DGS codegen — модель руками не правится
Java-классы модели `rfr-api` в `io.student.rangiffler.model.*` (например `User`, `Photo`, `UserInput`)
**генерируются** из `rfr-api/src/main/resources/graphql/query.graphqls` в
`rfr-api/build/generated/sources/dgs-codegen` (задача `generateJava`, выполняется автоматически при сборке).
Чтобы изменить модель, правь схему `.graphqls`, а не сгенерированные `.java`. Маппинги:
`UserConnection`/`PhotoConnection` → `Page<...>`, скаляр `Date` → `java.time.LocalDate`.

## Бэкенд частично mock — сохранение проверяй независимым чтением
В `rfr-api` пользователи / страны / дружба — реальная БД. **Лента, фото, лайки, статистика — mock**
из `rfr-api/src/main/resources/mock/*.json`. Мутации (`photo`, `deletePhoto`) возвращают успех,
но ничего не сохраняют — зелёный UI/мутация НЕ доказывают сохранение; перечитай данные для проверки.

## Контракт авторизации
- Фронтенд шлёт **только access token** как `Authorization: Bearer`. Если отправить `id_token` → 401
  (у него `aud` = `client`, а не `rangiffler-api`).
- `rfr-api` требует audience `rangiffler-api` и authorities `read` (запросы) / `write` (мутации)
  через `@PreAuthorize` на контроллерах; claim токена `sub` = текущий username.
- RSA-ключ подписи `rfr-auth` перегенерируется при каждом рестарте → все ранее выданные токены
  становятся невалидными; после перезапуска `rfr-auth` нужен повторный вход.
- Пароль в `rangiffler-auth`.`user` хранится **с префиксом алгоритма** (`{bcrypt}$2a$10$...`, код пишет
  `PasswordEncoderFactories.createDelegatingPasswordEncoder()`); если вставить «голый» BCrypt-хеш — вход не пройдёт.

## База данных
Две схемы MySQL: `rangiffler-api` и `rangiffler-auth`, обе с `createDatabaseIfNotExist=true`,
`ddl-auto: none`. Миграции — в `src/main/resources/db/migration/...` каждого модуля (Flyway).
UUID пользователя в двух схемах независимы (связь только по `username`).

## Проверки фронтенда (выполнять в rfr-gql-client/)
- `npm ci`, затем `npm run dev` (dev-сервер).
- `npm run lint` (ESLint 10 flat config, `--max-warnings 0` — падает на любом warning).
- `npm run build` = `tsc && vite build`.
- Каждая GraphQL-операция изолирована в хуке `src/hooks/use*` со стабильным `operationName`
  (используется тестами для перехвата). `.env` (в коммите) хранит `VITE_*` URL.

## Модуль E2E
`rfr-e2e` подключает JUnit 6 + Playwright Java + Allure 3 + AspectJ weaver (`configurations.agent`).
Конфигурация — только через `config/TestProperties` (`-Drfr.<key>` либо `RFR_<KEY>`): `rfr.auth.url`,
`rfr.front.url`, `rfr.headless`, и по схеме на БД — `rfr.db.auth.url|username|password`, `rfr.db.api.url|username|password`.
**Реализовано**: `fixture/UserFixture` (`AutoCloseable`, инкапсулирует весь жизненный цикл тестового пользователя:
весь свой SQL, `INSERT` в конструкторе, `DELETE` в `close()`, проверки `exists()` / `authenticates()` / `authorities()`)
+ `extension/UserExtension` (`BeforeEachCallback` + `ParameterResolver`, только привязка к JUnit: кладёт фикстуру
в `ExtensionContext.Store` под индексом параметра и резолвит `@User`-параметры) + `annotation/User` + `model/TestUser`.
Доступ к БД: `db/Databases` (enum `AUTH`/`API` со своими `dataSource()` / `transactionManager()`) и `db/Jdbc`
(`client()` → Spring `JdbcClient`, `inTransaction()`); JPA и Spring-контекст в тестах не поднимаются.
Удаляет пользователя **сам стор** — JUnit закрывает `AutoCloseable`-значения при закрытии контекста теста, `AfterEachCallback`
не нужен, уборка работает и при падении теста. Оба `DELETE` в `close()` уходят в БД всегда (без транзакции): сбой первого
не отменяет второй, ошибки агрегируются через `suppressed`; `create()` при этом остаётся в одной транзакции.
Предпосылки UI-тестов создаются так, а не через сам UI (образец — `test/LoginTest`).
Тест самого расширения — `extension/UserExtensionTest` (он падает, если после тестов в БД остались созданные ими пользователи).
`@ApiLogin`, фото и партнёры из целевого дизайна корневого README — пока не код.
Запуск: `./gradlew :rfr-e2e:test`; один тест: `./gradlew :rfr-e2e:test --tests <FQCN>`; тестам, которые ходят
в БД, нужен `docker compose up -d`.
Параллельное выполнение JUnit **отключено** в `junit-platform.properties` (цифры fixed=3 не учитывать).

## Прочее
- Ошибки GraphQL возвращаются с **HTTP 200** и массивом `errors[]`; смотри `extensions.classification`
  (`NOT_FOUND` / `BAD_REQUEST` фронтенд показывает пользователю).
- В `.gitignore` из агентских заметок игнорируется только `docs/`; сам `AGENTS.md` отслеживается git и коммитится.
