package bg.tuvarna.library.api.config;

import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.application.port.AuditLog;
import bg.tuvarna.library.application.port.BookRepository;
import bg.tuvarna.library.application.port.CopyRepository;
import bg.tuvarna.library.application.port.GenreClassifier;
import bg.tuvarna.library.application.port.LoanRepository;
import bg.tuvarna.library.application.port.NotificationRepository;
import bg.tuvarna.library.application.port.PasswordHasher;
import bg.tuvarna.library.application.port.RegistrationRepository;
import bg.tuvarna.library.application.port.ReportQueries;
import bg.tuvarna.library.application.service.AccountService;
import bg.tuvarna.library.application.service.CatalogService;
import bg.tuvarna.library.application.service.LendingService;
import bg.tuvarna.library.application.service.LoanViews;
import bg.tuvarna.library.application.service.NotificationService;
import bg.tuvarna.library.application.service.RecommendationService;
import bg.tuvarna.library.application.service.RegistrationService;
import bg.tuvarna.library.application.service.ReportService;
import bg.tuvarna.library.domain.lending.LendingPolicy;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Dependency Injection: регистриране на use case услугите от application слоя
 * (аналог на builder.Services.AddScoped&lt;...&gt;() в .NET).
 *
 * <p>Spring подава реализациите на портовете (JPA адаптерите от infrastructure)
 * като параметри на методите. Транзакциите се добавят автоматично заради
 * {@code @jakarta.transaction.Transactional} върху услугите.</p>
 */
@Configuration
public class ApplicationConfig {

    @Bean
    public LendingPolicy lendingPolicy(
        @Value("${library.lending.home-loan-days:14}") int homeLoanDays,
        @Value("${library.lending.max-home-loans:5}") int maxHomeLoans,
        @Value("${library.lending.archive-after-years:20}") int archiveAfterYears) {
        return new LendingPolicy(homeLoanDays, maxHomeLoans, archiveAfterYears);
    }

    @Bean
    public LoanViews loanViews(CopyRepository copies, BookRepository books, AccountRepository accounts, Clock clock) {
        return new LoanViews(copies, books, accounts, clock);
    }

    @Bean
    public AccountService accountService(AccountRepository accounts, LoanRepository loans, PasswordHasher hasher,
                                         LoanViews loanViews, AuditLog audit, Clock clock) {
        return new AccountService(accounts, loans, hasher, loanViews, audit, clock);
    }

    @Bean
    public CatalogService catalogService(BookRepository books, CopyRepository copies, LoanRepository loans,
                                         AuditLog audit, Clock clock) {
        return new CatalogService(books, copies, loans, audit, clock);
    }

    @Bean
    public LendingService lendingService(CopyRepository copies, AccountRepository accounts, LoanRepository loans,
                                         LoanViews loanViews, LendingPolicy policy, AuditLog audit, Clock clock) {
        return new LendingService(copies, accounts, loans, loanViews, policy, audit, clock);
    }

    @Bean
    public NotificationService notificationService(NotificationRepository notifications, AccountRepository accounts,
                                                   ReportQueries reports, LendingPolicy policy, Clock clock) {
        return new NotificationService(notifications, accounts, reports, policy, clock);
    }

    @Bean
    public RegistrationService registrationService(RegistrationRepository registrations, AccountRepository accounts,
                                                   AccountService accountService,
                                                   NotificationService notificationService, AuditLog audit,
                                                   Clock clock) {
        return new RegistrationService(registrations, accounts, accountService, notificationService, audit, clock);
    }

    @Bean
    public ReportService reportService(ReportQueries reports, AuditLog audit, LendingPolicy policy, Clock clock) {
        return new ReportService(reports, audit, policy, clock);
    }

    @Bean
    public RecommendationService recommendationService(GenreClassifier classifier, BookRepository books,
                                                       CopyRepository copies, LoanRepository loans, AuditLog audit) {
        return new RecommendationService(classifier, books, copies, loans, audit);
    }
}
