package bg.tuvarna.library.application.dto.registration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Одобрение на заявление: операторът задава начална парола и я предава лично. */
public record ApproveRequest(@NotBlank @Size(min = 10, max = 72) String initialPassword) {
}
