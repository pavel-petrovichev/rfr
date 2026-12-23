# AGENTS.md — Rangiffler (rfr)

Учебный/дипломный монорепо. Здесь только неочевидные факты, которые экономят время на старте.
Документация по модулям авторитетна и подробна — перед правкой модуля читай его README и его `AGENTS.md`:

| Модуль | Документация |
|---|---|
| корень: запуск стенда, Gradle, CI, окружение агента | `README.md`, этот файл |
| `rfr-api` — GraphQL API (8081) | `rfr-api/README.md`, `rfr-api/AGENTS.md` |
| `rfr-auth` — OAuth-сервер (9001) | `rfr-auth/README.md`, `rfr-auth/AGENTS.md` |
| `rfr-e2e` — e2e-тесты | `rfr-e2e/AGENTS.md` и раздел «Модуль E2E» этого файла |
| `rfr-gql-client` — React SPA (3001) | `rfr-gql-client/README.md`, `rfr-gql-client/AGENTS.md` |

## Стиль кода
- **Не писать комментарии к коду.** Никаких Javadoc, блочных или строчных комментариев —
  имя класса/метода и чистая структура должны описывать намерение сами. Если нужен комментарий —
  это сигнал переименовать или упростить. Не исключая и новых файлов: писать «как есть», без пояснений.
- SQL-запросы тестов — в ресурсах: `rfr-e2e/src/test/resources/sql/<schema>/*.sql` (папка = схема БД: `auth`, `api`),
  один запрос — один файл, ключевые слова ЗАГЛАВНЫМИ (`INSERT INTO`, `SELECT … FROM`, `DELETE FROM`). В `.java`
  SQL-тексты не дублируют (читает `rfr-e2e/.../data/db/Sql.query(Databases.AUTH, "user-insert")`), поэтому и маркеры
  инъекции вроде `//language=SQL` не нужны — IDE работает с SQL как с отдельным языком прямо в `.sql`.
- Конвенции UI-автотестов вынесены в скиллы и обязательны: `.opencode/skills/rfr-page-object` (Page Object/Component,
  в том числе запрет выводить пароли и токены в `@Step`) и `.opencode/skills/rfr-ui-test` (названия UI-тестов и
  `@DisplayName` — без деталей реализации).

## Структура и раздел сборки
- Gradle (корневой `./gradlew`, wrapper лежит в корне репо) ведёт **только Java-модули**:
  `rfr-api` (GraphQL API), `rfr-auth` (OAuth-сервер), `rfr-e2e` (тесты). Перечислены в `settings.gradle`.
- `rfr-gql-client` (React SPA) — **не** Gradle-проект, это отдельное npm/Vite-приложение.
  Не жди, что `./gradlew` соберёт или протестирует фронтенд.
- Gradle запускай из папки модуля родительским wrapper'ом: `cd rfr-api && ../gradlew bootRun`.
- Корневые задачи: `./gradlew runAll` (оба бэкенда одновременно), `./gradlew e2e` (вся суица `rfr-e2e`, всегда заново —
  `outputs.upToDateWhen { false }` на `test`) и `./gradlew e2eReport` (то же + Allure-отчёт, отчёт строится и при
  падении тестов). Параллельность `runAll` даёт `org.gradle.parallel=true`
  в `gradle.properties`; без него `:rfr-auth:bootRun` заблокировал бы сборку и `rfr-api` бы не стартовал.
  Консоль `runAll` показывает вывод только одного `bootRun` (и `--console=verbose` не помогает) — логи второго
  модуля смотри отдельным `../gradlew bootRun` в другом терминале.

## Ловушки тулчейна (самые частые грабли)
- **Java 25** через Gradle toolchain; **Spring Boot 4.1.1** использует **Jackson 3**
  (`tools.jackson.databind.*`, а НЕ `com.fasterxml.jackson.databind.*`).
