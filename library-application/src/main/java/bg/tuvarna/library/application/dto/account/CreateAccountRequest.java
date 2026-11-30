package bg.tuvarna.library.application.dto.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Създаване на оператор (от администратор) или читател (от оператор). */
public record CreateAccountRequest(
    @NotBlank @Size(max = 150) String fullName,
    @NotBlank @Email @Size(max = 120) String email,
    @NotBlank @Size(min = 10, max = 72) String password
) {
}
