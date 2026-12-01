package bg.tuvarna.library.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import bg.tuvarna.library.api.security.LibraryUser;
import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.catalog.CreateBookRequest;
import bg.tuvarna.library.application.service.AccountService;
import bg.tuvarna.library.application.service.CatalogService;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.account.Role;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Основа за интеграционните тестове: цялото Spring приложение + истинския PostgreSQL
 * (база LibraryDb_Test). HTTP заявките минават през MockMvc, Spring Security и всички слоеве.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected AccountService accountService;

    @Autowired
    protected CatalogService catalogService;

    protected Account admin;
    protected Account operator;
    protected Account reader;

    /** Чиста база преди всеки тест: изтриване в реда на външните ключове. */
    @BeforeEach
    void resetDatabase() {
        for (String table : new String[] {"notifications", "audit_events", "loans", "registrations", "copies", "books",
            "accounts"}) {
            jdbc.execute("DELETE FROM public." + table);
        }
        accountService.ensureInitialAdmin("admin@library.bg", "Администратор", "Admin12345!");
        admin = accountService.register("Администратор 2", "admin2@library.bg", "Admin12345!", Role.ADMIN, "test");
        operator = accountService.register("Оператор Тест", "op@library.bg", "Operator123!", Role.OPERATOR, "test");
        reader = accountService.register("Читател Тест", "reader@library.bg", "Reader12345!", Role.READER, "test");
    }

    protected static RequestPostProcessor as(Account account) {
        return user(new LibraryUser(account.getId(), account.getEmail(), account.getPasswordHash(), account.getRole(),
            account.isActive()));
    }

    protected static Actor actor(Account account) {
        return new Actor(account.getId(), account.getEmail(), account.getRole());
    }

    protected Long addBook(String inventoryNumber, String title, String genre, int year) {
        return catalogService.addBook(actor(operator),
            new CreateBookRequest(inventoryNumber, title, "Автор", genre, year, "Описание на " + title)).id();
    }

    protected Long copyId(String inventoryNumber) {
        return jdbc.queryForObject("SELECT id FROM public.copies WHERE inventory_number = ?", Long.class, inventoryNumber);
    }
}
