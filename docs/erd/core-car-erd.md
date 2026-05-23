# ERD: core-car (Fleet Context)

Схема PostgreSQL: `car_rental.fleet`

---

## Диаграмма

```
┌──────────────────────┐  ┌──────────────────────┐
│       brands         │  │     car_classes       │
├──────────────────────┤  ├──────────────────────┤
│ id   BIGSERIAL PK    │  │ id   BIGSERIAL PK    │
│ name VARCHAR(100) UQ │  │ name VARCHAR(50)  UQ │
└──────────┬───────────┘  │  (ECONOMY, COMFORT,  │
           │ 1:N          │   BUSINESS, PREMIUM) │
           ▼              └──────────┬───────────┘
┌──────────────────────┐             │
│     car_models       │             │
├──────────────────────┤             │
│ id       BIGSERIAL PK│             │
│ brand_id FK → brands │             │
│ name     VARCHAR(100)│             │
│          NOT NULL    │             │
└──────────┬───────────┘             │
           │                         │
           └───────────┬─────────────┘
                       │ N:1 (brand_id, model_id, class_id)
                       ▼
┌────────────────────────────────────────────────────────┐
│                         cars                           │
├────────────────────────────────────────────────────────┤
│ id         BIGSERIAL   PK                             │
│ brand_id   BIGINT      FK → brands,  NOT NULL         │
│ model_id   BIGINT      FK → car_models, NOT NULL      │
│ class_id   BIGINT      FK → car_classes, NOT NULL     │
│ vin        VARCHAR(17)  NOT NULL UNIQUE                │
│ gos_number VARCHAR(20)  NOT NULL UNIQUE                │
│ year       SMALLINT     NOT NULL                      │
│ color      VARCHAR(50)  NOT NULL                      │
│ daily_rate NUMERIC(10,2) NOT NULL                     │
│ status     VARCHAR(20)  NOT NULL DEFAULT 'AVAILABLE'  │
│            (AVAILABLE/RENTED/MAINTENANCE/INACTIVE)    │
│ created_at TIMESTAMP   NOT NULL DEFAULT NOW()         │
└────────────────────────────────────┬───────────────────┘
                                     │ 1:N
               ┌─────────────────────┼──────────────────────┐
               ▼                     ▼                      ▼
┌──────────────────────┐  ┌──────────────────────┐  ┌──────────────────────┐
│       images         │  │     car_states       │  │    model_names       │
├──────────────────────┤  ├──────────────────────┤  ├──────────────────────┤
│ id      BIGSERIAL PK │  │ id        BIGSERIAL  │  │ id    BIGSERIAL PK   │
│ car_id  FK → cars    │  │ car_id    FK → cars  │  │ car_model_id FK      │
│ file_name VARCHAR    │  │ state_type VARCHAR   │  │ name  VARCHAR(100)   │
│ url      TEXT        │  │ changed_at TIMESTAMP │  └──────────────────────┘
│ is_main  BOOLEAN     │  │ comment   TEXT       │
│ created_at TIMESTAMP │  └──────────────────────┘
└──────────────────────┘
```

---

## Таблицы

### cars

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | BIGSERIAL | PK | |
| brand_id | BIGINT | FK → brands, NOT NULL | |
| model_id | BIGINT | FK → car_models, NOT NULL | |
| class_id | BIGINT | FK → car_classes, NOT NULL | |
| vin | VARCHAR(17) | NOT NULL, UNIQUE | VIN код |
| gos_number | VARCHAR(20) | NOT NULL, UNIQUE | Госномер |
| year | SMALLINT | NOT NULL, CHECK(year >= 1990) | Год выпуска |
| color | VARCHAR(50) | NOT NULL | Цвет |
| daily_rate | NUMERIC(10,2) | NOT NULL, CHECK > 0 | Цена за день |
| status | VARCHAR(20) | NOT NULL, DEFAULT 'AVAILABLE' | Статус |
| created_at | TIMESTAMP | NOT NULL, DEFAULT NOW() | |

**Индексы:**
- `INDEX(status)` — для фильтрации по статусу
- `INDEX(class_id, brand_id)` — для каталога
- `INDEX(daily_rate)` — для сортировки по цене

### images

| Колонка | Тип | Описание |
|---------|-----|----------|
| id | BIGSERIAL | PK |
| car_id | BIGINT | FK → cars, CASCADE DELETE |
| file_name | VARCHAR(255) | Имя файла в MinIO |
| url | TEXT | URL доступа |
| is_main | BOOLEAN | Главное фото |
| created_at | TIMESTAMP | |

**Ограничение:** `UNIQUE(car_id) WHERE is_main = true` — только одно главное фото.

### car_states

| Колонка | Тип | Описание |
|---------|-----|----------|
| id | BIGSERIAL | PK |
| car_id | BIGINT | FK → cars |
| state_type | VARCHAR(30) | Тип состояния |
| changed_at | TIMESTAMP | Когда изменилось |
| comment | TEXT | Комментарий |

### brands

| Колонка | Тип | Описание |
|---------|-----|----------|
| id | BIGSERIAL | PK |
| name | VARCHAR(100) | NOT NULL, UNIQUE |

### car_models

| Колонка | Тип | Описание |
|---------|-----|----------|
| id | BIGSERIAL | PK |
| brand_id | BIGINT | FK → brands |
| name | VARCHAR(100) | NOT NULL |

**Ограничение:** `UNIQUE(brand_id, name)`

### car_classes

| Колонка | Тип | Описание |
|---------|-----|----------|
| id | BIGSERIAL | PK |
| name | VARCHAR(50) | UNIQUE: ECONOMY, COMFORT, BUSINESS, PREMIUM |
