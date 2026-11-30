package bg.tuvarna.library.api.web;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.registration.ApproveRequest;
import bg.tuvarna.library.application.dto.registration.RegistrationDto;
import bg.tuvarna.library.application.dto.registration.RejectRequest;
import bg.tuvarna.library.application.service.RegistrationService;
import bg.tuvarna.library.domain.registration.RegistrationStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Обработка на подадените формуляри за читателски профил. */
@RestController
@RequestMapping("/api/registrations")
@PreAuthorize(Roles.STAFF)
@Tag(name = "Формуляри", description = "Справка, одобрение и отказ на заявления за профил")
public class RegistrationController {

    private final RegistrationService registrations;

    public RegistrationController(RegistrationService registrations) {
        this.registrations = registrations;
    }

    @GetMapping
    @Operation(summary = "Справка за подадени формуляри (дата, статус, съдържание)")
    public List<RegistrationDto> search(Actor actor, @RequestParam(required = false) RegistrationStatus status) {
        return registrations.search(actor, status);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Одобрение – създава читателски профил с начална парола")
    public RegistrationDto approve(Actor actor, @PathVariable Long id, @Valid @RequestBody ApproveRequest request) {
        return registrations.approve(actor, id, request);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Отказ с причина")
    public RegistrationDto reject(Actor actor, @PathVariable Long id, @Valid @RequestBody RejectRequest request) {
        return registrations.reject(actor, id, request);
    }
}
