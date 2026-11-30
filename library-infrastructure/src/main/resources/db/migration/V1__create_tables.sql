/*
    V1 – релационна схема на системата „Библиотека“ (MS SQL Server).

    Flyway изпълнява този файл веднъж. Следващите промени по схемата се правят
    с нови файлове V2__..., V3__... – вече изпълнен файл не се редактира.
*/

-- Потребители: администратори, оператори и читатели
CREATE TABLE accounts (
    id             BIGINT IDENTITY(1, 1) NOT NULL CONSTRAINT PK_accounts PRIMARY KEY,
    email          NVARCHAR(120)         NOT NULL CONSTRAINT UQ_accounts_email UNIQUE,
    password_hash  NVARCHAR(100)         NOT NULL,
    full_name      NVARCHAR(150)         NOT NULL,
    user_role      NVARCHAR(20)          NOT NULL
        CONSTRAINT CK_accounts_role CHECK (user_role IN (N'ADMIN', N'OPERATOR', N'READER')),
    active         BIT                   NOT NULL CONSTRAINT DF_accounts_active DEFAULT (1),
    approved_at    DATE                  NULL,
    created_at     DATETIME2(0)          NOT NULL CONSTRAINT DF_accounts_created DEFAULT (SYSDATETIME())
);
GO

-- Заглавия в каталога
CREATE TABLE books (
    id                BIGINT IDENTITY(1, 1) NOT NULL CONSTRAINT PK_books PRIMARY KEY,
    title             NVARCHAR(300)         NOT NULL,
    author            NVARCHAR(200)         NOT NULL,
    genre             NVARCHAR(100)         NOT NULL,
    publication_year  INT                   NOT NULL
        CONSTRAINT CK_books_year CHECK (publication_year BETWEEN 1450 AND 2100),
    description       NVARCHAR(4000)        NULL,
    created_at        DATETIME2(0)          NOT NULL CONSTRAINT DF_books_created DEFAULT (SYSDATETIME())
);
CREATE INDEX IX_books_genre ON books (genre);
CREATE INDEX IX_books_title ON books (title);
GO

-- Физически екземпляри с инвентарен номер
CREATE TABLE copies (
    id                BIGINT IDENTITY(1, 1) NOT NULL CONSTRAINT PK_copies PRIMARY KEY,
    book_id           BIGINT                NOT NULL CONSTRAINT FK_copies_book REFERENCES books (id),
    inventory_number  NVARCHAR(30)          NOT NULL CONSTRAINT UQ_copies_inventory UNIQUE,
    copy_state        NVARCHAR(20)          NOT NULL CONSTRAINT DF_copies_state DEFAULT (N'AVAILABLE')
        CONSTRAINT CK_copies_state CHECK (copy_state IN (N'AVAILABLE', N'ARCHIVED', N'DISCARDED')),
    copy_condition    NVARCHAR(20)          NOT NULL CONSTRAINT DF_copies_condition DEFAULT (N'GOOD')
        CONSTRAINT CK_copies_condition CHECK (copy_condition IN (N'GOOD', N'WORN', N'DAMAGED')),
    version           BIGINT                NOT NULL CONSTRAINT DF_copies_version DEFAULT (0),
    created_at        DATETIME2(0)          NOT NULL CONSTRAINT DF_copies_created DEFAULT (SYSDATETIME())
);
CREATE INDEX IX_copies_book ON copies (book_id);
GO

