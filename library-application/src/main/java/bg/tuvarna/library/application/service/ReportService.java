package bg.tuvarna.library.application.service;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.report.ArchiveCandidateDto;
import bg.tuvarna.library.application.dto.report.AuditEntryDto;
import bg.tuvarna.library.application.dto.report.InventorySummaryDto;
import bg.tuvarna.library.application.dto.report.OverdueLoanDto;
import bg.tuvarna.library.application.dto.report.ReaderRatingDto;
import bg.tuvarna.library.application.port.AuditLog;
import bg.tuvarna.library.application.port.ReportQueries;
import bg.tuvarna.library.domain.lending.LendingPolicy;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Справки за служителите. Изчисленията са в базата (изгледи и процедури). */
@Transactional
public class ReportService {

    private final ReportQueries reports;
    private final AuditLog audit;
    private final LendingPolicy policy;
    private final Clock clock;

    public ReportService(ReportQueries reports, AuditLog audit, LendingPolicy policy, Clock clock) {
        this.reports = reports;
        this.audit = audit;
        this.policy = policy;
        this.clock = clock;
    }

    /** Рейтинг на потребителите – лоялни и нелоялни читатели. */
    public List<ReaderRatingDto> readerRatings(Actor actor) {
        actor.requireStaff();
        return reports.readerRatings();
    }

    public List<OverdueLoanDto> overdueLoans(Actor actor) {
        actor.requireStaff();
        return reports.overdueLoans(LocalDate.now(clock));
    }

    public List<ArchiveCandidateDto> archiveCandidates(Actor actor) {
        actor.requireStaff();
        return reports.archiveCandidates(LocalDate.now(clock), policy.archiveAfterYears());
    }

    public InventorySummaryDto inventory(Actor actor) {
        actor.requireStaff();
        return reports.inventorySummary();
    }

    public List<AuditEntryDto> auditLog(Actor actor, int limit) {
        actor.requireStaff();
        return audit.latest(Math.max(1, Math.min(limit, 500)));
    }
}
