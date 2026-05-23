# Module: core-favorites

## Назначение
Управляет списком избранных автомобилей клиента.

## Ответственности
- Добавление автомобиля в избранное
- Удаление автомобиля из избранного
- Получение списка избранных автомобилей клиента
- Проверка: является ли автомобиль избранным для клиента

## Граничные условия (что НЕ делает)
- Не хранит данные об автомобилях — только CarId
- Не хранит данные о клиентах — только ClientId
- Не проверяет существование клиента или автомобиля в других контекстах
- Не влияет на процесс бронирования и оплаты

## Объектная модель

| Сущность | Тип | Описание |
|----------|-----|----------|
| `FavoriteCar` | AR | Связь клиент-автомобиль. Уникальна по (clientId, carId). |

**Value Objects:** `FavoriteId`, `ClientId` (из shared-kernel), `CarId` (из shared-kernel)

## Сценарии

| # | Сценарий | Actor | Триггер |
|---|----------|-------|---------|
| 1 | Добавить в избранное | Клиент | POST /api/favorites |
| 2 | Удалить из избранного | Клиент | DELETE /api/favorites/{carId} |
| 3 | Список избранных | Клиент | GET /api/favorites |
| 4 | Проверить избранное | bff-facade (internal) | GET /internal/favorites/check?clientId=&carId= |
| 5 | Batch-проверка | bff-facade (internal) | POST /internal/favorites/check-batch |

## API (REST)

→ [contracts/rest/core-favorites.yaml](../contracts/rest/core-favorites.yaml)

**Public (через ch-favorites-adapter):**
- `POST /api/favorites` — добавить
- `DELETE /api/favorites/{carId}` — удалить
- `GET /api/favorites` — список (возвращает только CarId, детали — через bff-facade)

**Internal (только для bff-facade):**
- `GET /internal/favorites/check?clientId={id}&carId={id}` — проверка isFavorite
- `POST /internal/favorites/check-batch` — batch проверка для списка машин

## События

### Публикует
| Топик | Событие | Когда |
|-------|---------|-------|
| `favorites.car-added` | `CarAddedToFavoritesEvent` | Автомобиль добавлен в избранное (опционально) |
| `favorites.car-removed` | `CarRemovedFromFavoritesEvent` | Удалён из избранного (опционально) |

### Подписывается на
Нет.

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | ClientId, CarId, базовые исключения |

**Нет интеграционного адаптера** — favorites использует ClientId и CarId напрямую из shared-kernel,
не требуя данных о самом клиенте или автомобиле.

## Инфраструктура

| Компонент | Технология | Назначение |
|-----------|-----------|-----------|
| БД | PostgreSQL (схема favorites) | Хранение избранного, UNIQUE(client_id, car_id) |

## Ключевые классы (из текущего кода)

| Класс | Пакет | Описание |
|-------|-------|----------|
| `FavoriteCar` | favorites/domain/model | Aggregate Root |
| `FavoriteApplicationServiceImpl` | favorites/application/service | Use cases |
| `FavoriteDomainAdapter` | favorites/infrastructure | Repository Adapter |
| `FavoriteController` | favorites/api/rest | REST endpoint |
