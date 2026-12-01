package bg.tuvarna.library.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import bg.tuvarna.library.application.dto.lending.BorrowRequest;
import bg.tuvarna.library.application.port.LoanRepository;
import bg.tuvarna.library.application.service.LendingService;
import bg.tuvarna.library.application.service.NotificationService;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.account.Role;
import bg.tuvarna.library.domain.common.DomainException;
import bg.tuvarna.library.domain.lending.Loan;
import bg.tuvarna.library.domain.lending.LoanMode;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;

/** Интеграционни тестове на основните сценарии срещу PostgreSQL. */
class LibraryFlowIntegrationTest extends IntegrationTestBase {

    @Autowired
    private LendingService lendingService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private LoanRepository loanRepository;

    @Test
    void operatorAddsBookLendsAndReceivesItBack() throws Exception {
        mvc.perform(post("/api/books").with(as(operator)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"inventoryNumber":"inv-100","title":"Под игото","author":"Иван Вазов",
                     "genre":"Българска класика","publicationYear":2012,"description":"Роман"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.copies[0].inventoryNumber").value("INV-100"))
            .andExpect(jsonPath("$.availableCopies").value(1));

        String loanJson = mvc.perform(post("/api/loans").with(as(operator)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"inventoryNumber\":\"INV-100\",\"readerId\":" + reader.getId() + ",\"mode\":\"HOME\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.bookTitle").value("Под игото"))
            .andExpect(jsonPath("$.readerName").value("Читател Тест"))
            .andReturn().getResponse().getContentAsString();
        Integer loanId = JsonPath.read(loanJson, "$.id");

        mvc.perform(post("/api/loans").with(as(operator)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"inventoryNumber\":\"INV-100\",\"readerId\":" + reader.getId() + ",\"mode\":\"READING_ROOM\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Екземплярът вече е зает."));

        mvc.perform(get("/api/reports/inventory").with(as(operator)))
            .andExpect(jsonPath("$.onLoan").value(1))
            .andExpect(jsonPath("$.available").value(0));

        mvc.perform(post("/api/loans/" + loanId + "/return").with(as(operator)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"condition\":\"DAMAGED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.returnCondition").value("DAMAGED"));

        mvc.perform(post("/api/copies/" + copyId("INV-100") + "/discard").with(as(operator)).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.state").value("DISCARDED"));
    }

    @Test
    void validationErrorsAreReturnedPerField() throws Exception {
        mvc.perform(post("/api/books").with(as(operator)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"\",\"inventoryNumber\":\"INV-1\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.title").value("е задължително"))
            .andExpect(jsonPath("$.errors.publicationYear").exists());
    }

    @Test
    void publicApplicationIsApprovedIntoReaderAccount() throws Exception {
        String json = mvc.perform(post("/api/public/registrations").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Елена Стоянова\",\"email\":\"elena@mail.bg\",\"message\":\"Здравейте\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(json, "$.id");

        mvc.perform(get("/api/notifications").with(as(operator)))
            .andExpect(jsonPath("$[0].type").value("NEW_REGISTRATION"));

        mvc.perform(post("/api/registrations/" + id + "/approve").with(as(operator)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"initialPassword\":\"Elena2026start\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.reviewerName").value("Оператор Тест"));

        mvc.perform(post("/api/auth/login").with(csrf())
                .param("email", "elena@mail.bg").param("password", "Elena2026start"))
            .andExpect(status().isNoContent());
    }

    @Test
    void readerSeesOnlyOwnLoans() throws Exception {
        Account other = accountService.register("Друг Читател", "other@library.bg", "Reader12345!", Role.READER, "test");
        addBook("INV-1", "Книга 1", "Роман", 2020);
        addBook("INV-2", "Книга 2", "Роман", 2020);
        lendingService.borrow(actor(operator), new BorrowRequest("INV-1", reader.getId(), LoanMode.HOME));
        lendingService.borrow(actor(operator), new BorrowRequest("INV-2", other.getId(), LoanMode.HOME));

        mvc.perform(get("/api/loans").with(as(reader)))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].bookTitle").value("Книга 1"));
        mvc.perform(get("/api/accounts/" + other.getId()).with(as(reader))).andExpect(status().isForbidden());
        mvc.perform(get("/api/loans").with(as(operator))).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void sqlViewsAndProceduresDriveReportsAndNotifications() throws Exception {
        addBook("INV-OLD", "Стара книга", "Роман", 1990);
        addBook("INV-NEW", "Нова книга", "Роман", 2024);
        // Просрочено заемане: взето преди 30 дни, срок преди 16 дни
        LocalDate today = LocalDate.now();
        loanRepository.save(Loan.restore(null, copyId("INV-NEW"), reader.getId(), operator.getId(), LoanMode.HOME,
            today.minusDays(30), today.minusDays(16), null, null));

        mvc.perform(get("/api/reports/overdue").with(as(operator)))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].daysOverdue").value(16))
            .andExpect(jsonPath("$[0].readerName").value("Читател Тест"));
        mvc.perform(get("/api/reports/archive-candidates").with(as(operator)))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].inventoryNumber").value("INV-OLD"));
        mvc.perform(get("/api/reports/reader-ratings").with(as(operator)))
            .andExpect(jsonPath("$[?(@.email == 'reader@library.bg')].score").value(80))
            .andExpect(jsonPath("$[?(@.email == 'reader@library.bg')].lateLoans").value(1));

        var first = notificationService.scanForEvents();
        var second = notificationService.scanForEvents();
        // просрочие: читател + 3 служители; архив: 3 служители
        assertThat(first.overdueNotifications()).isEqualTo(4);
        assertThat(first.archiveNotifications()).isEqualTo(3);
        assertThat(second.overdueNotifications() + second.archiveNotifications()).isZero();

        mvc.perform(get("/api/notifications").with(as(reader)))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].type").value("OVERDUE_LOAN"));
        mvc.perform(post("/api/loans").with(as(operator)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"inventoryNumber\":\"INV-OLD\",\"readerId\":" + reader.getId() + ",\"mode\":\"HOME\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Читателят има просрочени книги – разрешена е само читалня."));
    }

    @Test
    void concurrentBorrowOfTheSameCopyHasExactlyOneWinner() throws Exception {
        addBook("INV-HOT", "Търсена книга", "Роман", 2020);
        List<Account> readers = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            readers.add(accountService.register("Читател " + i, "r" + i + "@library.bg", "Reader12345!", Role.READER, "test"));
        }

        ExecutorService pool = Executors.newFixedThreadPool(readers.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (Account r : readers) {
            Callable<Boolean> attempt = () -> {
                start.await();
                try {
                    lendingService.borrow(actor(operator), new BorrowRequest("INV-HOT", r.getId(), LoanMode.READING_ROOM));
                    return true;
                } catch (DomainException | DataIntegrityViolationException
                         | org.springframework.dao.ConcurrencyFailureException e) {
                    return false;
                }
            };
            results.add(pool.submit(attempt));
        }
        start.countDown();
        int winners = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                winners++;
            }
        }
        pool.shutdown();

