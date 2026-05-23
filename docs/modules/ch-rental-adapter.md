# Module: ch-rental-adapter

## Назначение
Канальный адаптер — первая точка входа для запросов фронтенда, связанных с договорами аренды.

## Ответственности
- Приём HTTP-запросов: создание, просмотр, отмена договоров
- Валидация дат (start < end, минимум 1 день, дата в будущем)
- Верификация JWT (клиент видит только свои договоры)
- Проверка ролей для admin-эндпоинтов
- Маршрутизация в core-rental
- Защита: клиент не может передать чужой clientId в запросе

## Граничные условия (что НЕ делает)
- Не проверяет верификацию клиента (это core-rental через it-user-rental)
- Не рассчитывает стоимость аренды (это core-rental)
- Не агрегирует данные об автомобиле/клиенте в ответе (это bff-facade)

## Объектная модель (DTO)

**Request DTOs:**
- `CreateContractRequest` — carId, startDate, endDate
- `FilterContractRequest` — status, clientId, carId, dateFrom, dateTo, page, size
- `UpdateContractRequest` — статус (для менеджера)

**Response DTOs:**
- `ContractResponse` — id, clientId, carId, startDate, endDate, status, dailyRate, totalPrice, cancellationFee
- `ContractListResponse` — страница ContractResponse

## Сценарии

| # | Сценарий | Auth | Endpoint |
|---|----------|------|----------|
| 1 | Создать договор | USER (verified) | `POST /api/contracts` |
| 2 | Мои договоры | USER | `GET /api/contracts/my` |
| 3 | Просмотр договора | USER (свой) | `GET /api/contracts/{id}` |
| 4 | Отмена договора | USER (свой) | `DELETE /api/contracts/{id}` |
| 5 | Все договоры | MANAGER, ADMIN | `GET /api/admin/contracts` |
| 6 | Подтверждение | MANAGER, ADMIN | `PATCH /api/admin/contracts/{id}/confirm` |
| 7 | Отмена (admin) | MANAGER, ADMIN | `DELETE /api/admin/contracts/{id}` |

## Валидации

| Поле | Правило |
|------|---------|
| startDate | Не в прошлом |
| endDate | После startDate, минимум +1 день |
| carId | Not null, позитивный Long |
| clientId (в token) | Берётся из JWT, не из тела запроса |

## Бизнес-проверки в адаптере

```
// Клиент не может указать чужой clientId
Long clientIdFromToken = securityContext.getClientId();
// clientId в запросе игнорируется — берётся из токена
```

## API (REST)

→ [contracts/rest/ch-rental-adapter.yaml](../contracts/rest/ch-rental-adapter.yaml)

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | ContractId, ClientId, CarId |
| auth-service | compile | JWT-верификация |
| core-rental | runtime | Бизнес-логика аренды |
