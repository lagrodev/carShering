# 01. Обзор системы

## Диаграмма архитектуры (ASCII)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              FRONTEND (React)                               │
│                           http://localhost:5176                             │
└──────────────┬──────────────────────────────────────────────────────────────┘
               │ HTTP REST
               ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                            BFF FACADE (bff-facade)                         │
│              Агрегация данных из нескольких core для фронта                │
│     GET /api/bff/cars/{id}  →  car + isFavorite + availableStatus          │
│     GET /api/bff/contracts  →  contract + car details + client info        │
└──────┬───────────────────────────────────────────────────────────┬──────────┘
       │ delegates writes to                                       │ reads from
       ▼                                                           ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                     КАНАЛЬНЫЕ АДАПТЕРЫ (ch-*)                               │
│                                                                              │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐    │
│  │ch-user-      │  │ch-car-       │  │ch-rental-    │  │ch-favorites- │    │
│  │adapter       │  │adapter       │  │adapter       │  │adapter       │    │
│  │:8083         │  │:8084         │  │:8085         │  │:8086         │    │
│  │              │  │              │  │              │  │              │    │
│  │• Валидация   │  │• Валидация   │  │• Валидация   │  │• Валидация   │    │
│  │• JWT-проверка│  │• JWT-проверка│  │• JWT-проверка│  │• JWT-проверка│    │
│  │• Роли/@Pre   │  │• Роли/@Pre   │  │• Роли/@Pre   │  │• Роли/@Pre   │    │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘    │
└─────────┼─────────────────┼─────────────────┼─────────────────┼────────────┘
          │ REST             │ REST             │ REST             │ REST
          ▼                  ▼                  ▼                  ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                        CORE СЕРВИСЫ (core-*)                                │
│                                                                              │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐    │
│  │  core-user   │  │  core-car    │  │ core-rental  │  │core-favorites│    │
│  │  (Identity)  │  │   (Fleet)    │  │  (Rental)    │  │  (Favorites) │    │
│  │  :8087       │  │  :8088       │  │  :8089       │  │  :8090       │    │
│  │              │  │              │  │              │  │              │    │
│  │  Client AR   │  │  Car AR      │  │  Contract AR │  │  Favorite AR │    │
│  │  Document    │  │  Brand       │  │  RentalPeriod│  │              │    │
│  │  Role        │  │  CarModel    │  │  Pricing     │  │              │    │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘    │
│         │                  │                  │                  │           │
│         │          ┌───────┴───────┐          │                  │           │
│         │          │ core-payment  │          │                  │           │
│         │          │   (stub)      │◄─────────┤                  │           │
│         │          │   :8091       │          │                  │           │
│         │          └───────────────┘          │                  │           │
└─────────┼──────────────────────────────────────┼──────────────────────────────┘
          │                                       │
          │ ACL (type translation)                │ ACL (type translation)
          ▼                                       ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                    ИНТЕГРАЦИОННЫЕ АДАПТЕРЫ (it-*)                           │
│                                                                              │
│      ┌───────────────────────────┐    ┌───────────────────────────┐         │
│      │  it-user-rental-adapter   │    │it-rental-payment-adapter  │         │
│      │  core-rental ↔ core-user  │    │core-rental ↔ core-payment │         │
│      │                           │    │                           │         │
│      │  isClientVerified(id)     │    │  processPayment(amount)   │         │
│      │  isClientActive(id)       │    │  refundPayment(paymentId) │         │
│      │  getClientEmail(id)       │    │                           │         │
│      └───────────────────────────┘    └───────────────────────────┘         │
└──────────────────────────────────────────────────────────────────────────────┘

                          ┌─────────────┐
                          │ auth-service│
                          │   (shared)  │
                          │   JWT lib   │
                          └─────────────┘
                    используется всеми ch-* адаптерами

              ┌──────────────────────────────────────┐
              │            Kafka (async)              │
              │                                      │
              │  user.email-verified                 │
              │  rental.contract-created             │
              │  rental.contract-completed           │
              │  rental.contract-cancelled           │
              │  payment.payment-processed           │
              └──────────────────────────────────────┘

              ┌──────────────────────────────────────┐
              │          shared-kernel               │
              │  ClientId, CarId, ContractId...      │
              │  DomainEvent интерфейс               │
              │  Базовые исключения                  │
              └──────────────────────────────────────┘
```

---

## Слои системы

| Слой | Модули | Ответственность |
|------|--------|-----------------|
| **Представление** | Frontend (React) | UI, пользовательский ввод |
| **BFF** | bff-facade | Агрегация ответов для фронта |
| **Канальные адаптеры** | ch-user, ch-car, ch-rental, ch-favorites | Валидация, авторизация, маршрутизация |
| **Ядро домена** | core-user, core-car, core-rental, core-favorites, core-payment | Бизнес-логика, инварианты |
| **Интеграционные адаптеры** | it-user-rental, it-rental-payment | ACL между контекстами |
| **Общий слой** | shared-kernel, auth-service | Общие типы, JWT-инфраструктура |

---

## Правила архитектуры

1. **Frontend → только через ch-* адаптеры** (или bff-facade для чтения). Прямых вызовов core нет.
2. **core-* не вызывают друг друга напрямую** — только через it-* адаптеры.
3. **Синхрон (REST)** — для операций, требующих немедленного ответа (создание договора, проверка клиента).
4. **Асинхрон (Kafka)** — для реакций на события (смена статуса машины, уведомления, оплата).
5. **it-* адаптеры** — единственное место, где происходит трансляция типов между контекстами.
6. **shared-kernel** — только неизменяемые Value Objects и интерфейсы. Никакой бизнес-логики.

---

## Физическое развёртывание (Phase 1 — Modular Monolith)

В Phase 1 все модули упакованы в **один Spring Boot JAR** (модуль `app`).
Maven-модули обеспечивают архитектурные границы на уровне компиляции.

```
carshering-app.jar (один процесс)
├── shared-kernel
├── auth-service
├── core-user, core-car, core-rental, core-favorites, core-payment
├── ch-user-adapter, ch-car-adapter, ch-rental-adapter, ch-favorites-adapter
├── it-user-rental-adapter, it-rental-payment-adapter
└── bff-facade
```

Маршрутизация между ch-* и core-* — через Spring DI (прямые вызовы в процессе).

---

## Физическое развёртывание (Phase 2 — Microservices, будущее)

В Phase 2 каждый core и адаптер становится отдельным сервисом:

```
Docker Compose:
  auth-service        :8082
  core-user           :8087
  core-car            :8088
  core-rental         :8089
  core-favorites      :8090
  core-payment        :8091
  ch-user-adapter     :8083  → вызывает core-user
  ch-car-adapter      :8084  → вызывает core-car
  ch-rental-adapter   :8085  → вызывает core-rental, it-user-rental-adapter
  ch-favorites-adapter:8086  → вызывает core-favorites
  it-user-rental-adapter    (sidecar или отдельный сервис)
  it-rental-payment-adapter (sidecar или отдельный сервис)
  bff-facade          :8080  → агрегирует все core
  kafka               :9092
  postgres            :5432
  minio               :9000
```
