# Backlog: DDD Multi-Module Migration

Проект: **Carsharing Diploma**
Ветка: `refactoring/ddd` → целевое состояние — полноценный multi-module Maven

---

## Эпики

| # | Эпик | Статус |
|---|------|--------|
| E1 | Инфраструктура & запуск | Done |
| E2 | Документация & архитектура | Done |
| E3 | shared-kernel модуль | Done |
| E4 | auth-service модуль + OAuth2/OIDC | Done |
| E5 | core-user модуль | Done |
| E6 | core-car модуль | Done |
| E7 | core-rental модуль | Done |
| E8 | core-favorites модуль | Done |
| E9 | core-payment модуль (stub) | Done |
| E10 | Channel Adapters (ch-*) | Done |
| E11 | Integration Adapters (it-*) | Done |
| E12 | BFF Facade модуль | Done |
| E13 | Kafka (async events) | TODO |
| E14 | Тесты & качество | TODO |

---

## E1 — Инфраструктура & запуск

### INFRA-1 — Объединить docker-compose файлы
**Статус:** Done  
**Описание:** Слить три файла (postgres, minio, mailpit) в один `docker-compose.yml`.  
**Результат:** `docker compose up -d` поднимает все три сервиса за одну команду.

### INFRA-2 — Исправить версию PostgreSQL
**Статус:** Done  
**Описание:** Контейнер падал из-за несовместимости данных PG17 с образом PG15/16.  
**Результат:** `docker-compose.yml` использует `postgres:17`. Приложение стартует.

### INFRA-3 — Починить запуск приложения
**Статус:** Done  
**Описание:** `mvn spring-boot:run -Dmaven.test.skip=true` успешно запускает приложение.  
**Результат:** `GET http://localhost:8082/v3/api-docs` возвращает 200.

---

## E2 — Документация & архитектура

### DOC-1 — Документация по всем модулям
**Статус:** Done  
**Результат:** `docs/modules/*.md` — 13 файлов по шаблону (назначение, API, события, зависимости).

### DOC-2 — ERD для каждого bounded context
**Статус:** Done  
**Результат:** `docs/erd/*.md` — 5 файлов (user, car, rental, favorites, payment).

### DOC-3 — Kafka events catalog
**Статус:** Done  
**Результат:** `docs/contracts/events/catalog.md` с payload-примерами.

---

## E3 — shared-kernel модуль

### SK-1 — Создать Maven-модуль shared-kernel
**Статус:** Done  
**Приоритет:** High | **Оценка:** 3h

**Описание:**  
Выделить общий код в отдельный Maven-модуль. Это первый шаг к multi-module структуре.

**Что входит в shared-kernel:**
- `common/domain/valueobject/Money` — денежная сумма
- `common/exceptions/` — базовые исключения (NotFoundException, InvalidArgumentException, ...)
- `common/domain/event/DomainEvent` — интерфейс доменного события
- `common/domain/event/DomainEventPublisher` — интерфейс публикатора событий

**Шаги:**
1. Создать `shared-kernel/pom.xml` (packaging: jar, parent: carshering-parent)
2. Переместить классы из `src/main/.../common/` в `shared-kernel/src/main/.../common/`
3. Добавить `<module>shared-kernel</module>` в parent POM
4. Добавить зависимость `shared-kernel` в основной модуль (`app`)

**Acceptance criteria:**
- `mvn compile` в `shared-kernel/` работает без ошибок
- Основной модуль (`app`) компилируется с `shared-kernel` как зависимостью
- Никаких обратных зависимостей (shared-kernel не импортирует ничего из других модулей)

---

## E4 — auth-service модуль + OAuth2/OIDC

### AUTH-1 — Создать Maven-модуль auth-service
**Приоритет:** High | **Оценка:** 4h

**Описание:**  
Выделить JWT-логику из `identity/infrastructure/security/` в отдельный модуль.

**Что входит:**
```
auth-service/src/main/java/.../auth/
├── JwtTokenProvider.java         (генерация/валидация JWT)
├── JwtAuthenticationFilter.java  (Spring Security OncePerRequestFilter)
├── SecurityConfig.java           (текущий конфиг перенести сюда)
├── UserDetailsServiceImpl.java   (загрузка пользователя для Spring Security)
└── dto/
    ├── TokenPair.java            (access + refresh)
    └── AuthRequest.java
```

