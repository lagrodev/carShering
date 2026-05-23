# Module: ch-user-adapter

## Назначение
Канальный адаптер — первая точка входа для запросов фронтенда, связанных с пользователями и аутентификацией.

## Ответственности
- Приём HTTP-запросов от фронтенда (аутентификация, регистрация, профиль)
- Валидация входных данных (`@Valid`, `@NotBlank`, формат email/телефона)
- Верификация JWT-токена (через auth-service)
- Проверка ролей и прав доступа (`@PreAuthorize`)
- Маршрутизация запроса в core-user
- Форматирование ответа core-user → API response

## Граничные условия (что НЕ делает)
- Не содержит бизнес-логики (логика регистрации — в core-user)
- Не работает с БД напрямую
- Не вызывает другие core-* сервисы
- Не агрегирует данные из нескольких источников (это задача bff-facade)

## Объектная модель (DTO)

**Request DTOs:**
- `RegistrationRequest` — login, email, phone, password, firstName, lastName
- `AuthRequest` — login/email, password
- `UpdateProfileRequest` — firstName, lastName, phone
- `ResetPasswordRequest` — email
- `UploadDocumentRequest` — type, series, number

**Response DTOs:**
- `AuthResponse` — accessToken, refreshToken, expiresIn
- `UserResponse` — id, login, email, phone, firstName, lastName, isVerified, roles
- `DocumentResponse` — id, type, status, verifiedAt

## Сценарии

| # | Сценарий | Auth | Endpoint |
|---|----------|------|----------|
| 1 | Регистрация | Нет | `POST /api/auth/register` |
| 2 | Верификация email | Нет | `POST /api/auth/verify-email?code=...` |
| 3 | Повторная отправка кода | Нет | `POST /api/auth/resend-code` |
| 4 | Вход | Нет | `POST /api/auth/login` |
| 5 | Обновление токена | Нет | `POST /api/auth/refresh` |
| 6 | Просмотр профиля | USER | `GET /api/profile` |
| 7 | Обновление профиля | USER | `PUT /api/profile` |
| 8 | Сброс пароля | Нет | `POST /api/auth/forgot-password` |
| 9 | Загрузка документа | USER | `POST /api/profile/documents` |
| 10 | Список клиентов | MANAGER, ADMIN | `GET /api/admin/clients` |
| 11 | Верификация документа | MANAGER, ADMIN | `PATCH /api/admin/clients/{id}/documents/{docId}/verify` |
| 12 | Блокировка клиента | ADMIN | `PATCH /api/admin/clients/{id}/block` |

## Валидации

| Поле | Правило |
|------|---------|
| email | Формат email, уникальность (проверяет core-user) |
| password | Минимум 8 символов, латиница + цифры |
| phone | Формат +7XXXXXXXXXX |
| login | 4-20 символов, только a-z0-9_ |
| Даты | Не пустые, формат ISO 8601 |

## API (REST)

→ [contracts/rest/ch-user-adapter.yaml](../contracts/rest/ch-user-adapter.yaml)

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | Базовые типы |
| auth-service | compile | JWT-верификация, Spring Security |
| core-user | runtime (in-process Phase 1, REST Phase 2) | Бизнес-логика |
