package bg.tuvarna.library.api.scheduling;

import bg.tuvarna.library.application.service.NotificationService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Автоматична проверка за събития (просрочия, книги за архивиране) по график. */
@Component
@ConditionalOnProperty(name = "library.events.enabled", havingValue = "true", matchIfMissing = true)
public class NotificationJob {

    private final NotificationService notifications;

    public NotificationJob(NotificationService notifications) {
        this.notifications = notifications;
    }

    @Scheduled(initialDelayString = "${library.events.initial-delay-ms:15000}",
               fixedDelayString = "${library.events.interval-ms:60000}")
    public void scan() {
        notifications.scanForEvents();
    }
}
