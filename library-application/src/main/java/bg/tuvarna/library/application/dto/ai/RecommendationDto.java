package bg.tuvarna.library.application.dto.ai;

/** Препоръчана книга и защо е препоръчана. */
public record RecommendationDto(Long bookId, String title, String author, String genre, double score,
                                String reason) {
}
