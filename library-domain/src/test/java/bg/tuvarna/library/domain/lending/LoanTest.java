package bg.tuvarna.library.domain.lending;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.account.Role;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.domain.catalog.CopyCondition;
import bg.tuvarna.library.domain.catalog.CopyState;
import bg.tuvarna.library.domain.common.DomainException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class LoanTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);
    private static final LendingPolicy POLICY = LendingPolicy.defaults();
    private static final ReaderStanding CLEAN = new ReaderStanding(false, 0);

    private final Account operator = Account.restore(1L, "op@lib.bg", "h", "Оператор", Role.OPERATOR, true, TODAY);
    private final Account reader = Account.restore(2L, "r@lib.bg", "h", "Читател", Role.READER, true, TODAY);

    private static Copy copy(CopyState state, CopyCondition condition) {
        return Copy.restore(10L, 5L, "INV-001", state, condition);
    }

    @Test
    void homeLoanHasFourteenDayDeadline() {
        Loan loan = Loan.open(copy(CopyState.AVAILABLE, CopyCondition.GOOD), false, reader, CLEAN, operator,
            LoanMode.HOME, POLICY, TODAY);

        assertThat(loan.getDueDate()).isEqualTo(TODAY.plusDays(14));
        assertThat(loan.isActive()).isTrue();
        assertThat(loan.getReaderId()).isEqualTo(2L);
    }

    @Test
    void readingRoomLoanIsDueTheSameDay() {
        Loan loan = Loan.open(copy(CopyState.AVAILABLE, CopyCondition.GOOD), false, reader, CLEAN, operator,
            LoanMode.READING_ROOM, POLICY, TODAY);

        assertThat(loan.getDueDate()).isEqualTo(TODAY);
    }

    @Test
    void archivedCopyIsOnlyForReadingRoom() {
        Copy archived = copy(CopyState.ARCHIVED, CopyCondition.GOOD);

        assertThatThrownBy(() -> Loan.open(archived, false, reader, CLEAN, operator, LoanMode.HOME, POLICY, TODAY))
            .isInstanceOf(DomainException.class)
            .hasMessageContaining("читалня");
        assertThat(Loan.open(archived, false, reader, CLEAN, operator, LoanMode.READING_ROOM, POLICY, TODAY))
            .isNotNull();
    }

    @Test
    void readerWithOverdueBooksIsLimitedToReadingRoom() {
        ReaderStanding overdue = new ReaderStanding(true, 1);
        Copy available = copy(CopyState.AVAILABLE, CopyCondition.GOOD);

        assertThatThrownBy(() -> Loan.open(available, false, reader, overdue, operator, LoanMode.HOME, POLICY, TODAY))
            .isInstanceOf(DomainException.class)
            .hasMessageContaining("просрочени");
        assertThat(Loan.open(available, false, reader, overdue, operator, LoanMode.READING_ROOM, POLICY, TODAY))
            .isNotNull();
    }

    @Test
    void copyOnLoanCannotBeLentAgain() {
        assertThatThrownBy(() -> Loan.open(copy(CopyState.AVAILABLE, CopyCondition.GOOD), true, reader, CLEAN,
            operator, LoanMode.READING_ROOM, POLICY, TODAY))
            .hasMessageContaining("зает");
    }

    @Test
    void damagedOrDiscardedCopyCannotBeLent() {
        assertThatThrownBy(() -> Loan.open(copy(CopyState.AVAILABLE, CopyCondition.DAMAGED), false, reader, CLEAN,
            operator, LoanMode.READING_ROOM, POLICY, TODAY))
            .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Loan.open(copy(CopyState.DISCARDED, CopyCondition.DAMAGED), false, reader, CLEAN,
            operator, LoanMode.READING_ROOM, POLICY, TODAY))
            .isInstanceOf(DomainException.class);
    }

    @Test
    void homeLoanLimitIsEnforced() {
        ReaderStanding full = new ReaderStanding(false, POLICY.maxActiveHomeLoans());

        assertThatThrownBy(() -> Loan.open(copy(CopyState.AVAILABLE, CopyCondition.GOOD), false, reader, full,
            operator, LoanMode.HOME, POLICY, TODAY))
            .hasMessageContaining("изнесени");
    }

    @Test
    void onlyActiveStaffLendToActiveReaders() {
        Account inactiveReader = Account.restore(3L, "x@lib.bg", "h", "X", Role.READER, false, TODAY);
        Copy available = copy(CopyState.AVAILABLE, CopyCondition.GOOD);

        assertThatThrownBy(() -> Loan.open(available, false, inactiveReader, CLEAN, operator, LoanMode.HOME, POLICY,
            TODAY)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Loan.open(available, false, reader, CLEAN, reader, LoanMode.HOME, POLICY, TODAY))
            .hasMessageContaining("служител");
    }

    @Test
    void returnUpdatesCopyConditionAndCannotBeRepeated() {
        Copy available = copy(CopyState.AVAILABLE, CopyCondition.GOOD);
        Loan loan = Loan.open(available, false, reader, CLEAN, operator, LoanMode.HOME, POLICY, TODAY);

        loan.returnBook(available, CopyCondition.DAMAGED, TODAY.plusDays(3));

        assertThat(loan.isActive()).isFalse();
        assertThat(available.getCondition()).isEqualTo(CopyCondition.DAMAGED);
        assertThatThrownBy(() -> loan.returnBook(available, CopyCondition.GOOD, TODAY.plusDays(4)))
            .hasMessageContaining("вече е върната");
    }

    @Test
    void overdueAndLateAreCalculatedFromDueDate() {
        Loan loan = Loan.restore(1L, 10L, 2L, 1L, LoanMode.HOME, TODAY.minusDays(20), TODAY.minusDays(6), null, null);

        assertThat(loan.isOverdue(TODAY)).isTrue();
        assertThat(loan.isLate(TODAY)).isTrue();

        Loan onTime = Loan.restore(2L, 10L, 2L, 1L, LoanMode.HOME, TODAY.minusDays(20), TODAY.minusDays(6),
            TODAY.minusDays(7), CopyCondition.GOOD);
        assertThat(onTime.isOverdue(TODAY)).isFalse();
        assertThat(onTime.isLate(TODAY)).isFalse();
    }
}