- **Vite 8 требует Node `>=22.12`.** Если используешь не системный Node (стоит в отдельной папке),
  добавь его `bin` в начало PATH перед командами npm: `export PATH=<путь-к-папке-node>/bin:$PATH`
  (в новой сессии шелла — заново; при необходимости сбрось кэш путей: `hash -r`).
- HQL в `@Query` JPA проверяется только при **старте приложения с живой БД** — `./gradlew build`
  плохой HQL НЕ поймает. Нужно поднять сервис.
- Стенд требует **Docker Compose v2** — проверять командой `docker compose version`. В `$PATH` docker CLI плагины
  НЕ ищет: только каталоги `~/.docker/cli-plugins/docker-compose` (приоритет над системным) и
  `/usr/libexec/docker/cli-plugins/docker-compose` (сюда кладёт пакет Ubuntu `docker-compose-v2`).
  Сомнительный или устаревший файл в пользовательском каталоге перекрывает системный Compose и целиком ломает
  `docker compose` (`'compose' is not a docker command`) — поэтому предпочтителен системный пакет.
  `docker-compose` 1.x — отдельная команда, флага `--wait` у неё нет.
- Страница `/profile`: выбор страны — MUI `Select`, то есть `<div role="combobox">`, а не `<select>`
  (`selectOption`/`inputValue` не работают, значение появляется только после подгрузки справочника и читается текстом;
  код страны живёт в скрытом `#select-location`). `#image__input` и ссылка `Profile` продублированы в DOM,
  и `img` с `src^="data:image"` два (аватар и флаг страны) — локаторы скоупят `main` / `getByRole(BANNER)`.

## Порядок запуска и порты
1. `./localenv.sh` (`docker compose up -d --wait mysql`) → MySQL 8.4 на 3306 (контейнер `rfr-mysql`, root/`secret`).
   Без БД оба бэкенда падают при старте — это единственная обязательная очередь.
2. `rfr-auth` на **9001**.
3. `rfr-api` на **8081**.
4. `rfr-gql-client` на **3001** (`npm run dev`).
   Пункты 2 и 3 одной командой — `./gradlew runAll`, порядок 2→3 не критичен. Проверено искусственной задержкой
   старта `rfr-auth` на 45 с: `rfr-api` поднялся и работал, не видя `rfr-auth` — Boot создаёт ленивый
   `SupplierJwtDecoder`, метаданные OIDC и JWKS запрашиваются при первой проверке токена, а не при старте контекста.
   Без `rfr-auth` падает только запрос с Bearer: ответ `401`, в логе `JwtDecoderInitializationException:
   Failed to lazily resolve the supplied JwtDecoder instance` → `Unable to resolve the Configuration with the
   provided Issuer of "http://localhost:9001"`. Неудачная попытка не кэшируется: после появления `rfr-auth`
   та же проверка проходит (LoginTest зелёный против api, поднятого на 60 с раньше auth).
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
- Неудачный вход: POST `/login` → `/login?error`, сообщение в `<p class="form__error form__alert">` (роли у `<p>` нет —
  в PO допустим CSS-локатор). И при неверном пароле, и при несуществующем пользователе текст один — `Bad credentials`:
  Spring Security скрывает `UsernameNotFoundException` (`hideUserNotFoundExceptions` по умолчанию).

