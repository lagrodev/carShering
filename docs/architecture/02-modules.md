# 02. Описание модулей

Сводная таблица всех Maven-модулей системы.

---

## shared-kernel

| Атрибут | Значение |
|---------|----------|
| Тип | Библиотека (не Spring Boot) |
| Зависит от | — (ноль зависимостей) |
| Экспортирует | Value Objects, Event интерфейсы, базовые исключения |

**Содержит:**
- `ClientId`, `CarId`, `ContractId`, `PaymentId`, `FavoriteId` — VO идентификаторы
- `Money` — VO денежной суммы (amount + currency)
- `DomainEvent` — маркерный интерфейс
- `DomainException`, `NotFoundException`, `ValidationException` — базовые исключения

**Правило:** в shared-kernel нет никакой бизнес-логики. Только чистые Java-типы.

---

## auth-service

| Атрибут | Значение |
|---------|----------|
| Тип | Spring Boot Starter (auto-configure library) |
| Зависит от | shared-kernel |
| Используется | все ch-* адаптеры |

**Содержит:**
- `JwtService` — выдача и верификация JWT
- `JwtAuthenticationFilter` — Spring Security фильтр
- `SecurityConfig` — базовая конфигурация Spring Security
- `ClientDetails` — UserDetails реализация
- `RefreshTokenService` — управление refresh-токенами

**Не содержит:** никакой пользовательской бизнес-логики. Только инфраструктура JWT.

---

## core-user

