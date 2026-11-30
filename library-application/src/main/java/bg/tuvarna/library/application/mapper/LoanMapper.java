package bg.tuvarna.library.application.mapper;

import bg.tuvarna.library.application.dto.lending.LoanDto;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.catalog.Book;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.domain.lending.Loan;
import java.time.LocalDate;

/** Мапване Loan (+ свързаните екземпляр, книга и профили) → LoanDto. */
public final class LoanMapper {

    private LoanMapper() {
    }

    public static LoanDto toDto(Loan loan, Copy copy, Book book, Account reader, Account operator, LocalDate today) {
        return new LoanDto(
            loan.getId(),
            loan.getCopyId(),
            copy == null ? null : copy.getInventoryNumber(),
            book == null ? null : book.getId(),
            book == null ? null : book.getTitle(),
            loan.getReaderId(),
            reader == null ? null : reader.getFullName(),
            operator == null ? null : operator.getFullName(),
            loan.getMode(),
            loan.getBorrowedAt(),
            loan.getDueDate(),
            loan.getReturnedAt(),
            loan.getReturnCondition(),
            loan.isOverdue(today)
        );
    }
}