**Шаги:**
1. Создать `auth-service/pom.xml`, зависимости: `shared-kernel`, `spring-boot-starter-security`, `jjwt`
2. Переместить классы из `identity/infrastructure/security/`
3. Создать Spring Boot autoconfiguration (`@AutoConfiguration`) — чтобы модуль подключался через dependency
4. Основной модуль подключает `auth-service` как зависимость, удаляет дублирующий код

**Acceptance criteria:**
- `auth-service` компилируется независимо
- `POST /api/auth/login` возвращает JWT-пару
- `POST /api/auth/refresh` обновляет токен
- Защищённые эндпоинты (`/api/admin/**`) требуют валидный JWT

---

### AUTH-2 — GitHub OAuth2 / OpenID Connect (вход через GitHub)
**Приоритет:** Medium | **Оценка:** 6h

**Описание:**  
Добавить возможность входа через GitHub (OAuth2 + OIDC). После успешного OAuth2-колбэка система выдаёт собственный JWT.

**Архитектура:**
```
Browser → GitHub OAuth2 → /oauth2/callback/github → OAuth2SuccessHandler
                                                        ↓
                                                 Найти/создать ClientJpaEntity
                                                        ↓
                                                 Выдать собственный JWT (TokenPair)
                                                        ↓
                                                 Redirect → frontend с токеном
```

**Зависимости в pom.xml:**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-client</artifactId>
</dependency>
```

**Шаги:**

**Шаг 1 — Регистрация GitHub OAuth App**
1. Перейти: GitHub → Settings → Developer settings → OAuth Apps → New OAuth App
2. `Authorization callback URL`: `http://localhost:8082/login/oauth2/code/github`
3. Сохранить `Client ID` и `Client Secret`

**Шаг 2 — application.yaml**
```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          github:
            client-id: ${GITHUB_CLIENT_ID}
            client-secret: ${GITHUB_CLIENT_SECRET}
            scope:
              - read:user
              - user:email
```

**Шаг 3 — SecurityConfig: добавить OAuth2**
```java
http
    .oauth2Login(oauth2 -> oauth2
        .successHandler(oAuth2SuccessHandler)  // свой handler
        .failureHandler(oAuth2FailureHandler)
    )
```

**Шаг 4 — OAuth2SuccessHandler**
```java
@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();

        String email = oAuth2User.getAttribute("email");     // из GitHub profile
        String login = oAuth2User.getAttribute("login");     // GitHub username
        String name  = oAuth2User.getAttribute("name");

        // Найти существующего клиента или создать нового
        ClientJpaEntity client = clientRepository.findByEmail(Email.of(email))
            .orElseGet(() -> createClientFromOAuth2(login, email, name));

        // Выдать собственный JWT
        TokenPair tokenPair = jwtTokenProvider.generateTokenPair(client);

        // Вернуть токен (вариант A: redirect с токеном в query param)
        String redirectUrl = "/oauth2/success?token=" + tokenPair.accessToken();
        response.sendRedirect(redirectUrl);
    }
}
```

**Шаг 5 — Создание клиента из OAuth2 (если новый)**
```java
private ClientJpaEntity createClientFromOAuth2(String login, String email, String name) {
    // GitHub не всегда возвращает email — обработать null
    String safeEmail = email != null ? email : login + "@github.oauth2.local";

    return clientRepository.save(ClientJpaEntity.builder()
        .firstName(name != null ? name.split(" ")[0] : login)
        .lastName(name != null && name.contains(" ") ? name.split(" ", 2)[1] : "")
        .login(Login.of(login))
        .email(Email.of(safeEmail))
        .phone(Phone.of("+70000000000"))       // placeholder
        .password(Password.ofEncoded("oauth2")) // placeholder, логин через пароль невозможен
        .role(new RoleId(2L))                   // роль USER по умолчанию
        .emailVerified(true)                    // OAuth2 = email уже проверен провайдером
        .build());
}
```

**Шаг 6 — Эндпоинт для фронтенда**
```java
// Фронтенд делает: GET /oauth2/authorize/github
// Spring перенаправляет на GitHub автоматически
// После колбэка: GET /oauth2/success?token=<jwt>
```

**Acceptance criteria:**
- `GET http://localhost:8082/oauth2/authorize/github` → редирект на github.com
- После авторизации на GitHub → редирект на `/oauth2/success?token=<jwt>`
- JWT работает для защищённых эндпоинтов
- При повторном входе с тем же GitHub-аккаунтом — тот же ClientJpaEntity (не дублируется)
- Если GitHub не вернул email → создаётся placeholder без падения

---

## E5 — core-user модуль

