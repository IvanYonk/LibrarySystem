package bg.tuvarna.library.application.service;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.common.NotFoundException;
import bg.tuvarna.library.application.dto.catalog.ConditionRequest;
import bg.tuvarna.library.application.dto.lending.BorrowRequest;
import bg.tuvarna.library.application.dto.lending.LoanDto;
import bg.tuvarna.library.application.dto.lending.LoanFilter;
import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.application.port.AuditLog;
import bg.tuvarna.library.application.port.CopyRepository;
import bg.tuvarna.library.application.port.LoanRepository;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.domain.lending.LendingPolicy;
import bg.tuvarna.library.domain.lending.Loan;
import bg.tuvarna.library.domain.lending.ReaderStanding;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Use cases за отдаване и връщане на книги. */
@Transactional
public class LendingService {

    private final CopyRepository copies;
    private final AccountRepository accounts;
    private final LoanRepository loans;
    private final LoanViews loanViews;
    private final LendingPolicy policy;
    private final AuditLog audit;
    private final Clock clock;

    public LendingService(CopyRepository copies, AccountRepository accounts, LoanRepository loans,
                          LoanViews loanViews, LendingPolicy policy, AuditLog audit, Clock clock) {
        this.copies = copies;
        this.accounts = accounts;
        this.loans = loans;
        this.loanViews = loanViews;
        this.policy = policy;
        this.audit = audit;
        this.clock = clock;
    }

    /**
     * Отдаване на книга. Екземплярът и читателят се заключват в базата до края на транзакцията,
     * така че двама оператори не могат едновременно да дадат един и същ екземпляр.
     */
    public LoanDto borrow(Actor actor, BorrowRequest request) {
        actor.requireStaff();
        LocalDate today = LocalDate.now(clock);
        Account operator = accounts.findById(actor.id()).orElseThrow(NotFoundException.of("Служителят"));
        Copy copy = copies.findByInventoryNumberForUpdate(request.inventoryNumber().trim().toUpperCase(Locale.ROOT))
            .orElseThrow(NotFoundException.of("Екземпляр с този инвентарен номер"));
        Account reader = accounts.findByIdForUpdate(request.readerId()).orElseThrow(NotFoundException.of("Читателят"));
        ReaderStanding standing = new ReaderStanding(
            loans.hasOverdueLoans(reader.getId(), today),
            loans.countActiveHomeLoans(reader.getId())
        );

        Loan loan = Loan.open(copy, loans.existsActiveForCopy(copy.getId()), reader, standing, operator,
            request.mode(), policy, today);
        loan = loans.save(loan);
        audit.record(actor.email(), "BORROW_" + request.mode(),
            copy.getInventoryNumber() + " -> " + reader.getEmail());
        return loanViews.toDto(loan);
    }

    /** Връщане на книга с отбелязване на състоянието ѝ. */
    public LoanDto returnBook(Actor actor, Long loanId, ConditionRequest request) {
        actor.requireStaff();
        Loan loan = loans.findByIdForUpdate(loanId).orElseThrow(NotFoundException.of("Заемането"));
        Copy copy = copies.findByIdForUpdate(loan.getCopyId()).orElseThrow(NotFoundException.of("Екземплярът"));
        loan.returnBook(copy, request.condition(), LocalDate.now(clock));
        copies.save(copy);
        loans.save(loan);
        audit.record(actor.email(), "RETURN", copy.getInventoryNumber() + " (" + request.condition() + ")");
        return loanViews.toDto(loan);
    }

    /** Справка за заемания. Читателят вижда само своите. */
    public List<LoanDto> search(Actor actor, LoanFilter filter) {
        LoanFilter effective = filter == null ? LoanFilter.all() : filter;
        if (!actor.isStaff()) {
            effective = effective.forReader(actor.id());
        }
        return loanViews.toDtos(loans.search(effective, LocalDate.now(clock)));
    }
}