## База данных
Две схемы MySQL: `rangiffler-api` и `rangiffler-auth`, обе с `createDatabaseIfNotExist=true`,
`ddl-auto: none`. Миграции — в `src/main/resources/db/migration/...` каждого модуля (Flyway).
UUID пользователя в двух схемах независимы (связь только по `username`).
В `rangiffler-api`.`user` нет `password` и `authority` (это только в `rangiffler-auth`) и обязателен `country_id`
(FK на `country`); сам `rfr-api` создаёт такую строку при первом запросе — `UserServiceImpl.createNewUserIfNotPresent`
берёт страну по коду `ru`.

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
**Реализовано**: `data/UserFixture` (`AutoCloseable`, инкапсулирует весь жизненный цикл тестового пользователя в **обеих**
схемах: в `rangiffler-auth` — `user` + две `authority` (`read`/`write`), в `rangiffler-api` — `user` с `country_id` страны `ru`
(как делает сам `rfr-api`); `INSERT` в конструкторе, `DELETE` в `close()`, проверки `exists()` / `authenticates()` /
`authorities()` / `apiUserExists()` / `apiUserId()`. Тексты запросов — в `src/test/resources/sql/<schema>/*.sql`
(папка = схема), читает `data/db/Sql.query(Databases.AUTH, "user-insert")`)
+ `extension/UserExtension` (`BeforeEachCallback` + `ParameterResolver`, только привязка к JUnit: кладёт фикстуру
в `ExtensionContext.Store` под индексом параметра и резолвит `@User`-параметры) + `annotation/User` + `model/TestUser`.
Доступ к БД: `data/db/Databases` (enum `AUTH`/`API` со своими `dataSource()` / `transactionManager()`) и `data/db/Jdbc`
(`client()` → Spring `JdbcClient`, `inTransaction()`); JPA и Spring-контекст в тестах не поднимаются.
Удаляет пользователя **сам стор** — JUnit закрывает `AutoCloseable`-значения при закрытии контекста теста, `AfterEachCallback`
не нужен, уборка работает и при падении теста. Все `DELETE` в `close()` уходят в БД всегда (без транзакции): три команды —
права и `user` в `rangiffler-auth`, `user` в `rangiffler-api`; сбой одной не отменяет остальные, ошибки агрегируются через
`suppressed`; `create()` при этом остаётся в одной транзакции.
Предпосылки UI-тестов создаются так, а не через сам UI (образец — `test/auth/LoginTest`).
UI-тесты: `test/auth/LoginTest` (успешный вход), `test/auth/LoginNegativeTest` (`Bad credentials` и при неверном
пароле, и при несуществующем пользователе), `test/profile/ProfileTest` (сохранение имени, фамилии, страны и аватара
с чтением после `reload`, возврат сохранённых значений по `Reset`, смена страны между двумя фиксированными).
Тест самого расширения — `extension/UserExtensionTest` (он падает, если после тестов в БД остались созданные ими пользователи).
`@ApiLogin`, фото и партнёры из целевого дизайна корневого README — пока не код.
Запуск: `./gradlew e2e` (вся суица, всегда без пропуска) или `./gradlew :rfr-e2e:test`; один тест:
`./gradlew :rfr-e2e:test --tests <FQCN>`; тестам, которые ходят в БД, нужен `./localenv.sh`.
Прогон с Allure-отчётом — `./gradlew e2eReport`; `allureReport` висит `finalizedBy` **и на `e2eReport`, и на самой
задаче `test`**, потому что финализатор задачи-обёртки при упавшей зависимости не выполняется (задача просто
не стартует) — только так отчёт строится при красной суице. Подробности (путь к отчёту, накопление
`build/allure-results` между прогонами) — в `rfr-e2e/AGENTS.md`.
Параллельное выполнение JUnit **отключено** в `junit-platform.properties` (цифры fixed=3 не учитывать).

## CI
- `.github/workflows/build.yml`: job `changes` (`dorny/paths-filter@v4`) отдаёт outputs
  `api | auth | e2e | frontend | shared`, дальше идут `api`, `auth`, `e2e`, `frontend` с
  `if: needs.changes.outputs.<модуль> == 'true' || needs.changes.outputs.shared == 'true'`.
  `predicate-quantifier: some-with-excludes` обязателен: по умолчанию фильтр срабатывает на «совпал хотя бы с
  одним правилом», и без него `'!**/*.md'` не исключает документацию из фильтра модуля.
- Job `e2e` только компилирует тесты (`./gradlew :rfr-e2e:testClasses`): вариант `-x test` отменил бы и компиляцию,
  а сам прогон требует живой стенд (БД + оба бэкенда + фронт) — в CI он пока не настроен.
