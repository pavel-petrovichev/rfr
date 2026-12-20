# AGENTS.md — rfr-auth (OAuth 2.0 / OIDC Authorization Server)

## Обзор

Сервер авторизации (порт **9001**). Spring Boot 4.1.1, Java 25, Spring Authorization Server.
Выдаёт JWT-токены для `rfr-api`. Имеет Thymeleaf-страницы логина и регистрации.
Протокол: OAuth 2.0 Authorization Code + PKCE + OIDC.

## Архитектура слоёв

```
Controller (Thymeleaf) → UserService → UserRepository → MySQL
Spring Authorization Server (встроенные endpoints: /oauth2/*, /.well-known/*, /connect/*)
SecurityFilterChain × 2 (authorization server + default)
```

## Контроллеры (Spring MVC)

| Контроллер | Path | Назначение |
|---|---|---|
| `LoginController` | `GET /login`, `GET /` | Страница логина; редирект на фронт если нет OAuth-сессии |
| `RegisterController` | `GET /register`, `POST /register` | Форма регистрации + обработка |
| `CustomErrorController` | `GET /error` | Кастомная страница ошибки |

Все из пакета `io.student.rangiffler.controller`.

## Безопасность (2 SecurityFilterChain)

### Chain 1 — `@Order(1)` authorizationServerSecurityFilterChain
- Matcher: `authorizationServer.getEndpointsMatcher()` (все OAuth2/OIDC endpoints).
- CSRF включён (стандартная защита форм).
- Аутентификация через formLogin + session.
- Нестандартное: `PublicClientRevocationAuthenticationConverter` + `PublicClientRevocationAuthenticationProvider` — позволяют публичному клиенту (`client-authentication-methods: none`) вызывать token revocation по `client_id` без секрета.
- OIDC logout: `OidcClearCookiesLogoutHandler` удаляет cookie `XSRF-TOKEN` и `JSESSIONID`.

### Chain 2 — `@Order(2)` defaultSecurityFilterChain
- PermitAll: `/.well-known/**`, `/register`, `/error`, `/images/**`, `/styles/**`, `/scripts/**`, `/fonts/**`.
- Всё остальное: authenticated (formLogin → `/login`).

## Модель данных (JPA)

**Схема:** `rangiffler-auth` (MySQL 8.4, localhost:3306, root/secret)

| Entity | Таблица | Поля | Связи |
|---|---|---|---|
| `UserEntity` | `user` | id:UUID, username (unique), password, enabled, accountNonExpired, accountNonLocked, credentialsNonExpired | `@OneToMany authorities` (EAGER, cascade ALL, mappedBy="user") |
| `AuthorityEntity` | `authority` | id:UUID, authority:enum(read/write) | `@ManyToOne user` (EAGER) |

PK `user`: composite `(id, username)`. Таблица `authority`: FK на `user.id`, enum `('read','write')`.

## Репозитории

| Репозиторий | Entity | Методы |
|---|---|---|
| `UserRepository` | UserEntity | `findByUsername(String)` (наследует JpaRepository) |

## Сервисы

| Класс | Интерфейс | Injections | Назначение |
|---|---|---|---|
| `UserServiceImpl` (@Component) | `UserService` (io.student.rangiffler.service.api) | UserRepository, PasswordEncoder | `registerUser(username, password)` — создаёт UserEntity + authorities(read, write) |
| `DatabaseUserDetailsService` (@Component) | `UserDetailsService` (Spring Security) | UserRepository | `loadUserByUsername` — загрузка из БД для formLogin |

## Конфигурация

### `RangifflerAuthServiceConfig` (@Configuration, @EnableWebSecurity)

Ключевые @Bean:
- `authorizationServerSecurityFilterChain` / `defaultSecurityFilterChain` — security.
- `jwkSource()` — генерация **RSA 2048** ключа **при каждом старте** (UUID keyID). ⚠️ Все ранее выданные токены становятся невалидны после рестарта.
- `jwtDecoder(jwkSource)` — для валидации собственных токенов.
- `authorizationServerSettings()` — issuer = `rangiffler-auth.base-uri` (http://localhost:9001).
- `passwordEncoder()` — `DelegatingPasswordEncoder` (префикс `{bcrypt}` и др.).

### `AccessTokenCustomizer` (@Component, `OAuth2TokenCustomizer<JwtEncodingContext>`)

При генерации access token:
- Добавляет claim `authorities` = списокGrantedAuthority (без префикса FACTOR_).
- Устанавливает audience = `rangiffler-api` (из `rangiffler-api.audience`).

### `PublicClientRevocationAuthenticationConverter` / `Provider`
Обеспечивают, что публичный клиент без secret может отзывать токены (converter определяет revocation request по параметрам).

### `ThemeCookieFilter`
Фильтр для работы с темой UI через cookie (не влияет на auth-пайплайн).

## Валидация (кастомная)

| Аннотация | Назначение |
|---|---|
| `@EqualPasswords` | Пароль == подтверждение (на RegistrationForm) |
| `@NoWhitespace` | Поле не содержит пробелов (на username) |

## OAuth 2.0 клиент (в application.yaml)

Единственный клиент `oidc-client`:
- client-id: `client`, PKCE, без секрета
- grant: `authorization_code`
- scopes: `openid`, `profile`
- redirect: `http://localhost:3001/authorized`
- post-logout: `http://localhost:3001/logout`
- require-consent: true
- access token TTL: 30m, auth code TTL: 5m

## Endpoints авторизационного сервера

Spring Authorization Server автоматически предоставляет (issuer = `http://localhost:9001`):
- `GET /.well-known/openid-configuration`
- `GET /oauth2/jwks`
- `POST /oauth2/authorize`
- `POST /oauth2/token`
- `POST /oauth2/introspect`
- `POST /oauth2/revoke`
- `POST /connect/logout`

## Связь с rfr-api

- `rfr-api` валидирует JWT через JWKS с `http://localhost:9001/oauth2/jwks`.
- Требует audience = `rangiffler-api`, authorities `read`/`write`.
- Claim `sub` = username → `rfr-api` использует его для поиска/создания пользователя.

## Порядок запуска

```bash
# 1. MySQL на 3306 (docker compose up -d в корне)
# 2. rfr-auth: желательно до rfr-api — второму он нужен при первой проверке токена, а не при старте
cd rfr-auth && ../gradlew bootRun
```

## Миграции (Flyway)

Расположение: `src/main/resources/db/migration/rangiffler-auth/`.
Единственный файл: `V1__schema_init.sql` — создаёт `user` (composite PK, 4 boolean-флага) и `authority` (enum, FK).
`ddl-auto: none`.

## Важные предупреждения

- **RSA-ключ генерируется при каждом старте.** После рестарта `rfr-auth` все выданные токены невалидны → фронтенд должен перелогиниться.
- **UUID пользователя** в `rangiffler-auth` и `rangiffler-api` — **разные**. Связь только по `username`.
- Фронтенд должен слать **access token**, не `id_token` (у id_token `aud` = `client`, а не `rangiffler-api`).
