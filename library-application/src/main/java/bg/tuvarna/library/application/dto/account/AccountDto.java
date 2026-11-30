package bg.tuvarna.library.application.dto.account;

import bg.tuvarna.library.domain.account.Role;
import java.time.LocalDate;

/** Профил, както се показва навън (без паролата). */
public record AccountDto(Long id, String email, String fullName, Role role, boolean active, LocalDate approvedAt) {
}