- Job `frontend`: `npm ci` → `npm run lint` → `npm run build`. Линтер идёт до сборки отдельным шагом: ESLint с
  `--max-warnings 0` валится на любом warning, тогда как `build` (`tsc && vite build`) видит только ошибки типов и
  сборки — вместе в одном шаге причина падения была бы неоднозначной.
- CI-окружение: Temurin 25 (`setup-java`, `cache: gradle`) для Java-модулей и Node 22 (`setup-node`,
  `cache-dependency-path: rfr-gql-client/package-lock.json`) для фронта — Vite 8 на более старом Node падает.
- Job `e2e-stand` поднимает стенд и гоняет суицу: MySQL — `services` (`mysql:8.4.13`, healthcheck
  `mysqladmin ping` вместо ожидания), `./gradlew runAll` и `npm run dev` — фоном через `nohup` с логом в `/tmp`,
  готовность — цикл на `bash`-редиректе `/dev/tcp/<loopback>/<port>` по **обоим** адресам (`127.0.0.1` и `::1`)
  с дедлайном 300 с на порт (не `sleep`: при незапустившемся сервисе шаг падает через 300 с и печатает `ss -ltnp`
  плюс хвосты обоих логов). Тесты — `./gradlew e2eReport`,
  а `allure-results` и `allure-report` отдаются отдельными артефактами при `if: always()`, то есть и при красной
  суице; в CI рабочий каталог свежий, поэтому артефакт результатов — ровно один прогон, без накопления.
  Хранение обоим артефактам задано `retention-days: 14`: прогон весит ~7,7 МБ (результаты 0,9 + отчёт 6,8),
  а дефолт upload-artifact — 90 дней.
- Готовность порта проверять **только** на `127.0.0.1` нельзя. `vite.config.ts` берёт `server.host` из
  `VITE_FRONT_HOST` (`localhost`), а Node (`dns.lookup` с `verbatim: true`) биндит один адрес — тот, что
  `getaddrinfo` вернул первым: на IPv4-first машине это `127.0.0.1`, на хосте с работающим IPv6 — `::1`, и тогда
  живой сервер выглядит как «порт не поднялся». Проверено локально: `npm run dev -- --host ::1` даёт
  `ss -ltn` → только `[::1]:3001`, проба на `127.0.0.1` уходит в таймаут, двойная проба срабатывает мгновенно.
  Сервер намеренно не пинится на `127.0.0.1`: браузер в тестах и `redirect_uri` `rfr-auth` используют то же имя
  `localhost`, то есть идут на тот же адрес, что и Vite, — а вот probe обязан принять любой из loopback.
- Браузер Playwright в CI ставится сам: `com.microsoft.playwright.impl.driver.jar.DriverJar` при первом
  `Playwright.create()` скачивает Chromium в `~/.cache/ms-playwright` (отказ — переменная
  `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD`), поэтому отдельного шага `playwright install` в воркфлоу нет, только
  `actions/cache` на этот каталог с ключом по `rfr-e2e/build.gradle`. Системные библиотеки Chromium берутся из
  образа раннера; если однажды начнут ругаться — чинится `npx playwright install-deps chromium`.
- Headless по умолчанию `true` (`TestConfig`, `rfr.headless` / `RFR_HEADLESS`), Xvfb в CI не нужен.
- `e2e-stand` запускается при изменениях в `rfr-e2e`, `rfr-api`, `rfr-auth`, `rfr-gql-client` или в общих файлах
  сборки; документация прогон не запускает.

## Права агента
- Политика в одном файле — `.opencode/opencode.jsonc`: 47 shell-правил + 3 на чтение, все вида
  `{action: shell, resource: "rm *", effect: deny}`. Правило ищется по префиксу: `rm *` матчит только команду,
  которая НАЧИНАЕТСЯ с `rm`, поэтому для каждой семьи нужно несколько правил.
