package bg.tuvarna.library.application.dto.ai;

import java.util.List;

/**
 * Резултат от препоръките.
 *
 * @param basedOn        QUERY – по въведени интереси; HISTORY – по историята на заеманията;
 *                       STARTER – начална селекция, когато няма нито едното
 * @param predictedGenre жанрът, предсказан от модела
 */
public record RecommendationResultDto(
    String basedOn,
    String predictedGenre,
    double confidence,
    List<String> recognizedWords,
    List<RecommendationDto> items
) {
}
