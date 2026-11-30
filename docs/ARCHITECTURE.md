# Архитектура

## Архитектурен модел: Clean Architecture

Системата е разделена на четири слоя, всеки в отделен Maven модул. Зависимостите сочат
**само навътре**, към бизнес логиката. Maven не позволява обратна зависимост: например domain
физически не може да вика JPA или Spring.

```mermaid
flowchart LR
    UI["Уеб интерфейс<br/>(HTML/JS в браузъра)"] -->|HTTP / JSON| API
    subgraph API["library-api"]
        C[REST контролери] --- S[Spring Security]
        C --- SW[Swagger]
        C --- J[Планирани задачи]
    end
    subgraph APP["library-application"]
        U[Use case услуги] --- P[Портове - интерфейси]
        U --- D2[DTO + мапъри]
    end
    subgraph DOM["library-domain"]
        E[Обекти и бизнес правила]
    end
    subgraph INF["library-infrastructure"]
        JPA[JPA адаптери] --- FW[Flyway]
        JPA --- RQ[SQL справки]
        AI[Naive Bayes модел]
        AU[Одит + Log4j2]
    end
    API --> APP
    APP --> DOM
    INF -.реализира портовете.-> APP
    INF --> DB[(MS SQL Server)]
```

| Модул | Отговорност | Аналог в .NET |
|---|---|---|
| **library-domain** | Обекти от предметната област (`Book`, `Copy`, `Loan`, `Account`, `Registration`, `Notification`) и бизнес правилата им. Без външни библиотеки. | `Domain` проект |
| **library-application** | Use cases (`LendingService`, `CatalogService`…), **портове** (интерфейси към базата, AI, одита), DTO-та и мапъри. Проверка на правата (`Actor`). | `Application` проект (MediatR handlers, interfaces, DTOs) |
| **library-infrastructure** | Реализации на портовете: JPA/Hibernate към SQL Server, Flyway миграции, SQL изгледи и процедури, BCrypt, одит, AI класификатор. | `Infrastructure` проект (EF Core, repositories) |
| **library-api** | REST контролери, Spring Security, Swagger, уеб интерфейс, `main()` и регистрация на зависимостите (DI). | `WebApi` проект (`Program.cs`, Controllers) |

## Модули на системата (функционални)

| Модул | Domain | Use case | REST |
|---|---|---|---|
| Потребители | `Account`, `Role`, `PasswordPolicy` | `AccountService` | `/api/accounts` |
| Формуляри за профил | `Registration` | `RegistrationService` | `/api/public/registrations`, `/api/registrations` |
| Каталог | `Book`, `Copy` | `CatalogService` | `/api/books`, `/api/copies` |
| Заемания | `Loan`, `LendingPolicy` | `LendingService` | `/api/loans` |
| Известия | `Notification` | `NotificationService` + `NotificationJob` | `/api/notifications` |
| Справки | – | `ReportService` + SQL изгледи/процедури | `/api/reports` |
| AI препоръки | – | `RecommendationService` + `NaiveBayesGenreClassifier` | `/api/recommendations` |
| Одит | – | `AuditLog` порт → `DatabaseAuditLog` | `/api/reports/audit` |

## Използвани design patterns

| Pattern | Къде |
|---|---|
| **Dependency Injection** | Конструктори навсякъде; регистрация в `ApplicationConfig` |
| **Ports & Adapters** | Портове в `application.port`, адаптери `Jpa*Repository` в infrastructure |
| **Repository** | `AccountRepository`, `LoanRepository`… |
| **DTO + Mapper** | `dto.*` records; `AccountMapper`, `CatalogMapper`, `LoanMapper`, `EntityMapper` |
| **Factory method** | `Loan.open(...)`, `Book.create(...)`, `Account.restore(...)` |
| **Rich domain model** | Правилата са в обектите: `Loan.open`, `Copy.discard`, `Account.deactivate` |
| **Strategy** | `GenreClassifier` – AI моделът е заменим |

## Пътят на една заявка: отдаване на книга

```mermaid
sequenceDiagram
    actor Op as Оператор
    participant UI as app.js
    participant Sec as Spring Security
    participant C as LoanController
    participant S as LendingService
    participant R as Репозитории (JPA)
    participant L as Loan (domain)
    participant DB as SQL Server

    Op->>UI: Инв. №, читател, „Вкъщи“
    UI->>Sec: POST /api/loans (+ сесия, CSRF)
    Sec->>C: роля OPERATOR ✔
    C->>S: borrow(actor, BorrowRequest)
    S->>R: заключи екземпляра (UPDLOCK)
    R->>DB: SELECT ... WITH (UPDLOCK, HOLDLOCK)
    S->>R: заключи читателя, провери просрочия и брой изнесени
    S->>L: Loan.open(...) – бизнес правила
    L-->>S: нов Loan или DomainException
    S->>R: save(loan)
    R->>DB: INSERT (филтриран уникален индекс)
    S->>R: одит
    S-->>C: LoanDto
    C-->>UI: 201 Created / 409 Conflict с причина
```

## Сигурност

* Вход с имейл и парола; паролите се пазят като **BCrypt** хеш.
* Сесия с бисквитка; **CSRF** токен в бисквитка `XSRF-TOKEN` и хедър `X-XSRF-TOKEN`.
* Права на две нива: `@PreAuthorize` в контролерите **и** проверка в use case-а (`actor.requireStaff()`).
* Отписан потребител губи достъп веднага: профилът се проверява при всяка заявка.

## Едновременен достъп

1. **Заключване на ред:** при заемане и връщане екземплярът и читателят се четат с `PESSIMISTIC_WRITE`
   (в SQL Server: `UPDLOCK, HOLDLOCK`). Втората заявка изчаква първата.
2. **Ограничение в базата:** филтриран уникален индекс `UX_loans_active_copy ON loans(copy_id) WHERE returned_at IS NULL`.
   Дори при грешка в кода базата не допуска два активни заема на един екземпляр.
3. **Оптимистично заключване:** `@Version` на екземплярите.

Тестът `concurrentBorrowOfTheSameCopyHasExactlyOneWinner` пуска 6 едновременни заявки за един екземпляр
и проверява, че успява точно една.
