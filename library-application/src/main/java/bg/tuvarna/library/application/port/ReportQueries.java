package bg.tuvarna.library.application.port;

import bg.tuvarna.library.application.dto.report.ArchiveCandidateDto;
import bg.tuvarna.library.application.dto.report.InventorySummaryDto;
import bg.tuvarna.library.application.dto.report.OverdueLoanDto;
import bg.tuvarna.library.application.dto.report.ReaderRatingDto;
import java.time.LocalDate;
import java.util.List;

/**
 * Справки, изчислявани в базата данни (изгледи и съхранени процедури).
 * Реализира се в infrastructure с SQL.
 */
public interface ReportQueries {

    /** Изглед vw_reader_rating – рейтинг на читателите (лоялни / нелоялни). */
    List<ReaderRatingDto> readerRatings();

    /** Процедура sp_overdue_loans – невърнати книги след срока. */
    List<OverdueLoanDto> overdueLoans(LocalDate asOf);

    /** Процедура sp_archive_candidates – стари издания, които още са в основния фонд. */
    List<ArchiveCandidateDto> archiveCandidates(LocalDate asOf, int archiveAfterYears);

    /** Изглед vw_inventory_summary – обобщение на фонда. */
    InventorySummaryDto inventorySummary();
}
