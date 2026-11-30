package bg.tuvarna.library.application.dto.registration;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Публичен формуляр за създаване на читателски профил. */
public record ApplyRequest(
    @NotBlank @Size(max = 150) String fullName,
    @NotBlank @Email @Size(max = 120) String email,
    @Size(max = 30) String phone,
    @Size(max = 1000) String message
) {
}
