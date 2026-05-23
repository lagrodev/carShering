# 03. Коммуникация между модулями

---

## Общие принципы

1. **Прямых вызовов между core-* — нет.** core-rental не вызывает core-user напрямую.
2. **Синхрон (REST)** — для операций, требующих результата прямо сейчас (check + proceed).
3. **Асинхрон (Kafka)** — для side-эффектов и реакций (после факта события).
4. **ch-* → core-*** — всегда синхронный REST (или in-process в Phase 1).
5. **core-* → core-*** — **запрещено**. Только через it-* адаптеры (sync) или Kafka (async).

---

## Синхронная коммуникация (REST)

### Схема вызовов (Phase 1 — in-process)

```
Frontend
  │
  ├─▶ ch-user-adapter   ──▶ core-user
  │
  ├─▶ ch-car-adapter    ──▶ core-car
  │
  ├─▶ ch-rental-adapter ──▶ core-rental
  │                             │
  │                             ├─▶ it-user-rental-adapter ──▶ core-user
  │                             │     (проверка статуса клиента)
  │                             │
  │                             └─▶ it-rental-payment-adapter ──▶ core-payment
  │                                   (инициация оплаты)
  │
  ├─▶ ch-favorites-adapter ──▶ core-favorites
  │
  └─▶ bff-facade ──▶ core-car + core-rental + core-user + core-favorites
                      (параллельно, только чтение)
```

### Формат REST-вызовов между модулями

Internal API (не публичные) — только для вызовов между ch-* и core-*, it-* и core-*:

```
Базовый URL: /internal/<context>/**
Аутентификация: service-to-service token (или без auth в Phase 1)
Content-Type: application/json
```

Пример:
- `GET /internal/users/{clientId}/verification-status` — it-user-rental-adapter → core-user
- `POST /internal/payments/process` — it-rental-payment-adapter → core-payment

---

## Асинхронная коммуникация (Kafka)

### Топики и события

| Топик | Событие | Producer | Consumer(s) | Когда |
|-------|---------|---------|-------------|-------|
| `user.email-verified` | `EmailVerifiedEvent` | core-user | core-rental | Email клиента подтверждён |
| `rental.contract-created` | `ContractCreatedEvent` | core-rental | core-car | Договор создан → машина занята |
| `rental.contract-confirmed` | `ContractConfirmedEvent` | core-rental | core-payment | Договор подтверждён → списать деньги |
| `rental.contract-completed` | `ContractCompletedEvent` | core-rental | core-car | Договор завершён → машина свободна |
| `rental.contract-cancelled` | `ContractCancelledEvent` | core-rental | core-car, core-payment | Отмена → машина свободна, возврат |
| `payment.payment-processed` | `PaymentProcessedEvent` | core-payment | core-rental | Оплата успешна |
| `payment.payment-failed` | `PaymentFailedEvent` | core-payment | core-rental | Оплата провалилась → отменить договор |
| `favorites.car-added` | `CarAddedToFavoritesEvent` | core-favorites | (analytics) | Авт. добавлено в избранное |

### Структура Domain Event

```json
{
  "eventId": "uuid",
  "eventType": "ContractCreatedEvent",
  "occurredAt": "2025-05-10T12:00:00Z",
  "aggregateId": "contractId",
  "version": 1,
  "payload": {
    "contractId": "...",
    "clientId": "...",
    "carId": "...",
    "startDate": "...",
    "endDate": "..."
  }
}
```

### Kafka конфигурация

```yaml
# Топики
kafka:
  topics:
    user-email-verified:  user.email-verified
    contract-created:     rental.contract-created
    contract-confirmed:   rental.contract-confirmed
    contract-completed:   rental.contract-completed
    contract-cancelled:   rental.contract-cancelled
    payment-processed:    payment.payment-processed
    payment-failed:       payment.payment-failed

# Настройки producer
  producer:
    acks: all            # гарантия доставки
    retries: 3
    key-serializer: org.apache.kafka.common.serialization.StringSerializer
    value-serializer: org.springframework.kafka.support.serializer.JsonSerializer

# Настройки consumer
  consumer:
    auto-offset-reset: earliest
    enable-auto-commit: false   # ручной commit (at-least-once)
    group-id: carshering-service
```

---

## Phase 1: In-Process вместо HTTP

В Phase 1 (Modular Monolith) все модули работают в одном JVM процессе.
Вызовы между ch-* и core-* — это обычные Spring Bean вызовы (DI injection), не HTTP.

**Как это работает:**

```java
// Phase 1: ch-rental-adapter напрямую инжектирует core-rental application service
@RequiredArgsConstructor
public class ContractController {
    private final ContractApplicationService contractService; // из core-rental module
}

// Phase 2: ch-rental-adapter использует Feign/RestTemplate клиент
@FeignClient(name = "core-rental", url = "${core-rental.url}")
public interface ContractClient {
    @PostMapping("/internal/contracts")
    ContractDto createContract(@RequestBody CreateContractCommand command);
}
```

Кafka в Phase 1 тоже можно заменить на Spring ApplicationEventPublisher для простоты:

```java
// Phase 1 (Spring events)
eventPublisher.publishEvent(new ContractCreatedEvent(...));

// Phase 2 (Kafka)
kafkaTemplate.send("rental.contract-created", contractId, new ContractCreatedEvent(...));
```

---

## Паттерны обработки ошибок

### Синхронный вызов (it-* адаптер → core-*)

```
it-user-rental-adapter → core-user → NotFoundException
    ↓
it-user-rental-adapter ловит исключение
    ↓
Преобразует в доменное исключение core-rental: ClientNotFoundException
    ↓
core-rental обрабатывает бизнес-ошибку
```

### Асинхронный (Kafka — at-least-once)

```
core-rental публикует ContractCreatedEvent
    ↓
core-car consumer получает событие
    ↓
core-car обрабатывает (Car.markAsRented())
    ↓
Если ошибка → retry (Kafka consumer retry topic)
    ↓
После max retries → Dead Letter Topic (DLT)
```

### Dead Letter Topic

| DLT Топик | Источник |
|-----------|---------|
| `rental.contract-created.DLT` | ошибки обработки в core-car |
| `payment.payment-processed.DLT` | ошибки обработки в core-rental |

---

## Correlation ID

Каждый запрос от фронтенда получает уникальный `X-Correlation-Id` заголовок в ch-* адаптере.
Он пробрасывается во все внутренние вызовы и Kafka-события для трассировки.

```java
// В ch-* адаптере
String correlationId = UUID.randomUUID().toString();
MDC.put("correlationId", correlationId);
response.setHeader("X-Correlation-Id", correlationId);
```
