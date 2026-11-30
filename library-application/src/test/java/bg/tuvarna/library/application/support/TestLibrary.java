package bg.tuvarna.library.application.support;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.catalog.CreateBookRequest;
import bg.tuvarna.library.application.service.AccountService;
import bg.tuvarna.library.application.service.CatalogService;
import bg.tuvarna.library.application.service.LendingService;
import bg.tuvarna.library.application.service.LoanViews;
import bg.tuvarna.library.application.service.NotificationService;
import bg.tuvarna.library.application.service.RecommendationService;
import bg.tuvarna.library.application.service.RegistrationService;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.lending.LendingPolicy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

/** Сглобява use case-ите върху in-memory портове – „мини composition root“ за тестовете. */
public class TestLibrary {

    public static final ZoneId ZONE = ZoneId.of("Europe/Sofia");

    public final Fakes.Accounts accounts = new Fakes.Accounts();
    public final Fakes.Books books = new Fakes.Books();
    public final Fakes.Copies copies = new Fakes.Copies();
    public final Fakes.Loans loans = new Fakes.Loans();
    public final Fakes.Registrations registrations = new Fakes.Registrations();
    public final Fakes.Notifications notifications = new Fakes.Notifications();
    public final Fakes.Audit audit = new Fakes.Audit();
    public final Fakes.Reports reports = new Fakes.Reports(accounts, books, copies, loans);
    public final LendingPolicy policy = LendingPolicy.defaults();

    public Clock clock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZONE);

    public final AccountService accountService;
    public final CatalogService catalogService;
    public final LendingService lendingService;
    public final NotificationService notificationService;
    public final RegistrationService registrationService;
    public final RecommendationService recommendationService;

    public final Actor admin;
    public final Actor operator;

    public TestLibrary() {
        // Clock-ът се чете при всяко извикване, затова услугите получават делегиращ clock.
        Clock shiftable = new Clock() {
            public ZoneId getZone() { return clock.getZone(); }
            public Clock withZone(ZoneId zone) { return clock.withZone(zone); }
            public Instant instant() { return clock.instant(); }
        };
        LoanViews views = new LoanViews(copies, books, accounts, shiftable);
        accountService = new AccountService(accounts, loans, new Fakes.Hasher(), views, audit, shiftable);
        catalogService = new CatalogService(books, copies, loans, audit, shiftable);
        lendingService = new LendingService(copies, accounts, loans, views, policy, audit, shiftable);
        notificationService = new NotificationService(notifications, accounts, reports, policy, shiftable);
        registrationService = new RegistrationService(registrations, accounts, accountService, notificationService,
            audit, shiftable);
        recommendationService = new RecommendationService(
            new Fakes.KeywordClassifier(Map.of("магия", "Фентъзи", "космос", "Научна фантастика", "любов", "Роман")),
            books, copies, loans, audit);

        accountService.ensureInitialAdmin("admin@lib.bg", "Админ", "Admin12345!");
        admin = actor(accounts.findByEmail("admin@lib.bg").orElseThrow());
        accountService.createOperator(admin,
            new bg.tuvarna.library.application.dto.account.CreateAccountRequest("Оператор", "op@lib.bg", "Operator123!"));
        operator = actor(accounts.findByEmail("op@lib.bg").orElseThrow());
    }

    public static Actor actor(Account account) {
        return new Actor(account.getId(), account.getEmail(), account.getRole());
    }

    public Actor newReader(String name, String email) {
        accountService.createReader(operator,
            new bg.tuvarna.library.application.dto.account.CreateAccountRequest(name, email, "Reader12345!"));
        return actor(accounts.findByEmail(email).orElseThrow());
    }

    public Long newBook(String inventoryNumber, String title, String genre, int year, String description) {
        return catalogService.addBook(operator,
            new CreateBookRequest(inventoryNumber, title, "Автор", genre, year, description)).id();
    }

    public void advanceDays(long days) {
        clock = Clock.offset(clock, java.time.Duration.ofDays(days));
    }
}
