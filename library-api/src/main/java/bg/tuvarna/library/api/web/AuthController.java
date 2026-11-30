package bg.tuvarna.library.api.web;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.account.AccountDto;
import bg.tuvarna.library.application.dto.registration.ApplyRequest;
import bg.tuvarna.library.application.dto.registration.ApplyResponse;
import bg.tuvarna.library.application.service.AccountService;
import bg.tuvarna.library.application.service.RegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Текущ потребител и публичният формуляр за читателски профил. */
@RestController
@Tag(name = "Вход и формуляр", description = "Текущ потребител; публичен формуляр за профил")
public class AuthController {

    private final AccountService accounts;
    private final RegistrationService registrations;

    public AuthController(AccountService accounts, RegistrationService registrations) {
        this.accounts = accounts;
        this.registrations = registrations;
    }

    @GetMapping("/api/auth/me")
    @Operation(summary = "Данни за влезлия потребител")
    public AccountDto me(Actor actor) {
        return accounts.me(actor);
    }

    @PostMapping("/api/public/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Подаване на формуляр за читателски профил (без вход)")
    public ApplyResponse apply(@Valid @RequestBody ApplyRequest request) {
        return registrations.apply(request);
    }
}
