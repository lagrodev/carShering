# ERD: core-rental (Rental Context)

Схема PostgreSQL: `car_rental.rental`

---

## Диаграмма

```
┌─────────────────────────────────────────────────────────────────┐
│                         contracts                               │
├─────────────────────────────────────────────────────────────────┤
│ id               BIGSERIAL    PK                               │
│ client_id        BIGINT       NOT NULL  (только ID, нет FK!)   │
│ car_id           BIGINT       NOT NULL  (только ID, нет FK!)   │
│ start_date       TIMESTAMP    NOT NULL                         │
│ end_date         TIMESTAMP    NOT NULL                         │
│ daily_rate       NUMERIC(10,2) NOT NULL  (зафиксирована)       │
│ total_price      NUMERIC(10,2) NOT NULL  (daily_rate × дни)    │
│ status           VARCHAR(20)  NOT NULL  DEFAULT 'CREATED'      │
│   (CREATED / CONFIRMED / ACTIVE / COMPLETED / CANCELLED)       │
│ cancellation_fee NUMERIC(10,2) NULL     (при отмене)           │
│ created_at       TIMESTAMP    NOT NULL  DEFAULT NOW()          │
│ updated_at       TIMESTAMP    NOT NULL  DEFAULT NOW()          │
└────────────────────────────────┬────────────────────────────────┘
                                 │ 1:N
                                 ▼
                    ┌─────────────────────────────┐
                    │        rental_states        │
                    ├─────────────────────────────┤
                    │ id          BIGSERIAL  PK   │
                    │ contract_id BIGINT     FK   │
                    │ state       VARCHAR(20)     │
                    │ changed_at  TIMESTAMP       │
                    │ comment     TEXT            │
                    └─────────────────────────────┘
```

---

## Важно: нет Foreign Keys на другие схемы

`client_id` и `car_id` — это просто `BIGINT` значения, **не FK**.
Ссылочная целостность обеспечивается:
- Бизнес-логикой core-rental (проверка через it-user-rental-adapter перед созданием)
- Eventual consistency через Kafka-события (core-car обновляет статус машины)

---

## Таблицы

### contracts

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | BIGSERIAL | PK | |
| client_id | BIGINT | NOT NULL | ID клиента из core-user |
| car_id | BIGINT | NOT NULL | ID автомобиля из core-car |
| start_date | TIMESTAMP | NOT NULL | Начало аренды |
| end_date | TIMESTAMP | NOT NULL, CHECK(end_date > start_date) | Конец аренды |
| daily_rate | NUMERIC(10,2) | NOT NULL, CHECK > 0 | Дневная ставка на момент создания |
| total_price | NUMERIC(10,2) | NOT NULL, CHECK > 0 | Итоговая стоимость |
| status | VARCHAR(20) | NOT NULL, DEFAULT 'CREATED' | Статус договора |
| cancellation_fee | NUMERIC(10,2) | NULL, CHECK >= 0 | Штраф при отмене |
| created_at | TIMESTAMP | NOT NULL, DEFAULT NOW() | |
| updated_at | TIMESTAMP | NOT NULL, DEFAULT NOW() | Обновляется при смене статуса |

**Индексы:**
- `INDEX(client_id)` — договоры клиента
- `INDEX(car_id)` — договоры по машине
- `INDEX(status)` — фильтрация по статусу
- `INDEX(start_date, end_date)` — планировщик активации/завершения
- `PARTIAL INDEX(car_id) WHERE status IN ('CREATED', 'CONFIRMED', 'ACTIVE')` — активные договоры

### rental_states

| Колонка | Тип | Описание |
|---------|-----|----------|
| id | BIGSERIAL | PK |
| contract_id | BIGINT | FK → contracts, CASCADE DELETE |
| state | VARCHAR(20) | Статус на момент перехода |
| changed_at | TIMESTAMP | Время перехода |
| comment | TEXT | Причина изменения (опционально) |

**История переходов** — позволяет восстановить полную жизнь договора.

---

## Расчёт стоимости

```
total_price = daily_rate × ceil(DAYS(end_date - start_date))

cancellation_fee (если статус CONFIRMED или ACTIVE):
  - Если до начала аренды > 24 часов: 0
  - Если до начала аренды <= 24 часов: 50% от total_price
  - Если договор активен: 100% от total_price (нет возврата)
```
