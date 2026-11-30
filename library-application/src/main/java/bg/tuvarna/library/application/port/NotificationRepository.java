package bg.tuvarna.library.application.port;

import bg.tuvarna.library.domain.notification.Notification;
import java.util.List;
import java.util.Optional;

/** Порт за съхранение на известията. */
public interface NotificationRepository {

    Notification save(Notification notification);

    Optional<Notification> findById(Long id);

    boolean exists(Long recipientId, String eventKey);

    List<Notification> findByRecipient(Long recipientId);
}
