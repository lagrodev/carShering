# ERD: core-payment (Payment Context)

Схема PostgreSQL: `car_rental.payment`

---

## Диаграмма

```
┌──────────────────────────────────────────────────────────────┐
│                         payments                             │
├──────────────────────────────────────────────────────────────┤
│ id            BIGSERIAL    PK                               │
│ contract_id   BIGINT       NOT NULL  (нет FK!)              │
│ amount        NUMERIC(10,2) NOT NULL                        │
│ currency      VARCHAR(3)   NOT NULL  DEFAULT 'RUB'          │
│ status        VARCHAR(20)  NOT NULL  DEFAULT 'PENDING'      │
│    (PENDING / PROCESSED / FAILED / REFUNDED)                │
│ external_id   VARCHAR(255) NULL  (для интеграции Phase 2)   │
│ processed_at  TIMESTAMP    NULL                             │
│ refunded_at   TIMESTAMP    NULL                             │
│ created_at    TIMESTAMP    NOT NULL  DEFAULT NOW()          │
└──────────────────────────────────────────────────────────────┘
```

---

## Таблицы

### payments

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | BIGSERIAL | PK | |
| contract_id | BIGINT | NOT NULL | ID договора из core-rental |
| amount | NUMERIC(10,2) | NOT NULL, CHECK > 0 | Сумма платежа |
| currency | VARCHAR(3) | NOT NULL, DEFAULT 'RUB' | Валюта |
| status | VARCHAR(20) | NOT NULL, DEFAULT 'PENDING' | Статус |
| external_id | VARCHAR(255) | NULL, UNIQUE | ID в платёжной системе (Phase 2) |
| processed_at | TIMESTAMP | NULL | Когда обработан |
| refunded_at | TIMESTAMP | NULL | Когда возвращён |
| created_at | TIMESTAMP | NOT NULL, DEFAULT NOW() | |

**Индексы:**
- `INDEX(contract_id)` — платежи по договору
- `UNIQUE(contract_id) WHERE status = 'PROCESSED'` — один успешный платёж на договор

---

## Phase 1 — Stub поведение

В Phase 1 все платежи мгновенно переводятся в статус `PROCESSED`.
`external_id` остаётся NULL.
`processed_at` = время создания.
