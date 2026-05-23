# ERD: core-user (Identity Context)

Схема PostgreSQL: `car_rental.identity`

---

## Диаграмма

```
┌──────────────────────────────────────────────────────────────────┐
│                           clients                                │
├──────────────────────────────────────────────────────────────────┤
│ id            BIGSERIAL    PK                                    │
│ login         VARCHAR(50)  NOT NULL UNIQUE                       │
│ email         VARCHAR(255) NOT NULL UNIQUE                       │
│ phone         VARCHAR(20)  NOT NULL UNIQUE                       │
│ password      VARCHAR(255) NOT NULL  (bcrypt)                    │
│ first_name    VARCHAR(100) NOT NULL                              │
│ last_name     VARCHAR(100) NOT NULL                              │
│ is_email_verified BOOLEAN  NOT NULL DEFAULT false                │
│ is_active     BOOLEAN      NOT NULL DEFAULT true                 │
│ created_at    TIMESTAMP    NOT NULL DEFAULT NOW()                │
└───────────────────────────────────┬──────────────────────────────┘
                                    │ 1:N
              ┌─────────────────────┼──────────────────────────┐
              ▼                     ▼                          ▼
┌──────────────────┐  ┌──────────────────────────┐  ┌──────────────────────┐
│    documents     │  │   verification_codes     │  │   refresh_tokens     │
├──────────────────┤  ├──────────────────────────┤  ├──────────────────────┤
│ id  BIGSERIAL PK │  │ id       BIGSERIAL PK    │  │ id       BIGSERIAL PK│
│ client_id   FK   │  │ client_id FK             │  │ client_id FK         │
│ type_id     FK   │  │ code     VARCHAR(6)      │  │ token    TEXT        │
│ series VARCHAR(10│  │ expires_at TIMESTAMP     │  │ expires_at TIMESTAMP │
│ number VARCHAR(20│  │ used     BOOLEAN DEFAULT │  │ created_at TIMESTAMP │
│ status ENUM      │  │          false            │  └──────────────────────┘
│ verified_at TS   │  └──────────────────────────┘
│ created_at  TS   │
└────────┬─────────┘
         │ N:1
         ▼
┌────────────────────┐
│   document_types   │
├────────────────────┤
│ id    BIGSERIAL PK │
│ name  VARCHAR(50)  │
│       UNIQUE       │
│  (PASSPORT,        │
│   DRIVERS_LICENSE) │
└────────────────────┘

┌─────────────────────────────────┐
│       client_roles (join)       │
├─────────────────────────────────┤
│ client_id BIGINT FK → clients   │
│ role_id   BIGINT FK → roles     │
│ PK (client_id, role_id)         │
└───────────────────┬─────────────┘
                    │ N:1
                    ▼
┌───────────────────────────┐
│          roles            │
├───────────────────────────┤
│ id   BIGSERIAL PK         │
│ name VARCHAR(50) UNIQUE   │
│      (USER, ADMIN,        │
│       MANAGER)            │
└──────────────┬────────────┘
               │ 1:N
               ▼
┌───────────────────────────────┐
│    role_permissions (join)    │
├───────────────────────────────┤
│ role_id       FK → roles      │
│ permission_id FK → permissions│
└───────────────┬───────────────┘
                │ N:1
                ▼
┌─────────────────────────┐
│       permissions       │
├─────────────────────────┤
│ id   BIGSERIAL PK       │
│ name VARCHAR(100) UNIQUE│
│   (CAR_VIEW, CAR_EDIT,  │
│    CLIENT_VIEW, ...)    │
└─────────────────────────┘
```

---

## Таблицы

### clients

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | BIGSERIAL | PK | Идентификатор |
| login | VARCHAR(50) | NOT NULL, UNIQUE | Логин для входа |
| email | VARCHAR(255) | NOT NULL, UNIQUE | Email адрес |
| phone | VARCHAR(20) | NOT NULL, UNIQUE | Телефон (+7...) |
| password | VARCHAR(255) | NOT NULL | BCrypt хеш |
| first_name | VARCHAR(100) | NOT NULL | Имя |
| last_name | VARCHAR(100) | NOT NULL | Фамилия |
| is_email_verified | BOOLEAN | NOT NULL, DEFAULT false | Верифицирован email |
| is_active | BOOLEAN | NOT NULL, DEFAULT true | Активен (не заблокирован) |
| created_at | TIMESTAMP | NOT NULL, DEFAULT NOW() | Дата регистрации |

### documents

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | BIGSERIAL | PK | Идентификатор |
| client_id | BIGINT | FK → clients, NOT NULL | Владелец |
| type_id | BIGINT | FK → document_types | Тип документа |
| series | VARCHAR(10) | NOT NULL | Серия |
| number | VARCHAR(20) | NOT NULL | Номер |
| status | VARCHAR(20) | NOT NULL | PENDING / VERIFIED / REJECTED |
| verified_at | TIMESTAMP | NULL | Дата верификации |
| created_at | TIMESTAMP | NOT NULL, DEFAULT NOW() | Дата загрузки |

**Индексы:** `UNIQUE(client_id, type_id)` — один паспорт на клиента.

### verification_codes

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | BIGSERIAL | PK | Идентификатор |
| client_id | BIGINT | FK → clients | Клиент |
| code | VARCHAR(6) | NOT NULL | 6-значный код |
| expires_at | TIMESTAMP | NOT NULL | Срок действия |
| used | BOOLEAN | NOT NULL, DEFAULT false | Использован |

### refresh_tokens

| Колонка | Тип | Описание |
|---------|-----|----------|
| id | BIGSERIAL | PK |
| client_id | BIGINT | FK → clients |
| token | TEXT | Токен (хранится хеш или сам токен) |
| expires_at | TIMESTAMP | Срок действия |
| created_at | TIMESTAMP | Дата создания |
