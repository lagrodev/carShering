# Техническая БД событий и вызовов адаптеров

Полный каталог HTTP-вызовов и Kafka-событий, в которых участвуют `ch-*` и `it-*` адаптеры.

---

## Раздел 1 — Канальные адаптеры (ch-*)

Каждый `ch-*` адаптер принимает запрос от фронтенда, проверяет JWT/роли, валидирует DTO и делает один HTTP-вызов к соответствующему `core-*` сервису.

---

### 1.1 ch-user-adapter (:8083)

| # | Публичный endpoint | Метод | JWT / Роль | Валидация | Вызов к core-user | Ответ фронту | Ошибки |
|---|-------------------|-------|-----------|-----------|-------------------|-------------|--------|
| 1 | `/api/auth/register` | POST | — (публичный) | `@Valid RegisterRequest` | `POST /internal/users` | `201 Created` + `UserResponse` | 409 если email/login занят |
| 2 | `/api/auth/login` | POST | — (публичный) | `@Valid LoginRequest` | `POST /internal/users/auth` → auth-service | `200` + `TokenPair` | 401 неверные данные |
| 3 | `/api/auth/refresh` | POST | — (публичный) | refreshToken не blank | auth-service | `200` + новый `TokenPair` | 401 просроченный токен |
| 4 | `/api/auth/logout` | POST | JWT (любая роль) | — | auth-service (инвалидировать refresh) | `204` | 401 без токена |
| 5 | `/api/profile` | GET | JWT (USER) | — | `GET /internal/users/{clientId}` | `200` + `ClientResponse` | 404 клиент не найден |
| 6 | `/api/profile` | PUT | JWT (USER) | `@Valid UpdateProfileRequest` | `PUT /internal/users/{clientId}` | `200` + `ClientResponse` | 422 бизнес-ошибка |
| 7 | `/api/profile/documents` | POST | JWT (USER) | multipart + тип документа | `POST /internal/users/{clientId}/documents` | `201` + `DocumentResponse` | 400 неверный формат |
| 8 | `/api/admin/clients` | GET | JWT (ADMIN) | pageable params | `GET /internal/users?page=&size=` | `200` + `Page<ClientResponse>` | 403 не ADMIN |
| 9 | `/api/admin/clients/{id}/ban` | PATCH | JWT (ADMIN) | id > 0 | `PATCH /internal/users/{id}/ban` | `200` | 404 клиент не найден |
| 10 | `/api/admin/clients/{id}/unban` | PATCH | JWT (ADMIN) | id > 0 | `PATCH /internal/users/{id}/unban` | `200` | 404 клиент не найден |

**Правило обработки ошибок ch-user-adapter:**
- `NotFoundException` от core-user → `404 Not Found`
- `AlreadyExistsException` → `409 Conflict`
- `ValidationException` → `422 Unprocessable Entity`
- `@Valid` провал → `400 Bad Request` (до вызова core-user)

---

### 1.2 ch-car-adapter (:8084)

| # | Публичный endpoint | Метод | JWT / Роль | Валидация | Вызов к core-car | Ответ | Ошибки |
|---|-------------------|-------|-----------|-----------|-----------------|-------|--------|
| 1 | `/api/cars` | GET | — (публичный) | `page, size, status` query params | `GET /internal/cars` | `200` + `Page<CarResponse>` | — |
| 2 | `/api/cars/{id}` | GET | — (публичный) | id > 0 | `GET /internal/cars/{id}` | `200` + `CarDetailResponse` | 404 |
| 3 | `/api/cars/{id}/availability` | GET | — (публичный) | `from, to` — корректные ISO даты | `GET /internal/cars/{id}/availability?from=&to=` | `200` + `AvailabilityResponse` | 404, 400 |
| 4 | `/api/admin/cars` | POST | JWT (ADMIN) | `@Valid CreateCarRequest` | `POST /internal/cars` | `201` + `CarResponse` | 422 VIN/GosNumber дубликат |
| 5 | `/api/admin/cars/{id}` | PUT | JWT (ADMIN) | `@Valid UpdateCarRequest` | `PUT /internal/cars/{id}` | `200` + `CarResponse` | 404, 422 |
| 6 | `/api/admin/cars/{id}` | DELETE | JWT (ADMIN) | id > 0 | `DELETE /internal/cars/{id}` | `204` | 404, 409 (в аренде) |
| 7 | `/api/admin/cars/{id}/image` | POST | JWT (ADMIN) | multipart/form-data, ≤10MB | `POST /internal/cars/{id}/image` → core-car → MinIO | `200` + imageUrl | 400 формат, 413 размер |
| 8 | `/api/admin/cars/{id}/status` | PATCH | JWT (ADMIN) | `status` в enum CarStateType | `PATCH /internal/cars/{id}/status` | `200` | 409 неверный переход |

---

### 1.3 ch-rental-adapter (:8085)

