# Каталог Kafka-событий

Все Domain Events, циркулирующие в системе через Kafka.

---

## Общие требования к событиям

### Базовая структура конверта

```json
{
  "eventId":     "uuid-v4",
  "eventType":   "ContractCreatedEvent",
  "occurredAt":  "2025-05-10T12:00:00Z",
  "aggregateId": "contractId-значение",
  "version":     1,
  "correlationId": "uuid-запроса-от-фронта",
  "payload": { ... }
}
```

### Гарантии
- **At-least-once** delivery (consumer может получить дубликат)
- Consumer должен быть **идемпотентным** (повторная обработка не ломает данные)
- Партицирование по `aggregateId` для сохранения порядка событий агрегата

---

## Топик: `user.email-verified`

| Атрибут | Значение |
|---------|----------|
| Producer | core-user |
| Consumer(s) | core-rental (проверка перед активацией) |
| Партиционирование | По clientId |
| Retention | 7 дней |

### Событие: `EmailVerifiedEvent`

```json
{
  "eventId": "e1f2...",
  "eventType": "EmailVerifiedEvent",
  "occurredAt": "2025-05-10T10:00:00Z",
  "aggregateId": "clientId-значение",
  "version": 1,
  "correlationId": "req-uuid",
  "payload": {
    "clientId": 42,
    "email": "user@example.com",
    "verifiedAt": "2025-05-10T10:00:00Z"
  }
}
```

**Реакция core-rental:** обновить кэш статуса клиента (optional).

---

## Топик: `rental.contract-created`

| Атрибут | Значение |
|---------|----------|
| Producer | core-rental |
| Consumer(s) | core-car |
| Партиционирование | По carId |
| Retention | 30 дней |

### Событие: `ContractCreatedEvent`

```json
{
  "eventId": "...",
  "eventType": "ContractCreatedEvent",
  "occurredAt": "2025-05-10T12:00:00Z",
  "aggregateId": "contractId-значение",
  "version": 1,
  "payload": {
    "contractId": 100,
    "clientId": 42,
    "carId": 7,
    "startDate": "2025-05-15T10:00:00Z",
    "endDate": "2025-05-20T10:00:00Z",
    "totalPrice": {
      "amount": 15000.00,
      "currency": "RUB"
    }
  }
}
```

**Реакция core-car:** `Car.status → RENTED`

---

## Топик: `rental.contract-confirmed`

| Атрибут | Значение |
|---------|----------|
| Producer | core-rental |
| Consumer(s) | core-payment |
| Партиционирование | По contractId |
| Retention | 30 дней |

### Событие: `ContractConfirmedEvent`

```json
{
  "eventType": "ContractConfirmedEvent",
  "aggregateId": "contractId-значение",
  "payload": {
    "contractId": 100,
    "clientId": 42,
    "amount": {
      "value": 15000.00,
      "currency": "RUB"
    },
    "confirmedAt": "2025-05-11T09:00:00Z"
  }
}
```

**Реакция core-payment:** инициировать платёж (Phase 2, в Phase 1 — синхронно через it-адаптер).

---

## Топик: `rental.contract-completed`

| Атрибут | Значение |
|---------|----------|
| Producer | core-rental |
| Consumer(s) | core-car |
| Партиционирование | По carId |
| Retention | 30 дней |

### Событие: `ContractCompletedEvent`

```json
{
  "eventType": "ContractCompletedEvent",
  "aggregateId": "contractId-значение",
  "payload": {
    "contractId": 100,
    "carId": 7,
    "clientId": 42,
    "completedAt": "2025-05-20T10:00:00Z"
  }
}
```

**Реакция core-car:** `Car.status → AVAILABLE`

---

## Топик: `rental.contract-cancelled`

| Атрибут | Значение |
|---------|----------|
| Producer | core-rental |
| Consumer(s) | core-car, core-payment |
| Партиционирование | По carId |
| Retention | 30 дней |

### Событие: `ContractCancelledEvent`

```json
{
  "eventType": "ContractCancelledEvent",
  "aggregateId": "contractId-значение",
  "payload": {
    "contractId": 100,
    "carId": 7,
    "clientId": 42,
    "cancellationFee": {
      "amount": 1500.00,
      "currency": "RUB"
    },
    "cancelledAt": "2025-05-12T15:00:00Z",
    "cancelledBy": "CLIENT"
  }
}
```

**Реакция core-car:** `Car.status → AVAILABLE`
**Реакция core-payment:** инициировать возврат (за вычетом cancellationFee)

---

## Топик: `payment.payment-processed`

| Атрибут | Значение |
|---------|----------|
| Producer | core-payment |
| Consumer(s) | core-rental |
| Партиционирование | По contractId |
| Retention | 30 дней |

### Событие: `PaymentProcessedEvent`

```json
{
  "eventType": "PaymentProcessedEvent",
  "aggregateId": "paymentId-значение",
  "payload": {
    "paymentId": 55,
    "contractId": 100,
    "amount": {
      "value": 15000.00,
      "currency": "RUB"
    },
    "processedAt": "2025-05-11T09:00:05Z"
  }
}
```

**Реакция core-rental:** подтвердить договор, обновить статус (CONFIRMED).

---

## Топик: `payment.payment-failed`

| Атрибут | Значение |
|---------|----------|
| Producer | core-payment |
| Consumer(s) | core-rental |
| Партиционирование | По contractId |
| Retention | 30 дней |

### Событие: `PaymentFailedEvent`

```json
{
  "eventType": "PaymentFailedEvent",
  "aggregateId": "paymentId-значение",
  "payload": {
    "paymentId": 56,
    "contractId": 100,
    "reason": "INSUFFICIENT_FUNDS",
    "failedAt": "2025-05-11T09:00:05Z"
  }
}
```

**Реакция core-rental:** отменить договор автоматически → опубликовать `ContractCancelledEvent`.

---

## Топик: `favorites.car-added` (опционально)

| Атрибут | Значение |
|---------|----------|
| Producer | core-favorites |
| Consumer(s) | (аналитика, рекомендации — будущее) |
| Партиционирование | По clientId |
| Retention | 7 дней |

### Событие: `CarAddedToFavoritesEvent`

```json
{
  "eventType": "CarAddedToFavoritesEvent",
  "payload": {
    "clientId": 42,
    "carId": 7,
    "addedAt": "2025-05-10T14:00:00Z"
  }
}
```

---

## Dead Letter Topics (DLT)

| DLT Топик | Источник ошибки |
|-----------|----------------|
| `rental.contract-created.DLT` | core-car не смог обработать событие |
| `rental.contract-cancelled.DLT` | core-car или core-payment не смог обработать |
| `payment.payment-processed.DLT` | core-rental не смог обработать |
| `payment.payment-failed.DLT` | core-rental не смог обработать |

При попадании в DLT — алерт в мониторинг, ручное вмешательство.

---

## Phase 1: Замена Kafka на Spring Events

В Phase 1 (Modular Monolith) события публикуются через `ApplicationEventPublisher`:

```java
// Вместо kafkaTemplate.send(...)
applicationEventPublisher.publishEvent(new ContractCreatedEvent(...));

// Consumer — @EventListener
@EventListener
@Async
public void on(ContractCreatedEvent event) {
    var car = carRepository.findById(new CarId(event.carId()));
    car.markAsRented(event.contractId());
    carRepository.save(car);
}
```

Переход на Kafka — замена аннотации `@EventListener` на `@KafkaListener` и
`ApplicationEventPublisher` на `KafkaTemplate`, остальной код не меняется.
