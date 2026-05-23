# Module: bff-facade

## Назначение
Backend For Frontend — агрегирует данные из нескольких core-сервисов в один ответ для фронтенда.

## Ответственности
- Агрегация данных об автомобиле: core-car + core-favorites (isFavorite)
- Агрегация данных о договоре: core-rental + core-car (детали машины) + core-user (данные клиента)
- Параллельные запросы к нескольким core (CompletableFuture)
- Возврат обогащённых DTO фронтенду

## Граничные условия (что НЕ делает)
- Не содержит бизнес-логики
- Не выполняет операции записи (только чтение; мутации — через ch-* адаптеры)
- Не хранит данные в БД
- Не проверяет авторизацию на уровне бизнес-правил (только JWT для ClientId)

## Объектная модель (агрегированные DTO)

**CarDetailBffResponse:**
```
{
  id, brand, model, class,
  vin, gosNumber, year, color, dailyRate,
  status, images[],
  isFavorite: boolean  ← из core-favorites
}
```

**CarListBffResponse:**
```
{
  items: [{
    id, brand, model, class, dailyRate, status, mainImageUrl,
    isFavorite: boolean  ← из core-favorites (batch check)
  }],
  totalElements, page, size
}
```

**ContractDetailBffResponse:**
```
{
  id, status, startDate, endDate, totalPrice, cancellationFee,
  car: { id, brand, model, mainImageUrl }  ← из core-car
  client: { id, firstName, lastName, email }  ← из core-user (для менеджера)
}
```

## Сценарии

| # | Endpoint | Агрегирует | Auth |
|---|----------|-----------|------|
| 1 | `GET /api/bff/cars` | core-car + core-favorites (batch) | Нет / USER |
| 2 | `GET /api/bff/cars/{id}` | core-car + core-favorites | Нет / USER |
| 3 | `GET /api/bff/contracts/my` | core-rental + core-car (per contract) | USER |
| 4 | `GET /api/bff/contracts/{id}` | core-rental + core-car + core-user | USER / MANAGER |
| 5 | `GET /api/bff/admin/contracts` | core-rental + core-car + core-user (batch) | MANAGER, ADMIN |

## Схема параллельных запросов (пример)

```
GET /api/bff/cars/{id}?clientId=42
  │
  ├─▶ GET /internal/cars/{id}              → core-car       ┐
  │                                                           ├── параллельно
  └─▶ GET /internal/favorites/check?       → core-favorites  ┘
          clientId=42&carId={id}
  │
  ◀── merge results
  │
  return CarDetailBffResponse
```

```java
// Параллельные запросы
CompletableFuture<CarDetailDto> carFuture =
    CompletableFuture.supplyAsync(() -> carClient.getById(carId));

CompletableFuture<Boolean> favoriteFuture =
    CompletableFuture.supplyAsync(() -> favoritesClient.isFavorite(clientId, carId));

return CompletableFuture.allOf(carFuture, favoriteFuture)
    .thenApply(v -> bffMapper.toDetailResponse(
        carFuture.join(),
        favoriteFuture.join()
    ));
```

## API (REST)

→ [contracts/rest/bff-facade.yaml](../contracts/rest/bff-facade.yaml)

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | Базовые типы, ClientId |
| auth-service | compile | JWT для определения clientId из токена |
| core-car | runtime | Данные об автомобилях |
| core-rental | runtime | Данные о договорах |
| core-user | runtime | Данные о клиентах (для менеджера) |
| core-favorites | runtime | Статус избранного |

## Ключевые классы (из текущего кода, перемещаются сюда)

| Класс | Откуда | Описание |
|-------|--------|----------|
| `CarFacade` | fleet/api/facade | Агрегация car + isFavorite |
| `ContractResponseFacade` | rental/api/facade | Агрегация contract + car + client |
