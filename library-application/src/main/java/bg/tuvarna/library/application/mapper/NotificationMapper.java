package bg.tuvarna.library.application.mapper;

import bg.tuvarna.library.application.dto.notification.NotificationDto;
import bg.tuvarna.library.domain.notification.Notification;

/** Мапване Notification → NotificationDto. */
public final class NotificationMapper {

    private NotificationMapper() {
    }

    public static NotificationDto toDto(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getMessage(), n.getCreatedAt(), n.isSeen());
    }
}
