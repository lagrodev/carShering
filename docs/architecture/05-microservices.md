# 05. Микросервисная декомпозиция (Phase 2)

Каждый Maven-модуль становится самостоятельным Spring Boot JAR-файлом, запускаемым в отдельном Docker-контейнере.

---

## Карта сервисов и портов

| Сервис | Порт | DB-схема | Kafka | MinIO |
|--------|------|----------|-------|-------|
| **Инфраструктура** | | | | |
| postgres | 5433→5432 | — | — | — |
| kafka | 9092 | — | — | — |
| minio | 9000/9001 | — | — | — |
| mailpit | 8025/1025 | — | — | — |
| **Foundation** | | | | |
| auth-service | 8082 | `auth` | — | — |
| **Core-сервисы** | | | | |
| core-user | 8087 | `identity` | producer | — |
| core-car | 8088 | `fleet` | consumer | ✓ |
| core-rental | 8089 | `rental` | producer | — |
| core-favorites | 8090 | `favorites` | producer | — |
| core-payment | 8091 | `payment` | producer+consumer | — |
| **Канальные адаптеры** | | | | |
| ch-user-adapter | 8083 | — | — | — |
| ch-car-adapter | 8084 | — | — | — |
| ch-rental-adapter | 8085 | — | — | — |
| ch-favorites-adapter | 8086 | — | — | — |
| **BFF** | | | | |
| bff-facade | 8080 | — | — | — |

---

## Изоляция данных

Один инстанс PostgreSQL, отдельная схема на каждый сервис.
`ch-*` адаптеры и `bff-facade` своей БД не имеют.
`it-*` адаптеры встроены в `core-rental` как HTTP-клиенты (отдельного контейнера нет).

```
PostgreSQL (car_rental)
├── схема identity   ← core-user
├── схема fleet      ← core-car
├── схема rental     ← core-rental
├── схема favorites  ← core-favorites
├── схема payment    ← core-payment
└── схема auth       ← auth-service (refresh_tokens)
```

---

## auth-service (:8082)

**Роль:** выдача и верификация JWT, управление refresh-токенами.  
**Зависит от:** postgres, core-user (для загрузки UserDetails по email).

```properties
SERVER_PORT=8082
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/car_rental?currentSchema=auth
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres
JWT_SECRET=${JWT_SECRET}
JWT_EXPIRATION_MS=3600000
JWT_REFRESH_EXPIRATION_MS=604800000
CORE_USER_URL=http://core-user:8087
```

**Эндпоинты:**
| Метод | Путь | Доступ |
|-------|------|--------|
| POST | `/api/auth/login` | public |
| POST | `/api/auth/refresh` | public |
| POST | `/api/auth/logout` | JWT |
| GET | `/internal/auth/validate` | service-to-service |

---

## core-user (:8087)

**Роль:** регистрация клиентов, профиль, документы, email-верификация.  
**Зависит от:** postgres (схема `identity`), mailpit, kafka.

```properties
SERVER_PORT=8087
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/car_rental?currentSchema=identity
SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092
SPRING_MAIL_HOST=mailpit
SPRING_MAIL_PORT=1025
```

**Kafka events — producer:**
| Топик | Событие | Триггер |
|-------|---------|---------|
| `user.email-verified` | `EmailVerifiedEvent` | Клиент подтвердил email |

**Internal API (для it-user-rental-adapter):**
| Метод | Путь | Описание |
|-------|------|----------|
| GET | `/internal/users/{id}/verification-status` | Верифицирован ли email |
| GET | `/internal/users/{id}/status` | Активен / забанен |
| GET | `/internal/users/{id}/email` | Email клиента |

---

## core-car (:8088)

**Роль:** каталог автомобилей, статусы, фотографии в MinIO.  
**Зависит от:** postgres (схема `fleet`), minio, kafka.

```properties
SERVER_PORT=8088
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/car_rental?currentSchema=fleet
SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092
MINIO_ENDPOINT=http://minio:9000
MINIO_ACCESS_KEY=admin
MINIO_SECRET_KEY=admin12345
MINIO_BUCKET=car-photos
```

**Kafka events — consumer:**
| Топик | Событие | Действие |
|-------|---------|---------|
| `rental.contract-created` | `ContractCreatedEvent` | `Car.status → RENTED` |
| `rental.contract-completed` | `ContractCompletedEvent` | `Car.status → AVAILABLE` |
| `rental.contract-cancelled` | `ContractCancelledEvent` | `Car.status → AVAILABLE` |

**Internal API (для bff-facade, it-user-rental-adapter):**
| Метод | Путь | Описание |
|-------|------|----------|
| GET | `/internal/cars/{id}` | Детали авто |
| GET | `/internal/cars/{id}/availability?from=&to=` | Доступность в период |
| GET | `/internal/cars` | Список с фильтрами |

---

## core-rental (:8089)

**Роль:** жизненный цикл договоров аренды.  
**Зависит от:** postgres (схема `rental`), kafka, core-user, core-payment (HTTP).

```properties
SERVER_PORT=8089
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/car_rental?currentSchema=rental
SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092
# it-user-rental-adapter (встроен как HTTP-клиент)
CORE_USER_URL=http://core-user:8087
# it-rental-payment-adapter (встроен как HTTP-клиент)
CORE_PAYMENT_URL=http://core-payment:8091
```

