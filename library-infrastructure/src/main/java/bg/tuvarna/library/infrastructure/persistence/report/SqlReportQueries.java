package bg.tuvarna.library.infrastructure.persistence.report;

import bg.tuvarna.library.application.dto.report.ArchiveCandidateDto;
import bg.tuvarna.library.application.dto.report.InventorySummaryDto;
import bg.tuvarna.library.application.dto.report.OverdueLoanDto;
import bg.tuvarna.library.application.dto.report.ReaderRatingDto;
import bg.tuvarna.library.application.port.ReportQueries;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Справки чрез чист SQL: изгледите vw_reader_rating и vw_inventory_summary
 * и процедурите sp_overdue_loans и sp_archive_candidates (виж db/migration/R__*.sql).
 */
@Repository
public class SqlReportQueries implements ReportQueries {

    private final JdbcTemplate jdbc;

    public SqlReportQueries(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ReaderRatingDto> readerRatings() {
        return jdbc.query("""
                SELECT reader_id, full_name, email, total_loans, late_loans, active_loans, score, loyal
                FROM public.vw_reader_rating
                ORDER BY score DESC, full_name
                """,
            (rs, i) -> new ReaderRatingDto(
                rs.getLong("reader_id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getInt("total_loans"),
                rs.getInt("late_loans"),
                rs.getInt("active_loans"),
                rs.getInt("score"),
                rs.getBoolean("loyal")
            ));
    }

    @Override
    public List<OverdueLoanDto> overdueLoans(LocalDate asOf) {
        return jdbc.query("SELECT * FROM public.sp_overdue_loans(?)",
            (rs, i) -> new OverdueLoanDto(
                rs.getLong("loan_id"),
                rs.getLong("reader_id"),
                rs.getString("reader_name"),
                rs.getString("book_title"),
                rs.getString("inventory_number"),
                rs.getDate("due_date").toLocalDate(),
                rs.getInt("days_overdue")
            ),
            Date.valueOf(asOf));
    }

    @Override
    public List<ArchiveCandidateDto> archiveCandidates(LocalDate asOf, int archiveAfterYears) {
        return jdbc.query("SELECT * FROM public.sp_archive_candidates(?, ?)",
            (rs, i) -> new ArchiveCandidateDto(
                rs.getLong("copy_id"),
                rs.getString("inventory_number"),
                rs.getString("book_title"),
                rs.getInt("publication_year")
            ),
            Date.valueOf(asOf), archiveAfterYears);
    }

    @Override
    public InventorySummaryDto inventorySummary() {
        return jdbc.queryForObject("""
                SELECT books, copies, available, on_loan, archived, discarded, damaged
                FROM public.vw_inventory_summary
                """,
            (rs, i) -> new InventorySummaryDto(
                rs.getInt("books"),
                rs.getInt("copies"),
                rs.getInt("available"),
                rs.getInt("on_loan"),
                rs.getInt("archived"),
                rs.getInt("discarded"),
                rs.getInt("damaged")
            ));
    }
}
