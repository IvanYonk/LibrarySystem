/*
    Еднократна подготовка на SQL Server за проекта „Библиотека“.

    Създава:
      * LibraryDb       – работната база на приложението;
      * LibraryDb_Test  – отделна база за интеграционните тестове;
      * SQL login library_app с права db_owner само върху тези две бази.

    Таблиците, изгледите и процедурите НЕ се създават тук – това прави Flyway
    при стартиране на приложението (виж library-infrastructure/src/main/resources/db/migration).

    Изпълнение (от командния ред, с Windows вход като sysadmin):
        sqlcmd -S localhost\OFFICEVARNA -E -i database\00_create_database.sql -v AppPassword="<парола>"

    Или в SSMS: Query → SQLCMD Mode, след което задайте паролата на реда :setvar по-долу.
*/
-- :setvar AppPassword "сменете-ме"

SET NOCOUNT ON;
GO

IF DB_ID(N'LibraryDb') IS NULL
    CREATE DATABASE LibraryDb COLLATE Cyrillic_General_CI_AS;
GO
IF DB_ID(N'LibraryDb_Test') IS NULL
    CREATE DATABASE LibraryDb_Test COLLATE Cyrillic_General_CI_AS;
GO

IF SUSER_ID(N'library_app') IS NULL
    CREATE LOGIN library_app
        WITH PASSWORD = N'$(AppPassword)',
             DEFAULT_DATABASE = LibraryDb,
             CHECK_POLICY = ON,
             CHECK_EXPIRATION = OFF;
ELSE
    ALTER LOGIN library_app WITH PASSWORD = N'$(AppPassword)';
GO

USE LibraryDb;
IF USER_ID(N'library_app') IS NULL
    CREATE USER library_app FOR LOGIN library_app WITH DEFAULT_SCHEMA = dbo;
ALTER ROLE db_owner ADD MEMBER library_app;
GO

USE LibraryDb_Test;
IF USER_ID(N'library_app') IS NULL
    CREATE USER library_app FOR LOGIN library_app WITH DEFAULT_SCHEMA = dbo;
ALTER ROLE db_owner ADD MEMBER library_app;
GO

PRINT N'Готово: LibraryDb, LibraryDb_Test и login library_app.';
GO
