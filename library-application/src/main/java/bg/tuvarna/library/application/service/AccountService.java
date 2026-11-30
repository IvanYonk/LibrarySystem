package bg.tuvarna.library.application.service;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.common.ForbiddenException;
import bg.tuvarna.library.application.common.NotFoundException;
import bg.tuvarna.library.application.dto.account.AccountDetailsDto;
import bg.tuvarna.library.application.dto.account.AccountDto;
import bg.tuvarna.library.application.dto.account.AccountFilter;
import bg.tuvarna.library.application.dto.account.CreateAccountRequest;
import bg.tuvarna.library.application.dto.lending.LoanDto;
import bg.tuvarna.library.application.mapper.AccountMapper;
import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.application.port.AuditLog;
import bg.tuvarna.library.application.port.LoanRepository;
import bg.tuvarna.library.application.port.PasswordHasher;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.account.PasswordPolicy;
import bg.tuvarna.library.domain.account.Role;
import bg.tuvarna.library.domain.common.DomainException;
import bg.tuvarna.library.domain.common.Guard;
import bg.tuvarna.library.domain.lending.Loan;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Use cases за потребителите: създаване на оператори и читатели, отписване, справки. */
@Transactional
public class AccountService {

    private final AccountRepository accounts;
    private final LoanRepository loans;
    private final PasswordHasher passwordHasher;
    private final LoanViews loanViews;
    private final AuditLog audit;
    private final Clock clock;

    public AccountService(AccountRepository accounts, LoanRepository loans, PasswordHasher passwordHasher,
                          LoanViews loanViews, AuditLog audit, Clock clock) {
        this.accounts = accounts;
        this.loans = loans;
        this.passwordHasher = passwordHasher;
        this.loanViews = loanViews;
        this.audit = audit;
        this.clock = clock;
    }

    /** Администраторът създава оператор. */
    public AccountDto createOperator(Actor actor, CreateAccountRequest request) {
        actor.requireAdmin();
        return AccountMapper.toDto(register(request.fullName(), request.email(), request.password(),
            Role.OPERATOR, actor.email()));
    }

    /** Операторът създава читател. */
    public AccountDto createReader(Actor actor, CreateAccountRequest request) {
        actor.requireStaff();
        return AccountMapper.toDto(register(request.fullName(), request.email(), request.password(),
            Role.READER, actor.email()));
    }

    /** Операторът отписва читател (само ако няма невърнати книги). */
    public AccountDto deactivateReader(Actor actor, Long readerId) {
        actor.requireStaff();
        Account reader = accounts.findByIdForUpdate(readerId).orElseThrow(NotFoundException.of("Читателят"));
        reader.deactivate(loans.hasActiveLoans(readerId));
        accounts.save(reader);
        audit.record(actor.email(), "DEACTIVATE_READER", reader.getEmail());
        return AccountMapper.toDto(reader);
    }

    public List<AccountDto> search(Actor actor, AccountFilter filter) {
        actor.requireStaff();
        return accounts.search(filter == null ? AccountFilter.all() : filter).stream()
            .map(AccountMapper::toDto)
            .toList();
    }

    /** Справка за потребител: данни, дата на одобрение, списък с книги. Читателят вижда само себе си. */
    public AccountDetailsDto details(Actor actor, Long accountId) {
        if (!actor.isStaff() && !accountId.equals(actor.id())) {
            throw new ForbiddenException("Можете да преглеждате само собствения си профил.");
        }
        Account account = accounts.findById(accountId).orElseThrow(NotFoundException.of("Профилът"));
        List<Loan> history = loans.findByReader(accountId).stream()
            .sorted(Comparator.comparing(Loan::getBorrowedAt).reversed())
            .toList();
        List<LoanDto> loanDtos = loanViews.toDtos(history);
        LocalDate today = LocalDate.now(clock);
        long active = history.stream().filter(Loan::isActive).count();
        long late = history.stream().filter(l -> l.isLate(today)).count();
        return new AccountDetailsDto(AccountMapper.toDto(account), loanDtos, active, late);
    }

    public AccountDto me(Actor actor) {
        return accounts.findById(actor.id()).map(AccountMapper::toDto).orElseThrow(NotFoundException.of("Профилът"));
    }

    /**
     * Създава първия администратор, ако в базата още няма потребители.
     *
     * @return true, ако е създаден
     */
    public boolean ensureInitialAdmin(String email, String fullName, String rawPassword) {
        if (accounts.count() > 0) {
            return false;
        }
        register(fullName, email, rawPassword, Role.ADMIN, "system");
        return true;
    }

    /** Общ път за създаване на профил – ползва се и при одобрение на заявление. */
    public Account register(String fullName, String email, String rawPassword, Role role, String actorEmail) {
        PasswordPolicy.validate(rawPassword);
        String normalizedEmail = Guard.requireEmail(email);
        if (accounts.existsByEmail(normalizedEmail)) {
            throw new DomainException("Вече има профил с този имейл.");
        }
        Account account = accounts.save(Account.create(normalizedEmail, passwordHasher.hash(rawPassword), fullName,
            role, LocalDate.now(clock)));
        audit.record(actorEmail, "CREATE_" + role, account.getEmail());
        return account;
    }
}