-- Заемания (вкъщи или в читалня)
CREATE TABLE loans (
    id                BIGINT IDENTITY(1, 1) NOT NULL CONSTRAINT PK_loans PRIMARY KEY,
    copy_id           BIGINT                NOT NULL CONSTRAINT FK_loans_copy REFERENCES copies (id),
    reader_id         BIGINT                NOT NULL CONSTRAINT FK_loans_reader REFERENCES accounts (id),
    operator_id       BIGINT                NOT NULL CONSTRAINT FK_loans_operator REFERENCES accounts (id),
    loan_mode         NVARCHAR(20)          NOT NULL
        CONSTRAINT CK_loans_mode CHECK (loan_mode IN (N'HOME', N'READING_ROOM')),
    borrowed_at       DATE                  NOT NULL,
    due_date          DATE                  NOT NULL,
    returned_at       DATE                  NULL,
    return_condition  NVARCHAR(20)          NULL
        CONSTRAINT CK_loans_return_condition CHECK (return_condition IN (N'GOOD', N'WORN', N'DAMAGED')),
    CONSTRAINT CK_loans_due CHECK (due_date >= borrowed_at),
    CONSTRAINT CK_loans_returned CHECK (returned_at IS NULL OR returned_at >= borrowed_at)
);
-- Един екземпляр може да има най-много едно активно (невърнато) заемане.
-- Филтриран уникален индекс – гаранция на ниво база, дори при едновременни заявки.
CREATE UNIQUE INDEX UX_loans_active_copy ON loans (copy_id) WHERE returned_at IS NULL;
CREATE INDEX IX_loans_reader ON loans (reader_id, returned_at);
CREATE INDEX IX_loans_due ON loans (due_date) WHERE returned_at IS NULL;
GO

-- Формуляри (заявления) за читателски профил
CREATE TABLE registrations (
    id                BIGINT IDENTITY(1, 1) NOT NULL CONSTRAINT PK_registrations PRIMARY KEY,
    full_name         NVARCHAR(150)         NOT NULL,
    email             NVARCHAR(120)         NOT NULL,
    phone             NVARCHAR(30)          NULL,
    message           NVARCHAR(1000)        NULL,
    status            NVARCHAR(20)          NOT NULL CONSTRAINT DF_registrations_status DEFAULT (N'PENDING')
        CONSTRAINT CK_registrations_status CHECK (status IN (N'PENDING', N'APPROVED', N'REJECTED')),
    submitted_at      DATETIME2(0)          NOT NULL,
    reviewed_at       DATETIME2(0)          NULL,
    reviewer_id       BIGINT                NULL CONSTRAINT FK_registrations_reviewer REFERENCES accounts (id),
    reader_id         BIGINT                NULL CONSTRAINT FK_registrations_reader REFERENCES accounts (id),
    rejection_reason  NVARCHAR(500)         NULL
);
-- Най-много едно чакащо заявление на имейл
CREATE UNIQUE INDEX UX_registrations_pending_email ON registrations (email) WHERE status = N'PENDING';
CREATE INDEX IX_registrations_status ON registrations (status, submitted_at);
GO

-- Известия за събития
CREATE TABLE notifications (
    id                 BIGINT IDENTITY(1, 1) NOT NULL CONSTRAINT PK_notifications PRIMARY KEY,
    recipient_id       BIGINT                NOT NULL CONSTRAINT FK_notifications_recipient REFERENCES accounts (id),
    notification_type  NVARCHAR(30)          NOT NULL
        CONSTRAINT CK_notifications_type
            CHECK (notification_type IN (N'NEW_REGISTRATION', N'OVERDUE_LOAN', N'ARCHIVE_RECOMMENDED')),
    event_key          NVARCHAR(100)         NOT NULL,
    message            NVARCHAR(500)         NOT NULL,
    created_at         DATETIME2(0)          NOT NULL,
    seen               BIT                   NOT NULL CONSTRAINT DF_notifications_seen DEFAULT (0),
    -- едно и също събитие не се изпраща два пъти на един потребител
    CONSTRAINT UQ_notifications_event UNIQUE (recipient_id, event_key)
);
GO

-- Одит: кой какво е направил и кога (паралелно с Log4j2 лог файла)
CREATE TABLE audit_events (
    id          BIGINT IDENTITY(1, 1) NOT NULL CONSTRAINT PK_audit_events PRIMARY KEY,
    actor       NVARCHAR(120)         NOT NULL,
    action      NVARCHAR(60)          NOT NULL,
    target      NVARCHAR(300)         NULL,
    created_at  DATETIME2(3)          NOT NULL
);
CREATE INDEX IX_audit_events_created ON audit_events (created_at DESC);
GO
