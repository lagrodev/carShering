# Документация: Система каршеринга

Дипломный проект. Архитектура — многослойная, модульная, на основе DDD.

---

## Навигация

### Архитектура
| Документ | Описание |
|----------|----------|
| [01. Обзор системы](architecture/01-overview.md) | Диаграмма всех слоёв и модулей |
| [02. Модули](architecture/02-modules.md) | Сводное описание всех модулей |
| [03. Коммуникация](architecture/03-communication.md) | Sync REST и Async Kafka — правила общения |
| [04. Логическая модель данных](architecture/04-data-model.md) | Концептуальная модель сущностей |
| [05. Микросервисная декомпозиция](architecture/05-microservices.md) | Разбивка каждого модуля на отдельный сервис: порты, схемы БД, env, Dockerfile |
| [06. Процедура запуска](architecture/06-startup-guide.md) | Пошаговый запуск системы (Tier 0→4), smoke-тест, типичные ошибки |

### Модули

**Core-сервисы (бизнес-логика):**
| Модуль | Документ |
|--------|----------|
| auth-service | [auth-service.md](modules/auth-service.md) |
| core-user | [core-user.md](modules/core-user.md) |
| core-car | [core-car.md](modules/core-car.md) |
| core-rental | [core-rental.md](modules/core-rental.md) |
| core-favorites | [core-favorites.md](modules/core-favorites.md) |
| core-payment | [core-payment.md](modules/core-payment.md) |

**Канальные адаптеры (ch-*):**
| Модуль | Документ |
|--------|----------|
| ch-user-adapter | [ch-user-adapter.md](modules/ch-user-adapter.md) |
| ch-car-adapter | [ch-car-adapter.md](modules/ch-car-adapter.md) |
| ch-rental-adapter | [ch-rental-adapter.md](modules/ch-rental-adapter.md) |
| ch-favorites-adapter | [ch-favorites-adapter.md](modules/ch-favorites-adapter.md) |

**Интеграционные адаптеры (it-*):**
| Модуль | Документ |
|--------|----------|
| it-user-rental-adapter | [it-user-rental-adapter.md](modules/it-user-rental-adapter.md) |
| it-rental-payment-adapter | [it-rental-payment-adapter.md](modules/it-rental-payment-adapter.md) |

**BFF:**
| Модуль | Документ |
|--------|----------|
| bff-facade | [bff-facade.md](modules/bff-facade.md) |

### Контракты
| Документ | Описание |
|----------|----------|
| [Каталог Kafka-событий](contracts/events/catalog.md) | Все топики и события |
| [Техническая БД адаптеров](contracts/adapters/tech-catalog.md) | HTTP-вызовы ch-* и it-*, Kafka consumer map, схемы конвертов |
| [REST: core-user](contracts/rest/core-user.yaml) | OpenAPI спецификация |
| [REST: core-car](contracts/rest/core-car.yaml) | OpenAPI спецификация |
| [REST: core-rental](contracts/rest/core-rental.yaml) | OpenAPI спецификация |
| [REST: core-favorites](contracts/rest/core-favorites.yaml) | OpenAPI спецификация |
| [REST: core-payment](contracts/rest/core-payment.yaml) | OpenAPI спецификация |
| [REST: bff-facade](contracts/rest/bff-facade.yaml) | OpenAPI спецификация |

### ERD
| Документ | Описание |
|----------|----------|
| [ERD: core-user](erd/core-user-erd.md) | Модель данных Identity |
| [ERD: core-car](erd/core-car-erd.md) | Модель данных Fleet |
| [ERD: core-rental](erd/core-rental-erd.md) | Модель данных Rental |
| [ERD: core-favorites](erd/core-favorites-erd.md) | Модель данных Favorites |
| [ERD: core-payment](erd/core-payment-erd.md) | Модель данных Payment |

### Глоссарий
[glossary.md](glossary.md) — Ubiquitous Language, аббревиатуры, термины домена

---

## Технологический стек

| Компонент | Технология |
|-----------|-----------|
| Backend | Spring Boot 3.5.6, Java 21 |
| Сборка | Maven (multi-module) |
| БД | PostgreSQL + Flyway migrations |
| Хранилище файлов | MinIO (S3-compatible) |
| Async-шина | Apache Kafka |
| Auth | JWT (собственный auth-service) |
| Маппинг | MapStruct |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Email | SMTP (Mailpit для dev) |
| Тесты | JUnit 5 + Testcontainers |
