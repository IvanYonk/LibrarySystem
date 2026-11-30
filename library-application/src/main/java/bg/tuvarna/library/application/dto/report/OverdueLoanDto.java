package bg.tuvarna.library.application.dto.report;

import java.time.LocalDate;

public record OverdueLoanDto(
    Long loanId,
    Long readerId,
    String readerName,
    String bookTitle,
    String inventoryNumber,
    LocalDate dueDate,
    int daysOverdue
) {
}
