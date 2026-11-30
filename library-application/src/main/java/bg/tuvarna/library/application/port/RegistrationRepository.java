package bg.tuvarna.library.application.port;

import bg.tuvarna.library.domain.registration.Registration;
import bg.tuvarna.library.domain.registration.RegistrationStatus;
import java.util.List;
import java.util.Optional;

/** Порт за съхранение на заявленията за читателски профил. */
public interface RegistrationRepository {

    Registration save(Registration registration);

    Optional<Registration> findByIdForUpdate(Long id);

    boolean existsPendingByEmail(String email);

    /** {@code status == null} връща всички, най-новите първи. */
    List<Registration> search(RegistrationStatus status);
}
