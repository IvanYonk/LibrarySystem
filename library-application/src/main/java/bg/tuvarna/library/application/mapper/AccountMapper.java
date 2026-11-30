package bg.tuvarna.library.application.mapper;

import bg.tuvarna.library.application.dto.account.AccountDto;
import bg.tuvarna.library.domain.account.Account;

/** Мапване Account → AccountDto. Паролата (хешът) никога не излиза навън. */
public final class AccountMapper {

    private AccountMapper() {
    }

    public static AccountDto toDto(Account account) {
        return new AccountDto(
            account.getId(),
            account.getEmail(),
            account.getFullName(),
            account.getRole(),
            account.isActive(),
            account.getApprovedAt()
        );
    }
}
