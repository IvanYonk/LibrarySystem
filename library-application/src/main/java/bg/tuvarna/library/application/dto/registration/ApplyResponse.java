package bg.tuvarna.library.application.dto.registration;

import bg.tuvarna.library.domain.registration.RegistrationStatus;

/** Отговор към публичния формуляр – без лични данни. */
public record ApplyResponse(Long id, RegistrationStatus status) {
}
