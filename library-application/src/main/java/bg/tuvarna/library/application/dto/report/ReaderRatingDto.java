package bg.tuvarna.library.application.dto.report;

/**
 * Рейтинг на читател. Точките започват от 100 и падат с 20 за всяко
 * закъсняло връщане; лоялен е читател с поне 60 точки.
 */
public record ReaderRatingDto(
    Long readerId,
    String fullName,
    String email,
    int totalLoans,
    int lateLoans,
    int activeLoans,
    int score,
    boolean loyal
) {
}
