package bg.tuvarna.library.application.dto.account;

import bg.tuvarna.library.application.dto.lending.LoanDto;
import java.util.List;

/** Справка за потребител: данни, дата на одобрение и списък с книги. */
public record AccountDetailsDto(AccountDto account, List<LoanDto> loans, long activeLoans, long lateLoans) {
}
