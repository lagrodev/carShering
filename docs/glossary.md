# Глоссарий: Ubiquitous Language

Термины домена каршеринга, используемые во всём проекте.
При написании кода, документации и тестов следует использовать **именно эти** слова.

---

## Аббревиатуры и паттерны

| Аббревиатура | Расшифровка | Описание |
|--------------|-------------|----------|
| DDD | Domain-Driven Design | Методология проектирования, ориентированная на домен |
| BC | Bounded Context | Чёткая граница, внутри которой работает единая модель |
| AR | Aggregate Root | Корневая сущность агрегата, единственная точка входа |
| VO | Value Object | Объект без идентичности, определяется значениями |
| ACL | Anti-Corruption Layer | Слой трансляции между двумя контекстами (интеграционный адаптер) |
| ch-* | Channel Adapter | Канальный адаптер — первая точка входа от фронта |
| it-* | Integration Adapter | Интеграционный адаптер — ACL между двумя core |
| BFF | Backend For Frontend | Агрегирующий фасад для фронтенда |
| JWT | JSON Web Token | Токен аутентификации |
| REST | Representational State Transfer | Протокол синхронной коммуникации |

---

## Термины домена

### Пользователь и аутентификация

| Термин | RU | Описание |
|--------|----|----------|
| **Client** | Клиент | Физическое лицо, зарегистрированное в системе. AR в core-user. |
| **ClientId** | ID клиента | Уникальный идентификатор клиента (VO). Используется в shared-kernel. |
| **Document** | Документ | Паспорт или водительское удостоверение клиента. |
| **DocumentType** | Тип документа | Вид документа: PASSPORT, DRIVERS_LICENSE. |
| **VerificationCode** | Код верификации | Одноразовый код, отправляемый на email для подтверждения. |
| **Role** | Роль | Набор прав: USER, ADMIN, MANAGER. |
| **Permission** | Разрешение | Атомарное право на действие (например, CAR_EDIT). |
| **RefreshToken** | Refresh-токен | Долгосрочный токен для обновления JWT. |
| **AccessToken** | Access-токен | Краткосрочный JWT для авторизации запросов (30 мин). |

### Автопарк

| Термин | RU | Описание |
|--------|----|----------|
| **Car** | Автомобиль | Единица автопарка, доступная для аренды. AR в core-car. |
| **CarId** | ID автомобиля | Уникальный идентификатор автомобиля (VO). Используется в shared-kernel. |
| **Brand** | Марка | Производитель автомобиля (Toyota, BMW...). |
| **CarModel** | Модель | Конкретная модель (Camry, X5...). Принадлежит Brand. |
| **CarClass** | Класс | Категория автомобиля: ECONOMY, COMFORT, BUSINESS, PREMIUM. |
| **CarStatus** | Статус автомобиля | Состояние: AVAILABLE, RENTED, MAINTENANCE, INACTIVE. |
| **VIN** | VIN | Vehicle Identification Number — уникальный идентификатор ТС (17 символов). |
| **GosNumber** | Госномер | Государственный регистрационный знак автомобиля. |
| **CarImage** | Фото автомобиля | Изображение, хранящееся в MinIO. |

### Аренда

| Термин | RU | Описание |
|--------|----|----------|
| **Contract** | Договор аренды | Основная сущность аренды. AR в core-rental. |
| **ContractId** | ID договора | Уникальный идентификатор договора (VO). |
| **RentalPeriod** | Период аренды | VO: дата начала и конца аренды. |
| **RentalPrice** | Стоимость аренды | VO: итоговая сумма за период. |
| **ContractStatus** | Статус договора | CREATED → CONFIRMED → ACTIVE → COMPLETED / CANCELLED. |
| **DailyRate** | Дневная ставка | Стоимость аренды за один день. |
| **CancellationFee** | Штраф за отмену | Сумма удержания при отмене подтверждённого договора. |

### Избранное

| Термин | RU | Описание |
|--------|----|----------|
| **FavoriteCar** | Избранный автомобиль | Связь Client ↔ Car. AR в core-favorites. |
| **FavoriteId** | ID избранного | Уникальный идентификатор записи. |

### Оплата

| Термин | RU | Описание |
|--------|----|----------|
| **Payment** | Платёж | Транзакция оплаты за договор аренды. AR в core-payment. |
| **PaymentId** | ID платежа | Уникальный идентификатор платежа (VO). |
| **PaymentStatus** | Статус платежа | PENDING, PROCESSED, FAILED, REFUNDED. |
| **PaymentAmount** | Сумма платежа | VO: сумма + валюта. |

---

## Правила именования в коде

1. Классы доменной модели именуются на **английском** без суффиксов (не `CarEntity`, не `CarModel` — просто `Car`)
2. JPA-сущности суффикс **JpaEntity**: `CarJpaEntity`
3. DTO прикладного уровня: `CarDto`, `ContractDto`
4. DTO API-уровня: `CreateCarRequest`, `CarResponse`
5. Идентификаторы — Value Objects: `CarId`, `ClientId`, `ContractId`
6. Domain Events: суффикс **Event**: `ContractCreatedEvent`
7. Application Services: суффикс **ApplicationService**: `CarApplicationService`
8. Domain Services: суффикс **DomainService**: `RentalDomainService`
9. Repository (интерфейс): суффикс **DomainRepository**: `ContractDomainRepository`
10. Repository (JPA реализация): суффикс **JpaRepository**: `ContractJpaRepository`
11. Repository (адаптер): суффикс **RepositoryAdapter**: `ContractRepositoryAdapter`

---

## Жизненный цикл Contract

```
CREATED → CONFIRMED → ACTIVE → COMPLETED
   ↓           ↓         ↓
CANCELLED  CANCELLED  CANCELLED (с штрафом)
```

| Переход | Триггер | Ответственный |
|---------|---------|---------------|
| → CREATED | Клиент создаёт договор | core-rental |
| CREATED → CONFIRMED | Менеджер подтверждает | core-rental |
| CONFIRMED → ACTIVE | Планировщик (дата начала) | core-rental (scheduler) |
| ACTIVE → COMPLETED | Планировщик (дата конца) | core-rental (scheduler) |
| * → CANCELLED | Клиент/менеджер отменяет | core-rental |

## Жизненный цикл Car

```
AVAILABLE ⇄ RENTED
    ↓
MAINTENANCE
    ↓
INACTIVE
```

| Переход | Триггер |
|---------|---------|
| AVAILABLE → RENTED | ContractCreatedEvent (из core-rental) |
| RENTED → AVAILABLE | ContractCompletedEvent / ContractCancelledEvent |
| * → MAINTENANCE | Административное действие |
| MAINTENANCE → AVAILABLE | Административное действие |