### USER-1 — Создать Maven-модуль core-user
**Приоритет:** High | **Оценка:** 5h

**Описание:**  
Переместить `identity/` bounded context в отдельный модуль.

**Структура:**
```
core-user/src/main/java/.../identity/
├── api/           (DTOs, facades, mappers, REST controllers)
├── application/   (ClientApplicationService, DocumentApplicationService)
├── domain/        (entities, value objects, repository interfaces)
└── infrastructure/ (JPA repos, email sender, DocumentJpaEntity, ClientJpaEntity)
```

**Зависимости:** `shared-kernel`, `auth-service`

**Flyway migrations:** Перенести `V*__identity_*.sql` файлы (схема `car_rental` для таблиц client, document, role)

**Шаги:**
1. Создать `core-user/pom.xml`
2. Переместить пакет `identity/` в `core-user`
3. Добавить модуль в parent POM
4. Убедиться что `app` подключает `core-user` как зависимость

**Acceptance criteria:**
- `POST /api/auth/register` создаёт клиента
- `GET /api/admin/clients` возвращает список
- Email-верификация работает (Mailpit принимает письма)
- Все интеграционные тесты по клиентам и документам зелёные

---

## E6 — core-car модуль

### CAR-1 — Создать Maven-модуль core-car
**Приоритет:** High | **Оценка:** 4h

**Описание:**  
Переместить `fleet/` bounded context в отдельный модуль.

**Структура:**
```
core-car/src/main/java/.../fleet/
├── api/           (CarController, CarStateController, CarModelController, DTOs)
├── application/   (CarApplicationService)
├── domain/        (Car entity, value objects: Vin, GosNumber, Year, CarStateType, ...)
└── infrastructure/ (CarJpaRepository, MinioImageService, Flyway migrations)
```

**Зависимости:** `shared-kernel`, `auth-service`

**Acceptance criteria:**
- `GET /api/cars` возвращает список автомобилей
- `POST /api/admin/cars` создаёт автомобиль
- `POST /api/admin/cars/{id}/image` загружает фото в MinIO
- Car entity использует Value Objects (Vin, GosNumber, Year, CarStateType)

---

## E7 — core-rental модуль

### RENTAL-1 — Создать Maven-модуль core-rental
**Статус:** Done  
**Приоритет:** High | **Оценка:** 6h

**Описание:**  
Переместить `rental/` bounded context в отдельный модуль. Это самый сложный модуль — содержит бизнес-логику договоров.

**Зависимости:** `shared-kernel`, `auth-service`  
**НЕ зависит напрямую от:** `core-user`, `core-car` (только через it-адаптеры)

**Domain events которые публикует:**
- `ContractCreatedEvent`
- `ContractConfirmedEvent`
- `ContractCompletedEvent`
- `ContractCancelledEvent`

**Что требует интеграции:**
- Проверка клиента (verified email) — через `it-user-rental-adapter`
- Проверка доступности авто — через `it-user-rental-adapter`

**Acceptance criteria:**
- `POST /api/contracts` создаёт договор аренды
- `GET /api/contracts/{id}` возвращает договор
- Переходы состояний работают (PENDING → ACTIVE → COMPLETED / CANCELLED)
- ContractJpaEntity использует clientId/carId (Long), без прямых FK на другие таблицы

---

## E8 — core-favorites модуль

### FAV-1 — Создать Maven-модуль core-favorites
**Статус:** Done  
**Приоритет:** Medium | **Оценка:** 3h

**Описание:**  
Переместить `favorites/` bounded context в отдельный модуль. Уже частично выделен в рамках текущей ветки.

**Зависимости:** `shared-kernel`, `auth-service`  
**Не требует it-адаптера** — использует только `clientId` (Long) и `carId` (Long) из `shared-kernel`.

**Acceptance criteria:**
- `POST /api/favorites/{carId}` добавляет в избранное
- `DELETE /api/favorites/{carId}` удаляет из избранного
- `GET /api/favorites` возвращает список
- `UNIQUE(client_id, car_id)` — повторное добавление возвращает ошибку

---

## E9 — core-payment модуль (stub)

### PAY-1 — Создать Maven-модуль core-payment
**Приоритет:** Medium | **Оценка:** 3h

**Описание:**  
Stub-реализация платёжного контекста. В дипломной работе всегда возвращает успех.

