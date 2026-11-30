package bg.tuvarna.library.application.dto.lending;

import bg.tuvarna.library.domain.lending.LoanMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Отдаване на книга: кой екземпляр, на кой читател и как (вкъщи / читалня). */
public record BorrowRequest(
    @NotBlank @Size(max = 30) String inventoryNumber,
    @NotNull Long readerId,
    @NotNull LoanMode mode
) {
}
