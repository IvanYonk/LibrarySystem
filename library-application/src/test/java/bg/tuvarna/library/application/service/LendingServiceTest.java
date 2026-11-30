package bg.tuvarna.library.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.common.ForbiddenException;
import bg.tuvarna.library.application.dto.catalog.ConditionRequest;
import bg.tuvarna.library.application.dto.lending.BorrowRequest;
import bg.tuvarna.library.application.dto.lending.LoanDto;
import bg.tuvarna.library.application.dto.lending.LoanFilter;
import bg.tuvarna.library.application.support.TestLibrary;
import bg.tuvarna.library.domain.catalog.CopyCondition;
import bg.tuvarna.library.domain.common.DomainException;
import bg.tuvarna.library.domain.lending.LoanMode;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Функционални тестове: отдаване и връщане на книги през use case-ите. */
class LendingServiceTest {

    private TestLibrary lib;
    private Actor reader;

    @BeforeEach
    void setUp() {
        lib = new TestLibrary();
        reader = lib.newReader("Мария Иванова", "maria@lib.bg");
        lib.newBook("INV-001", "Под игото", "Роман", 1894, "Класически български роман");
    }

    @Test
    void operatorLendsBookByInventoryNumber() {
        LoanDto loan = lib.lendingService.borrow(lib.operator, new BorrowRequest("inv-001", reader.id(), LoanMode.HOME));

        assertThat(loan.bookTitle()).isEqualTo("Под игото");
        assertThat(loan.readerName()).isEqualTo("Мария Иванова");
        assertThat(loan.operatorName()).isEqualTo("Оператор");
        assertThat(loan.dueDate()).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(lib.audit.has("BORROW_HOME")).isTrue();
    }

    @Test
    void readerCannotLendBooks() {
        assertThatThrownBy(() -> lib.lendingService.borrow(reader, new BorrowRequest("INV-001", reader.id(), LoanMode.HOME)))
            .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void sameCopyCannotBeLentTwice() {
        Actor other = lib.newReader("Петър", "petar@lib.bg");
        lib.lendingService.borrow(lib.operator, new BorrowRequest("INV-001", reader.id(), LoanMode.HOME));

        assertThatThrownBy(() -> lib.lendingService.borrow(lib.operator,
            new BorrowRequest("INV-001", other.id(), LoanMode.READING_ROOM)))
            .isInstanceOf(DomainException.class)
            .hasMessageContaining("зает");
    }

    @Test
    void overdueReaderIsLimitedToReadingRoom() {
        Long bookId = lib.newBook("INV-002", "Тютюн", "Роман", 1951, null);
        lib.lendingService.borrow(lib.operator, new BorrowRequest("INV-001", reader.id(), LoanMode.HOME));
        lib.advanceDays(20);

        assertThatThrownBy(() -> lib.lendingService.borrow(lib.operator,
            new BorrowRequest("INV-002", reader.id(), LoanMode.HOME)))
            .hasMessageContaining("само читалня");
        LoanDto readingRoom = lib.lendingService.borrow(lib.operator,
            new BorrowRequest("INV-002", reader.id(), LoanMode.READING_ROOM));
        assertThat(readingRoom.bookId()).isEqualTo(bookId);
    }

    @Test
    void returnMarksConditionAndDamagedCopyCanBeDiscarded() {
        LoanDto loan = lib.lendingService.borrow(lib.operator, new BorrowRequest("INV-001", reader.id(), LoanMode.HOME));

        LoanDto returned = lib.lendingService.returnBook(lib.operator, loan.id(), new ConditionRequest(CopyCondition.DAMAGED));

        assertThat(returned.returnedAt()).isNotNull();
        assertThat(returned.returnCondition()).isEqualTo(CopyCondition.DAMAGED);
        assertThat(lib.catalogService.discardCopy(lib.operator, loan.copyId()).state().name()).isEqualTo("DISCARDED");
        assertThatThrownBy(() -> lib.lendingService.borrow(lib.operator,
            new BorrowRequest("INV-001", reader.id(), LoanMode.READING_ROOM)))
            .isInstanceOf(DomainException.class);
    }

    @Test
    void readerSeesOnlyOwnLoans() {
        Actor other = lib.newReader("Петър", "petar@lib.bg");
        lib.newBook("INV-002", "Тютюн", "Роман", 1951, null);
        lib.lendingService.borrow(lib.operator, new BorrowRequest("INV-001", reader.id(), LoanMode.HOME));
        lib.lendingService.borrow(lib.operator, new BorrowRequest("INV-002", other.id(), LoanMode.HOME));

        assertThat(lib.lendingService.search(reader, LoanFilter.all()))
            .extracting(LoanDto::readerId).containsOnly(reader.id());
        assertThat(lib.lendingService.search(lib.operator, LoanFilter.all())).hasSize(2);
    }

    @Test
    void readerWithActiveLoanCannotBeDeactivated() {
        LoanDto loan = lib.lendingService.borrow(lib.operator, new BorrowRequest("INV-001", reader.id(), LoanMode.HOME));

        assertThatThrownBy(() -> lib.accountService.deactivateReader(lib.operator, reader.id()))
            .hasMessageContaining("невърнати");

        lib.lendingService.returnBook(lib.operator, loan.id(), new ConditionRequest(CopyCondition.GOOD));
        assertThat(lib.accountService.deactivateReader(lib.operator, reader.id()).active()).isFalse();
    }
}