**Поведение stub:**
```java
// PaymentApplicationService
public PaymentResult processPayment(PaymentRequest request) {
    Payment payment = Payment.builder()
        .contractId(request.contractId())
        .amount(request.amount())
        .status(PaymentStatus.PROCESSED)
        .processedAt(Instant.now())
        .build();
    paymentRepository.save(payment);
    eventPublisher.publish(new PaymentProcessedEvent(payment.id(), request.contractId()));
    return PaymentResult.success(payment.id(), request.amount());
}
```

**Схема БД:** `car_rental.payment` (см. `docs/erd/core-payment-erd.md`)

**Acceptance criteria:**
- `POST /api/payments` (internal) всегда возвращает PROCESSED
- `payments` таблица создаётся Flyway
- `PaymentProcessedEvent` публикуется (через Spring ApplicationEventPublisher в Phase 1)

---

## E10 — Channel Adapters

### CH-1 — ch-user-adapter
**Приоритет:** Medium | **Оценка:** 3h

**Описание:** Тонкий слой между фронтендом и `core-user`. Только валидация входных данных и JWT-проверка.

**Что делает:**
- `@Valid` на request DTO
- `@PreAuthorize` для role-based access
- Делегирует в `ClientApplicationService` / `DocumentApplicationService`
- НЕ содержит бизнес-логики

**Acceptance criteria:**
- `POST /api/auth/register` с невалидным email → 400 Bad Request (до попадания в core-user)
- `GET /api/admin/clients` без токена → 401

---

### CH-2 — ch-car-adapter
**Приоритет:** Medium | **Оценка:** 2h  
Аналогично CH-1 для `core-car`.

### CH-3 — ch-rental-adapter
**Приоритет:** Medium | **Оценка:** 2h  
Аналогично CH-1 для `core-rental`.

### CH-4 — ch-favorites-adapter
**Приоритет:** Medium | **Оценка:** 2h  
Аналогично CH-1 для `core-favorites`.

---

## E11 — Integration Adapters (ACL)

### IT-1 — it-user-rental-adapter
**Приоритет:** Medium | **Оценка:** 4h

**Описание:**  
Антикоррупционный слой между `core-rental` и `core-user`. Заменяет существующий `IdentityAdapter.java` в rental.

**Что делает:**
- Проверяет, что клиент существует и email верифицирован (вызов REST в core-user)
- Переводит DTO: `ClientId` (rental) → `ClientResponse` (user) → `ClientSummary` (rental)
- Проверяет доступность автомобиля (вызов в core-car)

**Интерфейс (на стороне core-rental):**
```java
// core-rental видит только этот интерфейс:
public interface ClientVerificationPort {
    boolean isClientVerified(Long clientId);
}
public interface CarAvailabilityPort {
    boolean isCarAvailable(Long carId, LocalDateTime from, LocalDateTime to);
}
```

**Реализация в it-user-rental-adapter:**
```java
@Component
public class ClientVerificationAdapter implements ClientVerificationPort {
    private final ClientApplicationService clientService; // Phase 1: прямой вызов
    // Phase 2: RestTemplate/WebClient к core-user endpoint

    @Override
    public boolean isClientVerified(Long clientId) {
        return clientService.isEmailVerified(clientId);
    }
}
```

**Acceptance criteria:**
- Попытка создать договор для клиента с неверифицированным email → 422
- Попытка создать договор для недоступного авто → 409

---

### IT-2 — it-rental-payment-adapter
**Приоритет:** Medium | **Оценка:** 3h

**Описание:**  
ACL между `core-rental` и `core-payment`.

**Интерфейс (на стороне core-rental):**
```java
public interface PaymentPort {
    PaymentResult requestPayment(Long contractId, Money amount);
}
```

**Реализация:**
```java
@Component
public class PaymentAdapter implements PaymentPort {
    private final PaymentApplicationService paymentService; // Phase 1

    @Override
    public PaymentResult requestPayment(Long contractId, Money amount) {
        return paymentService.processPayment(
            new PaymentRequest(contractId, amount)
        );
    }
}
```

**Acceptance criteria:**
- При подтверждении договора автоматически создаётся запись в `payment.payments` со статусом PROCESSED
- `PaymentProcessedEvent` публикуется

---

## E12 — BFF Facade модуль

### BFF-1 — Создать bff-facade
**Приоритет:** Low | **Оценка:** 4h

**Описание:**  
Перенести кросс-контекстные фасады из текущего кода (`CarFacade`, `ContractResponseFacade`) в отдельный модуль.

