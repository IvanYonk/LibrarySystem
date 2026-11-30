package bg.tuvarna.library.application.dto.notification;

import bg.tuvarna.library.domain.notification.NotificationType;
import java.time.LocalDateTime;

public record NotificationDto(Long id, NotificationType type, String message, LocalDateTime createdAt, boolean seen) {
}