**Kafka events — producer:**
| Топик | Событие | Триггер |
|-------|---------|---------|
| `rental.contract-created` | `ContractCreatedEvent` | Договор создан |
| `rental.contract-confirmed` | `ContractConfirmedEvent` | Менеджер подтвердил |
| `rental.contract-completed` | `ContractCompletedEvent` | Аренда завершена |
| `rental.contract-cancelled` | `ContractCancelledEvent` | Договор отменён |

**Kafka events — consumer:**
| Топик | Событие | Действие |
|-------|---------|---------|
| `payment.payment-processed` | `PaymentProcessedEvent` | Договор → CONFIRMED |
| `payment.payment-failed` | `PaymentFailedEvent` | Договор → CANCELLED |

**Internal API:**
| Метод | Путь |
|-------|------|
| POST | `/internal/contracts` |
| GET | `/internal/contracts/{id}` |
| GET | `/internal/contracts?clientId=` |
| PATCH | `/internal/contracts/{id}/confirm` |
| PATCH | `/internal/contracts/{id}/complete` |
| PATCH | `/internal/contracts/{id}/cancel` |

---

## core-favorites (:8090)

**Роль:** избранные автомобили клиентов.  
**Зависит от:** postgres (схема `favorites`).

```properties
SERVER_PORT=8090
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/car_rental?currentSchema=favorites
```

**Internal API:**
| Метод | Путь |
|-------|------|
| GET | `/internal/favorites/{clientId}` |
| GET | `/internal/favorites/{clientId}/cars/{carId}/exists` |
| POST | `/internal/favorites/{clientId}/cars/{carId}` |
| DELETE | `/internal/favorites/{clientId}/cars/{carId}` |

---

## core-payment (:8091)

**Роль:** обработка платежей (stub — всегда SUCCESS).  
**Зависит от:** postgres (схема `payment`), kafka.

```properties
SERVER_PORT=8091
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/car_rental?currentSchema=payment
SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092
```

**Kafka events — producer:**
| Топик | Событие | Триггер |
|-------|---------|---------|
| `payment.payment-processed` | `PaymentProcessedEvent` | Платёж принят (stub: всегда) |
| `payment.payment-failed` | `PaymentFailedEvent` | Платёж отклонён (stub: никогда) |

**Kafka events — consumer:**
| Топик | Событие | Действие |
|-------|---------|---------|
| `rental.contract-confirmed` | `ContractConfirmedEvent` | Инициировать платёж |

**Internal API:**
| Метод | Путь |
|-------|------|
| POST | `/internal/payments/process` |
| POST | `/internal/payments/{id}/refund` |
| GET | `/internal/payments/{id}` |

---

## ch-user-adapter (:8083)

**Роль:** публичный фасад для операций с пользователями.  
**Зависит от:** auth-service, core-user.

```properties
SERVER_PORT=8083
AUTH_SERVICE_URL=http://auth-service:8082
CORE_USER_URL=http://core-user:8087
```

**Публичный API:** `/api/auth/**`, `/api/profile/**`, `/api/admin/clients/**`

---

## ch-car-adapter (:8084)

**Роль:** публичный фасад для каталога автомобилей.  
**Зависит от:** auth-service, core-car.

```properties
SERVER_PORT=8084
AUTH_SERVICE_URL=http://auth-service:8082
CORE_CAR_URL=http://core-car:8088
```

**Публичный API:** `/api/cars/**`, `/api/admin/cars/**`

---

## ch-rental-adapter (:8085)

**Роль:** публичный фасад для операций с договорами.  
**Зависит от:** auth-service, core-rental.

```properties
SERVER_PORT=8085
AUTH_SERVICE_URL=http://auth-service:8082
CORE_RENTAL_URL=http://core-rental:8089
```

**Публичный API:** `/api/contracts/**`, `/api/admin/contracts/**`

---

## ch-favorites-adapter (:8086)

**Роль:** публичный фасад для управления избранным.  
**Зависит от:** auth-service, core-favorites.

```properties
SERVER_PORT=8086
AUTH_SERVICE_URL=http://auth-service:8082
CORE_FAVORITES_URL=http://core-favorites:8090
```

**Публичный API:** `/api/favorites/**`

---

## bff-facade (:8080)

**Роль:** агрегация данных из нескольких core-сервисов для фронтенда.  
**Зависит от:** auth-service, core-user, core-car, core-rental, core-favorites.

```properties
SERVER_PORT=8080
AUTH_SERVICE_URL=http://auth-service:8082
CORE_USER_URL=http://core-user:8087
CORE_CAR_URL=http://core-car:8088
CORE_RENTAL_URL=http://core-rental:8089
CORE_FAVORITES_URL=http://core-favorites:8090
```

**Публичный API:** `/api/bff/**`

---

## Граф зависимостей

```
                    ┌──────────┐
                    │ postgres │
                    └────┬─────┘
                         │
        ┌────────────┬───┴──────┬────────────┬────────────┐
        ▼            ▼          ▼             ▼            ▼
   auth-service  core-user  core-car  core-favorites  core-payment
        │            │          │                         │
        │            │  kafka   │  kafka                  │ kafka
        │            └─────┬────┘                         │
        │                  ▼                               │
        │            core-rental ◄────────── HTTP ─────────┘
        │            (it-adapters встроены)
        │
        ├── ch-user-adapter
        ├── ch-car-adapter
        ├── ch-rental-adapter
        ├── ch-favorites-adapter
        └── bff-facade
```

---

## Dockerfile (шаблон для каждого сервиса)

```dockerfile
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/<module-name>-*.jar app.jar
EXPOSE ${SERVER_PORT}
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-jar", "app.jar"]
```