**Что делает:**
- `ContractResponseFacade` — агрегирует данные договора + клиент + авто для фронтенда
- `CarFacade` — агрегирует данные авто + модель + бренд + состояние
- Только чтение (GET запросы)

**Acceptance criteria:**
- `GET /api/contracts/{id}` возвращает полные данные (с именем клиента и моделью авто)
- `GET /api/cars/{id}` возвращает полные данные (с брендом и классом авто)

---

## E13 — Kafka (async events)

### KAFKA-1 — Настроить Kafka в docker-compose
**Приоритет:** Low | **Оценка:** 2h

**Добавить в docker-compose.yml:**
```yaml
kafka:
  image: confluentinc/cp-kafka:7.6.0
  container_name: kafka
  ports:
    - "9092:9092"
  environment:
    KAFKA_NODE_ID: 1
    KAFKA_PROCESS_ROLES: broker,controller
    KAFKA_LISTENERS: PLAINTEXT://0.0.0.0:9092,CONTROLLER://0.0.0.0:9093
    KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
    KAFKA_CONTROLLER_QUORUM_VOTERS: 1@localhost:9093
    KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
    CLUSTER_ID: MkU3OEVBNTcwNTJENDM2Qk
```

**Acceptance criteria:**  
`docker compose up kafka` — брокер стартует, `kafka-topics.sh --list` работает

---

### KAFKA-2 — Заменить Spring Events на Kafka
**Приоритет:** Low | **Оценка:** 6h

**Описание:**  
Заменить `ApplicationEventPublisher` на `KafkaTemplate` для всех Domain Events.

**Топики:**
```
rental.contract-created
rental.contract-confirmed
rental.contract-completed
rental.contract-cancelled
payment.payment-processed
payment.payment-failed
user.email-verified
favorites.car-added
```

**Шаги:**
1. Добавить `spring-kafka` в `shared-kernel`
2. Создать `KafkaDomainEventPublisher implements DomainEventPublisher`
3. Создать consumer в `core-payment` для `rental.contract-confirmed`
4. Создать consumer в `core-rental` для `payment.payment-processed`

---

## E14 — Тесты & качество

### TEST-1 — Написать интеграционные тесты для core-user
**Приоритет:** Low | **Оценка:** 4h

Использовать Testcontainers (PostgreSQL). Покрыть:
- Регистрация → верификация email → логин
- Блокировка клиента
- Создание/обновление документа

### TEST-2 — Написать интеграционные тесты для core-rental
**Приоритет:** Low | **Оценка:** 5h

Жизненный цикл договора: создание → подтверждение → завершение/отмена.

### TEST-3 — Maven Enforcer Plugin — границы модулей
**Приоритет:** Low | **Оценка:** 2h

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-enforcer-plugin</artifactId>
    <executions>
        <execution>
            <goals><goal>enforce</goal></goals>
            <configuration>
                <rules>
                    <!-- core-* не могут зависеть друг от друга -->
                    <bannedDependencies>
                        <excludes>
                            <exclude>org.example:core-user</exclude>
                        </excludes>
                        <searchTransitive>false</searchTransitive>
                        <message>core-car cannot depend on core-user directly — use it-adapter</message>
                    </bannedDependencies>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

---

## Порядок выполнения (рекомендуемый)

```
[E3] shared-kernel          ← фундамент, всё зависит от него
    ↓
[E4] auth-service           ← JWT нужен всем ch-* адаптерам
    ↓
[E5] core-user              ← identity контекст
[E6] core-car               ← fleet контекст (параллельно с E5)
    ↓
[E7] core-rental            ← зависит от user и car через порты
    ↓
[E8] core-favorites         ← независимый, можно параллельно
[E9] core-payment           ← stub, зависит только от shared-kernel
    ↓
[E10] ch-* adapters         ← после всех core модулей
[E11] it-* adapters         ← после core-user, core-car, core-rental, core-payment
    ↓
[E12] bff-facade            ← последний, агрегирует всё
    ↓
[E13] Kafka                 ← финальная фаза (заменяет Spring Events)
[E14] Тесты                 ← параллельно с каждым модулем
```

---

## Правила работы (Definition of Done)

Задача считается выполненной если:
1. Модуль компилируется (`mvn compile` без ошибок)
2. Приложение стартует (`mvn spring-boot:run -pl app -Dmaven.test.skip=true`)
3. Основные эндпоинты проверены вручную (Swagger UI / curl)
4. Никаких прямых зависимостей между `core-*` модулями
5. Domain Events публикуются (Phase 1: Spring Events, Phase 2: Kafka)
