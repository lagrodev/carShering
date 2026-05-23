# 06. Процедура запуска системы

---

## Требования

| Инструмент | Версия | Для чего |
|-----------|--------|----------|
| Java | 21+ | Запуск Spring Boot JAR |
| Maven | 3.9+ | Сборка проекта |
| Docker + Compose | 24+ | Инфраструктура и сервисы |
| curl / httpie | любая | Ручная проверка |

---

## Порядок запуска (уровни)

```
Tier 0  postgres, kafka, minio, mailpit
          ↓
Tier 1  auth-service
          ↓
Tier 2  core-user, core-car, core-favorites, core-payment   (параллельно)
          ↓
Tier 3  core-rental   (ждёт Tier 2: нужны core-user и core-payment)
          ↓
Tier 4  ch-user-adapter, ch-car-adapter,
        ch-rental-adapter, ch-favorites-adapter,
        bff-facade                                          (параллельно)
```

Нарушение этого порядка приводит к ошибкам при старте сервисов, которые делают HTTP-вызовы к ещё не поднятым соседям.

---

## Шаг 0 — Подготовка окружения

### 0.1 Файл `.env` в корне проекта

```dotenv
# PostgreSQL
POSTGRES_USER=postgres
POSTGRES_PASSWORD=postgres
POSTGRES_DB=car_rental

# JWT
JWT_SECRET=very-long-secret-key-at-least-32-chars

# MinIO
MINIO_ROOT_USER=admin
MINIO_ROOT_PASSWORD=admin12345

# Kafka
KAFKA_NODE_ID=1
CLUSTER_ID=MkU3OEVBNTcwNTJENDM2Qk
```

### 0.2 Сборка всех модулей

```bash
./mvnw clean install -DskipTests
```

Убедитесь, что `BUILD SUCCESS` для каждого модуля.

---

## Шаг 1 — Инфраструктура (Tier 0)

```bash
docker compose -f infrastructure/docker-compose.microservices.yml up -d \
  postgres kafka minio mailpit
```

### Проверка готовности

```bash
# PostgreSQL
docker exec car-rental-db pg_isready -U postgres -d car_rental

# Kafka (список топиков должен вернуться без ошибок)
docker exec kafka kafka-topics.sh --bootstrap-server localhost:9092 --list

# MinIO (HTTP 200)
curl -s http://localhost:9000/minio/health/live

# Mailpit UI
curl -s http://localhost:8025
```

Ожидайте статуса `healthy` у всех четырёх контейнеров:
```bash
docker compose ps
```

---

## Шаг 2 — auth-service (Tier 1)

```bash
docker compose -f infrastructure/docker-compose.microservices.yml up -d auth-service
```

Или локально:
```bash
java -jar auth-service/target/auth-service-*.jar \
  --server.port=8082 \
  --spring.datasource.url="jdbc:postgresql://localhost:5433/car_rental?currentSchema=auth"
```

### Проверка

```bash
curl -s http://localhost:8082/actuator/health | grep '"status":"UP"'
```

---

## Шаг 3 — Core-сервисы (Tier 2, параллельно)

Запускайте в любом порядке — они зависят только от инфраструктуры Tier 0.

```bash
docker compose -f infrastructure/docker-compose.microservices.yml up -d \
  core-user core-car core-favorites core-payment
```

Или локально (4 терминала):
```bash
java -jar core-user/target/core-user-*.jar      --server.port=8087
java -jar core-car/target/core-car-*.jar        --server.port=8088
java -jar core-favorites/target/core-favorites-*.jar --server.port=8090
java -jar core-payment/target/core-payment-*.jar --server.port=8091
```

### Проверка

```bash
for port in 8087 8088 8090 8091; do
  echo -n "port $port: "
  curl -s "http://localhost:$port/actuator/health" | grep -o '"status":"[^"]*"'
done
```

---

## Шаг 4 — core-rental (Tier 3)

Запускается только после Tier 2 — использует HTTP-клиенты к `core-user` и `core-payment`.