- Правила применяются по порядку, выигрывает **последнее** совпадение — то есть `allow`, поставленный после `deny`,
  его перебивает. Сохранённые из промптов разрешения configured `deny` не перебивают, а `policies` умеют только
  жёстко denies поверх всех правил. Если `*` в шаблоне стоит до подкоманды — предупреждение об этом печатается
  только для allow-правил.
- Каталог `.opencode/` обязан лежать в Location сессии или выше: дочерний относительно Location конфиг
  OpenCode не читает. Пока сессия была запущена из каталога выше репозитория, правила не применялись вообще —
  все проверки проходили молча.
- Правила матчатся по тексту команды, поэтому закрыты семьи обходов: `*/rm *` (`/bin/rm`), `* rm *`
  (`env rm`, `sudo rm`, `xargs rm`), `command rm`, `bash -c 'rm …'`, `python3 -c "os.remove"`, `perl -e unlink`,
  `find … -delete`, `unlink`/`shred`/`truncate`/`dd`, составные команды
  (`ls && rm` отсекается целиком), `git -C . push`, `git -c push.default=current push`, `git remote set-url`,
  `git config alias.*`, исполнители-обёртки `watch`/`setsid`/`ionice`/`flock`, `git rm`/`clean`/`reset --hard`/`restore`.
  Проверено живым прогоном: каждая команда возвращает `Permission denied: shell`.
- `mv` в запретах НЕТ — переименование агенту разрешено, и это осознанно оставленная дыра: перемещение равно
  удалению/перезаписи и работает за пределами проекта. Ограничить `mv` только проектом нечем, проверено живьём:
  при `allow mv *` прошли и абсолютный путь назначения, и относительный через `..`, и форма `mv -t <вне> <внутри>`.
  Для shell проверяются только внешний рабочий каталог и пути, которые выводит сканер, — аргументы `mv` в
  `external_directory` не выводятся. Текстовый шаблон тоже не спасает: `*` матчит `/` и `..`, поэтому
  `mv <корень>/* <корень>/*` пропускает `mv <корень>/x <корень>/../../вне`. Сам `external_directory` работает
  лишь для `read`/`edit`/`write`/`patch` (путь канонизируется до матчинга) и вреден здесь: Node лежит вне
  репозитория в `~/node`, запрет доступа вне репозитория ломает сборку фронта.
- Граница только у `deny`: `ask` в текущем клиенте молча одобряется, поэтому ни одно `ask`-правило защите не служит.
- Что текстовые правила НЕ ловят: алиасы, заведённые до сессии (`git ps`); код внутри `./script.sh`, `npm run …`
  и `npx <пакет>` (сплошной запрет `npx` снят — нужен для `npx tsc --noEmit`); удаление чужими процессами
  (`./gradlew clean`, `docker exec <контейнер> … rm`); `python3 - <<'EOF'` исполняет код, хотя `python3 -c *`
  запрещён (матчинг по тексту команды, а не по семантике); стирание файла через edit/write.
  Настоящая граница — песочница и права ОС, а не паттерны.

## MCP
- Серверы — в `.opencode/opencode.jsonc` под `mcp.servers` (в V2 имена серверов НЕ кладутся прямо в `mcp`).
  Проверка подключения: `/opt/OpenCode/resources/opencode-cli mcp list` (`opencode` в `$PATH` нет, CLI только
  в составе приложения).
- Путей вида `/home/<user>/…` в конфиге нет: `{env:NAME}` подставляется внутри `command`, `url` и `environment`,
  поэтому `npx` и браузер заданы от `{env:HOME}` (`{env:HOME}/.local/opt/node22/bin/npx`,
  `{env:HOME}/.cache/ms-playwright/chromium-1243/chrome-linux64/chrome`), а `PATH` собирается как
  `"{env:HOME}/.local/opt/node22/bin:{env:PATH}"` — Node 22 нужен, потому что у `chrome-devtools-mcp`
  `engines` `^20.19 || ^22.12 || >=23`, а системный Node — 18.
