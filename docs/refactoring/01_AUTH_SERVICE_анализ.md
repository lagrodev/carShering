# auth-service: полный анализ AS-IS

## Что сейчас реализовано

### Структура файлов (13 файлов)

```
auth/
  config/
    AuthProperties.java          ✓  JWT TTLs, issuer, audience, RSA-ключи
    RsaKeyConfig.java            ✓  Загрузка/генерация RSA KeyPair
  dto/
    TokenPair.java               ✗  МЁРТВЫЙ КОД
  jwt/
    JwtTokenProvider.java        ✓  RS256 генерация и валидация JWT
  jwks/
    JwksController.java          ✓  GET /.well-known/jwks.json
    OidcDiscoveryController.java ✓  GET /.well-known/openid-configuration
  security/
    SecurityConfig.java          ✗  СОДЕРЖИТ МАРШРУТЫ ПРИЛОЖЕНИЯ
    JwtAuthenticationFilter.java ✗  ХОДИТ В БД НА КАЖДОМ ЗАПРОСЕ
    UserPrincipal.java           ✓  UserDetails-обёртка
  token/
    RefreshTokenService.java     ✓  Интерфейс
    RefreshTokenRepository.java  ✓  JPA-репозиторий
    entity/
      RefreshToken.java          ✓  JPA-сущность (car_rental.refresh_tokens)
    impl/
      RefreshTokenServiceImpl.java ✗  TTL захардкожен
```

---

## Проблема 1: SecurityConfig в auth-service (КРИТИЧНО)

**Файл:** `auth/security/SecurityConfig.java`

**Что не так:**
```java
// auth-service — это БИБЛИОТЕКА. Ей незачем знать о маршрутах приложения.
.requestMatchers("/api/car/**").permitAll()       // ← не место для библиотеки
.requestMatchers("/api/filters/**").permitAll()   // ← маршруты fleet-домена!
.requestMatchers("/api/registration").permitAll() // ← маршруты identity-домена!
```

**Дополнительный мёртвый код в SecurityConfig:**
```java
@Bean
public DaoAuthenticationProvider authenticationProvider() { ... }  // не используется
@Bean
public AuthenticationManager authenticationManager(...) { ... }     // не используется
// Аутентификация выполняется вручную в AuthApplicationService (core-user)
```

**Решение:** Перенести `SecurityConfig` в `ch-user-adapter` → `identity/config/SecurityConfig.java`.  
Убрать `DaoAuthenticationProvider` и `AuthenticationManager` из бинов.

---

## Проблема 2: JwtAuthenticationFilter — DB на каждом запросе (КРИТИЧНО)

**Файл:** `auth/security/JwtAuthenticationFilter.java`

**Текущий код:**
```java
String username = claims.getSubject();
UserDetails userDetails = userDetailsService.loadUserByUsername(username);  // ← DB-запрос!

if (!userDetails.isAccountNonLocked()) {  // ← для этого и идём в БД
    response.setStatus(SC_FORBIDDEN);
    return;
}
```

**Почему это плохо:**
- Каждый HTTP-запрос = SELECT к БД (через core-user `ClientDetailsServiceImpl`)
- Смысл stateless JWT — проверка без БД по подписи
- При высокой нагрузке это bottleneck

**Решение:** Добавить `banned` claim в access token. Filter читает claim из токена — никакой БД.

**Что нужно изменить в `JwtTokenProvider.generateAccessToken()`:**
```java
// Добавить:
.claim("banned", principal.isBanned())
```

**Что нужно изменить в `JwtAuthenticationFilter`:**
```java
// БЫЛО:
UserDetails userDetails = userDetailsService.loadUserByUsername(username);
if (!userDetails.isAccountNonLocked()) { ... }

// СТАЛО:
Boolean banned = (Boolean) claims.get("banned");
if (Boolean.TRUE.equals(banned)) {
    response.setStatus(SC_FORBIDDEN);
    response.getWriter().write("Account locked");
    return;
}
Long id = getIdFromClaims(claims);
String email = (String) claims.get("email");
var authorities = jwtTokenProvider.getAuthoritiesFromToken(rawToken);
var principal = new UserPrincipal(id, username, null, email, authorities, false, false, false);
var auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);
SecurityContextHolder.getContext().setAuthentication(auth);
```

