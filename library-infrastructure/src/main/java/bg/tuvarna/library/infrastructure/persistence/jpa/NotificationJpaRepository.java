package bg.tuvarna.library.infrastructure.persistence.jpa;

import bg.tuvarna.library.infrastructure.persistence.entity.NotificationEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, Long> {

    boolean existsByRecipientIdAndEventKey(Long recipientId, String eventKey);

    List<NotificationEntity> findByRecipientIdOrderByCreatedAtDescIdDesc(Long recipientId);
}
