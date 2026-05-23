# Module: ch-car-adapter

## Назначение
Канальный адаптер — первая точка входа для запросов фронтенда, связанных с автомобилями и автопарком.

## Ответственности
- Приём HTTP-запросов: просмотр каталога, фильтрация, административные операции
- Валидация параметров фильтрации и пагинации
- Верификация JWT и проверка ролей для admin-эндпоинтов
- Обработка multipart-запросов (загрузка фотографий)
- Маршрутизация в core-car

## Граничные условия (что НЕ делает)
- Не хранит данные об автомобилях
- Не проверяет доступность автомобиля для аренды (это core-rental/core-car)
- Не агрегирует данные (isFavorite — это bff-facade)

## Объектная модель (DTO)

**Request DTOs:**
- `CarFilterRequest` — class, brandId, minPrice, maxPrice, page, size
- `CreateCarRequest` — brandId, modelId, classId, vin, gosNumber, year, color, dailyRate
- `UpdateCarRequest` — те же поля, частичное обновление
- `CreateBrandRequest` — name
- `UpdateCarModelRequest` — name, brandId

**Response DTOs:**
- `CarListItemResponse` — id, brand, model, class, dailyRate, status, mainImageUrl
- `CarDetailResponse` — все поля + images[], isFavorite (заполняет bff-facade)
- `BrandResponse` — id, name
- `CarModelResponse` — id, name, brandId
- `CarClassResponse` — id, name

## Сценарии

| # | Сценарий | Auth | Endpoint |
|---|----------|------|----------|
| 1 | Каталог автомобилей | Нет | `GET /api/cars` |
| 2 | Детали автомобиля | Нет | `GET /api/cars/{id}` |
| 3 | Диапазоны цен для фильтра | Нет | `GET /api/cars/filters/min-max` |
| 4 | Список машин (admin) | MANAGER, ADMIN | `GET /api/admin/cars` |
| 5 | Добавить автомобиль | MANAGER, ADMIN | `POST /api/admin/cars` |
| 6 | Обновить автомобиль | MANAGER, ADMIN | `PUT /api/admin/cars/{id}` |
| 7 | Удалить автомобиль | ADMIN | `DELETE /api/admin/cars/{id}` |
| 8 | Загрузить фото | MANAGER, ADMIN | `POST /api/admin/cars/{id}/images` |
| 9 | Удалить фото | MANAGER, ADMIN | `DELETE /api/admin/cars/{id}/images/{imageId}` |
| 10 | Изменить статус | MANAGER, ADMIN | `PATCH /api/admin/cars/{id}/status` |
| 11 | CRUD марок | ADMIN | `POST/PUT/DELETE /api/admin/brands` |
| 12 | CRUD моделей | ADMIN | `POST/PUT/DELETE /api/admin/car-models` |

## Валидации

| Поле | Правило |
|------|---------|
| vin | 17 символов (alphanum, uppercase) |
| gosNumber | Формат российского номера |
| year | От 1990 до текущего года |
| dailyRate | > 0 |
| page | >= 0 |
| size | 1-100 |

## API (REST)

→ [contracts/rest/ch-car-adapter.yaml](../contracts/rest/ch-car-adapter.yaml)

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | CarId, базовые типы |
| auth-service | compile | JWT-верификация |
| core-car | runtime | Каталог и управление автомобилями |
