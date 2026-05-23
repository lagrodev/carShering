# Module: core-car

## Назначение
Управляет автопарком системы каршеринга: автомобили, марки, модели, классы, фотографии.

## Ответственности
- CRUD операции над автомобилями (только для менеджера/администратора)
- Публичный каталог автомобилей с фильтрацией и пагинацией
- Управление марками, моделями, классами автомобилей
- Загрузка и хранение фотографий автомобилей (MinIO)
- Изменение статуса автомобиля в ответ на события аренды (Kafka)
- Проверка доступности автомобиля

## Граничные условия (что НЕ делает)
- Не знает о клиентах и их данных
- Не создаёт и не управляет договорами аренды
- Не хранит информацию о том, кто арендует машину — только статус
- Не обрабатывает платежи

## Объектная модель

| Сущность | Тип | Описание |
|----------|-----|----------|
| `Car` | AR | Автомобиль. Хранит технические характеристики и статус. |
| `Brand` | Entity | Марка автомобиля (Toyota, BMW...). |
| `CarModel` | Entity | Модель (Camry, X5...). Принадлежит Brand. |
| `CarClass` | Entity | Класс: ECONOMY, COMFORT, BUSINESS, PREMIUM. |
| `CarImage` | Entity | Фотография автомобиля (хранится в MinIO). |

**Value Objects:**
`CarId`, `VIN`, `GosNumber`, `Year`, `CarStatus` (AVAILABLE / RENTED / MAINTENANCE / INACTIVE)

## Сценарии

| # | Сценарий | Actor | Триггер |
|---|----------|-------|---------|
| 1 | Просмотр каталога автомобилей | Любой | GET /api/cars |
| 2 | Просмотр детальной информации | Любой | GET /api/cars/{id} |
| 3 | Фильтрация по классу/марке/цене | Любой | GET /api/cars?class=ECONOMY&... |
| 4 | Добавление автомобиля | Менеджер/Админ | POST /api/admin/cars |
| 5 | Обновление данных автомобиля | Менеджер/Админ | PUT /api/admin/cars/{id} |
| 6 | Удаление автомобиля | Админ | DELETE /api/admin/cars/{id} |
| 7 | Загрузка фотографий | Менеджер/Админ | POST /api/admin/cars/{id}/images |
| 8 | Перевод на ТО | Менеджер/Админ | PATCH /api/admin/cars/{id}/status |
| 9 | Пометить как занятый | Kafka consumer | ContractCreatedEvent |
| 10 | Пометить как свободный | Kafka consumer | ContractCompletedEvent / ContractCancelledEvent |
| 11 | CRUD марок | Менеджер/Админ | POST/PUT/DELETE /api/admin/brands |
| 12 | CRUD моделей и классов | Менеджер/Админ | POST/PUT/DELETE /api/admin/car-models |
| 13 | Получение автомобиля по ID | bff-facade (internal) | GET /internal/cars/{id} |

## API (REST)

→ [contracts/rest/core-car.yaml](../contracts/rest/core-car.yaml)

**Public (через ch-car-adapter):**
- `GET /api/cars` — каталог с пагинацией и фильтрами
- `GET /api/cars/{id}` — детальная информация
- `GET /api/cars/filters/min-max` — диапазоны цен для фильтров
- `GET /api/admin/cars` — каталог для менеджера (все статусы)
- `POST /api/admin/cars` — создание
- `PUT /api/admin/cars/{id}` — обновление
- `DELETE /api/admin/cars/{id}` — удаление
- `POST /api/admin/cars/{id}/images` — загрузка фото
- `DELETE /api/admin/cars/{id}/images/{imageId}` — удаление фото

**Internal (только для bff-facade):**
- `GET /internal/cars/{carId}` — получение автомобиля по ID
- `GET /internal/cars?ids=1,2,3` — batch загрузка нескольких автомобилей

## События

### Публикует
Нет (только реагирует на события).

### Подписывается на
| Топик | Событие | Реакция |
|-------|---------|---------|
| `rental.contract-created` | `ContractCreatedEvent` | Car.status → RENTED |
| `rental.contract-completed` | `ContractCompletedEvent` | Car.status → AVAILABLE |
| `rental.contract-cancelled` | `ContractCancelledEvent` | Car.status → AVAILABLE |

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | CarId, базовые исключения |

## Инфраструктура

| Компонент | Технология | Назначение |
|-----------|-----------|-----------|
| БД | PostgreSQL (схема fleet) | Хранение автомобилей и каталога |
| MinIO | S3-compatible | Хранение фотографий |
| Кэш | Spring Cache | Кэш каталога для публичного API |

## Ключевые классы (из текущего кода)

| Класс | Пакет | Описание |
|-------|-------|----------|
| `CarDomain` | fleet/domain/model | Aggregate Root |
| `CarApplicationServiceImpl` | fleet/application/service | Use cases |
| `CarRepositoryAdapter` | fleet/infrastructure/persistence/adapter | Репозиторий |
| `MinioImageService` | fleet/infrastructure | Хранение фотографий в MinIO |
| `CarController` | fleet/api/rest/all | Публичный REST |
| `AdminCarController` | fleet/api/rest/admin | Admin REST |
