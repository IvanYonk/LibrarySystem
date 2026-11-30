package bg.tuvarna.library.domain.notification;

import bg.tuvarna.library.domain.common.Guard;
import java.time.LocalDateTime;

/**
 * Известие до конкретен потребител. {@code eventKey} идентифицира събитието
 * (напр. „OVERDUE:15“), за да не се изпраща едно и също известие два пъти.
 */
public class Notification {

    private Long id;
    private final Long recipientId;
    private final NotificationType type;
    private final String eventKey;
    private final String message;
    private final LocalDateTime createdAt;
    private boolean seen;

    private Notification(Long id, Long recipientId, NotificationType type, String eventKey, String message,
                         LocalDateTime createdAt, boolean seen) {
        this.id = id;
        this.recipientId = recipientId;
        this.type = type;
        this.eventKey = eventKey;
        this.message = message;
        this.createdAt = createdAt;
        this.seen = seen;
    }

    public static Notification create(Long recipientId, NotificationType type, String eventKey, String message,
                                      LocalDateTime now) {
        return new Notification(
            null,
            Guard.requireNotNull(recipientId, "Получател"),
            Guard.requireNotNull(type, "Вид"),
            Guard.requireText(eventKey, "Ключ", 100),
            Guard.requireText(message, "Съобщение", 500),
            now,
            false
        );
    }

    public static Notification restore(Long id, Long recipientId, NotificationType type, String eventKey,
                                       String message, LocalDateTime createdAt, boolean seen) {
        return new Notification(id, recipientId, type, eventKey, message, createdAt, seen);
    }

    public boolean belongsTo(Long accountId) {
        return recipientId.equals(accountId);
    }

    public void markSeen() {
        this.seen = true;
    }

    public void assignId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public Long getRecipientId() {
        return recipientId;
    }

    public NotificationType getType() {
        return type;
    }

    public String getEventKey() {
        return eventKey;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isSeen() {
        return seen;
    }
}
