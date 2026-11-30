package bg.tuvarna.library.infrastructure.persistence.adapter;

import bg.tuvarna.library.application.port.RegistrationRepository;
import bg.tuvarna.library.domain.registration.Registration;
import bg.tuvarna.library.domain.registration.RegistrationStatus;
import bg.tuvarna.library.infrastructure.persistence.entity.RegistrationEntity;
import bg.tuvarna.library.infrastructure.persistence.jpa.RegistrationJpaRepository;
import bg.tuvarna.library.infrastructure.persistence.mapper.EntityMapper;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** Адаптер: реализира порта RegistrationRepository с JPA. */
@Repository
public class JpaRegistrationRepository implements RegistrationRepository {

    private final RegistrationJpaRepository jpa;

    public JpaRegistrationRepository(RegistrationJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Registration save(Registration registration) {
        RegistrationEntity entity = registration.getId() == null
            ? new RegistrationEntity()
            : jpa.findById(registration.getId()).orElseGet(RegistrationEntity::new);
        RegistrationEntity saved = jpa.saveAndFlush(EntityMapper.copyInto(registration, entity));
        registration.assignId(saved.getId());
        return registration;
    }

    @Override
    public Optional<Registration> findByIdForUpdate(Long id) {
        return jpa.lockById(id).map(EntityMapper::toDomain);
    }

    @Override
    public boolean existsPendingByEmail(String email) {
        return jpa.existsByEmailIgnoreCaseAndStatus(email, RegistrationStatus.PENDING);
    }

    @Override
    public List<Registration> search(RegistrationStatus status) {
        List<RegistrationEntity> found = status == null
            ? jpa.findAllByOrderBySubmittedAtDescIdDesc()
            : jpa.findByStatusOrderBySubmittedAtDescIdDesc(status);
        return found.stream().map(EntityMapper::toDomain).toList();
    }
}
