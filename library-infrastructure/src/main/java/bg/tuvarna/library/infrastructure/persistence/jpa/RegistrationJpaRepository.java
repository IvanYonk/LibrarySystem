package bg.tuvarna.library.infrastructure.persistence.jpa;

import bg.tuvarna.library.domain.registration.RegistrationStatus;
import bg.tuvarna.library.infrastructure.persistence.entity.RegistrationEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistrationJpaRepository extends JpaRepository<RegistrationEntity, Long> {

    boolean existsByEmailIgnoreCaseAndStatus(String email, RegistrationStatus status);

    List<RegistrationEntity> findByStatusOrderBySubmittedAtDescIdDesc(RegistrationStatus status);

    List<RegistrationEntity> findAllByOrderBySubmittedAtDescIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RegistrationEntity r where r.id = :id")
    Optional<RegistrationEntity> lockById(@Param("id") Long id);
}
