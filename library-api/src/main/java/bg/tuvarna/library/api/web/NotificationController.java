package bg.tuvarna.library.api.web;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.notification.NotificationDto;
import bg.tuvarna.library.application.dto.notification.ScanResultDto;
import bg.tuvarna.library.application.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Известия за събития. */
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Известия", description = "Нови заявления, просрочени книги, книги за архивиране")
public class NotificationController {

    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    @Operation(summary = "Моите известия")
    public List<NotificationDto> mine(Actor actor) {
        return notifications.mine(actor);
    }

    @PostMapping("/{id}/seen")
    @Operation(summary = "Отбелязване като прочетено")
    public NotificationDto markSeen(Actor actor, @PathVariable Long id) {
        return notifications.markSeen(actor, id);
    }

    @PostMapping("/scan")
    @PreAuthorize(Roles.STAFF)
    @Operation(summary = "Ръчна проверка за просрочия и книги за архивиране (по график се прави всяка минута)")
    public ScanResultDto scan(Actor actor) {
        return notifications.scanForEvents(actor);
    }
}
