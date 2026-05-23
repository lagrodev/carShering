# 04. Логическая модель данных

Концептуальная модель — независимо от физической реализации в БД.
Каждый bounded context имеет **свою схему** в PostgreSQL.

---

## Принцип: Database per Context

| Bounded Context | Схема PostgreSQL | Таблицы |
|-----------------|-----------------|---------|
| Identity (core-user) | `car_rental.identity` | clients, documents, document_types, roles, permissions, refresh_tokens, verification_codes |
| Fleet (core-car) | `car_rental.fleet` | cars, brands, car_models, car_classes, car_states, images, model_names |
| Rental (core-rental) | `car_rental.rental` | contracts, rental_states |
| Favorites (core-favorites) | `car_rental.favorites` | favorites |
| Payment (core-payment) | `car_rental.payment` | payments |

**Правило:** сервис читает/пишет **только свою** схему. Cross-schema JOIN — запрещён.

---

## Identity Context

```
┌──────────────────────────────────────────────────────────────────┐
│                        clients                                   │
│  id (PK), login, email, phone, password, first_name, last_name  │
│  is_email_verified, is_active, created_at                        │
└─────────────────────┬────────────────────────────────────────────┘
                      │ 1:N
          ┌───────────┴───────────┐
          ▼                       ▼
┌─────────────────┐    ┌──────────────────────────────┐
│    documents    │    │  verification_codes           │
│  id, client_id  │    │  id, client_id, code,        │
│  series, number │    │  expires_at, used             │
│  type_id, status│    └──────────────────────────────┘
│  verified_at    │
└────────┬────────┘
         │ N:1
         ▼
┌─────────────────┐
│ document_types  │
│ id, name        │
│ (PASSPORT,      │
│  DRIVERS_LIC.)  │
└─────────────────┘

┌─────────────────┐    ┌────────────────────────────────┐
│  refresh_tokens │    │  client_roles (join table)     │
│  id, client_id  │    │  client_id FK, role_id FK      │
│  token, exp_at  │    └────────────────┬───────────────┘
└─────────────────┘                     │ N:1
                                        ▼
                              ┌─────────────────┐
                              │     roles       │
                              │  id, name       │
                              │  (USER, ADMIN,  │
                              │   MANAGER)      │
                              └────────┬────────┘
                                       │ 1:N
                                       ▼
                              ┌──────────────────┐
                              │   permissions    │
                              │  id, role_id     │
                              │  name            │
                              └──────────────────┘
```

---

## Fleet Context

```
┌──────────────────────────────────────────────────────────┐
│                        cars                              │
│  id (PK), brand_id FK, model_id FK, class_id FK         │
│  vin, gos_number, year, color, daily_rate               │
│  status (AVAILABLE/RENTED/MAINTENANCE/INACTIVE)         │
└──────┬──────────────────┬─────────────────┬──────────────┘
       │ N:1              │ N:1             │ N:1
       ▼                  ▼                 ▼
┌──────────┐    ┌──────────────────┐    ┌──────────────┐
│  brands  │    │   car_models     │    │  car_classes │
│ id, name │    │ id, name,        │    │ id, name     │
└──────────┘    │ brand_id FK      │    │ (ECONOMY,    │
                └──────────────────┘    │  COMFORT,    │
                                        │  BUSINESS,   │
                                        │  PREMIUM)    │
                                        └──────────────┘
┌────────────────────────┐
│        images          │
│  id, car_id FK         │
│  file_name, url        │
│  is_main               │
└────────────────────────┘

┌────────────────────────┐
│      car_states        │
│  id, car_id FK         │
│  state_type, changed_at│
│  comment               │
└────────────────────────┘
```

---

## Rental Context

```
┌────────────────────────────────────────────────────────────────┐
│                         contracts                              │
│  id (PK), client_id, car_id                                   │
│  start_date, end_date                                         │
│  daily_rate, total_price                                      │
│  status (CREATED/CONFIRMED/ACTIVE/COMPLETED/CANCELLED)        │
│  cancellation_fee, created_at, updated_at                     │
└────────────────────────────┬───────────────────────────────────┘
                             │ 1:N
                             ▼
                   ┌──────────────────────────┐
                   │      rental_states       │
                   │  id, contract_id FK      │
                   │  state, changed_at       │
                   │  comment                 │
                   └──────────────────────────┘

Обратите внимание: client_id и car_id — это просто Long значения.
Rental context НЕ имеет FK на таблицы identity и fleet (разные схемы).
```

---

## Favorites Context

```
┌──────────────────────────────────────────┐
│               favorites                  │
│  id (PK), client_id, car_id             │
│  created_at                              │
│  UNIQUE(client_id, car_id)              │
└──────────────────────────────────────────┘

Аналогично rental: client_id и car_id — только Long значения, без FK.
```

---

## Payment Context

```
┌────────────────────────────────────────────────────────┐
│                      payments                          │
│  id (PK), contract_id, amount, currency               │
│  status (PENDING/PROCESSED/FAILED/REFUNDED)           │
│  processed_at, refunded_at                            │
│  external_id (для будущей интеграции с эквайером)     │
└────────────────────────────────────────────────────────┘
```

---

## Кросс-контекстные связи (только через ID)

```
Identity.Client.id  ←──────────────────────── Rental.Contract.client_id
                    ←──────────────────────── Favorites.FavoriteCar.client_id

Fleet.Car.id        ←──────────────────────── Rental.Contract.car_id
                    ←──────────────────────── Favorites.FavoriteCar.car_id

Rental.Contract.id  ←──────────────────────── Payment.Payment.contract_id
```

Физических Foreign Key между схемами нет. Целостность обеспечивается на уровне бизнес-логики:
- it-user-rental-adapter проверяет, что клиент существует перед созданием договора
- Kafka-события синхронизируют состояние между контекстами после факта
