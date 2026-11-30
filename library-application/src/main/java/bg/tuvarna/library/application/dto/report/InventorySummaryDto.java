package bg.tuvarna.library.application.dto.report;

/** Обобщение на фонда по състояние на екземплярите. */
public record InventorySummaryDto(
    int books,
    int copies,
    int available,
    int onLoan,
    int archived,
    int discarded,
    int damaged
) {
}
