# ERD: core-favorites (Favorites Context)

Схема PostgreSQL: `car_rental.favorites`

---

## Диаграмма

```
┌─────────────────────────────────────────────────────┐
│                     favorites                       │
├─────────────────────────────────────────────────────┤
│ id         BIGSERIAL   PK                          │
│ client_id  BIGINT      NOT NULL  (нет FK!)         │
│ car_id     BIGINT      NOT NULL  (нет FK!)         │
│ created_at TIMESTAMP   NOT NULL DEFAULT NOW()      │
│                                                     │
│ UNIQUE(client_id, car_id)                          │
└─────────────────────────────────────────────────────┘
```

---

## Таблицы

### favorites

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | BIGSERIAL | PK | |
| client_id | BIGINT | NOT NULL | ID клиента из core-user |
| car_id | BIGINT | NOT NULL | ID автомобиля из core-car |
| created_at | TIMESTAMP | NOT NULL, DEFAULT NOW() | Когда добавлено |

**Ограничения:**
- `UNIQUE(client_id, car_id)` — нельзя добавить один автомобиль дважды

**Индексы:**
- `INDEX(client_id)` — список избранного клиента
- `INDEX(client_id, car_id)` — проверка isFavorite
