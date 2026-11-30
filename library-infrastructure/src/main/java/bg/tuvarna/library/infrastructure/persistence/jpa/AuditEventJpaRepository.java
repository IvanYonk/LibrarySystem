package bg.tuvarna.library.infrastructure.persistence.jpa;

import bg.tuvarna.library.infrastructure.persistence.entity.AuditEventEntity;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventJpaRepository extends JpaRepository<AuditEventEntity, Long> {

    List<AuditEventEntity> findAllByOrderByIdDesc(Pageable page);
}
