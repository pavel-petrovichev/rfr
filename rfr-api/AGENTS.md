# AGENTS.md — rfr-api (GraphQL API)

## Обзор

GraphQL API сервис (порт **8081**). Spring Boot 4.1.1, Java 25, DGS Framework.
Обслуживает запросы фронтенда: пользователи, дружба, страны, лента, фото.
Данные пользователя/стран/дружбы — реальные (MySQL). Лента/фото/лайки/статистика — **mock** из JSON.

## Архитектура слоёв

```
Controller (GraphQL) → Service Interface → ServiceImpl → Repository → MySQL
                     ↘ FeedMockData (mock, из classpath JSON)
```

## GraphQL Controller-ы (DGS @Controller)

| Контроллер | Auth | Операции |
|---|---|---|
| `UserQueryController` | `hasAuthority('read')` | `user`, `users`; FieldResolver: `friends`, `incomeInvitations`, `outcomeInvitations` |
| `UserMutationController` | `hasAuthority('write')` | `user` (update), `friendship` (add/accept/decline/remove) |
| `CountryQueryController` | `hasAuthority('read')` | `countries` |
| `FeedMockQueryController` | `hasAuthority('read')` | `feed`; FieldResolvers: `Feed.photos`, `Feed.stat`, `Photo.likes` |
| `PhotoMockMutationController` | `hasAuthority('write')` | `photo` (create), `deletePhoto` |

- Все контроллеры из пакета `io.student.rangiffler.controller`.
- Безопасность: `@PreAuthorize` на уровне класса; JWT из `rfr-auth` (audience `rangiffler-api`).
- Текущий пользователь извлекается через `@AuthenticationPrincipal Jwt principal` → `principal.getSubject()` = username.
- Пагинация: аргументы `page`/`size`, дефолт 0/10 (users) или 0/12 (photos).

## Модель данных (JPA)

**Схема:** `rangiffler-api` (MySQL 8.4, localhost:3306, root/secret)

| Entity | Таблица | Поля | Связи |
|---|---|---|---|
| `UserEntity` | `user` | id:UUID, username, firstname, lastName, avatar:byte[] | `@ManyToOne country` (LAZY); referencedBy FriendshipEntity (requester, addressee) |
| `CountryEntity` | `country` | id:UUID, name, code, flag:byte[] | referencedBy UserEntity |
| `FriendshipEntity` | `friendship` | id:UUID, status:enum, createdAt, respondedAt, version:long (optimistic lock) | `@ManyToOne requester`, `@ManyToOne addressee` (оба → UserEntity, LAZY) |

**Mock-таблицы** (есть в DDL, но не используются Java-кодом): `photo`, `like`, `photo_like`, `statistic`.

### Ключевые особенности схемы friendship
- Уникальный индекс по паре пользователей через generated columns: `user_low_id`/`user_high_id` (least/greatest).
- CHECK: `requester_id <> addressee_id`, `status in ('PENDING', 'ACCEPTED')`.
- `@Version` на `version` — оптимистичная блокировка.

## Репозитории

| Репозиторий | Entity | Кастомные методы |
|---|---|---|
| `UserRepository` | UserEntity | `findByUsername`; 8 HQL-запросов с JOIN friendship → `UserWithStatus` projection (allUsers, friends, income/outcome invitations, с/без searchQuery) |
| `FriendshipRepository` | FriendshipEntity | `findPair(first, second)` — находит friendship в любом направлении |
| `CountryRepository` | CountryEntity | (только JpaRepository) |

### Projection
`UserWithStatus` — constructor expression из HQL: `(id, username, firstname, lastName, avatar, country.code, country.name, country.flag, friendshipStatus, isRequester)`.

## Сервисы

| Интерфейс | Реализация | Injections |
|---|---|---|
| `UserService` (io.student.rangiffler.service.api) | `UserServiceImpl` | UserRepository, CountryRepository, FriendshipRepository |
| `CountryService` (io.student.rangiffler.service.api) | `CountryServiceImpl` | CountryRepository |

`FeedMockData` (@Component) — читает `classpath:query_feed.json` / `query_feed_with_friends.json`, парсит через `tools.jackson.databind.ObjectMapper` (Jackson 3!).

## Конфигурация

- `RangifflerApiConfiguration` (@EnableWebSecurity, @EnableMethodSecurity):
  - SecurityFilterChain: CSRF off, POST `/graphql` permitAll, остальное auth; JWT resource server, authorities из claim `authorities` (prefix "").
  - `RuntimeWiringConfigurer` — регистрирует `ExtendedScalars.Date` (→ `java.time.LocalDate`).
- `GraphQlExceptionResolver` (DataFetcherExceptionResolverAdapter):
  - `ResourceNotFoundException` → errorType `NOT_FOUND`
  - `FriendshipActionException` → errorType `BAD_REQUEST`
  - Ошибки возвращаются с HTTP 200 + `errors[].extensions.classification`.

## Сгенерированная модель (DGS codegen)

Классы `io.student.rangiffler.model.types.*` (User, Photo, Country, Feed, Stat, Likes, Like, UserInput, FriendshipInput, PhotoInput, FriendStatus) **генерируются** из `src/main/resources/graphql/query.graphqls`.
- **Не править руками.** Маппинги: `UserConnection` → `Page<User>`, `PhotoConnection` → `Page<Photo>`, скаляр `Date` → `java.time.LocalDate`.
- Генерация: задача `generateJava` (плагин `com.netflix.dgs.codegen`).

## Утилиты

- `BytesAsString` / `StringAsBytes` — конвертация `byte[] ↔ String` (base64 data URI) для avatar/flag.
- `GqlQueryPaginationAndSort` — устаревшая/вспомогательная.

## Мок: что реально, а что нет

| Данные | Источник | Сохранение |
|---|---|---|
| Пользователи, страны, дружба | MySQL (JPA) | Да |
| Лента (feed), фото, лайки, статистика | `resources/mock/*.json` | **НЕТ** — мутации photo/deletePhoto возвращают success без записи в БД |

## Типичные ошибки

- Jackson: `tools.jackson.databind.*`, НЕ `com.fasterxml.jackson.databind.*`.
- HQL `@Query` не проверяется при `gradle build` — только при старте с живой БД.
- `createNewUserIfNotPresent` — первый запрос пользователя автоматически создаёт запись (username из JWT).

## Запуск

```bash
# 1. MySQL должен быть на 3306 (docker compose up -d в корне)
# 2. MySQL на 3306 — обязателен; rfr-auth на 9001 нужен для проверки токенов,
#    без него api стартует, но запросы с Bearer дают 401
cd rfr-api && ../gradlew bootRun
```

Порт: **8081**. GraphiQL: `http://localhost:8081/graphiql`.

## Миграции (Flyway)

Расположение: `src/main/resources/db/migration/rangiffler-api/`.
Единственный файл: `V1__schema_init.sql` — создаёт таблицы `country`, `user`, `friendship`, `photo`, `like`, `photo_like`, `statistic`, индексы и seed-данные стран (base64 flags).
`ddl-auto: none` — Hibernate НЕ создаёт таблицы.