```bash
docker compose -f infrastructure/docker-compose.microservices.yml up -d core-rental
```

Или локально:
```bash
java -jar core-rental/target/core-rental-*.jar \
  --server.port=8089 \
  --core-user.url=http://localhost:8087 \
  --core-payment.url=http://localhost:8091
```

### Проверка

```bash
curl -s http://localhost:8089/actuator/health
```

---

## Шаг 5 — Канальные адаптеры и BFF (Tier 4, параллельно)

```bash
docker compose -f infrastructure/docker-compose.microservices.yml up -d \
  ch-user-adapter ch-car-adapter ch-rental-adapter ch-favorites-adapter bff-facade
```

Или локально:
```bash
java -jar ch-user-adapter/target/ch-user-adapter-*.jar      --server.port=8083
java -jar ch-car-adapter/target/ch-car-adapter-*.jar        --server.port=8084
java -jar ch-rental-adapter/target/ch-rental-adapter-*.jar  --server.port=8085
java -jar ch-favorites-adapter/target/ch-favorites-adapter-*.jar --server.port=8086
java -jar bff-facade/target/bff-facade-*.jar               --server.port=8080
```

---

## Шаг 6 — Финальная проверка системы

```bash
# Все сервисы UP
for port in 8080 8082 8083 8084 8085 8086 8087 8088 8089 8090 8091; do
  status=$(curl -s "http://localhost:$port/actuator/health" | grep -o '"status":"[^"]*"')
  echo "[$port] $status"
done
```

### Smoke-тест: регистрация → создание договора

```bash
# 1. Регистрация
curl -X POST http://localhost:8083/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Ivan","lastName":"Petrov","email":"ivan@test.com",
       "phone":"+79001234567","password":"secret123","login":"ivan_p"}'

# 2. Логин → получить JWT
TOKEN=$(curl -s -X POST http://localhost:8083/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"login":"ivan_p","password":"secret123"}' | jq -r '.accessToken')

# 3. Список машин через BFF
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/bff/cars

# 4. Создать договор
curl -X POST http://localhost:8085/api/contracts \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"carId":1,"startDate":"2026-06-01T10:00:00Z","endDate":"2026-06-05T10:00:00Z"}'
```

---

## Полный запуск через Docker Compose

Одной командой (после `mvn install`):

```bash
docker compose -f infrastructure/docker-compose.microservices.yml up -d
```

Остановка:
```bash
docker compose -f infrastructure/docker-compose.microservices.yml down
```

Остановка с удалением томов (сброс БД):
```bash
docker compose -f infrastructure/docker-compose.microservices.yml down -v
```

---

## Типичные проблемы

| Симптом | Причина | Решение |
|---------|---------|---------|
| `Connection refused` при старте core-rental | core-user или core-payment ещё не готовы | Добавить `SPRING_LIFECYCLE_TIMEOUT_PER_SHUTDOWN_PHASE=30s` и retry в HTTP-клиенте |
| `UnknownTopicOrPartitionException` | Kafka ещё не создала топики | Настроить `auto.create.topics.enable=true` или создать топики вручную |
| Flyway migration error `schema not found` | Схема не создана в PostgreSQL | Добавить `spring.flyway.create-schemas=true` или создать схемы вручную |
| `401 Unauthorized` между ch-* и core-* | Service-to-service токен не настроен | В Phase 1 внутренние вызовы без auth, добавить `permitAll` на `/internal/**` |
| MinIO `NoSuchBucket` | Bucket `car-photos` не создан | Запустить MinIO init-скрипт или настроить `minio.bucket.auto-create=true` |

---

## Порядок shutdown

Обратный порядку запуска:

```
bff-facade, ch-*          → остановить первыми (входящий трафик отключён)
core-rental               → остановить (публикует события при shutdown)
core-user, core-car, core-favorites, core-payment
auth-service
kafka, minio, mailpit, postgres   → инфраструктура последней
```
