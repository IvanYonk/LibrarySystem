package bg.tuvarna.library.application.dto.lending;

import bg.tuvarna.library.domain.catalog.CopyCondition;
import bg.tuvarna.library.domain.lending.LoanMode;
import java.time.LocalDate;

/** Заемане с човешки четими данни (заглавие, имена). */
public record LoanDto(
    Long id,
    Long copyId,
    String inventoryNumber,
    Long bookId,
    String bookTitle,
    Long readerId,
    String readerName,
    String operatorName,
    LoanMode mode,
    LocalDate borrowedAt,
    LocalDate dueDate,
    LocalDate returnedAt,
    CopyCondition returnCondition,
    boolean overdue
) {
}
