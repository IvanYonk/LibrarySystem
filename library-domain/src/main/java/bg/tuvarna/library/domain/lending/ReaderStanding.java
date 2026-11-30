package bg.tuvarna.library.domain.lending;

/**
 * Текущото положение на читателя, нужно за решението дали може да заеме книга.
 *
 * @param hasOverdueLoans има ли просрочени книги
 * @param activeHomeLoans брой книги, изнесени в момента
 */
public record ReaderStanding(boolean hasOverdueLoans, long activeHomeLoans) {
}
