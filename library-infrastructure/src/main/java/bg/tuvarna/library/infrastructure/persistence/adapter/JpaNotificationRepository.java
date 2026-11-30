package bg.tuvarna.library.infrastructure.persistence.adapter;

import bg.tuvarna.library.application.port.NotificationRepository;
import bg.tuvarna.library.domain.notification.Notification;
import bg.tuvarna.library.infrastructure.persistence.entity.NotificationEntity;
import bg.tuvarna.library.infrastructure.persistence.jpa.NotificationJpaRepository;
import bg.tuvarna.library.infrastructure.persistence.mapper.EntityMapper;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** Адаптер: реализира порта NotificationRepository с JPA. */
@Repository
public class JpaNotificationRepository implements NotificationRepository {

    private final NotificationJpaRepository jpa;

    public JpaNotificationRepository(NotificationJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Notification save(Notification notification) {
        NotificationEntity entity = notification.getId() == null
            ? new NotificationEntity()
            : jpa.findById(notification.getId()).orElseGet(NotificationEntity::new);
        NotificationEntity saved = jpa.save(EntityMapper.copyInto(notification, entity));
        notification.assignId(saved.getId());
        return notification;
    }

    @Override
    public Optional<Notification> findById(Long id) {
        return jpa.findById(id).map(EntityMapper::toDomain);
    }

    @Override
    public boolean exists(Long recipientId, String eventKey) {
        return jpa.existsByRecipientIdAndEventKey(recipientId, eventKey);
    }

    @Override
    public List<Notification> findByRecipient(Long recipientId) {
        return jpa.findByRecipientIdOrderByCreatedAtDescIdDesc(recipientId).stream()
            .map(EntityMapper::toDomain)
            .toList();
    }
}
