package bg.tuvarna.library.domain.lending;

import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.domain.catalog.CopyCondition;
import bg.tuvarna.library.domain.catalog.CopyState;
import bg.tuvarna.library.domain.common.DomainException;
import bg.tuvarna.library.domain.common.Guard;
import java.time.LocalDate;

/** Заемане на екземпляр от читател. */
public class Loan {

    private Long id;
    private final Long copyId;
    private final Long readerId;
    private final Long operatorId;
    private final LoanMode mode;
    private final LocalDate borrowedAt;
    private final LocalDate dueDate;
    private LocalDate returnedAt;
    private CopyCondition returnCondition;

    private Loan(Long id, Long copyId, Long readerId, Long operatorId, LoanMode mode, LocalDate borrowedAt,
                 LocalDate dueDate, LocalDate returnedAt, CopyCondition returnCondition) {
        this.id = id;
        this.copyId = copyId;
        this.readerId = readerId;
        this.operatorId = operatorId;
        this.mode = mode;
        this.borrowedAt = borrowedAt;
        this.dueDate = dueDate;
        this.returnedAt = returnedAt;
        this.returnCondition = returnCondition;
    }

    /**
     * Отдаване на книга. Тук са събрани всички правила за заемане:
     * <ul>
     *     <li>отдава само активен служител на активен читател;</li>
     *     <li>бракуван или повреден екземпляр не се отдава;</li>
     *     <li>зает екземпляр не може да се отдаде отново;</li>
     *     <li>архивиран екземпляр – само в читалня;</li>
     *     <li>читател с просрочени книги – само в читалня;</li>
     *     <li>ограничен брой книги, изнесени едновременно.</li>
     * </ul>
     * В читалнята книгата се връща в същия ден.
     */
    public static Loan open(Copy copy, boolean copyOnLoan, Account reader, ReaderStanding standing,
                            Account operator, LoanMode mode, LendingPolicy policy, LocalDate today) {
        Guard.requireNotNull(mode, "Начин на заемане");
        if (!operator.isStaff() || !operator.isActive()) {
            throw new DomainException("Книги се отдават само от служител.");
        }
        reader.requireActiveReader();
        if (!copy.isLendable()) {
            throw new DomainException("Екземплярът е бракуван или повреден и не може да бъде даден.");
        }
        if (copyOnLoan) {
            throw new DomainException("Екземплярът вече е зает.");
        }
        if (mode == LoanMode.HOME) {
            if (copy.getState() == CopyState.ARCHIVED) {
                throw new DomainException("Архивираните книги се ползват само в читалня.");
            }
            if (standing.hasOverdueLoans()) {
                throw new DomainException("Читателят има просрочени книги – разрешена е само читалня.");
            }
            if (standing.activeHomeLoans() >= policy.maxActiveHomeLoans()) {
                throw new DomainException(
                    "Читателят вече има " + policy.maxActiveHomeLoans() + " изнесени книги.");
            }
        }
        LocalDate due = mode == LoanMode.HOME ? today.plusDays(policy.homeLoanDays()) : today;
        return new Loan(null, copy.getId(), reader.getId(), operator.getId(), mode, today, due, null, null);
    }

    public static Loan restore(Long id, Long copyId, Long readerId, Long operatorId, LoanMode mode,
                               LocalDate borrowedAt, LocalDate dueDate, LocalDate returnedAt,
                               CopyCondition returnCondition) {
        return new Loan(id, copyId, readerId, operatorId, mode, borrowedAt, dueDate, returnedAt, returnCondition);
    }

    /** Връщане на книгата с отбелязване на състоянието на екземпляра. */
    public void returnBook(Copy copy, CopyCondition condition, LocalDate today) {
        if (returnedAt != null) {
            throw new DomainException("Книгата вече е върната.");
        }
        if (!copy.getId().equals(copyId)) {
            throw new DomainException("Екземплярът не съответства на заемането.");
        }
        copy.updateCondition(condition);
        this.returnedAt = today;
        this.returnCondition = condition;
    }

    public boolean isActive() {
        return returnedAt == null;
    }

    public boolean isOverdue(LocalDate today) {
        return returnedAt == null && dueDate.isBefore(today);
    }

    /** Върната след срока или все още невърната след срока. */
    public boolean isLate(LocalDate today) {
        LocalDate end = returnedAt == null ? today : returnedAt;
        return end.isAfter(dueDate);
    }

    public void assignId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public Long getCopyId() {
        return copyId;
    }

    public Long getReaderId() {
        return readerId;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public LoanMode getMode() {
        return mode;
    }

    public LocalDate getBorrowedAt() {
        return borrowedAt;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnedAt() {
        return returnedAt;
    }

    public CopyCondition getReturnCondition() {
        return returnCondition;
    }
}
