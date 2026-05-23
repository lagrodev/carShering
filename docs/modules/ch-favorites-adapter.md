# Module: ch-favorites-adapter

## Назначение
Канальный адаптер — первая точка входа для запросов фронтенда, связанных с избранными автомобилями.

## Ответственности
- Приём HTTP-запросов: добавить/удалить/список избранного
- Верификация JWT (только авторизованные пользователи)
- Защита: clientId берётся из JWT-токена, не из тела запроса
- Маршрутизация в core-favorites

## Граничные условия (что НЕ делает)
- Не возвращает детали автомобиля (только CarId) — детали через bff-facade
- Не проверяет, существует ли автомобиль в core-car (eventual consistency)
- Не содержит бизнес-логики

## Объектная модель (DTO)

**Request DTOs:**
- `AddFavoriteRequest` — carId

**Response DTOs:**
- `FavoriteResponse` — id, carId, createdAt
- `FavoriteListResponse` — items: [carId, createdAt]

## Сценарии

| # | Сценарий | Auth | Endpoint |
|---|----------|------|----------|
| 1 | Добавить в избранное | USER | `POST /api/favorites` |
| 2 | Удалить из избранного | USER | `DELETE /api/favorites/{carId}` |
| 3 | Список избранных (carId-ы) | USER | `GET /api/favorites` |

## Валидации

| Поле | Правило |
|------|---------|
| carId | Not null, позитивный Long |
| clientId | Из JWT-токена, не из тела |

## API (REST)

→ [contracts/rest/ch-favorites-adapter.yaml](../contracts/rest/ch-favorites-adapter.yaml)

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | ClientId, CarId |
| auth-service | compile | JWT-верификация |
| core-favorites | runtime | Логика избранного |