        assertThat(winners).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM public.loans WHERE returned_at IS NULL", Integer.class))
            .isEqualTo(1);
    }

    @Test
    void databaseRejectsSecondActiveLoanEvenWithoutApplicationChecks() {
        addBook("INV-DB", "Книга", "Роман", 2020);
        Long copy = copyId("INV-DB");
        LocalDate today = LocalDate.now();
        loanRepository.save(Loan.restore(null, copy, reader.getId(), operator.getId(), LoanMode.HOME, today,
            today.plusDays(14), null, null));

        // Филтрираният уникален индекс UX_loans_active_copy спира втория активен заем.
        assertThatThrownBy(() -> loanRepository.save(Loan.restore(null, copy, reader.getId(), operator.getId(),
            LoanMode.HOME, today, today.plusDays(14), null, null)))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void everyActionIsAudited() throws Exception {
        addBook("INV-A", "Одит", "Роман", 2020);

        mvc.perform(get("/api/reports/audit").with(as(operator)))
            .andExpect(jsonPath("$[0].action").value("ADD_BOOK"))
            .andExpect(jsonPath("$[0].actor").value("op@library.bg"));
    }

    @Test
    void recommendationsUseTheTrainedModel() throws Exception {
        catalogService.addBook(actor(operator), new bg.tuvarna.library.application.dto.catalog.CreateBookRequest(
            "INV-F", "Хобитът", "Толкин", "Фентъзи", 2014, "Магьосник, джуджета и дракон"));
        catalogService.addBook(actor(operator), new bg.tuvarna.library.application.dto.catalog.CreateBookRequest(
            "INV-S", "Дюн", "Хърбърт", "Научна фантастика", 2021, "Пустинна планета и космическа империя"));

        mvc.perform(get("/api/recommendations").param("query", "дракони и магия").with(as(reader)))
            .andExpect(jsonPath("$.basedOn").value("QUERY"))
            .andExpect(jsonPath("$.predictedGenre").value("Фентъзи"))
            .andExpect(jsonPath("$.items[0].title").value("Хобитът"))
            .andExpect(jsonPath("$.items", hasSize(1)));
        mvc.perform(get("/api/recommendations/model").with(as(reader)))
            .andExpect(jsonPath("$.accuracy").isNumber())
            .andExpect(jsonPath("$.genres", hasSize(10)));
    }
}
