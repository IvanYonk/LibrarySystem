package bg.tuvarna.library.api.web;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.account.AccountDetailsDto;
import bg.tuvarna.library.application.dto.account.AccountDto;
import bg.tuvarna.library.application.dto.account.AccountFilter;
import bg.tuvarna.library.application.dto.account.CreateAccountRequest;
import bg.tuvarna.library.application.service.AccountService;
import bg.tuvarna.library.domain.account.Role;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Потребители: оператори, читатели, справка за потребител. */
@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Потребители", description = "Създаване на оператори и читатели, отписване, справки")
public class AccountController {

    private final AccountService accounts;

    public AccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    @PreAuthorize(Roles.STAFF)
    @Operation(summary = "Справка за потребители (филтри: роля, активен, търсене по име/имейл)")
    public List<AccountDto> search(Actor actor,
                                   @RequestParam(required = false) Role role,
                                   @RequestParam(required = false) Boolean active,
                                   @RequestParam(required = false) String query) {
        return accounts.search(actor, new AccountFilter(role, active, query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Справка за потребител: данни, дата на одобрение, списък с книги")
    public AccountDetailsDto details(Actor actor, @PathVariable Long id) {
        return accounts.details(actor, id);
    }

    @PostMapping("/operators")
    @PreAuthorize(Roles.ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Създаване на оператор (само администратор)")
    public AccountDto createOperator(Actor actor, @Valid @RequestBody CreateAccountRequest request) {
        return accounts.createOperator(actor, request);
    }

    @PostMapping("/readers")
    @PreAuthorize(Roles.STAFF)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Създаване на читател (оператор)")
    public AccountDto createReader(Actor actor, @Valid @RequestBody CreateAccountRequest request) {
        return accounts.createReader(actor, request);
    }

    @PostMapping("/readers/{id}/deactivate")
    @PreAuthorize(Roles.STAFF)
    @Operation(summary = "Отписване на читател (ако няма невърнати книги)")
    public AccountDto deactivate(Actor actor, @PathVariable Long id) {
        return accounts.deactivateReader(actor, id);
    }
}
