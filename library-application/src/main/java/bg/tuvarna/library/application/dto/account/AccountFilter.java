package bg.tuvarna.library.application.dto.account;

import bg.tuvarna.library.domain.account.Role;

/** Филтър за справката за потребители. Празните полета не филтрират. */
public record AccountFilter(Role role, Boolean active, String query) {

    public static AccountFilter all() {
        return new AccountFilter(null, null, null);
    }
}