---

## Проблема 3: auth-service зависит от core-user (КРИТИЧНО)

**Ситуация:**
- `JwtAuthenticationFilter` инжектирует `UserDetailsService`
- Реализацию (`ClientDetailsServiceImpl`) предоставляет `core-user`
- auth-service не имеет собственной User-сущности

**Нарушение:** auth-service (библиотека JWT/OIDC) зависит от бизнес-домена `core-user`.  
При переходе к true-microservices это невозможно.

**Решение:** Создать в auth-service собственные read-only сущности:
```
auth/user/
  entity/
    AuthUser.java    ← @Immutable-проекция car_rental.client
    AuthRole.java    ← @Immutable-проекция car_rental.role
  repository/
    AuthUserRepository.java
  service/
    AuthUserDetailsService.java  ← заменяет ClientDetailsServiceImpl
```

После этого `ClientDetailsServiceImpl` в core-user можно удалить.

---

## Проблема 4: TokenPair.java — мёртвый код

**Файл:** `auth/dto/TokenPair.java`

```java
public record TokenPair(
    String accessToken,
    String refreshToken,
    String idToken
) {}
```

**Ситуация:** Нигде не используется. Везде в коде используется `AuthResponse` из `core-user`.

**Решение:** Просто удалить файл.

---

## Проблема 5: refreshTokenTtl захардкожен

**Файл:** `auth/token/impl/RefreshTokenServiceImpl.java`

```java
// Константа, нельзя настроить без перекомпиляции:
private static final long REFRESH_TOKEN_TTL_SECONDS = 30L * 24 * 60 * 60;
```

**В AuthProperties.Jwt нет поля refreshTokenTtl:**
```java
public record Jwt(
    Duration accessTokenTtl,   // есть
    Duration idTokenTtl,       // есть
    // refreshTokenTtl         ← ОТСУТСТВУЕТ
    String issuer,
    ...
)
```

**Решение:** Добавить `Duration refreshTokenTtl` в `AuthProperties.Jwt`, использовать в `RefreshTokenServiceImpl`.

---

## Что реализовано правильно

| Компонент | Описание |
|---|---|
| `JwtTokenProvider` | RS256, правильные claims RFC 9068 / OIDC Core §2 |
| `RefreshToken` entity | Хранит хэш, поддерживает revocation |
| `RefreshTokenServiceImpl.rotate()` | Правильная ротация: старый revoked, выдаётся новый |
| `JwksController` | Корректный JWKS (RFC 7517), правильный unsigned BigInteger |
| `OidcDiscoveryController` | Полный OIDC Discovery §3 metadata |
| `UserPrincipal` | Правильная реализация UserDetails с banned/deleted |
| `RsaKeyConfig` | Dev-режим (ephemeral) + production PEM загрузка |
| `AuthProperties` | `*OrDefault()` методы с fallback |
| `@Scheduled` cleanup | Hourly удаление истёкших refresh-токенов |

---

## Текущие claims в access token

```json
{
  "typ": "at+JWT",
  "alg": "RS256"
}
{
  "sub": "login",
  "iss": "http://localhost:8081",
  "iat": 1700000000,
  "exp": 1700000900,
  "jti": "uuid",
  "uid": 42,
  "email": "user@example.com",
  "authorities": ["ROLE_USER"],
  "token_use": "access"
  // "banned" ← ОТСУТСТВУЕТ (нужно добавить)
}
```

## Текущие claims в id token

```json
{
  "typ": "JWT",
  "alg": "RS256"
}
{
  "sub": "42",
  "iss": "http://localhost:8081",
  "aud": "carsharing-app",
  "iat": 1700000000,
  "exp": 1700003600,
  "jti": "uuid",
  "preferred_username": "login",
  "email": "user@example.com",
  "email_verified": true,
  "token_use": "id"
}
```