| # | Публичный endpoint | Метод | JWT / Роль | Валидация | Вызов к core-rental | Ответ | Ошибки |
|---|-------------------|-------|-----------|-----------|--------------------|----|--------|
| 1 | `/api/contracts` | POST | JWT (USER) | `@Valid CreateContractRequest`; `startDate < endDate`; срок ≥ 1 день | `POST /internal/contracts` | `201` + `ContractResponse` | 409 авто занято, 422 клиент не верифицирован |
| 2 | `/api/contracts` | GET | JWT (USER) | pageable | `GET /internal/contracts?clientId={из токена}` | `200` + `Page<ContractResponse>` | — |
| 3 | `/api/contracts/{id}` | GET | JWT (USER\|ADMIN) | id > 0; USER видит только свои | `GET /internal/contracts/{id}` | `200` + `ContractResponse` | 404, 403 чужой договор |
| 4 | `/api/contracts/{id}/cancel` | PATCH | JWT (USER\|ADMIN) | id > 0 | `PATCH /internal/contracts/{id}/cancel` | `200` | 409 нельзя отменить ACTIVE |
| 5 | `/api/admin/contracts` | GET | JWT (ADMIN) | pageable + фильтры status, clientId | `GET /internal/contracts` | `200` + `Page<ContractResponse>` | 403 не ADMIN |
| 6 | `/api/admin/contracts/{id}/confirm` | PATCH | JWT (ADMIN) | id > 0 | `PATCH /internal/contracts/{id}/confirm` | `200` | 404, 409 нельзя подтвердить |
| 7 | `/api/admin/contracts/{id}/complete` | PATCH | JWT (ADMIN) | id > 0 | `PATCH /internal/contracts/{id}/complete` | `200` | 404, 409 |

**Специальная валидация в ch-rental-adapter:**
- `startDate` должна быть в будущем (минимум +1 час от now)
- `startDate < endDate`
- Срок аренды — максимум 30 дней (настраиваемый параметр)
- `clientId` из JWT должен совпадать с `clientId` в созданном договоре (USER-роль)

---

### 1.4 ch-favorites-adapter (:8086)

| # | Публичный endpoint | Метод | JWT / Роль | Валидация | Вызов к core-favorites | Ответ | Ошибки |
|---|-------------------|-------|-----------|-----------|----------------------|-------|--------|
| 1 | `/api/favorites` | GET | JWT (USER) | — | `GET /internal/favorites/{clientId из токена}` | `200` + `List<FavoriteResponse>` | — |
| 2 | `/api/favorites/{carId}` | POST | JWT (USER) | carId > 0 | `POST /internal/favorites/{clientId}/cars/{carId}` | `201` | 409 уже в избранном |
| 3 | `/api/favorites/{carId}` | DELETE | JWT (USER) | carId > 0 | `DELETE /internal/favorites/{clientId}/cars/{carId}` | `204` | 404 не в избранном |
| 4 | `/api/favorites/{carId}/exists` | GET | JWT (USER) | carId > 0 | `GET /internal/favorites/{clientId}/cars/{carId}/exists` | `200` + `{"exists": bool}` | — |

**Правило безопасности:** `clientId` всегда берётся из JWT-токена, никогда из тела запроса. Нельзя управлять чужим избранным.

---

## Раздел 2 — Интеграционные адаптеры (it-*)

`it-*` адаптеры реализуют **порты** из `core-rental`, изолируя его от деталей других контекстов.

---

### 2.1 it-user-rental-adapter

**Реализует интерфейс `IdentityPort` из `core-rental`.**

#### Таблица вызовов (Phase 2 — HTTP)

| Метод интерфейса | HTTP-вызов к core-user | Request | Response | Ошибка → исключение core-rental |
|-----------------|----------------------|---------|----------|--------------------------------|
| `isClientVerified(ClientId)` | `GET /internal/users/{id}/verification-status` | — | `{"verified": bool}` | `ClientNotVerifiedException` если `false` |
| `isClientActive(ClientId)` | `GET /internal/users/{id}/status` | — | `{"status": "ACTIVE"\|"BANNED"}` | `ClientBannedException` если BANNED |
| `getClientEmail(ClientId)` | `GET /internal/users/{id}/email` | — | `{"email": "..."}` | `ClientNotFoundException` если 404 |

#### Схема ответов core-user для it-адаптера

```json
// GET /internal/users/{id}/verification-status
{ "clientId": 42, "verified": true }

// GET /internal/users/{id}/status
{ "clientId": 42, "status": "ACTIVE" }

// GET /internal/users/{id}/email
{ "clientId": 42, "email": "ivan@example.com" }
```

#### Стратегия ошибок

| HTTP-статус от core-user | Действие адаптера | Исключение для core-rental |
|--------------------------|------------------|---------------------------|
| `200` | Нормальная работа | — |
| `404` | Клиент не найден | `ClientNotFoundException(clientId)` |
| `503` / таймаут | Retry 3 раза с задержкой 500ms | `ServiceUnavailableException("core-user")` |

#### Phase 1 (in-process)

```java
@Component
public class ClientVerificationAdapter implements IdentityPort {
    private final ClientApplicationService clientService;

    @Override
    public boolean isClientVerified(ClientId clientId) {
        return clientService.isEmailVerified(clientId.value());
    }

    @Override
    public boolean isClientActive(ClientId clientId) {
        return clientService.isActive(clientId.value());
    }

    @Override
    public String getClientEmail(ClientId clientId) {
        return clientService.getEmail(clientId.value());
    }
}
```

