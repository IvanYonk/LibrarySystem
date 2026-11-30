package bg.tuvarna.library.application.dto.registration;

import bg.tuvarna.library.domain.registration.RegistrationStatus;
import java.time.LocalDateTime;

/** Справка за подадени формуляри: дата, статус и съдържание. */
public record RegistrationDto(
    Long id,
    String fullName,
    String email,
    String phone,
    String message,
    RegistrationStatus status,
    LocalDateTime submittedAt,
    LocalDateTime reviewedAt,
    String reviewerName,
    Long readerId,
    String rejectionReason
) {
}
