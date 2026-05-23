# Module: auth-service

## Назначение
Переиспользуемая Spring Boot библиотека (starter) для аутентификации и верификации JWT-токенов.

## Ответственности
- Выдача JWT access-токена при успешной аутентификации
- Выдача и ротация refresh-токена
- Верификация JWT-токена в каждом входящем запросе
- Предоставление Spring Security инфраструктуры (фильтры, UserDetailsService)
- Хранение refresh-токенов в БД

## Граничные условия (что НЕ делает)
- Не хранит пользователей — это ответственность core-user
- Не проверяет бизнес-правила доступа (только JWT validity)
- Не управляет правами и ролями — только читает из токена
- Не является отдельным сервисом в Phase 1 (это библиотека)

## Объектная модель

| Сущность | Тип | Описание |
|----------|-----|----------|
| `RefreshToken` | Entity | Хранимый refresh-токен, привязан к ClientId |
| `ClientDetails` | VO / UserDetails | Обёртка над ClientId и ролями для Spring Security |

## API (REST)

Нет публичного REST API. Только предоставляет Spring Beans:
- `JwtService` — выдача и верификация токенов
- `JwtAuthenticationFilter` — фильтр в цепочке Spring Security
- `SecurityConfig` (base) — базовая конфигурация, расширяемая в ch-* модулях

## Конфигурация

```yaml
jwt:
  secret: <256-bit base64 secret>
  access-token-lifetime: 30m
  refresh-token-lifetime: 7d
```

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | Использует ClientId VO |

## Используется в

| Модуль | Как |
|--------|-----|
| ch-user-adapter | Проверка токенов входящих запросов |
| ch-car-adapter | Проверка токенов входящих запросов |
| ch-rental-adapter | Проверка токенов входящих запросов |
| ch-favorites-adapter | Проверка токенов входящих запросов |

## Ключевые классы (из текущего кода)

| Класс | Пакет | Описание |
|-------|-------|----------|
| `JwtService` | identity/infrastructure/security | Генерация и валидация JWT |
| `JwtAuthenticationFilter` | security | Фильтр цепочки безопасности |
| `SecurityConfig` | identity/infrastructure/security | Spring Security конфигурация |
| `ClientDetails` | security | UserDetails реализация |
| `RefreshTokenService` | identity/infrastructure/tokens | CRUD для refresh-токенов |
