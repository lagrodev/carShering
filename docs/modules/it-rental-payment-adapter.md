# Module: it-rental-payment-adapter

## Назначение
Интеграционный адаптер (Anti-Corruption Layer) между core-rental и core-payment.
Переводит запросы core-rental на язык core-payment и обратно.

## Ответственности
- Реализация интерфейса `PaymentPort` из core-rental
- Обращение к internal REST API core-payment
- Трансляция типов: core-rental понятие RentalPrice → PaymentRequest core-payment
- Обработка ошибок core-payment → доменные исключения core-rental

## Граничные условия (что НЕ делает)
- Не содержит бизнес-логики оплаты
- Не принимает запросы напрямую от фронтенда
- Не работает с БД

## Контракт (реализуемый интерфейс из core-rental)

```java
// Определён в core-rental/domain/port/
public interface PaymentPort {

    // Инициировать оплату за договор аренды
    PaymentResult processPayment(ContractId contractId, Money amount);

    // Вернуть средства
    void refundPayment(PaymentId paymentId);
}
```

## Реализация (схема)

```java
@Component
@RequiredArgsConstructor
public class PaymentAdapter implements PaymentPort {

    private final CorePaymentClient corePaymentClient;

    @Override
    public PaymentResult processPayment(ContractId contractId, Money amount) {
        var request = new ProcessPaymentRequest(contractId.value(), amount.value(), amount.currency());
        var response = corePaymentClient.processPayment(request);
        return new PaymentResult(
            new PaymentId(response.paymentId()),
            response.status().equals("PROCESSED")
        );
    }

    @Override
    public void refundPayment(PaymentId paymentId) {
        corePaymentClient.refund(paymentId.value());
    }
}
```

## Internal API core-payment (что вызывает адаптер)

| Endpoint | Метод | Тело | Ответ |
|----------|-------|------|-------|
| `/internal/payments/process` | POST | `{ contractId, amount, currency }` | `{ paymentId, status }` |
| `/internal/payments/{paymentId}/refund` | POST | — | `{ status }` |

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | ContractId, PaymentId, Money |
| core-rental | compile | Реализует PaymentPort из core-rental |
| core-payment | runtime (REST) | Вызывает internal API |
