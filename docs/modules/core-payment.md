# Module: core-payment

## Назначение
Обрабатывает платежи за договоры аренды. В Phase 1 — заглушка (stub), всегда успешная.

## Ответственности
- Принятие запроса на оплату от core-rental (через it-rental-payment-adapter)
- Создание записи о платеже
- (Phase 1) Немедленное подтверждение платежа (stub)
- (Phase 2) Интеграция с внешним эквайером (YooKassa / Stripe)
- Публикация результата оплаты в Kafka
- Возврат средств при отмене договора

## Граничные условия (что НЕ делает)
- Не знает о деталях договора — только contractId и сумма
- Не знает о клиентах
- Не принимает запросы напрямую от фронтенда (только от it-rental-payment-adapter)

## Объектная модель

| Сущность | Тип | Описание |
|----------|-----|----------|
| `Payment` | AR | Платёж за договор аренды. |
| `PaymentAmount` | VO | Сумма + валюта. |
| `PaymentStatus` | VO (enum) | PENDING / PROCESSED / FAILED / REFUNDED. |

**Value Objects:** `PaymentId`, `ContractId` (из shared-kernel), `Money` (из shared-kernel)

## Сценарии

| # | Сценарий | Actor | Триггер |
|---|----------|-------|---------|
| 1 | Обработка платежа | it-rental-payment-adapter | POST /internal/payments/process |
| 2 | Возврат средств | it-rental-payment-adapter | POST /internal/payments/{id}/refund |
| 3 | Получение статуса платежа | Менеджер/internal | GET /internal/payments/{id} |

## API (REST)

→ [contracts/rest/core-payment.yaml](../contracts/rest/core-payment.yaml)

**Internal (только для it-rental-payment-adapter):**
- `POST /internal/payments/process` — обработать платёж
- `POST /internal/payments/{paymentId}/refund` — возврат
- `GET /internal/payments/{paymentId}` — статус платежа

**Нет публичного API** — клиенты не взаимодействуют с core-payment напрямую.

## Phase 1 — Stub реализация

```java
@Service
public class PaymentApplicationServiceImpl implements PaymentApplicationService {

    @Override
    public PaymentResult processPayment(ContractId contractId, Money amount) {
        var payment = Payment.create(PaymentId.generate(), contractId, amount);
        payment.markAsProcessed(); // stub: всегда успешно
        paymentRepository.save(payment);
        eventPublisher.publish(new PaymentProcessedEvent(payment.getId(), contractId, amount));
        return PaymentResult.success(payment.getId());
    }

    @Override
    public void refundPayment(PaymentId paymentId) {
        var payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new NotFoundException("Payment not found"));
        payment.markAsRefunded();
        paymentRepository.save(payment);
    }
}
```

## События

### Публикует
| Топик | Событие | Когда | Payload |
|-------|---------|-------|---------|
| `payment.payment-processed` | `PaymentProcessedEvent` | Платёж успешен | paymentId, contractId, amount |
| `payment.payment-failed` | `PaymentFailedEvent` | Платёж провалился | paymentId, contractId, reason |

### Подписывается на
Нет.

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | PaymentId, ContractId, Money |

## Инфраструктура

| Компонент | Технология | Назначение |
|-----------|-----------|-----------|
| БД | PostgreSQL (схема payment) | Хранение платежей |
| Kafka Producer | KafkaTemplate | Публикация результата оплаты |
