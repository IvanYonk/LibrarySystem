package bg.tuvarna.library.application.mapper;

import bg.tuvarna.library.application.dto.registration.RegistrationDto;
import bg.tuvarna.library.domain.registration.Registration;

/** Мапване Registration → RegistrationDto. */
public final class RegistrationMapper {

    private RegistrationMapper() {
    }

    public static RegistrationDto toDto(Registration r, String reviewerName) {
        return new RegistrationDto(
            r.getId(),
            r.getFullName(),
            r.getEmail(),
            r.getPhone(),
            r.getMessage(),
            r.getStatus(),
            r.getSubmittedAt(),
            r.getReviewedAt(),
            reviewerName,
            r.getReaderId(),
            r.getRejectionReason()
        );
    }
}