- Переменная, которой нет в окружении процесса, подставляется **пустой строкой**: `command` начинается с `` и
  сервер падает с `The argument 'file' cannot be empty` (проверено на `{env:RFR_NPX}`). Автозагрузку `.env`
  из каталога проекта подтвердить не удалось, поэтому в конфиге используются только гарантированно заданные
  `HOME` и `PATH`, а не собственные переменные.
- `chrome-devtools` идёт с `--executablePath` на Chromium из кэша Playwright: Google Chrome в системе НЕ
  установлен. Номер сборки (`chromium-1243`) — часть пути, после обновления браузеров Playwright его править.
  Флаги `--headless --isolated` обязательны.
- `spring` (Spring AI MCP из IDE, `http://127.0.0.1:64442/sse`) и `amplicode`
  (`http://127.0.0.1:63342/api/mcp`) подключаются одинаково — как `type: local` через мост
  `npx -y mcp-remote <url>`, оба на Node 22 из `{env:HOME}`. Для Spring это единственный рабочий способ: сервер
  говорит на устаревшем HTTP+SSE (`GET /sse` отдаёт `event: endpoint` + `/message?sessionId=…`, `POST /sse` →
  `405`, `POST /mcp` → `404`, `POST /message` → `400`), тогда как `type: remote` шлёт Streamable HTTP, и
  `protocol: "legacy"` этого не меняет. `mcp-remote` понимает оба транспорта, поэтому и выбран для обоих.
- `amplicode` сейчас `disabled: true`: встроенный MCP-сервер IDE включается в Settings ▸ AI ▸ MCP Server
  ▸ Enable MCP Server (при выключенном `POST /api/mcp` отвечает `404`, при этом `/api/amplicode/health` = `UP`);
  после включения убрать `disabled` и проверить `mcp list`.
- Серверы с теми же именами объявлены в конфиге каталога выше; проектный конфиг заменяет объект сервера целиком
  (`type`/`url`/`command` в override обязателен), поэтому репозиторный конфиг самодостаточен.

## Хуки
- `.opencode/plugins/java-compile-check/index.js`: после `edit`/`write`/`patch`, затронувших `.java` в
  `rfr-api`/`rfr-auth`/`rfr-e2e`, запускает `./gradlew :<модуль>:compileJava` (для `src/test/` — `compileTestJava`)
  и дописывает вывод в результат инструмента — агент видит ошибку компиляции в той же итерации, а не после
  отдельного прогона сборки. Параллельные правки одного набора задач дают один прогон (повтор отменяется).
  Хук видит только изменения инструментов редактирования: файл, переписанный чужим процессом (`./gradlew`,
  `npm run`, `docker`), он не заметит.
- `.opencode/plugins/ts-typecheck-check/index.js`: после правки `.ts`/`.tsx` в `rfr-gql-client` (кроме
  `node_modules/` и `dist/`) запускает в каталоге модуля `npx --no-install tsc --noEmit` (~4 с) и так же дописывает
  вывод в результат инструмента. Проверяется **весь проект**, а не изменённый файл: `tsc` игнорирует
  `tsconfig.json` (и `strict`, и `noUnusedLocals`), если файлы перечислить в командной строке, — отдельный `.ts`
  проверить в отрыве от проекта нельзя. `--no-install` обязателен: без него при отсутствии `node_modules` npx
  возьмёт из реестра пакет `tsc` (пустышку), а не локальный `typescript`. Хук независим от java-хука: правка
  `.java` типов не проверяет и наоборот.

## Прочее
- Ошибки GraphQL возвращаются с **HTTP 200** и массивом `errors[]`; смотри `extensions.classification`
  (`NOT_FOUND` / `BAD_REQUEST` фронтенд показывает пользователю).
- В `.gitignore` из агентских заметок игнорируется только `docs/`; сам `AGENTS.md` отслеживается git и коммитится.
