# База данни (MS SQL Server)

Схемата се създава от Flyway: `library-infrastructure/src/main/resources/db/migration`.

## Релационна схема

```mermaid
erDiagram
    accounts ||--o{ loans : "чете (reader_id)"
    accounts ||--o{ loans : "отдава (operator_id)"
    accounts ||--o{ notifications : получава
    accounts ||--o{ registrations : "одобрява (reviewer_id)"
    accounts |o--o| registrations : "създаден от (reader_id)"
    books ||--|{ copies : има
    copies ||--o{ loans : "заема се"

    accounts {
        bigint id PK
        nvarchar email UK
        nvarchar password_hash
        nvarchar full_name
        nvarchar user_role "ADMIN | OPERATOR | READER"
        bit active
        date approved_at
    }
    books {
        bigint id PK
        nvarchar title
        nvarchar author
        nvarchar genre
        int publication_year
        nvarchar description
    }
    copies {
        bigint id PK
        bigint book_id FK
        nvarchar inventory_number UK
        nvarchar copy_state "AVAILABLE | ARCHIVED | DISCARDED"
        nvarchar copy_condition "GOOD | WORN | DAMAGED"
        bigint version
    }
    loans {
        bigint id PK
        bigint copy_id FK
        bigint reader_id FK
        bigint operator_id FK
        nvarchar loan_mode "HOME | READING_ROOM"
        date borrowed_at
        date due_date
        date returned_at
        nvarchar return_condition
    }
    registrations {
        bigint id PK
        nvarchar full_name
        nvarchar email
        nvarchar phone
        nvarchar message
        nvarchar status "PENDING | APPROVED | REJECTED"
        datetime2 submitted_at
        datetime2 reviewed_at
        bigint reviewer_id FK
        bigint reader_id FK
        nvarchar rejection_reason
    }
    notifications {
        bigint id PK
        bigint recipient_id FK
        nvarchar notification_type
        nvarchar event_key
        nvarchar message
        datetime2 created_at
        bit seen
    }
    audit_events {
        bigint id PK
        nvarchar actor
        nvarchar action
        nvarchar target
        datetime2 created_at
    }
```

## Описание на таблиците

| Таблица | Предназначение | Важни ограничения |
|---|---|---|
| `accounts` | Потребители: администратори, оператори, читатели | уникален `email`; `CHECK` за ролята |
| `books` | Заглавия в каталога | `CHECK publication_year BETWEEN 1450 AND 2100` |
| `copies` | Физически екземпляри | уникален `inventory_number`; `CHECK` за състоянията |
| `loans` | Заемания вкъщи или в читалня | `UX_loans_active_copy` – един активен заем на екземпляр; `due_date >= borrowed_at` |
| `registrations` | Формуляри за читателски профил | `UX_registrations_pending_email` – едно чакащо заявление на имейл |
| `notifications` | Известия до потребители | `UNIQUE (recipient_id, event_key)` – без дублиране |
| `audit_events` | Одит на действията | индекс по `created_at` |

## Изгледи и процедури

| Обект | Вид | Използва се в |
|---|---|---|
| `dbo.vw_reader_rating` | изглед | Справка „Рейтинг на читателите“: 100 − 20 × закъснели заемания; лоялен при ≥ 60 |
| `dbo.vw_inventory_summary` | изглед | Табло: брой заглавия и екземпляри по състояние |
| `dbo.sp_overdue_loans @as_of` | процедура | Справка „Просрочени“ и автоматичните известия |
| `dbo.sp_archive_candidates @as_of, @years` | процедура | Справка „За архивиране“ и известията за архив |

Примери в SSMS:

```sql
SELECT * FROM dbo.vw_reader_rating ORDER BY score DESC;
EXEC dbo.sp_overdue_loans @as_of = '2026-12-31';
EXEC dbo.sp_archive_candidates @as_of = '2026-11-30', @years = 20;
```

## Концептуален модел (Чен) – същности и връзки

| Същност | Атрибути |
|---|---|
| ПОТРЕБИТЕЛ | имейл, име, роля, активен, дата на одобрение |
| КНИГА | заглавие, автор, жанр, година, описание |
| ЕКЗЕМПЛЯР | инвентарен номер, състояние, физическо състояние |
| ЗАЕМАНЕ | начин, дата на вземане, срок, дата на връщане |
| ЗАЯВЛЕНИЕ | име, имейл, телефон, съобщение, статус, дати |
| ИЗВЕСТИЕ | вид, съобщение, дата, прочетено |

| Връзка | Кардиналност |
|---|---|
| КНИГА – *има* – ЕКЗЕМПЛЯР | 1 : N |
| ЧИТАТЕЛ – *заема* – ЕКЗЕМПЛЯР (чрез ЗАЕМАНЕ) | M : N |
| ОПЕРАТОР – *отдава* – ЗАЕМАНЕ | 1 : N |
| ОПЕРАТОР – *обработва* – ЗАЯВЛЕНИЕ | 1 : N |
| ЗАЯВЛЕНИЕ – *създава* – ЧИТАТЕЛ | 1 : 0..1 |
| ПОТРЕБИТЕЛ – *получава* – ИЗВЕСТИЕ | 1 : N |

ER диаграмата в нотация на Чен (правоъгълници, ромбове, елипси) се чертае в документацията по тази таблица.
