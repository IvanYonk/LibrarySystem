package bg.tuvarna.library.api.web;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.report.ArchiveCandidateDto;
import bg.tuvarna.library.application.dto.report.AuditEntryDto;
import bg.tuvarna.library.application.dto.report.InventorySummaryDto;
import bg.tuvarna.library.application.dto.report.OverdueLoanDto;
import bg.tuvarna.library.application.dto.report.ReaderRatingDto;
import bg.tuvarna.library.application.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Справки от базата данни (SQL изгледи и процедури). */
@RestController
@RequestMapping("/api/reports")
@PreAuthorize(Roles.STAFF)
@Tag(name = "Справки", description = "Рейтинг на читатели, просрочия, архив, фонд, одит")
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/reader-ratings")
    @Operation(summary = "Рейтинг на читателите – лоялни и нелоялни (изглед vw_reader_rating)")
    public List<ReaderRatingDto> readerRatings(Actor actor) {
        return reports.readerRatings(actor);
    }

    @GetMapping("/overdue")
    @Operation(summary = "Просрочени книги (процедура sp_overdue_loans)")
    public List<OverdueLoanDto> overdue(Actor actor) {
        return reports.overdueLoans(actor);
    }

    @GetMapping("/archive-candidates")
    @Operation(summary = "Стари издания за архивиране (процедура sp_archive_candidates)")
    public List<ArchiveCandidateDto> archiveCandidates(Actor actor) {
        return reports.archiveCandidates(actor);
    }

    @GetMapping("/inventory")
    @Operation(summary = "Обобщение на фонда (изглед vw_inventory_summary)")
    public InventorySummaryDto inventory(Actor actor) {
        return reports.inventory(actor);
    }

    @GetMapping("/audit")
    @Operation(summary = "Последни събития от одита")
    public List<AuditEntryDto> audit(Actor actor, @RequestParam(defaultValue = "100") int limit) {
        return reports.auditLog(actor, limit);
    }
}
