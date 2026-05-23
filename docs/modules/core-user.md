# Module: core-user

## Назначение
Управляет клиентами системы каршеринга: регистрация, профиль, документы, верификация.

## Ответственности
- Регистрация нового клиента
- Верификация email через одноразовый код
- Управление профилем клиента (имя, телефон, email)
- Загрузка и управление документами клиента (паспорт, водительское удостоверение)
- Административные операции: просмотр, блокировка, разблокировка клиентов
- Сброс пароля через email
- Предоставление статуса клиента для других контекстов (через internal API)

## Граничные условия (что НЕ делает)
- Не управляет аутентификацией и JWT (это auth-service)
- Не знает о существовании автомобилей, договоров, избранного
- Не инициирует оплату

## Объектная модель

| Сущность | Тип | Описание |
|----------|-----|----------|
| `Client` | AR | Клиент системы. Содержит персональные данные и статус. |
| `Document` | Entity | Документ клиента (паспорт / вод. удостоверение). |
| `DocumentType` | VO | Тип документа: PASSPORT, DRIVERS_LICENSE. |
| `Role` | Entity | Роль пользователя. Содержит набор Permission. |
| `Permission` | VO | Атомарное право на действие. |
| `VerificationCode` | Entity | Одноразовый код для верификации email. |

**Value Objects:**
`ClientId`, `Email`, `Login`, `Phone`, `Password` (bcrypt), `DocumentNumber`, `DocumentSeries`

## Сценарии

| # | Сценарий | Actor | Триггер |
|---|----------|-------|---------|
| 1 | Регистрация клиента | Анонимный | POST /api/auth/register |
| 2 | Верификация email | Клиент | POST /api/auth/verify-email?code=... |
| 3 | Повторная отправка кода | Клиент | POST /api/auth/resend-code |
| 4 | Аутентификация (login) | Клиент | POST /api/auth/login |
| 5 | Обновление токена | Клиент | POST /api/auth/refresh |
| 6 | Просмотр профиля | Клиент | GET /api/profile |
| 7 | Обновление профиля | Клиент | PUT /api/profile |
| 8 | Сброс пароля | Клиент | POST /api/auth/reset-password |
| 9 | Загрузка документа | Клиент | POST /api/profile/documents |
| 10 | Список клиентов | Менеджер/Админ | GET /api/admin/clients |
| 11 | Верификация документа | Менеджер/Админ | PATCH /api/admin/clients/{id}/documents/{docId}/verify |
| 12 | Блокировка клиента | Админ | PATCH /api/admin/clients/{id}/block |
| 13 | Получение статуса клиента | it-user-rental (internal) | GET /internal/users/{id}/status |

## API (REST)

→ [contracts/rest/core-user.yaml](../contracts/rest/core-user.yaml)

**Public (через ch-user-adapter):**
- `POST /api/auth/register`
- `POST /api/auth/verify-email`
- `POST /api/auth/login`
- `POST /api/auth/refresh`
- `GET/PUT /api/profile`
- `POST /api/profile/documents`
- `GET /api/admin/clients`
- `PATCH /api/admin/clients/{id}/documents/{docId}/verify`

**Internal (только для it-адаптеров, не через ch-):**
- `GET /internal/users/{clientId}/verification-status`
- `GET /internal/users/{clientId}/email`

## События

### Публикует
| Топик | Событие | Когда |
|-------|---------|-------|
| `user.email-verified` | `EmailVerifiedEvent` | Клиент успешно верифицировал email |

### Подписывается на
Нет.

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | ClientId, базовые исключения |

## Инфраструктура

| Компонент | Технология | Назначение |
|-----------|-----------|-----------|
| БД | PostgreSQL (схема identity) | Хранение клиентов, документов |
| Email | SMTP / Mailpit (dev) | Отправка кодов верификации |
| Кэш | Spring Cache | Кэш статуса клиента для it-адаптера |

## Ключевые классы (из текущего кода)

| Класс | Пакет | Описание |
|-------|-------|----------|
| `Client` | identity/domain/model | Aggregate Root |
| `ClientApplicationServiceImpl` | identity/application/service | Use cases |
| `AuthApplicationService` | identity/application/service | Аутентификация |
| `ClientRepositoryAdapter` | identity/infrastructure/persistence/adapter | Репозиторий |
| `EmailServiceImpl` | identity/infrastructure/email | Отправка email |
| `AuthController` | identity/api/rest | REST endpoint регистрации/входа |
| `ProfileController` | identity/api/rest | REST endpoint профиля |
