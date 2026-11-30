package bg.tuvarna.library.api.web;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.catalog.ConditionRequest;
import bg.tuvarna.library.application.dto.lending.BorrowRequest;
import bg.tuvarna.library.application.dto.lending.LoanDto;
import bg.tuvarna.library.application.dto.lending.LoanFilter;
import bg.tuvarna.library.application.service.LendingService;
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

/** Отдаване и връщане на книги. */
@RestController
@RequestMapping("/api/loans")
@Tag(name = "Заемания", description = "Отдаване (вкъщи/читалня), връщане, справка")
public class LoanController {

    private final LendingService lending;

    public LoanController(LendingService lending) {
        this.lending = lending;
    }

    @GetMapping
    @Operation(summary = "Справка за заемания. Читателят вижда само своите.")
    public List<LoanDto> search(Actor actor,
                                @RequestParam(required = false) Long readerId,
                                @RequestParam(defaultValue = "false") boolean activeOnly,
                                @RequestParam(defaultValue = "false") boolean overdueOnly) {
        return lending.search(actor, new LoanFilter(readerId, activeOnly, overdueOnly));
    }

    @PostMapping
    @PreAuthorize(Roles.STAFF)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Отдаване на книга по инвентарен номер")
    public LoanDto borrow(Actor actor, @Valid @RequestBody BorrowRequest request) {
        return lending.borrow(actor, request);
    }

    @PostMapping("/{id}/return")
    @PreAuthorize(Roles.STAFF)
    @Operation(summary = "Връщане на книга със състоянието ѝ")
    public LoanDto returnBook(Actor actor, @PathVariable Long id, @Valid @RequestBody ConditionRequest request) {
        return lending.returnBook(actor, id, request);
    }
}