---

### 2.2 it-rental-payment-adapter

**Реализует интерфейс `PaymentPort` из `core-rental`.**

#### Таблица вызовов (Phase 2 — HTTP)

| Метод интерфейса | HTTP-вызов к core-payment | Request body | Response | Ошибка → исключение |
|-----------------|--------------------------|-------------|----------|---------------------|
| `processPayment(ContractId, Money)` | `POST /internal/payments/process` | `ProcessPaymentRequest` | `PaymentResult` | `PaymentFailedException` |
| `refundPayment(PaymentId)` | `POST /internal/payments/{id}/refund` | — | `RefundResult` | `RefundFailedException` |

#### Схема запросов/ответов

```json
// POST /internal/payments/process — Request
{
  "contractId": 100,
  "amount": { "value": 15000.00, "currency": "RUB" }
}

// POST /internal/payments/process — Response
{
  "paymentId": 55,
  "contractId": 100,
  "status": "PROCESSED",
  "processedAt": "2026-05-17T12:00:00Z"
}

// POST /internal/payments/{id}/refund — Response
{
  "paymentId": 55,
  "status": "REFUNDED",
  "refundedAt": "2026-05-17T13:00:00Z"
}
```

#### Стратегия ошибок

| HTTP-статус от core-payment | Действие адаптера | Результат для core-rental |
|-----------------------------|-------------------|--------------------------|
| `200` PROCESSED | Успех | `PaymentResult.success(paymentId)` |
| `422` FAILED | Платёж отклонён | `PaymentResult.failure(reason)` → договор → CANCELLED |
| `503` / таймаут | Retry 3 раза | `PaymentServiceUnavailableException` |

#### Phase 1 (in-process)

```java
@Component
public class PaymentAdapter implements PaymentPort {
    private final PaymentApplicationService paymentService;

    @Override
    public PaymentResult processPayment(ContractId contractId, Money amount) {
        return paymentService.processPayment(
            new PaymentRequest(contractId.value(), amount)
        );
    }

    @Override
    public void refundPayment(PaymentId paymentId) {
        paymentService.refundPayment(paymentId.value());
    }
}
```

---

## Раздел 3 — Сводная таблица Kafka-событий адаптеров

| Топик | Событие | Producer | Consumer | Триггер | Retry | DLT |
|-------|---------|---------|---------|---------|-------|-----|
| `user.email-verified` | `EmailVerifiedEvent` | core-user | core-rental | Клиент подтвердил email | 3 | — |
| `rental.contract-created` | `ContractCreatedEvent` | core-rental | core-car | Договор создан | 3 | `rental.contract-created.DLT` |
| `rental.contract-confirmed` | `ContractConfirmedEvent` | core-rental | core-payment | Договор подтверждён менеджером | 3 | — |
| `rental.contract-completed` | `ContractCompletedEvent` | core-rental | core-car | Аренда завершена | 3 | `rental.contract-completed.DLT` |
| `rental.contract-cancelled` | `ContractCancelledEvent` | core-rental | core-car, core-payment | Договор отменён | 3 | `rental.contract-cancelled.DLT` |
| `payment.payment-processed` | `PaymentProcessedEvent` | core-payment | core-rental | Платёж принят | 3 | `payment.payment-processed.DLT` |
| `payment.payment-failed` | `PaymentFailedEvent` | core-payment | core-rental | Платёж отклонён | 3 | — |
| `favorites.car-added` | `CarAddedToFavoritesEvent` | core-favorites | (аналитика) | Авто добавлено в избранное | 0 | — |

---

## Раздел 4 — Consumer Group Map

| Consumer Group | Сервис | Топики-подписки |
|---------------|--------|-----------------|
| `core-car-group` | core-car | `rental.contract-created`, `rental.contract-completed`, `rental.contract-cancelled` |
| `core-rental-payment-group` | core-rental | `payment.payment-processed`, `payment.payment-failed` |
| `core-rental-user-group` | core-rental | `user.email-verified` |
| `core-payment-group` | core-payment | `rental.contract-confirmed` |

Разные группы для разных топиков в одном сервисе (core-rental) — для независимого управления offset.

---

## Раздел 5 — Схема Kafka-сообщения (конверт)

Все события используют единый конверт из `shared-kernel`:

```json
{
  "eventId":       "uuid-v4 — уникальный ID события",
  "eventType":     "ContractCreatedEvent — имя класса",
  "occurredAt":    "2026-05-17T12:00:00Z — ISO-8601 UTC",
  "aggregateId":   "100 — ID агрегата-источника",
  "version":       1,
  "correlationId": "uuid-v4 — ID запроса от фронтенда (из MDC)",
  "payload":       { ... }
}
```

**Гарантии:**
- **At-least-once** — consumer должен быть идемпотентным
- Партиционирование по `aggregateId` — порядок событий одного агрегата сохраняется
- `enable.auto.commit = false` — ручной commit после успешной обработки
