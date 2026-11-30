# Библиотека – информационна система

Курсов проект: информационна система „Библиотека“ – книги, екземпляри, читатели, заемания,
справки, известия и AI препоръки.

**Технологии:** Java 21 · Spring Boot 4.2 · Spring Security · Spring Data JPA (Hibernate 7) ·
MS SQL Server · Flyway · Log4j2 · Swagger (springdoc) · JUnit 5 · HTML/CSS/JavaScript.

**Архитектура:** Clean Architecture в четири Maven модула (подробно в [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)).

---

## 1. Първоначална подготовка (веднъж)

### База данни

1. Нужен е MS SQL Server с включен **SQL Server authentication** (mixed mode) и TCP.
2. Изпълнете [database/00_create_database.sql](database/00_create_database.sql). Скриптът създава базите
   `LibraryDb` и `LibraryDb_Test` и login `library_app`:
   ```powershell
   sqlcmd -S localhost\OFFICEVARNA -E -f 65001 -i database\00_create_database.sql -v AppPassword="<парола>"
   ```
   Може и от SSMS: **Query → SQLCMD Mode**, задайте паролата на реда `:setvar` и изпълнете.
3. Копирайте `local.properties.example` като `local.properties` в корена на проекта и попълнете
   паролата. `local.properties` е в `.gitignore` и **не се качва в GitHub**.

Таблиците, изгледите и процедурите **не се създават ръчно**. Създава ги Flyway при първото
стартиране (виж [раздел 4](#4-база-данни-и-миграции)).

### IntelliJ IDEA

1. **File → Open** → изберете папката на проекта (родителския `pom.xml`) → *Open as Project*.
2. **File → Project Structure → SDK:** JDK 21 или по-нов.
3. Изчакайте Maven да изтегли зависимостите (панел **Maven** → *Reload*).

## 2. Стартиране

* **IntelliJ:** горе вдясно изберете конфигурацията **LibraryApplication** и натиснете ▶.
  Конфигурацията е в `.run/`, а работната директория е коренът на проекта, за да се намери `local.properties`.
* **Команден ред** (от корена на проекта):
  ```powershell
  .\mvnw.cmd -DskipTests package
  java -jar library-api\target\library.jar
  ```

Отворете **http://localhost:8080**. При първото стартиране с празна база се зареждат демонстрационни данни:

| Роля | Имейл | Парола |
|---|---|---|
| Администратор | admin@library.bg | Admin12345! |
| Оператор | operator@library.bg | Operator123! |
| Читател | reader@library.bg | Reader12345! |
| Читател (с просрочена книга) | petar@library.bg | Reader12345! |

Демо данните се изключват с `library.demo-data.enabled=false` в `application.properties`.

**API документация (Swagger):** http://localhost:8080/swagger-ui.html

## 3. Структура на проекта

```
library-system/
├── library-domain/          Domain: обекти и бизнес правила (чиста Java)
├── library-application/     Application: use cases, портове, DTO-та, мапъри
├── library-infrastructure/  Infrastructure: JPA, SQL Server, Flyway, одит, BCrypt, AI модел
│   └── src/main/resources/
│       ├── db/migration/    SQL скриптове (таблици, изгледи, процедури)
│       └── ai/training.csv  обучаващи данни за AI модела
├── library-api/             API: REST контролери, сигурност, Swagger, уеб интерфейс, main()
│   └── src/main/resources/
│       ├── application.properties
│       ├── log4j2-spring.xml
│       └── static/          index.html, app.js, style.css
├── database/                еднократен скрипт за създаване на базите
└── docs/                    архитектура, база данни, AI, тестове
```

## 4. База данни и миграции

Схемата се поддържа от **Flyway**, аналог на EF Migrations / SSDT Publish:

| Файл | Какво прави |
|---|---|
| `V1__create_tables.sql` | таблици, ключове, ограничения, индекси |
| `R__vw_reader_rating.sql` | изглед – рейтинг на читателите |
| `R__vw_inventory_summary.sql` | изглед – обобщение на фонда |
| `R__sp_overdue_loans.sql` | процедура – просрочени книги |
| `R__sp_archive_candidates.sql` | процедура – стари издания за архив |

* `V<номер>__` се изпълнява **веднъж**. Промяна на схемата = **нов файл** (`V2__...`). Вече изпълнен файл не се редактира.
* `R__` се изпълнява наново при всяка промяна на файла (`CREATE OR ALTER`).
* Изпълнението става автоматично при стартиране. Историята е в таблица `flyway_schema_history`.
* Hibernate е с `ddl-auto=validate`: само проверява, че entity класовете съответстват на таблиците.

Подробно описание на таблиците: [docs/DATABASE.md](docs/DATABASE.md).

## 5. Тестове

```powershell
.\mvnw.cmd test
```

| Вид | Модул | Брой |
|---|---|---|
| Unit тестове на бизнес правилата | library-domain | 25 |
| Функционални тестове на use case-ите (in-memory портове) | library-application | 19 |
| Тестове на AI модела | library-infrastructure | 7 |
| Интеграционни тестове (HTTP + Security + SQL Server) | library-api | 15 |

Интеграционните тестове ползват базата `LibraryDb_Test` и я изчистват преди всеки тест.
Резултати: [docs/TESTS.md](docs/TESTS.md).

## 6. Логове

Log4j2 (`log4j2-spring.xml`) пише в:
* `logs/library.log` – общ лог (нов файл всеки ден или при 10 MB);
* `logs/audit.log` – одит: кой какво е направил. Същото се записва и в таблица `audit_events`.

## 7. AI функционалност

Препоръки за книги чрез **Multinomial Naive Bayes** класификатор на жанрове, обучаван в приложението.
Описание на подхода, данните и резултатите: [docs/AI.md](docs/AI.md).