| Атрибут | Значение |
|---------|----------|
| Bounded Context | Identity |
| Aggregate Root | `Client` |
| Зависит от | shared-kernel |
| Порт (in) | REST API на /internal/users/** |
| События (out) | `user.email-verified` (Kafka) |

**Основные сценарии:**
- Регистрация клиента
- Верификация email
- Управление профилем
- Загрузка документов
- Административное управление клиентами

**Не знает о:** rental, car, favorites, payment.

---

## core-car

| Атрибут | Значение |
|---------|----------|
| Bounded Context | Fleet |
| Aggregate Root | `Car` |
| Зависит от | shared-kernel |
| Порт (in) | REST API на /internal/cars/** |
| События (in) | `rental.contract-created`, `rental.contract-completed`, `rental.contract-cancelled` (Kafka) |

**Основные сценарии:**
- Просмотр каталога автомобилей
- Управление автопарком (CRUD)
- Загрузка фотографий (MinIO)
- Изменение статуса автомобиля (реакция на события аренды)
- Управление марками, моделями, классами

**Не знает о:** user, rental (только реагирует на события через Kafka).

---

## core-rental

| Атрибут | Значение |
|---------|----------|
| Bounded Context | Rental |
| Aggregate Root | `Contract` |
| Зависит от | shared-kernel, it-user-rental-adapter, it-rental-payment-adapter |
| Порт (in) | REST API на /internal/contracts/** |
| События (out) | `rental.contract-created`, `rental.contract-confirmed`, `rental.contract-completed`, `rental.contract-cancelled` (Kafka) |

**Основные сценарии:**
- Создание договора аренды
- Подтверждение договора (менеджер)
- Активация договора по расписанию
- Завершение договора по расписанию
- Отмена договора с расчётом штрафа
- Фильтрация и просмотр договоров

**Зависит от других контекстов через it-адаптеры:**
- core-user: проверка верификации и статуса клиента
- core-payment: инициация оплаты при подтверждении

---

## core-favorites

| Атрибут | Значение |
|---------|----------|
| Bounded Context | Favorites |
| Aggregate Root | `FavoriteCar` |
| Зависит от | shared-kernel |
| Порт (in) | REST API на /internal/favorites/** |
| События (out) | `favorites.car-added`, `favorites.car-removed` (Kafka, опционально) |

**Основные сценарии:**
- Добавление автомобиля в избранное
- Удаление из избранного
- Получение списка избранных автомобилей клиента
- Проверка, является ли автомобиль избранным

**Использует напрямую из shared-kernel:** `ClientId`, `CarId` — без интеграционного адаптера,
т.к. favorites не нужна бизнес-логика других контекстов, только идентификаторы.

---

## core-payment

| Атрибут | Значение |
|---------|----------|
| Bounded Context | Payment (stub) |
| Aggregate Root | `Payment` |
| Зависит от | shared-kernel |
| Порт (in) | REST API на /internal/payments/** |
| События (out) | `payment.payment-processed`, `payment.payment-failed` (Kafka) |

**Реализация Phase 1 — stub:**
- Всегда возвращает `PaymentResult.SUCCESS`
- Публикует `PaymentProcessedEvent` немедленно

**Сценарии (заглушка):**
- `processPayment(contractId, amount)` → всегда успешно
- `refundPayment(paymentId)` → всегда успешно

---

## ch-user-adapter

| Атрибут | Значение |
|---------|----------|
| Тип | Канальный адаптер |
| Зависит от | auth-service, shared-kernel, core-user (REST client) |
| Публичный API | /api/auth/**, /api/profile/**, /api/admin/clients/** |

**Ответственности:**
- Валидация входных данных (`@Valid`)
- Проверка JWT (`auth-service`)
- Проверка ролей (`@PreAuthorize`)
- Трансляция API DTO → запрос к core-user
- Форматирование ответа core-user → API response

**Не содержит:** никакой бизнес-логики. Только тонкий routing-слой.

---

## ch-car-adapter

| Атрибут | Значение |
|---------|----------|
| Тип | Канальный адаптер |
| Зависит от | auth-service, shared-kernel, core-car (REST client) |
| Публичный API | /api/cars/**, /api/admin/cars/** |

**Ответственности:**
- Валидация фильтров, параметров пагинации
- Проверка JWT и ролей для admin-эндпоинтов
- Маршрутизация запросов к core-car
- Загрузка изображений (multipart) → пробрасывает в core-car

---

## ch-rental-adapter

| Атрибут | Значение |
|---------|----------|
| Тип | Канальный адаптер |
| Зависит от | auth-service, shared-kernel, core-rental (REST client) |
| Публичный API | /api/contracts/**, /api/admin/contracts/** |

**Ответственности:**
- Валидация дат (`RentalPeriod.start < end`)
- Проверка JWT (клиент может видеть только свои договоры)
- Маршрутизация к core-rental

---

## ch-favorites-adapter

| Атрибут | Значение |
|---------|----------|
| Тип | Канальный адаптер |
| Зависит от | auth-service, shared-kernel, core-favorites (REST client) |
| Публичный API | /api/favorites/** |

**Ответственности:**
- Проверка JWT (только авторизованные пользователи)
- Проверка что `clientId` в запросе == `clientId` из токена
- Маршрутизация к core-favorites

---

## it-user-rental-adapter

| Атрибут | Значение |
|---------|----------|
| Тип | Интеграционный адаптер (ACL) |
| Соединяет | core-rental ↔ core-user |
| Реализует | интерфейс `IdentityPort` из core-rental |
| Зависит от | shared-kernel, core-user (REST client) |

**Контракт (реализуемый интерфейс):**
```java
public interface IdentityPort {
    boolean isClientVerified(ClientId clientId);
    boolean isClientActive(ClientId clientId);
    String getClientEmail(ClientId clientId);
}
```

**Задача:** перевести запрос core-rental на язык core-user. core-rental не знает структуры core-user.

---

## it-rental-payment-adapter

| Атрибут | Значение |
|---------|----------|
| Тип | Интеграционный адаптер (ACL) |
| Соединяет | core-rental ↔ core-payment |
| Реализует | интерфейс `PaymentPort` из core-rental |
| Зависит от | shared-kernel, core-payment (REST client) |

**Контракт (реализуемый интерфейс):**
```java
public interface PaymentPort {
    PaymentResult processPayment(ContractId contractId, Money amount);
    void refundPayment(PaymentId paymentId);
}
```

---

## bff-facade

| Атрибут | Значение |
|---------|----------|
| Тип | BFF (Backend For Frontend) |
| Зависит от | core-car, core-user, core-rental, core-favorites |
| Публичный API | /api/bff/** |

**Агрегирующие эндпоинты:**
| Endpoint | Агрегирует |
|----------|-----------|
| `GET /api/bff/cars/{id}` | car detail + isFavorite (core-favorites) |
| `GET /api/bff/cars` | car list + isFavorite per item |
| `GET /api/bff/contracts` | contracts + car info + client info |
| `GET /api/bff/contracts/{id}` | contract + car detail + client info |

**Правила:**
- Только GET (чтение). Мутации — через соответствующий ch-* адаптер.
- Не хранит состояние. Всё данные — из core.
- Запросы к core — параллельные (CompletableFuture / WebClient), не sequential.
