# Module: core-rental

## Назначение
Управляет договорами аренды автомобилей: создание, подтверждение, активация, завершение, отмена.

## Ответственности
- Создание договора аренды с проверкой клиента и расчётом стоимости
- Подтверждение договора менеджером и инициация оплаты
- Автоматическая активация договора по дате начала (планировщик)
- Автоматическое завершение договора по дате конца (планировщик)
- Отмена договора с расчётом штрафа (если уже подтверждён)
- Фильтрация и просмотр договоров (клиентом и менеджером)
- Публикация Domain Events для синхронизации с fleet и payment

## Граничные условия (что НЕ делает)
- Не хранит данные о клиентах — только ClientId
- Не хранит данные об автомобилях — только CarId
- Не обрабатывает платёж напрямую — делегирует в core-payment через it-адаптер
- Не управляет статусом автомобиля — публикует событие, core-car сам меняет статус

## Объектная модель

| Сущность | Тип | Описание |
|----------|-----|----------|
| `Contract` | AR | Договор аренды. Инкапсулирует все инварианты аренды. |
| `RentalPeriod` | VO | Дата начала + дата конца аренды. |
| `RentalPrice` | VO | Итоговая стоимость аренды (daily_rate × days). |
| `ContractStatus` | VO (enum) | CREATED / CONFIRMED / ACTIVE / COMPLETED / CANCELLED |

**Value Objects:** `ContractId`, `RentalPeriod`, `RentalPrice`, `ContractStatus`

## Сценарии

| # | Сценарий | Actor | Триггер |
|---|----------|-------|---------|
| 1 | Создание договора | Клиент | POST /api/contracts |
| 2 | Просмотр своих договоров | Клиент | GET /api/contracts/my |
| 3 | Просмотр договора | Клиент | GET /api/contracts/{id} |
| 4 | Отмена договора клиентом | Клиент | DELETE /api/contracts/{id} |
| 5 | Список всех договоров | Менеджер/Админ | GET /api/admin/contracts |
| 6 | Подтверждение договора | Менеджер/Админ | PATCH /api/admin/contracts/{id}/confirm |
| 7 | Отмена договора менеджером | Менеджер/Админ | DELETE /api/admin/contracts/{id} |
| 8 | Активация договора | Система (scheduler) | Наступила дата начала |
| 9 | Завершение договора | Система (scheduler) | Наступила дата конца |
| 10 | Реакция на успешную оплату | Kafka consumer | PaymentProcessedEvent |
| 11 | Реакция на провал оплаты | Kafka consumer | PaymentFailedEvent → отмена |

## Инварианты домена

```
Contract.create() проверяет:
  1. Клиент верифицирован (isClientVerified → it-user-rental-adapter)
  2. Клиент активен (isClientActive → it-user-rental-adapter)
  3. Период аренды: start < end, минимум 1 день
  4. Автомобиль должен быть AVAILABLE на момент создания (через Kafka / eventual consistency)

Contract.confirm() проверяет:
  1. Статус == CREATED
  2. Инициирует оплату (processPayment → it-rental-payment-adapter)

Contract.cancel() проверяет:
  1. Нельзя отменить COMPLETED
  2. Если CONFIRMED или ACTIVE → начисляется CancellationFee
```

## API (REST)

→ [contracts/rest/core-rental.yaml](../contracts/rest/core-rental.yaml)

**Public (через ch-rental-adapter):**
- `POST /api/contracts` — создание договора
- `GET /api/contracts/my` — список договоров текущего клиента
- `GET /api/contracts/{id}` — просмотр договора
- `DELETE /api/contracts/{id}` — отмена
- `GET /api/admin/contracts` — список всех (менеджер)
- `PATCH /api/admin/contracts/{id}/confirm` — подтверждение

**Internal (только для bff-facade):**
- `GET /internal/contracts/{contractId}` — договор по ID
- `GET /internal/contracts?clientId=&page=&size=` — договоры клиента

## События

### Публикует
| Топик | Событие | Когда | Payload |
|-------|---------|-------|---------|
| `rental.contract-created` | `ContractCreatedEvent` | Contract создан | contractId, clientId, carId, period |
| `rental.contract-confirmed` | `ContractConfirmedEvent` | Contract подтверждён | contractId, amount |
| `rental.contract-completed` | `ContractCompletedEvent` | Contract завершён | contractId, carId |
| `rental.contract-cancelled` | `ContractCancelledEvent` | Contract отменён | contractId, carId, cancellationFee |

### Подписывается на
| Топик | Событие | Реакция |
|-------|---------|---------|
| `payment.payment-processed` | `PaymentProcessedEvent` | Обновить статус → CONFIRMED или перейти к следующему шагу |
| `payment.payment-failed` | `PaymentFailedEvent` | Отменить договор, уведомить клиента |

## Зависимости от других модулей

| Модуль | Тип | Причина |
|--------|-----|---------|
| shared-kernel | compile | ContractId, ClientId, CarId, Money |
| it-user-rental-adapter | runtime | Проверка статуса и верификации клиента |
| it-rental-payment-adapter | runtime | Инициация оплаты при подтверждении |

## Инфраструктура

| Компонент | Технология | Назначение |
|-----------|-----------|-----------|
| БД | PostgreSQL (схема rental) | Хранение договоров |
| Scheduler | Spring @Scheduled | Активация и завершение договоров |
| Kafka Producer | KafkaTemplate | Публикация событий |
| Kafka Consumer | @KafkaListener | Получение событий оплаты |

## Ключевые классы (из текущего кода)

| Класс | Пакет | Описание |
|-------|-------|----------|
| `Contract` | rental/domain/model | Aggregate Root |
| `RentalDomainServiceImpl` | rental/domain/service | Расчёт штрафа, бизнес-правила |
| `ContractApplicationServiceImpl` | rental/application/service | Оркестрация use cases |
| `ContractRepositoryAdapter` | rental/infrastructure/persistence/adapter | Репозиторий |
| `IdentityAdapter` | rental/infrastructure/adapter | → переедет в it-user-rental-adapter |
| `ContractScheduledTasks` | rental/infrastructure/scheduler | Автоактивация/завершение |
| `ContractController` | rental/api/rest/all | Публичный REST |
| `AdminContractController` | rental/api/rest/admin | Admin REST |
