# Module: it-user-rental-adapter

## Назначение
Интеграционный адаптер (Anti-Corruption Layer) между core-rental и core-user.
Переводит запросы core-rental на язык core-user и обратно.

## Ответственности
- Реализация интерфейса `IdentityPort` из core-rental
- Обращение к internal REST API core-user для проверки статуса клиента
- Трансляция типов: core-user ClientDto → ответ, понятный core-rental
- Обработка ошибок core-user → доменные исключения core-rental
- Кэширование результатов (опционально, для уменьшения нагрузки)

## Граничные условия (что НЕ делает)
- Не содержит бизнес-логики (решение принимает core-rental)
- Не обращается к БД напрямую
- Не вызывает других core-* сервисов
- Не принимает запросы напрямую от фронтенда

## Контракт (реализуемый интерфейс из core-rental)

```java
// Определён в core-rental/domain/port/
public interface IdentityPort {

    // Верифицировал ли клиент свой email?
    boolean isClientVerified(ClientId clientId);

    // Активен ли клиент (не заблокирован)?
    boolean isClientActive(ClientId clientId);

    // Email клиента (для уведомлений)
    String getClientEmail(ClientId clientId);
}
```

## Реализация (схема)

```java
// В it-user-rental-adapter
@Component
@RequiredArgsConstructor
public class IdentityAdapter implements IdentityPort {

    private final CoreUserClient coreUserClient; // REST client → core-user

    @Override
    public boolean isClientVerified(ClientId clientId) {
        try {
            var status = coreUserClient.getVerificationStatus(clientId.value());
            return status.isEmailVerified();
        } catch (ClientNotFoundException e) {
            throw new ClientNotFoundInRentalException(clientId);
        }
    }

    @Override
    public boolean isClientActive(ClientId clientId) {
        var status = coreUserClient.getVerificationStatus(clientId.value());
        return status.isActive();
    }

    @Override
    public String getClientEmail(ClientId clientId) {
        return coreUserClient.getEmail(clientId.value());
    }
}
```

## Internal API core-user (что вызывает адаптер)

| Endpoint | Метод | Ответ |
|----------|-------|-------|
| `/internal/users/{clientId}/verification-status` | GET | `{ isEmailVerified: bool, isActive: bool }` |
| `/internal/users/{clientId}/email` | GET | `{ email: "..." }` |

## Обработка ошибок

| Ошибка core-user | Исключение core-rental |
|-----------------|----------------------|
| 404 Not Found | `ClientNotFoundException` |
| 503 Unavailable | `IdentityServiceUnavailableException` (с retry) |

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | ClientId |
| core-rental | compile | Реализует IdentityPort из core-rental |
| core-user | runtime (REST) | Вызывает internal API |

## Используется в

| Модуль | Как |
|--------|-----|
| core-rental | Через интерфейс IdentityPort (Spring DI) |
